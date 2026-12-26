import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useUserStore } from '@/stores/user'

// 统一响应体约定：{ code, message, data, traceId }；code=0 为成功
const request = axios.create({
  baseURL: '',
  timeout: 15000,
})

request.interceptors.request.use((config) => {
  const userStore = useUserStore()
  if (userStore.token) {
    config.headers.Authorization = `Bearer ${userStore.token}`
  }
  return config
})

function handleUnauthorized() {
  const userStore = useUserStore()
  userStore.clearLogin()
  const current = router.currentRoute.value
  if (current.path !== '/login') {
    router.replace({ path: '/login', query: { redirect: current.fullPath } })
  }
}

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) {
        return body.data
      }
      if (body.code === 10002) {
        handleUnauthorized()
        return Promise.reject(new Error(body.message || '请先登录'))
      }
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const body = error.response?.data
    if (status === 401) {
      handleUnauthorized()
      ElMessage.error(body?.message || '请先登录')
    } else if (status === 403) {
      ElMessage.error(body?.message || '无权限')
    } else {
      ElMessage.error(body?.message || (status ? `请求失败（${status}）` : '网络异常，请稍后重试'))
    }
    return Promise.reject(error)
  }
)

export default request
