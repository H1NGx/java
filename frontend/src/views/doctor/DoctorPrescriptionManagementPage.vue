<template>
  <LegacyDoctorLayout active="prescriptions">
    <div id="prescription">
      <div class="search">
        <form class="ap" @submit.prevent="loadPrescriptions">
          <span>患者姓名筛选</span>
          <input v-model.trim="patientName" type="text" name="pname" class="da">
          <span>开具日期筛选</span>
          <input v-model="filterDate" type="date" name="record_date" class="da">
          <input type="submit" value="确定" class="de">
          <button class="filter-clear-btn" type="button" @click="clearFilters">全部</button>
        </form>
      </div>

      <div class="content">
        <div class="table-scroll">
          <table class="table">
            <thead>
              <tr>
                <th class="t1">记录号</th>
                <th class="t2">病人名称</th>
                <th class="t2">医生名称</th>
                <th class="t4">开具日期</th>
                <th class="t4">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="pre in pagedPrescriptions" :key="pre.recordId">
                <th class="t1">{{ pre.recordId }}</th>
                <th class="t2">{{ pre.patientName || pre.patientId }}</th>
                <th class="t2">{{ pre.doctorName || pre.doctorId }}</th>
                <th class="t4">{{ formatDate(pre.recordDate) }}</th>
                <th class="t4">
                  <button class="button" @click="showPrescriptionDetail(pre.recordId)">查看处方</button>
                </th>
              </tr>
              <tr v-if="!loading && prescriptions.length === 0">
                <td colspan="5" class="appointment-empty">暂无处方记录</td>
              </tr>
              <tr v-if="loading">
                <td colspan="5" class="appointment-empty">加载中...</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="legacy-pagination">
          <el-pagination
            v-model:current-page="pagination.currentPage"
            v-model:page-size="pagination.pageSize"
            :page-sizes="[10, 15, 20]"
            :total="prescriptions.length"
            layout="total, sizes, prev, pager, next"
            background
            @size-change="pagination.currentPage = 1"
          />
        </div>
      </div>
    </div>

    <div v-if="detailVisible" class="legacy-modal" @click.self="closeModal">
      <div class="modal-content">
        <button type="button" class="close" @click="closeModal">&times;</button>
        <h2>处方详情</h2>
        <div v-if="detailLoading" class="loading"><p>加载中...</p></div>
        <div v-else-if="currentRecord" class="prescription-details">
          <div class="detail-row">
            <div class="detail-label">患者姓名</div>
            <div class="detail-value">{{ currentRecord.patientName || '' }}</div>
          </div>
          <div class="detail-row">
            <div class="detail-label">年龄:</div>
            <div class="detail-value">{{ currentRecord.patientAge || '' }}</div>
          </div>
          <div class="detail-row">
            <div class="detail-label">性别:</div>
            <div class="detail-value">{{ currentRecord.patientGender || '' }}</div>
          </div>
          <div class="detail-row">
            <div class="detail-label">身份证号:</div>
            <div class="detail-value">{{ currentRecord.patientIdCard || '' }}</div>
          </div>
          <div class="detail-row">
            <div class="detail-label">科室:</div>
            <div class="detail-value">{{ currentRecord.departmentName || '' }}</div>
          </div>
          <div class="detail-row">
            <div class="detail-label">药品名称:</div>
            <div class="detail-value">{{ medicationNames }}</div>
          </div>
          <div class="detail-row">
            <div class="detail-label">诊断:</div>
            <div class="detail-value">{{ currentRecord.diagnosis || '' }}</div>
          </div>
          <div class="detail-row">
            <div class="detail-label">记录日期:</div>
            <div class="detail-value">{{ formatDate(currentRecord.recordDate) }}</div>
          </div>
        </div>
        <div v-else class="detail-item">未找到处方信息</div>
      </div>
    </div>
  </LegacyDoctorLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import LegacyDoctorLayout from '../../components/LegacyDoctorLayout.vue'
import * as doctorApi from '../../api/doctor'
import { showFeedback } from '../../utils/feedback'

const patientName = ref('')
const filterDate = ref('')
const prescriptions = ref([])
const loading = ref(false)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
const detailLoading = ref(false)
const detailVisible = ref(false)
const currentRecord = ref(null)
const medications = ref([])

const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

const medicationNames = computed(() => {
  if (!medications.value.length) return '无药品信息'
  return medications.value.join(', ')
})

const pagedPrescriptions = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return prescriptions.value.slice(start, start + pagination.pageSize)
})

const loadPrescriptions = async () => {
  loading.value = true
  try {
    const params = {}
    if (patientName.value) params.patientName = patientName.value
    if (filterDate.value) params.date = filterDate.value
    const res = await doctorApi.getDoctorPrescriptions(params)
    if (res?.success) {
      prescriptions.value = res.payload?.prescriptions || []
    } else {
      prescriptions.value = []
      showFeedback('error', res?.message || '加载处方记录失败')
    }
    pagination.currentPage = 1
  } finally {
    loading.value = false
  }
}

const showPrescriptionDetail = async (recordId) => {
  detailVisible.value = true
  detailLoading.value = true
  currentRecord.value = null
  medications.value = []
  try {
    const res = await doctorApi.getDoctorPrescriptionDetail(recordId)
    if (res?.success) {
      currentRecord.value = res.payload?.prescription || null
      medications.value = res.payload?.medications || []
    } else {
      showFeedback('error', res?.message || '加载处方详情失败')
    }
  } finally {
    detailLoading.value = false
  }
}

const closeModal = () => {
  detailVisible.value = false
}

const clearFilters = async () => {
  patientName.value = ''
  filterDate.value = ''
  await loadPrescriptions()
}

onMounted(loadPrescriptions)
</script>
