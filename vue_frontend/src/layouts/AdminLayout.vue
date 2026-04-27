<template>
  <el-container class="layout-container">
    <!-- 侧边栏（桌面端） -->
    <el-aside class="desktop-sidebar" width="220px">
      <div class="sidebar-logo">
        <el-icon size="24" color="#409eff"><Monitor /></el-icon>
        <span>人数统计系统</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409eff"
        router
      >
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <span>仪表盘</span>
        </el-menu-item>
        <el-menu-item index="/admin/history">
          <el-icon><Timer /></el-icon>
          <span>历史记录</span>
        </el-menu-item>
        <el-menu-item index="/admin/monitor">
          <el-icon><VideoCamera /></el-icon>
          <span>实时监控</span>
        </el-menu-item>
        <el-menu-item index="/admin/control">
          <el-icon><Setting /></el-icon>
          <span>检测控制</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <!-- 右侧内容区 -->
    <el-container>
      <!-- 顶部导航 -->
      <el-header class="layout-header">
        <!-- 移动端汉堡菜单按钮 -->
        <el-button class="hamburger-btn" text @click="drawerVisible = true">
          <el-icon size="22"><Expand /></el-icon>
        </el-button>
        <span style="flex:1"></span>
        <span class="header-user">
          <el-icon><User /></el-icon>
          管理员：{{ username }}
        </span>
        <el-button type="danger" size="small" @click="handleLogout">退出登录</el-button>
      </el-header>

      <!-- 页面主体 -->
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>

    <!-- 移动端抽屉导航 -->
    <el-drawer
      v-model="drawerVisible"
      direction="ltr"
      size="240px"
      :with-header="false"
    >
      <div class="drawer-logo">
        <el-icon size="24" color="#409eff"><Monitor /></el-icon>
        <span>人数统计系统</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        background-color="#fff"
        text-color="#333"
        active-text-color="#409eff"
        router
        @select="drawerVisible = false"
      >
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <span>仪表盘</span>
        </el-menu-item>
        <el-menu-item index="/admin/history">
          <el-icon><Timer /></el-icon>
          <span>历史记录</span>
        </el-menu-item>
        <el-menu-item index="/admin/monitor">
          <el-icon><VideoCamera /></el-icon>
          <span>实时监控</span>
        </el-menu-item>
        <el-menu-item index="/admin/control">
          <el-icon><Setting /></el-icon>
          <span>检测控制</span>
        </el-menu-item>
      </el-menu>
    </el-drawer>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { logout } from '../api/admin'
import { connectStomp, disconnectStomp } from '../utils/socket'

const router = useRouter()
const route = useRoute()
const username = ref('管理员')
const drawerVisible = ref(false)

const activeMenu = computed(() => route.path)

onMounted(() => {
  connectStomp(
    (data) => {
      console.log('[WS] 人数更新:', data)
    },
    (data) => {
      console.log('[WS] 告警:', data)
    }
  )
})

onUnmounted(() => {
  disconnectStomp()
})

async function handleLogout() {
  try {
    await logout()
  } catch {
    // ignore
  }
  disconnectStomp()
  router.push('/login')
}
</script>

<style scoped>
.layout-container {
  height: 100vh;
}

/* 桌面端侧边栏 */
.desktop-sidebar {
  background-color: #304156;
  overflow-y: auto;
}

.sidebar-logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 16px;
  font-weight: bold;
  gap: 8px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.layout-header {
  display: flex;
  align-items: center;
  border-bottom: 1px solid #e6e6e6;
  background: #fff;
  gap: 8px;
}

.header-user {
  color: #666;
  margin-right: 16px;
  white-space: nowrap;
}

.layout-main {
  background-color: #f0f2f5;
}

/* 移动端汉堡按钮 — 桌面端隐藏 */
.hamburger-btn {
  display: none;
}

/* 抽屉菜单 */
.drawer-logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: bold;
  gap: 8px;
  color: #333;
  border-bottom: 1px solid #eee;
}

/* ========== 响应式：屏幕 < 768px ========== */
@media (max-width: 768px) {
  .desktop-sidebar {
    display: none;
  }

  .hamburger-btn {
    display: inline-flex;
  }

  .header-user {
    font-size: 13px;
    margin-right: 8px;
  }

  .header-user .el-icon {
    display: none;
  }

  .layout-main {
    padding: 12px;
  }
}
</style>
