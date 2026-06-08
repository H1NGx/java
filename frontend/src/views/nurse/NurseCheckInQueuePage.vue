<template>
  <!-- 护士签到队列页面：查看当日患者签到情况，按处理状态和签到时间排序，支持开始就诊操作 -->
  <LegacyNurseLayout active="check-ins">
    <section class="nurse-panel">
      <!-- ========== 顶部面板：标题 + 日期筛选器 ========== -->
      <div class="nurse-panel-header">
        <div>
          <!-- 动态标题：显示 X.X日签到情况 -->
          <h3>{{ queueTitle }}</h3>
          <p>患者自助签到后，护士按处理状态和签到时间安排就诊</p>
        </div>
        <!-- 日期筛选区域：日期选择器 + 查询按钮 -->
        <div class="nurse-date-filter">
          <!-- 日期选择器：使用 element-plus 的 DatePicker，格式 YYYY-MM-DD，不可清除 -->
          <el-date-picker
            v-model="queueDate"
            type="date"
            value-format="YYYY-MM-DD"
            :clearable="false"
          />
          <!-- 查询按钮：加载选中日期的签到队列 -->
          <el-button :loading="loading" type="primary" @click="loadQueue">查询</el-button>
        </div>
      </div>

      <!-- ========== 签到队列表格：element-plus 表格，带边框和斑马纹 ========== -->
      <el-table
        v-loading="loading"
        :data="pagedQueue"
        border
        stripe
        :empty-text="`${queueTitle}暂无待处理预约`"
        class="nurse-table"
      >
        <!-- 号序列：显示排号数字 -->
        <el-table-column prop="sequenceNo" label="号序" width="90">
          <template #default="{ row }">
            <!-- 有号序时显示绿色标签 -->
            <el-tag v-if="row.sequenceNo" type="success">第 {{ row.sequenceNo }} 号</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <!-- 患者姓名列 -->
        <el-table-column prop="patientName" label="患者" min-width="120" />
        <!-- 医生姓名列 -->
        <el-table-column prop="doctorName" label="医生" min-width="120" />
        <!-- 科室列 -->
        <el-table-column prop="departmentName" label="科室" min-width="120" />
        <!-- 预约时间列：格式化显示 -->
        <el-table-column prop="appointmentDate" label="预约时间" min-width="170">
          <template #default="{ row }">{{ formatDate(row.appointmentDate) }}</template>
        </el-table-column>
        <!-- 状态列：用不同颜色的标签显示 -->
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <!-- 操作列：固定在右侧，根据状态显示不同按钮 -->
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <div class="nurse-row-actions">
              <!-- 操作按钮：根据 queueAction 返回的配置动态渲染 -->
              <el-button
                size="small"
                :type="queueAction(row).type"
                :plain="queueAction(row).plain"
                :disabled="queueAction(row).disabled"
                @click="handleStart(row)"
              >
                {{ queueAction(row).label }}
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
          :total="queue.length"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="pagination.currentPage = 1"
        />
      </div>
    </section>
  </LegacyNurseLayout>
</template>

<script setup>
/**
 * 护士签到队列页面
 * 功能：按日期查看患者签到情况，对"已签到"的患者执行"开始就诊"操作
 * 状态机：待就诊(未签到) -> 已签到 -> 就诊中 -> 已完成/住院中/已出院
 * 护士只能对"已签到"状态的患者点击"开始就诊"
 * 数据流：onMounted 加载今日队列，切换日期自动重新加载，点击查询手动加载
 * API 交互：通过 nurseApi 获取签到队列列表和触发开始就诊
 */
import { computed, onMounted, reactive, ref, watch } from 'vue'
import LegacyNurseLayout from '../../components/LegacyNurseLayout.vue'
import * as nurseApi from '../../api/nurse' // 护士相关 API
import { showFeedback } from '../../utils/feedback'

/** 签到队列数据 */
const queue = ref([])
/** 加载状态 */
const loading = ref(false)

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
/** 今天的日期字符串 */
const todayDate = toDateInputValue(new Date())
/** 队列日期筛选，默认今天 */
const queueDate = ref(todayDate)
/** 分页状态 */
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})

// ==================== 计算属性 ====================

/**
 * 队列标题：根据选中日期生成 "X.Y日签到情况" 格式
 */
