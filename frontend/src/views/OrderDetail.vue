<template>
  <div v-loading="loading" class="order-detail">
    <el-result v-if="notFound" icon="warning" title="订单不可见" :sub-title="errorMsg">
      <template #extra>
        <el-button type="primary" @click="router.push('/orders')">返回订单列表</el-button>
      </template>
    </el-result>

    <template v-else-if="order">
      <div class="back">
        <el-button link type="primary" @click="router.back()">← 返回</el-button>
      </div>

      <el-card shadow="never" class="card">
        <div class="head-row">
          <div>
            <div class="order-no">订单号：{{ order.orderNo }}</div>
            <div class="meta">下单时间：{{ order.createdAt }} · 我是{{ order.viewerRole === 'BUYER' ? '买家' : '卖家' }}</div>
          </div>
          <el-tag :type="orderStatusTagType(order.status)" size="large">{{ order.statusText }}</el-tag>
        </div>

        <el-divider />

        <div class="item-row" @click="goItem">
          <el-image :src="order.itemCover || undefined" fit="cover" class="cover">
            <template #error><div class="cover-fallback">无图</div></template>
          </el-image>
          <div class="item-main">
            <div class="item-title">{{ order.itemTitle }}</div>
            <div class="amount">¥{{ order.amount }}</div>
          </div>
        </div>

        <div v-if="order.status === 10 && order.closeDeadline" class="countdown">
          请在 <b>{{ order.closeDeadline }}</b> 前完成支付，超时订单将自动关闭并释放商品
        </div>

        <!-- 取货码：仅卖家在待交付时可见（由后端裁剪字段，D24） -->
        <div v-if="order.pickupCode" class="pickup-code-box">
          <div class="label">取货码（仅你可见；见面交接时当面出示给买家核验）</div>
          <div class="code">{{ order.pickupCode }}</div>
        </div>

        <!-- 买家核验取货码 -->
        <div v-if="order.viewerRole === 'BUYER' && order.status === 20 && order.pickupCodeReady" class="verify-box">
          <div class="label">输入卖家当面出示的 6 位取货码完成交接</div>
          <div class="verify-row">
            <el-input v-model.trim="verifyCode" maxlength="6" placeholder="6 位取货码" class="verify-input" @keyup.enter="handleVerify" />
            <el-button type="primary" :loading="acting" @click="handleVerify">核验取货码</el-button>
          </div>
        </div>
        <el-alert
          v-else-if="order.viewerRole === 'BUYER' && order.status === 20 && !order.pickupCodeReady"
          type="info"
          :closable="false"
          show-icon
          title="等待卖家生成取货码；见面交接时由卖家出示取货码，你再核验。"
          class="mb"
        />

        <!-- 操作区：按钮可见性只由后端 allowedActions 决定 -->
        <div class="actions">
          <el-button v-if="can('PAY')" type="primary" :loading="acting" @click="act(payOrder, '支付成功，资金已托管')">立即支付 ¥{{ order.amount }}</el-button>
          <el-button v-if="can('CANCEL')" :loading="acting" @click="act(cancelOrder, '订单已取消', '确定取消该订单吗？取消后商品释放回在售。')">取消订单</el-button>
          <el-button v-if="can('GENERATE_PICKUP_CODE')" type="primary" :loading="acting" @click="act(generatePickupCode, '取货码已生成')">
            {{ order.pickupCode ? '查看取货码' : '生成取货码' }}
          </el-button>
          <el-button v-if="can('CONFIRM')" type="success" :loading="acting" @click="act(confirmOrder, '已确认收货，资金已结算给卖家', '确认已收到货并确认收货吗？确认后托管资金将结算给卖家。')">确认收货</el-button>
          <el-button v-if="can('REQUEST_REFUND')" type="warning" plain @click="openRefundDialog">申请退款</el-button>
          <el-button v-if="can('AGREE_REFUND')" type="success" :loading="acting" @click="act(agreeRefund, '已同意退款，资金原路退回', '确定同意退款吗？资金将原路退回买家。')">同意退款</el-button>
          <el-button v-if="can('REJECT_REFUND')" type="danger" plain @click="openRejectDialog">拒绝并说明</el-button>
          <el-button v-if="can('CONTACT_SELLER')" :loading="contacting" @click="contactSeller">联系卖家</el-button>
          <el-button v-if="can('REVIEW')" type="primary" plain @click="openReviewDialog">评价{{ order.viewerRole === 'BUYER' ? '卖家' : '买家' }}</el-button>
        </div>
      </el-card>

      <!-- 退款 / 仲裁信息 -->
      <el-card v-if="order.refund" shadow="never" class="card">
        <template #header>
          <div class="card-head">
            <span>退款 / 仲裁</span>
            <el-tag size="small" :type="refundTagType(order.refund.status)">{{ order.refund.statusText }}</el-tag>
          </div>
        </template>
        <div class="refund-line"><span class="k">申请时订单状态</span><span>{{ order.refund.fromStatus === 20 ? '20 待交付（未交付）' : '30 待确认（已交付）' }}</span></div>
        <div class="refund-line"><span class="k">退款理由</span><span>{{ order.refund.reason }}</span></div>
        <div v-if="order.refund.images && order.refund.images.length" class="refund-imgs">
          <el-image v-for="(img, i) in order.refund.images" :key="i" :src="img" fit="cover" class="refund-img">
            <template #error><div class="cover-fallback">图</div></template>
          </el-image>
        </div>
        <div v-if="order.refund.rejectReason" class="refund-line"><span class="k">卖家拒绝理由</span><span>{{ order.refund.rejectReason }}</span></div>
        <div v-if="order.refund.result" class="refund-line"><span class="k">处理结果</span><span>{{ order.refund.result }}</span></div>
        <div class="refund-line"><span class="k">申请时间</span><span>{{ order.refund.createdAt }}</span></div>
      </el-card>

      <!-- 状态流转时间轴 -->
      <el-card shadow="never" class="card">
        <template #header>状态流转时间轴</template>
        <el-timeline v-if="logs.length">
          <el-timeline-item v-for="log in logs" :key="log.id" :timestamp="log.createdAt" placement="top">
            <div class="log-line">
              <el-tag v-if="log.fromStatus !== null && log.fromStatus !== log.toStatus" size="small" effect="plain">
                {{ orderStatusText(log.fromStatus) }} → {{ orderStatusText(log.toStatus) }}
              </el-tag>
              <el-tag v-else size="small" effect="plain">{{ orderStatusText(log.toStatus) }}</el-tag>
              <span class="log-remark">{{ log.remark }}</span>
              <span class="log-role">{{ operatorRoleText(log.operatorRole) }}</span>
            </div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无记录" :image-size="60" />
      </el-card>

      <!-- 申请退款弹窗 -->
      <el-dialog v-model="refundDialog.visible" title="申请退款" width="460px">
        <el-alert
          type="warning"
          :closable="false"
          show-icon
          :title="order.status === 30 ? '已交付订单退款成功后，商品将置为已下架，需卖家手动重新上架。' : '未交付订单退款成功后，商品将回到在售。'"
          class="mb"
        />
        <el-input v-model="refundDialog.reason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="请填写退款理由（必填）" />
        <template #footer>
          <el-button @click="refundDialog.visible = false">取消</el-button>
          <el-button type="primary" :loading="acting" @click="submitRefund">提交申请</el-button>
        </template>
      </el-dialog>

      <!-- 拒绝退款弹窗 -->
      <el-dialog v-model="rejectDialog.visible" title="拒绝退款" width="460px">
        <el-alert
          type="info"
          :closable="false"
          show-icon
          title="拒绝后订单进入「仲裁中」，由管理员裁决：支持买家则退款；支持卖家则回到申请前的状态。"
          class="mb"
        />
        <el-input v-model="rejectDialog.reason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="拒绝理由（必填，买家可见）" />
        <template #footer>
          <el-button @click="rejectDialog.visible = false">取消</el-button>
          <el-button type="danger" :loading="acting" @click="submitReject">确认拒绝</el-button>
        </template>
      </el-dialog>

      <!-- 评价弹窗 -->
      <el-dialog v-model="reviewDialog.visible" :title="`评价${order.viewerRole === 'BUYER' ? '卖家' : '买家'}`" width="480px">
        <div class="review-row">
          <span class="review-k">评分</span>
          <el-rate v-model="reviewDialog.score" show-text :texts="['很差', '较差', '一般', '不错', '很好']" />
        </div>
        <div class="review-row">
          <span class="review-k">标签</span>
          <el-checkbox-group v-model="reviewDialog.tags">
            <el-checkbox v-for="t in reviewTags" :key="t" :value="t">{{ t }}</el-checkbox>
          </el-checkbox-group>
        </div>
        <el-input v-model="reviewDialog.content" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="说说这次交易体验（选填）" />
        <template #footer>
          <el-button @click="reviewDialog.visible = false">取消</el-button>
          <el-button type="primary" :loading="acting" @click="submitReview">提交评价</el-button>
        </template>
      </el-dialog>
    </template>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  agreeRefund,
  applyRefund,
  cancelOrder,
  confirmOrder,
  generatePickupCode,
  getOrderDetail,
  getOrderLogs,
  payOrder,
  rejectRefund,
  verifyPickupCode,
} from '@/api/order'
import { operatorRoleText, orderStatusTagType, orderStatusText, refundTagType } from '@/utils/format'
import { openChatSession } from '@/api/chat'
import { createReview } from '@/api/social'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const notFound = ref(false)
const errorMsg = ref('')
const acting = ref(false)
const contacting = ref(false)
const order = ref(null)
const logs = ref([])
const verifyCode = ref('')
const refundDialog = reactive({ visible: false, reason: '' })
const rejectDialog = reactive({ visible: false, reason: '' })
const reviewTags = ['描述一致', '爽快', '守时', '书籍干净', '人很好', '性价比高', '发货快']
const reviewDialog = reactive({ visible: false, score: 5, tags: [], content: '' })

