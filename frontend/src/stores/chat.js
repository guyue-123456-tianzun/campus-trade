import { defineStore } from 'pinia'
import { getUnreadCount } from '@/api/chat'
import { useUserStore } from '@/stores/user'

/**
 * 聊天全局状态：仅保存导航栏红点需要的总未读数与连接状态；会话/消息明细在 Chat.vue 页面内维护。
 * 未读以服务端为准（不存 localStorage，刷新不丢未读）。
 */
export const useChatStore = defineStore('chat', {
  state: () => ({
    unread: 0,
    connected: false,
  }),
  actions: {
    setConnected(value) {
      this.connected = !!value
    },
    async refreshUnread() {
      const userStore = useUserStore()
      if (!userStore.isLoggedIn) {
        this.unread = 0
        return
      }
      try {
        const data = await getUnreadCount()
        this.unread = data.unread || 0
      } catch {
        // 忽略：请求拦截器已提示
      }
    },
    reset() {
      this.unread = 0
    },
  },
})
