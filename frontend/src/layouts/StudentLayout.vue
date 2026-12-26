<template>
  <el-container class="student-layout">
    <el-aside width="216px" class="sidebar">
      <div class="brand" @click="router.push('/')">
        <img src="/school-logo.png" alt="校徽" class="brand-logo" />
        <span>校园二手交易</span>
      </div>

      <nav class="nav">
        <template v-for="item in navItems" :key="item.heading ? 'heading' : item.path">
          <div v-if="item.heading" class="nav-heading">{{ item.heading }}</div>
          <button
            v-else
            type="button"
            class="nav-card"
            :class="{ active: isActive(item) }"
            :aria-current="isActive(item) ? 'page' : undefined"
            @click="go(item.path)"
          >
            <NavIcon :name="item.icon" class="card-icon" />
            <span class="card-label">{{ item.label }}</span>
            <span v-if="item.path === '/chat' && chatStore.unread > 0" class="unread-pill">
              {{ chatStore.unread > 99 ? '99+' : chatStore.unread }}
            </span>
            <span v-if="isActive(item)" class="active-dot" />
          </button>
        </template>
      </nav>
    </el-aside>

    <el-container class="right-wrap">
      <el-header class="topbar">
        <div class="top-actions">
          <button
            type="button"
            class="top-pill"
            :class="{ active: isBrowseActive }"
            :aria-current="isBrowseActive ? 'page' : undefined"
            @click="go('/')"
          >
            <NavIcon name="home" class="card-icon" />
            <span>逛商品</span>
            <span v-if="isBrowseActive" class="active-dot" />
          </button>
          <button
            type="button"
            class="top-pill"
            :class="{ active: isPublishActive }"
            :aria-current="isPublishActive ? 'page' : undefined"
            @click="go('/items/new')"
          >
            <NavIcon name="plus" class="card-icon" />
            <span>发布商品</span>
            <span v-if="isPublishActive" class="active-dot" />
          </button>
        </div>

        <div class="topbar-right">
        <el-dropdown v-if="userStore.isLoggedIn" trigger="click" placement="bottom-end" @command="onAccountCommand">
          <button type="button" class="account-btn" aria-label="账号设置">
            <el-avatar
              :size="30"
              :src="avatarSrc"
              class="account-avatar"
              @error="avatarFailed = true"
            >
              {{ avatarText }}
            </el-avatar>
            <span class="account-name">{{ nickname }}</span>
            <el-tag v-if="userStore.userInfo && userStore.userInfo.certStatus === 2" type="success" size="small" effect="light">已认证</el-tag>
            <el-tag v-else type="warning" size="small" effect="light">未认证</el-tag>
            <svg class="account-caret" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M6 9l6 6 6-6" />
            </svg>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="/me">个人中心</el-dropdown-item>
              <el-dropdown-item command="/me/items">我的商品</el-dropdown-item>
              <el-dropdown-item command="/wallet">钱包</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button v-else type="primary" size="small" round @click="router.push('/login')">登录</el-button>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useChatStore } from '@/stores/chat'
import { logout as apiLogout } from '@/api/auth'
import { closeSocket, connectSocket } from '@/utils/socket'
import NavIcon from '@/components/NavIcon.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const chatStore = useChatStore()
const avatarFailed = ref(false)

const currentPath = computed(() => route.path)

// 顶栏两个独立入口：逛/买商品（首页）与发布商品（/items/new）
const isBrowseActive = computed(() => currentPath.value === '/' || /^\/items\/\d+$/.test(currentPath.value))
const isPublishActive = computed(() => currentPath.value === '/items/new')

// 左侧栏按入口分为两个独立单元：
//  - 发布商品页（/items/new）：只显示「发布中心」单元（发布商品 + 我的商品），不混入逛商品的功能
//  - 逛商品及其他页面：显示「逛商品」单元（首页 / 我的商品 / 收藏 / 订单 / 消息 / 个人中心 / 钱包）
const navItems = computed(() => {
  if (isPublishActive.value) {
    return [
      { heading: '发布中心' },
      { path: '/items/new', label: '发布商品', icon: 'plus' },
      { path: '/me/items', label: '我的商品', icon: 'items' }
    ]
  }
  return [
    { path: '/', label: '首页', icon: 'home' },
    { path: '/me/items', label: '我的商品', icon: 'items' },
    { path: '/favorites', label: '收藏', icon: 'favorite' },
    { path: '/orders', label: '订单', icon: 'orders' },
    { path: '/chat', label: '消息', icon: 'chat' },
    { path: '/me', label: '个人中心', icon: 'user' },
    { path: '/wallet', label: '钱包', icon: 'wallet' }
  ]
})