function can(action) {
  return !!order.value && (order.value.allowedActions || []).includes(action)
}

async function load() {
  loading.value = true
  notFound.value = false
  try {
    const [detail, logList] = await Promise.all([getOrderDetail(route.params.id), getOrderLogs(route.params.id)])
    order.value = detail
    logs.value = logList || []
  } catch (e) {
    notFound.value = true
    errorMsg.value = e?.message || '订单不存在或无权查看'
  } finally {
    loading.value = false
  }
}

async function act(fn, okMsg, confirmText = '') {
  if (confirmText) {
    try {
      await ElMessageBox.confirm(confirmText, '请确认', { type: 'warning' })
    } catch {
      return
    }
  }
  acting.value = true
  try {
    await fn(order.value.id)
    ElMessage.success(okMsg)
    await load()
  } catch {
    // 拦截器已提示（40003 余额不足 / 40002 状态不允许 / 40004 取货码错误 / 40005 次数过多等）
  } finally {
    acting.value = false
  }
}

async function handleVerify() {
  if (!/^\d{6}$/.test(verifyCode.value)) {
    ElMessage.warning('请输入 6 位取货码')
    return
  }
  acting.value = true
  try {
    await verifyPickupCode(order.value.id, verifyCode.value)
    ElMessage.success('核验成功，货已交接，请确认收货')
    verifyCode.value = ''
    await load()
  } catch {
    // 拦截器已提示
  } finally {
    acting.value = false
  }
}

