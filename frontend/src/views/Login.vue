<template>
  <div class="login-page">
    <div class="bg-decor" aria-hidden="true">
      <span class="bg-photo" />
      <span class="veil" />
      <span class="blob blob-1" />
      <span class="blob blob-2" />
      <span class="blob blob-3" />
      <img class="watermark" src="/school-logo.png" alt="" />
    </div>

    <main class="login-shell">
      <!-- 左侧品牌与视觉区 -->
      <section class="brand-panel">
        <header class="brand">
          <div class="brand-badge">
            <img src="/school-logo.png" alt="信息工程学院院徽" />
          </div>
          <div class="brand-text">
            <div class="brand-name">校园二手交易</div>
            <div class="brand-org">信息工程学院 · 校园二手交易管理系统</div>
          </div>
        </header>

        <div class="hero">
          <div class="hero-eyebrow"><span class="dot" />CAMPUS SECOND-HAND MARKET</div>
          <h1>让闲置在校园里<br /><span class="grad">流动起来</span></h1>
          <p class="hero-sub">面向在校学生的单件二手交易平台：发布闲置、当面核验、即时沟通，让每一件好物都被重新需要。</p>
        </div>


      </section>

      <!-- 右侧登录 / 注册卡片 -->
      <section class="auth-panel">
        <div class="auth-card">
          <div class="auth-head">
            <div class="auth-eyebrow">WELCOME</div>
            <h2>{{ activeTab === 'login' ? '欢迎登录' : '创建账号' }}</h2>
            <p>{{ activeTab === 'login' ? '登录后即可逛商品、发布闲置与查看订单' : '填写基本信息，注册成功后自动登录' }}</p>
          </div>

          <div class="segmented" role="tablist" aria-label="登录或注册">
            <span class="seg-thumb" :class="{ right: activeTab === 'register' }" />
            <button
              type="button"
              role="tab"
              :aria-selected="activeTab === 'login'"
              :class="{ on: activeTab === 'login' }"
              @click="activeTab = 'login'"
            >登录</button>
            <button
              type="button"
              role="tab"
              :aria-selected="activeTab === 'register'"
              :class="{ on: activeTab === 'register' }"
              @click="activeTab = 'register'"
            >注册</button>
          </div>

          <!-- 登录表单 -->
          <el-form
            v-show="activeTab === 'login'"
            ref="loginFormRef"
            :model="loginForm"
            :rules="loginRules"
            class="auth-form"
            @submit.prevent
          >
            <el-form-item prop="studentNo">
              <el-input
                v-model.trim="loginForm.studentNo"
                size="large"
                placeholder="学号 / 用户名"
                autocomplete="username"
                class="soft-input"
                @keyup.enter="handleLogin"
              >
                <template #prefix>
                  <svg class="field-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="4" /><path d="M4 21c0-4 3.6-6.5 8-6.5s8 2.5 8 6.5" /></svg>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="loginForm.password"
                type="password"
                show-password
                size="large"
                placeholder="密码"
                autocomplete="current-password"
                class="soft-input"
                @keyup.enter="handleLogin"
              >
                <template #prefix>
                  <svg class="field-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="10" width="16" height="11" rx="2.5" /><path d="M8 10V7a4 4 0 0 1 8 0v3" /></svg>
                </template>
              </el-input>
            </el-form-item>
            <el-button type="primary" size="large" :loading="submitting" class="submit-btn" @click="handleLogin">
              登录<span class="btn-arrow">→</span>
            </el-button>
          </el-form>

          <!-- 注册表单 -->
          <el-form
            v-show="activeTab === 'register'"
            ref="registerFormRef"
            :model="registerForm"
            :rules="registerRules"
            class="auth-form"
            @submit.prevent
          >
            <el-form-item prop="studentNo">
              <el-input
                v-model.trim="registerForm.studentNo"
                size="large"
                placeholder="学号（3-20 位字母或数字）"
                autocomplete="username"
                class="soft-input"
              >
                <template #prefix>
                  <svg class="field-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="5" width="18" height="14" rx="2.5" /><path d="M7 9h4M7 13h2M15 9h2M15 13h2" /></svg>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="registerForm.password"
                type="password"
                show-password
                size="large"
                placeholder="密码（6-32 位）"
                autocomplete="new-password"
                class="soft-input"
              >
                <template #prefix>
                  <svg class="field-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="10" width="16" height="11" rx="2.5" /><path d="M8 10V7a4 4 0 0 1 8 0v3" /></svg>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item prop="confirmPassword">
              <el-input
                v-model="registerForm.confirmPassword"
                type="password"
                show-password
                size="large"
                placeholder="再次输入密码"
                autocomplete="new-password"
                class="soft-input"
              >
                <template #prefix>
                  <svg class="field-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l7 3v5.5c0 4.5-3 7.5-7 8.5-4-1-7-4-7-8.5V6z" /><path d="M9 12l2 2 4-4" /></svg>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item prop="nickname">
              <el-input
                v-model="registerForm.nickname"
                size="large"
                placeholder="昵称（选填，默认「同学+学号后四位」）"
                class="soft-input"
              >
                <template #prefix>
                  <svg class="field-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9" /><path d="M8.5 14.5c1 1.2 2.1 1.8 3.5 1.8s2.5-.6 3.5-1.8" /><path d="M9 9.5h.01M15 9.5h.01" stroke-width="2.4" /></svg>
                </template>
              </el-input>
            </el-form-item>
            <el-button type="primary" size="large" :loading="submitting" class="submit-btn" @click="handleRegister">
              注册并登录<span class="btn-arrow">→</span>
            </el-button>
          </el-form>

          <!-- 演示账号（点击快速填入） -->
          <div class="demo-box">
            <div class="demo-head">
              <span>演示账号</span>
              <span class="demo-pwd">点击填入 · 密码统一 123456</span>
            </div>
            <div class="demo-chips">
              <button
                v-for="a in demoAccounts"
                :key="a.studentNo"
                type="button"
                class="demo-chip"
                @click="fillDemo(a)"
              >
                <span>{{ a.studentNo }}</span>
                <small>{{ a.label }}</small>
              </button>
            </div>
          </div>
        </div>

        <div class="auth-foot">登录即表示遵守校园二手交易规范 · 请使用真实学号注册</div>
      </section>
    </main>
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

