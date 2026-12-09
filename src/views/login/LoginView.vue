<template>
  <div class="login-page">
    <!-- 左侧品牌展示区 -->
    <aside class="brand-side">
      <div class="brand-logo">
        <div class="logo-icon">
          <svg viewBox="0 0 256 256" fill="currentColor">
            <path d="M224 128v80a16 16 0 0 1-16 16H48a16 16 0 0 1-16-16v-80a16 16 0 0 1 16-16h160a16 16 0 0 1 16 16zM64 160h64v32H64zM48 72h160v24H48zM48 40h160v24H48z"/>
          </svg>
        </div>
        <span class="logo-text">智能仓储管理系统</span>
      </div>

      <div class="brand-hero">
        <h1>智能仓储<br><span class="highlight">数字化管理平台</span></h1>
        <p class="sub">一站式仓储管理解决方案，覆盖入库、出库、库存盘点全流程，让每一件商品都有迹可循。</p>

        <div class="brand-features">
          <div class="feature-item">
            <div class="feat-icon">
              <svg viewBox="0 0 256 256" fill="currentColor">
                <path d="M128 24L24 72v112l104 56 104-56V72zm0 32l72 38.7v76.6L128 208l-72-36.7V94.7z"/>
              </svg>
            </div>
            <span>全流程数字化 · 入库/出库/盘点一体化</span>
          </div>
          <div class="feature-item">
            <div class="feat-icon">
              <svg viewBox="0 0 256 256" fill="currentColor">
                <path d="M224 48H32a16 16 0 0 0-16 16v128a16 16 0 0 0 16 16h192a16 16 0 0 0 16-16V64a16 16 0 0 0-16-16zM48 80h80v16H48zm0 32h80v16H48zm0 32h48v16H48zm144 32h-64v-16h64zm0-32h-64v-16h64zm0-32h-64V96h64z"/>
              </svg>
            </div>
            <span>实时数据看板 · 库存状态一目了然</span>
          </div>
          <div class="feature-item">
            <div class="feat-icon">
              <svg viewBox="0 0 256 256" fill="currentColor">
                <path d="M128 24a104 104 0 1 0 104 104A104.12 104.12 0 0 0 128 24zm0 192a88 88 0 1 1 88-88 88.1 88.1 0 0 1-88 88zm45.66-121.66a8 8 0 0 0-11.32 0L120 136.69l-21.66-21.65a8 8 0 0 0-11.32 11.32l27.22 27.22a8 8 0 0 0 11.32 0l48.1-48.1a8 8 0 0 0 0-11.32z"/>
              </svg>
            </div>
            <span>多角色权限 · 仓库管理员/操作员分级管控</span>
          </div>
        </div>
      </div>
    </aside>

    <!-- 右侧登录表单 -->
    <main class="form-side">
      <div class="login-card">
        <div class="login-header">
          <h2>欢迎回来</h2>
          <p>请登录您的账号以继续使用</p>
        </div>

        <a-form layout="vertical" :model="form" @finish="handleLogin">
          <a-form-item name="username" :rules="[{ required: true, message: '请输入用户名' }]">
            <a-input v-model:value="form.username" size="large" placeholder="请输入用户名">
              <template #prefix>
                <UserOutlined style="color: #9CA3AF" />
              </template>
            </a-input>
          </a-form-item>

          <a-form-item name="password" :rules="[{ required: true, message: '请输入密码' }]">
            <a-input-password
              v-model:value="form.password"
              size="large"
              placeholder="请输入密码"
              @pressEnter="handleLogin"
            >
              <template #prefix>
                <LockOutlined style="color: #9CA3AF" />
              </template>
            </a-input-password>
          </a-form-item>

          <div class="form-row">
            <a-checkbox v-model:checked="rememberMe">记住我</a-checkbox>
            <a class="forgot-link" @click.prevent>忘记密码？</a>
          </div>

          <a-button
            type="primary"
            size="large"
            block
            :loading="loading"
            html-type="submit"
            class="login-btn"
          >
            登 录
          </a-button>
        </a-form>

        <div class="divider">演示账号（点击自动填充）</div>

        <div class="demo-tip">
          <div class="demo-account" @click="fillAccount('admin', '123456')">
            <span class="role-tag">管理员</span>
            <b>admin</b> / 123456
          </div>
          <div class="demo-account" @click="fillAccount('keeper', '123456')">
            <span class="role-tag">仓管员</span>
            <b>keeper</b> / 123456
          </div>
        </div>

        <div class="footer">
          © 2026 智能仓储管理系统
        </div>
      </div>
    </main>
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
const rememberMe = ref(true)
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

function fillAccount(username: string, password: string) {
  form.username = username
  form.password = password
  message.info(`已填充 ${username} 账号，点击「登 录」即可进入`)
}
</script>

<style scoped>
.login-page {
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  min-height: 100vh;
  background: #f4f6f9;
}

/* ═══ 左侧品牌区 ═══ */
.brand-side {
  position: relative;
  background: linear-gradient(160deg, #0b1a2e 0%, #102a4c 100%);
  color: #e8eef5;
  padding: 56px 64px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.brand-side::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.03) 1px, transparent 1px);
  background-size: 48px 48px;
  pointer-events: none;
}

