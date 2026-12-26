<template>
  <div class="admin-reports">
    <h2>举报处理</h2>

    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="status" placeholder="全部状态" clearable class="w-150" @change="handleSearch">
          <el-option label="待处理" :value="0" />
          <el-option label="成立" :value="1" />
          <el-option label="不成立" :value="2" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="list" empty-text="暂无举报">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="被举报对象" min-width="220">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" type="info">{{ row.targetTypeText }} #{{ row.targetId }}</el-tag>
            <span class="target-summary">{{ row.targetSummary || '（对象已不存在）' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="reporterNickname" label="举报人" width="90" />
        <el-table-column label="理由" width="100">
          <template #default="{ row }">{{ row.reasonText }}</template>
        </el-table-column>
        <el-table-column prop="detail" label="补充说明" min-width="160" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="reportTagType(row.status)">{{ row.statusText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="result" label="处理结果" min-width="150" show-overflow-tooltip />
        <el-table-column prop="createdAt" label="举报时间" width="170" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 0">
              <el-button link type="success" @click="openHandle(row, true)">成立</el-button>
              <el-button link type="danger" @click="openHandle(row, false)">不成立</el-button>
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

    <el-dialog v-model="dialog.visible" :title="dialog.valid ? '举报成立' : '举报不成立'" width="460px">
      <p class="dialog-item">
        {{ dialog.targetTypeText }} #{{ dialog.targetId }} · {{ dialog.targetSummary }}（举报人：{{ dialog.reporterNickname }}）
      </p>
      <el-alert
        v-if="dialog.valid && dialog.targetType === 1"
        type="info"
        :closable="false"
        show-icon
        title="商品累计 3 个不同用户举报时已自动下架（source=2）；单个举报成立不会自动下架商品。"
        class="mb"
      />
      <el-input
        v-model="dialog.result"
        type="textarea"
        :rows="3"
        maxlength="200"
        show-word-limit
        :placeholder="dialog.valid ? '处理说明（选填，默认「举报成立」）' : '处理说明（选填，默认「举报不成立」）'"
      />
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getAdminReports, handleAdminReport } from '@/api/admin'

const status = ref(null)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const submitting = ref(false)

const dialog = reactive({
  visible: false,
  id: null,
  valid: true,
  targetType: null,
  targetId: null,
  targetSummary: '',
  reporterNickname: '',
  result: '',
})

function reportTagType(s) {
  return { 0: 'warning', 1: 'success', 2: 'info' }[s] ?? 'info'
}

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (status.value !== null && status.value !== undefined && status.value !== '') params.status = status.value
    const data = await getAdminReports(params)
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

function openHandle(row, valid) {
  Object.assign(dialog, {
    visible: true,
    id: row.id,
    valid,
    targetType: row.targetType,
    targetId: row.targetId,
    targetSummary: row.targetSummary || '',
    reporterNickname: row.reporterNickname || '',
    result: '',
  })
}

async function submit() {
  submitting.value = true
  try {
    await handleAdminReport(dialog.id, { valid: dialog.valid, result: dialog.result })
    ElMessage.success(dialog.valid ? '已标记为成立' : '已标记为不成立')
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
.admin-reports h2 {
  margin: 0 0 16px;
  font-size: 20px;
}

.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
}

.w-150 {
  width: 150px;
}

.target-summary {
  margin-left: 6px;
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
  margin-bottom: 10px;
}
</style>
