<template>
  <!-- 医生药品订单管理页面：查看已创建的药品订单列表，支持筛选、查看详情、取消订单 -->
  <LegacyDoctorLayout active="drug-orders">
    <div id="prescription">
      <!-- ========== 筛选区：患者姓名、订单号、订单日期三维筛选 + 全部按钮 ========== -->
      <div class="search">
        <form class="ap" @submit.prevent="loadOrders">
          <span>患者姓名筛选</span>
          <!-- 患者姓名模糊搜索 -->
          <input v-model.trim="filterPatientName" type="text" name="pname" class="da">
          <span>订单号筛选</span>
          <!-- 订单号精确搜索 -->
          <input v-model.trim="filterOrderId" type="text" name="order_id" class="da">
          <span>订单日期筛选</span>
          <!-- 日期选择器 -->
          <input v-model="filterOrderDate" type="date" name="order_date" class="da">
          <input type="submit" value="确定" class="de">
          <!-- 全部按钮：清空筛选条件重新加载 -->
          <button class="filter-clear-btn" type="button" @click="clearFilters">全部</button>
        </form>
      </div>

      <!-- ========== 主内容区：药品订单列表表格 + 分页 ========== -->
      <div class="content">
        <div class="table-scroll">
          <table class="table">
            <!-- 表头：订单号、病人名称、医生名称、订单日期、状态、操作 -->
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
            <!-- 表体：逐行渲染 pagedOrders 计算属性中的订单数据 -->
            <tbody>
              <tr v-for="order in pagedOrders" :key="order.orderId">
                <td class="t1">{{ order.orderId }}</td>
                <td class="t2">{{ order.patientName || order.patientId }}</td>
                <td class="t2">{{ order.doctorName || order.doctorId }}</td>
                <td class="t4">{{ formatDate(order.orderDate) }}</td>
                <!-- 状态显示 -->
                <td class="t2">{{ order.status || '待取药' }}</td>
                <!-- 操作列：订单详情按钮 + 取消订单按钮（仅可取消时显示） -->
                <td class="t4 action-col order-action-col">
                  <div class="table-actions order-actions">
                    <!-- 订单详情按钮：点击打开详情弹窗 -->
                    <button class="button compact-action view-order-btn" @click="showOrderDetail(order.orderId)">订单详情</button>
                    <!-- 取消订单按钮：仅订单状态为"待取药"且未取药时显示 -->
                    <button
                      v-if="canCancel(order)"
                      class="button compact-action cancel-order-btn"
                      @click="cancelOrder(order)"
                    >
                      取消订单
                    </button>
                    <!-- 不可取消时显示灰色提示文字 -->
                    <span v-else class="action-muted">无法取消</span>
                  </div>
                </td>
              </tr>
              <!-- 空数据提示 -->
              <tr v-if="!loading && orders.length === 0">
                <td class="t4" colspan="6" style="text-align:center; color:#666;">暂无订单记录</td>
              </tr>
              <!-- 加载中提示 -->
              <tr v-if="loading">
                <td class="t4" colspan="6" style="text-align:center; color:#666;">加载中...</td>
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
            :total="orders.length"
            layout="total, sizes, prev, pager, next"
            background
            @size-change="pagination.currentPage = 1"
          />
        </div>
      </div>
    </div>

    <!-- ========== 订单详情弹窗：显示订单基础信息 + 药品明细表格 + 总计金额 ========== -->
    <div v-if="detailVisible" class="legacy-modal" @click.self="closeModal">
      <div class="modal-content">
        <!-- 关闭按钮 -->
        <button type="button" class="close" @click="closeModal">&times;</button>
        <h2>订单详情</h2>

        <!-- 加载中状态 -->
        <div v-if="detailLoading" class="loading"><p>加载中...</p></div>

        <!-- 详情主体：currentOrder 有值时渲染 -->
        <div v-else-if="currentOrder" id="order-detail-content">
          <!-- 订单基本信息：订单号、患者、医生、药房、药店地址、订单日期 -->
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

          <!-- 药品明细表格 -->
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
              <!-- 逐行渲染 currentDetails 中的药品明细 -->
              <tr v-for="detail in currentDetails" :key="detail.detailId">
                <td>{{ detail.medicationName }}</td>
                <td>{{ detail.quantity }}</td>
                <td>¥{{ formatCurrency(detail.price) }}</td>
                <td>¥{{ formatCurrency(detail.subtotal) }}</td>
              </tr>
            </tbody>
            <!-- 合计行：显示订单总价 -->
            <tfoot>
              <tr class="total-row">
                <td colspan="3" style="text-align: right; font-weight: bold;">总计:</td>
                <td style="font-weight: bold;">¥{{ formatCurrency(currentOrder.totalPrice) }}</td>
              </tr>
            </tfoot>
          </table>
        </div>
        <!-- 未找到订单时的替代文案 -->
        <div v-else class="detail-item">未找到订单信息</div>
      </div>
    </div>
  </LegacyDoctorLayout>
