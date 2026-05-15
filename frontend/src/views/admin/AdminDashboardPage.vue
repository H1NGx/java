<template>
  <LegacyAdminLayout active="dashboard">
    <section class="admin-summary-grid">
      <div v-for="item in summaryCards" :key="item.key" class="admin-summary-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </div>
    </section>

    <section class="admin-panel">
      <div class="admin-panel-header">
        <div>
          <h3>基础资料管理</h3>
          <p>管理员：{{ currentAdminName }}</p>
        </div>
        <div class="admin-toolbar">
          <el-button :loading="refreshing" @click="loadAll">刷新</el-button>
          <el-button type="primary" @click="openCreate">新增{{ activeConfig.title }}</el-button>
        </div>
      </div>

      <el-tabs v-model="activeResource" class="admin-tabs" @tab-change="loadResource">
        <el-tab-pane
          v-for="config in resourceConfigs"
          :key="config.resource"
          :label="config.title"
          :name="config.resource"
        />
      </el-tabs>

      <el-table
        v-loading="loading"
        :data="activeRows"
        border
        stripe
        class="admin-data-table"
        empty-text="暂无数据"
      >
        <el-table-column
          v-for="column in activeConfig.columns"
          :key="column.prop"
          :prop="column.prop"
          :label="column.label"
          :min-width="column.width || 120"
          show-overflow-tooltip
        />
        <el-table-column label="操作" fixed="right" width="170">
          <template #default="{ row }">
            <div class="admin-row-actions">
              <el-button size="small" @click="openEdit(row)">编辑</el-button>
              <el-button size="small" type="danger" @click="removeRow(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="560px"
      destroy-on-close
      class="admin-edit-dialog"
    >
      <el-form label-width="96px" class="admin-edit-form">
        <el-form-item
          v-for="field in visibleFields"
          :key="field.prop"
          :label="field.label"
          :required="field.required"
        >
          <el-select
            v-if="field.type === 'select'"
            v-model="form[field.prop]"
            :placeholder="`请选择${field.label}`"
            clearable
            filterable
          >
            <el-option
              v-for="option in getFieldOptions(field)"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
          <el-input-number
            v-else-if="field.type === 'number'"
            v-model="form[field.prop]"
            :min="field.min ?? 0"
            :precision="field.precision ?? 0"
            controls-position="right"
          />
          <el-input
            v-else
            v-model="form[field.prop]"
            :placeholder="`请输入${field.label}`"
            clearable
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </LegacyAdminLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import LegacyAdminLayout from '../../components/LegacyAdminLayout.vue'
import {
  createAdminResource,
  deleteAdminResource,
  getAdminSummary,
  listAdminResource,
  updateAdminResource
} from '../../api/admin'

