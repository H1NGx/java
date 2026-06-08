<!--
  患者个人信息页面 (PatientPersonalInfoPage)
  -----------------------------------------------------------
  组件用途：患者端查看和修改个人信息、修改密码、登出、注销账号。
  布局结构：使用 LegacyPatientLayout 布局组件包裹，通过 active="profile" 高亮当前导航项。

  模板结构概览：
  - 个人信息展示区 (.d_information)：展示账号、姓名、性别、年龄、身份证号（脱敏）、联系方式
  - 修改联系方式表单：输入新联系方式 -> 提交更改
  - 修改密码表单：输入原密码 + 新密码 -> 提交更改
  - 操作按钮区 (.profile-actions)：登出按钮 + 注销账号按钮
  - 注销确认弹窗 (.legacy-modal)：输入密码确认后调用删除接口

  数据流向：
  - 页面挂载时调用 loadProfile() 获取患者个人信息
  - 修改联系方式/密码成功后自动重新加载个人信息以刷新显示
  - 注销账号成功 -> 清除 sessionStorage -> 跳转到首页
  - 登出 -> 清除 sessionStorage -> 跳转到首页

  API 交互：
  - patientApi.getPatientProfile()：获取患者个人信息
  - patientApi.updatePatientProfile({ newContact })：更新联系方式
  - patientApi.updatePatientProfile({ oldPassword, newPassword })：修改密码
  - patientApi.deletePatientProfile({ password })：注销账号
  - logout()：登出（来自 auth 模块）
-->
<template>
  <!-- LegacyPatientLayout：患者端统一布局，active="profile" 高亮"个人信息"导航项 -->
  <LegacyPatientLayout active="profile">
    <div id="info1">
      <!-- ==================== 个人信息展示区 ==================== -->
      <!-- v-if="patient"：数据加载完成后展示 -->
      <div v-if="patient" class="d_information">
        <!-- 账号：优先展示 account，其次 username，最后 patientId -->
        <p>账号:{{ patient.account || patient.username || patient.patientId }}</p>
        <p>姓名:{{ patient.name }}</p>
        <p>性别:{{ patient.gender }}</p>
        <p>年龄:{{ patient.age }}</p>
        <!-- maskedIdCard 计算属性：身份证号脱敏显示，只保留前3位和后4位 -->
        <p>身份证号码:{{ maskedIdCard }}</p>
        <p>联系方式:{{ patient.contact }}</p>

        <!-- ========== 修改联系方式表单 ========== -->
        <!-- @submit.prevent 阻止默认提交，改用 updateContact 方法 -->
        <form class="profile-form" @submit.prevent="updateContact">
          <input v-model.trim="contactForm.newContact" type="text" placeholder="新的联系方式" name="new_contact" class="frame">
          <input type="submit" value="提交更改" class="button1">
        </form>

        <!-- ========== 修改密码表单 ========== -->
        <!-- @submit.prevent 阻止默认提交，改用 updatePassword 方法 -->
        <form class="profile-form" @submit.prevent="updatePassword">
          <input v-model="passwordForm.oldPassword" type="password" placeholder="原密码" name="old_password" class="frame">
          <input v-model="passwordForm.newPassword" type="password" placeholder="新的密码" name="password" class="frame">
          <input type="submit" value="提交更改" class="button1">
        </form>

        <!-- ========== 操作按钮区 ========== -->
        <div class="profile-actions">
          <!-- 登出按钮：调用 handleLogout 方法 -->
          <button type="button" class="button1 secondary-action" @click="handleLogout">登出</button>
          <!-- 注销账号按钮：打开注销确认弹窗 -->
          <button type="button" class="button1 danger-action" @click="showDeleteDialog">注销账号</button>
        </div>
      </div>
      <!-- 数据未加载时的加载中状态 -->
      <div v-else class="d_information">
        <p>加载中...</p>
      </div>
    </div>

    <!-- ==================== 注销账号确认弹窗 ==================== -->
    <!-- v-if 控制弹窗显示/销毁，@click.self 点击遮罩关闭 -->
    <div v-if="deleteDialogVisible" class="legacy-modal" @click.self="deleteDialogVisible = false">
      <div class="modal-content">
        <button type="button" class="close" @click="deleteDialogVisible = false">&times;</button>
        <h2>确认注销</h2>
        <!-- 注销提示信息 -->
        <div class="detail-item" style="color:#c53030;">注销后账号将不能再登录，历史医疗记录会保留。</div>
        <!-- 注销表单：输入密码确认 -->
        <form class="profile-form" @submit.prevent="deleteAccount">
          <input v-model="deletePassword" type="password" class="frame" placeholder="请输入登录密码确认">
          <button type="submit" class="button1">确认注销</button>
        </form>
      </div>
    </div>
  </LegacyPatientLayout>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import LegacyPatientLayout from '../../components/LegacyPatientLayout.vue'
