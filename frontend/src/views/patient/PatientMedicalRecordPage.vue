<template>
  <LegacyPatientLayout active="records">
    <div id="prescription">
      <div class="search">
        <form class="ap" id="dateForm" @submit.prevent="loadRecords">
          <span>医疗记录日期筛选</span>
          <input v-model="filterDate" type="date" name="date" class="da">
          <input type="submit" value="确定" class="de">
        </form>
      </div>

      <div class="content">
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
              <tr v-for="record in pagedRecords" :key="record.recordId">
                <td class="t2">{{ record.doctorName || record.doctorId }}</td>
                <td class="t2">{{ wardLabel(record) }}</td>
                <td class="t2">{{ record.wardLocation || '--' }}</td>
                <td class="t2">{{ formatCurrency(record.wardCost) }}</td>
                <td class="t2">{{ formatDate(record.recordDate) }}</td>
                <td class="t4">
                  <button class="button" @click="showPrescription(record.recordId)">查看处方</button>
                </td>
              </tr>
              <tr v-if="!loading && records.length === 0">
                <td colspan="6" class="appointment-empty">暂无医疗记录</td>
              </tr>
              <tr v-if="loading">
                <td colspan="6" class="appointment-empty">加载中...</td>
              </tr>
            </tbody>
          </table>
        </div>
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

    <div v-if="dialogVisible" class="legacy-modal" @click.self="closeModal">
      <div class="modal-content">
        <button type="button" class="close" @click="closeModal">&times;</button>
        <h2>处方详情</h2>
        <div v-if="detailLoading" class="loading"><p>加载中...</p></div>
        <div v-else-if="currentRecord" class="prescription-details">
          <div class="detail-item"><strong>患者姓名</strong> {{ currentRecord.patientName || '无信息' }}</div>
          <div class="detail-item"><strong>年龄:</strong> {{ currentRecord.patientAge || '无信息' }}</div>
          <div class="detail-item"><strong>性别:</strong> {{ currentRecord.patientGender || '无信息' }}</div>
          <div class="detail-item"><strong>身份证号:</strong> {{ currentRecord.patientIdCard || '无信息' }}</div>
          <div class="detail-item"><strong>医生姓名:</strong> {{ currentRecord.doctorName || '无信息' }}</div>
          <div class="detail-item"><strong>科室:</strong> {{ currentRecord.departmentName || '无信息' }}</div>
          <div class="detail-item"><strong>药品名称:</strong> {{ medicationNames }}</div>
          <div class="detail-item"><strong>诊断结果:</strong> {{ currentRecord.diagnosis || '无诊断信息' }}</div>
          <div class="detail-item"><strong>处方日期:</strong> {{ formatDate(currentRecord.recordDate) || '无日期信息' }}</div>
        </div>
        <div v-else class="detail-item">未找到处方信息</div>
      </div>
    </div>
  </LegacyPatientLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import LegacyPatientLayout from '../../components/LegacyPatientLayout.vue'
import * as patientApi from '../../api/patient'

const records = ref([])
const filterDate = ref('')
const loading = ref(false)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
const detailLoading = ref(false)
const dialogVisible = ref(false)
const currentRecord = ref(null)
const medications = ref([])

const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '--'
  return `¥${Number(value).toFixed(2)}`
}

const wardLabel = (record) => {
  if (record.wardId) {
    return `${record.wardId}${record.wardStatus ? `（${record.wardStatus}）` : ''}`
  }
  return record.wardStatus || '--'
}

const medicationNames = computed(() => {
  if (!medications.value.length) return '无药品信息'
  return medications.value
    .map(item => typeof item === 'string' ? item : (item.name || item.medicationName))
    .filter(Boolean)
    .join(', ') || '无药品信息'
})

const pagedRecords = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return records.value.slice(start, start + pagination.pageSize)
})

const loadRecords = async () => {
  loading.value = true
  try {
    const res = await patientApi.getPatientMedicalRecords(filterDate.value || undefined)
    if (res?.success) {
      records.value = res.payload?.records || []
      pagination.currentPage = 1
    } else {
      ElMessage.error(res?.message || '加载医疗记录失败')
    }
  } finally {
    loading.value = false
  }
}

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
      ElMessage.error(res?.message || '加载处方详情失败')
    }
  } finally {
    detailLoading.value = false
  }
}

const closeModal = () => {
  dialogVisible.value = false
}

onMounted(loadRecords)
</script>
