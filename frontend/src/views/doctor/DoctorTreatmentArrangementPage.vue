<template>
  <!-- 医生诊疗安排页面：医生查看预约列表、写处方、开药品订单、办理出院、完成就诊 -->
  <LegacyDoctorLayout active="treatment">
    <div id="appoint">
      <!-- ========== 筛选区：按日期筛选预约记录 ========== -->
      <div class="search">
        <form class="ap" @submit.prevent="loadAppointments">
          <span>预约日期筛选</span>
          <!-- 日期选择器，绑定到 filterDate -->
          <input v-model="filterDate" class="da" name="date" type="date">
          <input class="de" type="submit" value="确定">
        </form>
      </div>

      <!-- ========== 主内容区：预约列表表格 + 分页 ========== -->
      <div class="content">
        <div class="table-scroll">
          <table class="table">
            <!-- 表头：预约号、病人ID、病人名称、预约时间、住院状态、操作 -->
            <thead>
              <tr>
                <th class="t1">预约号</th>
                <th class="t1">病人ID</th>
                <th class="t2">病人名称</th>
                <th class="t4">预约时间</th>
                <th class="t4">住院状态</th>
                <th class="t4 action-col appointment-action-col">操作</th>
              </tr>
            </thead>
            <!-- 表体：逐行渲染 pagedAppointments 计算属性中的预约数据 -->
            <tbody>
              <tr v-for="appt in pagedAppointments" :key="appt.appointmentId">
                <th class="t1">{{ appt.appointmentId }}</th>
                <th class="t1">{{ appt.patientId }}</th>
                <th class="t2">{{ appt.patientName || appt.patientId }}</th>
                <th class="t4">{{ formatDate(appt.appointmentDate || appt.appointmentTime) }}</th>
                <!-- 住院状态列：显示状态标签和诊疗记录提示 -->
                <th class="t4">
                  <span class="status-badge" :class="statusClass(appt)">{{ statusLabel(appt) }}</span>
                  <span v-if="recordHint(appt)" class="record-hint">{{ recordHint(appt) }}</span>
                </th>
                <!-- 操作列：出院、完成就诊、写处方、创建药品订单 四个按钮 -->
                <th class="t4 action-col appointment-action-col">
                  <div class="table-actions appointment-actions">
                    <!-- 出院按钮：仅住院中状态可点击，调用 handleDischarge -->
                    <button
                      type="button"
                      class="button compact-action"
                      :disabled="!canDischarge(appt) || rowBusy(appt)"
                      @click="handleDischarge(appt)"
                    >
                      出院
                    </button>
                    <!-- 完成就诊按钮：就诊中且有诊疗记录时可点击，调用 handleComplete -->
                    <button
                      type="button"
                      class="button compact-action"
                      :disabled="!canComplete(appt) || rowBusy(appt)"
                      @click="handleComplete(appt)"
                    >
                      {{ completingId === appt.appointmentId ? '完成中...' : '完成就诊' }}
                    </button>
                    <!-- 写处方按钮：就诊中且无诊疗记录时可点击，调用 openPrescriptionDialog -->
                    <button
                      type="button"
                      class="button compact-action"
                      :disabled="!canWritePrescription(appt) || rowBusy(appt)"
                      @click="openPrescriptionDialog(appt)"
                    >
                      写处方
                    </button>
                    <!-- 创建药品订单按钮：就诊中或住院中有诊疗记录时可点击，调用 openOrderDialog -->
                    <button
                      type="button"
                      class="button compact-action wide-action"
                      :disabled="!canCreateDrugOrder(appt) || rowBusy(appt)"
                      @click="openOrderDialog(appt)"
                    >
                      创建药品订单
                    </button>
                    <!-- 操作提示文字 -->
                    <span class="action-hint">{{ actionHint(appt) }}</span>
                  </div>
                </th>
              </tr>
              <!-- 空数据提示行 -->
              <tr v-if="!loading && appointments.length === 0">
                <td colspan="6" class="appointment-empty">暂无医疗安排</td>
              </tr>
              <!-- 加载中提示行 -->
              <tr v-if="loading">
                <td colspan="6" class="appointment-empty">加载中...</td>
              </tr>
            </tbody>
          </table>
        </div>
        <!-- 分页组件：element-plus 分页，每页 10/15/20 条可选 -->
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
      </div>
    </div>

    <!-- ========== 写处方弹窗：模态框，包含诊断、治疗方案、是否住院、选病房 ========== -->
    <div v-if="prescriptionVisible" class="legacy-modal" @click.self="prescriptionVisible = false">
      <div class="popup prescription-popup">
        <!-- 关闭按钮 -->
        <button type="button" class="close" @click="prescriptionVisible = false">&times;</button>
        <!-- 处方表单：提交触发 submitPrescription -->
        <form id="prescribe-form" class="prescription-form" @submit.prevent="submitPrescription">
          <!-- 当前患者显示 -->
          <div class="modal-form-header">
            <strong>当前患者：</strong>
            <span>{{ currentAppointment.patientName }}</span>
          </div>

          <!-- 是否住院复选框 -->
          <label class="checkbox-line prescription-checkbox">
            <input v-model="prescriptionForm.needAdmission" type="checkbox">
            是否住院
          </label>

          <!-- 如勾选住院，显示病房下拉选择 -->
          <div v-if="prescriptionForm.needAdmission" class="form-field">
            <label>病房</label>
            <select v-model="prescriptionForm.wardId" required>
              <option disabled value="">请选择病房</option>
              <option v-for="ward in wards" :key="ward.wardId" :value="ward.wardId">
                {{ ward.type }}型病房 - {{ ward.location }} - 剩余{{ ward.availableBeds }}床
              </option>
            </select>
          </div>

          <!-- 处方内容输入（诊断） -->
          <div class="form-field">
            <label>处方内容</label>
            <input v-model.trim="prescriptionForm.diagnosis" type="text" required placeholder="请输入处方内容">
          </div>

          <!-- 治疗方案输入（可多行） -->
          <div class="form-field">
            <label>治疗方案</label>
            <textarea v-model.trim="prescriptionForm.treatmentPlan" rows="4" placeholder="请输入治疗方案"></textarea>
          </div>

          <!-- 提交按钮 -->
          <button type="submit" class="btn-action" :disabled="submittingPrescription">
            {{ submittingPrescription ? '提交中...' : '提交处方' }}
          </button>
        </form>
      </div>
    </div>

    <!-- ========== 创建药品订单弹窗：模态框，包含药品列表、药房选择 ========== -->
    <div v-if="orderVisible" class="legacy-modal" @click.self="orderVisible = false">
      <div class="popup">
        <!-- 关闭按钮 -->
        <button type="button" class="close" @click="orderVisible = false">&times;</button>
        <!-- 药品订单表单：提交触发 submitDrugOrder -->
        <form id="order-form" @submit.prevent="submitDrugOrder">
          <!-- 当前患者显示 -->
          <p><strong>当前患者：</strong><span>{{ currentAppointment.patientName }}</span></p>

          <!-- 诊断输入 -->
          <div class="form-field">
            <label>诊断</label>
            <input v-model.trim="orderForm.diagnosis" type="text" placeholder="如已有诊疗记录，可用于补充或修正诊断">
          </div>

          <!-- 医嘱/治疗方案输入 -->
          <div class="form-field">
            <label>医嘱/治疗方案</label>
            <textarea v-model.trim="orderForm.advice" rows="3" placeholder="请输入本次用药依据、治疗方案或注意事项"></textarea>
          </div>

          <!-- 用药说明输入 -->
          <div class="form-field">
            <label>用药说明</label>
            <textarea v-model.trim="orderForm.medicationInstruction" rows="3" placeholder="请输入用药频次、剂量说明或其他备注"></textarea>
          </div>

          <!-- 药品明细容器：动态多行，每行可选药品、数量，可删行 -->
          <div id="medications-container">
            <div v-for="(item, index) in orderForm.drugItems" :key="index" class="med-row">
              <!-- 药品下拉选择 -->
              <select v-model="item.drugId" required>
                <option disabled value="">请选择药品</option>
                <option v-for="drug in drugs" :key="drug.medicationId" :value="drug.medicationId">
                  {{ drug.name }}（{{ formatCurrency(drug.price) }} / 库存{{ drug.stock }}）
                </option>
              </select>
              <!-- 数量输入 -->
              <input v-model.number="item.quantity" type="number" min="1" required>
              <!-- 删除按钮：仅剩1行时禁用 -->
              <button
                type="button"
                class="delete-btn"
                :disabled="orderForm.drugItems.length <= 1"
                @click="removeDrugRow(index)"
              >
                删除
              </button>
            </div>
          </div>

          <!-- 新增药品行按钮 -->
          <div class="add-btn-container">
            <button type="button" class="button" @click="addDrugRow">新增药品</button>
          </div>

          <!-- 药房选择 -->
          <label>药房</label>
          <select v-model="orderForm.pharmacyId" required>
            <option disabled value="">请选择药房</option>
            <option v-for="pharmacy in pharmacies" :key="pharmacy.pharmacyId" :value="pharmacy.pharmacyId">
              {{ pharmacy.name }}
            </option>
          </select>

          <!-- 提交按钮 -->
          <button type="submit" class="btn-action" :disabled="submittingOrder">
            {{ submittingOrder ? '提交中...' : '提交订单' }}
          </button>
        </form>
      </div>
    </div>
  </LegacyDoctorLayout>
