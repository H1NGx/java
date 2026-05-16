<template>
  <LegacyPatientLayout active="appointments">
    <div id="appoint">
      <section class="add_app">
        <div v-if="notice.text" class="msg-box">
          <div class="msg" :class="notice.type">{{ notice.text }}</div>
        </div>

        <form id="appointment-form" @submit.prevent="submitAppointment">
          <p class="p2">预约选择</p>
          <div class="appointment-control-row">
            <label class="appointment-field appointment-dept-field">
              <span>科室</span>
              <select id="department-select" v-model="selectedDept" class="drop1" name="department" @change="onDeptChange">
                <option disabled value="">请选择科室</option>
                <option v-for="dep in departments" :key="dep.departmentId" :value="dep.departmentId">
                  {{ dep.name }}
                </option>
              </select>
            </label>

            <label class="appointment-field appointment-doctor-field">
              <span>医生</span>
              <select id="doctor-select" v-model="selectedDoctor" class="drop2" name="doctor" @change="clearNotice">
                <option disabled value="">请选择医生</option>
                <option v-for="doc in doctors" :key="doc.doctorId" :value="doc.doctorId">
                  {{ doc.name }}
                </option>
              </select>
            </label>

            <span id="selected-label" class="appointment-selected">已选择：{{ selectedLabel || '未选择' }}</span>

            <label class="appointment-field appointment-date-field">
              <span>日期</span>
              <input v-model="appointmentDate" class="d3" name="date1" type="date" :min="todayDate">
            </label>

            <label class="appointment-field appointment-time-field">
              <span>时间</span>
              <select v-model="appointmentTime" class="d3 appointment-time-select">
                <option v-for="time in timeOptions" :key="time" :value="time">{{ time }}</option>
              </select>
            </label>

            <input id="add" class="appointment-submit-btn" :disabled="submitting || !timeOptions.length" type="submit" :value="submitting ? '新增中' : '新增'">
          </div>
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
              <tr v-for="appointment in pagedAppointments" :key="appointment.appointmentId">
                <td class="t2">{{ appointment.appointmentId }}</td>
                <td class="t2">{{ appointment.departmentName || appointment.departmentId }}</td>
                <td class="t2">{{ appointment.doctorName || appointment.doctorId }}</td>
                <td class="t4">{{ appointment.departmentLocation || appointment.location || '--' }}</td>
                <td class="t2">{{ formatDate(appointment.appointmentDate) }}</td>
                <td class="t2">{{ appointment.status }}</td>
                <td class="t2">
                  <div class="inline-row-actions">
                    <input
                      v-if="canCheckIn(appointment)"
                      class="button"
                      type="button"
                      value="签到"
                      @click="checkInAppointment(appointment)"
                    >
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
                  </div>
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
        <div class="legacy-pagination">
          <el-pagination
            v-model:current-page="pagination.currentPage"
            v-model:page-size="pagination.pageSize"
            :page-sizes="[10, 15, 20]"
            :total="appointments.length"
            layout="total, sizes, prev, pager, next"
            background
            @size-change="pagination.currentPage = 1"
          />
        </div>
      </section>
    </div>
  </LegacyPatientLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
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
const BUSINESS_START = '08:00'
const BUSINESS_END = '17:30'
const TODAY_END = '23:30'
const SLOT_MINUTES = 30
const toDateInputValue = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}
const todayDate = toDateInputValue(new Date())
const appointmentDate = ref(todayDate)
const appointmentTime = ref('')
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
const notice = ref({ type: '', text: '' })

const selectedLabel = computed(() => {
  const dep = departments.value.find(item => String(item.departmentId) === String(selectedDept.value))
  const doc = doctors.value.find(item => String(item.doctorId) === String(selectedDoctor.value))
  return `${dep?.name || ''} ${doc?.name || ''}`.trim()
})

const pagedAppointments = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return appointments.value.slice(start, start + pagination.pageSize)
})

const timeToMinutes = (time) => {
  const [hour, minute] = time.split(':').map(Number)
  return hour * 60 + minute
}

const minutesToTime = (minutes) => {
  const hour = String(Math.floor(minutes / 60)).padStart(2, '0')
  const minute = String(minutes % 60).padStart(2, '0')
  return `${hour}:${minute}`
}

const buildTimeSlots = (endTime) => {
  const slots = []
  for (let minute = timeToMinutes(BUSINESS_START); minute <= timeToMinutes(endTime); minute += SLOT_MINUTES) {
    slots.push(minutesToTime(minute))
  }
  return slots
}

const allTimeSlots = computed(() => {
  return buildTimeSlots(BUSINESS_END)
})

const minTodayTime = computed(() => {
  const now = new Date()
  const current = now.getHours() * 60 + now.getMinutes()
  const nextSlot = Math.ceil((current + 1) / SLOT_MINUTES) * SLOT_MINUTES
  return minutesToTime(Math.max(timeToMinutes(BUSINESS_START), nextSlot))
})

const timeOptions = computed(() => {
  if (appointmentDate.value !== todayDate) return allTimeSlots.value
  const minMinutes = timeToMinutes(minTodayTime.value)
  return buildTimeSlots(TODAY_END).filter(time => timeToMinutes(time) >= minMinutes)
})

const buildAppointmentDateTime = () => {
  const [year, month, day] = appointmentDate.value.split('-').map(Number)
  const [hour, minute] = appointmentTime.value.split(':').map(Number)
  return new Date(year, month - 1, day, hour, minute, 0)
}

const ensureValidAppointmentTime = () => {
  if (!timeOptions.value.length) {
    const tomorrow = new Date()
    tomorrow.setDate(tomorrow.getDate() + 1)
    appointmentDate.value = toDateInputValue(tomorrow)
    appointmentTime.value = BUSINESS_START
    return
  }
  if (!appointmentTime.value || !timeOptions.value.includes(appointmentTime.value)) {
    appointmentTime.value = timeOptions.value[0]
  }
}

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

const isToday = (value) => {
  return value ? String(value).slice(0, 10) === todayDate : false
}

const canCheckIn = (appointment) => {
  return appointment.status === '待就诊' && isToday(appointment.appointmentDate)
}

const loadAppointments = async () => {
  loading.value = true
  try {
    const res = await patientApi.getPatientAppointments()
    if (res?.success) {
      appointments.value = res.payload?.appointments || []
      pagination.currentPage = 1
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
  ensureValidAppointmentTime()
  if (!selectedDept.value || !selectedDoctor.value || !appointmentDate.value || !appointmentTime.value) {
    showNotice('error', '请完整选择科室、医生、预约日期和时间')
    return
  }
  if (appointmentDate.value < todayDate) {
    showNotice('error', '只能预约今天及以后的日期')
    return
  }
  if (buildAppointmentDateTime().getTime() < Date.now()) {
    showNotice('error', '不能预约过去的时间')
    return
  }
  submitting.value = true
  try {
    const res = await patientApi.createAppointment({
      departmentId: selectedDept.value,
      doctorId: selectedDoctor.value,
      appointmentDate: `${appointmentDate.value} ${appointmentTime.value}:00`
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

const checkInAppointment = async (appointment) => {
  const res = await patientApi.checkInAppointment(appointment.appointmentId)
  if (res?.success) {
    showNotice('info', res.message || '签到成功')
    await loadAppointments()
  } else {
    showNotice('error', res?.message || '签到失败')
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
  ensureValidAppointmentTime()
  await Promise.all([loadDepartments(), loadAppointments()])
})

watch(appointmentDate, ensureValidAppointmentTime)
</script>
