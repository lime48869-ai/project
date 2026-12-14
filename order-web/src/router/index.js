import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const MainLayout = () => import('@/layout/MainLayout.vue')

const routes = [
  { path: '/login', name: 'Login', component: () => import('@/views/Login.vue'), meta: { title: '登录', public: true } },
  {
    path: '/',
    component: MainLayout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '数据看板', icon: 'DataLine' } },
      { path: 'orders', name: 'Orders', component: () => import('@/views/Orders.vue'), meta: { title: '我的订单', icon: 'Tickets' } },
      { path: 'orders/:id', name: 'OrderDetail', component: () => import('@/views/OrderDetail.vue'), meta: { title: '订单详情', hidden: true } },
      { path: 'delivery', name: 'Delivery', component: () => import('@/views/Delivery.vue'), meta: { title: '配送任务池', icon: 'Van', roles: ['RIDER', 'ADMIN'] } }
    ]
  },
  { path: '/403', name: 'Forbidden', component: () => import('@/views/Forbidden.vue'), meta: { title: '无权限', public: true } },
  { path: '/:pathMatch(.*)*', name: 'NotFound', component: () => import('@/views/NotFound.vue'), meta: { title: '页面不存在', public: true } }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

/**
 * 全局前置守卫：公开页放行 → 登录校验 → 拉取用户 → 角色校验
 */
router.beforeEach(async to => {
  document.title = `${to.meta.title || '首页'} · 校园农产品配送平台`
  const userStore = useUserStore()

  if (to.meta.public) {
    if (userStore.isLogin && (to.path === '/login' || to.path === '/register')) {
      return '/dashboard'
    }
    return true
  }

  if (!userStore.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (!userStore.user) {
    try {
      await userStore.fetchMe()
    } catch (e) {
      await userStore.logout()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }

  const roles = to.meta.roles
  if (roles && roles.length && !roles.includes(userStore.role)) {
    return '/403'
  }
  return true
})

export default router
