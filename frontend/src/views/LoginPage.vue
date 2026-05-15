<template>
  <div class="login-page">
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

    <!-- ==================== Login Form ==================== -->
    <main class="login-body">
      <el-card class="login-card" shadow="hover">
        <template #header>
          <h2 class="login-title">{{ role === 'doctor' ? '医生登录' : '患者登录' }}</h2>
        </template>
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
          @keyup.enter="getLoginInfo"
        >
          <el-form-item label="账号" prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入账号（身份证号/工号）"
              :prefix-icon="User"
              clearable
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <!-- Error message display -->
          <div v-if="errorMsg" class="error-msg">
            <el-icon><WarningFilled /></el-icon>
            <span>{{ errorMsg }}</span>
          </div>

          <el-form-item>
            <el-button
              type="primary"
              :loading="loading"
              style="width: 100%"
              @click="getLoginInfo"
            >
              登 录
            </el-button>
          </el-form-item>
        </el-form>

        <div class="login-links">
          <el-button link @click="jumpRegisterPage">还没有账号？立即注册</el-button>
          <el-button link @click="jumpEntry">返回首页</el-button>
        </div>
      </el-card>
    </main>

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
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '../stores/user'
import { doctorLogin, patientLogin } from '../api/auth'
import { ElMessage } from 'element-plus'
import {
  Monitor, ArrowDown, User, Lock, WarningFilled
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const currentYear = new Date().getFullYear()

const formRef = ref(null)
const role = computed(() => route.query.role || 'patient')
const loading = ref(false)
const errorMsg = ref('')
const form = ref({
  username: '',
  password: ''
})

const validateUsername = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入账号'))
  } else {
    callback()
  }
}

const validatePassword = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入密码'))
  } else {
    callback()
  }
}

const rules = {
  username: [{ required: true, validator: validateUsername, trigger: 'blur' }],
  password: [{ required: true, validator: validatePassword, trigger: 'blur' }]
}

const getLoginInfo = async () => {
  errorMsg.value = ''
  const valid = await formRef.value?.validate().catch(() => false)
  if (valid === false) return

  loading.value = true
  try {
    const loginFn = role.value === 'doctor' ? doctorLogin : patientLogin
    const res = await loginFn({
      username: form.value.username,
      password: form.value.password,
      role: role.value
    })
    loading.value = false

    if (res.success) {
      userStore.setUser(res.payload.user, role.value)
      ElMessage.success('登录成功')
      const targetPath = role.value === 'doctor' ? '/doctor/treatment' : '/patient/appointments'
      router.push(targetPath)
    } else {
      errorMsg.value = res.message || '登录失败，请检查账号和密码'
    }
  } catch (_err) {
    loading.value = false
    errorMsg.value = '网络连接异常，请稍后重试'
  }
}

const jumpRegisterPage = () => {
  router.push({ path: '/register', query: { role: role.value } })
}

const jumpEntry = () => router.push('/')
</script>

<style scoped>
/* ========== Global ========== */
.login-page {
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

/* ========== Login Body ========== */
.login-body {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.login-card {
  width: 420px;
}
.login-title {
  text-align: center;
  margin: 0;
  font-size: 24px;
  color: #303133;
}
.error-msg {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #f56c6c;
  font-size: 13px;
  padding: 8px 12px;
  background: #fef0f0;
  border-radius: 4px;
  margin-bottom: 18px;
}
.login-links {
  display: flex;
  justify-content: space-between;
  padding: 0 4px;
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
  .footer-inner {
    flex-direction: column;
    gap: 24px;
  }
}
</style>
