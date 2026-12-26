<template>
  <div class="admin-users">
    <h2>用户管理</h2>

    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model.trim="keyword" placeholder="按学号 / 昵称搜索" clearable class="w-220" @keyup.enter="handleSearch" @clear="handleSearch" />
        <el-select v-model="status" placeholder="全部状态" clearable class="w-140" @change="handleSearch">
          <el-option label="正常" :value="0" />
          <el-option label="禁用" :value="1" />
          <el-option label="限制发布" :value="2" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="list" empty-text="暂无用户">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="用户" min-width="170">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="32" :src="row.avatar || undefined">{{ (row.nickname || '用').slice(0, 1) }}</el-avatar>
              <div>
                <div class="name">{{ row.nickname }} <el-tag v-if="row.role === 1" type="danger" size="small" effect="plain">管理员</el-tag></div>
                <div class="sub">{{ row.studentNo }} · {{ row.campus || '-' }} · {{ row.college || '-' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="认证" width="90">
          <template #default="{ row }">
            <el-tag :type="row.certStatus === 2 ? 'success' : 'info'" size="small">{{ certStatusText(row.certStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="userStatusTag(row.status)" size="small">{{ userStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
        <el-table-column prop="lastLoginAt" label="最近登录" width="170" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <template v-if="row.role !== 1">
              <el-button v-if="row.status !== 0" link type="success" @click="changeStatus(row, 0, '恢复正常')">恢复正常</el-button>
              <el-button v-if="row.status !== 2" link type="warning" @click="changeStatus(row, 2, '限制发布')">限制发布</el-button>
              <el-button v-if="row.status !== 1" link type="danger" @click="changeStatus(row, 1, '禁用')">禁用</el-button>
            </template>
            <span v-else class="muted">—</span>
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
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminUsers, updateUserStatus } from '@/api/admin'
import { certStatusText } from '@/utils/format'

const keyword = ref('')
const status = ref(null)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)

function userStatusText(s) {
  return { 0: '正常', 1: '禁用', 2: '限制发布' }[s] ?? '未知'
}

function userStatusTag(s) {
  return { 0: 'success', 1: 'danger', 2: 'warning' }[s] ?? 'info'
}

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (keyword.value) params.keyword = keyword.value
    if (status.value !== null && status.value !== undefined && status.value !== '') params.status = status.value
    const data = await getAdminUsers(params)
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

async function changeStatus(row, newStatus, actionText) {
  let confirmText = `确定将用户「${row.nickname}（${row.studentNo}）」设为「${actionText}」吗？`
  if (newStatus === 1) {
    confirmText = `确定禁用用户「${row.nickname}」吗？禁用后：立即踢下线其 WebSocket 连接、已有 Token 立即失效、其在售商品将被自动下架（source=2，卖家不可自行重新上架）。`
  }
  try {
    await ElMessageBox.confirm(confirmText, actionText, { type: newStatus === 1 ? 'warning' : 'info' })
  } catch {
    return
  }
  try {
    await updateUserStatus(row.id, { status: newStatus })
    ElMessage.success(`已${actionText}`)
    load()
  } catch {
    // 拦截器已提示
  }
}

onMounted(load)
</script>

<style scoped>
.admin-users h2 {
  margin: 0 0 16px;
  font-size: 20px;
}

.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.w-220 { width: 220px; }
.w-140 { width: 140px; }

.user-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.name {
  font-weight: 500;
  line-height: 1.4;
}

.sub {
  color: #9ca3af;
  font-size: 12px;
  margin-top: 2px;
}

.muted {
  color: #cbd5e1;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
