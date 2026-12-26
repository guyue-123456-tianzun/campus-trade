<template>
  <div class="chat-page">
    <!-- 左侧：会话列表 -->
    <el-card shadow="never" class="session-panel">
      <template #header>
        <div class="panel-head">
          <span>消息</span>
          <el-tag size="small" :type="chatStore.connected ? 'success' : 'info'" effect="plain">
            {{ chatStore.connected ? '在线' : '离线' }}
          </el-tag>
        </div>
      </template>
      <div v-loading="loadingSessions" class="session-list">
        <el-empty v-if="!loadingSessions && sessions.length === 0" description="暂无私聊，去商品详情点「联系卖家」" :image-size="70" />
        <div
          v-for="s in sessions"
          :key="s.id"
          class="session-item"
          :class="{ active: s.id === currentId }"
          @click="selectSession(s)"
        >
          <el-avatar :size="40" :src="s.peerAvatar || undefined">{{ (s.peerNickname || '聊').slice(0, 1) }}</el-avatar>
          <div class="session-main">
            <div class="session-top">
              <span class="peer-name">{{ s.peerNickname || '用户' + s.peerId }}</span>
              <span class="last-time">{{ shortTime(s.lastTime) }}</span>
            </div>
            <div class="session-bottom">
              <span class="last-msg">{{ s.lastMsg || '暂无消息' }}</span>
              <el-badge v-if="s.unread > 0" :value="s.unread" :max="99" class="unread-badge" />
            </div>
            <div v-if="s.itemId > 0" class="item-chip">商品：{{ s.itemTitle || ('#' + s.itemId) }}</div>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 右侧：对话区 -->
    <el-card shadow="never" class="chat-panel" :body-style="{ padding: '0', display: 'flex', flexDirection: 'column', height: '100%' }">
      <template v-if="currentSession">
        <div class="chat-head">
          <div class="head-left">
            <el-avatar :size="32" :src="currentSession.peerAvatar || undefined">{{ (currentSession.peerNickname || '聊').slice(0, 1) }}</el-avatar>
            <span class="head-name">{{ currentSession.peerNickname || '用户' }}</span>
            <el-link v-if="currentSession.itemId > 0" type="primary" class="head-item" @click="router.push(`/items/${currentSession.itemId}`)">
              来自商品：{{ currentSession.itemTitle || ('#' + currentSession.itemId) }}
            </el-link>
          </div>
          <span class="head-tip">消息实时推送，离线后重连自动补拉</span>
        </div>

        <div ref="listRef" v-loading="loadingMsgs" class="msg-list">
          <div v-if="hasMore" class="load-more">
            <el-button link type="primary" :loading="loadingMore" @click="loadOlder">加载更早的消息</el-button>
          </div>
          <template v-for="(m, idx) in messages" :key="m.clientMsgId || m.id || idx">
            <!-- 系统消息 -->
            <div v-if="m.type === 5" class="sys-msg">
              <span class="sys-text">{{ m.content }}</span>
              <span class="sys-time">{{ shortTime(m.createdAt) }}</span>
            </div>
            <!-- 普通消息 / 商品卡片 -->
            <div v-else class="msg-row" :class="m.fromUserId === meId ? 'mine' : 'theirs'">
              <el-avatar v-if="m.fromUserId !== meId" :size="32" :src="currentSession.peerAvatar || undefined" class="msg-avatar">
                {{ (currentSession.peerNickname || '对').slice(0, 1) }}
              </el-avatar>
              <div class="msg-body">
                <!-- 商品卡片（type=3） -->
                <div v-if="m.type === 3" class="item-card-msg" @click="goItemCard(m)">
                  <el-image :src="cardOf(m).cover || undefined" fit="cover" class="card-cover">
                    <template #error><div class="card-cover-fallback">商品</div></template>
                  </el-image>
                  <div class="card-info">
                    <div class="card-title">{{ cardOf(m).title || '商品' }}</div>
                    <div class="card-price">¥{{ cardOf(m).price || '0.00' }}</div>
                    <div class="card-state">{{ cardOf(m).status === 1 ? '在售 · 点击查看' : '已不在售' }}</div>
                  </div>
                </div>
                <!-- 文本消息：只用 {{ }} 插值，绝不使用 v-html -->
                <div v-else class="bubble">{{ m.content }}</div>
                <div class="msg-meta">
                  <span>{{ shortTime(m.createdAt) }}</span>
                  <template v-if="m.fromUserId === meId">
                    <span v-if="m.status === -1" class="sending">发送中…</span>
                    <span v-else-if="m.status === -2" class="failed">发送失败</span>
                    <span v-else-if="m.status === 2" class="read">已读</span>
                    <span v-else class="sent">已发送</span>
                  </template>
                </div>
              </div>
            </div>
          </template>
          <el-empty v-if="!loadingMsgs && messages.length === 0" description="还没有消息，打个招呼吧" :image-size="70" />
        </div>

        <div class="input-area">
          <el-input
            v-model="input"
            type="textarea"
            :rows="2"
            resize="none"
            maxlength="2000"
            placeholder="输入消息，Enter 发送，Shift+Enter 换行（含敏感词会被替换为 *）"
            @keydown.enter.exact.prevent="handleSend"
          />
          <el-button type="primary" :loading="sending" @click="handleSend">发送</el-button>
        </div>
      </template>
      <div v-else class="no-session">
        <el-empty description="选择左侧会话开始聊天" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMessages, getSessions, markReadHttp, sendChatMessageHttp } from '@/api/chat'