const activeTab = ref(route.query.tab === 'register' ? 'register' : 'login')
const submitting = ref(false)
const loginFormRef = ref()
const registerFormRef = ref()

const demoAccounts = [
  { studentNo: 'admin', label: '管理员' },
  { studentNo: '2021001', label: '陈晓' },
  { studentNo: '2021002', label: '李明' },
  { studentNo: '2021003', label: '王思远' },
  { studentNo: '2021004', label: '赵雪' },
  { studentNo: '2021005', label: '刘洋' },
]

const loginForm = reactive({ studentNo: '', password: '' })
const registerForm = reactive({
  studentNo: '',
  password: '',
  confirmPassword: '',
  nickname: '',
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
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
  const isAdmin = userStore.userInfo && userStore.userInfo.role === 1
  if (redirect && redirect !== '/login') {
    router.replace(redirect)
  } else {
    router.replace(isAdmin ? '/admin' : '/')
  }
}

function fillDemo(account) {
  activeTab.value = 'login'
  loginForm.studentNo = account.studentNo
  loginForm.password = '123456'
  ElMessage.success(`已填入演示账号 ${account.studentNo}（${account.label}）`)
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
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 28px;
  overflow: hidden;
}

/* 背景：柔和的蓝紫光晕，叠加在全局虚化后的图书馆壁纸之上 */
.bg-decor {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
}

/* 登录页单独加强虚化：让楼体只留轮廓与冷暖氛围，文字区更干净 */
.bg-photo {
  position: absolute;
  inset: -26px;
  background: url('/campus-bg.jpg') center center / cover no-repeat;
  filter: blur(9px) saturate(1.08) brightness(1.03);
  transform: scale(1.04);
}

/* 左侧白纱：向右渐淡，标题区干净、右侧保留背景色彩 */
.veil {
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(244, 247, 253, 0.78) 0%, rgba(244, 247, 253, 0.58) 34%, rgba(240, 244, 252, 0.26) 60%, rgba(238, 243, 252, 0.3) 100%);
}

.blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(70px);
  opacity: 0.45;
}

