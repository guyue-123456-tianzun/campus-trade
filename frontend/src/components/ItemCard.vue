<template>
  <el-card class="item-card" shadow="hover" :body-style="{ padding: '0' }" @click="$emit('click')">
    <div class="body">
      <el-tag v-if="item.status !== undefined && item.status !== 1" class="status-tag" type="info" size="small">
        {{ item.statusText || statusText(item.status) }}
      </el-tag>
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

.status-tag {
  margin-bottom: 4px;
}

.body {
  padding: 12px 14px;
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
