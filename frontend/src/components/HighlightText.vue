<template>
  <span class="hl-text"><template v-for="(seg, idx) in segments" :key="idx"><mark v-if="seg.hl" class="hl">{{ seg.text }}</mark><template v-else>{{ seg.text }}</template></template></span>
</template>

<script setup>
import { computed } from 'vue'

// 搜索高亮：后端只返回纯文本 + 区间 [{start,end}]，前端用 {{ }} 分段渲染，全程禁用 v-html（spec D11）
const props = defineProps({
  text: { type: String, default: '' },
  ranges: { type: Array, default: () => [] },
})

const segments = computed(() => {
  const text = props.text || ''
  const ranges = (props.ranges || [])
    .filter((r) => r && Number.isInteger(r.start) && Number.isInteger(r.end) && r.start >= 0 && r.end <= text.length && r.end > r.start)
    .sort((a, b) => a.start - b.start)
  const out = []
  let cursor = 0
  for (const r of ranges) {
    if (r.start < cursor) continue
    if (r.start > cursor) out.push({ text: text.slice(cursor, r.start), hl: false })
    out.push({ text: text.slice(r.start, r.end), hl: true })
    cursor = r.end
  }
  if (cursor < text.length) out.push({ text: text.slice(cursor), hl: false })
  return out
})
</script>

<style scoped>
.hl {
  background: #fef08a;
  color: inherit;
  padding: 0;
  border-radius: 2px;
}
</style>
