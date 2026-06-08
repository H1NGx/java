<template>
  <!-- 医生个人信息页面：展示个人信息，修改联系方式/密码，登出/注销账号 -->
  <LegacyDoctorLayout active="profile">
    <div id="info">
      <!-- 医生信息卡片：有数据时显示，否则显示加载中 -->
      <div v-if="doctor" class="d_information">
        <!-- 基本信息展示：账号、姓名、性别、年龄、科室、负责护士、身份证（脱敏）、联系方式 -->
        <p>账号:{{ doctor.account || doctor.username || doctor.doctorId }}</p>
        <p>姓名:{{ doctor.name }}</p>
        <p>性别:{{ doctor.gender }}</p>
        <p>年龄:{{ doctor.age }}</p>
        <p>所属科室:{{ doctor.departmentName || doctor.department }}</p>
        <p>负责护士:{{ responsibleNurses }}</p>
        <p>身份证号码:{{ maskedIdCard }}</p>
        <p>联系方式:{{ doctor.contact }}</p>

        <!-- 修改联系方式表单：输入新联系方式，提交触发 updateContact -->
        <form class="profile-form" @submit.prevent="updateContact">
          <input v-model.trim="contactForm.newContact" type="text" placeholder="新的联系方式" name="new_contact" class="frame">
          <input type="submit" value="提交更改" class="button">
        </form>

        <!-- 修改密码表单：输入原密码和新密码，提交触发 updatePassword -->
        <form class="profile-form" @submit.prevent="updatePassword">
          <input v-model="passwordForm.oldPassword" type="password" placeholder="原密码" name="old_password" class="frame">
          <input v-model="passwordForm.newPassword" type="password" placeholder="新的密码" name="password" class="frame">
          <input type="submit" value="提交更改" class="button">
        </form>

        <!-- 操作按钮区：登出 和 注销账号 -->
        <div class="profile-actions">
          <button type="button" class="button secondary-action" @click="handleLogout">登出</button>
          <button type="button" class="button danger-action" @click="showDeleteDialog">注销账号</button>
        </div>
      </div>
      <!-- 加载中状态 -->
      <div v-else class="d_information">
        <p>加载中...</p>
      </div>
    </div>

    <!-- ========== 注销账号确认弹窗：需要输入密码确认 ========== -->
    <div v-if="deleteDialogVisible" class="legacy-modal" @click.self="deleteDialogVisible = false">
      <div class="modal-content">
        <!-- 关闭按钮 -->
        <button type="button" class="close" @click="deleteDialogVisible = false">&times;</button>
        <h2>确认注销</h2>
        <!-- 注销警告提示 -->
        <div class="detail-item" style="color:#c53030;">注销后账号将不能再登录，历史诊疗记录会保留，未完成预约会被取消。</div>
        <!-- 注销确认表单：输入密码后提交触发 deleteAccount -->
        <form class="profile-form" @submit.prevent="deleteAccount">
          <input v-model="deletePassword" type="password" class="frame" placeholder="请输入登录密码确认">
          <button type="submit" class="button">确认注销</button>
        </form>
      </div>
    </div>
  </LegacyDoctorLayout>
</template>

<script setup>
/**
 * 医生个人信息页面
 * 功能：展示医生个人基本信息、修改联系方式、修改密码、登出、注销账号
 * 身份证信息自动脱敏显示（中间用 * 号替代）
 * 数据流：onMounted 时加载个人信息，修改操作后自动刷新
 * API 交互：通过 doctorApi 获取/更新个人信息；通过 auth.logout 执行登出
 */
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router' // Vue Router 路由实例，用于页面跳转
import LegacyDoctorLayout from '../../components/LegacyDoctorLayout.vue'
import { logout } from '../../api/auth' // 认证相关 API：登出
import * as doctorApi from '../../api/doctor' // 医生相关 API
import { showFeedback } from '../../utils/feedback'

