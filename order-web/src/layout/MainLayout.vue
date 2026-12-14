<template>
  <el-container class="layout">
    <!-- 桌面左侧轻盈白底导轨 -->
    <el-aside v-if="!isMobile" :width="collapsed ? '68px' : '236px'" class="aside">
      <div class="brand" :class="{ mini: collapsed }" @click="$router.push('/dashboard')">
        <div class="logo-mark" aria-hidden="true">
          <svg viewBox="0 0 36 36" width="32" height="32" fill="none">
            <rect width="36" height="36" rx="10" fill="#047857" />
            <path d="M10 19.5H26L24.2 27.5H11.8L10 19.5Z" fill="#fef3c7" />
            <path d="M13.5 19.5V14.5C13.5 12 15.5 10 18 10C20.5 10 22.5 12 22.5 14.5V19.5" stroke="#ffffff" stroke-width="2.2" stroke-linecap="round" />
            <circle cx="24" cy="12" r="3" fill="#fb923c" />
          </svg>
        </div>
        <div v-show="!collapsed" class="brand-text">
          <div class="brand-name">黔鲜校园</div>
          <div class="brand-sub">贵州山地鲜农校园直配</div>
        </div>
      </div>

      <nav class="nav-scroll" aria-label="主导航">
        <div v-for="group in groupedMenus" :key="group.label" class="nav-group">
          <div v-show="!collapsed" class="nav-group-label">{{ group.label }}</div>
          <router-link
            v-for="item in group.items"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ active: activeMenu === item.path, compact: collapsed }"
            :title="collapsed ? item.title : ''"
          >
            <el-icon class="nav-icon"><component :is="item.icon" /></el-icon>
            <span v-show="!collapsed" class="nav-label">{{ item.title }}</span>
            <span
              v-if="!collapsed && item.path === '/cart' && appStore.cartCount > 0"
              class="nav-pill"
            >
              {{ appStore.cartCount }}
            </span>
            <span
              v-if="!collapsed && item.path === '/notifications' && appStore.unread > 0"
              class="nav-pill warn"
            >
              {{ appStore.unread }}
            </span>
          </router-link>
        </div>
      </nav>

      <div v-show="!collapsed" class="aside-footer">
        <div class="campus-tag">贵州大学校园生鲜直供</div>
        <a :href="TRACE_WEB_URL" target="_blank" rel="noopener" class="cross-link">
          <span>溯源联动：黔源溯平台</span>
          <el-icon><TopRight /></el-icon>
        </a>
      </div>
    </el-aside>

    <!-- 移动端抽屉 -->
    <el-drawer v-model="mobileDrawer" direction="ltr" size="252px" :with-header="false">
      <div class="drawer-inner">
        <div class="brand" @click="mobileGo('/dashboard')">
          <div class="logo-mark" aria-hidden="true">
            <svg viewBox="0 0 36 36" width="32" height="32" fill="none">
              <rect width="36" height="36" rx="10" fill="#047857" />
              <path d="M10 19.5H26L24.2 27.5H11.8L10 19.5Z" fill="#fef3c7" />
              <path d="M13.5 19.5V14.5C13.5 12 15.5 10 18 10C20.5 10 22.5 12 22.5 14.5V19.5" stroke="#ffffff" stroke-width="2.2" stroke-linecap="round" />
            </svg>
          </div>
          <div class="brand-text">
            <div class="brand-name">黔鲜校园</div>
            <div class="brand-sub">贵州山地鲜农校园直配</div>
          </div>
        </div>
        <nav class="nav-scroll">
          <div v-for="group in groupedMenus" :key="group.label" class="nav-group">
            <div class="nav-group-label">{{ group.label }}</div>
            <button
              v-for="item in group.items"
              :key="item.path"
              type="button"
              class="nav-item nav-btn"
              :class="{ active: activeMenu === item.path }"
              @click="mobileGo(item.path)"
            >
              <el-icon class="nav-icon"><component :is="item.icon" /></el-icon>
              <span class="nav-label">{{ item.title }}</span>
            </button>
          </div>
        </nav>
      </div>
    </el-drawer>

    <el-container class="body-shell">
      <el-header class="header">
        <div class="header-left">
          <button
            type="button"
            class="icon-trigger"
            :aria-label="isMobile ? '打开导航菜单' : (collapsed ? '展开侧边栏' : '收起侧边栏')"
            @click="isMobile ? (mobileDrawer = true) : appStore.toggleSidebar()"
          >
            <el-icon><Menu v-if="isMobile" /><Expand v-else-if="collapsed" /><Fold v-else /></el-icon>
          </button>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item>{{ route.meta.title }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <el-badge v-if="userStore.isStudent" :value="appStore.cartCount" :hidden="!appStore.cartCount">
            <el-button class="header-pill-btn" text :icon="ShoppingCart" @click="$router.push('/cart')">
              <span v-if="!isMobile">购物车</span>
            </el-button>
          </el-badge>
          <el-badge :value="appStore.unread" :hidden="!appStore.unread">
            <el-button class="header-pill-btn" text :icon="Bell" @click="$router.push('/notifications')">
              <span v-if="!isMobile">通知</span>
            </el-button>
          </el-badge>
          <el-divider direction="vertical" />
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user-box" role="button" tabindex="0">
              <div class="avatar">{{ avatarText }}</div>
              <div v-if="!isMobile" class="user-meta">
                <span class="name">{{ userStore.displayName }}</span>
                <span class="role">{{ userStore.roleName }}</span>
              </div>
              <el-icon class="caret"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile" :icon="Setting">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <keep-alive :include="cached">
              <component :is="Component" :key="route.fullPath" />
            </keep-alive>
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import {
  Expand, Fold, ArrowDown, Setting, SwitchButton, ShoppingCart, Bell, Menu, TopRight
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { TRACE_WEB_URL } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const appStore = useAppStore()

const cached = ['Products', 'Orders', 'Batches', 'Users', 'Payments']
const collapsed = computed(() => appStore.sidebarCollapsed)
const isMobile = ref(false)
const mobileDrawer = ref(false)

const updateViewport = () => {
  isMobile.value = window.innerWidth < 960
  if (!isMobile.value) mobileDrawer.value = false
}

const allMenus = [
  { path: '/dashboard', title: '数据看板', icon: 'DataLine', group: '总览' },
  { path: '/products', title: '鲜品市集', icon: 'Goods', group: '校园生鲜' },
  { path: '/cart', title: '购物车', icon: 'ShoppingCart', group: '校园生鲜', roles: ['STUDENT'] },
  { path: '/orders', title: '我的订单', icon: 'Tickets', group: '交易与履约' },
  { path: '/batches', title: '溯源批次入库', icon: 'Files', group: '交易与履约', roles: ['MERCHANT', 'ADMIN'] },
  { path: '/delivery', title: '配送任务池', icon: 'Van', group: '交易与履约', roles: ['RIDER', 'ADMIN'] },
  { path: '/payments', title: '支付流水', icon: 'Money', group: '交易与履约' },
  { path: '/addresses', title: '收货地址', icon: 'Location', group: '我的服务', roles: ['STUDENT'] },
  { path: '/reviews', title: '我的评价', icon: 'Star', group: '我的服务', roles: ['STUDENT'] },
  { path: '/notifications', title: '消息通知', icon: 'Bell', group: '我的服务' },
  { path: '/categories', title: '品类管理', icon: 'Grid', group: '平台管理', roles: ['ADMIN'] },
  { path: '/users', title: '用户管理', icon: 'User', group: '平台管理', roles: ['ADMIN'] },
  { path: '/profile', title: '个人中心', icon: 'Setting', group: '我的服务' }
]

const groupedMenus = computed(() => {
  const role = userStore.role
  const visible = allMenus
    .filter(m => !m.roles || m.roles.includes(role))
    .map(m => {
      if (m.path === '/products' && role === 'MERCHANT') return { ...m, title: '商品管理' }
      if (m.path === '/products' && role === 'ADMIN') return { ...m, title: '商品总览' }
      if (m.path === '/orders' && role === 'MERCHANT') return { ...m, title: '店铺订单' }
      if (m.path === '/orders' && role === 'ADMIN') return { ...m, title: '订单监管' }
      if (m.path === '/orders' && role === 'RIDER') return { ...m, title: '已接订单' }
      return m
    })
  const map = new Map()
  visible.forEach(item => {
    if (!map.has(item.group)) map.set(item.group, [])
    map.get(item.group).push(item)
  })
  return Array.from(map.entries()).map(([label, items]) => ({ label, items }))
})

const activeMenu = computed(() => {
  if (route.path.startsWith('/products')) return '/products'
  if (route.path.startsWith('/orders')) return '/orders'
  return route.path
})

const avatarText = computed(() => (userStore.displayName ? userStore.displayName.slice(0, 1) : 'U'))

const mobileGo = path => {
  mobileDrawer.value = false
  router.push(path)
}

const onCommand = async command => {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  try {
    await ElMessageBox.confirm('确定要退出当前账号吗？', '退出确认', {
      confirmButtonText: '退出登录',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await userStore.logout()
  router.push('/login')
}

onMounted(() => {
  updateViewport()
  window.addEventListener('resize', updateViewport)
  appStore.refreshUnread()
  if (userStore.isStudent) appStore.refreshCartCount()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateViewport)
})
</script>

<style scoped>
.layout {
  height: 100vh;
  background: var(--or-bg);
}

.aside {
  background: var(--or-surface);
  border-right: 1px solid var(--or-border);
  display: flex;
  flex-direction: column;
  transition: width 0.2s ease;
  overflow: hidden;
  flex-shrink: 0;
}

.brand {
  height: 64px;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 0 18px;
  border-bottom: 1px solid var(--or-border);
  cursor: pointer;
  flex-shrink: 0;
}

.brand.mini {
  justify-content: center;
  padding: 0;
}

.brand-name {
  font-size: 16px;
  font-weight: 700;
  color: var(--or-text);
  line-height: 1.2;
}

.brand-sub {
  font-size: 11px;
  color: var(--or-text-muted);
  margin-top: 2px;
}

.nav-scroll {
  flex: 1;
  overflow-y: auto;
  padding: 14px 10px;
}

.nav-group + .nav-group {
  margin-top: 16px;
}

.nav-group-label {
  font-size: 11px;
  font-weight: 600;
  color: var(--or-text-muted);
  padding: 0 12px 6px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 40px;
  padding: 0 12px;
  border-radius: 9px;
  color: var(--or-text-secondary);
  font-size: 13.5px;
  font-weight: 500;
  margin-bottom: 3px;
  position: relative;
  transition: background-color 0.15s ease, color 0.15s ease;
}

.nav-btn {
  width: 100%;
  border: none;
  background: transparent;
  cursor: pointer;
  text-align: left;
  font-family: inherit;
}

.nav-item.compact {
  justify-content: center;
  padding: 0;
}

.nav-item:hover {
  background: var(--or-surface-subtle);
  color: var(--or-text);
}

.nav-item.active {
  background: var(--or-emerald-soft);
  color: var(--or-emerald);
  font-weight: 600;
}

.nav-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 8px;
  bottom: 8px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: var(--or-emerald);
}

.nav-icon {
  font-size: 17px;
  flex-shrink: 0;
}

.nav-pill {
  margin-left: auto;
  min-width: 20px;
  height: 19px;
  padding: 0 6px;
  border-radius: 999px;
  background: var(--or-emerald);
  color: #ffffff;
  font-size: 11px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.nav-pill.warn {
  background: var(--or-citrus);
}

.aside-footer {
  padding: 14px 14px 16px;
  border-top: 1px solid var(--or-border);
  background: var(--or-surface-subtle);
}

.campus-tag {
  font-size: 11.5px;
  color: var(--or-text-secondary);
  font-weight: 500;
}

.cross-link {
  margin-top: 9px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  border-radius: 8px;
  background: #ffffff;
  border: 1px solid var(--or-border);
  font-size: 12px;
  font-weight: 600;
  color: var(--or-emerald);
}

.cross-link:hover {
  border-color: var(--or-emerald);
  background: var(--or-emerald-soft);
}

.drawer-inner {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.body-shell {
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.header {
  height: 64px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--or-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 22px;
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.icon-trigger {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  border: none;
  background: transparent;
  color: var(--or-text-secondary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  font-size: 18px;
}

.icon-trigger:hover {
  background: var(--or-surface-subtle);
  color: var(--or-emerald);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-pill-btn {
  color: var(--or-text-secondary);
  font-weight: 500;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 9px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 9px;
}

.user-box:hover {
  background: var(--or-surface-subtle);
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: var(--or-emerald);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13.5px;
  font-weight: 600;
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.user-meta .name {
  font-size: 13px;
  font-weight: 600;
  color: var(--or-text);
}

.user-meta .role {
  font-size: 11px;
  color: var(--or-text-muted);
}

.caret {
  font-size: 12px;
  color: var(--or-text-muted);
}

.main {
  background: var(--or-bg);
  padding: 0;
  overflow-y: auto;
}

.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(5px);
}

.fade-slide-leave-to {
  opacity: 0;
}
</style>
