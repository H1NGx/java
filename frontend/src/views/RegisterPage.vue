<!--
  电子医疗系统 - 患者注册页面 (Patient Registration Page)
  新用户通过此页面填写个人信息创建患者账户。

  表单包含字段：
  - 姓名（必填，最多20字）
  - 身份证号（必填，18位数字，含自定义校验）
  - 性别（必选，男/女单选）
  - 年龄（必填，数字输入 1-150）
  - 联系方式（必填，手机号码）
  - 密码（必填，至少6位，含自定义校验）
  - 确认密码（必填，需与密码一致，含自定义校验）

  数据流：
  用户填写表单 → 前端验证（包括自定义校验规则）→ 调用 patientRegister API
  → 成功后弹出注册成功弹窗 → 用户点击"前往登录"跳转登录页
  → 失败时通过 ElMessage 显示错误信息

  注意：本系统目前仅开放患者注册，医护人员账号由管理员后台创建。
-->
<template>
  <div class="legacy-public-page">
    <!--
      ==================== 顶部导航栏 ====================
      与其他公共页面保持一致的头部结构
    -->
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

    <!--
      ==================== 注册表单主区域 ====================
    -->
    <main class="legacy-auth-main" :class="role">
      <!-- 注册卡片：比登录卡片更宽（register 类扩展样式） -->
      <section class="legacy-auth-card register">
        <!-- 卡片头部：注册图标、标题"患者注册"、提示语 -->
        <div class="legacy-auth-head">
          <img src="/legacy/img/患者管理.png" alt="注册图标">
          <h2>患者注册</h2>
          <p>请填写真实信息创建账户</p>
        </div>

        <!--
          Element Plus 表单组件
          使用 el-row / el-col 实现响应式两栏布局
          :gutter="20" 设置列间距 20px
        -->
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <!-- 第一行：姓名（左） + 身份证号（右） -->
          <el-row :gutter="20">
            <el-col :xs="24" :sm="12">
              <el-form-item label="姓名" prop="name">
                <el-input v-model="form.name" placeholder="请输入真实姓名" maxlength="20" clearable />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="身份证号" prop="idCard">
                <el-input v-model="form.idCard" placeholder="请输入18位身份证号" maxlength="18" clearable />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第二行：性别（左） + 年龄（右） -->
          <el-row :gutter="20">
            <el-col :xs="24" :sm="12">
              <el-form-item label="性别" prop="gender">
                <!-- Element Plus 单选组：男/女 -->
                <el-radio-group v-model="form.gender">
                  <el-radio label="男">男</el-radio>
                  <el-radio label="女">女</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="年龄" prop="age">
                <!-- Element Plus 数字输入器：范围 1-150，宽度撑满 -->
                <el-input-number v-model="form.age" :min="1" :max="150" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第三行：联系方式 -->
          <el-row :gutter="20">
            <el-col :xs="24" :sm="12">
              <el-form-item label="联系方式" prop="contact">
                <el-input v-model="form.contact" placeholder="请输入手机号码" maxlength="11" clearable />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第四行：密码（左） + 确认密码（右） -->
          <el-row :gutter="20">
            <el-col :xs="24" :sm="12">
              <el-form-item label="密码" prop="password">
                <el-input v-model="form.password" type="password" placeholder="请输入密码" show-password clearable />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="确认密码" prop="confirmPassword">
                <el-input v-model="form.confirmPassword" type="password" placeholder="请再次输入密码" show-password clearable />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 注册提交按钮 -->
          <el-form-item>
            <el-button class="legacy-auth-submit" :loading="loading" @click="submitRegister">
              注 册
            </el-button>
          </el-form-item>
        </el-form>

        <!-- 底部链接区域 -->
        <div class="legacy-auth-links">
          <!-- 跳转登录页 -->
          <button class="legacy-auth-link" type="button" @click="jumpLogin">已有账号？去登录</button>
          <!-- 返回首页 -->
          <button class="legacy-auth-link" type="button" @click="jumpEntry">返回首页</button>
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

    <!--
      ==================== 注册成功弹窗 ====================
      注册成功后显示，展示系统自动生成的账号信息，
      用户点击"前往登录"跳转到登录页面
    -->
    <el-dialog v-model="showSuccessDialog" title="注册成功" width="420px" center :close-on-click-modal="false">
      <div class="register-success">
        <!-- 成功提示消息：内容由后端返回，通常包含生成的账号和初始密码 -->
        <p>{{ successMessage }}</p>
      </div>
      <!-- 弹窗底部：全宽"前往登录"按钮 -->
      <template #footer>
        <el-button type="primary" style="width: 100%" @click="goToLogin">前往登录</el-button>
      </template>
    </el-dialog>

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
 * 注册页脚本逻辑
 *
 * 核心流程：
 * 1. 初始化表单数据模型（含默认值：性别默认为"男"，年龄默认为25）
 * 2. 定义自定义校验规则（身份证号格式、密码长度、确认密码一致性）
 * 3. 用户填写表单 → 前端逐字段验证 → 调用 patientRegister API
 * 4. 成功后弹出成功弹窗，展示后端返回的账号信息
 * 5. 用户点击"前往登录"关闭弹窗并跳转到登录页
 * 6. 失败时通过 ElMessage.error 弹出错误提示
 */

