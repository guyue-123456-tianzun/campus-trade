<template>
  <div class="dashboard">
    <h2>管理看板</h2>

    <div v-loading="loading" class="stat-grid">
      <el-card shadow="never" class="stat-card">
        <div class="label">成交额（已完成订单）</div>
        <div class="value accent">¥ {{ stats.gmv || '0.00' }}</div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="label">订单总数 / 今日新增</div>
        <div class="value">{{ stats.orderCount ?? '-' }} <span class="unit">/ {{ stats.todayOrderCount ?? '-' }}</span></div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="label">用户数</div>
        <div class="value">{{ stats.userCount ?? '-' }}</div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="label">商品数 / 在售</div>
        <div class="value">{{ stats.itemCount ?? '-' }} <span class="unit">/ {{ stats.onSaleCount ?? '-' }}</span></div>
      </el-card>
      <el-card shadow="never" class="stat-card warn" @click="router.push('/admin/items')">
        <div class="label">待审核商品</div>
        <div class="value">{{ stats.pendingAuditCount ?? '-' }}</div>
      </el-card>
      <el-card shadow="never" class="stat-card warn" @click="router.push('/admin/refunds')">
        <div class="label">待处理退款</div>
        <div class="value">{{ stats.pendingRefundCount ?? '-' }}</div>
      </el-card>
      <el-card shadow="never" class="stat-card warn" @click="router.push('/admin/reports')">
        <div class="label">待处理举报</div>
        <div class="value">{{ stats.pendingReportCount ?? '-' }}</div>
      </el-card>
    </div>

    <el-card shadow="never" class="mb">
      <template #header>演示工具 · 手动触发定时任务</template>
      <p class="hint">演示「30 分钟超时关闭 / 24 小时自动确认 / 48 小时自动同意退款」时无需等待，直接触发（hot-rank / itemcf 将在 T6 接入）：</p>
      <div class="tasks">
        <el-button :loading="running === 'order-timeout'" @click="run('order-timeout')">关闭超时未付款订单</el-button>
        <el-button :loading="running === 'auto-confirm'" @click="run('auto-confirm')">自动确认收货</el-button>
        <el-button :loading="running === 'refund-auto-agree'" @click="run('refund-auto-agree')">退款超时自动同意</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getDashboard } from '@/api/admin'
import { adminRunTask } from '@/api/order'

const router = useRouter()
const loading = ref(false)
const stats = ref({})
const running = ref('')

async function load() {
  loading.value = true
  try {
    stats.value = await getDashboard()
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

async function run(name) {
  running.value = name
  try {
    const data = await adminRunTask(name)
    ElMessage.success(`任务 ${data.task} 处理 ${data.affected} 条`)
    await load()
  } catch {
    // 拦截器已提示
  } finally {
    running.value = ''
  }
}

onMounted(load)
</script>

<style scoped>
.dashboard h2 {
  margin: 0 0 16px;
  font-size: 20px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.stat-card {
  cursor: default;
}

.stat-card.warn {
  cursor: pointer;
}

.label {
  color: #6b7280;
  font-size: 12px;
  margin-bottom: 6px;
}

.value {
  font-size: 24px;
  font-weight: 700;
  color: #111827;
  font-family: ui-monospace, 'SF Mono', Menlo, Consolas, monospace;
}

.value.accent {
  color: #e11d48;
}

.unit {
  font-size: 14px;
  color: #9ca3af;
  font-weight: 400;
}

.mb {
  margin-bottom: 16px;
}

.hint {
  color: #6b7280;
  font-size: 13px;
  margin: 0 0 12px;
}

.tasks {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
</style>