function openRefundDialog() {
  refundDialog.reason = ''
  refundDialog.visible = true
}

async function submitRefund() {
  if (!refundDialog.reason.trim()) {
    ElMessage.warning('请填写退款理由')
    return
  }
  acting.value = true
  try {
    await applyRefund(order.value.id, { reason: refundDialog.reason.trim() })
    ElMessage.success('退款申请已提交，等待卖家处理')
    refundDialog.visible = false
    await load()
  } catch {
    // 拦截器已提示
  } finally {
    acting.value = false
  }
}

function openRejectDialog() {
  rejectDialog.reason = ''
  rejectDialog.visible = true
}

async function submitReject() {
  if (!rejectDialog.reason.trim()) {
    ElMessage.warning('请填写拒绝理由')
    return
  }
  acting.value = true
  try {
    await rejectRefund(order.value.id, { reason: rejectDialog.reason.trim() })
    ElMessage.success('已拒绝退款，订单进入仲裁中')
    rejectDialog.visible = false
    await load()
  } catch {
    // 拦截器已提示
  } finally {
    acting.value = false
  }
}

function openReviewDialog() {
  reviewDialog.score = 5
  reviewDialog.tags = []
  reviewDialog.content = ''
  reviewDialog.visible = true
}

async function submitReview() {
  acting.value = true
  try {
    await createReview(order.value.id, {
      score: reviewDialog.score,
      tags: reviewDialog.tags,
      content: reviewDialog.content,
    })
    ElMessage.success('评价已提交')
    reviewDialog.visible = false
    await load()
  } catch {
    // 拦截器已提示
  } finally {
    acting.value = false
  }
}

