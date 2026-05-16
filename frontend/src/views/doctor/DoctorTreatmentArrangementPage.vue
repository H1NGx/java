<template>
  <LegacyDoctorLayout active="treatment">
    <div id="appoint">
      <div class="search">
        <form class="ap" @submit.prevent="loadAppointments">
          <span>预约日期筛选</span>
          <input v-model="filterDate" class="da" name="date" type="date">
          <input class="de" type="submit" value="确定">
        </form>
      </div>

      <div class="content">
        <div class="table-scroll">
          <table class="table">
            <thead>
              <tr>
                <th class="t1">预约号</th>
                <th class="t1">病人ID</th>
                <th class="t2">病人名称</th>
                <th class="t4">预约时间</th>
                <th class="t4">住院状态</th>
                <th class="t4 action-col appointment-action-col">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="appt in pagedAppointments" :key="appt.appointmentId">
                <th class="t1">{{ appt.appointmentId }}</th>
                <th class="t1">{{ appt.patientId }}</th>
                <th class="t2">{{ appt.patientName || appt.patientId }}</th>
                <th class="t4">{{ formatDate(appt.appointmentDate || appt.appointmentTime) }}</th>
                <th class="t4">
                  <span class="status-badge" :class="statusClass(appt)">{{ statusLabel(appt) }}</span>
                  <span v-if="recordHint(appt)" class="record-hint">{{ recordHint(appt) }}</span>
                </th>
                <th class="t4 action-col appointment-action-col">
                  <div class="table-actions appointment-actions">
                    <button
                      type="button"
                      class="button compact-action"
                      :disabled="!canDischarge(appt) || rowBusy(appt)"
                      @click="handleDischarge(appt)"
                    >
                      出院
                    </button>
                    <button
                      type="button"
                      class="button compact-action"
                      :disabled="!canComplete(appt) || rowBusy(appt)"
                      @click="handleComplete(appt)"
                    >
                      {{ completingId === appt.appointmentId ? '完成中...' : '完成就诊' }}
                    </button>
                    <button
                      type="button"
                      class="button compact-action"
                      :disabled="!canWritePrescription(appt) || rowBusy(appt)"
                      @click="openPrescriptionDialog(appt)"
                    >
                      写处方
                    </button>
                    <button
                      type="button"
                      class="button compact-action wide-action"
                      :disabled="!canCreateDrugOrder(appt) || rowBusy(appt)"
                      @click="openOrderDialog(appt)"
                    >
                      创建药品订单
                    </button>
                    <span class="action-hint">{{ actionHint(appt) }}</span>
                  </div>
                </th>
              </tr>
              <tr v-if="!loading && appointments.length === 0">
                <td colspan="6" class="appointment-empty">暂无医疗安排</td>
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
            :total="appointments.length"
            layout="total, sizes, prev, pager, next"
            background
            @size-change="pagination.currentPage = 1"
          />
        </div>
      </div>
    </div>

    <div v-if="prescriptionVisible" class="legacy-modal" @click.self="prescriptionVisible = false">
      <div class="popup prescription-popup">
        <button type="button" class="close" @click="prescriptionVisible = false">&times;</button>
        <form id="prescribe-form" class="prescription-form" @submit.prevent="submitPrescription">
          <div class="modal-form-header">
            <strong>当前患者：</strong>
            <span>{{ currentAppointment.patientName }}</span>
          </div>

          <label class="checkbox-line prescription-checkbox">
            <input v-model="prescriptionForm.needAdmission" type="checkbox">
            是否住院
          </label>

          <div v-if="prescriptionForm.needAdmission" class="form-field">
            <label>病房</label>
            <select v-model="prescriptionForm.wardId" required>
              <option disabled value="">请选择病房</option>
              <option v-for="ward in wards" :key="ward.wardId" :value="ward.wardId">
                {{ ward.type }}型病房 - {{ ward.location }} - 剩余{{ ward.availableBeds }}床
              </option>
            </select>
          </div>

          <div class="form-field">
            <label>处方内容</label>
            <input v-model.trim="prescriptionForm.diagnosis" type="text" required placeholder="请输入处方内容">
          </div>

          <div class="form-field">
            <label>治疗方案</label>
            <textarea v-model.trim="prescriptionForm.treatmentPlan" rows="4" placeholder="请输入治疗方案"></textarea>
          </div>

          <button type="submit" class="btn-action" :disabled="submittingPrescription">
            {{ submittingPrescription ? '提交中...' : '提交处方' }}
          </button>
        </form>
      </div>
    </div>

    <div v-if="orderVisible" class="legacy-modal" @click.self="orderVisible = false">
      <div class="popup">
        <button type="button" class="close" @click="orderVisible = false">&times;</button>
        <form id="order-form" @submit.prevent="submitDrugOrder">
          <p><strong>当前患者：</strong><span>{{ currentAppointment.patientName }}</span></p>

          <div class="form-field">
            <label>诊断</label>
            <input v-model.trim="orderForm.diagnosis" type="text" placeholder="如已有诊疗记录，可用于补充或修正诊断">
          </div>

          <div class="form-field">
            <label>医嘱/治疗方案</label>
            <textarea v-model.trim="orderForm.advice" rows="3" placeholder="请输入本次用药依据、治疗方案或注意事项"></textarea>
          </div>

          <div class="form-field">
            <label>用药说明</label>
            <textarea v-model.trim="orderForm.medicationInstruction" rows="3" placeholder="请输入用药频次、剂量说明或其他备注"></textarea>
          </div>

          <div id="medications-container">
            <div v-for="(item, index) in orderForm.drugItems" :key="index" class="med-row">
              <select v-model="item.drugId" required>
                <option disabled value="">请选择药品</option>
                <option v-for="drug in drugs" :key="drug.medicationId" :value="drug.medicationId">
                  {{ drug.name }}（{{ formatCurrency(drug.price) }} / 库存{{ drug.stock }}）
                </option>
              </select>
              <input v-model.number="item.quantity" type="number" min="1" required>
              <button
                type="button"
                class="delete-btn"
                :disabled="orderForm.drugItems.length <= 1"
                @click="removeDrugRow(index)"
              >
                删除
              </button>
            </div>
          </div>

          <div class="add-btn-container">
            <button type="button" class="button" @click="addDrugRow">新增药品</button>
          </div>

          <label>药房</label>
          <select v-model="orderForm.pharmacyId" required>
            <option disabled value="">请选择药房</option>
            <option v-for="pharmacy in pharmacies" :key="pharmacy.pharmacyId" :value="pharmacy.pharmacyId">
              {{ pharmacy.name }}
            </option>
          </select>

          <button type="submit" class="btn-action" :disabled="submittingOrder">
            {{ submittingOrder ? '提交中...' : '提交订单' }}
          </button>
        </form>
      </div>
    </div>
  </LegacyDoctorLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import LegacyDoctorLayout from '../../components/LegacyDoctorLayout.vue'
