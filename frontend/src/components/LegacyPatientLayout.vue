<!--
  患者端布局组件 (LegacyPatientLayout)
  -----------------------------------------------------------
  组件用途：为患者端所有页面提供统一的页面框架，包括顶部导航栏和主内容区。
  该组件是患者端页面的顶层容器，所有患者页面通过插槽 (slot) 嵌入主内容区。

  模板结构：
  - 根 div.legacy-workspace.patient-dashboard：全局样式容器
  - nav.nav：顶部导航栏（id="nav"）
    - nav1：首页链接（始终显示，点击跳转到 /）
    - nav2 (appointments)：预约管理链接，跳转到 /patient/appointments
    - nav2 (records)：医疗记录链接，跳转到 /patient/records
    - nav2 (drug-orders)：药品管理链接，跳转到 /patient/drug-orders
    - nav2 (profile)：个人信息链接，跳转到 /patient/profile
  - main.detail：主内容区
    - div.tit：系统标题 "电子医疗系统"（id="tit"）
    - slot：子页面内容插槽

  Props：
  - active (String, required)：标识当前激活的导航项，用于高亮对应导航
    可选值：'appointments' | 'records' | 'drug-orders' | 'profile'

  数据流向：
  - 父组件传入 active prop -> 对应导航项通过 :class 绑定添加 .active 样式高亮
  - 无独立的状态管理和 API 调用
-->
<template>
  <!-- 根容器：legacy-workspace 为所有旧版布局的共用样式类 -->
  <div class="legacy-workspace patient-dashboard">
    <!-- ==================== 顶部导航栏 ==================== -->
    <nav class="nav" id="nav">
      <!-- 首页链接区域：始终显示，不随 active 变化 -->
      <div class="nav1">
        <div class="home"><router-link to="/">首页</router-link></div>
      </div>
      <!-- 预约管理导航项：active="appointments" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'appointments' }">
        <div class="n_logo" id="preserve"><router-link to="/patient/appointments">预约管理</router-link></div>
      </div>
      <!-- 医疗记录导航项：active="records" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'records' }">
        <div class="n_logo" id="prescribe"><router-link to="/patient/records">医疗记录</router-link></div>
      </div>
      <!-- 药品管理导航项：active="drug-orders" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'drug-orders' }">
        <div class="n_logo" id="medicine"><router-link to="/patient/drug-orders">药品管理</router-link></div>
      </div>
      <!-- 个人信息导航项：active="profile" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'profile' }">
        <div class="n_logo" id="information"><router-link to="/patient/profile">个人信息</router-link></div>
      </div>
    </nav>

    <!-- ==================== 主内容区 ==================== -->
    <main class="detail">
      <!-- 系统标题 -->
      <div class="tit" id="tit">电子医疗系统</div>
      <!-- 子页面内容插槽：父组件的内容渲染在此处 -->
      <slot />
    </main>
  </div>
</template>

<script setup>
/**
 * Props 定义
 * active: 父组件传入的当前激活导航项标识
 * 用于控制对应 nav2 元素的 .active 样式（高亮当前页面归属的导航）
 * 可选值：'appointments' | 'records' | 'drug-orders' | 'profile'
 */
defineProps({
  active: {
    type: String,
    required: true
  }
})
</script>
