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
      <h3>我的药品订单</h3>

      <el-form inline style="margin-bottom:20px">
        <el-form-item label="医生姓名">
          <el-input v-model="doctorNameFilter" placeholder="按医生姓名筛选" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadOrders">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="orders" border stripe>
        <el-table-column prop="orderId" label="订单号" width="80" />
        <el-table-column prop="patientName" label="患者姓名" width="100" />
        <el-table-column prop="doctorName" label="医生姓名" width="100" />
        <el-table-column prop="pharmacyName" label="药房名称" min-width="140" />
        <el-table-column label="订单时间" width="160">
          <template #default="{ row }">{{ row.orderDate }}</template>
        </el-table-column>
        <el-table-column label="总金额" width="100">
          <template #default="{ row }">¥{{ row.totalPrice || 0 }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="showOrderDetail(row.orderId)">
              药品详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-dialog v-model="dialogVisible" title="订单详情" width="650px">
        <template v-if="currentOrder">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="订单号">{{ currentOrder.orderId }}</el-descriptions-item>
            <el-descriptions-item label="患者姓名">{{ currentOrder.patientName }}</el-descriptions-item>
            <el-descriptions-item label="医生姓名">{{ currentOrder.doctorName }}</el-descriptions-item>
            <el-descriptions-item label="药房名称">{{ currentOrder.pharmacyName }}</el-descriptions-item>
            <el-descriptions-item label="订单时间">{{ currentOrder.orderDate }}</el-descriptions-item>
            <el-descriptions-item label="取药状态">
              <el-tag :type="pickupStatusType">{{ pickupStatusText }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>

          <h4 style="margin-top:20px">药品明细</h4>
          <el-table v-if="details.length" :data="details" border size="small">
            <el-table-column prop="medicationName" label="药品名称" />
            <el-table-column label="单价" width="100">
              <template #default="{ row }">¥{{ row.price || 0 }}</template>
            </el-table-column>
            <el-table-column prop="quantity" label="数量" width="80" />
            <el-table-column label="小计" width="100">
              <template #default="{ row }">¥{{ row.subtotal || 0 }}</template>
            </el-table-column>
          </el-table>

          <div style="margin-top:20px;text-align:right;font-size:16px">
            <strong>总金额：¥{{ currentOrder.totalPrice || 0 }}</strong>
          </div>
        </template>

        <template #footer>
          <el-button @click="dialogVisible = false">关闭</el-button>
          <el-button v-if="pickupEnabled" type="success" :disabled="pickupDisabled"
                     @click="confirmPickup">{{ pickupButtonText }}</el-button>
        </template>
      </el-dialog>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import * as patientApi from '../../api/patient'
import { ElMessage, ElMessageBox } from 'element-plus'

const router = useRouter()
const activeMenu = ref('/patient/drug-orders')
const doctorNameFilter = ref('')
const orders = ref([])
const dialogVisible = ref(false)
const currentOrder = ref(null)
const details = ref([])
const orderPickedUp = ref(false)

const loadOrders = async () => {
  try {
    const params = doctorNameFilter.value ? { doctorName: doctorNameFilter.value } : {}
    const res = await patientApi.getPatientDrugOrders(params)
    if (res && res.success) {
      orders.value = res?.payload?.orders || []
    } else {
      ElMessage.error(res?.message || '加载药品订单失败')
    }
  } catch (e) {
    ElMessage.error('加载药品订单失败')
  }
}

const showOrderDetail = async (orderId) => {
  try {
    const res = await patientApi.getPatientDrugOrderDetail(orderId)
    if (res && res.success) {
      currentOrder.value = res?.payload?.order || res?.payload || null
      details.value = res?.payload?.details || []
      dialogVisible.value = true
      const status = currentOrder.value?.pickupStatus || currentOrder.value?.status || ''
      orderPickedUp.value = status === '已取药'
    } else {
      ElMessage.error(res?.message || '加载订单详情失败')
    }
  } catch (e) {
    ElMessage.error('加载订单详情失败')
  }
}

const pickupStatusText = computed(() => {
  if (orderPickedUp.value) return '已取药'
  if (!currentOrder.value) return '--'
  return currentOrder.value.pickupStatus || currentOrder.value.status || '未取药'
})

const pickupStatusType = computed(() => {
  return orderPickedUp.value ? 'success' : 'warning'
})

const pickupEnabled = computed(() => {
  if (!currentOrder.value) return false
  const status = currentOrder.value.pickupStatus || currentOrder.value.status || ''
  return status !== '已取药'
})

const pickupDisabled = ref(false)

const pickupButtonText = computed(() => {
  if (orderPickedUp.value || pickupDisabled.value) return '已取药'
  return '确认取药'
})

const confirmPickup = async () => {
  try {
    await ElMessageBox.confirm('确认已取药？', '确认取药', { type: 'warning' })
  } catch {
    return
  }
  try {
    const res = await patientApi.confirmPickup(currentOrder.value.orderId)
    if (res && res.success) {
      ElMessage.success(res?.message || '取药确认成功')
      orderPickedUp.value = true
      pickupDisabled.value = true
      if (currentOrder.value) {
        currentOrder.value.pickupStatus = '已取药'
        currentOrder.value.status = '已完成'
      }
      loadOrders()
    } else {
      ElMessage.error(res?.message || '取药确认失败')
    }
  } catch (e) {
    ElMessage.error('取药确认失败')
  }
}

onMounted(() => {
  try {
    loadOrders()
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
