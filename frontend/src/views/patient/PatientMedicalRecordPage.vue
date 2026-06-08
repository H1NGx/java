<!--
  患者医疗记录页面 (PatientMedicalRecordPage)
  -----------------------------------------------------------
  组件用途：患者端查看本人所有医疗记录（就诊记录），点击每条记录可弹窗查看处方详情。
  布局结构：使用 LegacyPatientLayout 布局组件包裹，通过 active="records" 高亮当前导航项。

  模板结构概览：
  - 医疗记录表格区 (.content > .table-scroll)：展示医生名称、病房号、病房位置、费用、时间、操作列
  - 处方详情弹窗 (.legacy-modal)：点击"查看处方"按钮后弹出的模态框，展示患者信息、医生信息、药品、诊断等
  - Element Plus 分页组件

  数据流向：
  - 页面挂载时调用 loadRecords() 获取医疗记录列表
  - 点击"查看处方" -> showPrescription(recordId) -> 弹窗展示处方详情

  API 交互：
  - patientApi.getPatientMedicalRecords()：获取当前患者的医疗记录列表
  - patientApi.getPatientMedicalRecordDetail(recordId)：获取单条记录的处方详情（含药品信息）
-->
<template>
  <!-- LegacyPatientLayout：患者端统一布局，active="records" 高亮"医疗记录"导航项 -->
  <LegacyPatientLayout active="records">
    <div id="prescription">
      <!-- ==================== 医疗记录表格区域 ==================== -->
      <div class="content">
        <!-- 可滚动容器包裹表格 -->
        <div class="table-scroll">
          <table class="table">
            <thead>
              <tr>
                <th class="t2">医生名称</th>
                <th class="t2">病房号</th>
                <th class="t2">病房位置</th>
                <th class="t2">病房价钱</th>
                <th class="t2">时间</th>
                <th class="t4">操作</th>
              </tr>
            </thead>
            <tbody>
              <!-- 遍历当前分页的医疗记录 pagedRecords -->
              <tr v-for="record in pagedRecords" :key="record.recordId">
                <td class="t2">{{ record.doctorName || record.doctorId }}</td>
                <!-- wardLabel 格式化显示病房信息：wardId（状态） -->
                <td class="t2">{{ wardLabel(record) }}</td>
                <td class="t2">{{ record.wardLocation || '--' }}</td>
                <!-- formatCurrency 格式化金额为 ¥x.xx -->
                <td class="t2">{{ formatCurrency(record.wardCost) }}</td>
                <td class="t2">{{ formatDate(record.recordDate) }}</td>
                <td class="t4">
                  <!-- 点击触发 showPrescription 打开处方详情弹窗 -->
                  <button class="button" @click="showPrescription(record.recordId)">查看处方</button>
                </td>
              </tr>
              <!-- 空状态提示 -->
              <tr v-if="!loading && records.length === 0">
                <td colspan="6" class="appointment-empty">暂无医疗记录</td>
              </tr>
              <!-- 加载状态提示 -->
              <tr v-if="loading">
                <td colspan="6" class="appointment-empty">加载中...</td>
              </tr>
            </tbody>
          </table>
        </div>
        <!-- Element Plus 分页组件：支持每页 10/15/20 条切换 -->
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

    <!-- ==================== 处方详情弹窗 ==================== -->
    <!-- v-if 控制弹窗显示/销毁，@click.self 点击遮罩关闭 -->
    <div v-if="dialogVisible" class="legacy-modal" @click.self="closeModal">
      <div class="modal-content">
        <!-- 关闭按钮 -->
        <button type="button" class="close" @click="closeModal">&times;</button>
        <h2>处方详情</h2>
        <!-- 详情加载中 -->
        <div v-if="detailLoading" class="loading"><p>加载中...</p></div>
        <!-- 详情加载完成：展示患者信息、医生信息、药品、诊断等 -->
        <div v-else-if="currentRecord" class="prescription-details">
          <div class="detail-item"><strong>患者姓名</strong> {{ currentRecord.patientName || '无信息' }}</div>
          <div class="detail-item"><strong>年龄:</strong> {{ currentRecord.patientAge || '无信息' }}</div>
          <div class="detail-item"><strong>性别:</strong> {{ currentRecord.patientGender || '无信息' }}</div>
          <div class="detail-item"><strong>身份证号:</strong> {{ currentRecord.patientIdCard || '无信息' }}</div>
          <div class="detail-item"><strong>医生姓名:</strong> {{ currentRecord.doctorName || '无信息' }}</div>
          <div class="detail-item"><strong>科室:</strong> {{ currentRecord.departmentName || '无信息' }}</div>
          <!-- medicationNames 计算属性：将药品数组拼接为逗号分隔的字符串 -->
          <div class="detail-item"><strong>药品名称:</strong> {{ medicationNames }}</div>
          <div class="detail-item"><strong>诊断结果:</strong> {{ currentRecord.diagnosis || '无诊断信息' }}</div>
          <div class="detail-item"><strong>处方日期:</strong> {{ formatDate(currentRecord.recordDate) || '无日期信息' }}</div>
        </div>
        <!-- 无处方信息的降级显示 -->
        <div v-else class="detail-item">未找到处方信息</div>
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

