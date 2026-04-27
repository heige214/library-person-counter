import request from './request'

/**
 * 公开接口
 */
export function getCurrentCount() {
  return request.get('/api/public/current-count')
}
