<template>
  <div style="padding:20px;min-height:100vh;background:#f5f7fa">
    <div style="background:white;padding:15px;margin-bottom:20px;border-radius:4px">
      <el-menu mode="horizontal" :default-active="activeMenu" router>
        <el-menu-item index="/">首页</el-menu-item>
        <el-menu-item index="/patient/appointments">预约管理</el-menu-item>
        <el-menu-item index="/patient/records">医疗记录</el-menu-item>
        <el-menu-item index="/patient/drug-orders">药品管理</el-menu-item>
        <el-menu-item index="/patient/profile">个人信息</el-menu-item>
      </el-menu>
    </div>

    <h3>预约挂号</h3>

    <el-card style="max-width:600px;margin-bottom:20px">
      <el-form label-width="100px">
        <el-form-item label="选择科室">
          <el-select v-model="selectedDept" @change="onDeptChange" style="width:100%" placeholder="请选择科室">
            <el-option v-for="d in departments" :key="d.departmentId" :label="d.name" :value="d.departmentId" />
          </el-select>
        </el-form-item>
        <el-form-item label="选择医生">
          <el-select v-model="selectedDoctor" style="width:100%" placeholder="请先选择科室">
            <el-option v-for="doc in doctors" :key="doc.doctorId" :label="doc.name" :value="doc.doctorId" />
          </el-select>
        </el-form-item>
        <el-form-item label="预约日期">
          <el-date-picker v-model="appointmentDate" type="date" placeholder="选择日期"
                          value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="submitAppointment">提交预约</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <h4>我的预约</h4>
    <el-table :data="appointments" border stripe v-loading="loading" empty-text="暂无预约记录">
      <el-table-column prop="appointmentId" label="预约号" width="80" />
      <el-table-column label="科室" width="120">
        <template #default="{ row }">{{ row.departmentName || row.departmentId }}</template>
      </el-table-column>
      <el-table-column label="医生" width="100">
        <template #default="{ row }">{{ row.doctorName || row.doctorId }}</template>
      </el-table-column>
      <el-table-column label="地址" min-width="160">
        <template #default="{ row }">{{ row.location || '--' }}</template>
      </el-table-column>
      <el-table-column label="预约日期" width="130">
        <template #default="{ row }">{{ row.appointmentDate }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button v-if="row.status === '待就诊'" type="danger" size="small"
                     @click="cancelAppointment(row)">取消预约</el-button>
          <el-button v-else type="danger" size="small" plain
                     @click="deleteAppointment(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getDepartments, getDoctors } from '../../api/auth'
import * as patientApi from '../../api/patient'
import { ElMessage, ElMessageBox } from 'element-plus'

const activeMenu = ref('/patient/appointments')
const departments = ref([])
const doctors = ref([])
const appointments = ref([])
const loading = ref(false)
const selectedDept = ref(null)
const selectedDoctor = ref(null)
const appointmentDate = ref('')

const loadPage = async () => {
  loading.value = true
  try {
    const deptRes = await getDepartments()
    departments.value = Array.isArray(deptRes) ? deptRes : []
    const res = await patientApi.getPatientAppointments()
    if (res && res.success && res.payload) {
      appointments.value = res.payload.appointments || []
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const onDeptChange = async (deptId) => {
  if (!deptId) { doctors.value = []; selectedDoctor.value = null; return }
  try {
    const res = await getDoctors(deptId)
    doctors.value = Array.isArray(res) ? res : []
    selectedDoctor.value = null
  } catch (e) { console.error(e) }
}

const submitAppointment = async () => {
  if (!selectedDept.value || !selectedDoctor.value || !appointmentDate.value) {
    ElMessage.warning('请完善预约信息'); return
  }
  try {
    const res = await patientApi.createAppointment({
      doctorId: selectedDoctor.value,
      departmentId: selectedDept.value,
      appointmentDate: appointmentDate.value + ' 23:59:59'
    })
    if (res && res.success) { ElMessage.success(res.message || '预约成功'); loadPage() }
    else ElMessage.error((res && res.message) || '预约失败')
  } catch (e) { ElMessage.error('预约失败') }
}

const cancelAppointment = async (row) => {
  try {
    await ElMessageBox.confirm('确认取消此预约？', '取消预约', { type: 'warning' })
    const res = await patientApi.cancelAppointment(row.appointmentId)
    if (res && res.success) { ElMessage.success('取消成功'); loadPage() }
    else ElMessage.error((res && res.message) || '取消失败')
  } catch {}
}

const deleteAppointment = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除此预约？', '删除预约', { type: 'warning' })
    const res = await patientApi.cancelAppointment(row.appointmentId)
    if (res && res.success) { ElMessage.success('删除成功'); loadPage() }
    else ElMessage.error((res && res.message) || '删除失败')
  } catch {}
}

onMounted(() => { loadPage() })
</script>
