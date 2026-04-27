<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="[20, 16]" style="margin-bottom: 20px">
      <el-col :xs="24" :sm="8">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-icon" style="background: #e6f7ff">
              <el-icon size="28" color="#1890ff"><User /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">当前在馆</div>
              <div class="stat-value" style="color: #1890ff">{{ dashboard.currentCount }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-icon" style="background: #f6ffed">
              <el-icon size="28" color="#52c41a"><Top /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">今日进馆</div>
              <div class="stat-value" style="color: #52c41a">{{ dashboard.todayIn }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-icon" style="background: #fff7e6">
              <el-icon size="28" color="#fa8c16"><Bottom /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">今日出馆</div>
              <div class="stat-value" style="color: #fa8c16">{{ dashboard.todayOut }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 24 小时柱状图 -->
    <el-card shadow="hover">
      <template #header>
        <span>近 24 小时人流量（按小时）</span>
      </template>
      <div ref="chartRef" class="chart-box"></div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick, watch } from 'vue'
import * as echarts from 'echarts'
import { getDashboard } from '../api/admin'

// 仪表盘数据
const dashboard = reactive({
  currentCount: 0,
  todayIn: 0,
  todayOut: 0,
  hourlyStats: [],
})

const chartRef = ref(null)
let chartInstance = null
let timer = null

// 渲染柱状图
function renderChart() {
  if (!chartRef.value || dashboard.hourlyStats.length === 0) return

  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
  }

  const hours = dashboard.hourlyStats.map((s) => s.hour + ':00')
  const inData = dashboard.hourlyStats.map((s) => s.inCount)
  const outData = dashboard.hourlyStats.map((s) => s.outCount)

  chartInstance.setOption({
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
    },
    legend: {
      data: ['进馆', '出馆'],
      top: 0,
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true,
    },
    xAxis: {
      type: 'category',
      data: hours,
      axisLabel: { rotate: 45, fontSize: 11 },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
    },
    series: [
      {
        name: '进馆',
        type: 'bar',
        data: inData,
        itemStyle: { color: '#52c41a', borderRadius: [4, 4, 0, 0] },
        barWidth: '35%',
      },
      {
        name: '出馆',
        type: 'bar',
        data: outData,
        itemStyle: { color: '#fa8c16', borderRadius: [4, 4, 0, 0] },
        barWidth: '35%',
      },
    ],
  })
}

// 加载仪表盘数据
async function loadDashboard() {
  try {
    const res = await getDashboard()
    Object.assign(dashboard, res.data)
    await nextTick()
    renderChart()
  } catch {
    console.error('加载仪表盘失败')
  }
}

// 监听窗口变化，自适应图表
function onResize() {
  chartInstance?.resize()
}

onMounted(() => {
  loadDashboard()
  timer = setInterval(loadDashboard, 5000) // 每 5 秒刷新
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  window.removeEventListener('resize', onResize)
  chartInstance?.dispose()
})
</script>

<style scoped>
.stat-card {
  display: flex;
  align-items: center;
  gap: 20px;
}

.stat-icon {
  width: 64px;
  height: 64px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.stat-label {
  font-size: 14px;
  color: #999;
  margin-bottom: 4px;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
}

.chart-box {
  height: 400px;
}

@media (max-width: 768px) {
  .stat-card {
    gap: 12px;
  }
  .stat-icon {
    width: 48px;
    height: 48px;
  }
  .stat-value {
    font-size: 24px;
  }
  .chart-box {
    height: 280px;
  }
}
</style>