const resourceConfigs = [
  {
    resource: 'departments',
    title: '科室',
    payloadKey: 'departments',
    idKey: 'departmentId',
    columns: [
      { prop: 'departmentId', label: '编号', width: 90 },
      { prop: 'name', label: '科室名称' },
      { prop: 'location', label: '位置' },
      { prop: 'contact', label: '联系电话' }
    ],
    fields: [
      { prop: 'name', label: '科室名称', required: true },
      { prop: 'location', label: '位置' },
      { prop: 'contact', label: '联系电话' }
    ]
  },
  {
    resource: 'doctors',
    title: '医生',
    payloadKey: 'doctors',
    idKey: 'doctorId',
    columns: [
      { prop: 'doctorId', label: '编号', width: 90 },
      { prop: 'name', label: '姓名' },
      { prop: 'departmentName', label: '科室' },
      { prop: 'age', label: '年龄', width: 90 },
      { prop: 'gender', label: '性别', width: 90 },
      { prop: 'contact', label: '联系方式' },
      { prop: 'idCard', label: '身份证号', width: 180 }
    ],
    fields: [
      { prop: 'name', label: '姓名', required: true },
      { prop: 'departmentId', label: '所属科室', type: 'select', optionsSource: 'departments', required: true },
      { prop: 'age', label: '年龄', type: 'number', min: 0 },
      { prop: 'gender', label: '性别', type: 'select', options: ['男', '女'] },
      { prop: 'contact', label: '联系方式' },
      { prop: 'idCard', label: '身份证号' },
      { prop: 'username', label: '登录账号', createOnly: true },
      { prop: 'password', label: '初始密码', createOnly: true }
    ]
  },
  {
    resource: 'patients',
    title: '患者',
    payloadKey: 'patients',
    idKey: 'patientId',
    columns: [
      { prop: 'patientId', label: '编号', width: 90 },
      { prop: 'name', label: '姓名' },
      { prop: 'age', label: '年龄', width: 90 },
      { prop: 'gender', label: '性别', width: 90 },
      { prop: 'contact', label: '联系方式' },
      { prop: 'idCard', label: '身份证号', width: 180 }
    ],
    fields: [
      { prop: 'name', label: '姓名', required: true },
      { prop: 'age', label: '年龄', type: 'number', min: 0 },
      { prop: 'gender', label: '性别', type: 'select', options: ['男', '女'] },
      { prop: 'contact', label: '联系方式' },
      { prop: 'idCard', label: '身份证号' },
      { prop: 'username', label: '登录账号', createOnly: true },
      { prop: 'password', label: '初始密码', createOnly: true }
    ]
  },
  {
    resource: 'drugs',
    title: '药品',
    payloadKey: 'drugs',
    idKey: 'medicationId',
    columns: [
      { prop: 'medicationId', label: '编号', width: 90 },
      { prop: 'name', label: '药品名称' },
      { prop: 'price', label: '单价', width: 100 },
      { prop: 'stock', label: '库存', width: 100 },
      { prop: 'specification', label: '规格' }
    ],
    fields: [
      { prop: 'name', label: '药品名称', required: true },
      { prop: 'price', label: '单价', type: 'number', min: 0, precision: 2 },
      { prop: 'stock', label: '库存', type: 'number', min: 0 },
      { prop: 'specification', label: '规格' }
    ]
  },
  {
    resource: 'wards',
    title: '病房',
    payloadKey: 'wards',
    idKey: 'wardId',
    columns: [
      { prop: 'wardId', label: '编号', width: 90 },
      { prop: 'type', label: '类型', width: 90 },
      { prop: 'location', label: '位置' },
      { prop: 'totalCapacity', label: '床位数', width: 100 },
      { prop: 'availableBeds', label: '可用床位', width: 110 },
      { prop: 'cost', label: '床位费', width: 110 }
    ],
    fields: [
      { prop: 'type', label: '类型', required: true },
      { prop: 'location', label: '位置' },
      { prop: 'totalCapacity', label: '床位数', type: 'number', min: 0 },
      { prop: 'availableBeds', label: '可用床位', type: 'number', min: 0 },
      { prop: 'cost', label: '床位费', type: 'number', min: 0, precision: 2 }
    ]
  },
  {
    resource: 'pharmacies',
    title: '药房',
    payloadKey: 'pharmacies',
    idKey: 'pharmacyId',
    columns: [
      { prop: 'pharmacyId', label: '编号', width: 90 },
      { prop: 'name', label: '药房名称' },
      { prop: 'location', label: '位置' },
      { prop: 'contact', label: '联系电话' }
    ],
    fields: [
      { prop: 'name', label: '药房名称', required: true },
      { prop: 'location', label: '位置' },
      { prop: 'contact', label: '联系电话' }
    ]
  }
]

const activeResource = ref('departments')
const summary = ref({})
const rows = reactive({
  departments: [],
  doctors: [],
  patients: [],
  drugs: [],
  wards: [],
  pharmacies: []
})
const form = reactive({})
const dialogVisible = ref(false)
const dialogMode = ref('create')
const editingId = ref(null)
const loading = ref(false)
const refreshing = ref(false)
const saving = ref(false)
const currentAdminName = computed(() => {
  const user = JSON.parse(sessionStorage.getItem('user') || '{}')
  return user.name || user.username || '系统管理员'
})

