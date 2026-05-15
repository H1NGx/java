<template>
  <div class="legacy-workspace patient-dashboard">
    <nav class="nav" id="nav">
      <div class="nav1">
        <div class="home"><router-link to="/">首页</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'appointments' }">
        <div class="n_logo" id="preserve"><router-link to="/patient/appointments">预约管理</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'records' }">
        <div class="n_logo" id="prescribe"><router-link to="/patient/records">医疗记录</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'drug-orders' }">
        <div class="n_logo" id="medicine"><router-link to="/patient/drug-orders">药品管理</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'profile' }">
        <div class="n_logo" id="information"><router-link to="/patient/profile">个人信息</router-link></div>
      </div>
    </nav>

    <main class="detail">
      <div class="tit" id="tit">电子医疗系统</div>
      <slot />
    </main>
  </div>
</template>

<script setup>
defineProps({
  active: {
    type: String,
    required: true
  }
})
</script>
