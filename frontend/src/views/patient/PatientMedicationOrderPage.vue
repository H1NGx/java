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
              <tr v-for="order in orders" :key="order.orderId">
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
            <button
              class="button"
              style="margin-left: 16px;"
              :disabled="!pickupEnabled || confirmingPickup"
              @click="confirmPickup"
            >
              {{ pickupButtonText }}
            </button>
          </div>
          <div v-if="pickupFeedback" class="detail-item" :style="{ color: pickupFeedbackColor }">
            {{ pickupFeedback }}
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
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import LegacyPatientLayout from '../../components/LegacyPatientLayout.vue'
import * as patientApi from '../../api/patient'

const doctorNameFilter = ref('')
const orders = ref([])
const loading = ref(false)
const detailLoading = ref(false)
const dialogVisible = ref(false)
const currentOrder = ref(null)
const details = ref([])
const confirmingPickup = ref(false)
const pickupFeedback = ref('')
const pickupFeedbackColor = ref('#2f855a')

const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '0'
  return Number(value).toFixed(2)
}

const pickupStatusText = computed(() => currentOrder.value?.pickupStatus || '未取药')

const pickupEnabled = computed(() => {
  if (!currentOrder.value) return false
  return currentOrder.value.pickupStatus !== '已取药' && currentOrder.value.status !== '已完成'
})

const pickupButtonText = computed(() => {
  if (confirmingPickup.value) return '提交中...'
  return pickupEnabled.value ? '确认取药' : '已取药'
})

const loadOrders = async () => {
  loading.value = true
  try {
    const params = doctorNameFilter.value ? { doctorName: doctorNameFilter.value } : {}
    const res = await patientApi.getPatientDrugOrders(params)
    if (res?.success) {
      orders.value = res.payload?.orders || []
    } else {
      ElMessage.error(res?.message || '加载药品订单失败')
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
  pickupFeedback.value = ''
  try {
    const res = await patientApi.getPatientDrugOrderDetail(orderId)
    if (res?.success) {
      currentOrder.value = res.payload?.order || null
      details.value = res.payload?.details || []
    } else {
      ElMessage.error(res?.message || '加载订单详情失败')
    }
  } finally {
    detailLoading.value = false
  }
}

const confirmPickup = async () => {
  if (!currentOrder.value || !pickupEnabled.value) return
  confirmingPickup.value = true
  pickupFeedback.value = ''
  try {
    const res = await patientApi.confirmPickup(currentOrder.value.orderId)
    if (res?.success) {
      currentOrder.value.pickupStatus = res.payload?.pickupStatus || '已取药'
      currentOrder.value.status = res.payload?.orderStatus || '已完成'
      pickupFeedbackColor.value = '#2f855a'
      pickupFeedback.value = '已确认取药'
      await loadOrders()
    } else {
      pickupFeedbackColor.value = '#c53030'
      pickupFeedback.value = res?.message || '确认取药失败'
    }
  } finally {
    confirmingPickup.value = false
  }
}

const closeModal = () => {
  dialogVisible.value = false
}

onMounted(loadOrders)
</script>
