import { defineStore } from 'pinia'
import { login as loginApi, getMe, logout as logoutApi } from '@/api/auth'

const TOKEN_KEY = 'order_token'
const USER_KEY = 'order_user'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch (e) {
    return null
  }
}

/**
 * 用户状态：登录态持久化到 localStorage，退出时清理
 */
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: readUser()
  }),

  getters: {
    isLogin: state => !!state.token,
    role: state => (state.user ? state.user.role : ''),
    roleName: state => (state.user ? state.user.roleName : ''),
    displayName: state => (state.user ? state.user.realName || state.user.username : ''),
    isStudent: state => (state.user ? state.user.role === 'STUDENT' : false),
    isMerchant: state => (state.user ? state.user.role === 'MERCHANT' : false),
    isRider: state => (state.user ? state.user.role === 'RIDER' : false),
    isAdmin: state => (state.user ? state.user.role === 'ADMIN' : false)
  },

  actions: {
    async login(payload) {
      const data = await loginApi(payload)
      this.token = data.token
      this.user = data.user
      localStorage.setItem(TOKEN_KEY, data.token)
      localStorage.setItem(USER_KEY, JSON.stringify(data.user))
      return data
    },

    async fetchMe() {
      const user = await getMe()
      this.user = user
      localStorage.setItem(USER_KEY, JSON.stringify(user))
      return user
    },

    async logout() {
      try {
        await logoutApi()
      } catch (e) {
        // 忽略退出接口异常，本地必须清理
      }
      this.token = ''
      this.user = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    }
  }
})
