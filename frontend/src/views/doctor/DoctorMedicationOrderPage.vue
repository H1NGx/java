<template>
  <LegacyDoctorLayout active="drug-orders">
    <div id="prescription">
      <div class="search">
        <form class="ap" @submit.prevent="loadOrders">
          <span>患者姓名筛选</span>
          <input v-model.trim="filterPatientName" type="text" name="pname" class="da">
          <span>订单号筛选</span>
          <input v-model.trim="filterOrderId" type="text" name="order_id" class="da">
          <span>订单日期筛选</span>
          <input v-model="filterOrderDate" type="date" name="order_date" class="da">
          <input type="submit" value="确定" class="de">
          <button class="filter-clear-btn" type="button" @click="clearFilters">全部</button>
        </form>
      </div>

      <div class="content">
        <div class="table-scroll">
          <table class="table">
            <thead>
              <tr>
                <th class="t1">订单号</th>
                <th class="t2">病人名称</th>
                <th class="t2">医生名称</th>
                <th class="t4">订单日期</th>
                <th class="t2">状态</th>
                <th class="t4 action-col order-action-col">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="order in pagedOrders" :key="order.orderId">
                <td class="t1">{{ order.orderId }}</td>
                <td class="t2">{{ order.patientName || order.patientId }}</td>
                <td class="t2">{{ order.doctorName || order.doctorId }}</td>
                <td class="t4">{{ formatDate(order.orderDate) }}</td>
                <td class="t2">{{ order.status || '待取药' }}</td>
                <td class="t4 action-col order-action-col">
                  <div class="table-actions order-actions">
                    <button class="button compact-action view-order-btn" @click="showOrderDetail(order.orderId)">订单详情</button>
                    <button
                      v-if="canCancel(order)"
                      class="button compact-action cancel-order-btn"
                      @click="cancelOrder(order)"
                    >
                      取消订单
                    </button>
                    <span v-else class="action-muted">无法取消</span>
                  </div>
                </td>
              </tr>
              <tr v-if="!loading && orders.length === 0">
                <td class="t4" colspan="6" style="text-align:center; color:#666;">暂无订单记录</td>
              </tr>
              <tr v-if="loading">
                <td class="t4" colspan="6" style="text-align:center; color:#666;">加载中...</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="legacy-pagination">
          <el-pagination
            v-model:current-page="pagination.currentPage"
            v-model:page-size="pagination.pageSize"
            :page-sizes="[10, 15, 20]"
            :total="orders.length"
            layout="total, sizes, prev, pager, next"
            background
            @size-change="pagination.currentPage = 1"
          />
        </div>
      </div>
    </div>

    <div v-if="detailVisible" class="legacy-modal" @click.self="closeModal">
      <div class="modal-content">
        <button type="button" class="close" @click="closeModal">&times;</button>
        <h2>订单详情</h2>
        <div v-if="detailLoading" class="loading"><p>加载中...</p></div>
        <div v-else-if="currentOrder" id="order-detail-content">
          <div class="order-info">
            <div class="detail-row">
              <div class="detail-label">订单号</div>
              <div class="detail-value">{{ currentOrder.orderId }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">患者姓名</div>
              <div class="detail-value">{{ currentOrder.patientName || '' }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">医生姓名:</div>
              <div class="detail-value">{{ currentOrder.doctorName || '' }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">药房:</div>
              <div class="detail-value">{{ currentOrder.pharmacyName || '' }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">药店地址:</div>
              <div class="detail-value">{{ currentOrder.pharmacyLocation || '无地址信息' }}</div>
            </div>
            <div class="detail-row">
              <div class="detail-label">订单日期:</div>
              <div class="detail-value">{{ formatDate(currentOrder.orderDate) }}</div>
            </div>
          </div>

          <h3>药品明细</h3>
          <table class="detail-table">
            <thead>
              <tr>
                <th>药品名称</th>
                <th>数量</th>
                <th>单价</th>
                <th>小计</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="detail in currentDetails" :key="detail.detailId">
                <td>{{ detail.medicationName }}</td>
                <td>{{ detail.quantity }}</td>
                <td>¥{{ formatCurrency(detail.price) }}</td>
                <td>¥{{ formatCurrency(detail.subtotal) }}</td>
              </tr>
            </tbody>
            <tfoot>
              <tr class="total-row">
                <td colspan="3" style="text-align: right; font-weight: bold;">总计:</td>
                <td style="font-weight: bold;">¥{{ formatCurrency(currentOrder.totalPrice) }}</td>
              </tr>
            </tfoot>
          </table>
        </div>
        <div v-else class="detail-item">未找到订单信息</div>
      </div>
    </div>
  </LegacyDoctorLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import LegacyDoctorLayout from '../../components/LegacyDoctorLayout.vue'
import * as doctorApi from '../../api/doctor'
import { showFeedback } from '../../utils/feedback'

const toDateInputValue = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const filterPatientName = ref('')
const filterOrderId = ref('')
const filterOrderDate = ref(toDateInputValue(new Date()))
const orders = ref([])
const loading = ref(false)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})

const detailVisible = ref(false)
const detailLoading = ref(false)
const currentOrder = ref(null)
const currentDetails = ref([])

const showNotice = (type, text) => {
  showFeedback(type, text)
}

const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '0.00'
  return Number(value).toFixed(2)
}

const canCancel = (order) => {
  const status = order.status || '待取药'
  const pickup = order.pickupStatus || '未取药'
  return status === '待取药' && (pickup === '未取药' || pickup === '待取药')
}

const pagedOrders = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return orders.value.slice(start, start + pagination.pageSize)
})

const loadOrders = async () => {
  loading.value = true
  try {
    const params = {}
    if (filterPatientName.value) params.patientName = filterPatientName.value
    if (filterOrderId.value) params.orderId = filterOrderId.value
    if (filterOrderDate.value) params.date = filterOrderDate.value
    const res = await doctorApi.getDoctorDrugOrders(params)
    if (res?.success) {
      orders.value = res.payload?.orders || []
      pagination.currentPage = 1
    } else {
      orders.value = []
      pagination.currentPage = 1
      showNotice('error', res?.message || '加载订单列表失败')
    }
  } finally {
    loading.value = false
  }
}

const showOrderDetail = async (orderId) => {
  detailVisible.value = true
  detailLoading.value = true
  currentOrder.value = null
  currentDetails.value = []
  try {
    const res = await doctorApi.getDoctorDrugOrderDetail(orderId)
    if (res?.success) {
      currentOrder.value = res.payload?.order || null
      currentDetails.value = res.payload?.details || []
    } else {
      showNotice('error', res?.message || '获取订单详情失败')
    }
  } finally {
    detailLoading.value = false
  }
}

const cancelOrder = async (order) => {
  try {
    await ElMessageBox.confirm('确定要取消该药品订单吗？', '取消订单', {
      type: 'warning',
      confirmButtonText: '确定取消',
      cancelButtonText: '返回'
    })
  } catch {
    return
  }
  const res = await doctorApi.cancelDrugOrder(order.orderId)
  if (res?.success) {
    showNotice('success', res.message || '订单取消成功')
    await loadOrders()
  } else {
    showNotice('error', res?.message || '取消订单失败')
  }
}

const closeModal = () => {
  detailVisible.value = false
}

const clearFilters = async () => {
  filterPatientName.value = ''
  filterOrderId.value = ''
  filterOrderDate.value = ''
  await loadOrders()
}

onMounted(loadOrders)
</script>
