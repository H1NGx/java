<template>
  <!-- 护士住院护理页面：查看负责范围内的住院/出院患者，填写/查看护理记录 -->
  <LegacyNurseLayout active="inpatients">
    <section class="nurse-panel">
      <!-- ========== 顶部面板：标题 + 筛选工具栏 ========== -->
      <div class="nurse-panel-header">
        <div>
          <h3>住院护理</h3>
          <p>查看负责范围内的住院与出院患者，出院后仅保留护理记录查看权限</p>
        </div>
        <!-- 工具栏：住院状态下拉筛选 + 入院日期筛选 + 查询/全部按钮 -->
        <div class="nurse-toolbar nurse-wide-toolbar">
          <!-- 住院状态下拉选择：全部/住院中/已出院 -->
          <el-select v-model="statusFilter" placeholder="住院状态" clearable @change="loadInpatients">
            <el-option label="全部" value="" />
            <el-option label="住院中" value="住院中" />
            <el-option label="已出院" value="已出院" />
          </el-select>
          <!-- 入院日期选择器：支持清除，变更后自动重新加载 -->
          <el-date-picker
            v-model="admissionDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="入院日期"
            clearable
            @change="loadInpatients"
            @clear="loadInpatients"
          />
          <el-button :loading="loading" type="primary" @click="loadInpatients">查询</el-button>
          <el-button @click="clearFilters">全部</el-button>
        </div>
      </div>

      <!-- ========== 住院患者列表表格 ========== -->
      <el-table v-loading="loading" :data="pagedInpatients" border stripe empty-text="暂无住院护理记录" class="nurse-table">
        <!-- 住院号 -->
        <el-table-column prop="admissionId" label="住院号" width="96" />
        <!-- 患者姓名 -->
        <el-table-column prop="patientName" label="患者" min-width="120" />
        <!-- 主治医生 -->
        <el-table-column prop="doctorName" label="主治医生" min-width="120" />
        <!-- 住院状态：已出院/住院中 -->
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="isDischarged(row) ? 'info' : 'success'">
              {{ isDischarged(row) ? '已出院' : '住院中' }}
            </el-tag>
          </template>
        </el-table-column>
        <!-- 病房类型 -->
        <el-table-column prop="wardType" label="病房类型" width="110" />
        <!-- 病房位置 -->
        <el-table-column prop="wardLocation" label="病房位置" min-width="150" />
        <!-- 入院时间 -->
        <el-table-column prop="admissionDate" label="入院时间" min-width="165">
          <template #default="{ row }">{{ formatDate(row.admissionDate) }}</template>
        </el-table-column>
        <!-- 出院时间 -->
        <el-table-column prop="dischargeDate" label="出院时间" min-width="165">
          <template #default="{ row }">{{ formatDate(row.dischargeDate) }}</template>
        </el-table-column>
        <!-- 操作列：根据住院状态显示不同按钮文案 -->
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <!-- 住院中显示"护理记录"，已出院显示"查看记录" -->
            <el-button size="small" :type="isDischarged(row) ? 'info' : 'primary'" @click="openCareDialog(row)">
              {{ isDischarged(row) ? '查看记录' : '护理记录' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页组件 -->
      <div class="legacy-pagination">
        <el-pagination
          v-model:current-page="pagination.currentPage"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 15, 20]"
          :total="inpatients.length"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="pagination.currentPage = 1"
        />
      </div>
    </section>

    <!-- ========== 护理记录弹窗：新增护理记录（仅住院中） + 护理记录列表 ========== -->
    <el-dialog v-model="careVisible" :title="careTitle" width="820px">
      <!-- 已出院警告条：只读提示 -->
      <el-alert
        v-if="currentAdmission && isDischarged(currentAdmission)"
        title="患者已出院，护理记录只允许查看，不能继续新增。"
        type="info"
        :closable="false"
        class="nurse-readonly-alert"
      />

      <!-- 新增护理记录表单：仅在住院中患者时显示 -->
      <el-form
        v-if="currentAdmission && !isDischarged(currentAdmission)"
        :model="careForm"
        label-width="90px"
        class="nurse-care-form"
      >
        <!-- 生命体征输入 -->
        <el-form-item label="生命体征">
          <el-input v-model.trim="careForm.vitalSigns" placeholder="如：体温36.6℃，血压120/80" />
        </el-form-item>
        <!-- 护理内容输入：必填 -->
        <el-form-item label="护理内容" required>
          <el-input v-model.trim="careForm.content" type="textarea" :rows="4" placeholder="请输入护理记录" />
        </el-form-item>
        <!-- 保存按钮 -->
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="submitCareRecord">保存记录</el-button>
        </el-form-item>
      </el-form>

      <!-- 护理记录筛选：按日期过滤 -->
      <div class="nurse-record-filter">
        <span>护理日期</span>
        <el-date-picker
          v-model="recordDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="全部日期"
          clearable
          @change="reloadCurrentRecords"
          @clear="reloadCurrentRecords"
        />
      </div>

      <!-- 护理记录列表表格 -->
      <el-table :data="pagedRecords" border class="nurse-detail-table" empty-text="暂无护理记录">
        <!-- 记录时间 -->
        <el-table-column prop="careTime" label="记录时间" min-width="160">
          <template #default="{ row }">{{ formatDate(row.careTime) }}</template>
        </el-table-column>
        <!-- 护士姓名 -->
        <el-table-column prop="nurseName" label="护士" width="110" />
        <!-- 生命体征 -->
        <el-table-column prop="vitalSigns" label="生命体征" min-width="160" />
        <!-- 护理内容：过长时使用 tooltip 完整展示 -->
        <el-table-column prop="content" label="护理内容" min-width="240" show-overflow-tooltip />
      </el-table>

      <!-- 护理记录分页 -->
      <div class="legacy-pagination">
        <el-pagination
          v-model:current-page="recordPagination.currentPage"
          v-model:page-size="recordPagination.pageSize"
          :page-sizes="[10, 15, 20]"
          :total="records.length"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="recordPagination.currentPage = 1"
        />
      </div>
    </el-dialog>
  </LegacyNurseLayout>
</template>

<script setup>
/**
 * 护士住院护理页面
 * 功能：查看负责范围内的住院/出院患者列表、按状态/入院日期筛选、填写护理记录（仅住院中）、
 *       查看历史护理记录（含已出院患者）、按日期过滤护理记录
 * 权限控制：已出院患者只能查看护理记录，不能新增
 * 数据流：onMounted 加载住院患者列表；点击护理记录按钮时加载对应患者的护理记录
 * API 交互：通过 nurseApi 获取住院患者列表、护理记录列表、创建护理记录
 */
import { computed, onMounted, reactive, ref } from 'vue'
import LegacyNurseLayout from '../../components/LegacyNurseLayout.vue'
import * as nurseApi from '../../api/nurse' // 护士相关 API
import { showFeedback } from '../../utils/feedback'

// ==================== 住院患者列表状态 ====================

/** 住院患者列表原始数据 */
const inpatients = ref([])
/** 列表加载状态 */
const loading = ref(false)
/** 住院状态筛选条件 */
const statusFilter = ref('')
/** 入院日期筛选条件 */
const admissionDate = ref('')
/** 住院患者分页 */
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})

