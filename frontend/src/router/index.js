/**
 * 电子医疗系统 - 路由配置 (Vue Router Configuration)
 *
 * 本文件定义整个前端应用的路由规则和导航守卫。
 *
 * 路由架构说明：
 * - 所有路由均使用懒加载（动态 import），按需加载页面组件，减小初始包体积
 * - 公共页面（首页、登录、注册）无需登录即可访问
 * - 业务页面（患者端、医生端、护士端、管理员端）需要登录认证
 * - 路由元信息 meta 用于标识页面所需的认证状态和角色要求
 *
 * 四类角色及其页面：
 *   patient（患者）：预约管理、医疗记录、药品订单、个人信息
 *   doctor（医生）：诊疗安排、处方管理、药品订单、个人信息
 *   nurse（护士）：报到队列、药品订单、住院护理、个人信息
 *   admin（管理员）：管理仪表盘
 */

import { createRouter, createWebHistory } from 'vue-router'

/**
 * 路由配置数组
 * 每个路由项包含：
 *   path：URL 路径
 *   name：路由名称（用于编程式导航 router.push({ name: '...' })）
 *   component：懒加载的页面组件
 *   meta：路由元信息
 *     - requiresAuth: true 表示该页面需要登录认证
 *     - role: 表示该页面允许的角色类型
 */
const routes = [
  // ==================== 公共页面（无需登录） ====================

  {
    path: '/',
    name: 'SystemEntryPage',
    // 系统入口首页：展示轮播图、公告、角色选择
    component: () => import('../views/SystemEntryPage.vue')
  },
  {
    path: '/login',
    name: 'LoginPage',
    // 登录页：通用登录表单，通过 ?role=xxx 区分患者/医护登录
    component: () => import('../views/LoginPage.vue')
  },
  {
    path: '/register',
    name: 'RegisterPage',
    // 注册页：仅支持患者注册
    component: () => import('../views/RegisterPage.vue')
  },

  // ==================== 医生端页面 ====================
  // 所有医生端页面需要认证 + 角色为 doctor

  {
    path: '/doctor/treatment',
    name: 'DoctorTreatmentArrangementPage',
    // 医生诊疗安排页：管理当日预约、诊疗、住院与出院
    component: () => import('../views/doctor/DoctorTreatmentArrangementPage.vue'),
    meta: { requiresAuth: true, role: 'doctor' }
  },
  {
    path: '/doctor/prescriptions',
    name: 'DoctorPrescriptionManagementPage',
    // 医生处方管理页：开具和查看电子处方
    component: () => import('../views/doctor/DoctorPrescriptionManagementPage.vue'),
    meta: { requiresAuth: true, role: 'doctor' }
  },
  {
    path: '/doctor/drug-orders',
    name: 'DoctorMedicationOrderPage',
    // 医生药品订单页：查看和管理患者药品订单
    component: () => import('../views/doctor/DoctorMedicationOrderPage.vue'),
    meta: { requiresAuth: true, role: 'doctor' }
  },
  {
    path: '/doctor/profile',
    name: 'DoctorPersonalInfoPage',
    // 医生个人信息页：管理个人资料
    component: () => import('../views/doctor/DoctorPersonalInfoPage.vue'),
    meta: { requiresAuth: true, role: 'doctor' }
  },

  // ==================== 护士端页面 ====================
  // 所有护士端页面需要认证 + 角色为 nurse

  {
    path: '/nurse/check-ins',
    name: 'NurseCheckInQueuePage',
    // 护士报到排队页：管理患者报到和候诊队列
    component: () => import('../views/nurse/NurseCheckInQueuePage.vue'),
    meta: { requiresAuth: true, role: 'nurse' }
  },
  {
    path: '/nurse/drug-orders',
    name: 'NurseDrugOrderPage',
    // 护士药品订单页：查看患者药品订单
    component: () => import('../views/nurse/NurseDrugOrderPage.vue'),
    meta: { requiresAuth: true, role: 'nurse' }
  },
  {
    path: '/nurse/inpatients',
    name: 'NurseInpatientCarePage',
    // 护士住院护理页：查看和管理住院患者护理记录
    component: () => import('../views/nurse/NurseInpatientCarePage.vue'),
    meta: { requiresAuth: true, role: 'nurse' }
  },
  {
    path: '/nurse/profile',
    name: 'NursePersonalInfoPage',
    // 护士个人信息页：管理个人资料
    component: () => import('../views/nurse/NursePersonalInfoPage.vue'),
    meta: { requiresAuth: true, role: 'nurse' }
  },

  // ==================== 患者端页面 ====================
  // 所有患者端页面需要认证 + 角色为 patient

  {
    path: '/patient/appointments',
    name: 'PatientAppointmentManagementPage',
    // 患者预约管理页：在线预约医生挂号
    component: () => import('../views/patient/PatientAppointmentManagementPage.vue'),
    meta: { requiresAuth: true, role: 'patient' }
  },
  {
    path: '/patient/records',
    name: 'PatientMedicalRecordPage',
    // 患者医疗记录页：查看个人就诊历史和处方
    component: () => import('../views/patient/PatientMedicalRecordPage.vue'),
    meta: { requiresAuth: true, role: 'patient' }
  },
  {
    path: '/patient/drug-orders',
    name: 'PatientMedicationOrderPage',
    // 患者药品订单页：查询药品订单和用药记录
    component: () => import('../views/patient/PatientMedicationOrderPage.vue'),
    meta: { requiresAuth: true, role: 'patient' }
  },
  {
    path: '/patient/profile',
    name: 'PatientPersonalInfoPage',
    // 患者个人信息页：管理个人资料和联系方式
    component: () => import('../views/patient/PatientPersonalInfoPage.vue'),
    meta: { requiresAuth: true, role: 'patient' }
  },

  // ==================== 管理员端页面 ====================
  // 管理员页面需要认证 + 角色为 admin

  {
    path: '/admin/dashboard',
    name: 'AdminDashboardPage',
    // 管理员仪表盘页：系统数据概览和管理功能
    component: () => import('../views/admin/AdminDashboardPage.vue'),
    meta: { requiresAuth: true, role: 'admin' }
  }
]

