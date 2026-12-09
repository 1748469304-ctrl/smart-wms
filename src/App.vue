<template>
  <a-config-provider :locale="zhCN" :theme="themeConfig">
    <router-view />
  </a-config-provider>
</template>

<script setup lang="ts">
import zhCN from 'ant-design-vue/es/locale/zh_CN'
import dayjs from 'dayjs'
import 'dayjs/locale/zh-cn'
dayjs.locale('zh-cn')

// 全局主题：与登录页「深蓝 + 青绿」设计语言一致
const themeConfig = {
  token: {
    colorPrimary: '#0ea5b7',
    colorInfo: '#0ea5b7',
    colorLink: '#0e7490',
    colorSuccess: '#16a34a',
    colorWarning: '#f59e0b',
    colorError: '#ef4444',
    borderRadius: 8,
    colorBgLayout: '#f4f6f9',
    colorBorderSecondary: '#eef1f6',
    fontSize: 14,
    controlHeight: 34,
  },
  components: {
    Table: {
      headerBg: '#f7f9fc',
      headerColor: '#5b6b82',
      rowHoverBg: 'rgba(14,165,183,0.06)',
      borderColor: '#f2f4f8',
    },
    Card: {
      headerBg: '#fff',
    },
    Modal: {
      titleFontSize: 16,
      borderRadiusLG: 14,
    },
    Drawer: {
      fontSizeLG: 16,
    },
  },
}
</script>