import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { patientRegister } from '../api/auth'
import { ElMessage } from 'element-plus'

// 获取路由实例和当前路由信息
const router = useRouter()
const route = useRoute()

// 动态获取当前年份，用于页脚版权声明
const currentYear = new Date().getFullYear()

// 表单引用，用于调用 Element Plus 表单的 validate 方法
const formRef = ref(null)

// 当前角色：注册页固定为 'patient'（医护人员账号由管理员后台创建）
const role = computed(() => 'patient')

// 注册按钮的加载状态
const loading = ref(false)

// 注册成功弹窗的显示状态
const showSuccessDialog = ref(false)

// 注册成功弹窗中显示的消息内容（由后端返回）
const successMessage = ref('')

// 帮助弹窗的显示/隐藏状态
const helpVisible = ref(false)

// 帮助弹窗的类型
const helpType = ref('patient')

/**
 * 表单数据模型
 * 包含患者注册所需的全部字段
 * 默认值：性别"男"，年龄25
 */
const form = ref({
  name: '',             // 真实姓名
  idCard: '',           // 18位身份证号
  gender: '男',         // 性别，默认"男"
  age: 25,              // 年龄，默认25
  contact: '',          // 联系方式（手机号码）
  password: '',         // 登录密码
  confirmPassword: ''   // 确认密码（需与 password 一致）
})

/**
 * 身份证号自定义验证函数
 * 规则：必填 + 必须为恰好18位数字
 *
 * @param {object} _rule - Element Plus 传入的验证规则对象（未使用）
 * @param {string} value - 当前输入框的值
 * @param {function} callback - 验证完成后调用的回调
 *   - callback() 无参调用表示验证通过
 *   - callback(new Error('...')) 传入错误对象表示验证失败
 */
const validateIdCard = (_rule, value, callback) => {
  if (!value) callback(new Error('请输入身份证号'))
  else if (!/^\d{18}$/.test(value)) callback(new Error('身份证号必须为18位数字'))
  else callback()
}

/**
 * 密码自定义验证函数
 * 规则：必填 + 至少6位字符
 */
const validatePassword = (_rule, value, callback) => {
  if (!value) callback(new Error('请输入密码'))
  else if (value.length < 6) callback(new Error('密码长度至少6位'))
  else callback()
}

/**
 * 确认密码自定义验证函数
 * 规则：必填 + 必须与 password 字段的值一致
 */
const validateConfirmPassword = (_rule, value, callback) => {
  if (!value) callback(new Error('请再次输入密码'))
  else if (value !== form.value.password) callback(new Error('两次输入的密码不一致'))
  else callback()
}

/**
 * 表单验证规则对象
 * 每个字段对应一组验证规则，支持多个规则串联
 * trigger 指定触发验证的时机：blur（失焦）/ change（值变化）
 */
const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  idCard: [{ required: true, validator: validateIdCard, trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  age: [{ required: true, message: '请输入年龄', trigger: 'blur' }],
  contact: [{ required: true, message: '请输入联系方式', trigger: 'blur' }],
  password: [{ required: true, validator: validatePassword, trigger: 'blur' }],
  confirmPassword: [{ required: true, validator: validateConfirmPassword, trigger: 'blur' }]
}

/**
 * 提交注册
 *
 * 执行流程：
 * 1. 调用表单 validate() 进行前端全字段验证
 * 2. 验证通过后将表单数据（含角色标识）发送给 patientRegister API
 * 3. 成功后：保存后端返回的成功消息，显示注册成功弹窗
 * 4. 失败后：通过 ElMessage.error 显示错误信息
 * 5. 网络异常：显示"网络连接异常"提示
 * 6. finally 中关闭 loading 状态
 */
const submitRegister = async () => {
  // 前端表单验证，验证失败返回 false
  const valid = await formRef.value?.validate().catch(() => false)
  if (valid === false) return

  loading.value = true
  try {
    // 调用患者注册 API，展开表单数据并附加角色标识
    const res = await patientRegister({ ...form.value, role: role.value })
    if (res.success) {
      // 后端返回的成功消息（通常包含系统分配的账号和初始密码提示）
      successMessage.value = res.message || '注册成功，请前往登录页面登录系统。'
      showSuccessDialog.value = true
    } else {
      // 后端返回的业务错误（如身份证号已注册等）
      ElMessage.error(res.message || '注册失败，请检查填写信息')
    }
  } catch (_err) {
    // 网络异常或其他未预期的错误
    ElMessage.error('网络连接异常，请稍后重试')
  } finally {
    loading.value = false
  }
}

/**
 * 关闭成功弹窗并跳转到登录页
 * 在注册成功弹窗中点击"前往登录"按钮时调用
 */
const goToLogin = () => {
  showSuccessDialog.value = false
  router.push({ path: '/login', query: { role: role.value } })
}

/**
 * 跳转登录页（携带角色参数）
 */
const jumpLogin = () => router.push({ path: '/login', query: { role: role.value } })

/**
 * 跳转首页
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

<!--
  scoped 样式：仅作用于当前组件
  注册成功弹窗内文字的样式
-->
<style scoped>
/* 注册成功弹窗文字区域的内边距和颜色 */
.register-success {
  padding: 18px 0 8px;
  color: #2d3748;
  line-height: 1.7;
  text-align: center;
}
</style>