const nickname = computed(() => userStore.userInfo?.nickname || userStore.userInfo?.studentNo || '同学')
const avatarSrc = computed(() => (avatarFailed.value ? undefined : userStore.userInfo?.avatar || undefined))
const avatarText = computed(() => nickname.value.slice(0, 1))

watch(
  () => userStore.userInfo?.avatar,
  () => {
    avatarFailed.value = false
  }
)

function isActive(item) {
  const p = currentPath.value
  if (item.path === '/') return p === '/' || /^\/items\/\d+$/.test(p)
  if (item.path === '/me') return p === '/me'
  return p === item.path || p.startsWith(item.path + '/')
}

function go(path) {
  if (router.currentRoute.value.path !== path) router.push(path)
}

function onAccountCommand(cmd) {
  if (cmd === 'logout') logout()
  else router.push(cmd)
}

onMounted(() => {
  if (userStore.isLoggedIn) {
    connectSocket(userStore.token)
    chatStore.refreshUnread()
  }
})

watch(
  () => userStore.token,
  (token) => {
    if (token) {
      connectSocket(token)
      chatStore.refreshUnread()
    } else {
      closeSocket()
      chatStore.reset()
    }
  }
)

onBeforeUnmount(() => {
  closeSocket()
})

async function logout() {
  try {
    await apiLogout()
  } catch {
    // 网络/服务异常时仍清除本地登录态
  }
  userStore.clearLogin()
  router.push('/')
}
</script>

<style scoped>
.student-layout {
  --topbar-h: 56px;
  min-height: 100%;
}

.sidebar {
  position: sticky;
  top: 0;
  align-self: flex-start;
  height: 100vh;
  display: flex;
  flex-direction: column;
  padding: 0 14px 16px;
  overflow-y: auto;
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(14px) saturate(1.2);
  -webkit-backdrop-filter: blur(14px) saturate(1.2);
  border-right: 1px solid rgba(255, 255, 255, 0.65);
  box-shadow: 4px 0 24px rgba(15, 23, 42, 0.06);
}

/* 品牌行与右侧顶栏同高，独立位于左侧栏自己的玻璃底上，不再被任何横条覆盖 */
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: var(--topbar-h);
  flex-shrink: 0;
  margin: 0 -14px 14px;
  padding: 0 20px;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 0.5px;
  cursor: pointer;
  white-space: nowrap;
}

.brand-logo {
  width: 36px;
  height: 36px;
  flex-shrink: 0;
  object-fit: contain;
  border-radius: 50%;
  filter: drop-shadow(0 2px 4px rgba(15, 23, 42, 0.12));
}

.nav {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.nav-heading {
  padding: 2px 12px 2px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 1.5px;
  color: #6b7280;
}

.nav-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 12px 18px;
  font: inherit;
  font-size: 15px;
  color: #374151;
  text-align: left;
  cursor: pointer;
  user-select: none;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.75);
  background: rgba(255, 255, 255, 0.42);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.05), inset 0 1px 0 rgba(255, 255, 255, 0.55);
  transition: background 0.2s, color 0.2s, box-shadow 0.2s, transform 0.15s, border-color 0.2s;
}

.nav-card:hover {
  background: rgba(255, 255, 255, 0.74);
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.1), inset 0 1px 0 rgba(255, 255, 255, 0.7);
}

.nav-card:active {
  transform: translateY(0) scale(0.985);
}

.nav-card:focus-visible {
  outline: 2px solid rgba(59, 130, 246, 0.7);
  outline-offset: 2px;
}

