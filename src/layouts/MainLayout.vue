<template>
  <a-layout class="main-layout">
    <a-layout-sider
      v-model:collapsed="collapsed"
      collapsible
      width="220"
      theme="dark"
      :style="{ background: siderBg }"
      :class="{ 'sider-keeper': !isAdmin }"
    >
      <div class="logo" :class="roleClass">
        <span class="logo-icon" v-if="!collapsed"></span>
        <span v-if="!collapsed">{{ brandText }}</span>
        <span v-else>{{ brandShort }}</span>
      </div>
      <a-menu
        theme="dark"
        mode="inline"
        :selected-keys="selectedKeys"
        @click="onMenuClick"
      >
        <a-menu-item v-for="item in menuItems" :key="item.path">
          <component :is="iconMap[item.icon]" />
          <span>{{ item.title }}</span>
        </a-menu-item>
      </a-menu>
    </a-layout-sider>

    <a-layout>
      <a-layout-header class="header">
        <div class="header-left">
          <a-button
            class="collapse-btn"
            type="text"
            :aria-label="collapsed ? '展开侧边栏' : '折叠侧边栏'"
            @click="collapsed = !collapsed"
          >
            <MenuUnfoldOutlined v-if="collapsed" />
            <MenuFoldOutlined v-else />
          </a-button>
          <a-breadcrumb class="breadcrumb">
            <a-breadcrumb-item>
              <a @click="goHome">
                <HomeOutlined />
                <span>首页</span>
              </a>
            </a-breadcrumb-item>
            <a-breadcrumb-item>{{ currentTitle }}</a-breadcrumb-item>
          </a-breadcrumb>
        </div>
        <a-popover trigger="click" placement="bottomRight" @open-change="onBellOpen">
          <template #content>
            <div class="notif-panel">
              <div class="notif-head">
                <b>通知</b>
                <a @click="onReadAll">全部已读</a>
              </div>
              <a-list size="small" :data-source="notifications" :locale="{ emptyText: '暂无通知' }">
                <template #renderItem="{ item }">
                  <a-list-item class="notif-item" :class="{ unread: item.isRead === 0 }" @click="onReadOne(item)">
                    <a-list-item-meta
                      :title="item.title"
                      :description="(item.content || '') + (item.createTime ? ' · ' + item.createTime : '')"
                    />
                  </a-list-item>
                </template>
              </a-list>
            </div>
          </template>
          <a-badge :count="unread" size="small" :offset="[-4, 4]">
            <BellOutlined class="bell-icon" />
          </a-badge>
        </a-popover>
        <a-dropdown>
          <span class="user-area">
            <a-tag :color="roleColor" class="role-tag">{{ roleText }}</a-tag>
            <a-avatar :style="{ backgroundColor: roleColor }">{{ avatarText }}</a-avatar>
            <span class="user-name">{{ userStore.userInfo?.realName || '用户' }}</span>
          </span>
          <template #overlay>
            <a-menu>
              <a-menu-item key="role">角色：{{ roleText }}</a-menu-item>
              <a-menu-divider />
              <a-menu-item key="logout" @click="handleLogout">退出登录</a-menu-item>
            </a-menu>
          </template>
        </a-dropdown>
      </a-layout-header>

      <a-layout-content class="content">
        <router-view />
      </a-layout-content>
    </a-layout>
  </a-layout>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import {
  notificationPage,
  markAllNotificationRead,
  markNotificationRead,
  unreadCount,
  type SysNotification
} from '@/api/notification'
import { useRoute, useRouter } from 'vue-router'
import {
  DashboardOutlined,
  ShoppingOutlined,
  ContainerOutlined,
  ImportOutlined,
  ExportOutlined,
  InboxOutlined,
  RobotOutlined,
  UserOutlined,
  ProfileOutlined,
  GroupOutlined,
  CarryOutOutlined,
  BarChartOutlined,
  BellOutlined,
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  HomeOutlined
} from '@ant-design/icons-vue'
import { useUserStore } from '@/store/user'
import { Modal, message } from 'ant-design-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const collapsed = ref(false)

const iconMap: Record<string, any> = {
  DashboardOutlined,
  ShoppingOutlined,
  ContainerOutlined,
  ImportOutlined,
  ExportOutlined,
  InboxOutlined,
  RobotOutlined,
  UserOutlined,
  ProfileOutlined,
  GroupOutlined,
  CarryOutOutlined,
  BarChartOutlined,
  BellOutlined
}

const isAdmin = computed(() => userStore.userInfo?.role === 'ADMIN')
const roleClass = computed(() => (isAdmin.value ? 'role-admin' : 'role-keeper'))
// 侧边栏统一为登录页同款「深蓝渐变」；角色差异保留在顶栏徽标（管理员蓝 / 仓管员绿）
const siderBg = 'linear-gradient(180deg, #0b1a2e 0%, #102a4c 100%)'
const roleColor = computed(() => (isAdmin.value ? 'blue' : 'green'))
const roleText = computed(() => (isAdmin.value ? '系统管理员' : '仓管员'))
const brandText = computed(() => (isAdmin.value ? '智能仓储管理系统 管理端' : '智能仓储管理系统 仓管端'))
const brandShort = computed(() => (isAdmin.value ? '管理' : '仓管'))

