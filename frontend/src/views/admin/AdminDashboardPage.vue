<template>
  <LegacyAdminLayout active="dashboard">
    <section class="admin-summary-grid">
      <div v-for="item in summaryCards" :key="item.key" class="admin-summary-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </div>
    </section>

    <section class="admin-business-grid">
      <div
        v-for="item in businessWarnings"
        :key="item.key"
        class="admin-business-card"
        :class="item.level"
        @click="jumpByWarning(item)"
      >
        <strong>{{ item.title }}</strong>
        <span>{{ item.text }}</span>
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
          <el-button v-if="!activeConfig.readonly" type="primary" @click="openCreate">
            新增{{ activeConfig.title }}
          </el-button>
        </div>
      </div>

      <el-tabs v-model="activeResource" class="admin-tabs" @tab-change="handleResourceChange">
        <el-tab-pane
          v-for="config in resourceConfigs"
          :key="config.resource"
          :label="config.title"
          :name="config.resource"
        />
      </el-tabs>

      <div class="admin-filter-bar">
        <el-input
          v-model="filters.q"
          class="admin-search"
          clearable
          placeholder="搜索名称、电话、身份证号、位置或规格"
          @keyup.enter="loadResource()"
          @clear="loadResource()"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-select
          v-if="['doctors', 'nurses'].includes(activeResource)"
          v-model="filters.departmentId"
          class="admin-filter-control"
          placeholder="科室"
          clearable
          filterable
          @change="loadResource()"
        >
          <el-option
            v-for="department in departmentOptions"
            :key="department.departmentId"
            :label="department.name"
            :value="department.departmentId"
          />
        </el-select>
        <el-select
          v-if="activeResource === 'appointments'"
          v-model="filters.departmentId"
          class="admin-filter-control"
          placeholder="科室"
          clearable
          filterable
          @change="loadResource()"
        >
          <el-option
            v-for="department in departmentOptions"
            :key="department.departmentId"
            :label="department.name"
            :value="department.departmentId"
          />
        </el-select>
        <el-select
          v-if="['doctors', 'nurses', 'patients'].includes(activeResource)"
          v-model="filters.gender"
          class="admin-filter-control"
          placeholder="性别"
          clearable
          @change="loadResource()"
        >
          <el-option label="男" value="男" />
          <el-option label="女" value="女" />
        </el-select>
        <el-select
          v-if="activeResource === 'appointments'"
          v-model="filters.status"
          class="admin-filter-control"
          placeholder="预约状态"
          clearable
          @change="loadResource()"
        >
          <el-option label="待就诊" value="待就诊" />
          <el-option label="已完成" value="已完成" />
          <el-option label="已取消" value="已取消" />
          <el-option label="住院中" value="住院中" />
          <el-option label="已出院" value="已出院" />
        </el-select>
        <el-date-picker
          v-if="activeResource === 'appointments'"
          v-model="filters.date"
          class="admin-filter-control"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="预约日期"
          clearable
          @change="loadResource()"
        />
        <el-checkbox
          v-if="activeResource === 'drugs'"
          v-model="filters.lowStock"
          @change="loadResource()"
        >
          仅看低库存
        </el-checkbox>
        <el-checkbox
          v-if="activeResource === 'wards'"
          v-model="filters.availableOnly"
          @change="loadResource()"
        >
          仅看有空床
        </el-checkbox>
        <el-button type="primary" @click="loadResource()">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <el-table
        v-loading="loading"
        :data="pagedRows"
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
        >
          <template #default="{ row }">
            <el-tag v-if="column.type === 'stock'" :type="row.stock <= 80 ? 'warning' : 'success'">
              {{ row.stock ?? 0 }}
            </el-tag>
            <el-tag v-else-if="column.type === 'beds'" :type="row.availableBeds > 0 ? 'success' : 'danger'">
              {{ row.availableBeds ?? 0 }}
            </el-tag>
            <el-tag v-else-if="column.type === 'appointmentStatus'" :type="appointmentStatusType(row.status)">
              {{ row.status || '-' }}
            </el-tag>
            <span v-else-if="column.type === 'datetime'">{{ formatDateTime(row[column.prop]) }}</span>
            <span v-else>{{ row[column.prop] ?? '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column
          v-if="showActionColumn"
          label="操作"
          fixed="right"
          :width="activeResource === 'appointments' ? 150 : 250"
        >
          <template #default="{ row }">
            <div v-if="activeResource === 'appointments'" class="admin-row-actions">
              <el-button
                size="small"
                type="warning"
                :disabled="!canCancelAppointment(row)"
                @click="cancelAppointment(row)"
              >
                取消预约
              </el-button>
            </div>
            <div v-else class="admin-row-actions">
              <el-button size="small" @click="openEdit(row)">编辑</el-button>
              <el-button
                v-if="['doctors', 'patients', 'nurses'].includes(activeResource)"
                size="small"
                type="warning"
                @click="resetPassword(row)"
              >
                重置密码
              </el-button>
              <el-button size="small" type="danger" @click="removeRow(row)">
                {{ ['doctors', 'nurses'].includes(activeResource) ? '注销账号' : '删除' }}
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="admin-pagination">
        <el-pagination
          v-model:current-page="pagination.currentPage"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 15, 20]"
          :total="activeRows.length"
          layout="total, sizes, prev, pager, next, jumper"
          background
        />
      </div>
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
          <el-select
            v-else-if="field.type === 'multiselect'"
            v-model="form[field.prop]"
            :placeholder="`请选择${field.label}`"
            multiple
            collapse-tags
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
import { Search } from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus'
import LegacyAdminLayout from '../../components/LegacyAdminLayout.vue'
import {
  createAdminResource,
  cancelAdminAppointment,
  deleteAdminResource,
  getAdminSummary,
  listAdminResource,
  resetAdminAccountPassword,
  updateAdminResource
} from '../../api/admin'
import { showFeedback } from '../../utils/feedback'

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
    resource: 'appointments',
    title: '预约',
    payloadKey: 'appointments',
    idKey: 'appointmentId',
    readonly: true,
    columns: [
      { prop: 'appointmentId', label: '编号', width: 90 },
      { prop: 'patientName', label: '患者姓名' },
      { prop: 'doctorName', label: '医生姓名' },
      { prop: 'departmentName', label: '科室' },
      { prop: 'departmentLocation', label: '就诊地点', width: 160 },
      { prop: 'appointmentDate', label: '预约时间', width: 170, type: 'datetime' },
      { prop: 'status', label: '状态', width: 110, type: 'appointmentStatus' }
    ],
    fields: []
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
      { prop: 'idCard', label: '身份证号', width: 180 },
      { prop: 'nurseNames', label: '负责护士', width: 180 },
      { prop: 'username', label: '登录账号', width: 120 }
    ],
    fields: [
      { prop: 'name', label: '姓名', required: true },
      { prop: 'departmentId', label: '所属科室', type: 'select', optionsSource: 'departments', required: true },
      { prop: 'age', label: '年龄', type: 'number', min: 0 },
      { prop: 'gender', label: '性别', type: 'select', options: ['男', '女'] },
      { prop: 'contact', label: '联系方式' },
      { prop: 'idCard', label: '身份证号', required: true },
      { prop: 'nurseId', label: '负责护士', type: 'select', optionsSource: 'nurses', required: true },
      { prop: 'username', label: '登录账号（留空自动生成）', createOnly: true },
      { prop: 'password', label: '初始密码', createOnly: true }
    ]
  },
  {
    resource: 'nurses',
    title: '护士',
    payloadKey: 'nurses',
    idKey: 'nurseId',
    columns: [
      { prop: 'nurseId', label: '编号', width: 90 },
      { prop: 'name', label: '姓名' },
      { prop: 'departmentName', label: '科室' },
      { prop: 'age', label: '年龄', width: 90 },
      { prop: 'gender', label: '性别', width: 90 },
      { prop: 'contact', label: '联系方式' },
      { prop: 'idCard', label: '身份证号', width: 180 },
      { prop: 'doctorNames', label: '负责医生', width: 220 },
      { prop: 'username', label: '登录账号', width: 120 }
    ],
    fields: [
      { prop: 'name', label: '姓名', required: true },
      { prop: 'departmentId', label: '所属科室', type: 'select', optionsSource: 'departments', required: true },
      { prop: 'age', label: '年龄', type: 'number', min: 0 },
      { prop: 'gender', label: '性别', type: 'select', options: ['男', '女'] },
      { prop: 'contact', label: '联系方式' },
      { prop: 'idCard', label: '身份证号', required: true },
      { prop: 'doctorIds', label: '负责医生', type: 'multiselect', optionsSource: 'doctors' },
      { prop: 'username', label: '登录账号（留空自动生成）', createOnly: true },
      { prop: 'password', label: '初始密码', createOnly: true }
    ]
  },
  {
    resource: 'patients',
    title: '患者',
    payloadKey: 'patients',
    idKey: 'patientId',
    readonly: true,
    columns: [
      { prop: 'patientId', label: '编号', width: 90 },
      { prop: 'name', label: '姓名' },
      { prop: 'age', label: '年龄', width: 90 },
      { prop: 'gender', label: '性别', width: 90 },
      { prop: 'contact', label: '联系方式' },
      { prop: 'idCard', label: '身份证号', width: 180 },
      { prop: 'username', label: '登录账号', width: 120 }
    ],
    fields: []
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
      { prop: 'stock', label: '库存', width: 100, type: 'stock' },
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
      { prop: 'availableBeds', label: '可用床位', width: 110, type: 'beds' },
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
  appointments: [],
  doctors: [],
  nurses: [],
  patients: [],
  drugs: [],
  wards: [],
  pharmacies: []
})
const departmentOptions = ref([])
const nurseOptions = ref([])
const doctorOptions = ref([])
const filters = reactive({
  q: '',
  departmentId: null,
  gender: '',
  status: '',
  date: '',
  lowStock: false,
  availableOnly: false
})
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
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
const showActionColumn = computed(() => activeResource.value === 'appointments' || !activeConfig.value.readonly)
const pagedRows = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return activeRows.value.slice(start, start + pagination.pageSize)
})
const visibleFields = computed(() => activeConfig.value.fields.filter(field => !field.createOnly || dialogMode.value === 'create'))
const dialogTitle = computed(() => `${dialogMode.value === 'create' ? '新增' : '编辑'}${activeConfig.value.title}`)
const summaryCards = computed(() => [
  { key: 'departmentCount', label: '科室数量', value: summary.value.departmentCount ?? 0 },
  { key: 'doctorCount', label: '医生数量', value: summary.value.doctorCount ?? 0 },
  { key: 'nurseCount', label: '护士数量', value: summary.value.nurseCount ?? 0 },
  { key: 'patientCount', label: '患者数量', value: summary.value.patientCount ?? 0 },
  { key: 'appointmentCount', label: '预约总数', value: summary.value.appointmentCount ?? 0 },
  { key: 'pendingAppointmentCount', label: '待就诊预约', value: summary.value.pendingAppointmentCount ?? 0 },
  { key: 'lowStockDrugCount', label: '低库存药品', value: summary.value.lowStockDrugCount ?? 0 },
  { key: 'availableBedCount', label: '可用床位', value: summary.value.availableBedCount ?? 0 },
  { key: 'medicationOrderCount', label: '药品订单', value: summary.value.medicationOrderCount ?? 0 }
])
const businessWarnings = computed(() => [
  {
    key: 'pendingAppointmentCount',
    title: '待就诊预约',
    text: `${summary.value.pendingAppointmentCount ?? 0} 条预约等待医生处理`,
    level: (summary.value.pendingAppointmentCount ?? 0) > 0 ? 'warning' : 'normal',
    resource: 'appointments',
    filter: { status: '待就诊' }
  },
  {
    key: 'lowStockDrugCount',
    title: '低库存药品',
    text: `${summary.value.lowStockDrugCount ?? 0} 种药品库存不高于 80`,
    level: (summary.value.lowStockDrugCount ?? 0) > 0 ? 'danger' : 'normal',
    resource: 'drugs',
    filter: { lowStock: true }
  },
  {
    key: 'availableBedCount',
    title: '可用床位',
    text: `${summary.value.availableBedCount ?? 0} 张床位可用于住院安排`,
    level: (summary.value.availableBedCount ?? 0) > 0 ? 'normal' : 'danger',
    resource: 'wards',
    filter: { availableOnly: true }
  }
])