const queueTitle = computed(() => {
  const [, month, day] = queueDate.value.split('-')
  return `${Number(month)}.${Number(day)}日签到情况`
})

/**
 * 分页后的队列数据
 */
const pagedQueue = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return queue.value.slice(start, start + pagination.pageSize)
})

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

// ==================== 状态判断函数 ====================

/**
 * 获取状态对应的 element-plus tag 类型（颜色）
 * @param {string} status - 预约状态
 * @returns {string} tag 类型：warning/primary/success/info
 */
const statusType = (status) => {
  if (status === '待就诊') return 'warning'
  if (status === '已签到') return 'primary'
  if (status === '就诊中') return 'success'
  if (status === '住院中') return 'success'
  if (status === '已完成') return 'info'
  if (status === '已出院') return 'info'
  return 'info'
}

/**
 * 获取状态显示文本：将"待就诊"显示为"未签到"
 * @param {string} status - 预约状态
 * @returns {string} 显示文本
 */
const statusLabel = (status) => {
  return status === '待就诊' ? '未签到' : (status || '未签到')
}

/**
 * 判断当前选择的日期是否已过期（早于今天）
 * @returns {boolean}
 */
const isExpired = () => {
  return queueDate.value < todayDate
}

/**
 * 获取每行操作按钮的配置：根据行状态返回不同的按钮样式和文案
 * 只有"已签到"状态可点击"开始就诊"
 * 过期日期的"待就诊"记录显示"预约过期"且禁用
 * @param {object} row - 队列行数据
 * @returns {{ label: string, type: string, plain: boolean, disabled: boolean }} 按钮配置
 */
const queueAction = (row) => {
  // 已签到：可执行开始就诊操作
  if (row.status === '已签到') {
    return { label: '开始就诊', type: 'success', plain: false, disabled: false }
  }
  // 待就诊：若日期过期显示"预约过期"，否则显示"未签到"（均不可操作）
  if (row.status === '待就诊') {
    return isExpired()
      ? { label: '预约过期', type: 'info', plain: true, disabled: true }
      : { label: '未签到', type: 'warning', plain: true, disabled: true }
  }
  // 就诊中：仅显示状态，不可操作
  if (row.status === '就诊中') {
    return { label: '就诊中', type: 'primary', plain: true, disabled: true }
  }
  // 住院中：仅显示状态
  if (row.status === '住院中') {
    return { label: '住院中', type: 'success', plain: true, disabled: true }
  }
  // 已完成就诊
  if (row.status === '已完成') {
    return { label: '已完成就诊', type: 'info', plain: true, disabled: true }
  }
  // 已出院
  if (row.status === '已出院') {
    return { label: '已出院', type: 'info', plain: true, disabled: true }
  }
  // 未知状态：不可操作
  return { label: '不可操作', type: 'info', plain: true, disabled: true }
}

// ==================== API 交互函数 ====================

/**
 * 加载签到队列：调用 nurseApi.getTodayCheckIns 获取指定日期的签到数据
 * 成功后重置分页到第1页
 */
const loadQueue = async () => {
  loading.value = true
  try {
    const res = await nurseApi.getTodayCheckIns(queueDate.value)
    if (res?.success) {
      queue.value = res.payload?.appointments || []
      pagination.currentPage = 1
    } else {
      showFeedback('error', res?.message || '加载签到队列失败')
    }
  } finally {
    loading.value = false
  }
}

/**
 * 处理开始就诊：调用 nurseApi.startConsultation 接口
 * 只有"已签到"状态的行才可调用（由 queueAction 的 disabled 控制）
 * 成功后刷新队列数据
 * @param {object} row - 队列行数据，需包含 appointmentId
 */
const handleStart = async (row) => {
  if (queueAction(row).disabled) return // 双重校验防止误触
  const res = await nurseApi.startConsultation(row.appointmentId)
  if (res?.success) {
    showFeedback('success', res.message || '已开始就诊')
    await loadQueue()
  } else {
    showFeedback('error', res?.message || '开始就诊失败')
  }
}

/**
 * 组件挂载生命周期：加载当日签到队列
 */
onMounted(loadQueue)

/**
 * 监听日期变化：日期切换时自动重新加载队列数据
 */
watch(queueDate, loadQueue)
</script>
