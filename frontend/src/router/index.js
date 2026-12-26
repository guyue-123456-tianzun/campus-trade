import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/',
    component: () => import('@/layouts/StudentLayout.vue'),
    children: [
      { path: '', name: 'home', component: () => import('@/views/Home.vue'), meta: { title: '首页' } },
      {
        path: 'items/new',
        name: 'item-create',
        component: () => import('@/views/ItemEdit.vue'),
        meta: { title: '发布商品', requiresAuth: true },
      },
      {
        path: 'items/:id(\\d+)',
        name: 'item-detail',
        component: () => import('@/views/ItemDetail.vue'),
        meta: { title: '商品详情' },
      },
      {
        path: 'items/:id(\\d+)/edit',
        name: 'item-edit',
        component: () => import('@/views/ItemEdit.vue'),
        meta: { title: '编辑商品', requiresAuth: true },
      },
      {
        path: 'me/items',
        name: 'my-items',
        component: () => import('@/views/MyItems.vue'),
        meta: { title: '我的商品', requiresAuth: true },
      },
      {
        path: 'favorites',
        name: 'favorites',
        component: () => import('@/views/Favorites.vue'),
        meta: { title: '我的收藏', requiresAuth: true },
      },
      {
        path: 'orders',
        name: 'orders',
        component: () => import('@/views/Orders.vue'),
        meta: { title: '我的订单', requiresAuth: true },
      },
      {
        path: 'orders/:id(\\d+)',
        name: 'order-detail',
        component: () => import('@/views/OrderDetail.vue'),
        meta: { title: '订单详情', requiresAuth: true },
      },
      {
        path: 'chat',
        name: 'chat',
        component: () => import('@/views/Chat.vue'),
        meta: { title: '消息', requiresAuth: true },
      },
      {
        path: 'me',
        name: 'profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心', requiresAuth: true },
      },
      {
        path: 'wallet',
        name: 'wallet',
        component: () => import('@/views/Wallet.vue'),
        meta: { title: '我的钱包', requiresAuth: true },
      },
    ],
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' },
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { requiresAuth: true, role: 1 },
    children: [
      {
        path: '',
        name: 'admin-dashboard',
        component: () => import('@/views/admin/AdminDashboard.vue'),
        meta: { title: '管理看板' },
      },
      {
        path: 'items',
        name: 'admin-items',
        component: () => import('@/views/admin/AdminItems.vue'),
        meta: { title: '商品审核' },
      },
      {
        path: 'refunds',
        name: 'admin-refunds',
        component: () => import('@/views/admin/AdminRefunds.vue'),
        meta: { title: '退款仲裁' },
      },
      {
        path: 'users',
        name: 'admin-users',
        component: () => import('@/views/admin/AdminUsers.vue'),
        meta: { title: '用户管理' },
      },
      {
        path: 'orders',
        name: 'admin-orders',
        component: () => import('@/views/admin/AdminOrders.vue'),
        meta: { title: '订单管理' },
      },
      {
        path: 'reports',
        name: 'admin-reports',
        component: () => import('@/views/admin/AdminReports.vue'),
        meta: { title: '举报处理' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面不存在' },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)
  if (requiresAuth && !userStore.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const roleMeta = to.matched.find((record) => record.meta.role !== undefined)?.meta.role
  if (roleMeta !== undefined && userStore.role !== roleMeta) {
    return { path: '/' }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 校园二手交易` : '校园二手交易'
})

export default router
