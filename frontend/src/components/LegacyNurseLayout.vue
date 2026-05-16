<template>
  <div class="legacy-workspace nurse-dashboard">
    <nav class="nav">
      <div class="nav1">
        <div class="home"><router-link to="/">首页</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'check-ins' }">
        <div class="n_logo" id="nurse-checkin"><router-link to="/nurse/check-ins">签到队列</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'drug-orders' }">
        <div class="n_logo" id="medicine"><router-link to="/nurse/drug-orders">取药确认</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'inpatients' }">
        <div class="n_logo" id="nurse-inpatient"><router-link to="/nurse/inpatients">住院护理</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'profile' }">
        <div class="n_logo" id="information"><router-link to="/nurse/profile">个人信息</router-link></div>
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
