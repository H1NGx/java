<template>
  <div class="register-page">
    <!-- ==================== Header ==================== -->
    <header class="site-header">
      <div class="header-inner">
        <div class="logo" @click="jumpEntry">
          <el-icon :size="28"><Monitor /></el-icon>
          <span class="logo-text">e-Health 电子医疗系统</span>
        </div>
        <nav class="main-nav">
          <span class="nav-item">首页</span>
          <span class="nav-item">医疗资讯</span>
          <el-dropdown trigger="hover">
            <span class="nav-item dropdown-trigger">
              帮助 <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item>患者帮助</el-dropdown-item>
                <el-dropdown-item>医生帮助</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </nav>
      </div>
    </header>

    <!-- ==================== Register Form ==================== -->
    <main class="register-body">
      <el-card class="register-card" shadow="hover">
        <template #header>
          <h2 class="register-title">{{ role === 'doctor' ? '医生注册' : '患者注册' }}</h2>
        </template>
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="default"
        >
          <el-row :gutter="20">
            <!-- 姓名 -->
            <el-col :span="12">
              <el-form-item label="姓名" prop="name">
                <el-input v-model="form.name" placeholder="请输入真实姓名" maxlength="20" clearable />
              </el-form-item>
            </el-col>
            <!-- 身份证号 -->
            <el-col :span="12">
              <el-form-item label="身份证号" prop="idCard">
                <el-input
                  v-model="form.idCard"
                  placeholder="请输入18位身份证号"
                  maxlength="18"
                  clearable
                />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <!-- 性别 -->
            <el-col :span="12">
              <el-form-item label="性别" prop="gender">
                <el-radio-group v-model="form.gender">
                  <el-radio value="男">男</el-radio>
                  <el-radio value="女">女</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <!-- 年龄 -->
            <el-col :span="12">
              <el-form-item label="年龄" prop="age">
                <el-input-number
                  v-model="form.age"
                  :min="1"
                  :max="150"
                  :controls="true"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <!-- 联系方式 -->
            <el-col :span="12">
              <el-form-item label="联系方式" prop="contact">
                <el-input v-model="form.contact" placeholder="请输入手机号码" maxlength="11" clearable />
              </el-form-item>
            </el-col>
            <!-- 科室 (仅医生) -->
            <el-col v-if="role === 'doctor'" :span="12">
              <el-form-item label="所属科室" prop="departmentId">
                <el-select
                  v-model="form.departmentId"
                  placeholder="请选择所属科室"
                  style="width: 100%"
                  clearable
                >
                  <el-option
                    v-for="d in departments"
                    :key="d.departmentId"
                    :label="d.name"
                    :value="d.departmentId"
                  />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <!-- 密码 -->
            <el-col :span="12">
              <el-form-item label="密码" prop="password">
                <el-input
                  v-model="form.password"
                  type="password"
                  placeholder="请输入密码（至少6位）"
                  show-password
                  clearable
                />
              </el-form-item>
            </el-col>
            <!-- 确认密码 -->
            <el-col :span="12">
              <el-form-item label="确认密码" prop="confirmPassword">
                <el-input
                  v-model="form.confirmPassword"
                  type="password"
                  placeholder="请再次输入密码"
                  show-password
                  clearable
                />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item style="margin-top: 10px;">
            <el-button
              type="primary"
              :loading="loading"
              style="width: 100%"
              size="large"
              @click="submitRegister"
            >
              注 册
            </el-button>
          </el-form-item>
        </el-form>

        <div class="register-links">
          <el-button link @click="jumpLogin">已有账号？去登录</el-button>
          <el-button link @click="jumpEntry">返回首页</el-button>
        </div>
      </el-card>
    </main>

    <!-- ==================== Success Modal ==================== -->
    <el-dialog v-model="showSuccessDialog" title="注册成功" width="420px" center :close-on-click-modal="false">
      <div class="success-body">
        <el-icon :size="56" color="#67C23A"><SuccessFilled /></el-icon>
        <p class="success-msg">{{ successMessage }}</p>
      </div>
      <template #footer>
        <el-button type="primary" size="large" style="width: 100%" @click="goToLogin">
          前往登录
        </el-button>
      </template>
    </el-dialog>

    <!-- ==================== Footer ==================== -->
    <footer class="site-footer">
      <div class="footer-inner">
        <div class="footer-col">
          <h4>关于我们</h4>
          <p>e-Health 电子医疗系统致力于为患者和医生提供高效、安全、便捷的在线医疗服务，推动医疗信息化建设。</p>
        </div>
        <div class="footer-col">
          <h4>快速链接</h4>
          <ul>
            <li><a href="#">首页</a></li>
            <li><a href="#">医疗资讯</a></li>
            <li><a href="#">帮助中心</a></li>
            <li><a href="#">隐私政策</a></li>
          </ul>
        </div>
        <div class="footer-col">
          <h4>联系方式</h4>
          <ul>
            <li>电话：400-123-4567</li>
            <li>邮箱：support@e-health.com</li>
            <li>地址：北京市海淀区中关村科技园区</li>
          </ul>
        </div>
        <div class="footer-col">
          <h4>关注我们</h4>
          <p>微信服务号：e-Health-EMR</p>
          <p>新浪微博：@e-Health电子医疗</p>
        </div>
      </div>
      <div class="footer-bottom">
        <p>&copy; {{ currentYear }} e-Health 电子医疗系统 版权所有 | 京ICP备xxxxxxxx号</p>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { patientRegister, doctorRegister, getDepartments } from '../api/auth'
