<template>
  <div class="legacy-public-page">
    <header class="legacy-header">
      <div class="legacy-header-container">
        <div class="legacy-logo" @click="jumpEntry">
          <img src="/legacy/img/医疗.png" alt="医疗图标">
          <span>电子医疗系统</span>
        </div>
        <nav class="legacy-nav">
          <span class="legacy-nav-item is-active" @click="jumpEntry">首页</span>
          <a class="legacy-nav-item" href="http://chinamedicalnewss.cn/" target="_blank">医疗资讯</a>
          <span class="legacy-nav-item legacy-help">
            帮助
            <span class="legacy-help-menu">
              <button type="button" @click="openHelp('patient')">患者帮助</button>
              <button type="button" @click="openHelp('doctor')">医生帮助</button>
            </span>
          </span>
        </nav>
      </div>
    </header>

    <main class="legacy-auth-main" :class="role">
      <section class="legacy-auth-card">
        <div class="legacy-auth-head">
          <img :src="roleMeta.icon" alt="登录图标">
          <h2>{{ roleMeta.title }}</h2>
          <p>欢迎回来，请登录您的账户</p>
        </div>

        <div v-if="errorMsg" class="legacy-auth-alert">
          <span>{{ errorMsg }}</span>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          class="legacy-auth-form"
          label-position="top"
          @keyup.enter="getLoginInfo"
        >
          <el-form-item label="账号" prop="username">
            <el-input v-model="form.username" :placeholder="accountPlaceholder" clearable />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入您的密码" show-password />
          </el-form-item>
          <el-form-item>
            <el-button class="legacy-auth-submit" :loading="loading" @click="getLoginInfo">
              登 录
            </el-button>
          </el-form-item>
        </el-form>

        <div class="legacy-auth-links">
          <button v-if="role === 'patient'" class="legacy-auth-link" type="button" @click="jumpRegisterPage">
            还没有账号？立即注册
          </button>
          <button class="legacy-auth-link" type="button" @click="jumpEntry">
            返回首页
          </button>
        </div>
      </section>
    </main>

    <footer class="legacy-footer">
      <div class="legacy-footer-container">
        <section>
          <h4>关于我们</h4>
          <p>电子医疗系统致力于提供专业、便捷的线上医疗服务，让您足不出户就能享受优质医疗资源。</p>
        </section>
        <section>
          <h4>快速链接</h4>
          <ul>
            <li><a href="/">回到首页</a></li>
            <li><a href="/patient/appointments">预约挂号</a></li>
            <li><a href="/patient/records">医疗记录</a></li>
            <li><a href="/patient/profile">个人信息</a></li>
            <li><a href="/patient/drug-orders">药品查询</a></li>
          </ul>
        </section>
        <section>
          <h4>联系方式</h4>
          <p>客服电话: 133-9313-0618</p>
          <p>邮箱: 2782815590@qq.com</p>
          <p>地址: 南昌市青山湖区南京东路235号</p>
        </section>
        <section>
          <h4>关注我们</h4>
          <div class="legacy-social">
            <span>微信</span>
            <span>Facebook</span>
            <span>LinkedIn</span>
          </div>
        </section>
      </div>
      <div class="legacy-footer-bottom">
        &copy; {{ currentYear }} 电子医疗系统 版权所有 | 隐私政策 | 服务条款
      </div>
    </footer>

    <el-dialog
      v-model="helpVisible"
      :title="helpType === 'patient' ? '患者使用帮助' : '医生使用帮助'"
      width="600px"
      class="legacy-help-modal"
    >
      <template v-if="helpType === 'patient'">
        <h4>主要功能</h4>
        <ul>
          <li>预约管理 - 在线预约医生门诊时间</li>
          <li>医疗记录 - 查看个人就诊历史和处方信息</li>
          <li>药品管理 - 查询药品订单和用药记录</li>
          <li>个人信息 - 管理个人资料和联系方式</li>
        </ul>
        <div class="legacy-help-contact">
          <h4>患者专属客服</h4>
          <p>电话: 133-9313-0618 (9:00-18:00)</p>
          <p>邮箱: 2782815590@qq.com</p>
        </div>
      </template>
      <template v-else>
        <h4>工作台功能</h4>
        <ul>
          <li>医疗安排 - 管理当日预约、诊疗、住院与出院</li>
          <li>医疗管理 - 查看处方、药品订单和住院护理记录</li>
          <li>药品订单 - 查看药品订单详情</li>
          <li>个人信息 - 管理个人资料和联系方式</li>
        </ul>
        <div class="legacy-help-contact">
          <h4>技术支持</h4>
          <p>技术热线: 182-9685-8430</p>
          <p>医生支持邮箱: 3442313759@qq.com</p>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '../stores/user'
import { patientLogin, staffLogin } from '../api/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const currentYear = new Date().getFullYear()

const formRef = ref(null)
const role = computed(() => {
  const queryRole = route.query.role
  return ['doctor', 'admin', 'staff', 'nurse'].includes(queryRole) ? 'staff' : 'patient'
})
const roleMeta = computed(() => {
  const metas = {
    patient: { title: '患者登录', icon: '/legacy/img/患者管理.png', home: '/patient/appointments' },
    staff: { title: '医护登录', icon: '/legacy/img/医生.png', home: '/doctor/treatment' }
  }
  return metas[role.value]
})
const homeByRole = {
  patient: '/patient/appointments',
  doctor: '/doctor/treatment',
  nurse: '/nurse/check-ins',
  admin: '/admin/dashboard'
}
const accountPlaceholder = computed(() => role.value === 'staff'
  ? '管理员输入admin，医生输入dc000001，护士输入nur000001'
  : '请输入p000001格式患者账号'
)
const loading = ref(false)
const errorMsg = ref('')
const helpVisible = ref(false)
const helpType = ref('patient')
const form = ref({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const getLoginInfo = async () => {
  errorMsg.value = ''
  const valid = await formRef.value?.validate().catch(() => false)
  if (valid === false) return

  loading.value = true
  try {
    const loginFn = role.value === 'staff' ? staffLogin : patientLogin
    const res = await loginFn({
      username: form.value.username,
      password: form.value.password,
      role: role.value
    })

    if (res.success) {
      const actualRole = res.payload.role || role.value
      userStore.setUser(res.payload.user, actualRole)
      ElMessage.success('登录成功')
      router.push(homeByRole[actualRole] || roleMeta.value.home)
    } else {
      errorMsg.value = res.message || '账号或密码错误！'
    }
  } catch (_err) {
    errorMsg.value = '网络连接异常，请稍后重试'
  } finally {
    loading.value = false
  }
}

const jumpRegisterPage = () => {
  router.push({ path: '/register', query: { role: role.value } })
}

const jumpEntry = () => router.push('/')

const openHelp = (type) => {
  helpType.value = type
  helpVisible.value = true
}
</script>
