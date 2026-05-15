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
      <section class="legacy-auth-card register">
        <div class="legacy-auth-head">
          <img :src="role === 'doctor' ? '/legacy/img/医生.png' : '/legacy/img/患者管理.png'" alt="注册图标">
          <h2>{{ role === 'doctor' ? '医生注册' : '患者注册' }}</h2>
          <p>请填写真实信息创建账户</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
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

          <el-row :gutter="20">
            <el-col :xs="24" :sm="12">
              <el-form-item label="性别" prop="gender">
                <el-radio-group v-model="form.gender">
                  <el-radio label="男">男</el-radio>
                  <el-radio label="女">女</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="年龄" prop="age">
                <el-input-number v-model="form.age" :min="1" :max="150" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :xs="24" :sm="12">
              <el-form-item label="联系方式" prop="contact">
                <el-input v-model="form.contact" placeholder="请输入手机号码" maxlength="11" clearable />
              </el-form-item>
            </el-col>
            <el-col v-if="role === 'doctor'" :xs="24" :sm="12">
              <el-form-item label="所属科室" prop="departmentId">
                <el-select v-model="form.departmentId" placeholder="请选择所属科室" style="width: 100%" clearable>
                  <el-option
                    v-for="department in departments"
                    :key="department.departmentId"
                    :label="department.name"
                    :value="department.departmentId"
                  />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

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

          <el-form-item>
            <el-button class="legacy-auth-submit" :loading="loading" @click="submitRegister">
              注 册
            </el-button>
          </el-form-item>
        </el-form>

        <div class="legacy-auth-links">
          <button class="legacy-auth-link" type="button" @click="jumpLogin">已有账号？去登录</button>
          <button class="legacy-auth-link" type="button" @click="jumpEntry">返回首页</button>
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

    <el-dialog v-model="showSuccessDialog" title="注册成功" width="420px" center :close-on-click-modal="false">
      <div class="register-success">
        <p>{{ successMessage }}</p>
      </div>
      <template #footer>
        <el-button type="primary" style="width: 100%" @click="goToLogin">前往登录</el-button>
      </template>
    </el-dialog>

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
          <li>就诊安排 - 管理患者预约、开具处方和药品订单</li>
          <li>处方管理 - 查看电子处方</li>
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
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { patientRegister, doctorRegister, getDepartments } from '../api/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const currentYear = new Date().getFullYear()

const formRef = ref(null)
const role = computed(() => route.query.role === 'doctor' ? 'doctor' : 'patient')
const loading = ref(false)
const departments = ref([])
const showSuccessDialog = ref(false)
const successMessage = ref('')
const helpVisible = ref(false)
const helpType = ref('patient')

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

const validateIdCard = (_rule, value, callback) => {
  if (!value) callback(new Error('请输入身份证号'))
  else if (!/^\d{18}$/.test(value)) callback(new Error('身份证号必须为18位数字'))
  else callback()
}

const validatePassword = (_rule, value, callback) => {
  if (!value) callback(new Error('请输入密码'))
  else if (value.length < 6) callback(new Error('密码长度至少6位'))
  else callback()
}

const validateConfirmPassword = (_rule, value, callback) => {
  if (!value) callback(new Error('请再次输入密码'))
  else if (value !== form.value.password) callback(new Error('两次输入的密码不一致'))
  else callback()
}

const validateDepartment = (_rule, value, callback) => {
  if (role.value === 'doctor' && !value) callback(new Error('请选择所属科室'))
  else callback()
}

const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  idCard: [{ required: true, validator: validateIdCard, trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  age: [{ required: true, message: '请输入年龄', trigger: 'blur' }],
  contact: [{ required: true, message: '请输入联系方式', trigger: 'blur' }],
  password: [{ required: true, validator: validatePassword, trigger: 'blur' }],
  confirmPassword: [{ required: true, validator: validateConfirmPassword, trigger: 'blur' }],
  departmentId: [{ validator: validateDepartment, trigger: 'change' }]
}

const loadDepartments = async () => {
  if (role.value !== 'doctor') return
  const res = await getDepartments()
  departments.value = Array.isArray(res) ? res : []
}

const submitRegister = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (valid === false) return

  loading.value = true
  try {
    const registerFn = role.value === 'doctor' ? doctorRegister : patientRegister
    const res = await registerFn({ ...form.value, role: role.value })
    if (res.success) {
      successMessage.value = res.message || '注册成功，请前往登录页面登录系统。'
      showSuccessDialog.value = true
    } else {
      ElMessage.error(res.message || '注册失败，请检查填写信息')
    }
  } catch (_err) {
    ElMessage.error('网络连接异常，请稍后重试')
  } finally {
    loading.value = false
  }
}

const goToLogin = () => {
  showSuccessDialog.value = false
  router.push({ path: '/login', query: { role: role.value } })
}

const jumpLogin = () => router.push({ path: '/login', query: { role: role.value } })
const jumpEntry = () => router.push('/')

const openHelp = (type) => {
  helpType.value = type
  helpVisible.value = true
}

watch(role, () => {
  form.value.departmentId = null
  loadDepartments()
})

onMounted(loadDepartments)
</script>

<style scoped>
.register-success {
  padding: 18px 0 8px;
  color: #2d3748;
  line-height: 1.7;
  text-align: center;
}
</style>
