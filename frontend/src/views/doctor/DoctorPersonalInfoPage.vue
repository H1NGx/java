<template>
  <LegacyDoctorLayout active="profile">
    <div v-if="notice.text" class="flash-messages">
      <div class="flash-message" :class="notice.type">{{ notice.text }}</div>
    </div>

    <div id="info">
      <div v-if="doctor" class="d_information">
        <p>账号:{{ doctor.account || doctor.username || doctor.doctorId }}</p>
        <p>姓名:{{ doctor.name }}</p>
        <p>性别:{{ doctor.gender }}</p>
        <p>年龄:{{ doctor.age }}</p>
        <p>所属科室:{{ doctor.departmentName || doctor.department }}</p>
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
          <input type="button" value="登出" class="button" @click="handleLogout">
        </form>
      </div>
      <div v-else class="d_information">
        <p>加载中...</p>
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

const router = useRouter()
const doctor = ref(null)
const contactForm = ref({ newContact: '' })
const passwordForm = ref({ oldPassword: '', newPassword: '' })
const notice = ref({ type: '', text: '' })

const maskedIdCard = computed(() => {
  const id = doctor.value?.idCard || ''
  if (!id) return ''
  if (id.length <= 8) return id
  return `${id.slice(0, 4)}${'*'.repeat(id.length - 8)}${id.slice(-4)}`
})

const showNotice = (type, text) => {
  notice.value = { type, text }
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

const handleLogout = async () => {
  await logout()
  sessionStorage.clear()
  router.push('/')
}

onMounted(loadProfile)
</script>
