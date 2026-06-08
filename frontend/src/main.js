/**
 * 电子医疗系统 - 应用入口文件 (Application Entry Point)
 *
 * 本文件负责：
 * 1. 创建 Vue 3 应用实例
 * 2. 注册全局插件（Pinia 状态管理、Vue Router 路由、Element Plus UI 组件库）
 * 3. 全局注册 Element Plus 图标组件（使其在任意 Vue 组件中可直接使用）
 * 4. 引入全局样式文件（legacy 主题样式）
 * 5. 将应用挂载到 index.html 中的 #app 元素上
 *
 * 加载顺序说明：
 *   Vue 实例 → Pinia（状态管理）→ Router（路由）→ Element Plus（UI 库）
 *   挂载前所有插件必须完成注册，否则组件内调用会报错。
 */

// 导入 Vue 3 核心创建函数
import { createApp } from 'vue'

// 导入 Pinia：Vue 3 官方推荐的状态管理库，替代 Vuex
import { createPinia } from 'pinia'

// 导入 Element Plus：基于 Vue 3 的企业级 UI 组件库
import ElementPlus from 'element-plus'
// 导入 Element Plus 全局样式（CSS 变量和重置样式）
import 'element-plus/dist/index.css'

// 导入项目自定义的 legacy 主题样式文件
// legacy-dashboard.css：后台管理面板样式
// legacy-public.css：公共页面样式（首页、登录、注册）
import './styles/legacy-dashboard.css'
import './styles/legacy-public.css'

// 导入 Element Plus 图标库的所有图标组件
// 使用 * 导入方式，避免逐个手动注册
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

// 导入根组件
import App from './App.vue'

// 导入路由配置
import router from './router'

// 创建 Vue 3 应用实例
const app = createApp(App)

// 遍历 Element Plus 图标库，将所有图标组件全局注册
// 这样在任何 .vue 文件的 <template> 中都可以直接使用图标组件，
// 例如 <el-icon><Edit /></el-icon>
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

// 注册 Pinia 状态管理插件
// Pinia 采用 setup 风格定义 store，与 Vue 3 Composition API 风格一致
app.use(createPinia())

// 注册 Vue Router 路由插件
// 负责页面导航、地址栏同步、路由守卫等功能
app.use(router)

// 注册 Element Plus UI 插件
// 全局注册所有 Element Plus 组件，无需逐组件引入
app.use(ElementPlus)

// 将 Vue 应用挂载到 DOM 元素 #app 上
// #app 位于项目 public/index.html 中，是 Vue 应用的宿主容器
// 挂载后，Vue 将接管该元素及其内部的所有渲染
app.mount('#app')
