import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '工作台', icon: 'DashboardOutlined' }
      },
      {
        path: 'master/sku',
        name: 'Sku',
        component: () => import('@/views/master/SkuView.vue'),
        meta: { title: '商品主档', icon: 'ShoppingOutlined' }
      },
      {
        path: 'master/location',
        name: 'Location',
        component: () => import('@/views/master/LocationView.vue'),
        meta: { title: '库位主档', icon: 'ContainerOutlined' }
      },
      {
        path: 'inbound',
        name: 'Inbound',
        component: () => import('@/views/inbound/InboundView.vue'),
        meta: { title: '入库管理', icon: 'ImportOutlined' }
      },
      {
        path: 'outbound',
        name: 'Outbound',
        component: () => import('@/views/outbound/OutboundView.vue'),
        meta: { title: '出库管理', icon: 'ExportOutlined' }
      },
      {
        path: 'inventory',
        name: 'Inventory',
        component: () => import('@/views/inventory/InventoryView.vue'),
        meta: { title: '库存管理', icon: 'InboxOutlined' }
      },
      {
        path: 'ai/chat',
        name: 'AiChat',
        component: () => import('@/views/ai/ChatView.vue'),
        meta: { title: 'AI 助手', icon: 'RobotOutlined' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('wms_token')
  if (to.meta.public) {
    next()
  } else if (!token) {
    next('/login')
  } else {
    next()
  }
})

export default router
