<template>
  <el-container class="page-container doctor-dashboard">
    <el-header style="padding:0;height:auto">
      <el-menu mode="vertical" :default-active="activeMenu" router>
        <el-menu-item index="/">首页</el-menu-item>
        <el-menu-item index="/doctor/treatment">就诊安排</el-menu-item>
        <el-menu-item index="/doctor/prescriptions">处方管理</el-menu-item>
        <el-menu-item index="/doctor/drug-orders">药品订单</el-menu-item>
        <el-menu-item index="/doctor/profile">个人信息</el-menu-item>
        <el-menu-item @click="handleLogout">退出登录</el-menu-item>
      </el-menu>
    </el-header>
    <el-main>
      <h3>处方管理</h3>

      <!-- 筛选 -->
      <el-form inline>
        <el-form-item label="病人名称">
          <el-input v-model="patientName" placeholder="输入病人名称筛选" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadPrescriptions">查询</el-button>
        </el-form-item>
      </el-form>

      <!-- 处方列表 -->
      <el-table :data="prescriptions" border stripe v-loading="loading">
        <el-table-column prop="recordId" label="记录号" width="90" />
        <el-table-column label="病人名称" min-width="100">
          <template #default="{ row }">
            {{ row.patientName || row.patientId }}
          </template>
        </el-table-column>
        <el-table-column prop="doctorName" label="医生名称" min-width="100" />
        <el-table-column label="开具日期" width="170">
          <template #default="{ row }">
            {{ row.recordDate || row.createdAt || row.prescriptionDate }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="showPrescriptionDetail(row.recordId)">
              查看处方
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 处方详情弹窗 -->
      <el-dialog v-model="detailVisible" title="处方详情" width="600px" destroy-on-close>
        <el-descriptions v-if="currentRecord" :column="2" border>
          <el-descriptions-item label="病人名称">
            {{ currentRecord.patientName || currentRecord.patientId }}
          </el-descriptions-item>
          <el-descriptions-item label="医生名称">
            {{ currentRecord.doctorName }}
          </el-descriptions-item>
          <el-descriptions-item label="所属科室">
            {{ currentRecord.departmentName }}
          </el-descriptions-item>
          <el-descriptions-item label="开具日期">
            {{ currentRecord.recordDate || currentRecord.createdAt || currentRecord.prescriptionDate }}
          </el-descriptions-item>
          <el-descriptions-item label="诊断结果" :span="2">
            {{ currentRecord.diagnosis }}
          </el-descriptions-item>
          <el-descriptions-item label="治疗方案" :span="2">
            {{ currentRecord.treatmentPlan }}
          </el-descriptions-item>
          <el-descriptions-item label="处方内容" :span="2">
            {{ currentRecord.prescriptionContent }}
          </el-descriptions-item>
        </el-descriptions>
        <template #footer>
          <el-button @click="detailVisible = false">关闭</el-button>
        </template>
      </el-dialog>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { logout } from '../../api/auth'
import * as doctorApi from '../../api/doctor'
import { ElMessage } from 'element-plus'

const router = useRouter()
const activeMenu = ref('/doctor/prescriptions')

const patientName = ref('')
const prescriptions = ref([])
const loading = ref(false)

const detailVisible = ref(false)
const currentRecord = ref(null)

const loadPrescriptions = async () => {
  loading.value = true
  try {
    const res = await doctorApi.getDoctorPrescriptions(patientName.value || undefined)
    if (res && res.success) {
      prescriptions.value = res?.payload?.prescriptions || []
    } else {
      ElMessage.error(res?.message || '加载处方列表失败')
    }
  } catch (e) {
    ElMessage.error('加载处方列表失败')
  } finally {
    loading.value = false
  }
}

const showPrescriptionDetail = async (recordId) => {
  try {
    const res = await doctorApi.getDoctorPrescriptionDetail(recordId)
    if (res && res.success) {
      currentRecord.value = res?.payload?.prescription || null
      detailVisible.value = true
    } else {
      ElMessage.error(res?.message || '加载处方详情失败')
    }
  } catch (e) {
    ElMessage.error('加载处方详情失败')
  }
}

const handleLogout = async () => {
  await logout()
  sessionStorage.clear()
  router.push('/')
}

onMounted(() => {
  try {
    loadPrescriptions()
  } catch (e) {
    ElMessage.error('页面加载失败')
  }
})
</script>

<style scoped>
.page-container {
  min-height: 100vh;
  background: #f5f7fa;
}
.el-header {
  padding: 0;
}
.el-main {
  padding: 20px;
}
h3 {
  margin-bottom: 20px;
}
</style>
