<!--
  电子医疗系统 - 登录页面 (Login Page)
  通用登录页，通过 URL 查询参数 role 区分患者登录和医护登录。
  支持的角色：
  - patient（患者）：通过表单登录后跳转到 /patient/appointments
  - staff（医生/护士/管理员）：通过表单登录后根据实际角色跳转
    医生 → /doctor/treatment
    护士 → /nurse/check-ins
    管理员 → /admin/dashboard

  数据流：
  用户输入 → 表单验证 → 调用对应登录 API → Pinia Store 存储用户信息 → 路由跳转

  表单包含：
  - 账号输入框（placeholder 根据角色动态变化）
  - 密码输入框（支持显示/隐藏切换）
  - 登录按钮（带加载状态）
  - 错误提示区域
-->
<template>
  <div class="legacy-public-page">
    <!--
      ==================== 顶部导航栏 ====================
      与系统入口页相同的头部结构：Logo + 导航菜单 + 帮助
    -->
    <header class="legacy-header">
      <div class="legacy-header-container">
        <!-- Logo：点击回到首页 -->
        <div class="legacy-logo" @click="jumpEntry">
          <img src="/legacy/img/医疗.png" alt="医疗图标">
          <span>电子医疗系统</span>
        </div>
        <!-- 导航菜单 -->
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

    <!--
      ==================== 登录表单主区域 ====================
      使用动态 class :class="role" 来应用角色相关样式（patient / staff 不同配色）
    -->
    <main class="legacy-auth-main" :class="role">
      <!-- 登录卡片 -->
      <section class="legacy-auth-card">
        <!-- 卡片头部：根据角色动态显示图标、标题和欢迎语 -->
        <div class="legacy-auth-head">
          <img :src="roleMeta.icon" alt="登录图标">
          <h2>{{ roleMeta.title }}</h2>
          <p>欢迎回来，请登录您的账户</p>
        </div>

        <!-- 错误提示区域：当 errorMsg 不为空时显示 -->
        <div v-if="errorMsg" class="legacy-auth-alert">
          <span>{{ errorMsg }}</span>
        </div>

        <!--
          Element Plus 表单组件
          el-form 绑定 formRef（表单引用，用于表单验证）
          :model 绑定 form 数据对象
          :rules 绑定表单验证规则
          label-position="top" 使标签在输入框上方
          @keyup.enter 支持回车键提交登录
        -->
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          class="legacy-auth-form"
          label-position="top"
          @keyup.enter="getLoginInfo"
        >
          <!-- 账号输入框：placeholder 根据角色动态变化（引导用户按格式输入） -->
          <el-form-item label="账号" prop="username">
            <el-input v-model="form.username" :placeholder="accountPlaceholder" clearable />
          </el-form-item>
          <!-- 密码输入框：支持显示/隐藏密码切换（show-password） -->
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入您的密码" show-password />
          </el-form-item>
          <!-- 登录提交按钮：绑定加载状态，点击时调用 getLoginInfo -->
          <el-form-item>
            <el-button class="legacy-auth-submit" :loading="loading" @click="getLoginInfo">
              登 录
            </el-button>
          </el-form-item>
        </el-form>

        <!-- 底部链接区域：患者登录时显示"立即注册"按钮，始终显示"返回首页" -->
        <div class="legacy-auth-links">
          <!-- 仅在患者角色时显示注册入口 -->
          <button v-if="role === 'patient'" class="legacy-auth-link" type="button" @click="jumpRegisterPage">
            还没有账号？立即注册
          </button>
          <!-- 返回首页按钮 -->
          <button class="legacy-auth-link" type="button" @click="jumpEntry">
            返回首页
          </button>
        </div>
      </section>
    </main>

    <!-- ==================== 页脚区域 ==================== -->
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

    <!-- ==================== 帮助弹窗 ==================== -->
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
/**
 * 登录页脚本逻辑
 *
 * 核心流程：
 * 1. 从 URL 查询参数中读取 role，判断是患者登录还是医护登录
 * 2. 根据 role 动态计算页面元信息（标题、图标、首页路径）
 * 3. 用户填写表单 → 前端验证 → 调用对应登录 API
 * 4. 成功后存储用户信息到 Pinia Store → 跳转到角色对应的首页
 * 5. 失败时显示错误提示信息
 */

import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '../stores/user'
import { patientLogin, staffLogin } from '../api/auth'
import { ElMessage } from 'element-plus'

// 获取路由实例和当前路由信息
const router = useRouter()
const route = useRoute()

// 获取 Pinia 用户 Store 实例，用于存储登录后的用户信息
const userStore = useUserStore()

// 动态获取当前年份，用于页脚版权声明
const currentYear = new Date().getFullYear()

// 表单引用，用于调用 Element Plus 表单的 validate 方法
const formRef = ref(null)

