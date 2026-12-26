<template>
  <div class="profile">
    <h2>个人中心</h2>
    <el-row :gutter="20">
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="card">
          <template #header>
            <div class="card-head">
              <span>基本信息</span>
              <el-tag :type="isCertified ? 'success' : 'warning'" size="small">{{ isCertified ? '已认证' : '未认证' }}</el-tag>
            </div>
          </template>

          <el-form :model="form" label-width="72px">
            <el-form-item label="学号">
              <el-input :model-value="form.studentNo" disabled />
            </el-form-item>
            <el-form-item label="昵称">
              <el-input v-model="form.nickname" maxlength="30" />
            </el-form-item>
            <el-form-item label="手机">
              <el-input v-model="form.phone" maxlength="20" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="card">
          <template #header>修改密码</template>
          <el-form label-width="72px">
            <el-form-item label="原密码">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6-32 位" />
            </el-form-item>
            <el-form-item label="确认新密码">
              <el-input v-model="pwdForm.confirm" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="changingPwd" @click="handleChangePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { changePassword, getMe, updateMe } from '@/api/user'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const form = reactive({
  studentNo: '',
  nickname: '',
  phone: '',
  certStatus: 0,
})
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const saving = ref(false)
const changingPwd = ref(false)

const isCertified = computed(() => form.certStatus === 2)

function fillForm(user) {
  Object.assign(form, {
    studentNo: user.studentNo || '',
    nickname: user.nickname || '',
    phone: user.phone || '',
    certStatus: user.certStatus ?? 0,
  })
}

async function loadMe() {
  const user = await getMe()
  fillForm(user)
  userStore.setUser(user)
}

async function saveProfile() {
  saving.value = true
  try {
    const user = await updateMe({
      nickname: form.nickname,
      phone: form.phone,
    })
    fillForm(user)
    userStore.setUser(user)
    ElMessage.success('资料已保存')
  } catch {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

async function handleChangePassword() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) {
    ElMessage.warning('请填写原密码与新密码')
    return
  }
  if (pwdForm.newPassword !== pwdForm.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  changingPwd.value = true
  try {
    await changePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirm = ''
    ElMessage.success('密码已修改')
  } catch {
    // 拦截器已提示
  } finally {
    changingPwd.value = false
  }
}

onMounted(loadMe)
</script>

<style scoped>
.profile h2 {
  margin: 8px 0 20px;
  font-size: 22px;
}

.card {
  margin-bottom: 20px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
