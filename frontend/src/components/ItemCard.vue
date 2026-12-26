<template>
  <el-card class="item-card" shadow="hover" :body-style="{ padding: '0' }" @click="$emit('click')">
    <div class="cover-wrap">
      <el-image :src="item.coverUrl || undefined" fit="cover" class="cover" lazy>
        <template #error>
          <div class="cover-fallback">暂无图片</div>
        </template>
      </el-image>
      <el-tag v-if="item.status !== undefined && item.status !== 1" class="status-tag" type="info" size="small">
        {{ item.statusText || statusText(item.status) }}
      </el-tag>
    </div>
    <div class="body">
      <div class="title">
        <highlight-text :text="item.title" :ranges="item.titleHighlights || []" />
      </div>
      <div v-if="item.descriptionSnippet" class="desc">
        <highlight-text :text="item.descriptionSnippet" :ranges="item.descriptionHighlights || []" />
      </div>
      <div class="price-row">
        <span class="price">¥{{ item.price }}</span>
        <span v-if="item.originalPrice" class="orig">¥{{ item.originalPrice }}</span>
      </div>
      <div class="meta">
        <span>成色 {{ item.itemCondition }} 成新</span>
      </div>
      <div class="foot">
        <span class="views">浏览 {{ item.viewCount }} · 收藏 {{ item.favCount }}</span>
        <div class="actions" @click.stop>
          <slot name="actions" />
        </div>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import HighlightText from '@/components/HighlightText.vue'
import { itemStatusText } from '@/utils/format'

defineProps({
  item: { type: Object, required: true },
})

defineEmits(['click'])

function statusText(status) {
  return itemStatusText(status)
}
</script>

<style scoped>
.item-card {
  margin-bottom: 16px;
  cursor: pointer;
  border-radius: 10px;
  overflow: hidden;
}

.item-card:hover {
  transform: translateY(-1px);
  transition: transform 0.15s ease;
}

.cover-wrap {
  position: relative;
  height: 150px;
  background: #f3f4f6;
}

.cover {
  width: 100%;
  height: 100%;
  display: block;
}

.cover-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  font-size: 13px;
  background: linear-gradient(135deg, #eef2ff, #f8fafc);
}

.status-tag {
  position: absolute;
  left: 8px;
  top: 8px;
}

.body {
  padding: 10px 12px 12px;
}

.title {
  font-weight: 600;
  font-size: 14px;
  line-height: 1.5;
  height: 42px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.desc {
  margin-top: 4px;
  color: #6b7280;
  font-size: 12px;
  line-height: 1.5;
  height: 36px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.price-row {
  margin-top: 6px;
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.price {
  color: #e11d48;
  font-weight: 700;
  font-size: 18px;
  font-family: ui-monospace, 'SF Mono', Menlo, Consolas, monospace;
}

.orig {
  color: #9ca3af;
  font-size: 12px;
  text-decoration: line-through;
}

.meta {
  margin-top: 4px;
  color: #6b7280;
  font-size: 12px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.foot {
  margin-top: 6px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #9ca3af;
  font-size: 12px;
}
</style>