.brand-side::after {
  content: '';
  position: absolute;
  width: 560px;
  height: 560px;
  right: -180px;
  top: -180px;
  background: radial-gradient(circle, rgba(14, 165, 183, 0.18) 0%, transparent 70%);
  pointer-events: none;
}

.brand-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  position: relative;
  z-index: 1;
}

.brand-logo .logo-icon {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #0ea5b7, #0891b2);
  border-radius: 10px;
  display: grid;
  place-items: center;
  box-shadow: 0 4px 16px rgba(14, 165, 183, 0.3);
}

.brand-logo .logo-icon svg {
  width: 22px;
  height: 22px;
  color: #fff;
}

.brand-logo .logo-text {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.brand-hero {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  position: relative;
  z-index: 1;
  margin-top: 48px;
}

.brand-hero h1 {
  font-size: 40px;
  font-weight: 700;
  line-height: 1.25;
  letter-spacing: -0.5px;
  margin-bottom: 20px;
  color: #fff;
}

.brand-hero h1 .highlight {
  background: linear-gradient(120deg, #22d3ee, #0ea5b7);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.brand-hero p.sub {
  font-size: 16px;
  color: rgba(232, 238, 245, 0.65);
  max-width: 420px;
  line-height: 1.7;
}

.brand-features {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-top: 48px;
  position: relative;
  z-index: 1;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 14px;
  color: rgba(232, 238, 245, 0.8);
  font-size: 14px;
}

.feature-item .feat-icon {
  width: 36px;
  height: 36px;
  flex: none;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 8px;
  display: grid;
  place-items: center;
}

.feature-item .feat-icon svg {
  width: 18px;
  height: 18px;
  color: #0ea5b7;
}

/* ═══ 右侧登录表单区 ═══ */
.form-side {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
}

.login-card {
  width: 100%;
  max-width: 400px;
  background: #fff;
  border-radius: 16px;
  padding: 44px 40px 36px;
  box-shadow:
    0 1px 2px rgba(18, 20, 24, 0.04),
    0 8px 24px -8px rgba(18, 20, 24, 0.1),
    0 32px 64px -32px rgba(18, 20, 24, 0.14);
}

.login-header {
  margin-bottom: 32px;
}

.login-header h2 {
  font-size: 24px;
  font-weight: 700;
  color: #1a2332;
  letter-spacing: -0.3px;
  margin: 0;
}

.login-header p {
  margin-top: 6px;
  font-size: 14px;
  color: #6b7889;
}

.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28px;
  margin-top: -8px;
}

.forgot-link {
  font-size: 13px;
  color: #0ea5b7;
  text-decoration: none;
  cursor: pointer;
  transition: opacity 0.2s;
}

.forgot-link:hover {
  opacity: 0.8;
}

.login-btn {
  height: 48px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 4px;
  background: linear-gradient(135deg, #0ea5b7, #0891b2);
  border: none;
  box-shadow: 0 4px 14px rgba(14, 165, 183, 0.3);
}

.login-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 20px rgba(14, 165, 183, 0.4);
}

.divider {
  display: flex;
  align-items: center;
  gap: 16px;
  margin: 28px 0 20px;
  color: #6b7889;
  font-size: 12px;
}

.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: #e2e8f0;
}

.demo-tip {
  background: #f7fafc;
  border: 1px solid #edf2f7;
  border-radius: 10px;
  padding: 14px 16px;
  font-size: 12px;
  color: #6b7889;
  line-height: 1.8;
}

.demo-tip b {
  color: #1a2332;
  font-weight: 600;
}

.demo-tip .role-tag {
  display: inline-block;
  padding: 1px 8px;
  background: rgba(14, 165, 183, 0.1);
  color: #0e7490;
  border-radius: 4px;
  font-size: 11px;
  margin-right: 4px;
}

.demo-tip .demo-account {
  cursor: pointer;
  border-radius: 6px;
  padding: 4px 8px;
  margin: 0 -8px;
  transition: background 0.2s;
}

.demo-tip .demo-account:hover {
  background: rgba(14, 165, 183, 0.08);
}

.footer {
  text-align: center;
  margin-top: 32px;
  font-size: 12px;
  color: #a0aec0;
}

/* 输入框样式微调 */
:deep(.ant-input-affix-wrapper) {
  height: 46px;
  border: 1.5px solid #e2e8f0;
  border-radius: 10px;
  background: #fafbfc;
}

:deep(.ant-input-affix-wrapper:hover) {
  border-color: #cbd5e0;
  background: #fff;
}

:deep(.ant-input-affix-wrapper-focused),
:deep(.ant-input-affix-wrapper:focus) {
  border-color: #0ea5b7 !important;
  background: #fff !important;
  box-shadow: 0 0 0 3px rgba(14, 165, 183, 0.1) !important;
}

/* 响应式 */
@media (max-width: 1024px) {
  .login-page {
    grid-template-columns: 1fr;
  }
  .brand-side {
    padding: 32px 40px;
    min-height: 280px;
  }
  .brand-hero h1 {
    font-size: 28px;
  }
  .brand-hero p.sub {
    font-size: 14px;
  }
  .feature-item {
    display: none;
  }
}

@media (max-width: 640px) {
  .brand-side {
    display: none;
  }
  .form-side {
    padding: 20px;
  }
  .login-card {
    padding: 32px 24px;
  }
}
</style>
