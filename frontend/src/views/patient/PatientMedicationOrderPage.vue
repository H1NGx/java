<!--
  患者药品订单页面 (PatientMedicationOrderPage)
  -----------------------------------------------------------
  组件用途：患者端查看本人的药品订单记录，支持按医生姓名筛选，点击每条订单可弹窗查看药品明细。
  布局结构：使用 LegacyPatientLayout 布局组件包裹，通过 active="drug-orders" 高亮当前导航项。

  模板结构概览：
  - 搜索筛选区 (.search)：医生姓名字段筛选，输入后点击"确定"提交
  - 订单表格区 (.content > .table-scroll)：展示订单号、患者姓名、医生姓名、药房名称、订单时间、总金额、操作列
  - 药品明细弹窗 (.legacy-modal)：展示订单详情、药品明细表格（名称/单价/数量/小计）、取药状态、订单总价
  - Element Plus 分页组件

  数据流向：
  - 页面挂载时调用 loadOrders() 获取全部药品订单
  - 用户输入医生姓名筛选 + 点击确定 -> loadOrders({ doctorName })
  - 点击"药品详情" -> showOrderDetail(orderId) -> 弹窗展示订单和药品明细

  API 交互：
  - patientApi.getPatientDrugOrders(params)：获取患者药品订单列表，支持医生姓名筛选
  - patientApi.getPatientDrugOrderDetail(orderId)：获取单条订单详情及药品明细
-->
<template>
  <!-- LegacyPatientLayout：患者端统一布局，active="drug-orders" 高亮"药品管理"导航项 -->
  <LegacyPatientLayout active="drug-orders">
    <div id="medication">
      <!-- ==================== 搜索筛选区域 ==================== -->
      <div class="search">
        <!-- 筛选表单，@submit.prevent 阻止默认提交，改用 loadOrders -->
        <form class="ap" @submit.prevent="loadOrders">
          <span>医生姓名筛选</span>
          <!-- 医生姓名输入框，v-model.trim 自动去除首尾空格 -->
          <input v-model.trim="doctorNameFilter" type="text" name="doctor_name" class="da">
          <input type="submit" value="确定" class="de">
        </form>
      </div>

      <!-- ==================== 药品订单表格区域 ==================== -->
      <div class="content">
        <!-- 可滚动容器包裹表格 -->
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
              <!-- 遍历当前分页的订单数据 pagedOrders -->
              <tr v-for="order in pagedOrders" :key="order.orderId">
                <td class="t1">{{ order.orderId }}</td>
                <td class="t2">{{ order.patientName || order.patientId }}</td>
                <td class="t2">{{ order.doctorName || order.doctorId }}</td>
                <td class="t2">{{ order.pharmacyName || order.pharmacyId }}</td>
                <td class="t2">{{ formatDate(order.orderDate) }}</td>
                <!-- formatCurrency 格式化总金额 -->
                <td class="t1">{{ formatCurrency(order.totalPrice) }}</td>
                <td class="t1">
                  <!-- 点击触发 showOrderDetail 打开药品明细弹窗 -->
                  <button class="button" @click="showOrderDetail(order.orderId)">药品详情</button>
                </td>
              </tr>
              <!-- 空状态提示 -->
              <tr v-if="!loading && orders.length === 0">
                <td colspan="7" class="appointment-empty">暂无药品订单记录</td>
              </tr>
              <!-- 加载状态提示 -->
              <tr v-if="loading">
                <td colspan="7" class="appointment-empty">加载中...</td>
              </tr>
            </tbody>
          </table>
        </div>
        <!-- Element Plus 分页组件 -->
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

    <!-- ==================== 药品订单详情弹窗 ==================== -->
    <!-- v-if 控制弹窗显示/销毁，@click.self 点击遮罩关闭 -->
    <div v-if="dialogVisible" class="legacy-modal" @click.self="closeModal">
      <div class="modal-content">
        <!-- 关闭按钮 -->
        <button type="button" class="close" @click="closeModal">&times;</button>
        <h2>药品订单详情</h2>
        <!-- 详情加载中 -->
        <div v-if="detailLoading" class="loading"><p>加载中...</p></div>
        <!-- 详情加载完成：展示订单基本信息 -->
        <div v-else-if="currentOrder" class="medication-details">
          <div class="detail-item"><strong>订单号:</strong> {{ currentOrder.orderId }}</div>
          <div class="detail-item"><strong>患者姓名:</strong> {{ currentOrder.patientName || '无信息' }}</div>
          <div class="detail-item"><strong>医生姓名:</strong> {{ currentOrder.doctorName || '无信息' }}</div>
          <div class="detail-item"><strong>药房名称:</strong> {{ currentOrder.pharmacyName || '无信息' }}</div>
          <div class="detail-item"><strong>订单时间:</strong> {{ formatDate(currentOrder.orderDate) || '无信息' }}</div>
          <!-- 取药状态行：展示 pickupStatus 和订单状态，并提示"取药确认由护士完成" -->
          <div class="detail-item pickup-row">
            <strong>取药状态:</strong>
            <span id="pickupStatus">{{ pickupStatusText }}</span>
            <span style="margin-left: 16px;"><strong>订单状态:</strong> {{ currentOrder.status || '待取药' }}</span>
            <span class="pickup-note">取药确认由护士完成</span>
          </div>

          <!-- ========== 药品明细子表格 ========== -->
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
              <!-- 遍历药品明细列表 -->
              <tr v-for="detail in details" :key="detail.detailId">
                <td>{{ detail.medicationName || detail.name || '未知药品' }}</td>
                <td>{{ formatCurrency(detail.price) }}</td>
                <td>{{ detail.quantity || 0 }}</td>
                <td>{{ formatCurrency(detail.subtotal) }}</td>
              </tr>
            </tbody>
          </table>
          <!-- 无药品信息的降级显示 -->
          <p v-else>无药品信息</p>
          <!-- 订单总价 -->
          <div class="total-price">订单总价: {{ formatCurrency(currentOrder.totalPrice) }}</div>
        </div>
        <!-- 无订单信息的降级显示 -->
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