/** VueRouter 路由实例 */
const router = useRouter()
/** 医生个人信息对象 */
const doctor = ref(null)
/** 联系方式修改表单 */
const contactForm = ref({ newContact: '' })
/** 密码修改表单 */
const passwordForm = ref({ oldPassword: '', newPassword: '' })
/** 注销弹窗是否可见 */
const deleteDialogVisible = ref(false)
/** 注销密码输入 */
const deletePassword = ref('')

// ==================== 计算属性 ====================

/**
 * 身份证号脱敏显示：保留前4位和后4位，中间用 * 号替代
 * 例：110101199001011234 -> 1101********1234
 * 若长度 <= 8 则原样显示（避免异常情况）
 */
const maskedIdCard = computed(() => {
  const id = doctor.value?.idCard || ''
  if (!id) return ''
  if (id.length <= 8) return id
  return `${id.slice(0, 4)}${'*'.repeat(id.length - 8)}${id.slice(-4)}`
})

/**
 * 负责护士名称列表（从个人信息中提取）
 */
const responsibleNurses = computed(() => doctor.value?.nurseNames || '暂无负责护士')

/**
 * 显示提示消息
 * @param {'success'|'error'|'info'|'warning'} type - 消息类型
 * @param {string} text - 消息文本
 */
const showNotice = (type, text) => {
  showFeedback(type, text)
}

// ==================== API 交互函数 ====================

/**
 * 加载医生个人信息：调用 doctorApi.getDoctorProfile 接口
 * 成功后将医生信息写入 doctor ref
 */
const loadProfile = async () => {
  const res = await doctorApi.getDoctorProfile()
  if (res?.success) {
    doctor.value = res.payload?.doctor || null
  } else {
    showNotice('error', res?.message || '加载个人信息失败')
  }
}

/**
 * 修改联系方式：调用 doctorApi.updateDoctorProfile 接口
 * 提交前校验输入不为空
 * 成功则清空输入并重新加载个人信息
 */
const updateContact = async () => {
  if (!contactForm.value.newContact) {
    showNotice('error', '请输入新的联系方式')
    return
  }
  const res = await doctorApi.updateDoctorProfile({ newContact: contactForm.value.newContact })
  if (res?.success) {
    showNotice('success', res.message || '联系方式修改成功')
    contactForm.value.newContact = ''
    await loadProfile() // 刷新页面显示
  } else {
    showNotice('error', res?.message || '联系方式修改失败')
  }
}

/**
 * 修改密码：调用 doctorApi.updateDoctorProfile 接口
 * 提交前校验原密码和新密码均不为空
 * 成功则清空表单，失败保留输入以便重试
 */
const updatePassword = async () => {
  if (!passwordForm.value.oldPassword || !passwordForm.value.newPassword) {
    showNotice('error', '请输入原密码和新密码')
    return
  }
  const res = await doctorApi.updateDoctorProfile({ ...passwordForm.value })
  if (res?.success) {
    showNotice('success', res.message || '密码修改成功')
    passwordForm.value = { oldPassword: '', newPassword: '' }
  } else {
    showNotice('error', res?.message || '密码修改失败')
  }
}

/**
 * 显示注销确认弹窗：重置密码输入框
 */
const showDeleteDialog = () => {
  deletePassword.value = ''
  deleteDialogVisible.value = true
}

/**
 * 注销账号：调用 doctorApi.deleteDoctorProfile 接口
 * 提交前校验密码不为空
 * 成功则清空 sessionStorage 并跳转到首页（登录页）
 */
const deleteAccount = async () => {
  if (!deletePassword.value) {
    showNotice('error', '请输入登录密码')
    return
  }
  const res = await doctorApi.deleteDoctorProfile({ password: deletePassword.value })
  if (res?.success) {
    sessionStorage.clear() // 清除所有本地会话数据
    router.push('/') // 跳转到首页
  } else {
    showNotice('error', res?.message || '注销失败')
  }
}

/**
 * 处理登出：调用 auth.logout 接口，清空 sessionStorage，跳转到首页
 */
const handleLogout = async () => {
  await logout()
  sessionStorage.clear()
  router.push('/')
}

/**
 * 组件挂载生命周期：加载个人信息
 */
onMounted(loadProfile)
</script>
