import { defineStore } from 'pinia'
import { unreadCount } from '@/api/notification'
import { getCart } from '@/api/cart'

/**
 * 应用级状态：侧边栏折叠、未读通知数、购物车件数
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

    async refreshUnread() {
      try {
        this.unread = await unreadCount()
      } catch (e) {
        this.unread = 0
      }
    },

    async refreshCartCount() {
      try {
        const list = await getCart()
        this.cartCount = list.reduce((sum, item) => sum + item.quantity, 0)
      } catch (e) {
        this.cartCount = 0
      }
    }
  }
})