.blob-1 {
  width: 520px;
  height: 520px;
  left: -140px;
  top: -160px;
  background: radial-gradient(circle at 35% 35%, #93b4ff, #c7d2fe 60%, rgba(199, 210, 254, 0) 72%);
}

.blob-2 {
  width: 460px;
  height: 460px;
  right: -120px;
  bottom: -140px;
  background: radial-gradient(circle at 60% 40%, #b3a4ff, #dbeafe 62%, rgba(219, 234, 254, 0) 74%);
  opacity: 0.55;
}

.blob-3 {
  width: 360px;
  height: 360px;
  right: 26%;
  top: -120px;
  background: radial-gradient(circle at 50% 50%, #a5f3fc, rgba(165, 243, 252, 0) 70%);
  opacity: 0.4;
}

.watermark {
  position: absolute;
  left: 50%;
  top: 54%;
  width: 560px;
  height: 560px;
  transform: translate(-80%, -46%) rotate(-10deg);
  opacity: 0.04;
  filter: grayscale(0.2);
  user-select: none;
}

.login-shell {
  position: relative;
  z-index: 1;
  width: min(1160px, 100%);
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(380px, 440px);
  align-items: center;
  gap: clamp(28px, 4.5vw, 72px);
}

/* ===================== 左侧品牌区 ===================== */
.brand-panel {
  min-width: 0;
  color: #16213a;
}

.brand {
  display: flex;
  align-items: center;
  gap: 14px;
}

.brand-badge {
  width: 58px;
  height: 58px;
  display: grid;
  place-items: center;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(14px) saturate(1.2);
  -webkit-backdrop-filter: blur(14px) saturate(1.2);
  box-shadow: 0 10px 26px rgba(30, 64, 175, 0.14), inset 0 1px 0 rgba(255, 255, 255, 0.9);
}

.brand-badge img {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: block;
  filter: drop-shadow(0 2px 4px rgba(15, 23, 42, 0.1));
}

.brand-name {
  font-size: 22px;
  font-weight: 800;
  letter-spacing: 1.5px;
  line-height: 1.2;
}

.brand-org {
  margin-top: 4px;
  font-size: 12px;
  color: #4b5a73;
  letter-spacing: 0.6px;
}

.hero {
  margin-top: clamp(44px, 9vh, 96px);
}

.hero-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.55);
  border: 1px solid rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  box-shadow: 0 4px 14px rgba(30, 64, 175, 0.08);
  color: #4f6bdb;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 2px;
}

.hero-eyebrow .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: linear-gradient(135deg, #4f7cff, #7c5cff);
  box-shadow: 0 0 0 4px rgba(79, 124, 255, 0.16);
}

.hero h1 {
  margin: 18px 0 14px;
  font-size: clamp(32px, 3.9vw, 50px);
  line-height: 1.22;
  font-weight: 700;
  letter-spacing: 1px;
  color: #15213b;
}

.hero .grad {
  background: linear-gradient(100deg, #4a6cf7 0%, #7a5cff 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero-sub {
  margin: 0;
  max-width: 450px;
  font-size: 15px;
  font-weight: 400;
  line-height: 1.85;
  color: #4a586e;
}


/* ===================== 右侧登录卡片 ===================== */
.auth-panel {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
  min-width: 0;
}

.auth-card {
  width: 100%;
  padding: 32px 30px 24px;
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.76);
  border: 1px solid rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(22px) saturate(1.25);
  -webkit-backdrop-filter: blur(22px) saturate(1.25);
  box-shadow: 0 30px 70px rgba(30, 64, 175, 0.16), 0 2px 6px rgba(15, 23, 42, 0.04), inset 0 1px 0 rgba(255, 255, 255, 0.9);
}

.auth-eyebrow {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 2.5px;
  color: #5b6cff;
}

.auth-head h2 {
  margin: 8px 0 6px;
  font-size: 26px;
  font-weight: 800;
  letter-spacing: 0.5px;
  color: #111c33;
}

.auth-head p {
  margin: 0;
  font-size: 13.5px;
  line-height: 1.6;
  color: #64748b;
}

.segmented {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  margin: 20px 0 18px;
  padding: 4px;
  border-radius: 999px;
  background: rgba(226, 232, 244, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.7);
  box-shadow: inset 0 1px 3px rgba(15, 23, 42, 0.05);
}

.segmented button {
  position: relative;
  z-index: 1;
  height: 38px;
  border: none;
  border-radius: 999px;
  background: transparent;
  font: inherit;
  font-size: 14px;
  font-weight: 600;
  color: #64748b;
  cursor: pointer;
  transition: color 0.2s ease;
}

.segmented button.on {
  color: #3b5bdb;
}

.segmented button:focus-visible {
  outline: 2px solid rgba(79, 124, 255, 0.55);
  outline-offset: 2px;
}

.seg-thumb {
  position: absolute;
  top: 4px;
  left: 4px;
  width: calc(50% - 4px);
  height: calc(100% - 8px);
  border-radius: 999px;
  background: #ffffff;
  box-shadow: 0 4px 12px rgba(59, 91, 219, 0.16), 0 1px 2px rgba(15, 23, 42, 0.06);
  transition: transform 0.28s cubic-bezier(0.22, 0.8, 0.36, 1);
}

.seg-thumb.right {
  transform: translateX(100%);
}

.auth-form {
  margin-top: 2px;
}

.auth-form :deep(.el-form-item) {
  margin-bottom: 14px;
}

.soft-input {
  --el-input-height: 48px;
}

.soft-input :deep(.el-input__wrapper) {
  border-radius: 14px;
  padding: 0 14px;
  background: rgba(255, 255, 255, 0.84);
  box-shadow: 0 0 0 1px rgba(148, 163, 184, 0.28) inset, 0 1px 2px rgba(15, 23, 42, 0.04);
  transition: box-shadow 0.2s ease, background 0.2s ease;
}

.soft-input :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(99, 124, 255, 0.45) inset, 0 1px 2px rgba(15, 23, 42, 0.04);
}