import { connectSocket, isSocketOpen, onSocketMessage, sendRaw } from '@/utils/socket'
import { useChatStore } from '@/stores/chat'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const chatStore = useChatStore()

const sessions = ref([])
const currentId = ref(null)
const messages = ref([])
const hasMore = ref(false)
const loadingSessions = ref(false)
const loadingMsgs = ref(false)
const loadingMore = ref(false)
const sending = ref(false)
const input = ref('')
const listRef = ref(null)
let unsubscribe = null
let cardCache = new WeakMap()

const meId = computed(() => userStore.userInfo?.id)
const currentSession = computed(() => sessions.value.find((s) => s.id === currentId.value) || null)

function shortTime(t) {
  if (!t) return ''
  const s = String(t)
  return s.length >= 16 ? s.slice(5, 16) : s
}

function datePart(t) {
  if (!t) return ''
  const s = String(t)
  return s.length >= 10 ? s.slice(0, 10) : s
}

function nowString() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

function genClientMsgId() {
  return 'c-' + Date.now() + '-' + Math.random().toString(36).slice(2, 10)
}

function cardOf(m) {
  let parsed = cardCache.get(m)
  if (!parsed) {
    try {
      parsed = JSON.parse(m.content)
    } catch {
      parsed = {}
    }
    cardCache.set(m, parsed)
  }
  return parsed
}

