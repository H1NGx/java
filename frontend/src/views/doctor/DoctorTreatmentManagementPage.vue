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
      <h3>就诊安排</h3>

      <!-- 日期筛选 -->
      <el-form inline>
        <el-form-item label="选择日期">
          <el-date-picker
            v-model="filterDate"
            type="date"
            placeholder="选择日期"
            value-format="YYYY-MM-DD"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadAppointments">查询</el-button>
        </el-form-item>
      </el-form>

      <!-- 预约列表 -->
      <el-table :data="appointments" border stripe v-loading="loading">
        <el-table-column prop="appointmentId" label="预约号" width="90" />
        <el-table-column prop="patientId" label="病人ID" width="90" />
        <el-table-column label="病人名称" min-width="100">
          <template #default="{ row }">
            {{ row.patientName || row.patientId }}
          </template>
        </el-table-column>
        <el-table-column label="预约时间" width="170">
          <template #default="{ row }">
            {{ row.appointmentDate || row.appointmentTime }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="住院状态" width="100" />
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === '住院中'"
              type="warning"
              size="small"
              @click="handleDischarge(row)"
            >
              出院
            </el-button>
            <el-button type="primary" size="small" @click="openPrescriptionDialog(row)">
              写处方
            </el-button>
            <el-button type="success" size="small" @click="openDrugOrderDialog(row)">
              开药品订单
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 处方弹窗 -->
      <el-dialog v-model="prescriptionVisible" title="开具处方" width="600px" destroy-on-close>
        <el-form :model="prescriptionForm" label-width="100px">
          <el-form-item label="诊断结果">
            <el-input
              v-model="prescriptionForm.diagnosis"
              type="textarea"
              :rows="3"
              placeholder="请输入诊断结果"
            />
          </el-form-item>
          <el-form-item label="治疗方案">
            <el-input
              v-model="prescriptionForm.treatmentPlan"
              type="textarea"
              :rows="3"
              placeholder="请输入治疗方案"
            />
          </el-form-item>
          <el-form-item label="处方内容">
            <el-input
              v-model="prescriptionForm.prescriptionContent"
              type="textarea"
              :rows="3"
              placeholder="请输入处方内容"
            />
          </el-form-item>
          <el-form-item label="是否住院">
            <el-switch v-model="prescriptionForm.needAdmission" />
          </el-form-item>
          <el-form-item v-if="prescriptionForm.needAdmission" label="选择病房">
            <el-select v-model="prescriptionForm.wardId" placeholder="请选择病房" style="width: 100%">
              <el-option
                v-for="w in wards"
                :key="w.wardId"
                :label="`${w.type}型病房 - 剩余${w.availableBeds}床`"
                :value="w.wardId"
              />
            </el-select>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="prescriptionVisible = false">取消</el-button>
          <el-button type="primary" :loading="submittingPrescription" @click="submitPrescription">
            提交处方
          </el-button>
        </template>
      </el-dialog>

      <!-- 药品订单弹窗 -->
      <el-dialog v-model="orderVisible" title="开具药品订单" width="650px" destroy-on-close>
        <el-form :model="orderForm" label-width="80px">
          <el-form-item label="选择药房">
            <el-select v-model="orderForm.pharmacyId" placeholder="请选择药房" style="width: 100%">
              <el-option
                v-for="p in pharmacies"
                :key="p.pharmacyId"
                :label="p.name"
                :value="p.pharmacyId"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="药品清单">
            <div
              v-for="(item, index) in orderForm.drugItems"
              :key="index"
              style="display: flex; gap: 10px; margin-bottom: 8px; align-items: center;"
            >
              <el-select
                v-model="item.drugId"
                placeholder="选择药品"
                style="flex: 1"
                filterable
              >
                <el-option
                  v-for="d in drugs"
                  :key="d.medicationId"
                  :label="`${d.name}（￥${d.price} / 库存${d.stock}）`"
                  :value="d.medicationId"
                />
              </el-select>
              <el-input-number
                v-model="item.quantity"
                :min="1"
                placeholder="数量"
                style="width: 120px"
              />
              <el-button
                type="danger"
                :disabled="orderForm.drugItems.length <= 1"
                @click="orderForm.drugItems.splice(index, 1)"
              >
                删除
              </el-button>
            </div>
            <el-button type="primary" plain @click="orderForm.drugItems.push({ drugId: null, quantity: 1 })">
              添加药品
            </el-button>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="orderVisible = false">取消</el-button>
          <el-button type="primary" :loading="submittingOrder" @click="submitDrugOrder">
            提交订单
          </el-button>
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
import { ElMessage, ElMessageBox } from 'element-plus'

const router = useRouter()
const activeMenu = ref('/doctor/treatment')

const filterDate = ref(null)
const appointments = ref([])
const loading = ref(false)

const wards = ref([])
const drugs = ref([])
const pharmacies = ref([])

// 处方弹窗
const prescriptionVisible = ref(false)
const submittingPrescription = ref(false)
const currentAppointment = ref({})
const prescriptionForm = ref({
  diagnosis: '',
  treatmentPlan: '',
  prescriptionContent: '',
  needAdmission: false,
  wardId: null
})

// 药品订单弹窗
const orderVisible = ref(false)
const submittingOrder = ref(false)
const orderForm = ref({
  pharmacyId: null,
  drugItems: [{ drugId: null, quantity: 1 }]
})

const loadAppointments = async () => {
  loading.value = true
  try {
    const res = await doctorApi.getDoctorAppointments(filterDate.value || undefined)
    if (res && res.success) {
      appointments.value = res?.payload?.appointments || []
    } else {
      ElMessage.error(res?.message || '加载预约列表失败')
    }
  } catch (e) {
    ElMessage.error('加载预约列表失败')
  } finally {
    loading.value = false
  }
}

const handleDischarge = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确认将病人「${row.patientName || row.patientId}」办理出院？`,
      '确认出院',
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    const res = await doctorApi.discharge({
      patientId: row.patientId,
      appointmentId: row.appointmentId
    })
    if (res && res.success) {
      ElMessage.success(res?.message || '出院办理成功')
      loadAppointments()
    } else {
      ElMessage.error(res?.message || '出院办理失败')
    }
  } catch (e) {
    ElMessage.error('出院办理失败')
  }
}

const openPrescriptionDialog = (row) => {
  currentAppointment.value = row
  prescriptionForm.value = {
    diagnosis: '',
    treatmentPlan: '',
    prescriptionContent: '',
    needAdmission: false,
    wardId: null
  }
  prescriptionVisible.value = true
}

const submitPrescription = async () => {
  submittingPrescription.value = true
  try {
    const res = await doctorApi.submitPrescription({
      patientId: currentAppointment.value.patientId,
      appointmentId: currentAppointment.value.appointmentId,
      ...prescriptionForm.value
    })
    if (res && res.success) {
      ElMessage.success(res?.message || '处方提交成功')
      prescriptionVisible.value = false
      loadAppointments()
    } else {
      ElMessage.error(res?.message || '处方提交失败')
    }
  } catch (e) {
    ElMessage.error('处方提交失败')
  } finally {
    submittingPrescription.value = false
  }
}

const openDrugOrderDialog = (row) => {
  currentAppointment.value = row
  orderForm.value = {
    pharmacyId: null,
    drugItems: [{ drugId: null, quantity: 1 }]
  }
  orderVisible.value = true
}

const submitDrugOrder = async () => {
  submittingOrder.value = true
  try {
    const res = await doctorApi.createDrugOrder({
      patientId: currentAppointment.value.patientId,
      appointmentId: currentAppointment.value.appointmentId,
      pharmacyId: orderForm.value.pharmacyId,
      departmentId: currentAppointment.value.departmentId,
      drugItems: orderForm.value.drugItems
    })
    if (res && res.success) {
      ElMessage.success(res?.message || '药品订单提交成功')
      orderVisible.value = false
      loadAppointments()
    } else {
      ElMessage.error(res?.message || '药品订单提交失败')
    }
  } catch (e) {
    ElMessage.error('药品订单提交失败')
  } finally {
    submittingOrder.value = false
  }
}

const handleLogout = async () => {
  await logout()
  sessionStorage.clear()
  router.push('/')
}

onMounted(async () => {
  try {
    await loadAppointments()
    // 并行加载辅助数据
    const [wardRes, drugRes, phRes] = await Promise.all([
      doctorApi.getAvailableWards(),
      doctorApi.getDoctorDrugs(),
      doctorApi.getPharmacies()
    ])
    wards.value = Array.isArray(wardRes) ? wardRes : (wardRes?.payload || [])
    drugs.value = Array.isArray(drugRes) ? drugRes : (drugRes?.payload || [])
    pharmacies.value = Array.isArray(phRes) ? phRes : (phRes?.payload || [])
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
