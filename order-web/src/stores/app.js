import { defineStore } from 'pinia'

/**
 * 应用级状态：侧边栏折叠、未读通知数、购物车件数
 * 说明：本单元只保留状态与折叠交互，通知与购物车计数随后接入对应接口
 */
export const useAppStore = defineStore('app', {
  state: () => ({
    sidebarCollapsed: false,
    unread: 0,
    cartCount: 0
  }),

  actions: {
    toggleSidebar() {
      this.sidebarCollapsed = !this.sidebarCollapsed
    },

    /** TODO: 接入未读通知计数接口 */
    async refreshUnread() {
      this.unread = 0
    },

    /** TODO: 接入购物车查询接口 */
    async refreshCartCount() {
      this.cartCount = 0
    }
  }
})
