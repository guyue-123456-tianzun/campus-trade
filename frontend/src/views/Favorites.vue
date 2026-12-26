<template>
  <div class="favorites">
    <h2>我的收藏</h2>
    <div v-loading="loading" class="list-wrap">
      <el-empty v-if="!loading && list.length === 0" description="还没有收藏商品，去首页逛逛吧" />
      <el-row :gutter="16">
        <el-col v-for="it in list" :key="it.id" :xs="12" :sm="8" :md="6">
          <item-card :item="it" @click="router.push(`/items/${it.id}`)">
            <template #actions>
              <el-button link type="danger" size="small" @click="handleRemove(it)">取消收藏</el-button>
            </template>
          </item-card>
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
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import ItemCard from '@/components/ItemCard.vue'
import { getFavorites, removeFavorite } from '@/api/item'

const router = useRouter()

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 12
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await getFavorites({ page: page.value, size })
    list.value = data.list || []
    total.value = data.total || 0
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

async function handleRemove(it) {
  try {
    await removeFavorite(it.id)
    ElMessage.success('已取消收藏')
    load()
  } catch {
    // 拦截器已提示
  }
}

onMounted(load)
</script>

<style scoped>
.favorites h2 {
  margin: 8px 0 16px;
  font-size: 22px;
}

.list-wrap {
  min-height: 160px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 8px;
}
</style>
