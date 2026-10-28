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
        <div class="header-title">{{ currentTitle }}</div>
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
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  DashboardOutlined,
  ShoppingOutlined,
  ContainerOutlined,
  ImportOutlined,
  ExportOutlined,
  InboxOutlined,
  RobotOutlined,
  UserOutlined
} from '@ant-design/icons-vue'
import { useUserStore } from '@/store/user'
import { Modal } from 'ant-design-vue'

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
  UserOutlined
}

const isAdmin = computed(() => userStore.userInfo?.role === 'ADMIN')
const roleClass = computed(() => (isAdmin.value ? 'role-admin' : 'role-keeper'))
// 双角色视觉差异：管理员深蓝（#001529）、仓管员深绿（#004d40）
const siderBg = computed(() => (isAdmin.value ? '#001529' : '#004d40'))
const roleColor = computed(() => (isAdmin.value ? 'blue' : 'green'))
const roleText = computed(() => (isAdmin.value ? '系统管理员' : '仓管员'))
const brandText = computed(() => (isAdmin.value ? 'AI星辰WMS 管理端' : 'AI星辰WMS 仓管端'))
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
const avatarText = computed(() => userStore.userInfo?.realName?.charAt(0) || '用')

function onMenuClick({ key }: { key: string }) {
  router.push(key)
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
  min-height: 100vh;
}
.logo {
  height: 56px;
  line-height: 56px;
  text-align: center;
  color: #fff;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 1px;
  background: rgba(255, 255, 255, 0.1);
}
.role-admin {
  background: linear-gradient(135deg, #1677ff, #001529);
}
.role-keeper {
  background: linear-gradient(135deg, #13c2c2, #004d40);
}
/* 仓管端侧边栏整体替换为深绿主题 */
.main-layout :deep(.sider-keeper),
.main-layout :deep(.sider-keeper .ant-menu-dark),
.main-layout :deep(.sider-keeper .ant-menu-dark .ant-menu-item:hover) {
  background: #004d40;
}
.header {
  background: #fff;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
}
.header-title {
  font-size: 16px;
  font-weight: 600;
}
.user-area {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}
.role-tag {
  margin-inline-end: 0;
}
.user-name {
  font-size: 14px;
}
.content {
  margin: 16px;
  padding: 20px;
  background: #fff;
  border-radius: 8px;
  min-height: calc(100vh - 104px);
}
</style>
