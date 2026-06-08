<!--
  管理员仪表盘页面 (AdminDashboardPage)
  -----------------------------------------------------------
  组件用途：管理员端的总控面板，实现系统所有基础数据的 CRUD 管理以及业务概览。
  管理资源包括：科室、预约、医生、护士、患者、药品、病房、药房（共 8 类）。

  布局结构：使用 LegacyAdminLayout 布局组件包裹，通过 active="dashboard" 高亮导航项。

  模板结构概览（从上到下）：
  1. 数据概览卡片区 (.admin-summary-grid)：
     - 9 个卡片展示：科室数量、医生数量、护士数量、患者数量、预约总数、
       待就诊预约、低库存药品、可用床位、药品订单
  2. 业务预警卡片区 (.admin-business-grid)：
     - 待就诊预约（可点击跳转到预约管理并自动筛选"待就诊"状态）
     - 低库存药品（可点击跳转到药品管理并自动勾选"仅看低库存"）
     - 可用床位（可点击跳转到病房管理并自动勾选"仅看有空床"）
  3. 基础资料管理面板 (.admin-panel)：
     - 工具栏：当前管理员名、刷新按钮、新增按钮
     - Element Plus Tabs 标签页切换不同资源类型
     - 筛选栏：通用搜索框 + 根据资源类型动态显示的筛选控件
       （科室下拉、性别下拉、预约状态下拉、日期选择器、低库存/有空床复选框）
     - Element Plus Table 数据表格：
       根据 activeConfig 动态渲染列和操作按钮
     - Element Plus 分页组件
  4. 编辑对话框 (.el-dialog)：
     根据 activeConfig.fields 动态渲染表单字段
     （select、multiselect、number、text 等控件类型）

  API 交互（全部来自 admin 模块）：
  - getAdminSummary()：获取概览统计数据
  - listAdminResource(resource, query)：列出指定资源的数据
  - createAdminResource(resource, payload)：新增资源记录
  - updateAdminResource(resource, id, payload)：编辑资源记录
  - deleteAdminResource(resource, id)：删除资源记录
  - cancelAdminAppointment(appointmentId)：取消预约
  - resetAdminAccountPassword(resource, id, payload)：重置账号密码

  核心设计模式：
  - 资源驱动 UI：resourceConfigs 数组定义了所有 8 种资源的元信息（字段、列、键名等），
    模板和脚本通过 activeResource 动态切换当前操作的资源和 UI 配置。
  - activeConfig 计算属性根据 activeResource 从 resourceConfigs 中查找当前资源配置。
  - pagedRows 计算属性对 activeRows 进行前端分页切片。
