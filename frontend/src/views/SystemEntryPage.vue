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

    <main class="legacy-home-main">
      <el-carousel class="legacy-carousel" :interval="5000" arrow="always" height="640px">
        <el-carousel-item>
          <img src="/legacy/img/室内摄影.jpg" alt="医院室内">
        </el-carousel-item>
        <el-carousel-item>
          <img src="/legacy/img/医院的椅子.jpg" alt="医院候诊区">
        </el-carousel-item>
        <el-carousel-item>
          <img src="/legacy/img/医生操作.jpg" alt="医生操作">
        </el-carousel-item>
      </el-carousel>

      <section v-if="!showRoleSelect" class="legacy-announce">
        <h5>系统公告</h5>
        <div class="legacy-announce-list">
          <div class="legacy-announce-item">
            <span class="legacy-announce-icon">i</span>
            <span>欢迎使用电子医疗系统！我们提供便捷的在线医疗服务</span>
          </div>
          <div class="legacy-announce-item">
            <span class="legacy-announce-icon">✓</span>
            <span>系统维护时间：每周日凌晨2:00-4:00</span>
          </div>
          <div class="legacy-announce-item">
            <span class="legacy-announce-icon">☎</span>
            <span>客服热线：133-9313-0618 (9:00-18:00)</span>
          </div>
        </div>
        <button class="legacy-primary-button" type="button" @click="showRoleSelect = true">
          立即体验
        </button>
      </section>

      <section v-else class="legacy-role-select">
        <template v-if="roleStep === 'main'">
        <div class="legacy-role-card patient" @click="jumpLogin('patient')">
          <div class="legacy-role-card-content">
            <img src="/legacy/img/患者管理1.png" alt="患者入口">
            <span>患者入口</span>
          </div>
        </div>
        <div class="legacy-role-card doctor" @click="roleStep = 'staff'">
          <div class="legacy-role-card-content">
            <img src="/legacy/img/医生1.png" alt="医护入口">
            <span>医护入口</span>
          </div>
        </div>
        </template>
        <template v-else>
        <div class="legacy-role-card doctor" @click="jumpLogin('doctor')">
          <div class="legacy-role-card-content">
            <img src="/legacy/img/医生1.png" alt="医生入口">
            <span>医生登录</span>
          </div>
        </div>
        <div class="legacy-role-card admin" @click="jumpLogin('admin')">
          <div class="legacy-role-card-content">
            <img src="/legacy/img/个人.png" alt="管理员入口">
            <span>管理员登录</span>
          </div>
        </div>
        <div class="legacy-role-back">
          <button type="button" @click="roleStep = 'main'">返回上一级</button>
        </div>
        </template>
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
        <h4>登录说明</h4>
        <ul>
          <li>新用户请先注册账号</li>
          <li>使用您的账号和密码登录</li>
          <li>忘记密码可联系客服重置</li>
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
        <h4>系统操作</h4>
        <ul>
          <li>使用您的医生账号和密码登录</li>
          <li>确保网络连接稳定</li>
          <li>及时处理患者预约请求</li>
          <li>规范开具电子处方</li>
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
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const currentYear = new Date().getFullYear()
const showRoleSelect = ref(false)
const roleStep = ref('main')
const helpVisible = ref(false)
const helpType = ref('patient')

const jumpEntry = () => router.push('/')

const jumpLogin = (role) => {
  router.push({ path: '/login', query: { role } })
}

const openHelp = (type) => {
  helpType.value = type
  helpVisible.value = true
}
</script>
