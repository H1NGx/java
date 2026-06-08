<!--
  患者预约管理页面 (PatientAppointmentManagementPage)
  -----------------------------------------------------------
  组件用途：患者端的核心页面之一，实现预约的创建、查看、签到、取消和删除全流程管理。
  布局结构：使用 LegacyPatientLayout 布局组件包裹，通过 active="appointments" 高亮当前导航项。

  模板结构概览：
  - 上部预约表单区 (.add_app)：科室选择 -> 医生选择 -> 日期选择 -> 时间选择 -> 提交按钮
  - 下部预约列表区 (.content1)：表格展示预约记录 + Element Plus 分页组件

  数据流向：
  - 科室列表 (departments) -> 医生列表 (doctors) -> 预约提交 -> 预约列表 (appointments)
  - 科室变更 (onDeptChange) 联动医生下拉框刷新
  - 日期变更 (watch appointmentDate) 联动时间选项刷新
  - 预约提交成功后自动刷新预约列表 (loadAppointments)

  API 交互：
  - getDepartments() / getDoctors()：来自 auth 模块，加载科室和医生选项
  - patientApi.createAppointment()：创建新预约
  - patientApi.getPatientAppointments()：获取当前患者的预约列表
  - patientApi.checkInAppointment()：签到预约
  - patientApi.cancelAppointment()：取消预约
  - patientApi.deleteAppointment()：删除预约记录
-->
<template>
  <!-- LegacyPatientLayout：患者端统一布局，active 属性控制导航高亮 -->
  <LegacyPatientLayout active="appointments">
    <div id="appoint">
      <!-- ==================== 预约表单区域 ==================== -->
      <section class="add_app">
        <!-- 表单，@submit.prevent 阻止默认提交行为，改用 submitAppointment 方法 -->
        <form id="appointment-form" @submit.prevent="submitAppointment">
          <p class="p2">预约选择</p>
          <div class="appointment-control-row">
            <!-- 科室下拉：绑定 selectedDept，change 事件触发 onDeptChange 联动加载医生名单 -->
            <label class="appointment-field appointment-dept-field">
              <span>科室</span>
              <select id="department-select" v-model="selectedDept" class="drop1" name="department" @change="onDeptChange">
                <option disabled value="">请选择科室</option>
                <option v-for="dep in departments" :key="dep.departmentId" :value="dep.departmentId">
                  {{ dep.name }}
                </option>
              </select>
            </label>

            <!-- 医生下拉：绑定 selectedDoctor，change 事件清除通知 -->
            <label class="appointment-field appointment-doctor-field">
              <span>医生</span>
              <select id="doctor-select" v-model="selectedDoctor" class="drop2" name="doctor" @change="clearNotice">
                <option disabled value="">请选择医生</option>
                <option v-for="doc in doctors" :key="doc.doctorId" :value="doc.doctorId">
                  {{ doc.name }}
                </option>
              </select>
            </label>

            <!-- 日期选择：绑定 appointmentDate，min 属性限制最小可选日期为今天 -->
            <label class="appointment-field appointment-date-field">
              <span>日期</span>
              <input v-model="appointmentDate" class="d3" name="date1" type="date" :min="todayDate">
            </label>

            <!-- 时间选择：绑定 appointmentTime，选项由 timeOptions 计算属性动态生成 -->
            <label class="appointment-field appointment-time-field">
              <span>时间</span>
              <select v-model="appointmentTime" class="d3 appointment-time-select">
                <option v-for="time in timeOptions" :key="time" :value="time">{{ time }}</option>
              </select>
            </label>

            <!-- 提交按钮：submitting 为 true 时禁用并显示"新增中"，timeOptions 为空时也禁用 -->
            <button id="add" class="appointment-submit-btn" :disabled="submitting || !timeOptions.length" type="submit">
              {{ submitting ? '新增中' : '新增预约' }}
            </button>
          </div>
        </form>
      </section>

      <!-- ==================== 预约列表区域 ==================== -->
      <section class="content1">
        <p class="p2">我的预约</p>
        <!-- 可滚动区域包裹表格 -->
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
              <!-- 遍历当前分页的预约数据 pagedAppointments -->
              <tr v-for="appointment in pagedAppointments" :key="appointment.appointmentId">
                <td class="t2">{{ appointment.appointmentId }}</td>
                <td class="t2">{{ appointment.departmentName || appointment.departmentId }}</td>
                <td class="t2">{{ appointment.doctorName || appointment.doctorId }}</td>
                <!-- 就诊地址：优先展示 departmentLocation，其次 location，都无则显示 '--' -->
                <td class="t4">{{ appointment.departmentLocation || appointment.location || '--' }}</td>
                <td class="t2">{{ formatDate(appointment.appointmentDate) }}</td>
                <td class="t2">{{ appointment.status }}</td>
                <td class="t2">
                  <div class="inline-row-actions">
                    <!-- 签到按钮：仅当预约状态为"待就诊"且预约日期为今天时显示 -->
                    <input
                      v-if="canCheckIn(appointment)"
                      class="button"
                      type="button"
                      value="签到"
                      @click="checkInAppointment(appointment)"
                    >
                    <!-- 待就诊状态显示"取消预约"按钮 -->
                    <input
                      v-if="appointment.status === '待就诊'"
                      id="del"
                      type="button"
                      value="取消预约"
                      @click="cancelAppointment(appointment)"
                    >
                    <!-- 非待就诊状态（如已取消、已完成）显示"删除"按钮 -->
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
              <!-- 空状态提示：非加载中且无数据时展示 -->
              <tr v-if="!loading && appointments.length === 0">
                <td class="appointment-empty" colspan="7">暂无预约记录</td>
              </tr>
              <!-- 加载状态提示 -->
              <tr v-if="loading">
                <td class="appointment-empty" colspan="7">加载中...</td>
              </tr>
            </tbody>
          </table>
        </div>
        <!-- Element Plus 分页组件：支持每页 10/15/20 条切换，size-change 时回到第一页 -->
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
import { ElMessageBox } from 'element-plus'
import LegacyPatientLayout from '../../components/LegacyPatientLayout.vue'
import { getDepartments, getDoctors } from '../../api/auth'
import * as patientApi from '../../api/patient'
import { showFeedback } from '../../utils/feedback'

