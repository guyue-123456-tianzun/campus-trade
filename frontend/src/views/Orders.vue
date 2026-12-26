<template>
  <div class="orders-page">
    <div class="head">
      <h2>我的订单</h2>
      <el-radio-group v-model="role" @change="onRoleChange">
        <el-radio-button value="bought">我买到的</el-radio-button>
        <el-radio-button value="sold">我卖出的</el-radio-button>
      </el-radio-group>
    </div>

    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="status" placeholder="全部状态" clearable class="w-150" @change="handleSearch">
          <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
      </div>

      <el-table v-loading="loading" :data="list" empty-text="暂无订单">
        <el-table-column label="商品" min-width="260">
          <template #default="{ row }">
            <div class="cell-item" @click="router.push(`/orders/${row.id}`)">
              <el-image :src="row.itemCover || undefined" fit="cover" class="cover">
                <template #error><div class="cover-fallback">无图</div></template>
              </el-image>
              <div>
                <div class="cell-title">{{ row.itemTitle }}</div>
                <div class="cell-sub">订单号 {{ row.orderNo }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="金额" width="100">
          <template #default="{ row }">¥{{ row.amount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="orderStatusTagType(row.status)" size="small">{{ row.statusText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="role === 'bought' ? '卖家' : '买家'" width="100">
          <template #default="{ row }">{{ row.counterpartyNickname || '-' }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="下单时间" width="170" />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/orders/${row.id}`)">查看详情</el-button>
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
import { getBoughtOrders, getSoldOrders } from '@/api/order'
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

const role = ref('bought')
const status = ref(null)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (status.value !== null && status.value !== undefined && status.value !== '') {
      params.status = status.value
    }
    const fn = role.value === 'bought' ? getBoughtOrders : getSoldOrders
    const data = await fn(params)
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

function onRoleChange() {
  status.value = null
  handleSearch()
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

.toolbar {
  margin-bottom: 12px;
}

.w-150 {
  width: 150px;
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
</style>
