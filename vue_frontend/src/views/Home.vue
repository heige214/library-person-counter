<template>
  <div class="home-page">
    <!-- 背景装饰 -->
    <div class="bg-decoration"></div>

    <!-- 主内容 -->
    <div class="content">
      <!-- 标题 -->
      <div class="title">
        <el-icon size="40" color="#409eff"><School /></el-icon>
        <h1>图书馆在馆人数</h1>
      </div>

      <!-- 大数字 -->
      <div class="count-display">
        <span class="count-number" :class="{ 'count-up': countAnim === 'up', 'count-down': countAnim === 'down' }">
          {{ displayCount }}
        </span>
        <span class="count-unit">人</span>
      </div>

      <!-- 副信息 -->
      <div class="info">
        <span>数据每 3 秒自动刷新</span>
        <span class="dot">·</span>
        <span>更新时间：{{ updateTime }}</span>
      </div>

      <!-- 连接状态 -->
      <div class="status-bar">
        <span class="status-dot" :class="wsConnected ? 'connected' : 'polling'"></span>
        <span>{{ wsConnected ? 'WebSocket 实时连接' : '定时轮询中' }}</span>
      </div>

      <!-- 底部 -->
      <div class="footer">
        <el-button type="primary" @click="$router.push('/login')">管理员登录</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { getCurrentCount } from '../api/public'
import { connectStomp, disconnectStomp, getConnected } from '../utils/socket'

const displayCount = ref('--')
const updateTime = ref('')
const wsConnected = ref(false)
const countAnim = ref('')

let pollTimer = null

// 获取当前人数
async function fetchCount() {
  try {
    const res = await getCurrentCount()
    const newCount = res.data.current
    if (displayCount.value !== '--' && displayCount.value !== newCount) {
      countAnim.value = newCount > displayCount.value ? 'up' : 'down'
      setTimeout(() => (countAnim.value = ''), 500)
    }
    displayCount.value = newCount
  } catch {
    // 服务不可用时显示 --
  }
  updateTime.value = new Date().toLocaleTimeString()
}

onMounted(() => {
  // 尝试 WebSocket 连接
  connectStomp(
    (data) => {
      wsConnected.value = true
      const newCount = data.current
      if (displayCount.value !== '--' && displayCount.value !== newCount) {
        countAnim.value = newCount > displayCount.value ? 'up' : 'down'
        setTimeout(() => (countAnim.value = ''), 500)
      }
      displayCount.value = newCount
      updateTime.value = new Date().toLocaleTimeString()
    },
    () => {}
  )

  // 轮询作为后备
  fetchCount()
  pollTimer = setInterval(fetchCount, 3000)

  // 3 秒后检查 WebSocket 是否连接成功
  setTimeout(() => {
    wsConnected.value = getConnected()
  }, 3000)
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
  disconnectStomp()
})
</script>

<style scoped>
.home-page {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  position: relative;
  overflow: hidden;
}

.bg-decoration {
  position: absolute;
  width: 600px;
  height: 600px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.05);
  top: -200px;
  right: -200px;
}

.content {
  text-align: center;
  color: #fff;
  z-index: 1;
}

.title {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin-bottom: 40px;
}

.title h1 {
  font-size: 28px;
  font-weight: 400;
  letter-spacing: 4px;
}

.count-display {
  margin-bottom: 30px;
  line-height: 1;
}

.count-number {
  font-size: 160px;
  font-weight: bold;
  transition: all 0.3s;
  display: inline-block;
}

.count-number.count-up {
  color: #67c23a;
  transform: scale(1.05);
}

.count-number.count-down {
  color: #e6a23c;
  transform: scale(0.95);
}

.count-unit {
  font-size: 36px;
  margin-left: 10px;
  opacity: 0.8;
}

@media (max-width: 768px) {
  .title h1 {
    font-size: 20px;
    letter-spacing: 2px;
  }
  .count-number {
    font-size: 100px;
  }
  .count-unit {
    font-size: 24px;
  }
  .info {
    font-size: 12px;
  }
  .info .dot {
    margin: 0 4px;
  }
}

@media (max-width: 480px) {
  .count-number {
    font-size: 72px;
  }
  .count-unit {
    font-size: 20px;
  }
  .title h1 {
    font-size: 18px;
  }
}

.info {
  font-size: 14px;
  opacity: 0.7;
  margin-bottom: 20px;
}

.dot {
  margin: 0 8px;
}

.status-bar {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  font-size: 13px;
  opacity: 0.6;
  margin-bottom: 60px;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #999;
}

.status-dot.connected {
  background: #67c23a;
  box-shadow: 0 0 6px #67c23a;
}

.status-dot.polling {
  background: #e6a23c;
}

.footer {
  margin-top: 20px;
}
</style>