</template>

<script setup>
/**
 * 医生药品订单管理页面
 * 功能：查看医生创建的药品订单列表、按患者姓名/订单号/日期筛选、查看订单详情（含药品明细）、取消未取药的订单
 * 数据流：onMounted 时加载订单列表，点击详情时异步加载单个订单明细
 * API 交互：通过 doctorApi 获取列表、详情、取消订单
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus' // 弹窗确认组件
import LegacyDoctorLayout from '../../components/LegacyDoctorLayout.vue'
import * as doctorApi from '../../api/doctor'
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

// ==================== 筛选与列表状态 ====================

/** 患者姓名筛选关键字 */
const filterPatientName = ref('')
/** 订单号筛选关键字 */
const filterOrderId = ref('')
/** 订单日期筛选，默认当天 */
const filterOrderDate = ref(toDateInputValue(new Date()))
/** 订单列表原始数据 */
const orders = ref([])
/** 列表加载状态 */
const loading = ref(false)
/** 分页状态 */
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})

// ==================== 详情弹窗状态 ====================

/** 详情弹窗是否可见 */
const detailVisible = ref(false)
/** 详情弹窗加载中 */
const detailLoading = ref(false)
/** 当前查看的订单对象 */
const currentOrder = ref(null)
/** 当前订单的药品明细列表 */
const currentDetails = ref([])

/**
 * 显示提示消息
 * @param {'success'|'error'|'info'|'warning'} type - 消息类型
 * @param {string} text - 消息文本
 */
const showNotice = (type, text) => {
  showFeedback(type, text)
}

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

// ==================== 业务判断函数 ====================

/**
 * 判断订单是否可取消：订单状态为"待取药"且取药状态为"未取药"或"待取药"时才能取消
 * 已取药或已完成等状态不允许取消
 * @param {object} order - 订单对象，包含 status 和 pickupStatus
 * @returns {boolean} 是否可取消
 */
const canCancel = (order) => {
  const status = order.status || '待取药'
  const pickup = order.pickupStatus || '未取药'
  return status === '待取药' && (pickup === '未取药' || pickup === '待取药')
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
 * 加载订单列表：将筛选参数传给 doctorApi.getDoctorDrugOrders
 * 请求成功后重新计算分页数据，重置到第1页
 */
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

/**
 * 查看订单详情：调用 doctorApi.getDoctorDrugOrderDetail 获取单个订单的完整数据
 * 成功后填充 currentOrder 和 currentDetails
 * @param {string|number} orderId - 订单ID
 */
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

/**
 * 取消订单：先弹出确认弹窗，用户确认后调用 doctorApi.cancelDrugOrder 接口
 * 取消成功后刷新订单列表
 * @param {object} order - 订单对象，需包含 orderId
 */
const cancelOrder = async (order) => {
  // 弹出确认对话框
  try {
    await ElMessageBox.confirm('确定要取消该药品订单吗？', '取消订单', {
      type: 'warning',
      confirmButtonText: '确定取消',
      cancelButtonText: '返回'
    })
  } catch {
    // 用户点击取消或关闭弹窗
    return
  }
  const res = await doctorApi.cancelDrugOrder(order.orderId)
  if (res?.success) {
    showNotice('success', res.message || '订单取消成功')
    await loadOrders() // 刷新列表
  } else {
    showNotice('error', res?.message || '取消订单失败')
  }
}

/**
 * 关闭详情弹窗
 */
const closeModal = () => {
  detailVisible.value = false
}

/**
 * 清空所有筛选条件并重新加载订单列表
 */
const clearFilters = async () => {
  filterPatientName.value = ''
  filterOrderId.value = ''
  filterOrderDate.value = ''
  await loadOrders()
}

/**
 * 组件挂载生命周期：加载订单列表
 */
onMounted(loadOrders)
</script>
