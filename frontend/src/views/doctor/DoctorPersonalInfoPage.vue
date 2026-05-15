<template>
  <el-container class="page-container doctor-dashboard">
    <el-header style="padding:0;height:auto">
      <el-menu mode="vertical" :default-active="activeMenu" router>
        <el-menu-item index="/">首页</el-menu-item>
        <el-menu-item index="/doctor/treatment">就诊安排</el-menu-item>
        <el-menu-item index="/doctor/prescriptions">处方管理</el-menu-item>
        <el-menu-item index="/doctor/drug-orders">药品订单</el-menu-item>
        <el-menu-item index="/doctor/profile">个人信息</el-menu-item>
        <el-menu-item @click="handleLogout">退出登录</el-menu-item>
      </el-menu>
    </el-header>
    <el-main>
      <h3>个人信息</h3>

      <el-card v-if="doctor" style="max-width: 650px" v-loading="loading">
        <!-- 基本信息展示 -->
        <el-descriptions :column="2" border>
          <el-descriptions-item label="账号">
            {{ doctor.account || doctor.doctorId }}
          </el-descriptions-item>
          <el-descriptions-item label="姓名">
            {{ doctor.name }}
          </el-descriptions-item>
          <el-descriptions-item label="性别">
            {{ doctor.gender }}
          </el-descriptions-item>
          <el-descriptions-item label="年龄">
            {{ doctor.age }}
          </el-descriptions-item>
          <el-descriptions-item label="所属科室">
            {{ doctor.departmentName || doctor.department }}
          </el-descriptions-item>
          <el-descriptions-item label="联系方式">
            {{ doctor.contact }}
          </el-descriptions-item>
          <el-descriptions-item label="身份证号码" :span="2">
            {{ maskedIdCard }}
          </el-descriptions-item>
        </el-descriptions>

        <el-divider />

        <!-- 修改联系方式 -->
        <h4>修改联系方式</h4>
        <el-form :model="contactForm" label-width="100px">
          <el-form-item label="新联系方式">
            <el-input v-model="contactForm.newContact" placeholder="输入新的联系电话" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="updatingContact" @click="updateContact">
              保存联系方式
            </el-button>
          </el-form-item>
        </el-form>

        <el-divider />

        <!-- 修改密码 -->
        <h4>修改密码</h4>
        <el-form :model="passwordForm" label-width="100px">
          <el-form-item label="原密码">
            <el-input v-model="passwordForm.oldPassword" type="password" placeholder="请输入原密码" />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="passwordForm.newPassword" type="password" placeholder="请输入新密码" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="updatingPassword" @click="updatePassword">
              修改密码
            </el-button>
          </el-form-item>
        </el-form>

        <el-divider />

        <el-button type="danger" @click="handleLogout">退出登录</el-button>
      </el-card>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { logout } from '../../api/auth'
import * as doctorApi from '../../api/doctor'
import { ElMessage } from 'element-plus'

const router = useRouter()
const activeMenu = ref('/doctor/profile')

const doctor = ref(null)
const loading = ref(false)

const contactForm = ref({ newContact: '' })
const passwordForm = ref({ oldPassword: '', newPassword: '' })
const updatingContact = ref(false)
const updatingPassword = ref(false)

const maskedIdCard = computed(() => {
  const id = doctor.value?.idCard || ''
  if (!id) return ''
  if (id.length <= 4) return id
  // 保留前4位和后4位，中间用星号遮盖
  const head = id.slice(0, 4)
  const tail = id.slice(-4)
  const maskLen = id.length - 8
  return head + '*'.repeat(Math.max(maskLen, 0)) + tail
})

const loadProfile = async () => {
  loading.value = true
  try {
    const res = await doctorApi.getDoctorProfile()
    if (res && res.success) {
      doctor.value = res?.payload?.doctor || null
    } else {
      ElMessage.error(res?.message || '加载个人信息失败')
    }
  } catch (e) {
    ElMessage.error('加载个人信息失败')
  } finally {
    loading.value = false
  }
}

const updateContact = async () => {
  if (!contactForm.value.newContact) {
    ElMessage.warning('请输入新的联系方式')
    return
  }
  updatingContact.value = true
  try {
    const res = await doctorApi.updateDoctorProfile({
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
  } finally {
    updatingContact.value = false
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
  updatingPassword.value = true
  try {
    const res = await doctorApi.updateDoctorProfile({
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
  } finally {
    updatingPassword.value = false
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
.page-container {
  min-height: 100vh;
  background: #f5f7fa;
}
.el-header {
  padding: 0;
}
.el-main {
  padding: 20px;
}
h3 {
  margin-bottom: 20px;
}
h4 {
  font-size: 15px;
  margin-bottom: 12px;
}
</style>