</template>

<script setup>
/**
 * 医生诊疗安排页面
 * 功能：查看预约列表、写处方（支持安排住院）、创建药品订单、办理出院、完成就诊
 * 数据流：onMounted 时并行加载预约列表和辅助数据（病房、药品、药房）
 * API 交互：通过 doctorApi 调用后端接口，反馈通过 showFeedback 统一处理
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import LegacyDoctorLayout from '../../components/LegacyDoctorLayout.vue'
import * as doctorApi from '../../api/doctor' // 医生相关 API 封装模块
import { showFeedback } from '../../utils/feedback' // 统一反馈提示工具函数

/**
 * 将 Date 对象转换为 YYYY-MM-DD 格式的字符串，用于 input[type=date] 的初始值
 * @param {Date} date - 要转换的日期对象
 * @returns {string} 格式化后的日期字符串，如 "2026-06-08"
 */
const toDateInputValue = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

// ==================== 核心响应式数据 ====================

/** 筛选日期，默认当天 */
const filterDate = ref(toDateInputValue(new Date()))
/** 预约列表原始数据 */
const appointments = ref([])
/** 列表加载状态 */
const loading = ref(false)
/** 分页状态：当前页和每页条数 */
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
/** 可用病房列表 */
const wards = ref([])
/** 可开具的药品列表 */
const drugs = ref([])
/** 药房列表 */
const pharmacies = ref([])