const loadSummary = async () => {
  const res = await getAdminSummary()
  if (res.success) summary.value = res.payload.summary || {}
}

const loadDepartmentOptions = async () => {
  const res = await listAdminResource('departments')
  if (res.success) departmentOptions.value = res.payload?.departments || []
}

const loadNurseOptions = async () => {
  const res = await listAdminResource('nurses')
  if (res.success) nurseOptions.value = res.payload?.nurses || []
}

const loadDoctorOptions = async () => {
  const res = await listAdminResource('doctors')
  if (res.success) doctorOptions.value = res.payload?.doctors || []
}

const loadResource = async (resource = activeResource.value) => {
  pagination.currentPage = 1
  loading.value = true
  try {
    const config = resourceConfigs.find(item => item.resource === resource)
    const res = await listAdminResource(resource, buildQuery(resource))
    if (res.success) {
      rows[resource] = res.payload?.[config.payloadKey] || []
    } else {
      showFeedback('error', res.message || '数据加载失败')
    }
  } finally {
    loading.value = false
  }
}

const loadAll = async () => {
  refreshing.value = true
  try {
    await loadSummary()
    await loadDepartmentOptions()
    await loadNurseOptions()
    await loadDoctorOptions()
    await Promise.all(resourceConfigs.map(config => loadResource(config.resource)))
  } finally {
    refreshing.value = false
  }
}