import { logout } from '../../api/auth'
import * as patientApi from '../../api/patient'
import { showFeedback } from '../../utils/feedback'

// ==================== 路由和响应式状态 ====================

/** Vue Router 实例，用于页面跳转 */
const router = useRouter()
/** 患者个人信息数据 */
const patient = ref(null)
/** 联系方式表单数据：newContact 绑定输入框 */
const contactForm = ref({ newContact: '' })
/** 密码修改表单数据：旧密码和新密码 */
const passwordForm = ref({ oldPassword: '', newPassword: '' })
/** 注销确认弹窗的显示/隐藏 */
const deleteDialogVisible = ref(false)
/** 注销弹窗中输入的密码 */
const deletePassword = ref('')

// ==================== 计算属性 ====================

/**
 * 身份证号脱敏显示：保留前3位和后4位，中间用 * 替换
 * 例：310101199001011234 -> 310************234
 * @returns {string} 脱敏后的身份证号字符串
 */
const maskedIdCard = computed(() => {
  const id = patient.value?.idCard || ''
  if (!id) return '--'
  if (id.length <= 7) return id
  return `${id.slice(0, 3)}${'*'.repeat(id.length - 7)}${id.slice(-4)}`
})

// ==================== 工具函数 ====================

/**
 * 显示用户反馈通知（成功/错误/信息）
 * @param {string} type - 反馈类型 ('success' | 'error' | 'info')
 * @param {string} text - 反馈文本内容
 */
const showNotice = (type, text) => {
  showFeedback(type, text)
}

// ==================== 数据加载函数 ====================

/**
 * 加载患者个人信息
 * 调用 patientApi.getPatientProfile() API
 * 成功后将数据写入 patient ref
 * @returns {Promise<void>}
 */
const loadProfile = async () => {
  const res = await patientApi.getPatientProfile()
  if (res?.success) {
    patient.value = res.payload?.patient || null
  } else {
    showNotice('error', res?.message || '加载个人信息失败')
  }
}

// ==================== 交互事件处理 ====================

/**
 * 提交修改联系方式请求
 * 校验新联系方式非空后，调用 patientApi.updatePatientProfile({ newContact }) API
 * 成功后清空输入框并刷新个人信息
 * @returns {Promise<void>}
 */
const updateContact = async () => {
  if (!contactForm.value.newContact) {
    showNotice('error', '请输入新的联系方式')
    return
  }
  const res = await patientApi.updatePatientProfile({ newContact: contactForm.value.newContact })
  if (res?.success) {
    showNotice('success', res.message || '联系方式修改成功')
    contactForm.value.newContact = ''
    await loadProfile()
  } else {
    showNotice('error', res?.message || '联系方式修改失败')
  }
}

/**
 * 提交修改密码请求
 * 校验新旧密码非空后，调用 patientApi.updatePatientProfile({ oldPassword, newPassword }) API
 * 成功后清空表单
 * @returns {Promise<void>}
 */
const updatePassword = async () => {
  if (!passwordForm.value.oldPassword || !passwordForm.value.newPassword) {
    showNotice('error', '请输入原密码和新密码')
    return
  }
  const res = await patientApi.updatePatientProfile({ ...passwordForm.value })
  if (res?.success) {
    showNotice('success', res.message || '密码修改成功')
    passwordForm.value = { oldPassword: '', newPassword: '' }
  } else {
    showNotice('error', res?.message || '密码修改失败')
  }
}

/**
 * 显示注销账号确认弹窗
 * 清空密码输入框并打开弹窗
 */
const showDeleteDialog = () => {
  deletePassword.value = ''
  deleteDialogVisible.value = true
}

/**
 * 确认注销账号
 * 校验密码非空后，调用 patientApi.deletePatientProfile({ password }) API
 * 成功后清除 sessionStorage 并跳转到首页
 * @returns {Promise<void>}
 */
const deleteAccount = async () => {
  if (!deletePassword.value) {
    showNotice('error', '请输入登录密码')
    return
  }
  const res = await patientApi.deletePatientProfile({ password: deletePassword.value })
  if (res?.success) {
    sessionStorage.clear()
    router.push('/')
  } else {
    showNotice('error', res?.message || '注销失败')
  }
}

/**
 * 用户登出
 * 调用 logout() API，清除 sessionStorage，跳转到首页
 * @returns {Promise<void>}
 */
const handleLogout = async () => {
  await logout()
  sessionStorage.clear()
  router.push('/')
}

// ==================== 生命周期 ====================

/** 组件挂载时立即加载患者个人信息 */
onMounted(loadProfile)
</script>