// ==================== 处方弹窗相关状态 ====================

/** 处方弹窗是否可见 */
const prescriptionVisible = ref(false)
/** 处方提交中状态（防止重复提交） */
const submittingPrescription = ref(false)
/** 正在完成就诊的 appointmentId，用于加载态标记 */
const completingId = ref(null)
/** 当前操作的患者预约记录 */
const currentAppointment = ref({})
/** 处方表单数据 */
const prescriptionForm = ref({
  diagnosis: '',          // 处方内容/诊断
  treatmentPlan: '',      // 治疗方案
  prescriptionContent: '', // 处方内容（提交时与 diagnosis 同步）
  needAdmission: false,    // 是否需要住院
  wardId: ''               // 选择的病房ID
})

// ==================== 药品订单弹窗相关状态 ====================

/** 药品订单弹窗是否可见 */
const orderVisible = ref(false)
/** 订单提交中状态 */
const submittingOrder = ref(false)
/** 药品订单表单数据 */
const orderForm = ref({
  pharmacyId: '',          // 药房ID
  diagnosis: '',           // 诊断
  advice: '',              // 医嘱/治疗方案
  medicationInstruction: '', // 用药说明
  drugItems: [{ drugId: '', quantity: 1 }] // 药品明细数组，默认一行
})

