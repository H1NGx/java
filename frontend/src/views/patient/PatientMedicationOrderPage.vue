<template>
  <LegacyPatientLayout active="drug-orders">
    <div id="medication">
      <div class="search">
        <form class="ap" @submit.prevent="loadOrders">
          <span>医生姓名筛选</span>
          <input v-model.trim="doctorNameFilter" type="text" name="doctor_name" class="da">
          <input type="submit" value="确定" class="de">
        </form>
      </div>

      <div class="content">
        <div class="table-scroll">
          <table class="table">
            <thead>
              <tr>
                <th class="t1">订单号</th>
                <th class="t2">患者姓名</th>
                <th class="t2">医生姓名</th>
                <th class="t2">药房名称</th>
                <th class="t2">订单时间</th>
                <th class="t1">总金额</th>
                <th class="t1">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="order in pagedOrders" :key="order.orderId">
                <td class="t1">{{ order.orderId }}</td>
                <td class="t2">{{ order.patientName || order.patientId }}</td>
                <td class="t2">{{ order.doctorName || order.doctorId }}</td>
                <td class="t2">{{ order.pharmacyName || order.pharmacyId }}</td>
                <td class="t2">{{ formatDate(order.orderDate) }}</td>
                <td class="t1">{{ formatCurrency(order.totalPrice) }}</td>
                <td class="t1">
                  <button class="button" @click="showOrderDetail(order.orderId)">药品详情</button>
                </td>
              </tr>
              <tr v-if="!loading && orders.length === 0">
                <td colspan="7" class="appointment-empty">暂无药品订单记录</td>
              </tr>
              <tr v-if="loading">
                <td colspan="7" class="appointment-empty">加载中...</td>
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

    <div v-if="dialogVisible" class="legacy-modal" @click.self="closeModal">
      <div class="modal-content">
        <button type="button" class="close" @click="closeModal">&times;</button>
        <h2>药品订单详情</h2>
        <div v-if="detailLoading" class="loading"><p>加载中...</p></div>
        <div v-else-if="currentOrder" class="medication-details">
          <div class="detail-item"><strong>订单号:</strong> {{ currentOrder.orderId }}</div>
          <div class="detail-item"><strong>患者姓名:</strong> {{ currentOrder.patientName || '无信息' }}</div>
          <div class="detail-item"><strong>医生姓名:</strong> {{ currentOrder.doctorName || '无信息' }}</div>
          <div class="detail-item"><strong>药房名称:</strong> {{ currentOrder.pharmacyName || '无信息' }}</div>
          <div class="detail-item"><strong>订单时间:</strong> {{ formatDate(currentOrder.orderDate) || '无信息' }}</div>
          <div class="detail-item pickup-row">
            <strong>取药状态:</strong>
            <span id="pickupStatus">{{ pickupStatusText }}</span>
            <span style="margin-left: 16px;"><strong>订单状态:</strong> {{ currentOrder.status || '待取药' }}</span>
            <span class="pickup-note">取药确认由护士完成</span>
          </div>

          <h3>药品明细</h3>
          <table v-if="details.length" class="medication-table">
            <thead>
              <tr>
                <th>药品名称</th>
                <th>单价</th>
                <th>数量</th>
                <th>小计</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="detail in details" :key="detail.detailId">
                <td>{{ detail.medicationName || detail.name || '未知药品' }}</td>
                <td>{{ formatCurrency(detail.price) }}</td>
                <td>{{ detail.quantity || 0 }}</td>
                <td>{{ formatCurrency(detail.subtotal) }}</td>
              </tr>
            </tbody>
          </table>
          <p v-else>无药品信息</p>
          <div class="total-price">订单总价: {{ formatCurrency(currentOrder.totalPrice) }}</div>
        </div>
        <div v-else class="detail-item">未找到订单信息</div>
      </div>
    </div>
  </LegacyPatientLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import LegacyPatientLayout from '../../components/LegacyPatientLayout.vue'
import * as patientApi from '../../api/patient'
import { showFeedback } from '../../utils/feedback'

const doctorNameFilter = ref('')
const orders = ref([])
const loading = ref(false)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
const detailLoading = ref(false)
const dialogVisible = ref(false)
const currentOrder = ref(null)
const details = ref([])

const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '0'
  return Number(value).toFixed(2)
}

const pickupStatusText = computed(() => currentOrder.value?.pickupStatus || '未取药')

const pagedOrders = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return orders.value.slice(start, start + pagination.pageSize)
})

const loadOrders = async () => {
  loading.value = true
  try {
    const params = {}
    if (doctorNameFilter.value) params.doctorName = doctorNameFilter.value
    const res = await patientApi.getPatientDrugOrders(params)
    if (res?.success) {
      orders.value = res.payload?.orders || []
      pagination.currentPage = 1
    } else {
      showFeedback('error', res?.message || '加载药品订单失败')
    }
  } finally {
    loading.value = false
  }
}

const showOrderDetail = async (orderId) => {
  dialogVisible.value = true
  detailLoading.value = true
  currentOrder.value = null
  details.value = []
  try {
    const res = await patientApi.getPatientDrugOrderDetail(orderId)
    if (res?.success) {
      currentOrder.value = res.payload?.order || null
      details.value = res.payload?.details || []
    } else {
      showFeedback('error', res?.message || '加载订单详情失败')
    }
  } finally {
    detailLoading.value = false
  }
}

const closeModal = () => {
  dialogVisible.value = false
}

onMounted(loadOrders)
</script>
