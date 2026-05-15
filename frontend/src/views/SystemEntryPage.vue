<template>
  <div class="entry-page">
    <!-- ==================== Header ==================== -->
    <header class="site-header">
      <div class="header-inner">
        <div class="logo" @click="jumpEntry">
          <el-icon :size="28"><Monitor /></el-icon>
          <span class="logo-text">e-Health 电子医疗系统</span>
        </div>
        <nav class="main-nav">
          <span class="nav-item active">首页</span>
          <span class="nav-item">医疗资讯</span>
          <el-dropdown trigger="hover" @command="showHelpModal">
            <span class="nav-item dropdown-trigger">
              帮助 <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="patient">患者帮助</el-dropdown-item>
                <el-dropdown-item command="doctor">医生帮助</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </nav>
      </div>
    </header>

    <!-- ==================== Banner / Carousel ==================== -->
    <section class="banner-section">
      <el-carousel :interval="5000" arrow="always" height="420px">
        <el-carousel-item>
          <div class="carousel-slide slide-1">
            <div class="slide-content">
              <h2>智慧医疗，触手可及</h2>
              <p>在线预约、电子病历、处方管理 — 一站式医疗服务平台</p>
            </div>
          </div>
        </el-carousel-item>
        <el-carousel-item>
          <div class="carousel-slide slide-2">
            <div class="slide-content">
              <h2>高效诊疗，精准管理</h2>
              <p>为医生提供便捷的患者管理、处方开具与病历查询工具</p>
            </div>
          </div>
        </el-carousel-item>
        <el-carousel-item>
          <div class="carousel-slide slide-3">
            <div class="slide-content">
              <h2>数据安全，隐私保障</h2>
              <p>采用先进加密技术，全面保护您的个人健康信息安全</p>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </section>

    <!-- ==================== Announcement Section ==================== -->
    <section class="announcement-section">
      <div class="section-container">
        <div class="announcement-card" v-for="item in announcements" :key="item.id">
          <div class="ann-icon">
            <el-icon :size="32"><Bell /></el-icon>
          </div>
          <div class="ann-content">
            <h4>{{ item.title }}</h4>
            <p>{{ item.content }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- ==================== CTA Section ==================== -->
    <section class="cta-section">
      <div class="section-container">
        <h2>开始您的智慧医疗之旅</h2>
        <p>选择您的身份，进入专属服务入口</p>
        <el-button type="primary" size="large" round class="cta-btn" @click="showRoleDialog = true">
          立即体验
        </el-button>
      </div>
    </section>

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

    <!-- ==================== Role Selection Dialog ==================== -->
    <el-dialog v-model="showRoleDialog" title="请选择入口" width="460px" center>
      <div class="role-dialog-body">
        <el-card shadow="hover" class="role-card" @click="jumpLogin('patient')">
          <el-icon :size="48" color="#409EFF"><User /></el-icon>
          <h3>患者入口</h3>
          <p>预约挂号、查看病历、管理处方</p>
        </el-card>
        <el-card shadow="hover" class="role-card" @click="jumpLogin('doctor')">
          <el-icon :size="48" color="#67C23A"><Avatar /></el-icon>
          <h3>医生入口</h3>
          <p>患者管理、开处方、诊疗记录</p>
        </el-card>
      </div>
    </el-dialog>

    <!-- ==================== Patient Help Modal ==================== -->
    <el-dialog v-model="showPatientHelp" title="患者帮助" width="600px" top="10vh">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="主要功能">
          在线预约挂号、查看电子病历、处方管理、个人健康档案查阅、在线咨询医生。
        </el-descriptions-item>
        <el-descriptions-item label="登录说明">
          首次使用请先注册账号。登录时选择"患者入口"，输入您的账号（身份证号）和密码。
        </el-descriptions-item>
        <el-descriptions-item label="客服联系方式">
          <p>客服电话：400-123-4567（周一至周日 8:00-20:00）</p>
          <p>在线客服：登录后在"个人中心"页面点击右下角客服图标</p>
          <p>邮箱支持：patient-help@e-health.com</p>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- ==================== Doctor Help Modal ==================== -->
    <el-dialog v-model="showDoctorHelp" title="医生帮助" width="600px" top="10vh">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="工作台功能">
          查看挂号患者列表、在线开具处方、管理患者病历、药品医嘱下达与跟踪。
        </el-descriptions-item>
        <el-descriptions-item label="系统操作">
          登录后进入工作台，左侧导航栏可切换不同功能模块。新挂号患者会显示在"待处理"列表中。
        </el-descriptions-item>
        <el-descriptions-item label="数据安全">
          系统采用AES-256加密传输，所有诊疗记录操作均有日志审计。请勿在公共设备上保存登录信息。
        </el-descriptions-item>
        <el-descriptions-item label="技术支持">
          <p>技术热线：400-888-6789（7x24小时）</p>
          <p>技术支持邮箱：tech-support@e-health.com</p>
          <p>紧急故障上报：拨打技术热线后按9转紧急工单</p>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  Monitor, ArrowDown, Bell, User, Avatar
} from '@element-plus/icons-vue'

