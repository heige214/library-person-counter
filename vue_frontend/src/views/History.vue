<template>
  <div class="history-page">
    <!-- 查询条件 -->
    <el-card shadow="hover" style="margin-bottom: 20px">
      <el-form :inline="true" :model="query">
        <el-form-item label="选择日期">
          <el-date-picker
            v-model="query.date"
            type="date"
            placeholder="选择日期"
            value-format="YYYY-MM-DD"
            :disabled-date="disabledDate"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="doSearch">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 折线图 -->
    <el-card shadow="hover" style="margin-bottom: 20px">
      <template #header>
        <span>小时级进出趋势（{{ query.date || '今天' }}）</span>
      </template>
      <div ref="chartRef" class="chart-box"></div>
    </el-card>

    <!-- 进出记录表格 -->
    <el-card shadow="hover">
      <template #header>
        <span>详细进出记录</span>
      </template>
      <el-table :data="records" border stripe style="width: 100%" v-loading="loading">
        <el-table-column label="编号" width="80">
          <template #default="{ $index }">
            {{ ((pagination.page) * pagination.size + $index + 1).toString().padStart(3, '0') }}
          </template>
        </el-table-column>
        <el-table-column prop="entryTime" label="时间" width="200">
          <template #default="{ row }">
            {{ formatTime(row.entryTime) }}
          </template>
        </el-table-column>
        <el-table-column prop="direction" label="方向" width="120">
          <template #default="{ row }">
            <el-tag :type="row.direction === 'IN' ? 'success' : 'warning'" size="small">
              {{ row.direction === 'IN' ? '进馆' : '出馆' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div style="display: flex; justify-content: center; margin-top: 20px">
        <el-pagination
          v-if="pagination.total > 0"
          background
          :small="isMobile"
          :layout="paginationLayout"
          :total="pagination.total"
          :page-size="pagination.size"
          :current-page="pagination.page + 1"
          :page-sizes="[10, 15, 30, 50]"
          @current-change="onPageChange"
          @size-change="onSizeChange"
        />
      </div>

      <!-- 空状态 -->
      <el-empty v-if="!loading && records.length === 0" description="暂无记录" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getRecords, getHourlyStats } from '../api/admin'

const query = reactive({
  date: new Date().toISOString().split('T')[0], // 默认今天
})

const records = ref([])
const loading = ref(false)
const chartRef = ref(null)
const isMobile = ref(window.innerWidth < 768)
const pagination = reactive({
  page: 0,
  size: 15,
  total: 0,
})
const paginationLayout = computed(() => isMobile.value ? 'prev, pager, next' : 'total, prev, pager, next, sizes')
let chartInstance = null

window.addEventListener('resize', () => {
  isMobile.value = window.innerWidth < 768
})

// 禁用未来日期
function disabledDate(time) {
  return time.getTime() > Date.now()
}

// 格式化时间
function formatTime(timeStr) {
  if (!timeStr) return '-'
  return timeStr.replace('T', ' ').substring(0, 19)
}

// 渲染折线图
function renderChart(stats) {
  if (!chartRef.value || stats.length === 0) return

  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
  }

  const hours = stats.map((s) => s.hour + ':00')
  const inData = stats.map((s) => s.inCount)
  const outData = stats.map((s) => s.outCount)

  chartInstance.setOption({
    tooltip: {
      trigger: 'axis',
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
        type: 'line',
        data: inData,
        smooth: true,
        symbol: 'circle',
        lineStyle: { width: 2, color: '#52c41a' },
        itemStyle: { color: '#52c41a' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(82, 196, 26, 0.3)' },
            { offset: 1, color: 'rgba(82, 196, 26, 0.05)' },
          ]),
        },
      },
      {
        name: '出馆',
        type: 'line',
        data: outData,
        smooth: true,
        symbol: 'circle',
        lineStyle: { width: 2, color: '#fa8c16' },
        itemStyle: { color: '#fa8c16' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(250, 140, 22, 0.3)' },
            { offset: 1, color: 'rgba(250, 140, 22, 0.05)' },
          ]),
        },
      },
    ],
  })
}

// 切换页码
function onPageChange(val) {
  pagination.page = val - 1
  search()
}

// 切换每页条数
function onSizeChange(val) {
  pagination.size = val
  pagination.page = 0
  search()
}

// 查询（重置到第一页）
function doSearch() {
  pagination.page = 0
  search()
}

// 查询数据
async function search() {
  loading.value = true
  try {
    const [recordsRes, statsRes] = await Promise.all([
      getRecords(query.date, pagination.page, pagination.size),
      getHourlyStats(query.date),
    ])
    records.value = recordsRes.data.content
    pagination.total = recordsRes.data.totalElements
    pagination.page = recordsRes.data.number
    pagination.size = recordsRes.data.size
    await nextTick()
    renderChart(statsRes.data)
  } catch (e) {
    console.error('查询失败', e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  search()
})
</script>

<style scoped>
.chart-box {
  height: 350px;
}

@media (max-width: 768px) {
  .chart-box {
    height: 240px;
  }

  .el-table {
    font-size: 13px;
  }
}
</style>