// ==================== 工具函数 ====================

/**
 * 显示提示消息
 * @param {'success'|'error'|'info'|'warning'} type - 消息类型
 * @param {string} text - 消息文本
 */
const showNotice = (type, text) => {
  showFeedback(type, text)
}

// ==================== 计算属性 ====================

/**
 * 分页后的预约列表：根据 currentPage 和 pageSize 切片
 */
const pagedAppointments = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return appointments.value.slice(start, start + pagination.pageSize)
})

// ==================== 格式化函数 ====================

/**
 * 格式化日期字符串：将 ISO 格式转为 "YYYY-MM-DD HH:mm:ss" 可读格式
 * @param {string} value - ISO 日期字符串
 * @returns {string} 格式化后的日期
 */
const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

/**
 * 格式化金额：保留两位小数
 * @param {number|string} value - 金额值
 * @returns {string} 格式化后的金额，如 "150.00"
 */
const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '0'
  return Number(value).toFixed(2)
}

/**
 * 格式化出院成功消息：拼接总费用、住院天数、住院费、药品费
 * @param {object} res - API 响应对象
 * @returns {string} 格式化后的出院消息
 */
const formatDischargeMessage = (res) => {
  const payload = res.payload || {}
  if (payload.totalFee === undefined) return res.message || '出院办理成功'
  return `出院办理成功：总费用 ¥${formatCurrency(payload.totalFee)}，住院 ${payload.stayDays || 1} 天，住院费 ¥${formatCurrency(payload.stayTotal)}，药品费 ¥${formatCurrency(payload.drugTotal)}`
}

// ==================== 行状态判断函数 ====================

/**
 * 获取状态显示标签文本
 * @param {object} appt - 预约记录对象，包含 status、wardId 字段
 * @returns {string} 状态标签文本
 */
const statusLabel = (appt) => {
  if (appt.status === '住院中' && appt.wardId) return `住院中（病房 ${appt.wardId}）`
  return appt.status || '待就诊'
}

/**
 * 获取状态对应的 CSS 类名
 * @param {object} appt - 预约记录对象
 * @returns {string} CSS 类名：finished/admitted/ready/active/checked/pending
 */
const statusClass = (appt) => {
  if (appt.status === '已完成' || appt.status === '已出院') return 'finished'
  if (appt.status === '住院中') return 'admitted'
  if (appt.status === '就诊中') return appt.hasMedicalRecord ? 'ready' : 'active'
  if (appt.status === '已签到') return 'checked'
  return 'pending'
}

/**
 * 获取诊疗记录提示文本
 * @param {object} appt - 预约记录对象
 * @returns {string} 提示文本，空串表示无需提示
 */
const recordHint = (appt) => {
  if (appt.status === '就诊中' && appt.hasMedicalRecord) return '已写诊疗记录'
  if (appt.status === '就诊中') return '待写诊疗记录'
  if (appt.status === '已完成') return '本次就诊已关闭'
  return ''
}

/**
 * 判断某行是否正在执行完成操作（防止重复点击）
 * @param {object} appt - 预约记录对象
 * @returns {boolean} 是否忙碌
 */
const rowBusy = (appt) => completingId.value === appt.appointmentId

/**
 * 判断是否可出院：只有"住院中"状态才可出院
 * @param {object} appt - 预约记录对象
 * @returns {boolean}
 */
const canDischarge = (appt) => appt.status === '住院中'

/**
 * 判断是否可写处方：就诊中状态且没有诊疗记录才需要写处方
 * @param {object} appt - 预约记录对象
 * @returns {boolean}
 */
const canWritePrescription = (appt) => appt.status === '就诊中' && !appt.hasMedicalRecord

/**
 * 判断是否可完成就诊：就诊中且有诊疗记录
 * @param {object} appt - 预约记录对象
 * @returns {boolean}
 */
const canComplete = (appt) => appt.status === '就诊中' && appt.hasMedicalRecord