import * as doctorApi from '../../api/doctor'
import { showFeedback } from '../../utils/feedback'

const toDateInputValue = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const filterDate = ref(toDateInputValue(new Date()))
const appointments = ref([])
const loading = ref(false)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})
const wards = ref([])
const drugs = ref([])
const pharmacies = ref([])

const prescriptionVisible = ref(false)
const submittingPrescription = ref(false)
const completingId = ref(null)
const currentAppointment = ref({})
const prescriptionForm = ref({
  diagnosis: '',
  treatmentPlan: '',
  prescriptionContent: '',
  needAdmission: false,
  wardId: ''
})

const orderVisible = ref(false)
const submittingOrder = ref(false)
const orderForm = ref({
  pharmacyId: '',
  diagnosis: '',
  advice: '',
  medicationInstruction: '',
  drugItems: [{ drugId: '', quantity: 1 }]
})

const showNotice = (type, text) => {
  showFeedback(type, text)
}

const pagedAppointments = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return appointments.value.slice(start, start + pagination.pageSize)
})

const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

const formatCurrency = (value) => {
  if (value === null || value === undefined || value === '') return '0'
  return Number(value).toFixed(2)
}

const formatDischargeMessage = (res) => {
  const payload = res.payload || {}
  if (payload.totalFee === undefined) return res.message || '出院办理成功'
  return `出院办理成功：总费用 ¥${formatCurrency(payload.totalFee)}，住院 ${payload.stayDays || 1} 天，住院费 ¥${formatCurrency(payload.stayTotal)}，药品费 ¥${formatCurrency(payload.drugTotal)}`
}

const statusLabel = (appt) => {
  if (appt.status === '住院中' && appt.wardId) return `住院中（病房 ${appt.wardId}）`
  return appt.status || '待就诊'
}

const statusClass = (appt) => {
  if (appt.status === '已完成' || appt.status === '已出院') return 'finished'
  if (appt.status === '住院中') return 'admitted'
  if (appt.status === '就诊中') return appt.hasMedicalRecord ? 'ready' : 'active'
  if (appt.status === '已签到') return 'checked'
  return 'pending'
}

const recordHint = (appt) => {
  if (appt.status === '就诊中' && appt.hasMedicalRecord) return '已写诊疗记录'
  if (appt.status === '就诊中') return '待写诊疗记录'
  if (appt.status === '已完成') return '本次就诊已关闭'
  return ''
}

const rowBusy = (appt) => completingId.value === appt.appointmentId

const canDischarge = (appt) => appt.status === '住院中'
const canWritePrescription = (appt) => appt.status === '就诊中' && !appt.hasMedicalRecord
const canComplete = (appt) => appt.status === '就诊中' && appt.hasMedicalRecord
const canCreateDrugOrder = (appt) => ['就诊中', '住院中'].includes(appt.status) && appt.hasMedicalRecord

