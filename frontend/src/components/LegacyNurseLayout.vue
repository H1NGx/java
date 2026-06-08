<!--
  护士端布局组件 (LegacyNurseLayout)
  -----------------------------------------------------------
  组件用途：为护士端所有页面提供统一的页面框架，包括顶部导航栏和主内容区。
  该组件是护士端页面的顶层容器，所有护士页面通过插槽 (slot) 嵌入主内容区。

  模板结构：
  - 根 div.legacy-workspace.nurse-dashboard：全局样式容器
  - nav.nav：顶部导航栏
    - nav1：首页链接（始终显示，点击跳转到 /）
    - nav2 (check-ins)：签到队列链接，跳转到 /nurse/check-ins
    - nav2 (drug-orders)：取药确认链接，跳转到 /nurse/drug-orders
    - nav2 (inpatients)：住院护理链接，跳转到 /nurse/inpatients
    - nav2 (profile)：个人信息链接，跳转到 /nurse/profile
  - main.detail：主内容区
    - div.tit：系统标题 "电子医疗系统"
    - slot：子页面内容插槽

  Props：
  - active (String, required)：标识当前激活的导航项，用于高亮对应导航
    可选值：'check-ins' | 'drug-orders' | 'inpatients' | 'profile'

  数据流向：
  - 父组件传入 active prop -> 对应导航项通过 :class 绑定添加 .active 样式高亮
  - 无独立的状态管理和 API 调用
-->
<template>
  <!-- 根容器：legacy-workspace 为所有旧版布局的共用样式类 -->
  <div class="legacy-workspace nurse-dashboard">
    <!-- ==================== 顶部导航栏 ==================== -->
    <nav class="nav">
      <!-- 首页链接区域：始终显示，不随 active 变化 -->
      <div class="nav1">
        <div class="home"><router-link to="/">首页</router-link></div>
      </div>
      <!-- 签到队列导航项：active="check-ins" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'check-ins' }">
        <div class="n_logo" id="nurse-checkin"><router-link to="/nurse/check-ins">签到队列</router-link></div>
      </div>
      <!-- 取药确认导航项：active="drug-orders" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'drug-orders' }">
        <div class="n_logo" id="medicine"><router-link to="/nurse/drug-orders">取药确认</router-link></div>
      </div>
      <!-- 住院护理导航项：active="inpatients" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'inpatients' }">
        <div class="n_logo" id="nurse-inpatient"><router-link to="/nurse/inpatients">住院护理</router-link></div>
      </div>
      <!-- 个人信息导航项：active="profile" 时高亮 -->
      <div class="nav2" :class="{ active: active === 'profile' }">
        <div class="n_logo" id="information"><router-link to="/nurse/profile">个人信息</router-link></div>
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
 * 可选值：'check-ins' | 'drug-orders' | 'inpatients' | 'profile'
 */
defineProps({
  active: {
    type: String,
    required: true
  }
})
</script>
