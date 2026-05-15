<template>
  <LegacyNurseLayout active="inpatients">
    <section class="nurse-panel">
      <div class="nurse-panel-header">
        <div>
          <h3>住院护理</h3>
          <p>查看关联医生的住院患者并记录护理内容</p>
        </div>
        <el-button :loading="loading" type="primary" @click="loadInpatients">刷新</el-button>
      </div>

      <el-table v-loading="loading" :data="inpatients" border stripe empty-text="暂无住院患者" class="nurse-table">
        <el-table-column prop="admissionId" label="住院号" width="100" />
        <el-table-column prop="patientName" label="患者" min-width="120" />
        <el-table-column prop="doctorName" label="主治医生" min-width="120" />
        <el-table-column prop="wardType" label="病房类型" width="110" />
        <el-table-column prop="wardLocation" label="病房位置" min-width="150" />
        <el-table-column prop="admissionDate" label="入院时间" min-width="170">
          <template #default="{ row }">{{ formatDate(row.admissionDate) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="openCareDialog(row)">护理记录</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="careVisible" :title="careTitle" width="780px">
      <el-form :model="careForm" label-width="90px" class="nurse-care-form">
        <el-form-item label="生命体征">
          <el-input v-model.trim="careForm.vitalSigns" placeholder="如：体温36.6℃，血压120/80" />
        </el-form-item>
        <el-form-item label="护理内容" required>
          <el-input v-model.trim="careForm.content" type="textarea" :rows="4" placeholder="请输入护理记录" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="submitCareRecord">保存记录</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" border class="nurse-detail-table" empty-text="暂无护理记录">
        <el-table-column prop="careTime" label="记录时间" min-width="160">
          <template #default="{ row }">{{ formatDate(row.careTime) }}</template>
        </el-table-column>
        <el-table-column prop="nurseName" label="护士" width="110" />
        <el-table-column prop="vitalSigns" label="生命体征" min-width="160" />
        <el-table-column prop="content" label="护理内容" min-width="220" show-overflow-tooltip />
      </el-table>
    </el-dialog>
  </LegacyNurseLayout>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import LegacyNurseLayout from '../../components/LegacyNurseLayout.vue'
import * as nurseApi from '../../api/nurse'

const inpatients = ref([])
const loading = ref(false)
const careVisible = ref(false)
const currentAdmission = ref(null)
const records = ref([])
const saving = ref(false)
const careForm = ref({
  vitalSigns: '',
  content: ''
})

const careTitle = computed(() => currentAdmission.value
  ? `护理记录 - ${currentAdmission.value.patientName || currentAdmission.value.patientId}`
  : '护理记录'
)

const formatDate = (value) => {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

const loadInpatients = async () => {
  loading.value = true
  try {
    const res = await nurseApi.getNurseInpatients()
    if (res?.success) {
      inpatients.value = res.payload?.inpatients || []
    } else {
      ElMessage.error(res?.message || '加载住院患者失败')
    }
  } finally {
    loading.value = false
  }
}

const loadRecords = async (admissionId) => {
  const res = await nurseApi.getNursingRecords(admissionId)
  if (res?.success) {
    records.value = res.payload?.records || []
  } else {
    ElMessage.error(res?.message || '加载护理记录失败')
  }
}

const openCareDialog = async (row) => {
  currentAdmission.value = row
  careForm.value = { vitalSigns: '', content: '' }
  careVisible.value = true
  await loadRecords(row.admissionId)
}

const submitCareRecord = async () => {
  if (!careForm.value.content) {
    ElMessage.error('请填写护理内容')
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
      ElMessage.success(res.message || '护理记录已保存')
      careForm.value = { vitalSigns: '', content: '' }
      await loadRecords(currentAdmission.value.admissionId)
    } else {
      ElMessage.error(res?.message || '保存护理记录失败')
    }
  } finally {
    saving.value = false
  }
}

onMounted(loadInpatients)
</script>
