import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  const user = ref(JSON.parse(sessionStorage.getItem('user') || 'null'))
  const role = ref(sessionStorage.getItem('role') || '')

  function setUser(u, r) {
    user.value = u
    role.value = r
    sessionStorage.setItem('user', JSON.stringify(u))
    sessionStorage.setItem('role', r)
  }

  function clearUser() {
    user.value = null
    role.value = ''
    sessionStorage.removeItem('user')
    sessionStorage.removeItem('role')
  }

  return { user, role, setUser, clearUser }
})
