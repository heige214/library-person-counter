<template>
  <div class="monitor-page">
    <el-card shadow="hover">
      <template #header>
        <div style="display: flex; align-items: center; gap: 12px">
          <span>实时监控画面</span>
          <el-tag :type="isLive ? 'success' : 'danger'" size="small">
            {{ isLive ? '直播中' : '已断开' }}
          </el-tag>
        </div>
      </template>

      <!-- 视频画面 -->
      <div class="video-container">
        <img :src="frameSrc" alt="监控画面" @load="onFrameLoad" @error="onFrameError" />
        <div v-if="!isLive" class="video-overlay">
          <el-icon size="48" color="#999"><VideoPause /></el-icon>
          <p>等待视频帧...</p>
        </div>
      </div>

      <!-- 控制提示 -->
      <div style="text-align: center; margin-top: 12px; color: #999; font-size: 13px">
        画面每 200ms 自动刷新 · 需先在"检测控制"页启动视频分析
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'

const frameSrc = ref('')
const isLive = ref(false)
let timer = null
let errorCount = 0

function updateFrame() {
  // 添加时间戳防止浏览器缓存
  frameSrc.value = '/api/public/frame?_t=' + Date.now()
}

function onFrameLoad() {
  isLive.value = true
  errorCount = 0
}

function onFrameError() {
  errorCount++
  isLive.value = false
  // 连续错误超过 10 次则停止自动刷新
  if (errorCount > 10) {
    clearInterval(timer)
    timer = null
  }
}

onMounted(() => {
  updateFrame()
  timer = setInterval(updateFrame, 200)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.video-container {
  position: relative;
  background: #000;
  border-radius: 8px;
  overflow: hidden;
  min-height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.video-container img {
  width: 100%;
  height: auto;
  max-height: 70vh;
  object-fit: contain;
}

.video-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.5);
  color: #fff;
}

@media (max-width: 768px) {
  .video-container {
    min-height: 200px;
  }
}
</style>
