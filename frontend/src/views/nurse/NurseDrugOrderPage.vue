<template>
  <!-- 护士取药确认页面：护士根据医生关联范围确认患者药品订单的取药状态 -->
  <LegacyNurseLayout active="drug-orders">
    <section class="nurse-panel">
      <!-- ========== 顶部面板：标题 + 筛选工具栏 ========== -->
      <div class="nurse-panel-header">
        <div>
          <h3>取药确认</h3>
          <p>护士根据医生关联范围确认患者药品订单取药状态</p>
        </div>
        <!-- 工具栏：患者姓名搜索 + 订单日期筛选 + 查询/全部按钮 -->
        <div class="nurse-toolbar">
          <!-- 患者姓名搜索框：支持回车触发搜索、清除按钮触发搜索 -->
          <el-input
            v-model.trim="patientName"
            clearable
            placeholder="按患者姓名搜索"
            @keyup.enter="loadOrders"
            @clear="loadOrders"
          />
          <!-- 日期选择器：支持清除，清除后自动重新加载 -->
          <el-date-picker
            v-model="orderDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="订单日期"
            clearable
            @clear="loadOrders"
          />
          <!-- 查询按钮 -->
          <el-button :loading="loading" type="primary" @click="loadOrders">查询</el-button>
          <!-- 全部按钮：清空筛选条件 -->
          <el-button @click="clearFilters">全部</el-button>
        </div>
      </div>

      <!-- ========== 药品订单列表表格 ========== -->
      <el-table v-loading="loading" :data="pagedOrders" border stripe empty-text="暂无药品订单" class="nurse-table">
        <!-- 订单号 -->
        <el-table-column prop="orderId" label="订单号" width="90" />
        <!-- 患者姓名 -->
        <el-table-column prop="patientName" label="患者" min-width="120" />
        <!-- 医生姓名 -->
        <el-table-column prop="doctorName" label="医生" min-width="120" />
        <!-- 药房名称 -->
        <el-table-column prop="pharmacyName" label="药房" min-width="150" />
        <!-- 订单时间：格式化显示 -->
        <el-table-column prop="orderDate" label="订单时间" min-width="170">
          <template #default="{ row }">{{ formatDate(row.orderDate) }}</template>
        </el-table-column>
        <!-- 金额：格式化为货币 -->
        <el-table-column prop="totalPrice" label="金额" width="100">
          <template #default="{ row }">{{ formatCurrency(row.totalPrice) }}</template>
        </el-table-column>
        <!-- 取药状态：用不同颜色的标签显示 -->
        <el-table-column prop="pickupStatus" label="取药状态" width="110">
          <template #default="{ row }">
            <!-- 已取药显示绿色，其他显示橙色警告 -->
            <el-tag :type="row.pickupStatus === '已取药' ? 'success' : 'warning'">
              {{ row.pickupStatus || '未取药' }}
            </el-tag>
          </template>
        </el-table-column>
        <!-- 操作列：详情按钮 + 确认取药按钮（已取药/已完成时禁用） -->
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <div class="nurse-row-actions">
              <!-- 详情按钮：打开药品订单详情弹窗 -->
              <el-button size="small" @click="openDetail(row)">详情</el-button>
              <!-- 确认取药按钮：已取药或订单已完成时禁用 -->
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

      <!-- 分页组件 -->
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

    <!-- ========== 订单详情弹窗：订单基本信息 + 药品明细表格 ========== -->
    <el-dialog v-model="detailVisible" title="药品订单详情" width="720px">
      <!-- 订单基本信息：使用描述列表组件，两列布局 -->
      <el-descriptions v-if="currentOrder" :column="2" border>
        <el-descriptions-item label="订单号">{{ currentOrder.orderId }}</el-descriptions-item>
        <el-descriptions-item label="患者">{{ currentOrder.patientName }}</el-descriptions-item>
        <el-descriptions-item label="医生">{{ currentOrder.doctorName }}</el-descriptions-item>
        <el-descriptions-item label="药房">{{ currentOrder.pharmacyName }}</el-descriptions-item>
        <el-descriptions-item label="取药状态">{{ currentOrder.pickupStatus || '未取药' }}</el-descriptions-item>
        <el-descriptions-item label="确认护士">{{ currentOrder.pickupNurseName || '-' }}</el-descriptions-item>
      </el-descriptions>

      <!-- 药品明细表格：药品名、数量、小计金额 -->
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
/**
 * 护士取药确认页面
 * 功能：查看护士负责范围内的药品订单列表、按患者姓名/日期筛选、查看订单详情、确认取药
 * 确认取药操作将订单标记为"已取药"状态，只有"未取药"且订单未完成时才能操作
 * 数据流：onMounted 加载订单列表，筛选条件变化后手动查询
 * API 交互：通过 nurseApi 获取订单列表、订单详情、确认取药
 */
import { computed, onMounted, reactive, ref } from 'vue'
import LegacyNurseLayout from '../../components/LegacyNurseLayout.vue'
import * as nurseApi from '../../api/nurse' // 护士相关 API
import { showFeedback } from '../../utils/feedback'

/**
 * 将 Date 对象格式化为 YYYY-MM-DD 字符串
 * @param {Date} date - 日期对象
 * @returns {string} 格式化后的日期字符串
 */
const toDateInputValue = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

// ==================== 列表与筛选状态 ====================

/** 药品订单列表原始数据 */
const orders = ref([])
/** 列表加载状态 */
const loading = ref(false)
/** 分页状态 */
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
/** 患者姓名筛选关键字 */
const patientName = ref('')
/** 订单日期筛选，默认当天 */
const orderDate = ref(toDateInputValue(new Date()))

// ==================== 详情弹窗状态 ====================

/** 详情弹窗是否可见 */
const detailVisible = ref(false)
/** 当前查看的订单对象 */
const currentOrder = ref(null)
/** 当前订单的药品明细列表 */
const details = ref([])

// ==================== 格式化函数 ====================

/**
 * 格式化日期字符串：截取到分钟
 * @param {string} value - ISO 日期字符串
 * @returns {string} 格式化为 "YYYY-MM-DD HH:mm"
 */
const formatDate = (value) => {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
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
 * 分页后的订单列表
 */
const pagedOrders = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return orders.value.slice(start, start + pagination.pageSize)
})

// ==================== API 交互函数 ====================

/**
 * 加载药品订单列表：将筛选参数传给 nurseApi.getNurseDrugOrders
 * 请求成功后重置分页到第1页
 */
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

/**
 * 打开订单详情弹窗：调用 nurseApi.getNurseDrugOrderDetail 获取完整详情
 * 成功后填充 currentOrder 和 details
 * 失败时回退使用行数据作为 currentOrder（确保基本信息仍可展示）
 * @param {object} row - 表格行数据，需包含 orderId
 */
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

/**
 * 确认取药：调用 nurseApi.confirmNursePickup 接口
 * 将订单标记为"已取药"，成功后刷新订单列表
 * @param {object} row - 表格行数据，需包含 orderId
 */
const handlePickup = async (row) => {
  const res = await nurseApi.confirmNursePickup(row.orderId)
  if (res?.success) {
    showFeedback('success', res.message || '取药确认成功')
    await loadOrders()
  } else {
    showFeedback('error', res?.message || '取药确认失败')
  }
}

/**
 * 清空所有筛选条件并重新加载订单列表
 */
const clearFilters = async () => {
  patientName.value = ''
  orderDate.value = ''
  await loadOrders()
}

/**
 * 组件挂载生命周期：加载药品订单列表
 */
onMounted(loadOrders)
</script>