const buildQuery = (resource) => {
  const query = {}
  const keyword = filters.q?.trim()
  if (keyword) query.q = keyword
  if (resource === 'doctors') {
    if (filters.departmentId) query.departmentId = filters.departmentId
    if (filters.gender) query.gender = filters.gender
  }
  if (resource === 'nurses') {
    if (filters.departmentId) query.departmentId = filters.departmentId
    if (filters.gender) query.gender = filters.gender
  }
  if (resource === 'patients') {
    if (filters.gender) query.gender = filters.gender
  }
  if (resource === 'appointments') {
    if (filters.departmentId) query.departmentId = filters.departmentId
    if (filters.status) query.status = filters.status
    if (filters.date) query.date = filters.date
  }
  if (resource === 'drugs' && filters.lowStock) query.lowStock = true
  if (resource === 'wards' && filters.availableOnly) query.availableOnly = true
  return query
}

const resetFilters = async () => {
  filters.q = ''
  filters.departmentId = null
  filters.gender = ''
  filters.status = ''
  filters.date = ''
  filters.lowStock = false
  filters.availableOnly = false
  pagination.currentPage = 1
  await loadResource()
}

const clearFilters = () => {
  filters.q = ''
  filters.departmentId = null
  filters.gender = ''
  filters.status = ''
  filters.date = ''
  filters.lowStock = false
  filters.availableOnly = false
  pagination.currentPage = 1
}

