<template>
  <!-- 医生处方管理页面：查看历史诊疗记录，按患者姓名/日期筛选，查看包含诊断、住院、药品订单、护理记录的完整医疗详情 -->
  <LegacyDoctorLayout active="prescriptions">
    <div id="prescription">
      <!-- ========== 筛选区：患者姓名模糊搜索 + 记录日期筛选 + 全部按钮 ========== -->
      <div class="search">
        <form class="ap" @submit.prevent="loadRecords">
          <span>患者姓名筛选</span>
          <!-- 患者姓名输入框，支持去除首尾空格 -->
          <input v-model.trim="patientName" type="text" name="pname" class="da">
          <span>记录日期筛选</span>
          <!-- 日期选择器 -->
          <input v-model="filterDate" type="date" name="record_date" class="da">
          <input type="submit" value="确定" class="de">
          <!-- 全部按钮：清空所有筛选条件后重新加载 -->
          <button class="filter-clear-btn" type="button" @click="clearFilters">全部</button>
        </form>
      </div>

      <!-- ========== 主内容区：诊疗记录列表表格 + 分页 ========== -->
      <div class="content">
        <div class="table-scroll">
          <table class="table">
            <!-- 表头：记录号、患者姓名、记录日期、住院状态、操作 -->
            <thead>
              <tr>
                <th class="t1">记录号</th>
                <th class="t2">患者姓名</th>
                <th class="t4">记录日期</th>
                <th class="t4">住院状态</th>
                <th class="t4">操作</th>
              </tr>
            </thead>
            <!-- 表体：逐行渲染 pagedRecords 计算属性中的数据 -->
            <tbody>
              <tr v-for="record in pagedRecords" :key="record.recordId">
                <td class="t1">{{ record.recordId }}</td>
                <td class="t2">{{ record.patientName || record.patientId }}</td>
                <td class="t4">{{ formatDate(record.recordDate) }}</td>
                <!-- 住院状态列：根据 wardStatus 动态显示样式 -->
                <td class="t4">
                  <span class="status-badge" :class="wardStatusClass(record.wardStatus)">
                    {{ record.wardStatus || '未住院' }}
                  </span>
                </td>
                <!-- 操作列：查看详情按钮 -->
                <td class="t4">
                  <button class="button compact-action" @click="showRecordDetail(record.recordId)">查看详情</button>
                </td>
              </tr>
              <!-- 空数据提示 -->
              <tr v-if="!loading && records.length === 0">
                <td colspan="5" class="appointment-empty">暂无医疗记录</td>
              </tr>
              <!-- 加载中提示 -->
              <tr v-if="loading">
                <td colspan="5" class="appointment-empty">加载中...</td>
              </tr>
            </tbody>
          </table>
        </div>
        <!-- 分页组件 -->
        <div class="legacy-pagination">
          <el-pagination
            v-model:current-page="pagination.currentPage"
            v-model:page-size="pagination.pageSize"
            :page-sizes="[10, 15, 20]"
            :total="records.length"
            layout="total, sizes, prev, pager, next"
            background
            @size-change="pagination.currentPage = 1"
          />
        </div>
      </div>
    </div>

    <!-- ========== 医疗详情弹窗：展示患者信息、诊断、住院信息、药品订单、护理记录 ========== -->
    <div v-if="detailVisible" class="legacy-modal" @click.self="closeModal">
      <div class="modal-content medical-modal-content">
        <!-- 关闭按钮 -->
        <button type="button" class="close" @click="closeModal">&times;</button>
        <h2>医疗详情</h2>

        <!-- 加载中状态 -->
        <div v-if="detailLoading" class="loading"><p>加载中...</p></div>

        <!-- 详情主体：仅在 currentRecord 有值时渲染 -->
        <div v-else-if="currentRecord" class="medical-details">

          <!-- ===== 第一节：患者与诊疗基础信息 ===== -->
          <h3 class="medical-section-title">患者与诊疗</h3>
          <div class="medical-detail-grid">
            <div class="detail-row">
              <div class="detail-label">患者</div>
              <div class="detail-value">{{ currentRecord.patientName || currentRecord.patientId }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">患者ID</div>
              <div class="detail-value">{{ currentRecord.patientId || '-' }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">年龄</div>
              <div class="detail-value">{{ currentRecord.patientAge || '-' }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">性别</div>
              <div class="detail-value">{{ currentRecord.patientGender || '-' }}</div>
            </div>
            <div class="detail-row medical-grid-wide">
              <div class="detail-label">身份证号</div>
              <div class="detail-value">{{ currentRecord.patientIdCard || '-' }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">科室</div>
              <div class="detail-value">{{ currentRecord.departmentName || '-' }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">记录日期</div>
              <div class="detail-value">{{ formatDate(currentRecord.recordDate) }}</div>
            </div>
          </div>

          <!-- 诊断、医嘱/方案、处方内容 三个大块文本 -->
          <div class="detail-row medical-block-row">
            <div class="detail-label">诊断</div>
            <div class="detail-value">{{ currentRecord.diagnosis || '-' }}</div>
          </div>
          <div class="detail-row medical-block-row">
            <div class="detail-label">医嘱/方案</div>
            <div class="detail-value">{{ currentRecord.treatmentPlan || '-' }}</div>
          </div>
          <div class="detail-row medical-block-row">
            <div class="detail-label">处方内容</div>
            <!-- 优先显示 prescriptionContent，否则显示药品名称列表 -->
            <div class="detail-value">{{ currentRecord.prescriptionContent || medicationNames }}</div>
          </div>

          <!-- ===== 第二节：住院信息 ===== -->
          <h3 class="medical-section-title">住院信息</h3>
          <div class="medical-detail-grid">
            <div class="detail-row">
              <div class="detail-label">住院状态</div>
              <div class="detail-value">{{ admissionStatus }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">病房</div>
              <div class="detail-value">{{ wardInfo }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">入院时间</div>
              <div class="detail-value">{{ formatDate(admission?.admissionDate) || '-' }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">出院时间</div>
              <div class="detail-value">{{ formatDate(admission?.dischargeDate) || '-' }}</div>
            </div>
          </div>

          <!-- ===== 第三节：药品订单 ===== -->
          <h3 class="medical-section-title">药品订单</h3>
          <!-- 有订单数据时显示表格 -->
          <table class="detail-table" v-if="orders.length">
            <thead>
              <tr>
                <th>订单号</th>
                <th>订单时间</th>
                <th>状态</th>
                <th>取药状态</th>
                <th>金额</th>
              </tr>
            </thead>
            <tbody>
              <!-- 每个订单两行：主信息行 + 药品明细行 -->
              <template v-for="order in orders" :key="order.orderId">
                <tr>
                  <td>{{ order.orderId }}</td>
                  <td>{{ formatDate(order.orderDate) }}</td>
                  <td>{{ order.status || '-' }}</td>
                  <td>{{ order.pickupStatus || '-' }}</td>
                  <td>￥{{ formatCurrency(order.totalPrice) }}</td>
                </tr>
                <!-- 订单明细行：横跨5列显示该订单下所有药品的名称和数量 -->
                <tr>
                  <td colspan="5" class="medical-order-detail">
                    {{ formatOrderDetails(order.orderId) }}
                  </td>
                </tr>
              </template>
            </tbody>
          </table>
          <div v-else class="detail-item">暂无药品订单</div>

          <!-- ===== 第四节：护理记录 ===== -->
          <h3 class="medical-section-title">护理记录</h3>
          <table class="detail-table" v-if="nursingRecords.length">
            <thead>
              <tr>
                <th>记录时间</th>
                <th>护士</th>
                <th>生命体征</th>
                <th>护理内容</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in nursingRecords" :key="item.recordId">
                <td>{{ formatDate(item.careTime) }}</td>
                <td>{{ item.nurseName || item.nurseId }}</td>
                <td>{{ item.vitalSigns || '-' }}</td>
                <td>{{ item.content || '-' }}</td>
              </tr>
            </tbody>
          </table>
          <div v-else class="detail-item">暂无护理记录</div>
        </div>
        <!-- 未找到记录时的替代文案 -->
        <div v-else class="detail-item">未找到医疗记录</div>
      </div>
    </div>
  </LegacyDoctorLayout>
</template>

<script setup>
/**
 * 医生处方管理页面
 * 功能：查看历史诊疗记录列表、按患者姓名/日期筛选、查看完整医疗详情
 * 详情包含：患者信息、诊断、住院信息、药品订单明细、护理记录
 * API 交互：通过 doctorApi 获取列表和详情数据
 */
import { computed, onMounted, reactive, ref } from 'vue'
import LegacyDoctorLayout from '../../components/LegacyDoctorLayout.vue'
import * as doctorApi from '../../api/doctor' // 医生相关 API
import { showFeedback } from '../../utils/feedback'

/**
 * 将 Date 对象格式化为 YYYY-MM-DD 字符串，用于日期输入控件的默认值
 * @param {Date} date - 日期对象
 * @returns {string} 格式化后的日期字符串
 */
const toDateInputValue = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

// ==================== 筛选与列表状态 ====================

/** 患者姓名筛选关键字 */
const patientName = ref('')
/** 记录日期筛选，默认当天 */
const filterDate = ref(toDateInputValue(new Date()))
/** 诊疗记录列表原始数据 */
const records = ref([])
/** 列表加载状态 */
const loading = ref(false)
/** 分页状态 */
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})

// ==================== 详情弹窗状态 ====================

/** 详情弹窗加载中 */
const detailLoading = ref(false)
/** 详情弹窗是否可见 */
const detailVisible = ref(false)
/** 当前查看的诊疗记录详情 */
const currentRecord = ref(null)
/** 处方中的药品名称列表（字符串数组） */
const medications = ref([])
/** 详情 API 返回的完整 payload（包含 admission、orders、orderDetails、nursingRecords） */
const detailPayload = ref({})

// ==================== 格式化函数 ====================

/**
 * 格式化日期字符串
 * @param {string} value - ISO 日期字符串
 * @returns {string} 格式化为 "YYYY-MM-DD HH:mm:ss"
 */
const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

/**
 * 格式化金额：保留两位小数
 * @param {number|string} value - 金额值
 * @returns {string} 格式化金额
 */
const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '0.00'
  return Number(value).toFixed(2)
}

// ==================== 计算属性 ====================

/**
 * 药品名称列表：将 medications 数组中的名称用逗号拼接
 * 用于处方内容列的回退显示
 */
const medicationNames = computed(() => {
  if (!medications.value.length) return '暂无药品信息'
  return medications.value.join(', ')
})

/** 住院记录对象（从 detailPayload 中提取） */
const admission = computed(() => detailPayload.value?.admission || null)

/** 药品订单列表（从 detailPayload 中提取） */
const orders = computed(() => detailPayload.value?.orders || [])

/** 订单药品明细映射（从 detailPayload 中提取），key 为 orderId */
const orderDetails = computed(() => detailPayload.value?.orderDetails || {})

/** 护理记录列表（从 detailPayload 中提取） */
const nursingRecords = computed(() => detailPayload.value?.nursingRecords || [])

/**
 * 住院状态文本：优先取 admission 中的 status，其次取 currentRecord 中的字段
 */
const admissionStatus = computed(() => {
  if (!admission.value && !currentRecord.value?.admissionId) return '未住院'
  return admission.value?.status || currentRecord.value?.wardStatus || '住院中'
})

/**
 * 病房信息：拼接 wardId、wardType、wardLocation 为可读字符串
 */
const wardInfo = computed(() => {
  const record = currentRecord.value || {}
  const item = admission.value || {}
  const type = item.wardType || record.wardType
  const location = item.wardLocation || record.wardLocation
  const wardId = item.wardId || record.wardId
  const parts = []
  if (wardId) parts.push(`病房${wardId}`)
  if (type) parts.push(`${type}型`)
  if (location) parts.push(location)
  return parts.length ? parts.join(' / ') : '-'
})

/**
 * 分页后的记录列表
 */
const pagedRecords = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return records.value.slice(start, start + pagination.pageSize)
})

/**
 * 获取住院状态对应的 CSS 类名
 * @param {string} status - 住院状态：住院中/已出院/其他
 * @returns {string} CSS 类名
 */
const wardStatusClass = (status) => {
  if (status === '住院中') return 'admitted'
  if (status === '已出院') return 'finished'
  return 'pending'
}

// ==================== API 交互函数 ====================

/**
 * 加载诊疗记录列表：根据 patientName 和 filterDate 调用 doctorApi.getDoctorPrescriptions
 * 请求成功后将数据写入 records，重置分页到第1页
 */
const loadRecords = async () => {
  loading.value = true
  try {
    const params = {}
    if (patientName.value) params.patientName = patientName.value
    if (filterDate.value) params.date = filterDate.value
    const res = await doctorApi.getDoctorPrescriptions(params)
    if (res?.success) {
      records.value = res.payload?.prescriptions || []
    } else {
      records.value = []
      showFeedback('error', res?.message || '加载医疗记录失败')
    }
    pagination.currentPage = 1
  } finally {
    loading.value = false
  }
}

/**
 * 查看诊疗记录详情：调用 doctorApi.getDoctorPrescriptionDetail 获取完整数据
 * 成功后填充 currentRecord、medications、detailPayload
 * @param {string|number} recordId - 诊疗记录ID
 */
const showRecordDetail = async (recordId) => {
  detailVisible.value = true
  detailLoading.value = true
  // 先清空之前的数据
  currentRecord.value = null
  medications.value = []
  detailPayload.value = {}
  try {
    const res = await doctorApi.getDoctorPrescriptionDetail(recordId)
    if (res?.success) {
      detailPayload.value = res.payload || {}
      currentRecord.value = detailPayload.value.prescription || null
      medications.value = detailPayload.value.medications || []
    } else {
      showFeedback('error', res?.message || '加载医疗详情失败')
    }
  } finally {
    detailLoading.value = false
  }
}

/**
 * 格式化订单药品明细：根据 orderId 从 orderDetails 映射中获取明细列表
 * 每条明细格式为 "药品名 x 数量，小计￥金额"，多条用中文分号分隔
 * @param {string|number} orderId - 订单ID
 * @returns {string} 格式化后的订单明细文本
 */
const formatOrderDetails = (orderId) => {
  const details = orderDetails.value?.[orderId] || orderDetails.value?.[String(orderId)] || []
  if (!details.length) return '暂无药品明细'
  return details
    .map(item => `${item.medicationName || item.medicationId} x ${item.quantity}，小计￥${formatCurrency(item.subtotal)}`)
    .join('；')
}

/**
 * 关闭详情弹窗
 */
const closeModal = () => {
  detailVisible.value = false
}

/**
 * 清空所有筛选条件并重新加载列表
 */
const clearFilters = async () => {
  patientName.value = ''
  filterDate.value = ''
  await loadRecords()
}

/**
 * 组件挂载生命周期：加载诊疗记录列表
 */
onMounted(loadRecords)
</script>