const menuItems = computed(() =>
  router.options.routes
    .flatMap((r) => r.children || [])
    .filter((r) => r.meta?.title)
    .filter((r) => {
      const roles = r.meta?.roles as string[] | undefined
      if (!roles || roles.length === 0) return true
      return roles.includes(userStore.userInfo?.role || '')
    })
    .map((r) => ({ path: '/' + r.path, title: r.meta!.title as string, icon: r.meta!.icon as string }))
)

const selectedKeys = computed(() => [route.path])
const currentTitle = computed(() => (route.meta.title as string) || '')
// 站内通知：未读数量 + 实时事件流，业务通知产生时立即提醒
const unread = ref(0)
const notifications = ref<SysNotification[]>([])
let notificationSource: EventSource | null = null

async function loadUnread() {
  unread.value = (await unreadCount()).unread
}

async function loadNotifications() {
  notifications.value = ((await notificationPage({ pageNum: 1, pageSize: 10 })) as unknown as { records: SysNotification[] }).records
}

async function onBellOpen(open: boolean) {
  if (open) await loadNotifications()
}

async function onReadOne(item: SysNotification) {
  if (item.isRead === 0) {
    await markNotificationRead([item.id])
  }
  await Promise.all([loadNotifications(), loadUnread()])
}

async function onReadAll() {
  await markAllNotificationRead()
  await Promise.all([loadNotifications(), loadUnread()])
}

onMounted(() => {
  loadUnread()
  const token = localStorage.getItem('wms_token')
  if (!token) return
  notificationSource = new EventSource(`/api/dashboard/events?token=${encodeURIComponent(token)}`)
  notificationSource.addEventListener('notification', (e) => {
    try {
      const data = JSON.parse((e as MessageEvent).data) as { title?: string; message?: string }
      message.warning(data.title || data.message || '收到新的通知')
    } catch {
      // 事件内容不是 JSON 时只刷新未读数
    }
    loadUnread()
  })
})

onBeforeUnmount(() => {
  notificationSource?.close()
})

const avatarText = computed(() => userStore.userInfo?.realName?.charAt(0) || '用')

function onMenuClick({ key }: { key: string }) {
  router.push(key)
}

function goHome() {
  if (route.path !== '/dashboard') router.push('/dashboard')
}

function handleLogout() {
  Modal.confirm({
    title: '确认退出登录？',
    onOk: async () => {
      await userStore.logout()
      router.replace('/login')
    }
  })
}
</script>

<style scoped>
.main-layout {
  height: 100vh;
  overflow: hidden;
  background: #f4f6f9;
}
.logo {
  height: 56px;
  line-height: 56px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.5px;
  background: rgba(255, 255, 255, 0.06);
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  overflow: hidden;
  white-space: nowrap;
}
.logo-icon {
  flex: none;
  width: 22px;
  height: 22px;
  border-radius: 6px;
  background: linear-gradient(135deg, #0ea5b7, #0891b2);
  box-shadow: 0 2px 8px rgba(14, 165, 183, 0.4);
}
/* 侧边栏深蓝渐变 + 青绿选中态（登录页同款设计语言） */
.main-layout :deep(.ant-layout-sider),
.main-layout :deep(.ant-menu-dark) {
  background: transparent;
}
.main-layout :deep(.ant-menu-dark .ant-menu-item-selected) {
  background: linear-gradient(135deg, #0ea5b7, #0891b2);
  box-shadow: 0 2px 8px rgba(14, 165, 183, 0.3);
}
.main-layout :deep(.ant-menu-dark .ant-menu-item:hover) {
  background: rgba(14, 165, 183, 0.18);
}
.header {
  background: #fff;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-width: 0;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
}
.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}
.collapse-btn {
  flex: none;
  font-size: 16px;
  color: #475569;
}
.breadcrumb {
  font-size: 14px;
  min-width: 0;
  white-space: nowrap;
}
.breadcrumb :deep(.ant-breadcrumb-link) {
  color: #475569;
}
.breadcrumb :deep(.ant-breadcrumb-link a) {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #0e7490;
}
.bell-icon {
  font-size: 17px;
  color: #475569;
  padding: 0 14px;
  cursor: pointer;
}
.notif-panel {
  width: 340px;
}
.notif-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 6px;
  border-bottom: 1px solid #e2e8f0;
  margin-bottom: 4px;
}
.notif-item {
  cursor: pointer;
}
.notif-item.unread :deep(.ant-list-item-meta-title) {
  font-weight: 600;
}
.user-area {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  white-space: nowrap;
  cursor: pointer;
}
.role-tag {
  margin-inline-end: 0;
}
.user-name {
  font-size: 14px;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
}
.content {
  margin: 16px;
  padding: 4px 4px 0;
  background: transparent;
  border-radius: 12px;
  min-height: calc(100vh - 104px);
  overflow: auto;
}
</style>
