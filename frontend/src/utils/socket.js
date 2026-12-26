import { useChatStore } from '@/stores/chat'

/**
 * WebSocket 单例（spec §13.5 / §13.8）：
 * - 全局只建一次连接（不放在组件 onMounted 里）；页面切走不断开；
 * - 心跳 30 秒 PING；断线按 1→2→4→8→30 秒指数退避重连；
 * - 重连成功后向监听者广播 { type: '__OPEN__' }，由聊天页发送 SYNC 补拉；
 * - 所有服务端帧统一分发给监听者；NEW_MSG / READ_ACK 时刷新总未读数。
 */

let ws = null
let heartbeatTimer = null
let reconnectTimer = null
let reconnectAttempt = 0
let manualClose = false
let currentToken = ''
const listeners = new Set()

const HEARTBEAT_MS = 30000
const BACKOFF_MS = [1000, 2000, 4000, 8000, 30000]

function buildUrl(token) {
  const proto = window.location.protocol === 'https:' ? 'wss' : 'ws'
  return `${proto}://${window.location.host}/ws/chat?token=${encodeURIComponent(token)}`
}

function notify(message) {
  for (const fn of listeners) {
    try {
      fn(message)
    } catch {
      // 单个监听者异常不影响其他监听者
    }
  }
}

function startHeartbeat() {
  stopHeartbeat()
  heartbeatTimer = setInterval(() => {
    if (isSocketOpen()) {
      ws.send(JSON.stringify({ type: 'PING' }))
    }
  }, HEARTBEAT_MS)
}

function stopHeartbeat() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

function scheduleReconnect() {
  if (manualClose || !currentToken) {
    return
  }
  const delay = BACKOFF_MS[Math.min(reconnectAttempt, BACKOFF_MS.length - 1)]
  reconnectAttempt += 1
  reconnectTimer = setTimeout(() => {
    reconnectTimer = null
    open(currentToken)
  }, delay)
}

function open(token) {
  if (ws && (ws.readyState === WebSocket.OPEN || ws.readyState === WebSocket.CONNECTING)) {
    return
  }
  const sock = new WebSocket(buildUrl(token))
  ws = sock
  sock.onopen = () => {
    reconnectAttempt = 0
    useChatStore().setConnected(true)
    startHeartbeat()
    notify({ type: '__OPEN__' })
  }
  sock.onmessage = (ev) => {
    let msg
    try {
      msg = JSON.parse(ev.data)
    } catch {
      return
    }
    if (msg.type === 'NEW_MSG' || msg.type === 'READ_ACK') {
      useChatStore().refreshUnread()
    }
    notify(msg)
  }
  sock.onclose = () => {
    useChatStore().setConnected(false)
    stopHeartbeat()
    if (ws === sock) {
      ws = null
    }
    scheduleReconnect()
  }
  sock.onerror = () => {
    // onclose 随后触发，由重连逻辑处理
  }
}

export function connectSocket(token) {
  if (!token) {
    return
  }
  manualClose = false
  currentToken = token
  if (reconnectTimer) {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  }
  if (ws && (ws.readyState === WebSocket.OPEN || ws.readyState === WebSocket.CONNECTING)) {
    return
  }
  reconnectAttempt = 0
  open(token)
}

export function closeSocket() {
  manualClose = true
  currentToken = ''
  if (reconnectTimer) {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  }
  stopHeartbeat()
  if (ws) {
    try {
      ws.close()
    } catch {
      // 忽略
    }
    ws = null
  }
  try {
    useChatStore().setConnected(false)
  } catch {
    // 忽略
  }
}

export function isSocketOpen() {
  return !!ws && ws.readyState === WebSocket.OPEN
}

/** 仅在连接可用时发送；返回是否已发送（false 表示需走 HTTP 兜底） */
export function sendRaw(frame) {
  if (isSocketOpen()) {
    ws.send(JSON.stringify(frame))
    return true
  }
  return false
}

export function onSocketMessage(fn) {
  listeners.add(fn)
  return () => listeners.delete(fn)
}
