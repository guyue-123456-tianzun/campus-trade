<template>
  <div class="edit-page">
    <h2>{{ isEdit ? '编辑商品' : '发布商品' }}</h2>
    <el-alert
      v-if="!isEdit"
      type="info"
      :closable="false"
      show-icon
      title="发布后需管理员审核通过才会出现在列表（审核开启时）。发布后可在左侧「我的商品」查看审核状态、驳回原因、浏览与收藏数。图片支持 jpg/png/webp，最多 9 张、每张 ≤ 5MB。"
      class="mb"
    />

    <el-card shadow="never">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="84px">
        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="选择分类" class="w-260">
            <el-option-group v-for="c in categories" :key="c.id" :label="c.name">
              <el-option v-for="ch in c.children" :key="ch.id" :label="`${c.name} / ${ch.name}`" :value="ch.id" />
              <el-option v-if="c.children.length === 0" :label="c.name" :value="c.id" />
            </el-option-group>
          </el-select>
        </el-form-item>

        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="60" show-word-limit placeholder="如：高等数学 第七版 上册 有笔记不影响看" />
        </el-form-item>

        <el-form-item label="描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            maxlength="2000"
            show-word-limit
            placeholder="物品成色、使用情况、交易地点等"
          />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <el-form-item label="售价" prop="price">
              <el-input-number v-model="form.price" :min="0.01" :max="999999" :precision="2" :step="1" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="原价">
              <el-input-number v-model="form.originalPrice" :min="0" :max="999999" :precision="2" :step="1" placeholder="选填" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="成色" prop="itemCondition">
          <el-slider
            v-model="form.itemCondition"
            :min="1"
            :max="10"
            show-stops
            :marks="{ 1: '1', 5: '5', 10: '10 全新' }"
            class="slider"
          />
        </el-form-item>

        <el-form-item label="图片">
          <div class="images">
            <div v-for="(img, i) in form.images" :key="img + i" class="img-item">
              <el-image :src="img" fit="cover" class="thumb">
                <template #error><div class="thumb-fallback">图</div></template>
              </el-image>
              <el-button class="img-del" circle size="small" type="danger" @click="form.images.splice(i, 1)">×</el-button>
            </div>
            <el-upload
              v-if="form.images.length < 9"
              :show-file-list="false"
              accept=".jpg,.jpeg,.png,.webp"
              :http-request="handleUpload"
              :disabled="uploading"
            >
              <div class="upload-box">
                {{ uploading ? '上传中…' : '+ 上传图片' }}
                <br />
                <span>{{ form.images.length }}/9</span>
              </div>
            </el-upload>
          </div>
          <div class="hint">最多 9 张，首张作为封面；每张 ≤ 5MB</div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="saving" @click="submit">{{ isEdit ? '保存修改' : '发布商品' }}</el-button>
          <el-button @click="router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createItem, getCategories, getItemDetail, updateItem } from '@/api/item'
import { uploadImage } from '@/api/user'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => !!route.params.id)
const categories = ref([])
const formRef = ref()
const uploading = ref(false)
const saving = ref(false)

const form = reactive({
  categoryId: null,
  title: '',
  description: '',
  price: 10,
  originalPrice: null,
  itemCondition: 9,
  images: [],
})

const rules = {
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  price: [{ required: true, message: '请输入售价', trigger: 'blur' }],
}

async function handleUpload(options) {
  const file = options.file
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过 5MB')
    return
  }
  if (form.images.length >= 9) {
    ElMessage.warning('最多上传 9 张图片')
    return
  }
  uploading.value = true
  try {
    const { url } = await uploadImage(file)
    form.images.push(url)
  } catch {
    // 拦截器已提示
  } finally {
    uploading.value = false
  }
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      categoryId: form.categoryId,
      title: form.title,
      description: form.description,
      price: form.price,
      originalPrice: form.originalPrice ? form.originalPrice : null,
      itemCondition: form.itemCondition,
      images: form.images,
    }
    if (isEdit.value) {
      await updateItem(route.params.id, payload)
      ElMessage.success('已保存修改')
    } else {
      await createItem(payload)
      ElMessage.success('发布成功，等待管理员审核')
    }
    router.push('/me/items')
  } catch {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  try {
    categories.value = await getCategories()
  } catch {
    categories.value = []
  }
  if (isEdit.value) {
    try {
      const d = await getItemDetail(route.params.id)
      Object.assign(form, {
        categoryId: d.categoryId,
        title: d.title,
        description: d.description || '',
        price: Number(d.price),
        originalPrice: d.originalPrice ? Number(d.originalPrice) : null,
        itemCondition: d.itemCondition,
        images: [...(d.images || [])],
      })
    } catch {
      router.replace('/me/items')
    }
  }
})
</script>

<style scoped>
.edit-page h2 {
  margin: 8px 0 16px;
  font-size: 22px;
}

.mb {
  margin-bottom: 16px;
}

.w-260 { width: 260px; }
.w-200 { width: 200px; }

.slider {
  max-width: 420px;
  margin: 4px 0 18px;
}

.images {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.img-item {
  position: relative;
  width: 96px;
  height: 96px;
}

.thumb {
  width: 96px;
  height: 96px;
  border-radius: 6px;
  display: block;
  background: #f3f4f6;
}

.thumb-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  background: #f3f4f6;
}

.img-del {
  position: absolute;
  top: -8px;
  right: -8px;
}

.upload-box {
  width: 96px;
  height: 96px;
  border: 1px dashed #cbd5e1;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #6b7280;
  font-size: 12px;
  line-height: 1.6;
  background: #fafafa;
  cursor: pointer;
}

.upload-box:hover {
  border-color: #409eff;
  color: #409eff;
}

.hint {
  width: 100%;
  color: #9ca3af;
  font-size: 12px;
  margin-top: 6px;
}
</style>