-->
<template>
  <!-- LegacyAdminLayout：管理员端统一布局，active="dashboard" 高亮导航 -->
  <LegacyAdminLayout active="dashboard">
    <!-- ==================== 1. 数据概览卡片区域 ==================== -->
    <section class="admin-summary-grid">
      <!-- 遍历 summaryCards 计算属性生成 9 个概览卡片 -->
      <div v-for="item in summaryCards" :key="item.key" class="admin-summary-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </div>
    </section>

    <!-- ==================== 2. 业务预警卡片区域 ==================== -->
    <section class="admin-business-grid">
      <!-- 遍历 businessWarnings 计算属性生成 3 个预警卡片 -->
      <!-- :class 绑定 level 样式（warning/danger/normal），点击触发 jumpByWarning -->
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

    <!-- ==================== 3. 基础资料管理面板 ==================== -->
    <section class="admin-panel">
      <!-- 面板头部：标题 + 当前管理员名 + 工具栏按钮 -->
      <div class="admin-panel-header">
        <div>
          <h3>基础资料管理</h3>
          <!-- 从 sessionStorage 解析当前管理员名 -->
          <p>管理员：{{ currentAdminName }}</p>
        </div>
        <div class="admin-toolbar">
          <!-- 刷新按钮：reload 所有数据，loading 状态绑定 refreshing -->
          <el-button :loading="refreshing" @click="loadAll">刷新</el-button>
          <!-- 新增按钮：只读资源（预约、患者）不显示，禁用条件由 activeConfig.readonly 控制 -->
          <el-button v-if="!activeConfig.readonly" type="primary" @click="openCreate">
            新增{{ activeConfig.title }}
          </el-button>
        </div>
      </div>

      <!-- Element Plus 标签页：根据 resourceConfigs 动态生成 tab，切换时触发 handleResourceChange -->
      <el-tabs v-model="activeResource" class="admin-tabs" @tab-change="handleResourceChange">
        <el-tab-pane
          v-for="config in resourceConfigs"
          :key="config.resource"
          :label="config.title"
          :name="config.resource"
        />
      </el-tabs>

      <!-- 筛选栏：包含通用搜索框 + 动态筛选控件 -->
      <div class="admin-filter-bar">
        <!-- 通用搜索框：支持关键字搜索名称、电话、身份证号、位置或规格 -->
        <!-- @keyup.enter 回车搜索，@clear 清空时自动搜索 -->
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

        <!-- 科室筛选下拉：医生/护士/预约资源时显示 -->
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

        <!-- 科室筛选下拉（预约资源单独一份，因为 v-if 条件不同） -->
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

        <!-- 性别筛选下拉：医生/护士/患者资源时显示 -->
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

        <!-- 预约状态筛选下拉：仅预约资源时显示 -->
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

        <!-- 预约日期筛选：仅预约资源时显示，使用 Element Plus 日期选择器 -->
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

        <!-- "仅看低库存"复选框：仅药品资源时显示 -->
        <el-checkbox
          v-if="activeResource === 'drugs'"
          v-model="filters.lowStock"
          @change="loadResource()"
        >
          仅看低库存
        </el-checkbox>

        <!-- "仅看有空床"复选框：仅病房资源时显示 -->
        <el-checkbox
          v-if="activeResource === 'wards'"
          v-model="filters.availableOnly"
          @change="loadResource()"
        >
          仅看有空床
        </el-checkbox>

        <!-- 查询和重置按钮 -->
        <el-button type="primary" @click="loadResource()">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <!-- Element Plus 数据表格 -->
      <!-- v-loading 绑定 loading 状态，border 和 stripe 样式，empty-text 自定义空状态文字 -->
      <el-table
        v-loading="loading"
        :data="pagedRows"
        border
        stripe
        class="admin-data-table"
        empty-text="暂无数据"
      >
        <!-- 根据 activeConfig.columns 动态渲染列 -->
        <el-table-column
          v-for="column in activeConfig.columns"
          :key="column.prop"
          :prop="column.prop"
          :label="column.label"
          :min-width="column.width || 120"
          show-overflow-tooltip
        >
          <!-- 自定义列内容渲染 -->
          <template #default="{ row }">
            <!-- 库存列：<= 80 显示 warning 色，否则 success 色 -->
            <el-tag v-if="column.type === 'stock'" :type="row.stock <= 80 ? 'warning' : 'success'">
              {{ row.stock ?? 0 }}
            </el-tag>
            <!-- 可用床位列：> 0 显示 success 色，否则 danger 色 -->
            <el-tag v-else-if="column.type === 'beds'" :type="row.availableBeds > 0 ? 'success' : 'danger'">
              {{ row.availableBeds ?? 0 }}
            </el-tag>
            <!-- 预约状态列：根据状态显示不同颜色的标签 -->
            <el-tag v-else-if="column.type === 'appointmentStatus'" :type="appointmentStatusType(row.status)">
              {{ row.status || '-' }}
            </el-tag>
            <!-- 日期时间列：使用 formatDateTime 格式化 -->
            <span v-else-if="column.type === 'datetime'">{{ formatDateTime(row[column.prop]) }}</span>
            <!-- 普通列：直接显示值，无值时显示 '-' -->
            <span v-else>{{ row[column.prop] ?? '-' }}</span>
          </template>
        </el-table-column>

        <!-- 操作列：仅当 showActionColumn 为 true 时显示 -->
        <!-- fixed="right" 固定在最右侧，宽度因资源而异（预约 150px，其他 250px） -->
        <el-table-column
          v-if="showActionColumn"
          label="操作"
          fixed="right"
          :width="activeResource === 'appointments' ? 150 : 250"
        >
          <template #default="{ row }">
            <!-- 预约资源的操作列：仅显示"取消预约"按钮 -->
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
            <!-- 非预约资源的操作列：编辑 + 重置密码 + 删除/注销 -->
            <div v-else class="admin-row-actions">
              <el-button size="small" @click="openEdit(row)">编辑</el-button>
              <!-- 重置密码按钮：仅医生、患者、护士资源显示 -->
              <el-button
                v-if="['doctors', 'patients', 'nurses'].includes(activeResource)"
                size="small"
                type="warning"
                @click="resetPassword(row)"
              >
                重置密码
              </el-button>
              <!-- 删除按钮：医生/护士显示"注销账号"，其他显示"删除" -->
              <el-button size="small" type="danger" @click="removeRow(row)">
                {{ ['doctors', 'nurses'].includes(activeResource) ? '注销账号' : '删除' }}
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- Element Plus 分页组件 -->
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

    <!-- ==================== 4. 编辑对话框 ==================== -->
    <!-- destroy-on-close：关闭对话框时销毁内部元素，避免缓存残留 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="560px"
      destroy-on-close
      class="admin-edit-dialog"
    >
      <!-- 表单：label-width 设置标签宽度 -->
      <el-form label-width="96px" class="admin-edit-form">
        <!-- 根据 visibleFields 动态渲染表单字段 -->
        <el-form-item
          v-for="field in visibleFields"
          :key="field.prop"
          :label="field.label"
          :required="field.required"
        >
          <!-- select 类型字段：单选框 -->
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
          <!-- multiselect 类型字段：多选框（如护士负责多个医生） -->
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
          <!-- number 类型字段：数字输入框 -->
          <el-input-number
            v-else-if="field.type === 'number'"
            v-model="form[field.prop]"
            :min="field.min ?? 0"
            :precision="field.precision ?? 0"
            controls-position="right"
          />
          <!-- 默认：普通文本输入框 -->
          <el-input
            v-else
            v-model="form[field.prop]"
            :placeholder="`请输入${field.label}`"
            clearable
          />
        </el-form-item>
      </el-form>
      <!-- 对话框底部按钮 -->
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