// ==================== 响应式状态 ====================

/** 科室列表数据 */
const departments = ref([])
/** 当前选中科室的医生列表 */
const doctors = ref([])
/** 患者的预约列表 */
const appointments = ref([])
/** 表格加载状态 */
const loading = ref(false)
/** 提交按钮的加载状态 */
const submitting = ref(false)
/** 当前选中的科室 ID */
const selectedDept = ref('')
/** 当前选中的医生 ID */
const selectedDoctor = ref('')
/** 营业开始时间 (08:00) */
const BUSINESS_START = '08:00'
/** 营业结束时间 (17:30) */
const BUSINESS_END = '17:30'
/** 当天可预约截止时间 (23:30) */
const TODAY_END = '23:30'
/** 每个预约时段的分钟间隔 (30 分钟) */
const SLOT_MINUTES = 30

/**
 * 将 Date 对象转换为 HTML date input 所需的 yyyy-MM-dd 格式字符串
 * @param {Date} date - 要转换的日期对象
 * @returns {string} yyyy-MM-dd 格式的日期字符串
 */
const toDateInputValue = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}
/** 今天的日期字符串，用于 date input 的 min 属性限制 */
const todayDate = toDateInputValue(new Date())
/** 用户选择的预约日期，默认为今天 */
const appointmentDate = ref(todayDate)
/** 用户选择的预约时间 */
const appointmentTime = ref('')

/** 分页状态：当前页码和每页条数 */
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})

// ==================== 计算属性 ====================

