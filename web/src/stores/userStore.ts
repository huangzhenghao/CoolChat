import { defineStore } from 'pinia'
import request from '../utils/request'

interface UserInfo {
  id: number
  username: string
  nickname: string
  avatarUrl?: string
}

interface UserState {
  token: string
  user: UserInfo | null
}

export const useUserStore = defineStore('user', {
  state: (): UserState => ({
    token: localStorage.getItem('token') || '',
    user: null,
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
  },

  actions: {
    async register(username: string, password: string, nickname?: string) {
      const res = await request.post<any>(
        '/auth/register',
        { username, password, nickname },
        { skipErrorToast: true }
      )
      return res
    },

    async login(username: string, password: string) {
      const res: any = await request.post<any>(
        '/auth/login',
        { username, password },
        { skipErrorToast: true }
      )
      if (res.code === 200) {
        this.token = res.data.token
        this.user = res.data.user
        localStorage.setItem('token', this.token)
      }
      return res
    },

    async fetchMe() {
      try {
        const res: any = await request.get<any>('/auth/me', { skipErrorToast: true })
        if (res.code === 200 && res.data) {
          this.user = res.data
          return true
        }
      } catch (e) {
        console.error('恢复登录态失败', e)
      }
      this.logout()
      return false
    },

    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
    },

    setUser(user: UserInfo) {
      this.user = user
    },
  },
})
