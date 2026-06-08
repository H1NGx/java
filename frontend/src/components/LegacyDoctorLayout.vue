<!--
  医生端布局组件 (LegacyDoctorLayout)
  -----------------------------------------------------------
  组件用途：为医生端所有页面提供统一的页面框架，包括顶部导航栏和主内容区。
  该组件是医生端页面的顶层容器，所有医生页面通过插槽 (slot) 嵌入主内容区。

  模板结构：
  - 根 div.legacy-workspace.doctor-dashboard：全局样式容器
  - nav.nav：顶部导航栏
    - nav1：首页链接（始终显示，点击跳转到 /）
    - nav2 (treatment)：医疗安排链接，跳转到 /doctor/treatment
    - nav2 (prescriptions)：医疗管理链接，跳转到 /doctor/prescriptions
    - nav2 (drug-orders)：药品订单链接，跳转到 /doctor/drug-orders
    - nav2 (profile)：个人信息链接，跳转到 /doctor/profile
  - main.detail：主内容区
    - div.tit：系统标题 "电子医疗系统"
    - slot：子页面内容插槽

  Props：
  - active (String, required)：标识当前激活的导航项，用于高亮对应导航
    可选值：'treatment' | 'prescriptions' | 'drug-orders' | 'profile'

  数据流向：
  - 父组件传入 active prop -> 对应导航项通过 :class 绑定添加 .active 样式高亮
  - 无独立的状态管理和 API 调用（不包含登出功能，登出由各页面自行处理）
-->
<template>
  <!-- 根容器：legacy-workspace 为所有旧版布局的共用样式类 -->
  <div class="legacy-workspace doctor-dashboard">
    <!-- ==================== 顶部导航栏 ==================== -->
    <nav class="nav">
      <!-- 首页链接区域：始终显示，不随 active 变化 -->
      <div class="nav1">
        <div class="home"><router-link to="/">首页</router-link></div>
      </div>
      <!-- 医疗安排导航项：active="treatment" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'treatment' }">
        <div class="n_logo" id="arrange"><router-link to="/doctor/treatment">医疗安排</router-link></div>
      </div>
      <!-- 医疗管理导航项：active="prescriptions" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'prescriptions' }">
        <div class="n_logo" id="prescribe"><router-link to="/doctor/prescriptions">医疗管理</router-link></div>
      </div>
      <!-- 药品订单导航项：active="drug-orders" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'drug-orders' }">
        <div class="n_logo" id="medicine"><router-link to="/doctor/drug-orders">药品订单</router-link></div>
      </div>
      <!-- 个人信息导航项：active="profile" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'profile' }">
        <div class="n_logo" id="information"><router-link to="/doctor/profile">个人信息</router-link></div>
      </div>
    </nav>

    <!-- ==================== 主内容区 ==================== -->
    <main class="detail" id="main-content">
      <!-- 系统标题 -->
      <div class="tit">电子医疗系统</div>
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
 * 可选值：'treatment' | 'prescriptions' | 'drug-orders' | 'profile'
 */
defineProps({
  active: {
    type: String,
    required: true
  }
})
</script>
