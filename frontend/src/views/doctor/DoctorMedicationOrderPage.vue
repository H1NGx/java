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
      <h3>药品订单管理</h3>

      <!-- 筛选 -->
      <el-form inline>
        <el-form-item label="病人名称">
          <el-input v-model="filterPatientName" placeholder="输入病人名称筛选" clearable />
        </el-form-item>
        <el-form-item label="订单号">
          <el-input v-model="filterOrderId" placeholder="输入订单号筛选" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadOrders">查询</el-button>
        </el-form-item>
      </el-form>

      <!-- 订单列表 -->
      <el-table :data="orders" border stripe v-loading="loading">
        <el-table-column prop="orderId" label="订单号" width="90" />
        <el-table-column label="病人名称" min-width="100">
          <template #default="{ row }">
            {{ row.patientName || row.patientId }}
          </template>
        </el-table-column>
        <el-table-column prop="doctorName" label="医生名称" min-width="100" />
        <el-table-column label="订单日期" width="170">
          <template #default="{ row }">
            {{ row.orderDate || row.createdAt }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="showOrderDetail(row.orderId)">
              订单详情
            </el-button>
            <el-button
              v-if="row.status === '待取药' && (row.pickupStatus === '未取药' || row.pickupStatus === '待取药' || !row.pickupStatus)"
              size="small"
              type="danger"
              @click="cancelOrder(row)"
            >
              取消订单
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 订单详情弹窗 -->
      <el-dialog v-model="detailVisible" title="订单详情" width="650px" destroy-on-close>
        <div v-if="currentOrder">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="订单号">
              {{ currentOrder.orderId }}
            </el-descriptions-item>
            <el-descriptions-item label="病人名称">
              {{ currentOrder.patientName || currentOrder.patientId }}
            </el-descriptions-item>
            <el-descriptions-item label="医生名称">
              {{ currentOrder.doctorName }}
            </el-descriptions-item>
            <el-descriptions-item label="药房">
              {{ currentOrder.pharmacyName }}
            </el-descriptions-item>
            <el-descriptions-item label="订单日期">
              {{ currentOrder.orderDate || currentOrder.createdAt }}
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              {{ currentOrder.status }}
            </el-descriptions-item>
            <el-descriptions-item label="总价" :span="2">
              <span style="font-weight: bold; color: #e4393c;">
                ￥{{ currentOrder.totalPrice || 0 }}
              </span>
            </el-descriptions-item>
          </el-descriptions>

          <h4 style="margin-top: 20px; margin-bottom: 10px;">药品明细</h4>
          <el-table :data="currentDetails" border stripe size="small" show-summary
            :summary-method="getSummaries">
            <el-table-column prop="medicationName" label="药品名称" />
            <el-table-column prop="quantity" label="数量" width="80" />
            <el-table-column label="单价" width="100">
              <template #default="{ row }">
                ￥{{ row.price || 0 }}
              </template>
            </el-table-column>
            <el-table-column label="小计" width="120">
              <template #default="{ row }">
                ￥{{ row.subtotal || (row.price * row.quantity) || 0 }}
              </template>
            </el-table-column>
          </el-table>
        </div>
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
import { ElMessage, ElMessageBox } from 'element-plus'

const router = useRouter()
const activeMenu = ref('/doctor/drug-orders')

const filterPatientName = ref('')
const filterOrderId = ref('')
const orders = ref([])
const loading = ref(false)

const detailVisible = ref(false)
const currentOrder = ref(null)
const currentDetails = ref([])

const loadOrders = async () => {
  loading.value = true
  try {
    const params = {}
    if (filterPatientName.value) params.patientName = filterPatientName.value
    if (filterOrderId.value) params.orderId = filterOrderId.value
    const res = await doctorApi.getDoctorDrugOrders(params)
    if (res && res.success) {
      orders.value = res?.payload?.orders || []
    } else {
      ElMessage.error(res?.message || '加载订单列表失败')
    }
  } catch (e) {
    ElMessage.error('加载订单列表失败')
  } finally {
    loading.value = false
  }
}

const showOrderDetail = async (orderId) => {
  try {
    const res = await doctorApi.getDoctorDrugOrderDetail(orderId)
    if (res && res.success) {
      currentOrder.value = res?.payload?.order || null
      currentDetails.value = res?.payload?.details || []
      detailVisible.value = true
    } else {
      ElMessage.error(res?.message || '加载订单详情失败')
    }
  } catch (e) {
    ElMessage.error('加载订单详情失败')
  }
}

const cancelOrder = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确认取消订单「${row.orderId}」？取消后库存将恢复。`,
      '取消订单',
      { type: 'warning', confirmButtonText: '确认取消', cancelButtonText: '返回' }
    )
  } catch {
    return
  }
  try {
    const res = await doctorApi.cancelDrugOrder(row.orderId)
    if (res && res.success) {
      ElMessage.success(res?.message || '订单已取消')
      loadOrders()
    } else {
      ElMessage.error(res?.message || '取消订单失败')
    }
  } catch (e) {
    ElMessage.error('取消订单失败')
  }
}

const getSummaries = () => {
  // 不显示 el-table 内置合计行，使用下方自定义总计
  return []
}

const handleLogout = async () => {
  await logout()
  sessionStorage.clear()
  router.push('/')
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
h4 {
  font-size: 15px;
}
</style>
