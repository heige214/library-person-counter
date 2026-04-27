<template>
  <div class="control-page">
    <el-row :gutter="[20, 16]">
      <!-- 左：检测控制 -->
      <el-col :xs="24" :sm="12">
        <el-card shadow="hover">
          <template #header>
            <span>检测控制</span>
          </template>

          <!-- Python 服务状态 -->
          <div style="margin-bottom: 20px">
            <span style="margin-right: 12px">Python 检测服务：</span>
            <el-tag :type="pythonOnline ? 'success' : 'danger'" size="small">
              {{ pythonOnline ? '在线' : '离线' }}
            </el-tag>
          </div>

          <!-- 控制按钮 -->
          <el-space wrap :size="8">
            <el-button type="success" :icon="VideoPlay" :loading="controlLoading" @click="sendControl('start')">
              启动检测
            </el-button>
            <el-button type="warning" :icon="VideoPause" :loading="controlLoading" @click="sendControl('stop')">
              暂停检测
            </el-button>
            <el-button type="primary" :icon="Refresh" :loading="controlLoading" @click="sendControl('resume')">
              恢复检测
            </el-button>
          </el-space>
        </el-card>

        <!-- 告警设置 -->
        <el-card shadow="hover" style="margin-top: 20px">
          <template #header>
            <span>告警设置</span>
          </template>

          <el-form :model="alertForm" :label-width="isMobile ? '80px' : '120px'">
            <el-form-item label="人数上限">
              <el-input-number
                v-model="alertForm.maxCapacity"
                :min="1"
                :max="9999"
                :style="isMobile ? 'width:140px' : 'width:200px'"
              />
              <span class="alert-hint">当前在馆人数超过此值将触发告警</span>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="saveAlertConfig">保存设置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <!-- 右：告警日志 -->
      <el-col :xs="24" :sm="12">
        <el-card shadow="hover">
          <template #header>
            <div style="display: flex; align-items: center; gap: 8px">
              <el-icon color="#e6a23c"><WarningFilled /></el-icon>
              <span>告警日志</span>
            </div>
          </template>

          <el-table :data="alerts" stripe style="width: 100%" max-height="500" v-loading="alertLoading">
            <el-table-column prop="createdAt" label="时间" width="180">
              <template #default="{ row }">
                {{ formatTime(row.createdAt) }}
              </template>
            </el-table-column>
            <el-table-column prop="message" label="告警内容" min-width="200" />
            <el-table-column prop="resolved" label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="row.resolved ? 'info' : 'danger'" size="small">
                  {{ row.resolved ? '已处理' : '未处理' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>

          <el-empty v-if="!alertLoading && alerts.length === 0" description="暂无告警" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { VideoPlay, VideoPause, Refresh } from '@element-plus/icons-vue'
import {
  controlDetection,
  getPythonStatus,
  getAlertConfig,
  setAlertConfig,
  getAlerts,
} from '../api/admin'

const controlLoading = ref(false)
const pythonOnline = ref(false)
const alertLoading = ref(false)
const alerts = ref([])
const isMobile = ref(window.innerWidth < 768)

window.addEventListener('resize', () => {
  isMobile.value = window.innerWidth < 768
})

const alertForm = reactive({
  maxCapacity: 100,
})

// 格式化时间
function formatTime(timeStr) {
  if (!timeStr) return '-'
  return timeStr.replace('T', ' ').substring(0, 19)
}

// 发送控制指令
async function sendControl(action) {
  controlLoading.value = true
  try {
    const res = await controlDetection(action)
    ElMessage.success(res.data.message || '操作成功')
  } catch (e) {
    ElMessage.error(e.response?.data?.error || '操作失败')
  } finally {
    controlLoading.value = false
  }
}

// 保存告警配置
async function saveAlertConfig() {
  try {
    await setAlertConfig(alertForm.maxCapacity)
    ElMessage.success('告警上限已设置为 ' + alertForm.maxCapacity + ' 人')
  } catch (e) {
    ElMessage.error('保存失败')
  }
}

// 加载数据
async function loadData() {
  // 检查 Python 服务状态
  try {
    const res = await getPythonStatus()
    pythonOnline.value = res.data.online
  } catch {
    pythonOnline.value = false
  }

  // 获取告警配置
  try {
    const res = await getAlertConfig()
    alertForm.maxCapacity = res.data.maxCapacity
  } catch {
    // ignore
  }

  // 获取告警日志
  alertLoading.value = true
  try {
    const res = await getAlerts()
    alerts.value = res.data
  } catch {
    // ignore
  } finally {
    alertLoading.value = false
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.alert-hint {
  margin-left: 12px;
  color: #999;
  font-size: 13px;
}

@media (max-width: 768px) {
  .alert-hint {
    display: none;
  }
}
</style>
