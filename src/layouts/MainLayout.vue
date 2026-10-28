<template>
  <a-layout class="main-layout">
    <a-layout-sider v-model:collapsed="collapsed" collapsible width="220" theme="dark">
      <div class="logo">
        <span v-if="!collapsed">AI星辰WMS</span>
        <span v-else>WMS</span>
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
            <a-avatar style="background-color: #1677ff">{{ avatarText }}</a-avatar>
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
  RobotOutlined
} from '@ant-design/icons-vue'
import { useUserStore } from '@/store/user'
import {Modal} from 'ant-design-vue'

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
  RobotOutlined
}

const menuItems = computed(() =>
  router.options.routes
    .flatMap((r) => r.children || [])
    .filter((r) => r.meta?.title)
    .map((r) => ({ path: '/' + r.path, title: r.meta!.title as string, icon: r.meta!.icon as string }))
)

const selectedKeys = computed(() => [route.path])
const currentTitle = computed(() => (route.meta.title as string) || '')
const avatarText = computed(() => userStore.userInfo?.realName?.charAt(0) || '用')
const roleText = computed(() => (userStore.userInfo?.role === 'ADMIN' ? '系统管理员' : '仓管员'))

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
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 1px;
  background: rgba(255, 255, 255, 0.08);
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