// =============================================================================
// 资源元信息配置 (resourceConfigs)
// =============================================================================
// 这是整个管理面板的核心配置数组，定义了全部 8 种可管理资源的元信息。
// 每个配置对象包含：
//   resource    - 资源标识（用于 API 调用和状态索引）
//   title       - 中文名称（UI 展示）
//   payloadKey  - API 返回数据中的键名
//   idKey       - 资源的主键字段名
//   readonly    - 是否为只读（true 时隐藏新增按钮和操作列中的编辑/删除）
//   columns     - 表格列定义（prop 字段名, label 列标题, width 最小列宽, type 特殊渲染类型）
//   fields      - 编辑表单字段定义
//                 prop: 字段名
//                 label: 中文标签
//                 required: 是否必填
//                 type: 'select' | 'multiselect' | 'number' | 默认为文本
//                 optionsSource: 选项数据来源于哪个资源（departments/nurses/doctors）
//                 options: 静态选项列表
//                 createOnly: 仅创建时显示，编辑时不显示
//                 min/precision: number 类型字段的最小值和精度
// =============================================================================
const resourceConfigs = [
  // ---------- 科室 ----------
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
  // ---------- 预约（只读） ----------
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
    fields: [] // 只读资源无编辑字段
  },
  // ---------- 医生 ----------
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
  // ---------- 护士 ----------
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
  // ---------- 患者（只读） ----------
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
    fields: [] // 只读资源无编辑字段
  },
  // ---------- 药品 ----------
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
  // ---------- 病房 ----------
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
  // ---------- 药房 ----------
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

// ==================== 响应式状态 ====================

/** 当前激活的资源标识（对应 tabs 的 v-model） */
const activeResource = ref('departments')

/** 概览统计数据（来自 getAdminSummary API） */
const summary = ref({})

/**
 * 各资源的数据存储对象
 * 键为 resource 标识，值为该资源的数据数组
 */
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

/** 科室选项列表（用于筛选下拉和编辑表单中的科室选择） */
const departmentOptions = ref([])
/** 护士选项列表（用于编辑表单中的护士选择） */
const nurseOptions = ref([])
/** 医生选项列表（用于编辑表单中的医生多选） */
const doctorOptions = ref([])