/** 医疗记录列表数据 */
const records = ref([])
/** 表格加载状态 */
const loading = ref(false)
/** 分页状态 */
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
/** 处方详情弹窗的加载状态 */
const detailLoading = ref(false)
/** 处方详情弹窗的显示/隐藏 */
const dialogVisible = ref(false)
/** 当前查看的处方记录数据 */
const currentRecord = ref(null)
/** 处方中的药品列表 */
const medications = ref([])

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
 * 格式化金额为人民币显示格式
 * @param {*} value - 金额原始值
 * @returns {string} 格式化金额字符串，如 ¥100.00，无效值返回 '--'
 */
const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '--'
  return `¥${Number(value).toFixed(2)}`
}

/**
 * 格式化病房标签：wardId 加上括号中的 wardStatus
 * @param {Object} record - 医疗记录对象
 * @returns {string} 病房标签字符串，如 "302（住院中）"
 */
const wardLabel = (record) => {
  if (record.wardId) {
    return `${record.wardId}${record.wardStatus ? `（${record.wardStatus}）` : ''}`
  }
  return record.wardStatus || '--'
}

// ==================== 计算属性 ====================

/**
 * 将药品数组转换为逗号分隔的药品名称字符串
 * 支持药品对象中可能出现的不同属性名：name 或 medicationName
 * @returns {string} 药品名称拼接结果
 */
const medicationNames = computed(() => {
  if (!medications.value.length) return '无药品信息'
  return medications.value
    .map(item => typeof item === 'string' ? item : (item.name || item.medicationName))
    .filter(Boolean)
    .join(', ') || '无药品信息'
})

/**
 * 根据分页状态从完整 records 数组中切片出当前页数据
 * @returns {Array} 当前页的医疗记录数组
 */
const pagedRecords = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return records.value.slice(start, start + pagination.pageSize)
})

// ==================== 数据加载函数 ====================

/**
 * 加载当前患者的医疗记录列表
 * 调用 patientApi.getPatientMedicalRecords() API
 * 成功后将数据写入 records，失败则展示错误提示
 * @returns {Promise<void>}
 */
const loadRecords = async () => {
  loading.value = true
  try {
    const res = await patientApi.getPatientMedicalRecords()
    if (res?.success) {
      records.value = res.payload?.records || []
      pagination.currentPage = 1
    } else {
      showFeedback('error', res?.message || '加载医疗记录失败')
    }
  } finally {
    loading.value = false
  }
}

/**
 * 查看处方详情（打开弹窗）
 * 1. 打开弹窗并设置加载态
 * 2. 调用 patientApi.getPatientMedicalRecordDetail(recordId) API
 * 3. 将返回的 record 和 medications 写入对应的 ref 中
 * @param {number|string} recordId - 医疗记录 ID
 * @returns {Promise<void>}
 */
const showPrescription = async (recordId) => {
  dialogVisible.value = true
  detailLoading.value = true
  currentRecord.value = null
  medications.value = []
  try {
    const res = await patientApi.getPatientMedicalRecordDetail(recordId)
    if (res?.success) {
      currentRecord.value = res.payload?.record || res.payload || null
      medications.value = res.payload?.medications || []
    } else {
      showFeedback('error', res?.message || '加载处方详情失败')
    }
  } finally {
    detailLoading.value = false
  }
}

/**
 * 关闭处方详情弹窗
 */
const closeModal = () => {
  dialogVisible.value = false
}

// ==================== 生命周期 ====================

/** 组件挂载时立即加载医疗记录列表 */
onMounted(loadRecords)
</script>
