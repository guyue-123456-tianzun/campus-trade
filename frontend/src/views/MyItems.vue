<template>
  <div class="my-items">
    <div class="head">
      <h2>我的商品</h2>
      <el-button type="primary" @click="router.push('/items/new')">发布商品</el-button>
    </div>

    <el-card shadow="never">
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <el-tab-pane v-for="t in tabs" :key="t.name" :label="t.label" :name="t.name" />
      </el-tabs>

      <el-table v-loading="loading" :data="list" empty-text="暂无商品">
        <el-table-column label="商品" min-width="260">
          <template #default="{ row }">
            <div class="cell-item" @click="router.push(`/items/${row.id}`)">
              <el-image :src="row.coverUrl || undefined" fit="cover" class="cover">
                <template #error><div class="cover-fallback">无图</div></template>
              </el-image>
              <div class="cell-title">{{ row.title }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="价格" width="100">
          <template #default="{ row }">¥{{ row.price }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="itemStatusTagType(row.status)" size="small">{{ row.statusText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="浏览 / 收藏" width="110">
          <template #default="{ row }">
            <span class="stats">{{ row.viewCount ?? 0 }} / {{ row.favCount ?? 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="200">
          <template #default="{ row }">
            <span v-if="row.status === 5" class="remark danger">驳回原因：{{ row.auditRemark || '-' }}</span>
            <span v-else-if="row.offShelfSource" class="remark">下架来源：{{ row.offShelfSourceText }}</span>
            <span v-else class="remark muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="updatedAt" label="更新时间" width="170" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 1 || row.status === 5" link type="primary" @click="router.push(`/items/${row.id}/edit`)">
              {{ row.status === 5 ? '修改并重提' : '编辑' }}
            </el-button>
            <el-button v-if="row.status === 1" link type="warning" @click="handleOffShelf(row)">下架</el-button>
            <el-button
              v-if="row.status === 4 && [1, 3].includes(row.offShelfSource)"
              link
              type="success"
              @click="handleRelist(row)"
            >重新上架</el-button>
            <el-button v-if="[0, 1, 4, 5].includes(row.status)" link type="danger" @click="handleDelete(row)">删除</el-button>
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
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteItem, getMyItems, offShelfItem, relistItem } from '@/api/item'
import { itemStatusTagType } from '@/utils/format'

const router = useRouter()

const tabs = [
  { name: 'all', label: '全部' },
  { name: '0', label: '待审核' },
  { name: '1', label: '在售' },
  { name: '2', label: '已锁定' },
  { name: '3', label: '已售出' },
  { name: '4', label: '已下架' },
  { name: '5', label: '审核驳回' },
  { name: '6', label: '已删除' },
]

const activeTab = ref('all')
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (activeTab.value !== 'all') {
      params.status = Number(activeTab.value)
    }
    const data = await getMyItems(params)
    list.value = data.list || []
    total.value = data.total || 0
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function onTabChange() {
  page.value = 1
  load()
}

async function handleOffShelf(row) {
  await ElMessageBox.confirm(`确定下架「${row.title}」吗？`, '下架商品', { type: 'warning' })
  await offShelfItem(row.id)
  ElMessage.success('已下架')
  load()
}

async function handleRelist(row) {
  await ElMessageBox.confirm(`确定重新上架「${row.title}」吗？`, '重新上架', { type: 'info' })
  await relistItem(row.id)
  ElMessage.success('已重新上架')
  load()
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除「${row.title}」吗？删除后不再公开展示。`, '删除商品', { type: 'warning' })
  await deleteItem(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 8px 0 16px;
}

.head h2 {
  margin: 0;
  font-size: 22px;
}

.cell-item {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.cover {
  width: 48px;
  height: 48px;
  border-radius: 6px;
  flex-shrink: 0;
  background: #f3f4f6;
}

.cover-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  font-size: 11px;
}

.cell-title {
  line-height: 1.5;
}

.remark {
  font-size: 12px;
  color: #6b7280;
}

.remark.danger {
  color: #dc2626;
}

.remark.muted {
  color: #cbd5e1;
}

.stats {
  color: #6b7280;
  font-size: 13px;
  font-variant-numeric: tabular-nums;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