function scrollToBottom() {
  nextTick(() => {
    const el = listRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

function lastRealId() {
  for (let i = messages.value.length - 1; i >= 0; i--) {
    const id = messages.value[i].id
    if (typeof id === 'number' && id > 0) return id
  }
  return 0
}

function sortMessages() {
  messages.value.sort((a, b) => {
    const ai = typeof a.id === 'number' ? a.id : Number.MAX_SAFE_INTEGER
    const bi = typeof b.id === 'number' ? b.id : Number.MAX_SAFE_INTEGER
    return ai - bi
  })
}

async function loadSessions() {
  loadingSessions.value = true
  try {
    const data = await getSessions()
    sessions.value = data || []
  } catch {
    // 拦截器已提示
  } finally {
    loadingSessions.value = false
  }
}

async function selectSession(s) {
  if (!s || s.id === currentId.value) return
  currentId.value = s.id
  messages.value = []
  hasMore.value = false
  await loadMessages()
}

async function loadMessages() {
  if (!currentId.value) return
  loadingMsgs.value = true
  try {
    const data = await getMessages(currentId.value, { size: 30 })
    const list = (data.list || []).slice().reverse()
    messages.value = list
    hasMore.value = !!data.hasMore
    scrollToBottom()
    markReadNow()
  } catch {
    // 拦截器已提示
  } finally {
    loadingMsgs.value = false
  }
}

async function loadOlder() {
  if (!currentId.value || !hasMore.value || loadingMore.value) return
  const oldest = messages.value.length ? messages.value[0].id : 0
  if (!oldest) return
  loadingMore.value = true
  const el = listRef.value
  const prevHeight = el ? el.scrollHeight : 0
  try {
    const data = await getMessages(currentId.value, { lastId: oldest, size: 30 })
    const older = (data.list || []).slice().reverse()
    messages.value = [...older, ...messages.value]
    hasMore.value = !!data.hasMore
    await nextTick()
    if (el) el.scrollTop = el.scrollHeight - prevHeight
  } catch {
    // 拦截器已提示
  } finally {
    loadingMore.value = false
  }
}

async function markReadNow() {
  const sid = currentId.value
  if (!sid) return
  const lastId = lastRealId()
  if (!lastId) return
  const s = sessions.value.find((x) => x.id === sid)
  if (s) s.unread = 0
  if (isSocketOpen()) {
    sendRaw({ type: 'READ', sessionId: sid, lastMsgId: lastId })
  } else {
    try {
      await markReadHttp(sid, lastId)
    } catch {
      // 忽略
    }
  }
  chatStore.refreshUnread()
}

function applyAck({ clientMsgId, msgId, time }) {
  const m = messages.value.find((x) => x.clientMsgId === clientMsgId)
  if (!m) return
  m.id = msgId
  m.status = 0
  if (time) m.createdAt = time
  sortMessages()
  const s = sessions.value.find((x) => x.id === m.sessionId)
  if (s) {
    s.lastMsg = m.type === 3 ? '[商品] ' + (cardOf(m).title || '') : m.content
    s.lastTime = m.createdAt
  }
}

function markFailed(clientMsgId) {
  const m = messages.value.find((x) => x.clientMsgId === clientMsgId)
  if (m) m.status = -2
}

function previewOf(data) {
  if (data.type === 3) {
    try {
      return '[商品] ' + (JSON.parse(data.content).title || '')
    } catch {
      return '[商品]'
    }
  }
  const s = String(data.content || '')
  return s.length > 30 ? s.slice(0, 30) + '…' : s
}

function handleIncoming(msg) {
  if (!msg || !msg.type) return
  switch (msg.type) {
    case '__OPEN__': {
      chatStore.refreshUnread()
      loadSessions().then(() => {
        if (currentId.value && isSocketOpen()) {
          sendRaw({ type: 'SYNC', sessionId: currentId.value, sinceId: lastRealId() })
        }
      })
      break
    }
    case 'NEW_MSG': {
      const d = msg.data
      if (!d) break
      let s = sessions.value.find((x) => x.id === d.sessionId)
      if (d.sessionId === currentId.value) {
        if (!messages.value.some((m) => m.id === d.msgId)) {
          messages.value.push({
            id: d.msgId,
            sessionId: d.sessionId,
            fromUserId: d.fromUserId,
            toUserId: d.toUserId,
            type: d.type,
            content: d.content,
            status: 0,
            createdAt: d.time,
          })
          scrollToBottom()
        }
        if (d.fromUserId !== meId.value && isSocketOpen()) {
          sendRaw({ type: 'READ', sessionId: d.sessionId, lastMsgId: d.msgId })
        }
      }
      if (s) {
        s.lastMsg = previewOf(d)
        s.lastTime = d.time
        if (d.sessionId !== currentId.value && d.toUserId === meId.value) {
          s.unread = (s.unread || 0) + 1
        }
        sessions.value = [s, ...sessions.value.filter((x) => x.id !== s.id)]
      } else {
        loadSessions()
      }
      break
    }
    case 'ACK':
      applyAck(msg)
      break
    case 'READ_ACK': {
      if (msg.sessionId === currentId.value) {
        messages.value.forEach((m) => {
          if (m.fromUserId === meId.value && typeof m.id === 'number' && m.status === 0) {
            m.status = 2
          }
        })
      }
      chatStore.refreshUnread()
      break
    }
    case 'SYNC_RESP': {
      if (msg.sessionId === currentId.value) {
        const existing = new Set(messages.value.filter((m) => typeof m.id === 'number').map((m) => m.id))
        let added = 0
        for (const d of msg.messages || []) {
          if (!existing.has(d.id)) {
            messages.value.push(d)
            existing.add(d.id)
            added += 1
          }
        }
        if (added > 0) {
          sortMessages()
          scrollToBottom()
        }
        if (msg.hasMore && msg.messages && msg.messages.length) {
          sendRaw({ type: 'SYNC', sessionId: msg.sessionId, sinceId: msg.messages[msg.messages.length - 1].id })
        } else if (added > 0) {
          markReadNow()
        }
      }
      break
    }
    case 'ERROR': {
      if (msg.clientMsgId) markFailed(msg.clientMsgId)
      ElMessage.error(msg.message || '操作失败')
      break
    }
    default:
      break
  }
}

async function handleSend() {
  const content = input.value.trim()
  if (!content || !currentSession.value) return
  const peerId = currentSession.value.peerId
  const itemId = currentSession.value.itemId || 0
  const clientMsgId = genClientMsgId()
  const optimistic = {
    id: 'tmp-' + clientMsgId,
    sessionId: currentId.value,
    fromUserId: meId.value,
    toUserId: peerId,
    type: 1,
    content,
    status: -1,
    clientMsgId,
    createdAt: nowString(),
  }
  messages.value.push(optimistic)
  input.value = ''
  scrollToBottom()

  const frame = { type: 'TEXT', toUserId: peerId, itemId, content, clientMsgId }
  if (sendRaw(frame)) {
    return
  }
  // WebSocket 不可用：走 HTTP 兜底（同一 Service）
  sending.value = true
  try {
    const vo = await sendChatMessageHttp({ toUserId: peerId, itemId, content, clientMsgId })
    applyAck({ clientMsgId, msgId: vo.id, time: vo.createdAt })
  } catch {
    markFailed(clientMsgId)
  } finally {
    sending.value = false
  }
}

function goItemCard(m) {
  let itemId = cardOf(m).itemId
  if (!itemId) itemId = currentSession.value?.itemId
  if (itemId) router.push(`/items/${itemId}`)
}

defineExpose({ datePart })

onMounted(async () => {
  connectSocket(userStore.token)
  unsubscribe = onSocketMessage(handleIncoming)
  await loadSessions()
  chatStore.refreshUnread()
  const q = Number(route.query.sessionId || 0)
  if (q && sessions.value.some((s) => s.id === q)) {
    await selectSession(sessions.value.find((s) => s.id === q))
  } else if (sessions.value.length) {
    await selectSession(sessions.value[0])
  }
})

onBeforeUnmount(() => {
  if (unsubscribe) unsubscribe()
})
</script>

<style scoped>
.chat-page {
  display: flex;
  gap: 16px;
  height: calc(100vh - 160px);
  min-height: 520px;
}

.session-panel {
  width: 300px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
}

.session-panel :deep(.el-card__body) {
  padding: 0;
  flex: 1;
  overflow-y: auto;
}

.session-panel :deep(.el-card__header) {
  padding: 12px 16px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
}

.session-list {
  min-height: 120px;
}

.session-item {
  display: flex;
  gap: 10px;
  padding: 12px;
  cursor: pointer;
  border-bottom: 1px solid #f1f5f9;
}

.session-item:hover {
  background: #f8fafc;
}

.session-item.active {
  background: #eef2ff;
}

.session-main {
  flex: 1;
  min-width: 0;
}

.session-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 6px;
}

.peer-name {
  font-weight: 600;
  font-size: 14px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.last-time {
  color: #9ca3af;
  font-size: 11px;
  flex-shrink: 0;
}

.session-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-top: 3px;
}

.last-msg {
  color: #6b7280;
  font-size: 12px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.unread-badge {
  flex-shrink: 0;
}

.item-chip {
  margin-top: 4px;
  color: #9ca3af;
  font-size: 11px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.chat-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.chat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  border-bottom: 1px solid rgba(148, 163, 184, 0.25);
  background: rgba(255, 255, 255, 0.35);
  gap: 10px;
}

.head-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.head-name {
  font-weight: 600;
}

.head-item {
  font-size: 12px;
  max-width: 320px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.head-tip {
  color: #9ca3af;
  font-size: 12px;
  flex-shrink: 0;
}

.msg-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  background: rgba(255, 255, 255, 0.28);
}

.load-more {
  text-align: center;
  margin-bottom: 8px;
}

.sys-msg {
  text-align: center;
  margin: 8px 0;
  color: #94a3b8;
  font-size: 12px;
}

.sys-text {
  background: #e2e8f0;
  padding: 3px 10px;
  border-radius: 10px;
}

.sys-time {
  margin-left: 6px;
}

.msg-row {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.msg-row.mine {
  justify-content: flex-end;
}

.msg-row.theirs {
  justify-content: flex-start;
}

.msg-avatar {
  flex-shrink: 0;
}

.msg-body {
  max-width: 72%;
  display: flex;
  flex-direction: column;
}

.msg-row.mine .msg-body {
  align-items: flex-end;
}

.bubble {
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid rgba(255, 255, 255, 0.75);
  border-radius: 10px;
  padding: 8px 12px;
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}

.msg-row.mine .bubble {
  background: rgba(219, 234, 254, 0.92);
  border-color: rgba(191, 219, 254, 0.9);
}

.item-card-msg {
  display: flex;
  gap: 10px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(255, 255, 255, 0.75);
  border-radius: 10px;
  padding: 8px;
  width: 260px;
  cursor: pointer;
}

.item-card-msg:hover {
  border-color: #93c5fd;
}

.card-cover {
  width: 56px;
  height: 56px;
  border-radius: 6px;
  flex-shrink: 0;
  background: #f3f4f6;
}

.card-cover-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  font-size: 11px;
}

.card-info {
  min-width: 0;
}

.card-title {
  font-size: 13px;
  line-height: 1.4;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.card-price {
  color: #e11d48;
  font-weight: 700;
  margin-top: 2px;
}

.card-state {
  color: #9ca3af;
  font-size: 11px;
  margin-top: 2px;
}

.msg-meta {
  margin-top: 2px;
  font-size: 11px;
  color: #9ca3af;
  display: flex;
  gap: 6px;
}

.sending {
  color: #9ca3af;
}

.sent {
  color: #9ca3af;
}

.read {
  color: #059669;
}

.failed {
  color: #dc2626;
}

.input-area {
  display: flex;
  gap: 10px;
  padding: 12px 16px;
  border-top: 1px solid rgba(148, 163, 184, 0.25);
  align-items: flex-end;
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
}

.no-session {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

@media (max-width: 768px) {
  .chat-page {
    flex-direction: column;
    height: auto;
  }

  .session-panel {
    width: 100%;
    max-height: 240px;
  }

  .chat-panel {
    min-height: 480px;
  }

  .head-tip {
    display: none;
  }
}
</style>