/**
 * 筛选条件对象
 * q: 通用搜索关键词
 * departmentId: 科室筛选（医生/护士/预约）
 * gender: 性别筛选（医生/护士/患者）
 * status: 预约状态筛选
 * date: 预约日期筛选
 * lowStock: 是否仅看低库存（药品）
 * availableOnly: 是否仅看有空床（病房）
 */
const filters = reactive({
  q: '',
  departmentId: null,
  gender: '',
  status: '',
  date: '',
  lowStock: false,
  availableOnly: false
})

/** 分页状态 */
const pagination = reactive({
  currentPage: 1,
  pageSize: 10
})

/** 编辑表单数据对象 */
const form = reactive({})

/** 编辑对话框显示/隐藏 */
const dialogVisible = ref(false)

/** 对话框模式：'create' 新增 或 'edit' 编辑 */
const dialogMode = ref('create')

/** 编辑模式下当前编辑的记录 ID */
const editingId = ref(null)

/** 表格数据加载状态 */
const loading = ref(false)

/** 全局刷新按钮的加载状态 */
const refreshing = ref(false)

/** 保存按钮的加载状态 */
const saving = ref(false)

// ==================== 计算属性 ====================

/**
 * 当前登录的管理员名称
 * 从 sessionStorage 读取用户信息，取 name > username > 默认"系统管理员"
 */
const currentAdminName = computed(() => {
  const user = JSON.parse(sessionStorage.getItem('user') || '{}')
  return user.name || user.username || '系统管理员'
})

/** 根据 activeResource 查找当前对应的资源配置对象 */
const activeConfig = computed(() => resourceConfigs.find(item => item.resource === activeResource.value))

/** 根据 activeResource 获取当前资源的数据数组 */
const activeRows = computed(() => rows[activeResource.value] || [])

/**
 * 是否显示操作列
 * 预约资源：始终显示（有取消预约按钮）
 * 其他资源：非只读时显示
 */
const showActionColumn = computed(() => activeResource.value === 'appointments' || !activeConfig.value.readonly)

/** 对 activeRows 进行前端分页切片 */
const pagedRows = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  return activeRows.value.slice(start, start + pagination.pageSize)
})

/**
 * 可见的表单字段列表
 * 编辑模式下过滤掉 createOnly 字段（如 username、password 仅创建时填写）
 */
const visibleFields = computed(() => activeConfig.value.fields.filter(field => !field.createOnly || dialogMode.value === 'create'))

/** 对话框标题：根据模式和资源标题动态生成，如 "新增科室" / "编辑医生" */
const dialogTitle = computed(() => `${dialogMode.value === 'create' ? '新增' : '编辑'}${activeConfig.value.title}`)

/**
 * 概览卡片数据数组
 * 9 个卡片：科室数量、医生数量、护士数量、患者数量、预约总数、
 *          待就诊预约、低库存药品、可用床位、药品订单
 */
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

/**
 * 业务预警卡片数据数组
 * 每个卡片包含标题、描述文本、严重等级样式，以及点击跳转时的目标资源和筛选条件
 * level: 'normal' 正常 / 'warning' 警告 / 'danger' 危险
 */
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

// ==================== 数据加载函数 ====================

/**
 * 加载管理概览统计数据
 * 调用 getAdminSummary() API
 * 成功后写入 summary ref
 * @returns {Promise<void>}
 */
const loadSummary = async () => {
  const res = await getAdminSummary()
  if (res.success) summary.value = res.payload.summary || {}
}

/**
 * 加载科室选项列表（用于筛选下拉和表单选择）
 * @returns {Promise<void>}
 */
const loadDepartmentOptions = async () => {
  const res = await listAdminResource('departments')
  if (res.success) departmentOptions.value = res.payload?.departments || []
}

/**
 * 加载护士选项列表（用于表单中的护士选择）
 * @returns {Promise<void>}
 */
const loadNurseOptions = async () => {
  const res = await listAdminResource('nurses')
  if (res.success) nurseOptions.value = res.payload?.nurses || []
}

