/**
 * 电子医疗系统 - 用户状态管理 Store (Pinia)
 *
 * 使用 Pinia 管理全局用户状态，包括：
 * - user：当前登录用户的信息对象（从后端返回的用户数据）
 * - role：当前用户的角色（patient / doctor / nurse / admin）
 *
 * 持久化策略：
 * 使用 sessionStorage 进行状态持久化
 * sessionStorage 的特点：
 *   - 仅在当前浏览器标签页会话期间有效
 *   - 关闭标签页后数据自动清除
 *   - 每个标签页独立存储，互不影响
 * 选择 sessionStorage 而非 localStorage 的原因：
 *   医疗系统涉及敏感个人信息，关闭浏览器后自动登出更安全
 *
 * 使用方式：
 *   import { useUserStore } from '../stores/user'
 *   const userStore = useUserStore()
 *   userStore.setUser(userData, 'patient')  // 登录成功后存储
 *   userStore.clearUser()                    // 退出登录时清除
 *   userStore.user   // 读取当前用户信息
 *   userStore.role   // 读取当前用户角色
 */

import { defineStore } from 'pinia'
import { ref } from 'vue'

/**
 * 定义并导出用户 Store
 *
 * defineStore 第一个参数 'user' 是 Store 的唯一标识名
 * 第二个参数是 setup 函数（与 Vue 3 Composition API 风格一致）
 *
 * 使用 setup 语法定义 Store 的好处：
 *   - 与 Vue 组件 setup 写法一致，学习成本低
 *   - 可以使用 ref、computed 等响应式 API
 *   - 类型推断更加友好
 */
export const useUserStore = defineStore('user', () => {
  /**
   * 用户状态：当前登录用户信息
   *
   * 初始化时从 sessionStorage 读取上次存储的用户信息
   * JSON.parse('null') → null，表示初始无用户登录
   * 若之前登录过（同一标签页会话内），则恢复登录状态
   */
  const user = ref(JSON.parse(sessionStorage.getItem('user') || 'null'))

  /**
   * 角色状态：当前登录用户的角色
   *
   * 初始化时从 sessionStorage 读取上次存储的角色
   * 若未存储则为空字符串，表示未登录状态
   */
  const role = ref(sessionStorage.getItem('role') || '')

  /**
   * 设置用户信息（登录成功时调用）
   *
   * 同时更新内存状态和 sessionStorage 持久化存储
   * 这样即使页面刷新（在同一标签页内），用户状态也能恢复
   *
   * @param {object} u - 用户信息对象（后端返回的用户数据）
   * @param {string} r - 用户角色标识（patient / doctor / nurse / admin）
   */
  function setUser(u, r) {
    // 更新内存中的响应式状态
    user.value = u
    role.value = r
    // 同步写入 sessionStorage 持久化
    // 注意：user 对象需要 JSON.stringify 序列化，role 是字符串直接存储
    sessionStorage.setItem('user', JSON.stringify(u))
    sessionStorage.setItem('role', r)
  }

  /**
   * 清除用户信息（退出登录时调用）
   *
   * 将内存状态重置为初始值，同时清除 sessionStorage 中的持久化数据
   * 确保用户登出后无法访问受保护的页面
   */
  function clearUser() {
    // 重置内存状态
    user.value = null
    role.value = ''
    // 清除 sessionStorage 持久化数据
    sessionStorage.removeItem('user')
    sessionStorage.removeItem('role')
  }

  // 返回需要暴露的状态和方法
  // Pinia 会将返回值转换为 Store 的属性和方法
  return { user, role, setUser, clearUser }
})
