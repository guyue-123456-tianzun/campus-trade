<template>
  <el-container class="admin-layout">
    <el-aside width="208px" class="aside">
      <div class="title">管理后台</div>
      <el-menu :default-active="route.path" router class="admin-menu">
        <el-menu-item index="/admin">
          <NavIcon name="dashboard" class="menu-icon" />管理看板
        </el-menu-item>
        <el-menu-item index="/admin/items">
          <NavIcon name="audit" class="menu-icon" />商品审核
        </el-menu-item>
        <el-menu-item index="/admin/refunds">
          <NavIcon name="refund" class="menu-icon" />退款仲裁
        </el-menu-item>
        <el-menu-item index="/admin/users">
          <NavIcon name="users" class="menu-icon" />用户管理
        </el-menu-item>
        <el-menu-item index="/admin/orders">
          <NavIcon name="orders" class="menu-icon" />订单管理
        </el-menu-item>
        <el-menu-item index="/admin/reports">
          <NavIcon name="reports" class="menu-icon" />举报处理
        </el-menu-item>
      </el-menu>
      <div class="back">
        <el-button link type="primary" @click="router.push('/')">← 返回学生端</el-button>
      </div>
    </el-aside>
    <el-container class="right-wrap">
      <el-header class="header">
        <span class="user">{{ userStore.userInfo?.nickname || '管理员' }}</span>
        <el-button link type="primary" @click="logout">退出</el-button>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import NavIcon from '@/components/NavIcon.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

function logout() {
  userStore.clearLogin()
  router.push('/login')
}
</script>

<style scoped>
.admin-layout {
  min-height: 100%;
}

.aside {
  position: sticky;
  top: 0;
  align-self: flex-start;
  height: 100vh;
  overflow-y: auto;
  background: rgba(17, 24, 39, 0.78);
  backdrop-filter: blur(18px) saturate(1.2);
  -webkit-backdrop-filter: blur(18px) saturate(1.2);
  border-right: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 4px 0 24px rgba(15, 23, 42, 0.18);
  color: #e5e7eb;
  display: flex;
  flex-direction: column;
}

.title {
  padding: 20px 20px 16px;
  font-weight: 700;
  font-size: 16px;
  letter-spacing: 0.5px;
}

.admin-menu {
  padding: 0 12px;
  border-right: none;
  background: transparent;
  --el-menu-bg-color: transparent;
  --el-menu-hover-bg-color: transparent;
}

.admin-menu :deep(.el-menu-item) {
  height: 44px;
  line-height: 44px;
  margin-bottom: 8px;
  padding: 0 16px !important;
  border-radius: 999px;
  color: #d1d5db;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.12);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.08);
  transition: background 0.2s, color 0.2s, box-shadow 0.2s, transform 0.15s, border-color 0.2s;
}

.admin-menu :deep(.el-menu-item:hover) {
  color: #fff;
  background: rgba(255, 255, 255, 0.16);
  border-color: rgba(255, 255, 255, 0.22);
  transform: translateY(-1px);
}

/* 选中态：蓝紫渐变玻璃高亮 + 光晕 */
.admin-menu :deep(.el-menu-item.is-active) {
  color: #fff;
  font-weight: 600;
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.92), rgba(99, 102, 241, 0.88));
  border-color: rgba(255, 255, 255, 0.4);
  box-shadow: 0 8px 18px rgba(37, 99, 235, 0.4), inset 0 1px 0 rgba(255, 255, 255, 0.35);
  transform: none;
}

.admin-menu :deep(.el-menu-item.is-active::after) {
  content: '';
  position: absolute;
  right: 12px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 0 8px rgba(255, 255, 255, 0.95);
}

.menu-icon {
  margin-right: 10px;
  opacity: 0.85;
}

.admin-menu :deep(.el-menu-item.is-active) .menu-icon {
  opacity: 1;
}

.back {
  margin-top: auto;
  padding: 16px;
}

.right-wrap {
  flex-direction: column;
  min-width: 0;
}

.header {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  background: rgba(255, 255, 255, 0.68);
  backdrop-filter: blur(16px) saturate(1.2);
  -webkit-backdrop-filter: blur(16px) saturate(1.2);
  border-bottom: 1px solid rgba(255, 255, 255, 0.6);
}

.user {
  color: #4b5563;
  font-size: 14px;
}

.main {
  padding: 24px;
}
</style>
