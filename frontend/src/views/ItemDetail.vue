<template>
  <div v-loading="loading" class="detail">
    <el-result v-if="notFound" icon="warning" title="商品不可见" :sub-title="errorMsg">
      <template #extra>
        <el-button type="primary" @click="router.push('/')">返回列表</el-button>
      </template>
    </el-result>

    <template v-else-if="item">
      <div class="back">
        <el-button link type="primary" @click="router.back()">← 返回</el-button>
      </div>
      <el-row :gutter="24">
        <el-col :span="24">
          <el-card shadow="never">
            <h1 class="title">{{ item.title }}</h1>
            <div class="price-row">
              <span class="price">¥{{ item.price }}</span>
              <span v-if="item.originalPrice" class="orig">原价 ¥{{ item.originalPrice }}</span>
              <el-tag v-if="item.status !== 1" type="warning" size="small">{{ item.statusText }}</el-tag>
            </div>
            <div class="tags">
              <el-tag effect="plain" type="info">成色 {{ item.itemCondition }} 成新</el-tag>
              <el-tag v-if="item.categoryName" effect="plain" type="info">{{ item.categoryName }}</el-tag>
            </div>
            <el-divider />
            <div class="actions">
              <el-button type="danger" plain :loading="favLoading" @click="toggleFavorite">
                {{ item.favorited ? '已收藏（点击取消）' : '收藏' }}
              </el-button>
              <el-button v-if="item.status === 1 && !isOwner" type="primary" :loading="buying" @click="handleBuy">立即购买</el-button>
              <el-button v-if="item.status === 1 && !isOwner" :loading="contacting" @click="handleContact">联系卖家</el-button>
              <el-button v-if="isOwner && (item.status === 1 || item.status === 5)" @click="router.push(`/items/${item.id}/edit`)">
                编辑
              </el-button>
              <el-button v-if="isOwner && item.status === 0" disabled>待管理员审核</el-button>
            </div>
          </el-card>

          <!-- 当前进行中订单：卖家可在此直接生成 / 出示取货码 -->
          <el-card v-if="activeOrder" shadow="never" class="order-card">
            <template #header>
              <div class="card-head">
                <span>当前订单</span>
                <el-tag :type="orderStatusTagType(activeOrder.status)" size="small">{{ activeOrder.statusText }}</el-tag>
              </div>
            </template>

            <template v-if="activeOrder.status === 20 && activeOrder.viewerRole === 'SELLER'">
              <div v-if="activeOrder.pickupCode" class="pickup-code-box">
                <div class="label">取货码（仅你可见；见面交接时当面出示给买家核验）</div>
                <div class="code">{{ activeOrder.pickupCode }}</div>
              </div>
              <div v-else class="pickup-actions">
                <span class="order-hint">买家已付款，请生成 6 位取货码并在当面交付时出示给买家。</span>
                <el-button type="primary" :loading="pickupLoading" @click="handleGeneratePickupCode">生成取货码</el-button>
              </div>
            </template>
            <div v-else-if="activeOrder.status === 10" class="order-hint">买家已下单，等待买家付款；付款后即可生成取货码。</div>
            <div v-else-if="activeOrder.status === 20" class="order-hint">
              {{ activeOrder.pickupCodeReady ? '卖家已生成取货码，请到订单详情输入 6 位取货码完成交接。' : '等待卖家生成取货码，生成后请当面核验。' }}
            </div>
            <div v-else-if="activeOrder.status === 30" class="order-hint">买家已核验取货码，等待买家确认收货。</div>
            <div v-else class="order-hint">订单状态：{{ activeOrder.statusText }}，可前往订单详情查看。</div>

            <div class="order-foot">
              <span class="order-no">订单号：{{ activeOrder.orderNo }}</span>
              <el-button link type="primary" @click="router.push(`/orders/${activeOrder.id}`)">查看订单详情 →</el-button>
            </div>
          </el-card>

          <el-card shadow="never" class="seller-card">
            <div class="seller">
              <el-avatar :size="44">{{ (item.sellerNickname || '卖').slice(0, 1) }}</el-avatar>
              <div>
                <div class="nick">
                  {{ item.sellerNickname || '卖家' }}
                  <el-tag v-if="item.sellerCertStatus === 2" type="success" size="small">已认证</el-tag>
                </div>
              </div>
            </div>
          </el-card>

          <el-card shadow="never" class="desc-card">
            <template #header>商品描述</template>
            <div class="desc">{{ item.description || '卖家很懒，什么都没写。' }}</div>
          </el-card>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { addFavorite, getItemDetail, removeFavorite } from '@/api/item'
