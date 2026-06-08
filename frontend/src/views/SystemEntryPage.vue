<!--
  电子医疗系统 - 系统入口页面 (System Entry / Homepage)
  作为整个应用的首页，提供以下功能：
  1. 顶部导航栏：系统 Logo、首页链接、外部医疗资讯链接、帮助菜单
  2. 轮播图展示区：展示医院场景图片
  3. 系统公告区：显示维护时间、客服电话等通知信息
  4. 角色选择区：患者入口 / 医护入口，导向不同登录页
  5. 帮助弹窗：患者使用帮助 / 医生使用帮助，分角色展示
  6. 页脚区域：关于我们、快速链接、联系方式、关注我们
-->
<template>
  <div class="legacy-public-page">
    <!--
      ==================== 顶部导航栏 ====================
      包含系统 Logo（可点击回到首页）、导航菜单项
    -->
    <header class="legacy-header">
      <div class="legacy-header-container">
        <!-- 系统 Logo：点击跳转到首页 (/路径) -->
        <div class="legacy-logo" @click="jumpEntry">
          <img src="/legacy/img/医疗.png" alt="医疗图标">
          <span>电子医疗系统</span>
        </div>
        <!-- 导航菜单 -->
        <nav class="legacy-nav">
          <!-- 首页按钮：当前激活状态，点击回到首页 -->
          <span class="legacy-nav-item is-active" @click="jumpEntry">首页</span>
          <!-- 外部链接：跳转到中国医疗新闻网（新标签页打开） -->
          <a class="legacy-nav-item" href="http://chinamedicalnewss.cn/" target="_blank">医疗资讯</a>
          <!-- 帮助下拉菜单：悬浮显示患者帮助和医生帮助两个选项 -->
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
      ==================== 主内容区 ====================
      包含轮播图、公告/角色选择区域
    -->
    <main class="legacy-home-main">
      <!-- Element Plus 走马灯（轮播图）组件：每5秒自动切换，始终显示箭头，高度640px -->
      <el-carousel class="legacy-carousel" :interval="5000" arrow="always" height="640px">
        <!-- 轮播项1：医院室内 -->
        <el-carousel-item>
          <img src="/legacy/img/室内摄影.jpg" alt="医院室内">
        </el-carousel-item>
        <!-- 轮播项2：医院候诊区 -->
        <el-carousel-item>
          <img src="/legacy/img/医院的椅子.jpg" alt="医院候诊区">
        </el-carousel-item>
        <!-- 轮播项3：医生操作 -->
        <el-carousel-item>
          <img src="/legacy/img/医生操作.jpg" alt="医生操作">
        </el-carousel-item>
      </el-carousel>

      <!--
        系统公告区域：当 showRoleSelect 为 false 时显示
        展示系统相关的公告通知和客服信息
      -->
      <section v-if="!showRoleSelect" class="legacy-announce">
        <h5>系统公告</h5>
        <div class="legacy-announce-list">
          <!-- 公告项1：欢迎信息 -->
          <div class="legacy-announce-item">
            <span class="legacy-announce-icon">i</span>
            <span>欢迎使用电子医疗系统！我们提供便捷的在线医疗服务</span>
          </div>
          <!-- 公告项2：维护时间 -->
          <div class="legacy-announce-item">
            <span class="legacy-announce-icon">&#10003;</span>
            <span>系统维护时间：每周日凌晨2:00-4:00</span>
          </div>
          <!-- 公告项3：客服热线 -->
          <div class="legacy-announce-item">
            <span class="legacy-announce-icon">&#9742;</span>
            <span>客服热线：133-9313-0618 (9:00-18:00)</span>
          </div>
        </div>
        <!-- "立即体验"按钮：点击后切换为角色选择视图 -->
        <button class="legacy-primary-button" type="button" @click="showRoleSelect = true">
          立即体验
        </button>
      </section>

      <!--
        角色选择区域：当 showRoleSelect 为 true 时显示
        用户选择"患者入口"或"医护入口"，分别跳转对应登录页
      -->
      <section v-else class="legacy-role-select">
        <!-- 患者入口卡片：点击跳转患者登录页（role=patient） -->
        <div class="legacy-role-card patient" @click="jumpLogin('patient')">
          <div class="legacy-role-card-content">
            <img src="/legacy/img/患者管理1.png" alt="患者入口">
            <span>患者入口</span>
          </div>
        </div>
        <!-- 医护入口卡片：点击跳转医护登录页（role=staff） -->
        <div class="legacy-role-card doctor" @click="jumpLogin('staff')">
          <div class="legacy-role-card-content">
            <img src="/legacy/img/医生1.png" alt="医护入口">
            <span>医护入口</span>
          </div>
        </div>
      </section>
    </main>

    <!--
      ==================== 页脚区域 ====================
      四列布局：关于我们、快速链接、联系方式、关注我们
      底部有版权声明
    -->
    <footer class="legacy-footer">
      <div class="legacy-footer-container">
        <!-- 关于我们 -->
        <section>
          <h4>关于我们</h4>
          <p>电子医疗系统致力于提供专业、便捷的线上医疗服务，让您足不出户就能享受优质医疗资源。</p>
        </section>
        <!-- 快速链接：各功能页面的快捷入口 -->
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
        <!-- 联系方式 -->
        <section>
          <h4>联系方式</h4>
          <p>客服电话: 133-9313-0618</p>
          <p>邮箱: 2782815590@qq.com</p>
          <p>地址: 南昌市青山湖区南京东路235号</p>
        </section>
        <!-- 社交媒体关注 -->
        <section>
          <h4>关注我们</h4>
          <div class="legacy-social">
            <span>微信</span>
            <span>Facebook</span>
            <span>LinkedIn</span>
          </div>
        </section>
      </div>
      <!-- 版权信息：动态显示当前年份 -->
      <div class="legacy-footer-bottom">
        &copy; {{ currentYear }} 电子医疗系统 版权所有 | 隐私政策 | 服务条款
      </div>
    </footer>

    <!--
      ==================== 帮助弹窗 ====================
      根据 helpType 的值（'patient' 或 'doctor'）显示不同角色的使用帮助内容
    -->
    <el-dialog
      v-model="helpVisible"
      :title="helpType === 'patient' ? '患者使用帮助' : '医生使用帮助'"
      width="600px"
      class="legacy-help-modal"
    >
      <!-- 患者帮助内容 -->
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
      <!-- 医生帮助内容 -->
      <template v-else>
        <h4>工作台功能</h4>
        <ul>
          <li>医疗安排 - 管理当日预约、诊疗、住院与出院</li>
          <li>医疗管理 - 查看处方、药品订单和住院护理记录</li>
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
/**
 * 系统入口页脚本逻辑
 *
 * 核心功能：
 * 1. 控制公告区与角色选择区的切换显示（showRoleSelect）
 * 2. 角色选择后跳转至对应登录页（jumpLogin）
 * 3. 帮助弹窗的控制（helpVisible / helpType）
 * 4. 动态获取当前年份用于版权声明
 */

