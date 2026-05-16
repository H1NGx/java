<template>
  <LegacyNurseLayout active="drug-orders">
    <section class="nurse-panel">
      <div class="nurse-panel-header">
        <div>
          <h3>取药确认</h3>
          <p>护士根据医生关联范围确认患者药品订单取药状态</p>
        </div>
        <div class="nurse-toolbar">
          <el-input
            v-model.trim="patientName"
            clearable
            placeholder="按患者姓名搜索"
            @keyup.enter="loadOrders"
            @clear="loadOrders"
          />
          <el-date-picker
            v-model="orderDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="订单日期"
            clearable
            @clear="loadOrders"
          />
          <el-button :loading="loading" type="primary" @click="loadOrders">查询</el-button>
          <el-button @click="clearFilters">全部</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="pagedOrders" border stripe empty-text="暂无药品订单" class="nurse-table">
        <el-table-column prop="orderId" label="订单号" width="90" />
        <el-table-column prop="patientName" label="患者" min-width="120" />
        <el-table-column prop="doctorName" label="医生" min-width="120" />
        <el-table-column prop="pharmacyName" label="药房" min-width="150" />
        <el-table-column prop="orderDate" label="订单时间" min-width="170">
          <template #default="{ row }">{{ formatDate(row.orderDate) }}</template>
        </el-table-column>
        <el-table-column prop="totalPrice" label="金额" width="100">
          <template #default="{ row }">{{ formatCurrency(row.totalPrice) }}</template>
        </el-table-column>
        <el-table-column prop="pickupStatus" label="取药状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.pickupStatus === '已取药' ? 'success' : 'warning'">
              {{ row.pickupStatus || '未取药' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <div class="nurse-row-actions">
              <el-button size="small" @click="openDetail(row)">详情</el-button>
              <el-button
                size="small"
                type="success"
                :disabled="row.pickupStatus === '已取药' || row.status === '已完成'"
                @click="handlePickup(row)"
              >
                确认取药
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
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
    </section>

    <el-dialog v-model="detailVisible" title="药品订单详情" width="720px">
      <el-descriptions v-if="currentOrder" :column="2" border>
        <el-descriptions-item label="订单号">{{ currentOrder.orderId }}</el-descriptions-item>
        <el-descriptions-item label="患者">{{ currentOrder.patientName }}</el-descriptions-item>
        <el-descriptions-item label="医生">{{ currentOrder.doctorName }}</el-descriptions-item>
        <el-descriptions-item label="药房">{{ currentOrder.pharmacyName }}</el-descriptions-item>
        <el-descriptions-item label="取药状态">{{ currentOrder.pickupStatus || '未取药' }}</el-descriptions-item>
        <el-descriptions-item label="确认护士">{{ currentOrder.pickupNurseName || '-' }}</el-descriptions-item>
      </el-descriptions>
      <el-table :data="details" border class="nurse-detail-table" empty-text="暂无药品明细">
        <el-table-column prop="medicationName" label="药品" />
        <el-table-column prop="quantity" label="数量" width="100" />
        <el-table-column prop="subtotal" label="小计" width="120">
          <template #default="{ row }">{{ formatCurrency(row.subtotal) }}</template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </LegacyNurseLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import LegacyNurseLayout from '../../components/LegacyNurseLayout.vue'
import * as nurseApi from '../../api/nurse'
import { showFeedback } from '../../utils/feedback'

const toDateInputValue = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const orders = ref([])
const loading = ref(false)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
const patientName = ref('')
const orderDate = ref(toDateInputValue(new Date()))
const detailVisible = ref(false)
const currentOrder = ref(null)
const details = ref([])

const formatDate = (value) => {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '0.00'
  return Number(value).toFixed(2)
}

const pagedOrders = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return orders.value.slice(start, start + pagination.pageSize)
})

const loadOrders = async () => {
  loading.value = true
  try {
    const params = {}
    if (patientName.value) params.patientName = patientName.value
    if (orderDate.value) params.date = orderDate.value
    const res = await nurseApi.getNurseDrugOrders(params)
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

const openDetail = async (row) => {
  detailVisible.value = true
  currentOrder.value = null
  details.value = []
  const res = await nurseApi.getNurseDrugOrderDetail(row.orderId)
  if (res?.success) {
    currentOrder.value = res.payload?.order || row
    details.value = res.payload?.details || []
  } else {
    showFeedback('error', res?.message || '加载订单详情失败')
  }
}

const handlePickup = async (row) => {
  const res = await nurseApi.confirmNursePickup(row.orderId)
  if (res?.success) {
    showFeedback('success', res.message || '取药确认成功')
    await loadOrders()
  } else {
    showFeedback('error', res?.message || '取药确认失败')
  }
}

const clearFilters = async () => {
  patientName.value = ''
  orderDate.value = ''
  await loadOrders()
}

onMounted(loadOrders)
</script>