/**
 * 根据分页状态从完整 appointments 数组中切片出当前页数据
 * @returns {Array} 当前页的预约记录数组
 */
const pagedAppointments = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return appointments.value.slice(start, start + pagination.pageSize)
})

/**
 * 将 HH:mm 格式的时间字符串转换为从 00:00 开始的分钟数
 * @param {string} time - HH:mm 格式的时间字符串
 * @returns {number} 总分钟数
 */
const timeToMinutes = (time) => {
  const [hour, minute] = time.split(':').map(Number)
  return hour * 60 + minute
}

/**
 * 将分钟数转换回 HH:mm 格式字符串
 * @param {number} minutes - 总分钟数
 * @returns {string} HH:mm 格式的时间字符串
 */
const minutesToTime = (minutes) => {
  const hour = String(Math.floor(minutes / 60)).padStart(2, '0')
  const minute = String(minutes % 60).padStart(2, '0')
  return `${hour}:${minute}`
}

/**
 * 从营业开始时间 (BUSINESS_START) 起，以 SLOT_MINUTES 为间隔生成时间槽列表
 * @param {string} endTime - 结束时间 HH:mm 格式
 * @returns {string[]} 时间选项数组
 */
const buildTimeSlots = (endTime) => {
  const slots = []
  for (let minute = timeToMinutes(BUSINESS_START); minute <= timeToMinutes(endTime); minute += SLOT_MINUTES) {
    slots.push(minutesToTime(minute))
  }
  return slots
}

/**
 * 非今天日期的完整时间槽列表（08:00 - 17:30，间隔 30 分钟）
 * @returns {string[]} 全天可预约时间列表
 */
const allTimeSlots = computed(() => {
  return buildTimeSlots(BUSINESS_END)
})

/**
 * 今天的最小可选时间：基于当前时间向上取整到下一个时间槽
 * 例如当前 10:05 则最小可选时间为 10:30
 * @returns {string} 今天的最小可选时间 HH:mm
 */
const minTodayTime = computed(() => {
  const now = new Date()
  const current = now.getHours() * 60 + now.getMinutes()
  const nextSlot = Math.ceil((current + 1) / SLOT_MINUTES) * SLOT_MINUTES
  return minutesToTime(Math.max(timeToMinutes(BUSINESS_START), nextSlot))
})

/**
 * 根据选择的日期动态生成可用的时间选项
 * - 非今天日期：返回全部营业时间槽 (08:00-17:30)
 * - 今天日期：从当前时间后的下一个槽位到 23:30
 * @returns {string[]} 可用时间选项数组
 */
const timeOptions = computed(() => {
  if (appointmentDate.value !== todayDate) return allTimeSlots.value
  const minMinutes = timeToMinutes(minTodayTime.value)
  return buildTimeSlots(TODAY_END).filter(time => timeToMinutes(time) >= minMinutes)
})

// ==================== 工具函数 ====================

/**
 * 将表单中的日期和时间拼接为 JavaScript Date 对象
 * @returns {Date} 预约的完整日期时间对象
 */
const buildAppointmentDateTime = () => {
  const [year, month, day] = appointmentDate.value.split('-').map(Number)
  const [hour, minute] = appointmentTime.value.split(':').map(Number)
  return new Date(year, month - 1, day, hour, minute, 0)
}

/**
 * 确保当前预约时间是有效的：
 * - 如果今天已无可用时间槽，自动切换到明天的第一个槽位
 * - 如果当前时间选项不在可选列表中，自动选中第一个
 */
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

/**
 * 显示用户反馈通知（成功/错误）
 * @param {string} type - 反馈类型 ('success' | 'error' | 'info')
 * @param {string} text - 反馈文本内容
 */
const showNotice = (type, text) => {
  showFeedback(type, text)
}

/** 清除通知（预留函数，当前为空实现） */
const clearNotice = () => {}