const activeConfig = computed(() => resourceConfigs.find(item => item.resource === activeResource.value))
const activeRows = computed(() => rows[activeResource.value] || [])
const visibleFields = computed(() => activeConfig.value.fields.filter(field => !field.createOnly || dialogMode.value === 'create'))
const dialogTitle = computed(() => `${dialogMode.value === 'create' ? '新增' : '编辑'}${activeConfig.value.title}`)
const summaryCards = computed(() => [
  { key: 'departmentCount', label: '科室数量', value: summary.value.departmentCount ?? 0 },
  { key: 'doctorCount', label: '医生数量', value: summary.value.doctorCount ?? 0 },
  { key: 'patientCount', label: '患者数量', value: summary.value.patientCount ?? 0 },
  { key: 'appointmentCount', label: '预约总数', value: summary.value.appointmentCount ?? 0 },
  { key: 'pendingAppointmentCount', label: '待就诊预约', value: summary.value.pendingAppointmentCount ?? 0 },
  { key: 'lowStockDrugCount', label: '低库存药品', value: summary.value.lowStockDrugCount ?? 0 },
  { key: 'availableBedCount', label: '可用床位', value: summary.value.availableBedCount ?? 0 },
  { key: 'medicationOrderCount', label: '药品订单', value: summary.value.medicationOrderCount ?? 0 }
])

const loadSummary = async () => {
  const res = await getAdminSummary()
  if (res.success) summary.value = res.payload.summary || {}
}

const loadResource = async (resource = activeResource.value) => {
  loading.value = true
  try {
    const config = resourceConfigs.find(item => item.resource === resource)
    const res = await listAdminResource(resource)
    if (res.success) {
      rows[resource] = res.payload?.[config.payloadKey] || []
    } else {
      ElMessage.error(res.message || '数据加载失败')
    }
  } finally {
    loading.value = false
  }
}

const loadAll = async () => {
  refreshing.value = true
  try {
    await loadSummary()
    await Promise.all(resourceConfigs.map(config => loadResource(config.resource)))
  } finally {
    refreshing.value = false
  }
}

const resetForm = () => {
  Object.keys(form).forEach(key => delete form[key])
  activeConfig.value.fields.forEach(field => {
    form[field.prop] = field.prop === 'password' ? '123456' : undefined
  })
}

const openCreate = () => {
  dialogMode.value = 'create'
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

const openEdit = (row) => {
  dialogMode.value = 'edit'
  editingId.value = row[activeConfig.value.idKey]
  resetForm()
  activeConfig.value.fields.forEach(field => {
    if (!field.createOnly) form[field.prop] = row[field.prop]
  })
  dialogVisible.value = true
}

const submitForm = async () => {
  const missing = visibleFields.value.find(field => field.required && (form[field.prop] === undefined || form[field.prop] === null || form[field.prop] === ''))
  if (missing) {
    ElMessage.error(`请填写${missing.label}`)
    return
  }

  saving.value = true
  try {
    const payload = { ...form }
    const config = activeConfig.value
    const res = dialogMode.value === 'create'
      ? await createAdminResource(config.resource, payload)
      : await updateAdminResource(config.resource, editingId.value, payload)
    if (res.success) {
      ElMessage.success(res.message || '保存成功')
      dialogVisible.value = false
      await loadResource(config.resource)
      await loadSummary()
    } else {
      ElMessage.error(res.message || '保存失败')
    }
  } finally {
    saving.value = false
  }
}

const removeRow = async (row) => {
  const config = activeConfig.value
  try {
    await ElMessageBox.confirm(`确定删除该${config.title}吗？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (_err) {
    return
  }
  const res = await deleteAdminResource(config.resource, row[config.idKey])
  if (res.success) {
    ElMessage.success(res.message || '删除成功')
    await loadResource(config.resource)
    await loadSummary()
  } else {
    ElMessage.error(res.message || '删除失败')
  }
}

const getFieldOptions = (field) => {
  if (field.options) return field.options.map(value => ({ label: value, value }))
  if (field.optionsSource === 'departments') {
    return rows.departments.map(item => ({ label: item.name, value: item.departmentId }))
  }
  return []
}

onMounted(loadAll)
</script>