/**
 * 判断是否可创建药品订单：就诊中或住院中，且有诊疗记录
 * @param {object} appt - 预约记录对象
 * @returns {boolean}
 */
const canCreateDrugOrder = (appt) => ['就诊中', '住院中'].includes(appt.status) && appt.hasMedicalRecord

/**
 * 获取操作提示文本：根据当前状态返回对应操作提示
 * @param {object} appt - 预约记录对象
 * @returns {string} 操作提示文本
 */
const actionHint = (appt) => {
  if (appt.status === '待就诊') return '等待护士签到'
  if (appt.status === '已签到') return '等待护士开始就诊'
  if (appt.status === '就诊中' && !appt.hasMedicalRecord) return '先写处方/诊疗记录'
  if (appt.status === '就诊中') return '可完成本次就诊'
  if (appt.status === '住院中') return '住院患者可出院或开药'
  if (appt.status === '已完成') return '已完成，不能重复操作'
  if (appt.status === '已出院') return '已出院'
  return '不可操作'
}

// ==================== API 交互函数 ====================

/**
 * 加载预约列表：根据 filterDate 调用 doctorApi.getDoctorAppointments
 * 请求成功后重置分页到第1页
 */
const loadAppointments = async () => {
  loading.value = true
  try {
    const res = await doctorApi.getDoctorAppointments(filterDate.value || undefined)
    if (res?.success) {
      appointments.value = res.payload?.appointments || []
      pagination.currentPage = 1
    } else {
      showNotice('error', res?.message || '加载预约列表失败')
    }
  } finally {
    loading.value = false
  }
}

/**
 * 加载辅助数据：并行获取病房列表、药品列表、药房列表
 * 三种数据互不依赖，使用 Promise.all 并行请求提升性能
 */
const loadAuxiliaryData = async () => {
  const [wardRes, drugRes, pharmacyRes] = await Promise.all([
    doctorApi.getAvailableWards(),   // 获取可用病房
    doctorApi.getDoctorDrugs(),       // 获取可开药品
    doctorApi.getPharmacies()         // 获取药房列表
  ])
  wards.value = Array.isArray(wardRes) ? wardRes : (wardRes?.payload || [])
  drugs.value = Array.isArray(drugRes) ? drugRes : (drugRes?.payload || [])
  pharmacies.value = Array.isArray(pharmacyRes) ? pharmacyRes : (pharmacyRes?.payload || [])
}

/**
 * 办理出院：弹出确认框后调用 doctorApi.discharge 接口
 * 成功后刷新预约列表，失败则提示错误
 * @param {object} appt - 预约记录对象，需包含 patientId、patientName、appointmentId
 */