// ==================== 护理记录弹窗状态 ====================

/** 护理记录弹窗是否可见 */
const careVisible = ref(false)
/** 当前选中的住院记录对象 */
const currentAdmission = ref(null)
/** 当前患者的护理记录列表 */
const records = ref([])
/** 护理记录日期筛选 */
const recordDate = ref('')
/** 护理记录分页 */
const recordPagination = reactive({
  currentPage: 1,
  pageSize: 10
})
/** 保存护理记录中状态（防止重复提交） */
const saving = ref(false)
/** 新增护理记录表单 */
const careForm = ref({
  vitalSigns: '', // 生命体征
  content: ''     // 护理内容
})

// ==================== 计算属性 ====================

/**
 * 护理记录弹窗标题：包含患者姓名和住院状态
 * 格式："护理记录 - 张三（住院中）"
 */
const careTitle = computed(() => {
  if (!currentAdmission.value) return '护理记录'
  const status = isDischarged(currentAdmission.value) ? '已出院' : '住院中'
  return `护理记录 - ${currentAdmission.value.patientName || currentAdmission.value.patientId}（${status}）`
})

/**
 * 分页后的住院患者列表
 */
const pagedInpatients = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return inpatients.value.slice(start, start + pagination.pageSize)
})

/**
 * 分页后的护理记录列表
 */