/* 选中态：蓝紫渐变玻璃高亮 + 光晕 + 右侧指示光点 */
.nav-card.active {
  color: #fff;
  font-weight: 600;
  border-color: rgba(255, 255, 255, 0.55);
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.92), rgba(99, 102, 241, 0.88));
  box-shadow: 0 8px 20px rgba(59, 130, 246, 0.38), inset 0 1px 0 rgba(255, 255, 255, 0.35);
  transform: none;
}

.nav-card.active:hover {
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.96), rgba(99, 102, 241, 0.92));
  transform: translateY(-1px);
}

.card-icon {
  opacity: 0.85;
}

.nav-card.active .card-icon {
  opacity: 1;
}

.card-label {
  flex: 1;
  white-space: nowrap;
}

.unread-pill {
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  font-size: 12px;
  font-weight: 600;
  line-height: 20px;
  text-align: center;
  color: #fff;
  background: #ef4444;
  border-radius: 999px;
  box-shadow: 0 2px 6px rgba(239, 68, 68, 0.4);
}

.active-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 0 8px rgba(255, 255, 255, 0.95);
  flex-shrink: 0;
}

.right-wrap {
  flex-direction: column;
  min-width: 0;
}

/* 右侧白行：只覆盖右侧内容区，从侧边栏右缘开始，与左侧栏明确分开；吸顶跟随滚动 */
.topbar {
  position: sticky;
  top: 0;
  z-index: 41;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  height: var(--topbar-h);
  padding: 0 24px;
  background: rgba(255, 255, 255, 0.62);
  backdrop-filter: blur(16px) saturate(1.25);
  -webkit-backdrop-filter: blur(16px) saturate(1.25);
  border-bottom: 1px solid rgba(255, 255, 255, 0.75);
  box-shadow: 0 4px 18px rgba(15, 23, 42, 0.05);
}

/* 顶栏左侧两个入口：样式与左侧栏的胶囊玻璃卡片一致，选中态为蓝紫渐变高亮 + 白色光点 */
.top-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.top-pill {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 16px;
  font: inherit;
  font-size: 14px;
  color: #374151;
  cursor: pointer;
  user-select: none;
  white-space: nowrap;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.8);
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.06), inset 0 1px 0 rgba(255, 255, 255, 0.6);
  transition: background 0.2s, color 0.2s, box-shadow 0.2s, transform 0.15s, border-color 0.2s;
}

.top-pill:hover {
  background: rgba(255, 255, 255, 0.82);
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.1), inset 0 1px 0 rgba(255, 255, 255, 0.75);
}

.top-pill:active {
  transform: translateY(0) scale(0.985);
}

.top-pill:focus-visible {
  outline: 2px solid rgba(59, 130, 246, 0.7);
  outline-offset: 2px;
}

.top-pill.active {
  color: #fff;
  font-weight: 600;
  border-color: rgba(255, 255, 255, 0.55);
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.92), rgba(99, 102, 241, 0.88));
  box-shadow: 0 8px 20px rgba(59, 130, 246, 0.38), inset 0 1px 0 rgba(255, 255, 255, 0.35);
  transform: none;
}

.top-pill.active:hover {
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.96), rgba(99, 102, 241, 0.92));
  transform: translateY(-1px);
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.account-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 12px 0 4px;
  font: inherit;
  font-size: 14px;
  color: #374151;
  cursor: pointer;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.8);
  background: rgba(255, 255, 255, 0.55);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.06), inset 0 1px 0 rgba(255, 255, 255, 0.6);
  transition: background 0.2s, box-shadow 0.2s, transform 0.15s;
}

.account-btn:hover {
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.1), inset 0 1px 0 rgba(255, 255, 255, 0.75);
  transform: translateY(-1px);
}

.account-btn:focus-visible {
  outline: 2px solid rgba(59, 130, 246, 0.7);
  outline-offset: 2px;
}

.account-avatar {
  flex-shrink: 0;
  background: linear-gradient(135deg, #60a5fa, #818cf8);
  color: #fff;
  font-weight: 600;
}

.account-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
}

.account-caret {
  color: #6b7280;
  flex-shrink: 0;
}

.main {
  flex: 1;
  min-width: 0;
  max-width: 1120px;
  width: 100%;
  margin: 0 auto;
  padding: 20px 16px 48px;
}
</style>