.soft-input :deep(.el-input__wrapper.is-focus) {
  background: #ffffff;
  box-shadow: 0 0 0 2px rgba(79, 124, 255, 0.38) inset, 0 8px 20px rgba(79, 124, 255, 0.14);
}

.soft-input :deep(.el-input__inner) {
  font-size: 14px;
  color: #1e293b;
}

.soft-input :deep(.el-input__inner::placeholder) {
  color: #9aa5b8;
}

.field-icon {
  color: #8794ad;
  margin-right: 2px;
}

.submit-btn {
  width: 100%;
  height: 48px;
  margin-top: 6px;
  border: none !important;
  border-radius: 999px !important;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 2px;
  background: linear-gradient(120deg, #4f7cff 0%, #6a5cff 55%, #7c5cff 100%) !important;
  box-shadow: 0 12px 26px rgba(79, 124, 255, 0.38), inset 0 1px 0 rgba(255, 255, 255, 0.35);
  transition: transform 0.18s ease, box-shadow 0.2s ease, filter 0.2s ease;
}

.submit-btn:hover,
.submit-btn:focus {
  filter: brightness(1.04);
  transform: translateY(-1px);
  box-shadow: 0 16px 32px rgba(79, 124, 255, 0.45), inset 0 1px 0 rgba(255, 255, 255, 0.35);
}

.submit-btn:active {
  transform: translateY(0) scale(0.99);
}

.btn-arrow {
  display: inline-block;
  margin-left: 8px;
  transition: transform 0.2s ease;
}

.submit-btn:hover .btn-arrow {
  transform: translateX(4px);
}

.demo-box {
  margin-top: 18px;
  padding: 12px 14px;
  border-radius: 16px;
  background: rgba(240, 244, 255, 0.72);
  border: 1px solid rgba(199, 210, 254, 0.65);
}

.demo-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
  font-weight: 700;
  color: #475569;
}

.demo-pwd {
  font-weight: 500;
  color: #7b87a0;
  font-size: 11.5px;
}

.demo-chips {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px;
  margin-top: 10px;
}

.demo-chip {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1px;
  padding: 6px 4px;
  border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.95);
  background: rgba(255, 255, 255, 0.8);
  color: #334155;
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: border-color 0.18s ease, color 0.18s ease, transform 0.18s ease, box-shadow 0.18s ease;
}

.demo-chip small {
  font-size: 10.5px;
  font-weight: 500;
  color: #8b93a7;
}

.demo-chip:hover {
  border-color: rgba(99, 102, 241, 0.5);
  color: #4f46e5;
  transform: translateY(-1px);
  box-shadow: 0 4px 10px rgba(79, 70, 229, 0.16);
}

.demo-chip:focus-visible {
  outline: 2px solid rgba(79, 124, 255, 0.55);
  outline-offset: 1px;
}

.auth-foot {
  font-size: 12px;
  color: #64748b;
  letter-spacing: 0.2px;
  text-align: center;
}

@media (max-width: 980px) {
  .login-shell {
    grid-template-columns: 1fr;
    max-width: 500px;
    gap: 24px;
  }

  .hero {
    margin-top: 26px;
  }

  .hero h1 {
    font-size: 32px;
    margin: 14px 0 10px;
  }

  .hero-sub {
    font-size: 13.5px;
    line-height: 1.7;
  }

  .watermark {
    display: none;
  }

  .login-page {
    padding: 26px 16px;
    align-items: flex-start;
  }
}

@media (max-width: 480px) {
  .auth-card {
    padding: 26px 20px 20px;
    border-radius: 24px;
  }

  .hero h1 {
    font-size: 28px;
  }

  .brand-badge {
    width: 50px;
    height: 50px;
    border-radius: 16px;
  }

  .brand-badge img {
    width: 38px;
    height: 38px;
  }

  .demo-chips {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
