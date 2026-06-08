<!--
  管理员端布局组件 (LegacyAdminLayout)
  -----------------------------------------------------------
  组件用途：为管理员端所有页面提供统一的页面框架，包括顶部导航栏和主内容区。
  该组件是管理员端页面的顶层容器，所有管理员页面通过插槽 (slot) 嵌入主内容区。

  模板结构：
  - 根 div.legacy-workspace.admin-dashboard：全局样式容器
  - nav.nav：顶部导航栏
    - nav1：首页链接（始终显示，点击跳转到 /）
    - nav2：管理总览链接（点击跳转到 /admin/dashboard，active 属性控制高亮）
    - nav2：退出登录按钮（调用 handleLogout）
  - main.detail：主内容区
    - div.tit：系统标题 "电子医疗系统"
    - slot：子页面内容插槽

  Props：
  - active (String, required)：标识当前激活的导航项，用于高亮导航（如 'dashboard'）

  数据流向：
  - 父组件传入 active prop -> 导航项通过 :class 绑定动态显示激活状态
  - 用户点击"退出登录" -> handleLogout() -> 调用 logout API -> 清除用户存储 -> 跳转首页

  API 交互：
  - logout()：来自 auth 模块，执行登出操作
  - useUserStore().clearUser()：清除 Pinia 用户存储中的状态
-->
<template>
  <!-- 根容器：legacy-workspace 为所有旧版布局的共用样式类 -->
  <div class="legacy-workspace admin-dashboard">
    <!-- ==================== 顶部导航栏 ==================== -->
    <nav class="nav">
      <!-- 首页链接区域：始终显示，不随 active 变化 -->
      <div class="nav1">
        <div class="home"><router-link to="/">首页</router-link></div>
      </div>
      <!-- 管理总览导航项：active="dashboard" 时添加 .active 类高亮 -->
      <div class="nav2" :class="{ active: active === 'dashboard' }">
        <div class="n_logo" id="admin-overview">
          <router-link to="/admin/dashboard">管理总览</router-link>
        </div>
      </div>
      <!-- 退出登录按钮：右对齐显示 -->
      <div class="nav2 admin-logout-row">
        <button class="admin-logout" type="button" @click="handleLogout">退出登录</button>
      </div>
    </nav>

    <!-- ==================== 主内容区 ==================== -->
    <main class="detail">
      <!-- 系统标题 -->
      <div class="tit">电子医疗系统</div>
      <!-- 子页面内容插槽：父组件的内容渲染在此处 -->
      <slot />
    </main>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { logout } from '../api/auth'
import { useUserStore } from '../stores/user'

/**
 * Props 定义
 * active: 父组件传入的当前激活导航项标识
 * 用于控制 nav2 元素的 .active 样式（高亮当前页面归属的导航）
 */
defineProps({
  active: {
    type: String,
    required: true
  }
})

/** Vue Router 实例 */
const router = useRouter()
/** Pinia 用户 Store 实例 */
const userStore = useUserStore()

/**
 * 管理员退出登录处理
 * 1. 调用 logout() API 通知后端销毁会话
 * 2. 调用 userStore.clearUser() 清除 Pinia 中的用户状态
 * 3. 路由跳转到首页 '/'
 * @returns {Promise<void>}
 */
const handleLogout = async () => {
  await logout()
  userStore.clearUser()
  router.push('/')
}
</script>
