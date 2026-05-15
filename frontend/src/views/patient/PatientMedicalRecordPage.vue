<template>
  <el-container class="page-container patient-dashboard">
    <el-header style="padding:0;height:auto">
      <el-menu mode="vertical" :default-active="activeMenu" router>
        <el-menu-item index="/">首页</el-menu-item>
        <el-menu-item index="/patient/appointments">预约管理</el-menu-item>
        <el-menu-item index="/patient/records">医疗记录</el-menu-item>
        <el-menu-item index="/patient/drug-orders">药品管理</el-menu-item>
        <el-menu-item index="/patient/profile">个人信息</el-menu-item>
      </el-menu>
    </el-header>

    <el-main>
      <h3>我的医疗记录</h3>

      <el-form inline style="margin-bottom:20px">
        <el-form-item label="日期筛选">
          <el-date-picker v-model="filterDate" type="date" placeholder="选择日期"
                          value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadRecords">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" border stripe>
        <el-table-column prop="doctorName" label="医生名称" width="100" />
        <el-table-column prop="wardNumber" label="病房号" width="100" />
        <el-table-column prop="wardLocation" label="病房位置" min-width="160" />
        <el-table-column label="病房价钱" width="100">
          <template #default="{ row }">
            {{ row.wardPrice ? '¥' + row.wardPrice : '--' }}
          </template>
        </el-table-column>
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ row.recordDate }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="showPrescription(row.recordId)">
              查看处方
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-dialog v-model="dialogVisible" title="处方详情" width="650px">
        <template v-if="currentRecord">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="患者姓名">{{ currentRecord.patientName }}</el-descriptions-item>
            <el-descriptions-item label="年龄">{{ currentRecord.age }}</el-descriptions-item>
            <el-descriptions-item label="性别">{{ currentRecord.gender }}</el-descriptions-item>
            <el-descriptions-item label="身份证号">{{ currentRecord.idCard }}</el-descriptions-item>
            <el-descriptions-item label="医生名称">{{ currentRecord.doctorName }}</el-descriptions-item>
            <el-descriptions-item label="科室">{{ currentRecord.departmentName }}</el-descriptions-item>
            <el-descriptions-item label="诊断" :span="2">{{ currentRecord.diagnosis }}</el-descriptions-item>
            <el-descriptions-item label="日期">{{ currentRecord.recordDate }}</el-descriptions-item>
          </el-descriptions>

          <h4 style="margin-top:20px">处方药品</h4>
          <el-table v-if="medications.length" :data="medications" border size="small">
            <el-table-column prop="name" label="药品名称" />
            <el-table-column prop="dosage" label="用量" />
            <el-table-column prop="frequency" label="频次" />
            <el-table-column prop="remarks" label="备注" />
          </el-table>
          <p v-else style="color:#999">暂无处方药品信息</p>
        </template>
      </el-dialog>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import * as patientApi from '../../api/patient'
import { ElMessage } from 'element-plus'

const router = useRouter()
const activeMenu = ref('/patient/records')
const records = ref([])
const filterDate = ref(null)
const dialogVisible = ref(false)
const currentRecord = ref(null)
const medications = ref([])

const loadRecords = async () => {
  try {
    const res = await patientApi.getPatientMedicalRecords(filterDate.value || undefined)
    if (res && res.success) {
      records.value = res?.payload?.records || []
    } else {
      ElMessage.error(res?.message || '加载医疗记录失败')
    }
  } catch (e) {
    ElMessage.error('加载医疗记录失败')
  }
}

const showPrescription = async (recordId) => {
  try {
    const res = await patientApi.getPatientMedicalRecordDetail(recordId)
    if (res && res.success) {
      currentRecord.value = res?.payload?.record || res?.payload || null
      medications.value = res?.payload?.medications || []
      dialogVisible.value = true
    } else {
      ElMessage.error(res?.message || '加载处方详情失败')
    }
  } catch (e) {
    ElMessage.error('加载处方详情失败')
  }
}

onMounted(() => {
  try {
    loadRecords()
  } catch (e) {
    ElMessage.error('页面加载失败')
  }
})
</script>

<style scoped>
.page-container { min-height: 100vh; background: #f5f7fa; }
.el-header { padding: 0; }
.el-main { padding: 20px; }
h3 { margin-bottom: 16px; }
h4 { margin-top: 16px; margin-bottom: 12px; }
</style>
