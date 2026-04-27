import request from './request'

/**
 * 管理员接口
 */

// 登录
export function login(data) {
  return request.post('/api/admin/login', data)
}

// 退出
export function logout() {
  return request.post('/api/admin/logout')
}

// 检查登录状态
export function checkLogin() {
  return request.get('/api/admin/check')
}

// 仪表盘
export function getDashboard() {
  return request.get('/api/admin/dashboard')
}

// 历史记录（按日期，分页）
export function getRecords(date, page = 0, size = 15) {
  return request.get('/api/admin/records', { params: { date, page, size } })
}

// 小时级统计（按日期）
export function getHourlyStats(date) {
  return request.get('/api/admin/hourly-stats', { params: { date } })
}

// 控制检测任务
export function controlDetection(action) {
  return request.post('/api/admin/control', { action })
}

// 设置告警上限
export function setAlertConfig(maxCapacity) {
  return request.post('/api/admin/alert-config', { maxCapacity })
}

// 获取告警配置
export function getAlertConfig() {
  return request.get('/api/admin/alert-config')
}

// 获取告警列表
export function getAlerts() {
  return request.get('/api/admin/alerts')
}

// Python 服务状态
export function getPythonStatus() {
  return request.get('/api/admin/python-status')
}
