<template>
  <el-container class="page-container patient-dashboard">
    <el-header style="padding:0;height:auto">
      <el-menu mode="vertical" :default-active="activeMenu" router>
        <el-menu-item index="/">首页</el-menu-item>
        <el-menu-item index="/patient/appointments">预约管理</el-menu-item>
        <el-menu-item index="/patient/records">医疗记录</el-menu-item>
        <el-menu-item index="/patient/drug-orders">药品管理</el-menu-item>
        <el-menu-item index="/patient/profile">个人信息</el-menu-item>
      </el-menu>
    </el-header>

    <el-main>
      <h3>个人信息</h3>

      <el-card v-if="patient" style="max-width:650px">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="账号">{{ patient.account || patient.username || patient.patientId }}</el-descriptions-item>
          <el-descriptions-item label="姓名">{{ patient.name }}</el-descriptions-item>
          <el-descriptions-item label="性别">{{ patient.gender }}</el-descriptions-item>
          <el-descriptions-item label="年龄">{{ patient.age }}</el-descriptions-item>
          <el-descriptions-item label="身份证号码">{{ maskedIdCard }}</el-descriptions-item>
          <el-descriptions-item label="联系方式">{{ patient.contact }}</el-descriptions-item>
        </el-descriptions>

        <h4 style="margin-top:24px">修改联系方式</h4>
        <el-form :model="contactForm" label-width="100px" @submit.prevent>
          <el-form-item label="新联系方式">
            <el-input v-model="contactForm.newContact" placeholder="请输入新的联系方式" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="updateContact">保存联系方式</el-button>
          </el-form-item>
        </el-form>

        <el-divider />

        <h4>修改密码</h4>
        <el-form :model="passwordForm" label-width="100px" @submit.prevent>
          <el-form-item label="原密码">
            <el-input v-model="passwordForm.oldPassword" type="password" placeholder="请输入原密码" />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="passwordForm.newPassword" type="password" placeholder="请输入新密码" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="updatePassword">修改密码</el-button>
          </el-form-item>
        </el-form>

        <el-divider />

        <div style="display:flex;gap:16px;align-items:center">
          <el-button type="warning" @click="handleLogout">退出登录</el-button>
          <el-button type="danger" @click="showDeleteDialog">注销账号</el-button>
        </div>
      </el-card>

      <el-dialog v-model="deleteDialogVisible" title="确认注销" width="400px">
        <p style="color:red;margin-bottom:16px">注销后所有数据将被删除，不可恢复！</p>
        <el-form @submit.prevent>
          <el-form-item label="登录密码">
            <el-input v-model="deletePassword" type="password" placeholder="请输入登录密码确认" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="deleteDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="deleteAccount">确认注销</el-button>
        </template>
      </el-dialog>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { logout } from '../../api/auth'
import * as patientApi from '../../api/patient'
import { ElMessage } from 'element-plus'

const router = useRouter()
const activeMenu = ref('/patient/profile')
const patient = ref(null)
const contactForm = ref({ newContact: '' })
const passwordForm = ref({ oldPassword: '', newPassword: '' })
const deleteDialogVisible = ref(false)
const deletePassword = ref('')

const maskedIdCard = computed(() => {
  if (!patient.value || !patient.value.idCard) return '--'
  const id = patient.value.idCard
  if (id.length <= 6) return id
  const head = id.slice(0, 3)
  const tail = id.slice(-4)
  const mask = '*'.repeat(id.length - 7)
  return head + mask + tail
})

const loadProfile = async () => {
  try {
    const res = await patientApi.getPatientProfile()
    if (res && res.success) {
      patient.value = res?.payload?.patient || res?.payload || null
    } else {
      ElMessage.error(res?.message || '加载个人信息失败')
    }
  } catch (e) {
    ElMessage.error('加载个人信息失败')
  }
}

const updateContact = async () => {
  if (!contactForm.value.newContact.trim()) {
    ElMessage.warning('请输入新的联系方式')
    return
  }
  try {
    const res = await patientApi.updatePatientProfile({
      newContact: contactForm.value.newContact
    })
    if (res && res.success) {
      ElMessage.success(res?.message || '联系方式更新成功')
      contactForm.value.newContact = ''
      loadProfile()
    } else {
      ElMessage.error(res?.message || '联系方式更新失败')
    }
  } catch (e) {
    ElMessage.error('联系方式更新失败')
  }
}

const updatePassword = async () => {
  if (!passwordForm.value.oldPassword) {
    ElMessage.warning('请输入原密码')
    return
  }
  if (!passwordForm.value.newPassword) {
    ElMessage.warning('请输入新密码')
    return
  }
  try {
    const res = await patientApi.updatePatientProfile({
      oldPassword: passwordForm.value.oldPassword,
      newPassword: passwordForm.value.newPassword
    })
    if (res && res.success) {
      ElMessage.success(res?.message || '密码修改成功')
      passwordForm.value = { oldPassword: '', newPassword: '' }
    } else {
      ElMessage.error(res?.message || '密码修改失败')
    }
  } catch (e) {
    ElMessage.error('密码修改失败')
  }
}

const showDeleteDialog = () => {
  deletePassword.value = ''
  deleteDialogVisible.value = true
}

const deleteAccount = async () => {
  if (!deletePassword.value) {
    ElMessage.warning('请输入登录密码')
    return
  }
  try {
    const res = await patientApi.deletePatientProfile({ password: deletePassword.value })
    if (res && res.success) {
      ElMessage.success(res?.message || '账号已注销')
      sessionStorage.clear()
      router.push('/')
    } else {
      ElMessage.error(res?.message || '注销失败')
    }
  } catch (e) {
    ElMessage.error('注销失败')
  }
}

const handleLogout = async () => {
  await logout()
  sessionStorage.clear()
  router.push('/')
}

onMounted(() => {
  try {
    loadProfile()
  } catch (e) {
    ElMessage.error('页面加载失败')
  }
})
</script>

<style scoped>
.page-container { min-height: 100vh; background: #f5f7fa; }
.el-header { padding: 0; }
.el-main { padding: 20px; }
h3 { margin-bottom: 20px; }
h4 { margin-top: 16px; margin-bottom: 12px; }
</style>