/**
 * 计算属性：当前登录角色
 * 从 URL 查询参数 ?role=xxx 中读取角色
 * 若 role 参数为 doctor / admin / staff / nurse 则视为 staff（医护端）
 * 其他情况默认为 patient（患者端）
 */
const role = computed(() => {
  const queryRole = route.query.role
  return ['doctor', 'admin', 'staff', 'nurse'].includes(queryRole) ? 'staff' : 'patient'
})

/**
 * 计算属性：角色元信息
 * 根据当前 role 返回对应的页面标题、图标路径和登录后首页路径
 * patient（患者端）：标题"患者登录"，图标为患者管理图标，首页为预约管理
 * staff（医护端）：标题"医护登录"，图标为医生图标，首页为诊疗安排
 */
const roleMeta = computed(() => {
  const metas = {
    patient: { title: '患者登录', icon: '/legacy/img/患者管理.png', home: '/patient/appointments' },
    staff: { title: '医护登录', icon: '/legacy/img/医生.png', home: '/doctor/treatment' }
  }
  return metas[role.value]
})

/**
 * 角色对应首页路径映射表
 * 登录成功后根据后端返回的实际角色跳转到对应首页
 */
const homeByRole = {
  patient: '/patient/appointments',   // 患者 → 预约管理
  doctor: '/doctor/treatment',        // 医生 → 诊疗安排
  nurse: '/nurse/check-ins',          // 护士 → 报到队列
  admin: '/admin/dashboard'           // 管理员 → 管理仪表盘
}

/**
 * 计算属性：账号输入框的 placeholder 提示文字
 * staff（医护端）：提示输入格式为 admin / dc000001 / nur000001
 * patient（患者端）：提示输入格式为 p000001
 */
const accountPlaceholder = computed(() => role.value === 'staff'
  ? '管理员输入admin，医生输入dc000001，护士输入nur000001'
  : '请输入p000001格式患者账号'
)

// 登录按钮的加载状态，防止重复提交
const loading = ref(false)

// 登录错误提示信息，非空时在表单上方显示错误提示框
const errorMsg = ref('')

// 帮助弹窗的显示/隐藏状态
const helpVisible = ref(false)

// 帮助弹窗的类型
const helpType = ref('patient')

// 表单数据模型：绑定到账号和密码输入框
const form = ref({
  username: '',
  password: ''
})

/**
 * 表单验证规则
 * username：必填，失焦时触发验证
 * password：必填，失焦时触发验证
 */
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

/**
 * 获取登录信息并提交登录
 *
 * 执行流程：
 * 1. 清空之前的错误信息
 * 2. 调用 Element Plus 表单的 validate() 进行前端验证
 * 3. 验证通过后根据角色选择 patientLogin 或 staffLogin API
 * 4. 将账号、密码、角色发送到后端
 * 5. 成功后：将用户信息和角色存入 Pinia Store，显示成功提示，跳转首页
 * 6. 失败后：显示后端返回的错误消息
 * 7. 网络异常时：显示"网络连接异常"提示
 * 8. finally 中关闭 loading 状态
 */
const getLoginInfo = async () => {
  errorMsg.value = ''
  // 前端表单验证，验证失败返回 false
  const valid = await formRef.value?.validate().catch(() => false)
  if (valid === false) return

  loading.value = true
  try {
    // 根据角色选择对应的登录 API 函数
    const loginFn = role.value === 'staff' ? staffLogin : patientLogin
    const res = await loginFn({
      username: form.value.username,
      password: form.value.password,
      role: role.value
    })

    if (res.success) {
      // 使用后端返回的实际角色（可能比前端推断的更精确）
      const actualRole = res.payload.role || role.value
      // 将用户信息存储到 Pinia Store（同时写入 sessionStorage 持久化）
      userStore.setUser(res.payload.user, actualRole)
      // 显示成功消息提示
      ElMessage.success('登录成功')
      // 根据实际角色跳转到对应的首页
      router.push(homeByRole[actualRole] || roleMeta.value.home)
    } else {
      // 显示后端返回的错误信息（如账号或密码错误）
      errorMsg.value = res.message || '账号或密码错误！'
    }
  } catch (_err) {
    // 网络异常或其他未预期的错误
    errorMsg.value = '网络连接异常，请稍后重试'
  } finally {
    loading.value = false
  }
}

/**
 * 跳转注册页面
 * 仅在患者角色时可用，携带当前角色参数以便注册页识别
 */
const jumpRegisterPage = () => {
  router.push({ path: '/register', query: { role: role.value } })
}

/**
 * 跳转首页（系统入口页面）
 */
const jumpEntry = () => router.push('/')

/**
 * 打开帮助弹窗
 * @param {string} type - 'patient' 或 'doctor'
 */
const openHelp = (type) => {
  helpType.value = type
  helpVisible.value = true
}
</script>
