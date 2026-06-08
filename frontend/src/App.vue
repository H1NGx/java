<!--
  电子医疗系统 - 根组件 (Root Component)
  作为整个 Vue 应用的顶层容器，负责渲染路由匹配的页面组件。
  所有页面组件通过 <router-view /> 在此处动态切换显示。
-->
<template>
  <!-- 应用根容器，所有页面内容在此渲染 -->
  <div id="e-health-app">
    <!--
      路由出口 (Router View)
      Vue Router 会根据当前 URL 路径匹配对应的页面组件，
      并将其渲染到此位置。例如：
        /           → SystemEntryPage.vue
        /login      → LoginPage.vue
        /register   → RegisterPage.vue
        /patient/*  → 患者端各页面
        /doctor/*   → 医生端各页面
        /nurse/*    → 护士端各页面
        /admin/*    → 管理员端各页面
    -->
    <router-view />
  </div>
</template>

<!--
  script setup 语法糖：
  当前根组件无需额外的逻辑和数据，
  因此 script 块为空。所有逻辑由子路由组件各自负责。
-->
<script setup>
</script>

<!--
  全局样式 (非 scoped)
  作用于整个应用，定义最基础的外观。
  #e-health-app 设置最小高度和背景色，确保页面撑满视口。
  body 清除默认边距，避免多余的空白。
-->
<style>
/* 应用主体容器：最小高度撑满视口，浅灰蓝背景提供舒适的阅读环境 */
#e-health-app {
  min-height: 100vh;
  background: #f5f7fa;
}
/* 移除 body 默认的外边距和内边距，让布局从边缘开始 */
body {
  margin: 0;
  padding: 0;
}
</style>