/**
 * 格式化日期字段，将 ISO 字符串中的 T 替换为空格并截取前 19 位
 * @param {*} value - 日期原始值
 * @returns {string} 格式化的日期字符串
 */
const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

/**
 * 判断日期值是否属于今天
 * @param {*} value - 日期原始值
 * @returns {boolean} 是否今天
 */
const isToday = (value) => {
  return value ? String(value).slice(0, 10) === todayDate : false
}

/**
 * 判断预约是否可以签到：状态为"待就诊"且日期为今天
 * @param {Object} appointment - 预约对象
 * @returns {boolean} 是否可以签到
 */
const canCheckIn = (appointment) => {
  return appointment.status === '待就诊' && isToday(appointment.appointmentDate)
}

// ==================== 数据加载函数 ====================

/**
 * 加载当前患者的预约列表
 * 调用 patientApi.getPatientAppointments() API
 * 成功后将数据写入 appointments，失败则展示错误提示
 * @returns {Promise<void>}
 */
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

/**
 * 加载所有科室列表
 * 调用 getDepartments() API
 * 如果当前未选中科室，自动选中第一个科室并触发 onDeptChange 加载其医生列表
 * @returns {Promise<void>}
 */
const loadDepartments = async () => {
  const res = await getDepartments()
  departments.value = Array.isArray(res) ? res : []
  if (!selectedDept.value && departments.value.length) {
    selectedDept.value = departments.value[0].departmentId
    await onDeptChange()
  }
}

// ==================== 交互事件处理 ====================

/**
 * 科室变更事件处理：清空医生选择，重新加载该科室的医生列表
 * 选择新科室后，自动选中第一位医生
 * @returns {Promise<void>}
 */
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

/**
 * 提交预约表单
 * 校验：科室/医生/日期/时间完整性、日期不早于今天、时间不早于当前时刻
 * 校验通过后调用 patientApi.createAppointment() API
 * 成功后提示并刷新预约列表
 * @returns {Promise<void>}
 */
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

/**
 * 预约签到：调用 patientApi.checkInAppointment() API
 * @param {Object} appointment - 预约对象
 * @returns {Promise<void>}
 */
const checkInAppointment = async (appointment) => {
  const res = await patientApi.checkInAppointment(appointment.appointmentId)
  if (res?.success) {
    showNotice('info', res.message || '签到成功')
    await loadAppointments()
  } else {
    showNotice('error', res?.message || '签到失败')
  }
}

/**
 * 取消预约：
 * 1. 弹出 ElMessageBox 确认对话框
 * 2. 用户确认后调用 patientApi.cancelAppointment() API
 * 3. 成功后刷新预约列表
 * @param {Object} appointment - 预约对象
 * @returns {Promise<void>}
 */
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

/**
 * 删除预约记录：
 * 1. 弹出 ElMessageBox 确认对话框
 * 2. 用户确认后调用 patientApi.deleteAppointment() API
 * 3. 成功后刷新预约列表
 * @param {Object} appointment - 预约对象
 * @returns {Promise<void>}
 */
const deleteAppointment = async (appointment) => {
  try {
    await ElMessageBox.confirm('确认删除此预约记录？', '删除预约', { type: 'warning' })
  } catch {
    return
  }
  const res = await patientApi.deleteAppointment(appointment.appointmentId)
  if (res?.success) {
    showNotice('success', res.message || '删除成功')
    await loadAppointments()
  } else {
    showNotice('error', res?.message || '删除失败')
  }
}

// ==================== 生命周期 ====================

/**
 * 组件挂载时：
 * 1. 确保时间选项有效（防止在凌晨等无可用时段的状态）
 * 2. 并行加载科室列表和预约列表
 */
onMounted(async () => {
  ensureValidAppointmentTime()
  await Promise.all([loadDepartments(), loadAppointments()])
})

/**
 * 监听预约日期变化：日期改变时自动重新校验并修正时间选项
 */
watch(appointmentDate, ensureValidAppointmentTime)
</script>
