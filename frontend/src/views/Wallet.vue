<template>
  <div class="wallet-page">
    <h2>我的钱包</h2>

    <el-row :gutter="20">
      <el-col :xs="24" :md="8">
        <el-card shadow="never" class="balance-card">
          <div class="label">可用余额（元）</div>
          <div class="balance">¥ {{ wallet.balance }}</div>
          <div class="sub">订单支付后资金由平台托管，确认收货才结算给卖家</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="16">
        <el-card shadow="never" class="recharge-card">
          <template #header>模拟充值</template>
          <div class="recharge-row">
            <el-input-number v-model="amount" :min="0.01" :max="1000" :precision="2" :step="10" />
            <el-button type="primary" :loading="recharging" @click="handleRecharge">充值</el-button>
            <span class="hint">单笔 0.01 ~ 1000.00（演示环境虚拟充值）</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="flows-card">
      <template #header>资金流水</template>
      <el-table v-loading="loadingFlows" :data="flows" empty-text="暂无流水">
        <el-table-column prop="createdAt" label="时间" width="170" />
        <el-table-column prop="typeText" label="类型" width="110" />
        <el-table-column label="金额" width="120">
          <template #default="{ row }">
            <span :class="String(row.amount).startsWith('-') ? 'out' : 'in'">{{ row.amount }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="balanceAfter" label="变动后余额" width="120" />
        <el-table-column prop="remark" label="备注" min-width="180" />
      </el-table>
      <div class="pager">
        <el-pagination
          v-model:current-page="page"
          background
          layout="prev, pager, next, total"
          :total="total"
          :page-size="size"
          @current-change="loadFlows"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getFlows, getWallet, recharge } from '@/api/wallet'

const wallet = ref({ balance: '0.00' })
const flows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const amount = ref(50)
const recharging = ref(false)
const loadingFlows = ref(false)

async function loadWallet() {
  wallet.value = await getWallet()
}

async function loadFlows() {
  loadingFlows.value = true
  try {
    const data = await getFlows(page.value, size.value)
    flows.value = data.list || []
    total.value = data.total || 0
  } catch {
    // 拦截器已提示
  } finally {
    loadingFlows.value = false
  }
}

async function handleRecharge() {
  if (!amount.value || amount.value < 0.01) {
    ElMessage.warning('请输入有效的充值金额')
    return
  }
  recharging.value = true
  try {
    const data = await recharge(amount.value)
    wallet.value = data
    ElMessage.success('充值成功')
    page.value = 1
    await loadFlows()
  } catch {
    // 拦截器已提示
  } finally {
    recharging.value = false
  }
}

onMounted(async () => {
  try {
    await Promise.all([loadWallet(), loadFlows()])
  } catch {
    // 拦截器已提示
  }
})
</script>

<style scoped>
.wallet-page h2 {
  margin: 8px 0 20px;
  font-size: 22px;
}

.balance-card {
  margin-bottom: 20px;
  background: linear-gradient(135deg, #ecfdf5, #f0f9ff);
}

.label {
  color: #6b7280;
  font-size: 13px;
}

.balance {
  font-size: 32px;
  font-weight: 700;
  color: #059669;
  margin: 8px 0;
  font-family: ui-monospace, 'SF Mono', Menlo, Consolas, monospace;
}

.sub {
  color: #9ca3af;
  font-size: 12px;
  line-height: 1.6;
}

.recharge-card {
  margin-bottom: 20px;
}

.recharge-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.hint {
  color: #9ca3af;
  font-size: 12px;
}

.flows-card {
  margin-top: 4px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

.in {
  color: #059669;
  font-family: ui-monospace, 'SF Mono', Menlo, Consolas, monospace;
}

.out {
  color: #dc2626;
  font-family: ui-monospace, 'SF Mono', Menlo, Consolas, monospace;
}
</style>
