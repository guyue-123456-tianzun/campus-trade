<template>
  <div class="login-page">
    <el-card shadow="never" class="card">
      <template #header>
        <div class="card-title">校园二手交易管理系统</div>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="登录" name="login">
          <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" label-width="64px" @submit.prevent>
            <el-form-item label="学号" prop="studentNo">
              <el-input v-model.trim="loginForm.studentNo" placeholder="学号 / 用户名" autocomplete="username" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input
                v-model="loginForm.password"
                type="password"
                show-password
                placeholder="密码"
                autocomplete="current-password"
                @keyup.enter="handleLogin"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" class="submit-btn" @click="handleLogin">登录</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="注册" name="register">
          <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" label-width="64px" @submit.prevent>
            <el-form-item label="学号" prop="studentNo">
              <el-input v-model.trim="registerForm.studentNo" placeholder="3-20 位字母或数字（认证需 7-12 位数字）" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="registerForm.password" type="password" show-password placeholder="6-32 位" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="registerForm.confirmPassword" type="password" show-password placeholder="再次输入密码" />
            </el-form-item>
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="registerForm.nickname" placeholder="选填，默认「同学+学号后四位」" />
            </el-form-item>
            <el-form-item label="校区" prop="campus">
              <el-input v-model="registerForm.campus" placeholder="选填，如 东校区" />
            </el-form-item>
            <el-form-item label="学院" prop="college">
              <el-input v-model="registerForm.college" placeholder="选填，如 计算机学院" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" class="submit-btn" @click="handleRegister">注册并登录</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <el-alert type="info" :closable="false" show-icon>
        <template #title>演示账号（密码统一 123456）</template>
        <div class="demo-accounts">admin（管理员）· 2021001 陈晓（已认证）· 2021002 李明（已认证）· 2021004 赵雪（已认证）· 2021003 王思远（未认证）· 2021005 刘洋（已禁用）</div>
      </el-alert>

      <div class="back">
        <el-button link type="primary" @click="router.push('/')">← 返回首页</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login, register } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('login')
const submitting = ref(false)
const loginFormRef = ref()
const registerFormRef = ref()

const loginForm = reactive({ studentNo: '', password: '' })
const registerForm = reactive({
  studentNo: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  campus: '',
  college: '',
})

const loginRules = {
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const registerRules = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9]{3,20}$/, message: '学号需为 3-20 位字母或数字', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为 6-32 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== registerForm.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
}

function goAfterLogin() {
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
  router.replace(redirect)
}

async function handleLogin() {
  await loginFormRef.value.validate()
  submitting.value = true
  try {
    const data = await login({ studentNo: loginForm.studentNo, password: loginForm.password })
    userStore.setLogin(data.token, data.user)
    ElMessage.success('登录成功')
    goAfterLogin()
  } catch {
    // 错误提示已由 request 拦截器统一处理
  } finally {
    submitting.value = false
  }
}

async function handleRegister() {
  await registerFormRef.value.validate()
  submitting.value = true
  try {
    await register({
      studentNo: registerForm.studentNo,
      password: registerForm.password,
      nickname: registerForm.nickname || undefined,
      campus: registerForm.campus || undefined,
      college: registerForm.college || undefined,
    })
    const data = await login({ studentNo: registerForm.studentNo, password: registerForm.password })
    userStore.setLogin(data.token, data.user)
    ElMessage.success('注册成功，已自动登录')
    goAfterLogin()
  } catch {
    // 错误提示已由 request 拦截器统一处理
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.login-page {
  padding: 6vh 16px;
  display: flex;
  justify-content: center;
}

.card {
  width: 460px;
  max-width: 100%;
}

.card-title {
  font-weight: 700;
  font-size: 16px;
}

.submit-btn {
  width: 100%;
}

.demo-accounts {
  font-size: 12px;
  line-height: 1.6;
  margin-top: 4px;
}

.back {
  margin-top: 12px;
  text-align: center;
}
</style>