// ==================== 响应式状态 ====================

/** 医生姓名筛选关键词 */
const doctorNameFilter = ref('')
/** 药品订单列表数据 */
const orders = ref([])
/** 表格加载状态 */
const loading = ref(false)
/** 分页状态：当前页码和每页条数 */
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
/** 订单详情弹窗的加载状态 */
const detailLoading = ref(false)
/** 订单详情弹窗的显示/隐藏 */
const dialogVisible = ref(false)
/** 当前查看的订单详情数据 */
const currentOrder = ref(null)
/** 订单的药品明细列表 */
const details = ref([])

// ==================== 工具函数 ====================

/**
 * 格式化日期字段：将 ISO 字符串中的 T 替换为空格并截取前 19 位
 * @param {*} value - 日期原始值
 * @returns {string} 格式化的日期字符串
 */
const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

/**
 * 格式化金额为保留两位小数的数字字符串
 * @param {*} value - 金额原始值
 * @returns {string} 格式化金额字符串，无效值返回 '0'
 */
const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '0'
  return Number(value).toFixed(2)
}

// ==================== 计算属性 ====================

/**
 * 取药状态文本：从 currentOrder 中取 pickupStatus，无值时显示"未取药"
 * @returns {string} 取药状态文本
 */
const pickupStatusText = computed(() => currentOrder.value?.pickupStatus || '未取药')

/**
 * 根据分页状态从完整 orders 数组中切片出当前页数据
 * @returns {Array} 当前页的药品订单数组
 */
const pagedOrders = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return orders.value.slice(start, start + pagination.pageSize)
})

// ==================== 数据加载函数 ====================

/**
 * 加载患者药品订单列表
 * 调用 patientApi.getPatientDrugOrders(params) API
 * 支持按医生姓名 (doctorName) 筛选
 * 成功后将数据写入 orders，失败则展示错误提示
 * @returns {Promise<void>}
 */
const loadOrders = async () => {
  loading.value = true
  try {
    const params = {}
    // 如果填写了医生姓名筛选关键词，则添加到请求参数中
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

/**
 * 查看订单详情（打开弹窗）
 * 1. 打开弹窗并设置加载态
 * 2. 调用 patientApi.getPatientDrugOrderDetail(orderId) API
 * 3. 将返回的 order 和 details 写入对应的 ref 中
 * @param {number|string} orderId - 药品订单 ID
 * @returns {Promise<void>}
 */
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

/**
 * 关闭订单详情弹窗
 */
const closeModal = () => {
  dialogVisible.value = false
}

// ==================== 生命周期 ====================

/** 组件挂载时立即加载药品订单列表 */
onMounted(loadOrders)
</script>
