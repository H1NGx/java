<template>
  <div class="legacy-workspace doctor-dashboard">
    <nav class="nav">
      <div class="nav1">
        <div class="home"><router-link to="/">首页</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'treatment' }">
        <div class="n_logo" id="arrange"><router-link to="/doctor/treatment">医疗安排</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'prescriptions' }">
        <div class="n_logo" id="prescribe"><router-link to="/doctor/prescriptions">医疗管理</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'drug-orders' }">
        <div class="n_logo" id="medicine"><router-link to="/doctor/drug-orders">药品订单</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'profile' }">
        <div class="n_logo" id="information"><router-link to="/doctor/profile">个人信息</router-link></div>
      </div>
    </nav>

    <main class="detail" id="main-content">
      <div class="tit">电子医疗系统</div>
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
