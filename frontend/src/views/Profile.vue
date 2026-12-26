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

          <div class="avatar-row">
            <el-avatar :size="64" :src="form.avatar || undefined">{{ (form.nickname || '同').slice(0, 1) }}</el-avatar>
            <el-upload
              :show-file-list="false"
              accept=".jpg,.jpeg,.png,.webp"
              :http-request="handleAvatarUpload"
            >
              <el-button size="small" :loading="uploading">上传头像</el-button>
            </el-upload>
            <span class="hint">jpg / png / webp，≤ 5MB</span>
          </div>

          <el-form :model="form" label-width="72px">
            <el-form-item label="学号">
              <el-input :model-value="form.studentNo" disabled />
            </el-form-item>
            <el-form-item label="昵称">
              <el-input v-model="form.nickname" maxlength="30" />
            </el-form-item>
            <el-form-item label="校区">
              <el-input v-model="form.campus" maxlength="30" placeholder="如 东校区" />
            </el-form-item>
            <el-form-item label="学院">
              <el-input v-model="form.college" maxlength="50" placeholder="如 计算机学院" />
            </el-form-item>
            <el-form-item label="手机">
              <el-input v-model="form.phone" maxlength="20" />
            </el-form-item>
            <el-form-item label="邮箱">
              <el-input :model-value="form.email || '未绑定（认证时绑定校园邮箱）'" disabled />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="card">
          <template #header>校园认证</template>
          <template v-if="isCertified">
            <el-alert
              type="success"
              :closable="false"
              show-icon
              title="已完成校园认证"
              :description="`认证邮箱：${form.email || '-'}`"
            />
          </template>
          <template v-else>
            <p class="tip">需通过 L1 学号规则（7-12 位数字）与 L2 校园邮箱验证码（@xxx.edu.cn）。认证后才能发布商品与下单。</p>
            <el-form label-width="72px">
              <el-form-item label="校园邮箱">
                <el-input v-model.trim="certForm.email" placeholder="例如 2026000101@stu.univ.edu.cn" />
              </el-form-item>
              <el-form-item>
                <el-button :loading="sending" @click="handleSendCode">发送验证码</el-button>
                <el-alert v-if="mockCode" type="info" :closable="false" class="mock-alert">
                  <template #title>演示模式验证码：{{ mockCode }}（{{ expireSeconds }} 秒内有效）</template>
                </el-alert>
              </el-form-item>
              <el-form-item label="验证码">
                <el-input v-model.trim="certForm.code" maxlength="6" placeholder="6 位数字" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="certifying" @click="handleCertify">提交认证</el-button>
              </el-form-item>
            </el-form>
          </template>
        </el-card>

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
import { certify, changePassword, getMe, sendCertCode, updateMe, uploadImage } from '@/api/user'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const form = reactive({
  studentNo: '',
  nickname: '',
  avatar: '',
  campus: '',
  college: '',
  phone: '',
  email: '',
  certStatus: 0,
})
const certForm = reactive({ email: '', code: '' })
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const saving = ref(false)
const uploading = ref(false)
const sending = ref(false)
const certifying = ref(false)
const changingPwd = ref(false)
const mockCode = ref('')
const expireSeconds = ref(300)

const isCertified = computed(() => form.certStatus === 2)

function fillForm(user) {
  Object.assign(form, {
    studentNo: user.studentNo || '',
    nickname: user.nickname || '',
    avatar: user.avatar || '',
    campus: user.campus || '',
    college: user.college || '',
    phone: user.phone || '',
    email: user.email || '',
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
      campus: form.campus,
      college: form.college,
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

async function handleAvatarUpload(options) {
  uploading.value = true
  try {
    const { url } = await uploadImage(options.file)
    const user = await updateMe({ avatar: url })
    fillForm(user)
    userStore.setUser(user)
    ElMessage.success('头像已更新')
  } catch {
    // 拦截器已提示
  } finally {
    uploading.value = false
  }
}

function isCampusEmail(email) {
  return /^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)*\.edu\.cn$/.test(email)
}

async function handleSendCode() {
  if (!isCampusEmail(certForm.email)) {
    ElMessage.warning('请填写校园邮箱（@xxx.edu.cn）')
    return
  }
  sending.value = true
  try {
    const res = await sendCertCode(certForm.email)
    if (res.mock) {
      mockCode.value = res.mockCode
      expireSeconds.value = res.expireSeconds
      ElMessage.success('验证码已生成（演示模式，见下方提示）')
    } else {
      ElMessage.success('验证码已发送至校园邮箱')
    }
  } catch {
    // 拦截器已提示
  } finally {
    sending.value = false
  }
}

async function handleCertify() {
  if (!certForm.code) {
    ElMessage.warning('请输入 6 位验证码')
    return
  }
  certifying.value = true
  try {
    const user = await certify(certForm.email, certForm.code)
    fillForm(user)
    userStore.setUser(user)
    mockCode.value = ''
    ElMessage.success('校园认证通过')
  } catch {
    // 拦截器已提示
  } finally {
    certifying.value = false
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

.avatar-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.hint {
  color: #9ca3af;
  font-size: 12px;
  margin-left: 8px;
}

.tip {
  color: #6b7280;
  font-size: 13px;
  margin: 0 0 12px;
}

.mock-alert {
  margin-top: 8px;
}
</style>
