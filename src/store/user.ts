import { defineStore } from 'pinia'
import { login as loginApi, logout as logoutApi, type LoginParams, type UserInfo } from '@/api/auth'

interface UserState {
  token: string
  userInfo: UserInfo | null
}

export const useUserStore = defineStore('user', {
  state: (): UserState => ({
    token: localStorage.getItem('wms_token') || '',
    userInfo: JSON.parse(localStorage.getItem('wms_user') || 'null')
  }),
  actions: {
    async login(params: LoginParams) {
      const res = await loginApi(params)
      this.token = res.token
      this.userInfo = res.userInfo
      localStorage.setItem('wms_token', res.token)
      localStorage.setItem('wms_user', JSON.stringify(res.userInfo))
    },
    async logout() {
      try {
        await logoutApi()
      } finally {
        this.clear()
      }
    },
    clear() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem('wms_token')
      localStorage.removeItem('wms_user')
    }
  }
})
