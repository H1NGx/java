import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'SystemEntryPage',
    component: () => import('../views/SystemEntryPage.vue')
  },
  {
    path: '/login',
    name: 'LoginPage',
    component: () => import('../views/LoginPage.vue')
  },
  {
    path: '/register',
    name: 'RegisterPage',
    component: () => import('../views/RegisterPage.vue')
  },
  // 医生端
  {
    path: '/doctor/treatment',
    name: 'DoctorTreatmentArrangementPage',
    component: () => import('../views/doctor/DoctorTreatmentArrangementPage.vue'),
    meta: { requiresAuth: true, role: 'doctor' }
  },
  {
    path: '/doctor/prescriptions',
    name: 'DoctorPrescriptionManagementPage',
    component: () => import('../views/doctor/DoctorPrescriptionManagementPage.vue'),
    meta: { requiresAuth: true, role: 'doctor' }
  },
  {
    path: '/doctor/drug-orders',
    name: 'DoctorMedicationOrderPage',
    component: () => import('../views/doctor/DoctorMedicationOrderPage.vue'),
    meta: { requiresAuth: true, role: 'doctor' }
  },
  {
    path: '/doctor/profile',
    name: 'DoctorPersonalInfoPage',
    component: () => import('../views/doctor/DoctorPersonalInfoPage.vue'),
    meta: { requiresAuth: true, role: 'doctor' }
  },
  // 护士端
  {
    path: '/nurse/check-ins',
    name: 'NurseCheckInQueuePage',
    component: () => import('../views/nurse/NurseCheckInQueuePage.vue'),
    meta: { requiresAuth: true, role: 'nurse' }
  },
  {
    path: '/nurse/drug-orders',
    name: 'NurseDrugOrderPage',
    component: () => import('../views/nurse/NurseDrugOrderPage.vue'),
    meta: { requiresAuth: true, role: 'nurse' }
  },
  {
    path: '/nurse/inpatients',
    name: 'NurseInpatientCarePage',
    component: () => import('../views/nurse/NurseInpatientCarePage.vue'),
    meta: { requiresAuth: true, role: 'nurse' }
  },
  {
    path: '/nurse/profile',
    name: 'NursePersonalInfoPage',
    component: () => import('../views/nurse/NursePersonalInfoPage.vue'),
    meta: { requiresAuth: true, role: 'nurse' }
  },
  // 患者端
  {
    path: '/patient/appointments',
    name: 'PatientAppointmentManagementPage',
    component: () => import('../views/patient/PatientAppointmentManagementPage.vue'),
    meta: { requiresAuth: true, role: 'patient' }
  },
  {
    path: '/patient/records',
    name: 'PatientMedicalRecordPage',
    component: () => import('../views/patient/PatientMedicalRecordPage.vue'),
    meta: { requiresAuth: true, role: 'patient' }
  },
  {
    path: '/patient/drug-orders',
    name: 'PatientMedicationOrderPage',
    component: () => import('../views/patient/PatientMedicationOrderPage.vue'),
    meta: { requiresAuth: true, role: 'patient' }
  },
  {
    path: '/patient/profile',
    name: 'PatientPersonalInfoPage',
    component: () => import('../views/patient/PatientPersonalInfoPage.vue'),
    meta: { requiresAuth: true, role: 'patient' }
  },
  // 管理员端
  {
    path: '/admin/dashboard',
    name: 'AdminDashboardPage',
    component: () => import('../views/admin/AdminDashboardPage.vue'),
    meta: { requiresAuth: true, role: 'admin' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const user = JSON.parse(sessionStorage.getItem('user') || 'null')
  const role = sessionStorage.getItem('role')
  if (to.meta.requiresAuth) {
    if (!user) return next('/login')
    if (to.meta.role && to.meta.role !== role) return next('/')
  }
  next()
})

export default router