import { ElMessage } from 'element-plus'
import {
  Monitor, ArrowDown, SuccessFilled
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const currentYear = new Date().getFullYear()

const formRef = ref(null)
const role = computed(() => route.query.role || 'patient')
const loading = ref(false)
const departments = ref([])
const showSuccessDialog = ref(false)
const successMessage = ref('')

const form = ref({
  name: '',
  idCard: '',
  gender: '男',
  age: 25,
  contact: '',
  departmentId: null,
  password: '',
  confirmPassword: ''
})

// ====== Validation Rules ======
const validateIdCard = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入身份证号'))
  } else if (!/^\d{18}$/.test(value)) {
    callback(new Error('身份证号必须为18位数字'))
  } else {
    callback()
  }
}

const validatePassword = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入密码'))
  } else if (value.length < 6) {
    callback(new Error('密码长度至少6位'))
  } else {
    callback()
  }
}

const validateConfirmPassword = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.value.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const validateContact = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入联系方式'))
  } else {
    callback()
  }
}

const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  idCard: [{ required: true, validator: validateIdCard, trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  age: [{ required: true, message: '请输入年龄', trigger: 'blur' }],
  contact: [{ required: true, validator: validateContact, trigger: 'blur' }],
  password: [{ required: true, validator: validatePassword, trigger: 'blur' }],
  confirmPassword: [{ required: true, validator: validateConfirmPassword, trigger: 'blur' }],
  departmentId: [{ required: true, message: '请选择所属科室', trigger: 'change' }]
}

// ====== Lifecycle ======
onMounted(async () => {
  if (role.value === 'doctor') {
    try {
      const res = await getDepartments()
      if (Array.isArray(res)) {
        departments.value = res
      }
    } catch (_err) {
      // departments remain empty
    }
  }
})

// ====== Submit ======
const submitRegister = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (valid === false) return

  loading.value = true
  try {
    const dto = { ...form.value, role: role.value }
    const registerFn = role.value === 'doctor' ? doctorRegister : patientRegister
    const res = await registerFn(dto)
    loading.value = false

    if (res.success) {
      successMessage.value = res.message || '注册成功，请前往登录页面登录系统。'
      showSuccessDialog.value = true
    } else {
      ElMessage.error(res.message || '注册失败，请检查填写信息')
    }
  } catch (_err) {
    loading.value = false
    ElMessage.error('网络连接异常，请稍后重试')
  }
}

// ====== Navigation ======
const goToLogin = () => {
  showSuccessDialog.value = false
  router.push({ path: '/login', query: { role: role.value } })
}

const jumpLogin = () => {
  router.push({ path: '/login', query: { role: role.value } })
}

const jumpEntry = () => router.push('/')
</script>

<style scoped>
/* ========== Global ========== */
.register-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif;
  color: #333;
  background: #f5f7fa;
}

/* ========== Header ========== */
.site-header {
  background: #fff;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  position: sticky;
  top: 0;
  z-index: 100;
}
.header-inner {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  height: 64px;
}
.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  color: #409EFF;
}
.logo-text {
  font-size: 20px;
  font-weight: 700;
  color: #303133;
}
.main-nav {
  display: flex;
  align-items: center;
  gap: 32px;
}
.nav-item {
  font-size: 15px;
  color: #606266;
  cursor: pointer;
  transition: color 0.2s;
  display: flex;
  align-items: center;
  gap: 4px;
}
.nav-item:hover {
  color: #409EFF;
}
.dropdown-trigger {
  display: flex;
  align-items: center;
  gap: 4px;
}

/* ========== Register Body ========== */
.register-body {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.register-card {
  width: 640px;
}
.register-title {
  text-align: center;
  margin: 0;
  font-size: 24px;
  color: #303133;
}
.register-links {
  display: flex;
  justify-content: space-between;
  padding: 0 4px;
}

/* ========== Success Dialog ========== */
.success-body {
  text-align: center;
  padding: 20px 0 10px;
}
.success-msg {
  margin-top: 16px;
  font-size: 16px;
  color: #303133;
  line-height: 1.6;
}

/* ========== Footer ========== */
.site-footer {
  background: #2c3e50;
  color: #b0bec5;
}
.footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  gap: 40px;
  padding: 48px 24px 32px;
}
.footer-col {
  flex: 1;
  min-width: 200px;
}
.footer-col h4 {
  color: #fff;
  font-size: 16px;
  margin-bottom: 16px;
}
.footer-col p {
  font-size: 13px;
  line-height: 1.8;
}
.footer-col ul {
  list-style: none;
  padding: 0;
}
.footer-col ul li {
  font-size: 13px;
  line-height: 2;
}
.footer-col ul li a {
  color: #b0bec5;
  text-decoration: none;
}
.footer-col ul li a:hover {
  color: #409EFF;
}
.footer-bottom {
  border-top: 1px solid rgba(255,255,255,0.1);
  text-align: center;
  padding: 16px 24px;
  font-size: 12px;
  color: #78909c;
}

@media (max-width: 768px) {
  .register-card {
    width: 100%;
    max-width: 400px;
  }
  .footer-inner {
    flex-direction: column;
    gap: 24px;
  }
}
</style>
