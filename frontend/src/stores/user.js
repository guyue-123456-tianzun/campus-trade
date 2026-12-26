import { defineStore } from 'pinia'

const TOKEN_KEY = 'campus_token'
const USER_KEY = 'campus_user'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    userInfo: readUser(),
  }),
  getters: {
    isLoggedIn: (state) => !!state.token,
    role: (state) => (state.userInfo ? state.userInfo.role : null),
    isAdmin: (state) => !!state.userInfo && state.userInfo.role === 1,
  },
  actions: {
    setLogin(token, userInfo) {
      this.token = token
      this.userInfo = userInfo || null
      localStorage.setItem(TOKEN_KEY, token)
      this.setUser(userInfo)
    },
    setUser(userInfo) {
      this.userInfo = userInfo || null
      if (userInfo) {
        localStorage.setItem(USER_KEY, JSON.stringify(userInfo))
      } else {
        localStorage.removeItem(USER_KEY)
      }
    },
    clearLogin() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    },
  },
})
