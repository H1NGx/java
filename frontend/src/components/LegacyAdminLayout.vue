<template>
  <div class="legacy-workspace admin-dashboard">
    <nav class="nav">
      <div class="nav1">
        <div class="home"><router-link to="/">首页</router-link></div>
      </div>
      <div class="nav2" :class="{ active: active === 'dashboard' }">
        <div class="n_logo" id="admin-overview">
          <router-link to="/admin/dashboard">管理总览</router-link>
        </div>
      </div>
      <div class="nav2 admin-logout-row">
        <button class="admin-logout" type="button" @click="handleLogout">退出登录</button>
      </div>
    </nav>

    <main class="detail">
      <div class="tit">电子医疗系统</div>
      <slot />
    </main>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { logout } from '../api/auth'
import { useUserStore } from '../stores/user'

defineProps({
  active: {
    type: String,
    required: true
  }
})

const router = useRouter()
const userStore = useUserStore()

const handleLogout = async () => {
  await logout()
  userStore.clearUser()
  router.push('/')
}
</script>