import { openChatSession } from '@/api/chat'
import { createOrder, generatePickupCode, getActiveOrderByItem } from '@/api/order'
import { orderStatusTagType } from '@/utils/format'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const notFound = ref(false)
const errorMsg = ref('')
const favLoading = ref(false)
const buying = ref(false)
const contacting = ref(false)
const pickupLoading = ref(false)
const item = ref(null)
const activeOrder = ref(null)

const isOwner = computed(() => !!item.value && userStore.userInfo?.id === item.value.sellerId)

async function load() {
  loading.value = true
  notFound.value = false
  try {
    item.value = await getItemDetail(route.params.id)
    await loadActiveOrder()
  } catch (e) {
    notFound.value = true
    errorMsg.value = e?.message || '商品不存在或已下架'
  } finally {
    loading.value = false
  }
}

async function loadActiveOrder() {
  activeOrder.value = null
  if (!userStore.isLoggedIn || !item.value) return
  // 只有已锁定 / 已售出的商品才可能存在进行中订单
  if (![2, 3].includes(item.value.status)) return
  try {
    activeOrder.value = await getActiveOrderByItem(item.value.id)
  } catch {
    activeOrder.value = null
  }
}

async function handleGeneratePickupCode() {
  if (!activeOrder.value) return
  pickupLoading.value = true
  try {
    activeOrder.value = await generatePickupCode(activeOrder.value.id)
    ElMessage.success('取货码已生成，请当面出示给买家核验')
  } catch {
    // 拦截器已提示
  } finally {
    pickupLoading.value = false
  }
}

async function toggleFavorite() {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  favLoading.value = true
  try {
    if (item.value.favorited) {
      await removeFavorite(item.value.id)
      item.value.favorited = false
      ElMessage.success('已取消收藏')
    } else {
      await addFavorite(item.value.id)
      item.value.favorited = true
      ElMessage.success('已收藏')
    }
  } catch {
    // 拦截器已提示
  } finally {
    favLoading.value = false
  }
}

async function handleBuy() {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  buying.value = true
  try {
    const data = await createOrder(item.value.id)
    ElMessage.success('下单成功，请在 30 分钟内完成支付')
    router.push(`/orders/${data.id}`)
  } catch {
    // 拦截器已提示（30003 已被抢走 / 30004 不能买自己的 / 20004 未认证 / 40008 待付款过多）
  } finally {
    buying.value = false
  }
}

async function handleContact() {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  contacting.value = true
  try {
    const data = await openChatSession({ targetUserId: item.value.sellerId, itemId: item.value.id })
    router.push({ path: '/chat', query: { sessionId: data.id } })
  } catch {
    // 拦截器已提示
  } finally {
    contacting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.detail {
  min-height: 320px;
}

.back {
  margin-bottom: 8px;
}

.title {
  margin: 0 0 10px;
  font-size: 20px;
  line-height: 1.45;
}

.price-row {
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.price {
  color: #e11d48;
  font-size: 28px;
  font-weight: 700;
  font-family: ui-monospace, 'SF Mono', Menlo, Consolas, monospace;
}

.orig {
  color: #9ca3af;
  font-size: 13px;
  text-decoration: line-through;
}

.tags {
  margin-top: 10px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.stats {
  margin-top: 12px;
  color: #9ca3af;
  font-size: 12px;
}

.actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.order-card,
.seller-card,
.desc-card {
  margin-top: 16px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.order-hint {
  color: #64748b;
  font-size: 13.5px;
  line-height: 1.7;
}

.pickup-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.pickup-code-box {
  padding: 16px 14px;
  background: rgba(236, 253, 245, 0.9);
  border: 1px solid #a7f3d0;
  border-radius: 12px;
  text-align: center;
}

.pickup-code-box .label {
  color: #047857;
  font-size: 13px;
}

.pickup-code-box .code {
  margin-top: 6px;
  font-size: 36px;
  font-weight: 700;
  letter-spacing: 10px;
  color: #065f46;
  font-family: ui-monospace, 'SF Mono', Menlo, Consolas, monospace;
}

.order-foot {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;
}

.order-no {
  color: #94a3b8;
  font-size: 12px;
}

.seller {
  display: flex;
  align-items: center;
  gap: 12px;
}

.nick {
  font-weight: 600;
}

.desc {
  white-space: pre-wrap;
  line-height: 1.8;
  color: #374151;
}
</style>