import { ref } from 'vue'
import { useRouter } from 'vue-router'

// 获取路由实例，用于编程式导航
const router = useRouter()

// 动态获取当前年份，用于页脚版权声明（如 "© 2026 电子医疗系统 版权所有"）
const currentYear = new Date().getFullYear()

// 控制是否显示角色选择区域
// false：显示系统公告 + "立即体验"按钮
// true：显示患者入口/医护入口选择卡片
const showRoleSelect = ref(false)

// 控制帮助弹窗的显示/隐藏
const helpVisible = ref(false)

// 帮助弹窗的类型：'patient' 显示患者帮助，'doctor' 显示医生帮助
const helpType = ref('patient')

/**
 * 跳转首页
 * 点击 Logo 或导航"首页"按钮时调用，导航到根路径 /
 */
const jumpEntry = () => router.push('/')

/**
 * 跳转登录页（带角色参数）
 * @param {string} role - 角色标识：'patient'（患者）或 'staff'（医护）
 * 通过 URL 查询参数传递角色信息，LoginPage.vue 读取此参数来区分患者登录/医护登录
 */
const jumpLogin = (role) => {
  router.push({ path: '/login', query: { role } })
}

/**
 * 打开帮助弹窗
 * @param {string} type - 帮助内容类型：'patient' 或 'doctor'
 * 设置帮助类型后显示弹窗，弹窗内容根据类型动态渲染
 */
const openHelp = (type) => {
  helpType.value = type
  helpVisible.value = true
}
</script>