const handleResourceChange = async (resource) => {
  clearFilters()
  if (resource !== 'departments') {
    await loadDepartmentOptions()
    await loadNurseOptions()
    await loadDoctorOptions()
  }
  await loadResource(resource)
}

const jumpByWarning = async (item) => {
  activeResource.value = item.resource
  clearFilters()
  if (item.filter) Object.assign(filters, item.filter)
  await loadResource(item.resource)
}

const resetForm = () => {
  Object.keys(form).forEach(key => delete form[key])
  activeConfig.value.fields.forEach(field => {
    if (field.type === 'multiselect') {
      form[field.prop] = []
    } else {
      form[field.prop] = field.prop === 'password' ? '123456' : undefined
    }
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
    if (!field.createOnly) {
      form[field.prop] = field.prop === 'nurseId'
        ? (row.nurseIds?.[0] || null)
        : (field.type === 'multiselect' ? (row[field.prop] || []) : row[field.prop])
    }
  })
  dialogVisible.value = true
}

const submitForm = async () => {
  const missing = visibleFields.value.find(field => {
    const value = form[field.prop]
    if (!field.required) return false
    if (Array.isArray(value)) return value.length === 0
    return value === undefined || value === null || value === ''
  })
  if (missing) {
    showFeedback('error', `请填写${missing.label}`)
    return
  }
  if (dialogMode.value === 'create' && activeResource.value === 'doctors' && form.username && !/^dc\d{6}$/.test(form.username)) {
    showFeedback('error', '医生账号必须为dc开头的8位账号，例如dc000001')
    return
  }
  if (dialogMode.value === 'create' && activeResource.value === 'patients' && form.username && !/^p\d{6}$/.test(form.username)) {
    showFeedback('error', '患者账号必须为p开头的7位账号，例如p000001')
    return
  }
  if (dialogMode.value === 'create' && activeResource.value === 'nurses' && form.username && !/^nur\d{6}$/.test(form.username)) {
    showFeedback('error', '护士账号必须为nur开头的9位账号，例如nur000001')
    return
  }

  saving.value = true
  try {
    const payload = { ...form }
    if (activeResource.value === 'doctors') {
      payload.nurseIds = form.nurseId ? [form.nurseId] : []
      delete payload.nurseId
    }
    const config = activeConfig.value
    const res = dialogMode.value === 'create'
      ? await createAdminResource(config.resource, payload)
      : await updateAdminResource(config.resource, editingId.value, payload)
    if (res.success) {
      showFeedback('success', res.message || '保存成功')
      dialogVisible.value = false
      await loadResource(config.resource)
      if (['doctors', 'nurses'].includes(config.resource)) {
        await loadNurseOptions()
        await loadDoctorOptions()
      }
      await loadSummary()
    } else {
      showFeedback('error', res.message || '保存失败')
    }
  } finally {
    saving.value = false
  }
}