const router = useRouter()
const currentYear = new Date().getFullYear()

const showRoleDialog = ref(false)
const showPatientHelp = ref(false)
const showDoctorHelp = ref(false)

const announcements = [
  { id: 1, title: '系统公告', content: 'e-Health 电子医疗系统 v3.2 版本已上线，新增智能导诊功能，欢迎体验！' },
  { id: 2, title: '维护时间', content: '系统例行维护时间为每周日凌晨 02:00-04:00，届时部分功能可能短暂不可用。' },
  { id: 3, title: '客服热线', content: '客服热线：400-123-4567，服务时间：周一至周日 8:00-20:00，节假日正常服务。' }
]

const jumpEntry = () => router.push('/')

const jumpLogin = (role) => {
  showRoleDialog.value = false
  router.push({ path: '/login', query: { role } })
}

const showHelpModal = (command) => {
  if (command === 'patient') {
    showPatientHelp.value = true
  } else if (command === 'doctor') {
    showDoctorHelp.value = true
  }
}
</script>

<style scoped>
/* ========== Global Reset ========== */
* { margin: 0; padding: 0; box-sizing: border-box; }
.entry-page {
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif;
  color: #333;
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
.nav-item:hover,
.nav-item.active {
  color: #409EFF;
}
.dropdown-trigger {
  display: flex;
  align-items: center;
  gap: 4px;
}

/* ========== Carousel ========== */
.banner-section {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px 24px 0;
}
.carousel-slide {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
}
.slide-1 {
  background: linear-gradient(135deg, #409EFF, #337ECC);
}
.slide-2 {
  background: linear-gradient(135deg, #67C23A, #529B2E);
}
.slide-3 {
  background: linear-gradient(135deg, #E6A23C, #C5892E);
}
.slide-content {
  text-align: center;
  color: #fff;
}
.slide-content h2 {
  font-size: 36px;
  margin-bottom: 12px;
}
.slide-content p {
  font-size: 18px;
  opacity: 0.9;
}

/* ========== Announcement ========== */
.announcement-section {
  max-width: 1200px;
  margin: 0 auto;
  padding: 40px 24px;
}
.announcement-section .section-container {
  display: flex;
  gap: 24px;
}
.announcement-card {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 24px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  display: flex;
  align-items: flex-start;
  gap: 16px;
  transition: box-shadow 0.3s;
}
.announcement-card:hover {
  box-shadow: 0 4px 20px rgba(0,0,0,0.1);
}
.ann-icon {
  color: #409EFF;
  flex-shrink: 0;
}
.ann-content h4 {
  font-size: 16px;
  margin-bottom: 8px;
  color: #303133;
}
.ann-content p {
  font-size: 14px;
  color: #909399;
  line-height: 1.6;
}

/* ========== CTA ========== */
.cta-section {
  background: linear-gradient(135deg, #667eea, #764ba2);
  padding: 60px 24px;
  text-align: center;
  color: #fff;
}
.cta-section h2 {
  font-size: 32px;
  margin-bottom: 12px;
}
.cta-section p {
  font-size: 16px;
  opacity: 0.85;
  margin-bottom: 30px;
}
.cta-btn {
  padding: 14px 48px;
  font-size: 18px;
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

/* ========== Role Dialog ========== */
.role-dialog-body {
  display: flex;
  gap: 24px;
  justify-content: center;
  padding: 10px 0;
}
.role-card {
  flex: 1;
  text-align: center;
  cursor: pointer;
  padding: 24px 16px;
  transition: transform 0.2s;
}
.role-card:hover {
  transform: translateY(-4px);
}
.role-card h3 {
  margin: 12px 0 8px;
  font-size: 20px;
  color: #303133;
}
.role-card p {
  font-size: 13px;
  color: #909399;
  line-height: 1.5;
}

/* ========== Responsive ========== */
@media (max-width: 768px) {
  .announcement-section .section-container {
    flex-direction: column;
  }
  .footer-inner {
    flex-direction: column;
    gap: 24px;
  }
  .role-dialog-body {
    flex-direction: column;
  }
}
</style>