const pagedRecords = computed(() => {
  const start = (recordPagination.currentPage - 1) * recordPagination.pageSize
  return records.value.slice(start, start + recordPagination.pageSize)
})

// ==================== 业务判断函数 ====================

/**
 * 判断患者是否已出院：有出院日期或状态为"已出院"
 * @param {object} row - 住院记录行数据
 * @returns {boolean}
 */
const isDischarged = (row) => {
  return Boolean(row?.dischargeDate) || row?.status === '已出院'
}

/**
 * 格式化日期字符串：截取到分钟
 * @param {string} value - ISO 日期字符串
 * @returns {string} 格式化为 "YYYY-MM-DD HH:mm"
 */
const formatDate = (value) => {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

// ==================== API 交互函数 ====================

/**
 * 加载住院患者列表：将筛选参数传给 nurseApi.getNurseInpatients
 * 请求成功后重置分页到第1页
 */
const loadInpatients = async () => {
  loading.value = true
  try {
    const params = {}
    if (statusFilter.value) params.status = statusFilter.value
    if (admissionDate.value) params.admissionDate = admissionDate.value
    const res = await nurseApi.getNurseInpatients(params)
    if (res?.success) {
      inpatients.value = res.payload?.inpatients || []
      pagination.currentPage = 1
    } else {
      showFeedback('error', res?.message || '加载住院患者失败')
    }
  } finally {
    loading.value = false
  }
}

/**
 * 加载护理记录：根据 admissionId 和可选日期筛选
 * 请求成功后重置护理记录分页到第1页
 * @param {string|number} admissionId - 住院记录ID
 */
const loadRecords = async (admissionId) => {
  const res = await nurseApi.getNursingRecords(admissionId, recordDate.value || undefined)
  if (res?.success) {
    records.value = res.payload?.records || []
    recordPagination.currentPage = 1
  } else {
    showFeedback('error', res?.message || '加载护理记录失败')
  }
}

/**
 * 打开护理记录弹窗：设置当前患者、重置表单和日期筛选、加载护理记录
 * @param {object} row - 住院患者行数据
 */
const openCareDialog = async (row) => {
  currentAdmission.value = row
  careForm.value = { vitalSigns: '', content: '' }
  recordDate.value = ''
  careVisible.value = true
  await loadRecords(row.admissionId)
}

/**
 * 重新加载当前患者的护理记录（日期筛选变化时调用）
 */
const reloadCurrentRecords = async () => {
  if (currentAdmission.value?.admissionId) {
    await loadRecords(currentAdmission.value.admissionId)
  }
}

/**
 * 提交护理记录：调用 nurseApi.createNursingRecord 接口
 * 校验：已出院患者不可新增、护理内容不可为空
 * 成功后清空表单并刷新护理记录列表
 */
const submitCareRecord = async () => {
  // 已出院患者不可新增护理记录
  if (!currentAdmission.value || isDischarged(currentAdmission.value)) {
    showFeedback('error', '已出院患者不能新增护理记录')
    return
  }
  // 护理内容必填校验
  if (!careForm.value.content) {
    showFeedback('error', '请填写护理内容')
    return
  }
  saving.value = true
  try {
    const res = await nurseApi.createNursingRecord({
      admissionId: currentAdmission.value.admissionId,
      vitalSigns: careForm.value.vitalSigns,
      content: careForm.value.content
    })
    if (res?.success) {
      showFeedback('success', res.message || '护理记录已保存')
      careForm.value = { vitalSigns: '', content: '' } // 清空表单
      await loadRecords(currentAdmission.value.admissionId) // 刷新记录列表
    } else {
      showFeedback('error', res?.message || '保存护理记录失败')
    }
  } finally {
    saving.value = false
  }
}

/**
 * 清空所有筛选条件并重新加载住院患者列表
 */
const clearFilters = async () => {
  statusFilter.value = ''
  admissionDate.value = ''
  await loadInpatients()
}

/**
 * 组件挂载生命周期：加载住院患者列表
 */
onMounted(loadInpatients)
</script>
