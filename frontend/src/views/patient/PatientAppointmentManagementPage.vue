<template>
  <LegacyPatientLayout active="appointments">
    <div id="appoint">
      <section class="add_app">
        <div v-if="notice.text" class="msg-box">
          <div class="msg" :class="notice.type">{{ notice.text }}</div>
        </div>

        <form id="appointment-form" @submit.prevent="submitAppointment">
          <p class="p2">预约选择</p>
          <span class="d1">科室</span>
          <select id="department-select" v-model="selectedDept" class="drop1" name="department" @change="onDeptChange">
            <option disabled value="">请选择科室</option>
            <option v-for="dep in departments" :key="dep.departmentId" :value="dep.departmentId">
              {{ dep.name }}
            </option>
          </select>

          <span class="d2">医生</span>
          <select id="doctor-select" v-model="selectedDoctor" class="drop2" name="doctor" @change="clearNotice">
            <option disabled value="">请选择医生</option>
            <option v-for="doc in doctors" :key="doc.doctorId" :value="doc.doctorId">
              {{ doc.name }}
            </option>
          </select>

          <span id="selected-label" class="d5">已选择：{{ selectedLabel }}</span>
          <span class="d4">日期</span>
          <input v-model="appointmentDate" class="d3" name="date1" type="date">
          <input id="add" :disabled="submitting" type="submit" :value="submitting ? '新增中' : '新增'">
        </form>
      </section>

      <section class="content1">
        <p class="p2">我的预约</p>
        <div class="appointments-scroll">
          <table class="table appointments-table">
            <thead>
              <tr>
                <th class="t2">预约号</th>
                <th class="t2">科室</th>
                <th class="t2">医生</th>
                <th class="t4">地址</th>
                <th class="t2">预约日期</th>
                <th class="t2">状态</th>
                <th class="t2">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="appointment in appointments" :key="appointment.appointmentId">
                <td class="t2">{{ appointment.appointmentId }}</td>
                <td class="t2">{{ appointment.departmentName || appointment.departmentId }}</td>
                <td class="t2">{{ appointment.doctorName || appointment.doctorId }}</td>
                <td class="t4">{{ appointment.departmentLocation || appointment.location || '--' }}</td>
                <td class="t2">{{ formatDate(appointment.appointmentDate) }}</td>
                <td class="t2">{{ appointment.status }}</td>
                <td class="t2">
                  <input
                    v-if="appointment.status === '待就诊'"
                    id="del"
                    type="button"
                    value="取消预约"
                    @click="cancelAppointment(appointment)"
                  >
                  <input
                    v-else
                    id="del"
                    type="button"
                    value="删除"
                    @click="deleteAppointment(appointment)"
                  >
                </td>
              </tr>
              <tr v-if="!loading && appointments.length === 0">
                <td class="appointment-empty" colspan="7">暂无预约记录</td>
              </tr>
              <tr v-if="loading">
                <td class="appointment-empty" colspan="7">加载中...</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>
  </LegacyPatientLayout>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import LegacyPatientLayout from '../../components/LegacyPatientLayout.vue'
import { getDepartments, getDoctors } from '../../api/auth'
import * as patientApi from '../../api/patient'

const departments = ref([])
const doctors = ref([])
const appointments = ref([])
const loading = ref(false)
const submitting = ref(false)
const selectedDept = ref('')
const selectedDoctor = ref('')
const appointmentDate = ref('')
const notice = ref({ type: '', text: '' })

const selectedLabel = computed(() => {
  const dep = departments.value.find(item => String(item.departmentId) === String(selectedDept.value))
  const doc = doctors.value.find(item => String(item.doctorId) === String(selectedDoctor.value))
  return `${dep?.name || ''} ${doc?.name || ''}`.trim()
})

const showNotice = (type, text) => {
  notice.value = { type, text }
}

const clearNotice = () => {
  notice.value = { type: '', text: '' }
}

const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

const loadAppointments = async () => {
  loading.value = true
  try {
    const res = await patientApi.getPatientAppointments()
    if (res?.success) {
      appointments.value = res.payload?.appointments || []
    } else {
      showNotice('error', res?.message || '预约记录加载失败')
    }
  } finally {
    loading.value = false
  }
}

const loadDepartments = async () => {
  const res = await getDepartments()
  departments.value = Array.isArray(res) ? res : []
  if (!selectedDept.value && departments.value.length) {
    selectedDept.value = departments.value[0].departmentId
    await onDeptChange()
  }
}

const onDeptChange = async () => {
  clearNotice()
  selectedDoctor.value = ''
  if (!selectedDept.value) {
    doctors.value = []
    return
  }
  const res = await getDoctors(selectedDept.value)
  doctors.value = Array.isArray(res) ? res : []
  if (doctors.value.length) selectedDoctor.value = doctors.value[0].doctorId
}

const submitAppointment = async () => {
  if (!selectedDept.value || !selectedDoctor.value || !appointmentDate.value) {
    showNotice('error', '请完整选择科室、医生和预约日期')
    return
  }
  submitting.value = true
  try {
    const res = await patientApi.createAppointment({
      departmentId: selectedDept.value,
      doctorId: selectedDoctor.value,
      appointmentDate: `${appointmentDate.value} 23:59:59`
    })
    if (res?.success) {
      showNotice('info', res.message || '预约成功')
      await loadAppointments()
    } else {
      showNotice('error', res?.message || '预约失败')
    }
  } finally {
    submitting.value = false
  }
}

const cancelAppointment = async (appointment) => {
  try {
    await ElMessageBox.confirm('确认取消此预约？', '取消预约', { type: 'warning' })
  } catch {
    return
  }
  const res = await patientApi.cancelAppointment(appointment.appointmentId)
  if (res?.success) {
    showNotice('info', res.message || '取消成功')
    await loadAppointments()
  } else {
    showNotice('error', res?.message || '取消失败')
  }
}

const deleteAppointment = async (appointment) => {
  try {
    await ElMessageBox.confirm('确认删除此预约记录？', '删除预约', { type: 'warning' })
  } catch {
    return
  }
  const res = await patientApi.deleteAppointment(appointment.appointmentId)
  if (res?.success) {
    ElMessage.success(res.message || '删除成功')
    await loadAppointments()
  } else {
    showNotice('error', res?.message || '删除失败')
  }
}

onMounted(async () => {
  await Promise.all([loadDepartments(), loadAppointments()])
})
</script>