/**
 * 加载医生选项列表（用于表单中的医生多选）
 * @returns {Promise<void>}
 */
const loadDoctorOptions = async () => {
  const res = await listAdminResource('doctors')
  if (res.success) doctorOptions.value = res.payload?.doctors || []
}

/**
 * 加载指定资源的数据列表
 * 根据当前筛选条件构建查询参数，调用 listAdminResource API
 * 成功后写入 rows[resource]
 * @param {string} [resource=activeResource.value] - 要加载的资源标识
 * @returns {Promise<void>}
 */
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

/**
 * 全局刷新：重新加载所有数据
 * 包括概览统计、科室/护士/医生选项、以及全部 8 种资源的数据
 * @returns {Promise<void>}
 */
const loadAll = async () => {
  refreshing.value = true
  try {
    await loadSummary()
    await loadDepartmentOptions()
    await loadNurseOptions()
    await loadDoctorOptions()
    // 并行加载所有资源的数据
    await Promise.all(resourceConfigs.map(config => loadResource(config.resource)))
  } finally {
    refreshing.value = false
  }
}

// ==================== 筛选相关函数 ====================

/**
 * 根据当前筛选条件构建 API 查询参数对象
 * 不同资源类型支持不同的筛选参数组合
 * @param {string} resource - 资源标识
 * @returns {Object} 查询参数对象
 */
const buildQuery = (resource) => {
  const query = {}
  const keyword = filters.q?.trim()
  if (keyword) query.q = keyword
  // 医生资源：支持科室和性别筛选
  if (resource === 'doctors') {
    if (filters.departmentId) query.departmentId = filters.departmentId
    if (filters.gender) query.gender = filters.gender
  }
  // 护士资源：支持科室和性别筛选
  if (resource === 'nurses') {
    if (filters.departmentId) query.departmentId = filters.departmentId
    if (filters.gender) query.gender = filters.gender
  }
  // 患者资源：仅支持性别筛选
  if (resource === 'patients') {
    if (filters.gender) query.gender = filters.gender
  }
  // 预约资源：支持科室、状态、日期筛选
  if (resource === 'appointments') {
    if (filters.departmentId) query.departmentId = filters.departmentId
    if (filters.status) query.status = filters.status
    if (filters.date) query.date = filters.date
  }
  // 药品资源：支持低库存筛选
  if (resource === 'drugs' && filters.lowStock) query.lowStock = true
  // 病房资源：支持仅看有空床筛选
  if (resource === 'wards' && filters.availableOnly) query.availableOnly = true
  return query
}

/**
 * 重置所有筛选条件并重新加载数据
 * @returns {Promise<void>}
 */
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

/**
 * 清空所有筛选条件（不触发 API 请求，用于资源切换时的状态清理）
 */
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

/**
 * 资源标签页切换事件处理
 * 清空筛选条件，重新加载选项数据，然后加载新资源的数据
 * @param {string} resource - 切换到的资源标识
 * @returns {Promise<void>}
 */
const handleResourceChange = async (resource) => {
  clearFilters()
  // 切换到非科室资源时需要重新加载选项数据（确保下拉框数据为最新）
  if (resource !== 'departments') {
    await loadDepartmentOptions()
    await loadNurseOptions()
    await loadDoctorOptions()
  }
  await loadResource(resource)
}

// ==================== 业务预警跳转 ====================

/**
 * 点击业务预警卡片时跳转到对应资源并应用预设筛选条件
 * @param {Object} item - 预警卡片配置对象（来自 businessWarnings）
 * @returns {Promise<void>}
 */
const jumpByWarning = async (item) => {
  activeResource.value = item.resource
  clearFilters()
  // 将预警卡片预设的筛选条件合并到 filters 中
  if (item.filter) Object.assign(filters, item.filter)
  await loadResource(item.resource)
}

// ==================== 表单相关函数 ====================

/**
 * 重置编辑表单：
 * 清空所有字段，然后根据 activeConfig.fields 初始化默认值
 * multiselect 类型默认空数组，password 字段默认 '123456'
 */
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

/**
 * 打开新增对话框
 * 设置为 create 模式，重置表单，显示对话框
 */
