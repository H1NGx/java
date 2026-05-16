<template>
  <LegacyDoctorLayout active="profile">
    <div id="info">
      <div v-if="doctor" class="d_information">
        <p>账号:{{ doctor.account || doctor.username || doctor.doctorId }}</p>
        <p>姓名:{{ doctor.name }}</p>
        <p>性别:{{ doctor.gender }}</p>
        <p>年龄:{{ doctor.age }}</p>
        <p>所属科室:{{ doctor.departmentName || doctor.department }}</p>
        <p>负责护士:{{ responsibleNurses }}</p>
        <p>身份证号码:{{ maskedIdCard }}</p>
        <p>联系方式:{{ doctor.contact }}</p>

        <form class="profile-form" @submit.prevent="updateContact">
          <input v-model.trim="contactForm.newContact" type="text" placeholder="新的联系方式" name="new_contact" class="frame">
          <input type="submit" value="提交更改" class="button">
        </form>

        <form class="profile-form" @submit.prevent="updatePassword">
          <input v-model="passwordForm.oldPassword" type="password" placeholder="原密码" name="old_password" class="frame">
          <input v-model="passwordForm.newPassword" type="password" placeholder="新的密码" name="password" class="frame">
          <input type="submit" value="提交更改" class="button">
        </form>

        <div class="profile-actions">
          <button type="button" class="button secondary-action" @click="handleLogout">登出</button>
          <button type="button" class="button danger-action" @click="showDeleteDialog">注销账号</button>
        </div>
      </div>
      <div v-else class="d_information">
        <p>加载中...</p>
      </div>
    </div>

    <div v-if="deleteDialogVisible" class="legacy-modal" @click.self="deleteDialogVisible = false">
      <div class="modal-content">
        <button type="button" class="close" @click="deleteDialogVisible = false">&times;</button>
        <h2>确认注销</h2>
        <div class="detail-item" style="color:#c53030;">注销后账号将不能再登录，历史诊疗记录会保留，未完成预约会被取消。</div>
        <form class="profile-form" @submit.prevent="deleteAccount">
          <input v-model="deletePassword" type="password" class="frame" placeholder="请输入登录密码确认">
          <button type="submit" class="button">确认注销</button>
        </form>
      </div>
    </div>
  </LegacyDoctorLayout>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import LegacyDoctorLayout from '../../components/LegacyDoctorLayout.vue'
import { logout } from '../../api/auth'
import * as doctorApi from '../../api/doctor'
import { showFeedback } from '../../utils/feedback'

const router = useRouter()
const doctor = ref(null)
const contactForm = ref({ newContact: '' })
const passwordForm = ref({ oldPassword: '', newPassword: '' })
const deleteDialogVisible = ref(false)
const deletePassword = ref('')

const maskedIdCard = computed(() => {
  const id = doctor.value?.idCard || ''
  if (!id) return ''
  if (id.length <= 8) return id
  return `${id.slice(0, 4)}${'*'.repeat(id.length - 8)}${id.slice(-4)}`
})

const responsibleNurses = computed(() => doctor.value?.nurseNames || '暂无负责护士')

const showNotice = (type, text) => {
  showFeedback(type, text)
}

const loadProfile = async () => {
  const res = await doctorApi.getDoctorProfile()
  if (res?.success) {
    doctor.value = res.payload?.doctor || null
  } else {
    showNotice('error', res?.message || '加载个人信息失败')
  }
}

const updateContact = async () => {
  if (!contactForm.value.newContact) {
    showNotice('error', '请输入新的联系方式')
    return
  }
  const res = await doctorApi.updateDoctorProfile({ newContact: contactForm.value.newContact })
  if (res?.success) {
    showNotice('success', res.message || '联系方式修改成功')
    contactForm.value.newContact = ''
    await loadProfile()
  } else {
    showNotice('error', res?.message || '联系方式修改失败')
  }
}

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

const showDeleteDialog = () => {
  deletePassword.value = ''
  deleteDialogVisible.value = true
}

const deleteAccount = async () => {
  if (!deletePassword.value) {
    showNotice('error', '请输入登录密码')
    return
  }
  const res = await doctorApi.deleteDoctorProfile({ password: deletePassword.value })
  if (res?.success) {
    sessionStorage.clear()
    router.push('/')
  } else {
    showNotice('error', res?.message || '注销失败')
  }
}

const handleLogout = async () => {
  await logout()
  sessionStorage.clear()
  router.push('/')
}

onMounted(loadProfile)
</script>
