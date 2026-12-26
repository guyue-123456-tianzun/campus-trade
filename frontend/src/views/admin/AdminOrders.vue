<template>
  <div class="admin-orders">
    <h2>订单管理</h2>

    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="status" placeholder="全部状态" clearable class="w-140" @change="handleSearch">
          <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-input v-model.trim="keyword" placeholder="订单号 / 商品标题" clearable class="w-220" @keyup.enter="handleSearch" @clear="handleSearch" />
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="list" empty-text="暂无订单">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="订单" min-width="230">
          <template #default="{ row }">
            <div class="cell-title">{{ row.itemTitle }}</div>
            <div class="cell-sub">{{ row.orderNo }}</div>
          </template>
        </el-table-column>
        <el-table-column label="买家 → 卖家" width="150">
          <template #default="{ row }">{{ row.buyerNickname }} → {{ row.sellerNickname }}</template>
        </el-table-column>
        <el-table-column label="金额" width="90">
          <template #default="{ row }">¥{{ row.amount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="orderStatusTagType(row.status)" size="small">{{ row.statusText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="下单时间" width="170" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/items/${row.itemId}`)">看商品</el-button>
            <el-button link type="warning" @click="openMessages(row)">聊天取证</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="page"
          background
          layout="prev, pager, next, total"
          :total="total"
          :page-size="size"
          @current-change="load"
        />
      </div>
    </el-card>

    <el-dialog v-model="msgDialog.visible" title="仲裁聊天取证（只读）" width="620px">
      <p class="dialog-item">
        订单 #{{ msgDialog.orderId }} · {{ msgDialog.itemTitle }} —— 仅展示该订单买家与卖家关于该商品的会话消息
      </p>
      <div v-loading="msgDialog.loading" class="msg-box">
        <el-empty v-if="!msgDialog.loading && msgDialog.messages.length === 0" description="该订单买卖双方暂无聊天记录" :image-size="70" />
        <div v-for="m in msgDialog.messages" :key="m.id" class="msg-line">
          <span class="msg-from">{{ senderName(m) }}</span>
          <span class="msg-time">{{ m.createdAt }}</span>
          <div class="msg-content">{{ m.content }}</div>
        </div>
      </div>
      <div class="msg-more">
        <el-button v-if="msgDialog.hasMore" link type="primary" :loading="msgDialog.loadingMore" @click="loadMoreMessages">加载更早消息</el-button>
      </div>
      <template #footer>
        <el-button @click="msgDialog.visible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getAdminOrderMessages, getAdminOrders } from '@/api/admin'
import { orderStatusTagType } from '@/utils/format'

const router = useRouter()

const statusOptions = [
  { value: 10, label: '待付款' },
  { value: 20, label: '待交付' },
  { value: 30, label: '待确认' },
  { value: 40, label: '已完成' },
  { value: 60, label: '退款中' },
  { value: 70, label: '仲裁中' },
  { value: 80, label: '已退款' },
  { value: 90, label: '已取消' },
]

const status = ref(null)
const keyword = ref('')
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)

const msgDialog = reactive({
  visible: false,
  loading: false,
  loadingMore: false,
  orderId: null,
  itemTitle: '',
  buyerId: null,
  sellerId: null,
  messages: [],
  hasMore: false,
})

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (status.value !== null && status.value !== undefined && status.value !== '') params.status = status.value
    if (keyword.value) params.keyword = keyword.value
    const data = await getAdminOrders(params)
    list.value = data.list || []
    total.value = data.total || 0
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  load()
}

function senderName(m) {
  if (m.fromUserId === 0) return '系统'
  if (m.fromUserId === msgDialog.buyerId) return '买家'
  if (m.fromUserId === msgDialog.sellerId) return '卖家'
  return '用户#' + m.fromUserId
}

async function openMessages(row) {
  Object.assign(msgDialog, {
    visible: true,
    loading: true,
    loadingMore: false,
    orderId: row.id,
    itemTitle: row.itemTitle,
    buyerId: row.buyerId,
    sellerId: row.sellerId,
    messages: [],
    hasMore: false,
  })
  try {
    const data = await getAdminOrderMessages(row.id, { size: 30 })
    msgDialog.messages = data.messages || []
    msgDialog.hasMore = !!data.hasMore
  } catch {
    // 拦截器已提示
  } finally {
    msgDialog.loading = false
  }
}

async function loadMoreMessages() {
  const last = msgDialog.messages[msgDialog.messages.length - 1]
  if (!last) return
  msgDialog.loadingMore = true
  try {
    const data = await getAdminOrderMessages(msgDialog.orderId, { lastId: last.id, size: 30 })
    msgDialog.messages = [...msgDialog.messages, ...(data.messages || [])]
    msgDialog.hasMore = !!data.hasMore
  } catch {
    // 拦截器已提示
  } finally {
    msgDialog.loadingMore = false
  }
}

onMounted(load)
</script>

<style scoped>
.admin-orders h2 {
  margin: 0 0 16px;
  font-size: 20px;
}

.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.w-140 { width: 140px; }
.w-220 { width: 220px; }

.cell-title {
  line-height: 1.5;
}

.cell-sub {
  color: #9ca3af;
  font-size: 12px;
  margin-top: 2px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

.dialog-item {
  margin: 0 0 10px;
  color: #4b5563;
  font-size: 13px;
}

.msg-box {
  max-height: 360px;
  overflow-y: auto;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 12px;
}

.msg-line {
  padding: 6px 0;
  border-bottom: 1px dashed #e5e7eb;
}

.msg-line:last-child {
  border-bottom: none;
}

.msg-from {
  font-weight: 600;
  font-size: 12px;
  color: #374151;
}

.msg-time {
  margin-left: 8px;
  color: #9ca3af;
  font-size: 11px;
}

.msg-content {
  margin-top: 3px;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}

.msg-more {
  text-align: center;
  margin-top: 8px;
}
</style>
