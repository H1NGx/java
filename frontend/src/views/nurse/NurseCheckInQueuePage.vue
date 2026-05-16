<template>
  <LegacyNurseLayout active="check-ins">
    <section class="nurse-panel">
      <div class="nurse-panel-header">
        <div>
          <h3>{{ queueTitle }}</h3>
          <p>患者自助签到后，护士按处理状态和签到时间安排就诊</p>
        </div>
        <div class="nurse-date-filter">
          <el-date-picker
            v-model="queueDate"
            type="date"
            value-format="YYYY-MM-DD"
            :clearable="false"
          />
          <el-button :loading="loading" type="primary" @click="loadQueue">查询</el-button>
        </div>
      </div>

      <el-table
        v-loading="loading"
        :data="pagedQueue"
        border
        stripe
        :empty-text="`${queueTitle}暂无待处理预约`"
        class="nurse-table"
      >
        <el-table-column prop="sequenceNo" label="号序" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.sequenceNo" type="success">第 {{ row.sequenceNo }} 号</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="patientName" label="患者" min-width="120" />
        <el-table-column prop="doctorName" label="医生" min-width="120" />
        <el-table-column prop="departmentName" label="科室" min-width="120" />
        <el-table-column prop="appointmentDate" label="预约时间" min-width="170">
          <template #default="{ row }">{{ formatDate(row.appointmentDate) }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <div class="nurse-row-actions">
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
import { computed, onMounted, reactive, ref, watch } from 'vue'
import LegacyNurseLayout from '../../components/LegacyNurseLayout.vue'
import * as nurseApi from '../../api/nurse'
import { showFeedback } from '../../utils/feedback'

const queue = ref([])
const loading = ref(false)
const toDateInputValue = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}
const todayDate = toDateInputValue(new Date())
const queueDate = ref(todayDate)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})

const queueTitle = computed(() => {
  const [, month, day] = queueDate.value.split('-')
  return `${Number(month)}.${Number(day)}日签到情况`
})

const pagedQueue = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return queue.value.slice(start, start + pagination.pageSize)
})

const formatDate = (value) => {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

const statusType = (status) => {
  if (status === '待就诊') return 'warning'
  if (status === '已签到') return 'primary'
  if (status === '就诊中') return 'success'
  if (status === '住院中') return 'success'
  if (status === '已完成') return 'info'
  if (status === '已出院') return 'info'
  return 'info'
}

const statusLabel = (status) => {
  return status === '待就诊' ? '未签到' : (status || '未签到')
}

const isExpired = () => {
  return queueDate.value < todayDate
}

const queueAction = (row) => {
  if (row.status === '已签到') {
    return { label: '开始就诊', type: 'success', plain: false, disabled: false }
  }
  if (row.status === '待就诊') {
    return isExpired()
      ? { label: '预约过期', type: 'info', plain: true, disabled: true }
      : { label: '未签到', type: 'warning', plain: true, disabled: true }
  }
  if (row.status === '就诊中') {
    return { label: '就诊中', type: 'primary', plain: true, disabled: true }
  }
  if (row.status === '住院中') {
    return { label: '住院中', type: 'success', plain: true, disabled: true }
  }
  if (row.status === '已完成') {
    return { label: '已完成就诊', type: 'info', plain: true, disabled: true }
  }
  if (row.status === '已出院') {
    return { label: '已出院', type: 'info', plain: true, disabled: true }
  }
  return { label: '不可操作', type: 'info', plain: true, disabled: true }
}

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

const handleStart = async (row) => {
  if (queueAction(row).disabled) return
  const res = await nurseApi.startConsultation(row.appointmentId)
  if (res?.success) {
    showFeedback('success', res.message || '已开始就诊')
    await loadQueue()
  } else {
    showFeedback('error', res?.message || '开始就诊失败')
  }
}

onMounted(loadQueue)

watch(queueDate, loadQueue)
</script>