async function contactSeller() {
  contacting.value = true
  try {
    const data = await openChatSession({ targetUserId: order.value.sellerId, itemId: order.value.itemId })
    router.push({ path: '/chat', query: { sessionId: data.id } })
  } catch {
    // 拦截器已提示
  } finally {
    contacting.value = false
  }
}

function goItem() {
  router.push(`/items/${order.value.itemId}`)
}

onMounted(load)
</script>

<style scoped>
.order-detail {
  min-height: 320px;
}

.back {
  margin-bottom: 8px;
}

.card {
  margin-bottom: 16px;
}

.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.order-no {
  font-weight: 600;
}

.meta {
  color: #9ca3af;
  font-size: 12px;
  margin-top: 4px;
}

.item-row {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
}

.cover {
  width: 64px;
  height: 64px;
  border-radius: 8px;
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
  font-size: 12px;
  background: #f3f4f6;
}

.item-title {
  font-weight: 600;
  line-height: 1.5;
}

.amount {
  color: #e11d48;
  font-weight: 700;
  font-size: 20px;
  margin-top: 4px;
  font-family: ui-monospace, 'SF Mono', Menlo, Consolas, monospace;
}

.countdown {
  margin-top: 14px;
  padding: 10px 12px;
  background: #fffbeb;
  border: 1px solid #fde68a;
  border-radius: 8px;
  color: #92400e;
  font-size: 13px;
}

.pickup-code-box {
  margin-top: 14px;
  padding: 14px;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  border-radius: 8px;
  text-align: center;
}

.pickup-code-box .label {
  color: #047857;
  font-size: 13px;
}

.pickup-code-box .code {
  font-size: 34px;
  font-weight: 700;
  letter-spacing: 8px;
  color: #065f46;
  margin-top: 6px;
  font-family: ui-monospace, 'SF Mono', Menlo, Consolas, monospace;
}

.verify-box {
  margin-top: 14px;
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.verify-box .label {
  color: #475569;
  font-size: 13px;
  margin-bottom: 8px;
}

.verify-row {
  display: flex;
  gap: 10px;
  align-items: center;
}

.verify-input {
  width: 200px;
}

.actions {
  margin-top: 18px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.mb {
  margin-bottom: 12px;
  margin-top: 12px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.refund-line {
  display: flex;
  gap: 12px;
  padding: 4px 0;
  font-size: 14px;
  line-height: 1.6;
}

.refund-line .k {
  color: #9ca3af;
  flex-shrink: 0;
  width: 110px;
}

.refund-imgs {
  display: flex;
  gap: 8px;
  margin: 6px 0 6px 122px;
}

.refund-img {
  width: 64px;
  height: 64px;
  border-radius: 6px;
}

.log-line {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.log-remark {
  color: #374151;
  font-size: 13px;
}

.log-role {
  color: #9ca3af;
  font-size: 12px;
}

.review-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 14px;
}

.review-k {
  color: #6b7280;
  font-size: 13px;
  flex-shrink: 0;
  width: 40px;
  line-height: 32px;
}
</style>
