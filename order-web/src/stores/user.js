import { defineStore } from 'pinia'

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
 * 说明：本单元只落地状态骨架与持久化，登录、拉取用户等接口动作随后接入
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
    /** 写入登录态，供认证单元接入登录结果时调用 */
    setSession(token, user) {
      this.token = token || ''
      this.user = user || null
      if (token) {
        localStorage.setItem(TOKEN_KEY, token)
      } else {
        localStorage.removeItem(TOKEN_KEY)
      }
      if (user) {
        localStorage.setItem(USER_KEY, JSON.stringify(user))
      } else {
        localStorage.removeItem(USER_KEY)
      }
    },

    /** TODO: 接入 /auth/me，登录后刷新用户信息 */
    async fetchMe() {
      return this.user
    },

    async logout() {
      this.setSession('', null)
    }
  }
})
