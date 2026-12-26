<template>
  <div class="admin-refunds">
    <h2>退款仲裁</h2>

    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="status" placeholder="全部状态" clearable class="w-170" @change="handleSearch">
          <el-option label="待处理（卖家可处理）" :value="0" />
          <el-option label="已同意" :value="1" />
          <el-option label="已拒绝（待仲裁）" :value="2" />
          <el-option label="仲裁退款" :value="3" />
          <el-option label="仲裁驳回" :value="4" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="list" empty-text="暂无退款单">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="订单" min-width="220">
          <template #default="{ row }">
            <div class="cell-title">{{ row.itemTitle }}</div>
            <div class="cell-sub">{{ row.orderNo }} · ¥{{ row.amount }}</div>
          </template>
        </el-table-column>
        <el-table-column label="买家 → 卖家" width="150">
          <template #default="{ row }">{{ row.buyerNickname }} → {{ row.sellerNickname }}</template>
        </el-table-column>
        <el-table-column label="来源" width="96">
          <template #default="{ row }">{{ row.fromStatus === 20 ? '20 待交付' : '30 待确认' }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="退款理由" min-width="160" show-overflow-tooltip />
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag size="small" :type="refundTagType(row.status)">{{ row.statusText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处理信息" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.result || row.rejectReason || '—' }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="申请时间" width="170" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 2 && row.orderStatus === 70">
              <el-button link type="success" @click="openArbitrate(row, true)">支持买家</el-button>
              <el-button link type="danger" @click="openArbitrate(row, false)">支持卖家</el-button>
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

    <el-dialog v-model="dialog.visible" :title="dialog.supportBuyer ? '仲裁：支持买家' : '仲裁：支持卖家'" width="480px">
      <p class="dialog-item">订单：{{ dialog.itemTitle }}（金额 ¥{{ dialog.amount }}，退款来源 {{ dialog.fromStatus }}）</p>
      <el-alert
        :type="dialog.supportBuyer ? 'success' : 'warning'"
        :closable="false"
        show-icon
        class="mb"
        :title="dialog.supportBuyer
          ? '支持买家：订单 70→80，托管资金原路退回买家；来源 20 时商品回在售，来源 30 时商品置已下架（source=3）。'
          : (dialog.fromStatus === 30
            ? '支持卖家：订单 70→30，并重置自动确认计时（deliver_time=裁决时间）；商品保持已售出。'
            : '支持卖家：订单 70→20（未交付，deliver_time 保持为空）；商品保持已锁定。')"
      />
      <el-input v-model="dialog.remark" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="裁决说明（选填）" />
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitArbitrate">确认裁决</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminArbitrateRefund, adminGetRefunds } from '@/api/order'
import { refundTagType } from '@/utils/format'

const status = ref(null)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const submitting = ref(false)

const dialog = reactive({ visible: false, id: null, itemTitle: '', amount: '', fromStatus: null, supportBuyer: true, remark: '' })

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (status.value !== null && status.value !== undefined && status.value !== '') {
      params.status = status.value
    }
    const data = await adminGetRefunds(params)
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

function openArbitrate(row, supportBuyer) {
  Object.assign(dialog, {
    visible: true,
    id: row.id,
    itemTitle: row.itemTitle,
    amount: row.amount,
    fromStatus: row.fromStatus,
    supportBuyer,
    remark: '',
  })
}

async function submitArbitrate() {
  submitting.value = true
  try {
    await adminArbitrateRefund(dialog.id, { supportBuyer: dialog.supportBuyer, remark: dialog.remark })
    ElMessage.success('裁决已生效')
    dialog.visible = false
    load()
  } catch {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.admin-refunds h2 {
  margin: 0 0 16px;
  font-size: 20px;
}

.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
}

.w-170 {
  width: 190px;
}

.cell-title {
  line-height: 1.5;
}

.cell-sub {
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

.dialog-item {
  margin: 0 0 10px;
  color: #4b5563;
  font-size: 13px;
}

.mb {
  margin-bottom: 12px;
}
</style>
