<template>
  <div class="login-page">
    <div class="login-box">
      <div class="login-title">
        <h2>AI星辰WMS</h2>
        <p>智能仓储管理系统</p>
      </div>
      <a-form layout="vertical" :model="form" @finish="handleLogin">
        <a-form-item name="username" :rules="[{ required: true, message: '请输入用户名' }]">
          <a-input v-model:value="form.username" size="large" placeholder="用户名">
            <template #prefix><UserOutlined /></template>
          </a-input>
        </a-form-item>
        <a-form-item name="password" :rules="[{ required: true, message: '请输入密码' }]">
          <a-input-password v-model:value="form.password" size="large" placeholder="密码" @pressEnter="handleLogin">
            <template #prefix><LockOutlined /></template>
          </a-input-password>
        </a-form-item>
        <a-button type="primary" size="large" block :loading="loading" html-type="submit">
          登 录
        </a-button>
      </a-form>
      <div class="login-tip">演示账号：admin / 123456 ，keeper / 123456</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { UserOutlined, LockOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const form = reactive({ username: 'admin', password: '123456' })

async function handleLogin() {
  loading.value = true
  try {
    await userStore.login({ ...form })
    message.success('登录成功')
    router.replace('/')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1e3c72 0%, #2a5298 100%);
}
.login-box {
  width: 380px;
  padding: 40px 36px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
}
.login-title {
  text-align: center;
  margin-bottom: 28px;
}
.login-title h2 {
  margin: 0;
  font-size: 28px;
  color: #1677ff;
  letter-spacing: 2px;
}
.login-title p {
  margin: 8px 0 0;
  color: #888;
}
.login-tip {
  margin-top: 16px;
  text-align: center;
  color: #aaa;
  font-size: 12px;
}
</style>
