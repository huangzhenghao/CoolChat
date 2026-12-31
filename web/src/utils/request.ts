import axios from 'axios'
import { useUserStore } from '../stores/userStore'
import { useWsStore } from '../stores/wsStore'
import { showToast } from './toast'

declare module 'axios' {
  export interface AxiosRequestConfig {
    skipErrorToast?: boolean
  }
}

const request = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

let authExpiredHandling = false

async function handleAuthExpired() {
  if (authExpiredHandling) return
  authExpiredHandling = true
  const userStore = useUserStore()
  const wsStore = useWsStore()
  wsStore.close()
  userStore.logout()
  showToast('登录已过期，请重新登录')
  try {
    const { useMessageStore } = await import('../stores/messageStore')
    const messageStore = useMessageStore()
    messageStore.clearMessages()
    messageStore.setCurrentConv(null)
    messageStore.setConversations([])
    const { default: router } = await import('../router')
    if (router.currentRoute.value.name !== 'Login') {
      await router.replace('/')
    }
  } catch (e) {
    console.error('跳转登录页失败', e)
  } finally {
    setTimeout(() => {
      authExpiredHandling = false
    }, 2000)
  }
}

request.interceptors.request.use((config) => {
  const userStore = useUserStore()
  if (userStore.token) {
    config.headers.Authorization = `Bearer ${userStore.token}`
  }
  return config
})

request.interceptors.response.use(
  (res) => {
    const data = res.data
    if (data && typeof data.code === 'number' && data.code !== 200) {
      const message = data.message || '请求失败'
      if (data.code === 401) {
        handleAuthExpired()
      } else if (!res.config.skipErrorToast) {
        showToast(message)
      }
      const err: any = new Error(message)
      err.code = data.code
      return Promise.reject(err)
    }
    return data
  },
  (err) => {
    const status = err?.response?.status
    if (status === 401) {
      handleAuthExpired()
    }
    const message =
      err?.response?.data?.message ||
      (err?.code === 'ECONNABORTED' ? '请求超时，请稍后重试' : '网络异常，请稍后重试')
    if (status !== 401 && !err?.config?.skipErrorToast) {
      showToast(message)
    }
    const wrapped: any = new Error(message)
    wrapped.code = status
    return Promise.reject(wrapped)
  }
)

export default request
