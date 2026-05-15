<template>
  <LegacyNurseLayout active="check-ins">
    <section class="nurse-panel">
      <div class="nurse-panel-header">
        <div>
          <h3>今日签到队列</h3>
          <p>按患者签到顺序安排医生开始就诊</p>
        </div>
        <el-button :loading="loading" type="primary" @click="loadQueue">刷新</el-button>
      </div>

      <el-table
        v-loading="loading"
        :data="queue"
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
            <el-tag :type="statusType(row.status)">{{ row.status || '待就诊' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <div class="nurse-row-actions">
              <el-button
                size="small"
                type="primary"
                :disabled="row.status !== '待就诊'"
                @click="handleCheckIn(row)"
              >
                签到
              </el-button>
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
    </section>
  </LegacyNurseLayout>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import LegacyNurseLayout from '../../components/LegacyNurseLayout.vue'
import * as nurseApi from '../../api/nurse'

const queue = ref([])
const loading = ref(false)

const formatDate = (value) => {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

const statusType = (status) => {
  if (status === '待就诊') return 'warning'
  if (status === '已签到') return 'primary'
  if (status === '就诊中') return 'success'
  if (status === '已完成') return 'info'
  return 'info'
}

const loadQueue = async () => {
  loading.value = true
  try {
    const res = await nurseApi.getTodayCheckIns()
    if (res?.success) {
      queue.value = res.payload?.appointments || []
    } else {
      ElMessage.error(res?.message || '加载签到队列失败')
    }
  } finally {
    loading.value = false
  }
}

const handleCheckIn = async (row) => {
  const res = await nurseApi.checkInAppointment(row.appointmentId)
  if (res?.success) {
    ElMessage.success(res.message || '签到成功')
    await loadQueue()
  } else {
    ElMessage.error(res?.message || '签到失败')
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
