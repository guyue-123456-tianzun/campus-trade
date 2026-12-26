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
        <el-col :xs="24" :md="11">
          <el-card shadow="never" :body-style="{ padding: '0' }">
            <el-carousel v-if="images.length > 1" height="360px" indicator-position="outside">
              <el-carousel-item v-for="(img, i) in images" :key="i">
                <el-image :src="img" fit="contain" class="main-img">
                  <template #error><div class="img-fallback">图片未找到（演示占位）</div></template>
                </el-image>
              </el-carousel-item>
            </el-carousel>
            <el-image v-else-if="images.length === 1" :src="images[0]" fit="contain" class="main-img">
              <template #error><div class="img-fallback">图片未找到（演示占位）</div></template>
            </el-image>
            <div v-else class="main-img img-fallback">暂无图片</div>
          </el-card>
        </el-col>

        <el-col :xs="24" :md="13">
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
            <div class="stats">浏览 {{ item.viewCount }} · 收藏 {{ item.favCount }} · 发布于 {{ item.createdAt }}</div>
            <el-divider />
            <div class="actions">
              <el-button type="danger" plain :loading="favLoading" @click="toggleFavorite">
                {{ item.favorited ? '已收藏（点击取消）' : '收藏' }}
              </el-button>
              <el-button v-if="item.status === 1 && !isOwner" type="primary" :loading="buying" @click="handleBuy">立即购买</el-button>
              <el-button v-if="item.status === 1 && !isOwner" :loading="contacting" @click="handleContact">联系卖家</el-button>
              <el-button v-if="!isOwner && [1, 2, 3].includes(item.status)" link type="danger" @click="openReport">举报商品</el-button>
              <el-button v-if="isOwner && (item.status === 1 || item.status === 5)" @click="router.push(`/items/${item.id}/edit`)">
                编辑
              </el-button>
              <el-button v-if="isOwner && item.status === 0" disabled>待管理员审核</el-button>
            </div>
          </el-card>

          <el-card shadow="never" class="seller-card">
            <div class="seller">
              <el-avatar :size="44" :src="item.sellerAvatar || undefined">{{ (item.sellerNickname || '卖').slice(0, 1) }}</el-avatar>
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

      <!-- 举报商品弹窗 -->
      <el-dialog v-model="reportDialog.visible" title="举报商品" width="460px">
        <el-form label-width="72px">
          <el-form-item label="举报理由">
            <el-select v-model="reportDialog.reason">
              <el-option v-for="r in reportReasons" :key="r.value" :label="r.label" :value="r.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="补充说明">
            <el-input v-model="reportDialog.detail" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="请描述具体问题（选填）" />
          </el-form-item>
        </el-form>
        <el-alert type="info" :closable="false" show-icon title="同一商品累计 3 个不同用户举报将被自动下架并转管理员复核。" />
        <template #footer>
          <el-button @click="reportDialog.visible = false">取消</el-button>
          <el-button type="primary" :loading="reporting" @click="submitReport">提交举报</el-button>
        </template>
      </el-dialog>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { addFavorite, getItemDetail, removeFavorite } from '@/api/item'
import { openChatSession } from '@/api/chat'
import { createReport } from '@/api/social'
import { createOrder } from '@/api/order'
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
const reporting = ref(false)
const reportReasons = [
  { value: 1, label: '虚假描述' },
  { value: 2, label: '违禁品' },
  { value: 3, label: '价格欺诈' },
  { value: 4, label: '骚扰' },
  { value: 5, label: '其他' },
]
const reportDialog = reactive({ visible: false, reason: 1, detail: '' })
const item = ref(null)

const images = computed(() => {
  if (!item.value) return []
  const list = item.value.images || []
  if (list.length > 0) return list
  return item.value.coverUrl ? [item.value.coverUrl] : []
})

const isOwner = computed(() => !!item.value && userStore.userInfo?.id === item.value.sellerId)

async function load() {
  loading.value = true
  notFound.value = false
  try {
    item.value = await getItemDetail(route.params.id)
  } catch (e) {
    notFound.value = true
    errorMsg.value = e?.message || '商品不存在或已下架'
  } finally {
    loading.value = false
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
      item.value.favCount = Math.max((item.value.favCount || 1) - 1, 0)
      ElMessage.success('已取消收藏')
    } else {
      await addFavorite(item.value.id)
      item.value.favorited = true
      item.value.favCount = (item.value.favCount || 0) + 1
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

function openReport() {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  reportDialog.reason = 1
  reportDialog.detail = ''
  reportDialog.visible = true
}

async function submitReport() {
  reporting.value = true
  try {
    await createReport({ targetType: 1, targetId: item.value.id, reason: reportDialog.reason, detail: reportDialog.detail })
    ElMessage.success('举报已提交，管理员会尽快处理')
    reportDialog.visible = false
  } catch {
    // 拦截器已提示（重复举报 / 自己的商品等）
  } finally {
    reporting.value = false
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

.main-img {
  width: 100%;
  height: 360px;
  display: block;
  background: #f9fafb;
}

.img-fallback {
  width: 100%;
  height: 100%;
  min-height: 240px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  background: linear-gradient(135deg, #eef2ff, #f8fafc);
  font-size: 13px;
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

.seller-card,
.desc-card {
  margin-top: 16px;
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