const removeRow = async (row) => {
  const config = activeConfig.value
  try {
    const isAccountDeactivation = ['doctors', 'nurses'].includes(activeResource.value)
    await ElMessageBox.confirm(
      isAccountDeactivation ? `确定注销该${config.title}账号吗？历史业务记录会保留。` : `确定删除该${config.title}吗？`,
      isAccountDeactivation ? '注销确认' : '删除确认',
      {
      confirmButtonText: isAccountDeactivation ? '注销账号' : '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (_err) {
    return
  }
  const res = await deleteAdminResource(config.resource, row[config.idKey])
  if (res.success) {
    showFeedback('success', res.message || (isAccountDeactivation ? '账号已注销' : '删除成功'))
    await loadResource(config.resource)
    await loadSummary()
  } else {
    showFeedback('error', res.message || '删除失败')
  }
}

const resetPassword = async (row) => {
  const config = activeConfig.value
  try {
    const result = await ElMessageBox.prompt(`请输入${config.title}账号的新密码`, '重置密码', {
      confirmButtonText: '确认重置',
      cancelButtonText: '取消',
      inputValue: '123456',
      inputPattern: /^.{6,}$/,
      inputErrorMessage: '密码长度至少6位'
    })
    const res = await resetAdminAccountPassword(config.resource, row[config.idKey], {
      password: result.value
    })
    if (res.success) {
      showFeedback('success', res.message || '密码已重置')
      await loadResource(config.resource)
      await loadSummary()
    } else {
      showFeedback('error', res.message || '密码重置失败')
    }
  } catch (_err) {
  }
}

const canCancelAppointment = (row) => {
  return row.status && !['已取消', '已完成', '已出院'].includes(row.status)
}

const cancelAppointment = async (row) => {
  try {
    await ElMessageBox.confirm('确定取消该预约吗？', '取消预约', {
      confirmButtonText: '确认取消',
      cancelButtonText: '返回',
      type: 'warning'
    })
  } catch (_err) {
    return
  }
  const res = await cancelAdminAppointment(row.appointmentId)
  if (res.success) {
    showFeedback('success', res.message || '预约已取消')
    await loadResource('appointments')
    await loadSummary()
  } else {
    showFeedback('error', res.message || '取消失败')
  }
}

const appointmentStatusType = (status) => {
  if (status === '待就诊') return 'warning'
  if (status === '已取消') return 'info'
  if (status === '住院中') return 'primary'
  if (status === '已完成' || status === '已出院') return 'success'
  return 'info'
}

const formatDateTime = (value) => {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

const getFieldOptions = (field) => {
  if (field.options) return field.options.map(value => ({ label: value, value }))
  if (field.optionsSource === 'departments') {
    return departmentOptions.value.map(item => ({ label: item.name, value: item.departmentId }))
  }
  if (field.optionsSource === 'nurses') {
    return nurseOptions.value
      .filter(item => !form.departmentId || item.departmentId === form.departmentId)
      .map(item => ({ label: `${item.name}（${item.departmentName || '未分配科室'}）`, value: item.nurseId }))
  }
  if (field.optionsSource === 'doctors') {
    return doctorOptions.value
      .filter(item => !form.departmentId || item.departmentId === form.departmentId)
      .map(item => ({
        label: `${item.name}（${item.departmentName || '未分配科室'} / 当前护士：${item.nurseNames || '未分配'}）`,
        value: item.doctorId
      }))
  }
  return []
}

onMounted(loadAll)
</script>
