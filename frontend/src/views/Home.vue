<template>
  <div class="home">
    <div class="hero">
      <h1>校园二手集市</h1>
    </div>

    <!-- 搜索栏位于原来的页面位置；页面向下滚动（上滑）后吸在顶栏下方，随时可直接搜索 -->
    <div ref="sentinelRef" class="search-sentinel" aria-hidden="true" />
    <div class="search-sticky" :class="{ stuck }">
      <div class="search-bar" role="search">
        <svg class="search-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <circle cx="11" cy="11" r="7" />
          <path d="M20 20l-3.5-3.5" />
        </svg>
        <input
          v-model="filters.keyword"
          type="search"
          class="search-field"
          placeholder="搜索：高数 / 四级 / 机械键盘 …"
          aria-label="搜索商品"
          @keyup.enter="handleSearch"
        />
        <button type="button" class="search-btn" :disabled="loading" @click="handleSearch">
          {{ loading ? '搜索中…' : '搜索' }}
        </button>
      </div>
    </div>

    <el-card shadow="never" class="filter-card">
      <div class="filter-row">
        <el-select v-model="filters.categoryId" placeholder="全部分类" clearable class="w-150">
          <el-option-group v-for="c in categories" :key="c.id" :label="c.name">
            <el-option :label="`${c.name}（全部）`" :value="c.id" />
            <el-option v-for="ch in c.children" :key="ch.id" :label="ch.name" :value="ch.id" />
          </el-option-group>
        </el-select>
        <el-input v-model.trim="filters.minPrice" placeholder="最低价" class="w-90" />
        <span class="dash">-</span>
        <el-input v-model.trim="filters.maxPrice" placeholder="最高价" class="w-90" />
        <el-select v-model="filters.sort" class="w-150" @change="handleSearch">
          <el-option label="最新发布" value="latest" />
          <el-option label="价格从低到高" value="price_asc" />
          <el-option label="价格从高到低" value="price_desc" />
          <el-option label="最热门" value="hot" />
        </el-select>
        <el-button @click="resetFilters">重置</el-button>
      </div>
    </el-card>

    <div v-loading="loading" class="list-wrap">
      <el-empty v-if="!loading && items.length === 0" description="没有找到相关商品，换个关键词或筛选条件试试" />
      <el-row :gutter="16">
        <el-col v-for="it in items" :key="it.id" :xs="12" :sm="8" :md="6">
          <item-card :item="it" @click="router.push(`/items/${it.id}`)" />
        </el-col>
      </el-row>
    </div>

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        background
        layout="prev, pager, next, total"
        :total="total"
        :page-size="size"
        @current-change="loadItems"
      />
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ItemCard from '@/components/ItemCard.vue'
import { getCategories, getItems } from '@/api/item'

const route = useRoute()
const router = useRouter()

const categories = ref([])
const items = ref([])
const total = ref(0)
const page = ref(1)
const size = 12
const loading = ref(false)

const sentinelRef = ref(null)
const stuck = ref(false)
let observer = null

const filters = reactive({
  keyword: keywordFromQuery(),
  categoryId: null,
  minPrice: '',
  maxPrice: '',
  sort: 'latest',
})

function keywordFromQuery() {
  return typeof route.query.keyword === 'string' ? route.query.keyword : ''
}

watch(
  () => route.query.keyword,
  (kw) => {
    filters.keyword = typeof kw === 'string' ? kw : ''
    handleSearch()
  }
)

function buildParams() {
  const params = { page: page.value, size }
  if (filters.keyword) params.keyword = filters.keyword.trim()
  if (filters.categoryId) params.categoryId = filters.categoryId
  if (filters.minPrice !== '') params.minPrice = filters.minPrice
  if (filters.maxPrice !== '') params.maxPrice = filters.maxPrice
  if (filters.sort) params.sort = filters.sort
  return params
}

async function loadItems() {
  loading.value = true
  try {
    const data = await getItems(buildParams())
    items.value = data.list || []
    total.value = data.total || 0
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  const kw = (filters.keyword || '').trim()
  const routeKw = typeof route.query.keyword === 'string' ? route.query.keyword : ''
  if (kw !== routeKw) {
    // 先同步到地址栏，由 route.query.keyword 的 watch 触发查询
    router.replace({ path: '/', query: kw ? { keyword: kw } : {} })
    return
  }
  page.value = 1
  loadItems()
}

function resetFilters() {
  Object.assign(filters, { keyword: '', categoryId: null, minPrice: '', maxPrice: '', sort: 'latest' })
  if (route.query.keyword !== undefined) {
    router.replace({ path: '/', query: {} })
    return
  }
  handleSearch()
}

onMounted(async () => {
  getCategories().then((data) => { categories.value = data || [] }).catch(() => {})
  observer = new IntersectionObserver(
    ([entry]) => {
      stuck.value = !entry.isIntersecting
    },
    { rootMargin: '-56px 0px 0px 0px', threshold: 0 }
  )
  if (sentinelRef.value) observer.observe(sentinelRef.value)
  await loadItems()
})

onBeforeUnmount(() => {
  if (observer) observer.disconnect()
})
</script>

<style scoped>
.hero h1 {
  margin: 8px 0 18px;
  font-size: 26px;
}

.search-sentinel {
  height: 1px;
}

.search-sticky {
  position: sticky;
  top: 56px;
  z-index: 30;
  margin: 0 -4px 12px;
  padding: 6px 4px;
  transition: padding 0.2s;
}

.search-sticky.stuck {
  padding: 8px 4px;
}

.search-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 44px;
  padding: 0 5px 0 16px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.82);
  background: rgba(255, 255, 255, 0.62);
  backdrop-filter: blur(12px) saturate(1.15);
  -webkit-backdrop-filter: blur(12px) saturate(1.15);
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.07), inset 0 1px 0 rgba(255, 255, 255, 0.65);
  transition: background 0.2s, box-shadow 0.2s;
}

.search-bar:focus-within {
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.25), 0 6px 16px rgba(15, 23, 42, 0.08);
}

/* 滚动吸顶时加强底色与阴影，提示搜索栏已“跳出来”跟随 */
.search-sticky.stuck .search-bar {
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.16), 0 0 0 1px rgba(255, 255, 255, 0.9);
}

.search-icon {
  color: #6b7280;
  flex-shrink: 0;
}

.search-field {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: none;
  outline: none;
  background: transparent;
  font: inherit;
  font-size: 15px;
  color: #1f2937;
}

.search-field::placeholder {
  color: #9ca3af;
}

.search-field::-webkit-search-cancel-button {
  -webkit-appearance: none;
  appearance: none;
}

.search-btn {
  height: 34px;
  padding: 0 20px;
  flex-shrink: 0;
  border: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #3b82f6, #6366f1);
  color: #fff;
  font: inherit;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 4px 10px rgba(59, 130, 246, 0.35);
  transition: filter 0.2s, transform 0.15s;
}

.search-btn:hover:not(:disabled) {
  filter: brightness(1.06);
  transform: translateY(-1px);
}

.search-btn:active:not(:disabled) {
  transform: translateY(0) scale(0.97);
}

.search-btn:disabled {
  opacity: 0.7;
  cursor: default;
}

.filter-card {
  margin-bottom: 16px;
}

.filter-row {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}

.w-150 { width: 150px; }
.w-110 { width: 110px; }
.w-90 { width: 90px; }

.dash {
  color: #9ca3af;
}

.list-wrap {
  min-height: 200px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 12px;
}
</style>
