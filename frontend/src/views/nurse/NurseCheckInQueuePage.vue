<template>
  <LegacyNurseLayout active="check-ins">
    <section class="nurse-panel">
      <div class="nurse-panel-header">
        <div>
          <h3>今日签到队列</h3>
          <p>患者自助签到后，护士按状态和号序安排就诊</p>
        </div>
        <el-button :loading="loading" type="primary" @click="loadQueue">刷新</el-button>
      </div>

      <el-table
        v-loading="loading"
        :data="pagedQueue"
        border
        stripe
        empty-text="今日暂无待处理预约"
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
                type="success"
                :disabled="row.status !== '已签到'"
                @click="handleStart(row)"
              >
                开始就诊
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import LegacyNurseLayout from '../../components/LegacyNurseLayout.vue'
import * as nurseApi from '../../api/nurse'

const queue = ref([])
const loading = ref(false)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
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

const loadQueue = async () => {
  loading.value = true
  try {
    const res = await nurseApi.getTodayCheckIns()
    if (res?.success) {
      queue.value = res.payload?.appointments || []
      pagination.currentPage = 1
    } else {
      ElMessage.error(res?.message || '加载签到队列失败')
    }
  } finally {
    loading.value = false
  }
}

const handleStart = async (row) => {
  const res = await nurseApi.startConsultation(row.appointmentId)
  if (res?.success) {
    ElMessage.success(res.message || '已开始就诊')
    await loadQueue()
  } else {
    ElMessage.error(res?.message || '开始就诊失败')
  }
}

onMounted(loadQueue)
</script>
