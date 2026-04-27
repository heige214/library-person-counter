/**
 * WebSocket 连接工具
 * 使用 STOMP over SockJS 实时接收人数推送
 *
 * 注意：@stomp/stompjs 和 sockjs-client 为动态加载，
 * 如果依赖未安装或加载失败，不影响页面正常使用（自动降级为轮询）
 */

let stompClient = null
let isConnected = false

/**
 * 连接到 WebSocket
 * @param {Function} onCount 收到人数更新时的回调
 * @param {Function} onAlert 收到告警时的回调
 */
export async function connectStomp(onCount, onAlert) {
  // 动态导入 WebSocket 依赖，避免初始化时崩溃
  let StompClient, SockJS
  try {
    const stomp = await import('@stomp/stompjs')
    const sockjs = await import('sockjs-client')
    StompClient = stomp.Client
    SockJS = sockjs.default
  } catch (e) {
    console.warn('[WebSocket] 依赖加载失败，将使用轮询代替:', e.message)
    return
  }

  if (stompClient && isConnected) return

  stompClient = new StompClient({
    webSocketFactory: () => new SockJS('/ws'),
    debug: () => {},
    onConnect: () => {
      isConnected = true
      console.log('[WebSocket] 已连接')

      stompClient.subscribe('/topic/count', (message) => {
        try {
          const data = JSON.parse(message.body)
          onCount?.(data)
        } catch (e) {
          console.error('[WebSocket] 解析消息失败', e)
        }
      })

      stompClient.subscribe('/topic/alert', (message) => {
        try {
          const data = JSON.parse(message.body)
          onAlert?.(data)
        } catch (e) {
          console.error('[WebSocket] 解析告警消息失败', e)
        }
      })
    },
    onDisconnect: () => {
      isConnected = false
      console.log('[WebSocket] 已断开')
    },
    onStompError: (frame) => {
      isConnected = false
      console.error('[WebSocket] STOMP 错误', frame.headers?.['message'])
    },
  })

  stompClient.activate()
}

/**
 * 断开 WebSocket 连接
 */
export function disconnectStomp() {
  if (stompClient) {
    stompClient.deactivate()
    stompClient = null
    isConnected = false
  }
}

/**
 * 是否已连接
 */
export function getConnected() {
  return isConnected
}