const openCreate = () => {
  dialogMode.value = 'create'
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

/**
 * 打开编辑对话框
 * 从行数据中取出当前值填充表单字段
 * nurseId 特殊处理：取 nurseIds 数组的第一个元素
 * @param {Object} row - 当前行数据
 */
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

/**
 * 获取表单字段的选项列表
 * 支持三种来源：
 * 1. field.options：静态选项数组（如性别：['男', '女']）
 * 2. field.optionsSource === 'departments'：从 departmentOptions 获取科室选项
 * 3. field.optionsSource === 'nurses'：从 nurseOptions 获取护士选项，按科室筛选
 * 4. field.optionsSource === 'doctors'：从 doctorOptions 获取医生选项，按科室筛选
 * @param {Object} field - 字段配置对象
 * @returns {Array<{label: string, value: *}>} 选项数组
 */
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

// ==================== CRUD 操作函数 ====================

/**
 * 提交表单（新增或编辑）
 * 1. 验证必填字段
 * 2. 校验账号格式（医生 dcXXXXXX、患者 pXXXXXX、护士 nurXXXXXX）
 * 3. 调用 createAdminResource 或 updateAdminResource API
 * 4. 成功后关闭对话框、刷新数据、更新选项、刷新概览
 * @returns {Promise<void>}
 */
const submitForm = async () => {
  // 验证必填字段：查找第一个值为空的 required 字段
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
  // 账号格式校验（仅创建时）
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
    // 医生资源的 nurseId 转换为 nurseIds 数组形式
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
      // 医生/护士新增后刷新选项列表（以便后续操作下拉数据同步）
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

/**
 * 删除记录（或注销账号）
 * 1. 弹出 ElMessageBox 确认对话框
 *    - 医生/护士：提示"注销账号"，历史记录会保留
 *    - 其他资源：提示"删除"
 * 2. 用户确认后调用 deleteAdminResource API
 * 3. 成功后刷新数据和概览统计
 * @param {Object} row - 当前行数据
 * @returns {Promise<void>}
 */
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

/**
 * 重置账号密码
 * 1. 弹出 ElMessageBox.prompt 输入新密码（默认值 '123456'，最短 6 位）
 * 2. 调用 resetAdminAccountPassword API
 * 3. 成功后刷新数据和概览
 * @param {Object} row - 当前行数据
 * @returns {Promise<void>}
 */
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
    // 用户取消操作，不做任何处理
  }
}

// ==================== 预约管理相关函数 ====================

/**
 * 判断预约是否可以取消
 * 已取消、已完成、已出院的预约不可再取消
 * @param {Object} row - 预约行数据
 * @returns {boolean} 是否可以取消
 */
const canCancelAppointment = (row) => {
  return row.status && !['已取消', '已完成', '已出院'].includes(row.status)
}

/**
 * 取消预约
 * 1. 弹出 ElMessageBox 确认对话框
 * 2. 调用 cancelAdminAppointment API
 * 3. 成功后刷新预约列表和概览统计
 * @param {Object} row - 预约行数据
 * @returns {Promise<void>}
 */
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

// ==================== 工具函数 ====================

/**
 * 根据预约状态返回 Element Plus Tag 的 type 属性值
 * 待就诊=warning（橙色） / 已取消=info（灰色） / 住院中=primary（蓝色）
 * / 已完成/已出院=success（绿色） / 默认=info
 * @param {string} status - 预约状态
 * @returns {string} Element Plus Tag 的 type 值
 */
const appointmentStatusType = (status) => {
  if (status === '待就诊') return 'warning'
  if (status === '已取消') return 'info'
  if (status === '住院中') return 'primary'
  if (status === '已完成' || status === '已出院') return 'success'
  return 'info'
}

/**
 * 格式化日期时间为更易读的格式
 * 将 ISO 字符串 T 替换为空格，截取前 16 位（到分钟），无效值返回 '-'
 * @param {*} value - 日期时间原始值
 * @returns {string} 格式化字符串
 */
const formatDateTime = (value) => {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

// ==================== 生命周期 ====================

/**
 * 组件挂载时执行全局数据加载
 * 包括概览统计、所有选项列表、以及全部 8 种资源的数据
 */
onMounted(loadAll)
</script>
