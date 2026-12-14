import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const MainLayout = () => import('@/layout/MainLayout.vue')

const routes = [
  { path: '/login', name: 'Login', component: () => import('@/views/Login.vue'), meta: { title: '登录', public: true } },
  { path: '/register', name: 'Register', component: () => import('@/views/Register.vue'), meta: { title: '注册', public: true } },
  {
    path: '/',
    component: MainLayout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '数据看板', icon: 'DataLine' } },
      { path: 'products', name: 'Products', component: () => import('@/views/Products.vue'), meta: { title: '鲜品市集', icon: 'Goods' } },
      { path: 'products/:id', name: 'ProductDetail', component: () => import('@/views/ProductDetail.vue'), meta: { title: '商品详情', hidden: true } },
      { path: 'products/edit/:id?', name: 'ProductEdit', component: () => import('@/views/ProductEdit.vue'), meta: { title: '编辑商品', roles: ['MERCHANT', 'ADMIN'], hidden: true } },
      { path: 'batches', name: 'Batches', component: () => import('@/views/Batches.vue'), meta: { title: '溯源批次入库', icon: 'Files', roles: ['MERCHANT', 'ADMIN'] } },
      { path: 'cart', name: 'Cart', component: () => import('@/views/Cart.vue'), meta: { title: '购物车', icon: 'ShoppingCart', roles: ['STUDENT'] } },
      { path: 'addresses', name: 'Addresses', component: () => import('@/views/Addresses.vue'), meta: { title: '收货地址', icon: 'Location', roles: ['STUDENT'] } },
      { path: 'orders', name: 'Orders', component: () => import('@/views/Orders.vue'), meta: { title: '我的订单', icon: 'Tickets' } },
      { path: 'orders/:id', name: 'OrderDetail', component: () => import('@/views/OrderDetail.vue'), meta: { title: '订单详情', hidden: true } },
      { path: 'payments', name: 'Payments', component: () => import('@/views/Payments.vue'), meta: { title: '支付流水', icon: 'Money' } },
      { path: 'delivery', name: 'Delivery', component: () => import('@/views/Delivery.vue'), meta: { title: '配送任务池', icon: 'Van', roles: ['RIDER', 'ADMIN'] } },
      { path: 'reviews', name: 'Reviews', component: () => import('@/views/Reviews.vue'), meta: { title: '我的评价', icon: 'Star', roles: ['STUDENT'] } },
      { path: 'notifications', name: 'Notifications', component: () => import('@/views/Notifications.vue'), meta: { title: '消息通知', icon: 'Bell' } },
      { path: 'categories', name: 'Categories', component: () => import('@/views/Categories.vue'), meta: { title: '品类管理', icon: 'Grid', roles: ['ADMIN'] } },
      { path: 'users', name: 'Users', component: () => import('@/views/Users.vue'), meta: { title: '用户管理', icon: 'User', roles: ['ADMIN'] } },
      { path: 'profile', name: 'Profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', icon: 'Setting' } }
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