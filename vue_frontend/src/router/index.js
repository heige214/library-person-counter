import { createRouter, createWebHashHistory } from 'vue-router'
import Home from '../views/Home.vue'
import Login from '../views/Login.vue'
import AdminLayout from '../layouts/AdminLayout.vue'
import Dashboard from '../views/Dashboard.vue'
import History from '../views/History.vue'
import Monitor from '../views/Monitor.vue'
import Control from '../views/Control.vue'

const routes = [
  { path: '/', name: 'Home', component: Home },
  { path: '/login', name: 'Login', component: Login },
  {
    path: '/admin',
    component: AdminLayout,
    meta: { requiresAuth: true },
    redirect: '/admin/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: Dashboard, meta: { title: '仪表盘' } },
      { path: 'history', name: 'History', component: History, meta: { title: '历史记录' } },
      { path: 'monitor', name: 'Monitor', component: Monitor, meta: { title: '实时监控' } },
      { path: 'control', name: 'Control', component: Control, meta: { title: '检测控制' } },
    ],
  },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
})

// 路由守卫：未登录访问 /admin/* 时跳转到登录页
router.beforeEach(async (to, from, next) => {
  if (to.meta.requiresAuth) {
    try {
      const res = await fetch('/api/admin/check')
      const data = await res.json()
      if (data.authenticated) {
        next()
      } else {
        next('/login')
      }
    } catch {
      next('/login')
    }
  } else {
    next()
  }
})

export default router