/**
 * 创建路由实例
 *
 * createWebHistory() 使用 HTML5 History 模式（不是 hash 模式）
 * URL 格式如 /login 而不是 /#/login
 * 注意：生产环境需要服务器配置回退规则（所有路径指向 index.html）
 */
const router = createRouter({
  history: createWebHistory(),
  routes
})

/**
 * 全局前置路由守卫 (Global Before Each Guard)
 *
 * 在每次路由切换前执行，用于实现认证和授权检查
 *
 * 执行逻辑：
 * 1. 从 sessionStorage 中读取用户信息和角色
 *    sessionStorage 中存储的 user/role 由登录成功后 Pinia Store 写入
 * 2. 检查目标路由是否需要认证 (to.meta.requiresAuth)
 * 3. 如果需要认证但用户未登录，重定向到 /login
 * 4. 如果需要特定角色 (to.meta.role)，检查当前用户角色是否匹配
 *    不匹配则重定向到首页 /
 * 5. 以上检查均通过，放行路由
 *
 * @param {object} to   - 目标路由对象
 * @param {object} from - 当前路由对象
 * @param {function} next - 放行函数：next() 放行，next('/path') 重定向
 */
router.beforeEach((to, from, next) => {
  // 从 sessionStorage 读取持久化的用户信息和角色
  // sessionStorage 仅在当前浏览器标签页会话期间有效，关闭标签页后自动清除
  const user = JSON.parse(sessionStorage.getItem('user') || 'null')
  const role = sessionStorage.getItem('role')

  // 检查目标路由是否需要登录认证
  if (to.meta.requiresAuth) {
    // 用户未登录：重定向到登录页
    if (!user) return next('/login')
    // 用户已登录但角色不匹配：重定向到首页
    // 例如：患者试图访问 /doctor/* 页面会被拒绝
    if (to.meta.role && to.meta.role !== role) return next('/')
  }

  // 所有检查通过，放行路由
  next()
})

// 导出路由实例，供 main.js 注册使用
export default router