const handleDischarge = async (appt) => {
  // 弹出确认对话框，用户取消则直接 return
  try {
    await ElMessageBox.confirm(`确认将病人「${appt.patientName || appt.patientId}」办理出院？`, '出院确认', {
      type: 'warning',
      confirmButtonText: '确认出院',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  const res = await doctorApi.discharge({
    patientId: appt.patientId,
    appointmentId: appt.appointmentId
  })
  if (res?.success) {
    showNotice('success', formatDischargeMessage(res))
    await loadAppointments()
  } else {
    showNotice('error', res?.message || '出院办理失败')
  }
}

/**
 * 完成就诊：调用 doctorApi.completeConsultation 接口
 * 成功后刷新预约列表；通过 completingId 防止重复点击
 * @param {object} appt - 预约记录对象
 */
const handleComplete = async (appt) => {
  if (!canComplete(appt) || rowBusy(appt)) return
  completingId.value = appt.appointmentId // 标记当前正在完成的操作行
  try {
    const res = await doctorApi.completeConsultation(appt.appointmentId)
    if (res?.success) {
      showNotice('success', res.message || '就诊已完成')
      await loadAppointments()
    } else {
      showNotice('error', res?.message || '完成就诊失败')
    }
  } finally {
    completingId.value = null // 无论成功失败都清除标记
  }
}

/**
 * 打开写处方弹窗：初始化 currentAppointment 和表单默认值
 * @param {object} appt - 预约记录对象
 */
const openPrescriptionDialog = (appt) => {
  currentAppointment.value = appt
  prescriptionForm.value = {
    diagnosis: '',
    treatmentPlan: '',
    prescriptionContent: '',
    needAdmission: false,
    wardId: ''
  }
  prescriptionVisible.value = true
}

/**
 * 提交处方表单：调用 doctorApi.submitPrescription 接口
 * 若勾选住院，提交 wardId；否则 wardId 传 null
 * 提交成功后关闭弹窗、刷新预约列表和辅助数据
 */
const submitPrescription = async () => {
  submittingPrescription.value = true
  try {
    const res = await doctorApi.submitPrescription({
      patientId: currentAppointment.value.patientId,
      appointmentId: currentAppointment.value.appointmentId,
      diagnosis: prescriptionForm.value.diagnosis,
      treatmentPlan: prescriptionForm.value.treatmentPlan,
      prescriptionContent: prescriptionForm.value.prescriptionContent || prescriptionForm.value.diagnosis,
      needAdmission: prescriptionForm.value.needAdmission,
      wardId: prescriptionForm.value.needAdmission ? prescriptionForm.value.wardId : null
    })
    if (res?.success) {
      showNotice('success', res.message || '处方提交成功')
      prescriptionVisible.value = false
      // 并行刷新预约列表和辅助数据（病房数据可能因住院而改变）
      await Promise.all([loadAppointments(), loadAuxiliaryData()])
    } else {
      showNotice('error', res?.message || '处方提交失败')
    }
  } finally {
    submittingPrescription.value = false
  }
}

/**
 * 打开创建药品订单弹窗：初始化 currentAppointment 和表单默认值
 * @param {object} appt - 预约记录对象
 */
const openOrderDialog = (appt) => {
  currentAppointment.value = appt
  orderForm.value = {
    pharmacyId: '',
    diagnosis: '',
    advice: '',
    medicationInstruction: '',
    drugItems: [{ drugId: '', quantity: 1 }]  // 默认一行药品
  }
  orderVisible.value = true
}

/**
 * 新增一行药品选择（在 drugItems 末尾追加）
 */
const addDrugRow = () => {
  orderForm.value.drugItems.push({ drugId: '', quantity: 1 })
}

/**
 * 删除指定索引的药品行（至少保留一行）
 * @param {number} index - 要删除的药品行索引
 */
const removeDrugRow = (index) => {
  if (orderForm.value.drugItems.length > 1) {
    orderForm.value.drugItems.splice(index, 1)
  }
}

/**
 * 提交药品订单：调用 doctorApi.createDrugOrder 接口
 * 提交订单中所有字段：患者信息、药房、科室、诊断、医嘱、用药说明、药品明细
 * 成功后关闭弹窗并刷新预约列表和辅助数据
 */
const submitDrugOrder = async () => {
  submittingOrder.value = true
  try {
    const res = await doctorApi.createDrugOrder({
      patientId: currentAppointment.value.patientId,
      appointmentId: currentAppointment.value.appointmentId,
      pharmacyId: orderForm.value.pharmacyId,
      departmentId: currentAppointment.value.departmentId,
      diagnosis: orderForm.value.diagnosis,
      advice: orderForm.value.advice,
      medicationInstruction: orderForm.value.medicationInstruction,
      prescriptionContent: orderForm.value.medicationInstruction,
      drugItems: orderForm.value.drugItems
    })
    if (res?.success) {
      showNotice('success', res.message || '药品订单创建成功')
      orderVisible.value = false
      // 并行刷新预约列表和辅助数据（药品库存可能变化）
      await Promise.all([loadAppointments(), loadAuxiliaryData()])
    } else {
      showNotice('error', res?.message || '药品订单创建失败')
    }
  } finally {
    submittingOrder.value = false
  }
}

/**
 * 组件挂载生命周期：并行加载预约列表和辅助数据
 */
onMounted(async () => {
  await Promise.all([loadAppointments(), loadAuxiliaryData()])
})
</script>