const actionHint = (appt) => {
  if (appt.status === '待就诊') return '等待护士签到'
  if (appt.status === '已签到') return '等待护士开始就诊'
  if (appt.status === '就诊中' && !appt.hasMedicalRecord) return '先写处方/诊疗记录'
  if (appt.status === '就诊中') return '可完成本次就诊'
  if (appt.status === '住院中') return '住院患者可出院或开药'
  if (appt.status === '已完成') return '已完成，不能重复操作'
  if (appt.status === '已出院') return '已出院'
  return '不可操作'
}

const loadAppointments = async () => {
  loading.value = true
  try {
    const res = await doctorApi.getDoctorAppointments(filterDate.value || undefined)
    if (res?.success) {
      appointments.value = res.payload?.appointments || []
      pagination.currentPage = 1
    } else {
      showNotice('error', res?.message || '加载预约列表失败')
    }
  } finally {
    loading.value = false
  }
}

const loadAuxiliaryData = async () => {
  const [wardRes, drugRes, pharmacyRes] = await Promise.all([
    doctorApi.getAvailableWards(),
    doctorApi.getDoctorDrugs(),
    doctorApi.getPharmacies()
  ])
  wards.value = Array.isArray(wardRes) ? wardRes : (wardRes?.payload || [])
  drugs.value = Array.isArray(drugRes) ? drugRes : (drugRes?.payload || [])
  pharmacies.value = Array.isArray(pharmacyRes) ? pharmacyRes : (pharmacyRes?.payload || [])
}

const handleDischarge = async (appt) => {
  try {
    await ElMessageBox.confirm(`确认将病人「${appt.patientName || appt.patientId}」办理出院？`, '出院确认', {
      type: 'warning',
      confirmButtonText: '确认出院',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  const res = await doctorApi.discharge({
    patientId: appt.patientId,
    appointmentId: appt.appointmentId
  })
  if (res?.success) {
    showNotice('success', formatDischargeMessage(res))
    await loadAppointments()
  } else {
    showNotice('error', res?.message || '出院办理失败')
  }
}

const handleComplete = async (appt) => {
  if (!canComplete(appt) || rowBusy(appt)) return
  completingId.value = appt.appointmentId
  try {
    const res = await doctorApi.completeConsultation(appt.appointmentId)
    if (res?.success) {
      showNotice('success', res.message || '就诊已完成')
      await loadAppointments()
    } else {
      showNotice('error', res?.message || '完成就诊失败')
    }
  } finally {
    completingId.value = null
  }
}

const openPrescriptionDialog = (appt) => {
  currentAppointment.value = appt
  prescriptionForm.value = {
    diagnosis: '',
    treatmentPlan: '',
    prescriptionContent: '',
    needAdmission: false,
    wardId: ''
  }
  prescriptionVisible.value = true
}

const submitPrescription = async () => {
  submittingPrescription.value = true
  try {
    const res = await doctorApi.submitPrescription({
      patientId: currentAppointment.value.patientId,
      appointmentId: currentAppointment.value.appointmentId,
      diagnosis: prescriptionForm.value.diagnosis,
      treatmentPlan: prescriptionForm.value.treatmentPlan,
      prescriptionContent: prescriptionForm.value.prescriptionContent || prescriptionForm.value.diagnosis,
      needAdmission: prescriptionForm.value.needAdmission,
      wardId: prescriptionForm.value.needAdmission ? prescriptionForm.value.wardId : null
    })
    if (res?.success) {
      showNotice('success', res.message || '处方提交成功')
      prescriptionVisible.value = false
      await Promise.all([loadAppointments(), loadAuxiliaryData()])
    } else {
      showNotice('error', res?.message || '处方提交失败')
    }
  } finally {
    submittingPrescription.value = false
  }
}

const openOrderDialog = (appt) => {
  currentAppointment.value = appt
  orderForm.value = {
    pharmacyId: '',
    diagnosis: '',
    advice: '',
    medicationInstruction: '',
    drugItems: [{ drugId: '', quantity: 1 }]
  }
  orderVisible.value = true
}

const addDrugRow = () => {
  orderForm.value.drugItems.push({ drugId: '', quantity: 1 })
}

const removeDrugRow = (index) => {
  if (orderForm.value.drugItems.length > 1) {
    orderForm.value.drugItems.splice(index, 1)
  }
}

const submitDrugOrder = async () => {
  submittingOrder.value = true
  try {
    const res = await doctorApi.createDrugOrder({
      patientId: currentAppointment.value.patientId,
      appointmentId: currentAppointment.value.appointmentId,
      pharmacyId: orderForm.value.pharmacyId,
      departmentId: currentAppointment.value.departmentId,
      diagnosis: orderForm.value.diagnosis,
      advice: orderForm.value.advice,
      medicationInstruction: orderForm.value.medicationInstruction,
      prescriptionContent: orderForm.value.medicationInstruction,
      drugItems: orderForm.value.drugItems
    })
    if (res?.success) {
      showNotice('success', res.message || '药品订单创建成功')
      orderVisible.value = false
      await Promise.all([loadAppointments(), loadAuxiliaryData()])
    } else {
      showNotice('error', res?.message || '药品订单创建失败')
    }
  } finally {
    submittingOrder.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadAppointments(), loadAuxiliaryData()])
})
</script>
