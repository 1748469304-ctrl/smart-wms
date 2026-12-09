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
        meta: { title: '工作台', icon: 'DashboardOutlined', roles: ['ADMIN', 'KEEPER'] }
      },
      {
        path: 'master/sku',
        name: 'Sku',
        component: () => import('@/views/master/SkuView.vue'),
        meta: { title: '商品主档', icon: 'ShoppingOutlined', roles: ['ADMIN'] }
      },
      {
        path: 'master/location',
        name: 'Location',
        component: () => import('@/views/master/LocationView.vue'),
        meta: { title: '库位主档', icon: 'ContainerOutlined', roles: ['ADMIN'] }
      },
      {
        path: 'inbound',
        name: 'Inbound',
        component: () => import('@/views/inbound/InboundView.vue'),
        meta: { title: '入库管理', icon: 'ImportOutlined', roles: ['ADMIN', 'KEEPER'] }
      },
      {
        path: 'outbound',
        name: 'Outbound',
        component: () => import('@/views/outbound/OutboundView.vue'),
        meta: { title: '出库管理', icon: 'ExportOutlined', roles: ['ADMIN', 'KEEPER'] }
      },
      {
        path: 'outbound/wave',
        name: 'Wave',
        component: () => import('@/views/outbound/WaveView.vue'),
        meta: { title: '波次管理', icon: 'GroupOutlined', roles: ['ADMIN', 'KEEPER'] }
      },
      {
        path: 'outbound/pick',
        name: 'Pick',
        component: () => import('@/views/outbound/PickView.vue'),
        meta: { title: '拣货管理', icon: 'CarryOutOutlined', roles: ['ADMIN', 'KEEPER'] }
      },
      {
        path: 'inventory',
        name: 'Inventory',
        component: () => import('@/views/inventory/InventoryView.vue'),
        meta: { title: '库存管理', icon: 'InboxOutlined', roles: ['ADMIN', 'KEEPER'] }
      },
      {
        path: 'stocktake',
        name: 'Stocktake',
        component: () => import('@/views/stocktake/StocktakeView.vue'),
        meta: { title: '盘点管理', icon: 'ProfileOutlined', roles: ['ADMIN', 'KEEPER'] }
      },
      {
        path: 'report',
        name: 'Report',
        component: () => import('@/views/report/ReportView.vue'),
        meta: { title: '智能报表', icon: 'BarChartOutlined', roles: ['ADMIN', 'KEEPER'] }
      },
      {
        path: 'ai/chat',
        name: 'AiChat',
        component: () => import('@/views/ai/ChatView.vue'),
        meta: { title: 'AI 助手', icon: 'RobotOutlined', roles: ['ADMIN', 'KEEPER'] }
      },
      {
        path: 'system/user',
        name: 'User',
        component: () => import('@/views/system/UserView.vue'),
        meta: { title: '用户管理', icon: 'UserOutlined', roles: ['ADMIN'] }
      }
    ]
  },
  // 打印页独立于主框架布局（无侧栏），通过 URL 参数指定单据类型与 ID
  {
    path: '/print',
    name: 'Print',
    component: () => import('@/views/print/PrintView.vue'),
    meta: { title: '打印' }
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

function currentRole(): string | null {
  try {
    const raw = localStorage.getItem('wms_user')
    if (!raw) return null
    const user = JSON.parse(raw)
    return user?.role || null
  } catch {
    return null
  }
}

router.beforeEach((to, _from, next) => {
  if (to.meta.public) {
    next()
    return
  }
  const token = localStorage.getItem('wms_token')
  if (!token) {
    next('/login')
    return
  }
  const roles = to.meta.roles as string[] | undefined
  if (roles && roles.length > 0) {
    const role = currentRole()
    if (!role || !roles.includes(role)) {
      next('/dashboard')
      return
    }
  }
  next()
})

export default router
