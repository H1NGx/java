<template>
  <LegacyDoctorLayout active="prescriptions">
    <div id="prescription">
      <div class="search">
        <form class="ap" @submit.prevent="loadRecords">
          <span>患者姓名筛选</span>
          <input v-model.trim="patientName" type="text" name="pname" class="da">
          <span>记录日期筛选</span>
          <input v-model="filterDate" type="date" name="record_date" class="da">
          <input type="submit" value="确定" class="de">
          <button class="filter-clear-btn" type="button" @click="clearFilters">全部</button>
        </form>
      </div>

      <div class="content">
        <div class="table-scroll">
          <table class="table">
            <thead>
              <tr>
                <th class="t1">记录号</th>
                <th class="t2">患者姓名</th>
                <th class="t4">记录日期</th>
                <th class="t4">住院状态</th>
                <th class="t4">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="record in pagedRecords" :key="record.recordId">
                <td class="t1">{{ record.recordId }}</td>
                <td class="t2">{{ record.patientName || record.patientId }}</td>
                <td class="t4">{{ formatDate(record.recordDate) }}</td>
                <td class="t4">
                  <span class="status-badge" :class="wardStatusClass(record.wardStatus)">
                    {{ record.wardStatus || '未住院' }}
                  </span>
                </td>
                <td class="t4">
                  <button class="button compact-action" @click="showRecordDetail(record.recordId)">查看详情</button>
                </td>
              </tr>
              <tr v-if="!loading && records.length === 0">
                <td colspan="5" class="appointment-empty">暂无医疗记录</td>
              </tr>
              <tr v-if="loading">
                <td colspan="5" class="appointment-empty">加载中...</td>
              </tr>
            </tbody>
          </table>
        </div>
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

    <div v-if="detailVisible" class="legacy-modal" @click.self="closeModal">
      <div class="modal-content medical-modal-content">
        <button type="button" class="close" @click="closeModal">&times;</button>
        <h2>医疗详情</h2>
        <div v-if="detailLoading" class="loading"><p>加载中...</p></div>
        <div v-else-if="currentRecord" class="medical-details">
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
            <div class="detail-value">{{ currentRecord.prescriptionContent || medicationNames }}</div>
          </div>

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

          <h3 class="medical-section-title">药品订单</h3>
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
              <template v-for="order in orders" :key="order.orderId">
                <tr>
                  <td>{{ order.orderId }}</td>
                  <td>{{ formatDate(order.orderDate) }}</td>
                  <td>{{ order.status || '-' }}</td>
                  <td>{{ order.pickupStatus || '-' }}</td>
                  <td>￥{{ formatCurrency(order.totalPrice) }}</td>
                </tr>
                <tr>
                  <td colspan="5" class="medical-order-detail">
                    {{ formatOrderDetails(order.orderId) }}
                  </td>
                </tr>
              </template>
            </tbody>
          </table>
          <div v-else class="detail-item">暂无药品订单</div>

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
        <div v-else class="detail-item">未找到医疗记录</div>
      </div>
    </div>
  </LegacyDoctorLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import LegacyDoctorLayout from '../../components/LegacyDoctorLayout.vue'
import * as doctorApi from '../../api/doctor'
import { showFeedback } from '../../utils/feedback'

const toDateInputValue = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const patientName = ref('')
const filterDate = ref(toDateInputValue(new Date()))
const records = ref([])
const loading = ref(false)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
const detailLoading = ref(false)
const detailVisible = ref(false)
const currentRecord = ref(null)
const medications = ref([])
const detailPayload = ref({})

const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '0.00'
  return Number(value).toFixed(2)
}

const medicationNames = computed(() => {
  if (!medications.value.length) return '暂无药品信息'
  return medications.value.join(', ')
})

const admission = computed(() => detailPayload.value?.admission || null)

const orders = computed(() => detailPayload.value?.orders || [])

const orderDetails = computed(() => detailPayload.value?.orderDetails || {})

const nursingRecords = computed(() => detailPayload.value?.nursingRecords || [])

const admissionStatus = computed(() => {
  if (!admission.value && !currentRecord.value?.admissionId) return '未住院'
  return admission.value?.status || currentRecord.value?.wardStatus || '住院中'
})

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

const pagedRecords = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return records.value.slice(start, start + pagination.pageSize)
})

const wardStatusClass = (status) => {
  if (status === '住院中') return 'admitted'
  if (status === '已出院') return 'finished'
  return 'pending'
}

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

const showRecordDetail = async (recordId) => {
  detailVisible.value = true
  detailLoading.value = true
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

const formatOrderDetails = (orderId) => {
  const details = orderDetails.value?.[orderId] || orderDetails.value?.[String(orderId)] || []
  if (!details.length) return '暂无药品明细'
  return details
    .map(item => `${item.medicationName || item.medicationId} x ${item.quantity}，小计￥${formatCurrency(item.subtotal)}`)
    .join('；')
}

const closeModal = () => {
  detailVisible.value = false
}

const clearFilters = async () => {
  patientName.value = ''
  filterDate.value = ''
  await loadRecords()
}

onMounted(loadRecords)
</script>
