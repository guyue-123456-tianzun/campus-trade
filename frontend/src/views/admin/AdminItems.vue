<template>
  <div class="admin-items">
    <h2>商品审核</h2>

    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="status" placeholder="全部状态" clearable class="w-140" @change="handleSearch">
          <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-input v-model.trim="keyword" placeholder="按标题搜索" clearable class="w-220" @keyup.enter="handleSearch" @clear="handleSearch" />
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="list" empty-text="暂无商品">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="商品" min-width="240">
          <template #default="{ row }">
            <div class="cell-item" @click="router.push(`/items/${row.id}`)">
              <el-image :src="row.coverUrl || undefined" fit="cover" class="cover">
                <template #error><div class="cover-fallback">无图</div></template>
              </el-image>
              <div class="cell-title">{{ row.title }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="sellerNickname" label="卖家" width="90" />
        <el-table-column label="价格" width="90">
          <template #default="{ row }">¥{{ row.price }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="itemStatusTagType(row.status)" size="small">{{ row.statusText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="auditRemark" label="审核意见 / 备注" min-width="180" />
        <el-table-column prop="createdAt" label="发布时间" width="170" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 0">
              <el-button link type="success" @click="openAudit(row, true)">通过</el-button>
              <el-button link type="danger" @click="openAudit(row, false)">驳回</el-button>
            </template>
            <el-button v-if="[0, 1, 2, 3].includes(row.status)" link type="warning" @click="openOffShelf(row)">强制下架</el-button>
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

    <el-dialog v-model="auditDialog.visible" :title="auditDialog.approved ? '审核通过' : '审核驳回'" width="460px">
      <p class="dialog-item">商品：{{ auditDialog.title }}</p>
      <el-input
        v-model="auditDialog.remark"
        type="textarea"
        :rows="3"
        maxlength="200"
        show-word-limit
        :placeholder="auditDialog.approved ? '通过意见（选填）' : '驳回原因（必填，卖家可见）'"
      />
      <template #footer>
        <el-button @click="auditDialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAudit">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="offDialog.visible" title="强制下架" width="460px">
      <p class="dialog-item">商品：{{ offDialog.title }}</p>
      <el-input
        v-model="offDialog.remark"
        type="textarea"
        :rows="3"
        maxlength="200"
        show-word-limit
        placeholder="处理说明（选填，将写入审核备注）"
      />
      <template #footer>
        <el-button @click="offDialog.visible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="submitOffShelf">确认下架</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminAuditItem, adminGetItems, adminOffShelfItem } from '@/api/item'
import { itemStatusTagType } from '@/utils/format'

const router = useRouter()

const statusOptions = [
  { value: 0, label: '待审核' },
  { value: 1, label: '在售' },
  { value: 2, label: '已锁定' },
  { value: 3, label: '已售出' },
  { value: 4, label: '已下架' },
  { value: 5, label: '审核驳回' },
  { value: 6, label: '已删除' },
]

const status = ref(null)
const keyword = ref('')
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const submitting = ref(false)

const auditDialog = reactive({ visible: false, id: null, title: '', approved: true, remark: '' })
const offDialog = reactive({ visible: false, id: null, title: '', remark: '' })

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (status.value !== null && status.value !== undefined && status.value !== '') {
      params.status = status.value
    }
    if (keyword.value) params.keyword = keyword.value
    const data = await adminGetItems(params)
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

function openAudit(row, approved) {
  Object.assign(auditDialog, { visible: true, id: row.id, title: row.title, approved, remark: '' })
}

async function submitAudit() {
  if (!auditDialog.approved && !auditDialog.remark.trim()) {
    ElMessage.warning('驳回必须填写审核意见')
    return
  }
  submitting.value = true
  try {
    await adminAuditItem(auditDialog.id, { approved: auditDialog.approved, remark: auditDialog.remark })
    ElMessage.success(auditDialog.approved ? '已通过审核' : '已驳回')
    auditDialog.visible = false
    load()
  } catch {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

function openOffShelf(row) {
  Object.assign(offDialog, { visible: true, id: row.id, title: row.title, remark: '' })
}

async function submitOffShelf() {
  submitting.value = true
  try {
    await adminOffShelfItem(offDialog.id, { remark: offDialog.remark })
    ElMessage.success('已强制下架')
    offDialog.visible = false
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
.admin-items h2 {
  margin: 0 0 16px;
  font-size: 20px;
}

.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.w-140 { width: 140px; }
.w-220 { width: 220px; }

.cell-item {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.cover {
  width: 48px;
  height: 48px;
  border-radius: 6px;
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
  font-size: 11px;
}

.cell-title {
  line-height: 1.5;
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
</style>
