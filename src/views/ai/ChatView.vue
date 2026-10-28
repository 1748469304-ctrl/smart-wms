<template>
  <div class="chat-page">
    <a-card class="chat-card" :bordered="false">
      <template #title>
        <Space>
          <RobotOutlined style="color: #1677ff" />
          星辰助手
          <a-tag color="blue">Spring AI · 函数调用</a-tag>
        </Space>
      </template>
      <template #extra>
        <a-button size="small" @click="clearHistory">清空对话</a-button>
      </template>

      <div ref="listRef" class="msg-list">
        <div v-if="messages.length === 0" class="empty-tip">
          <p>你好，我是星辰助手，可以回答仓储库存与出入库单据相关问题。</p>
          <a-space wrap>
            <a-tag v-for="s in suggestions" :key="s" color="processing" class="sug-tag" @click="send(s)">
              {{ s }}
            </a-tag>
          </a-space>
        </div>

        <div
          v-for="(m, idx) in messages"
          :key="idx"
          class="msg-row"
          :class="m.role === 'user' ? 'msg-user' : 'msg-ai'"
        >
          <a-avatar v-if="m.role === 'assistant'" style="background-color: #1677ff">
            <template #icon><RobotOutlined /></template>
          </a-avatar>
          <div class="bubble">
            <span v-if="m.role === 'assistant' && m.loading" class="loading-dots">
              <a-spin size="small" /> 正在思考并查询库存…
            </span>
            <span v-else class="bubble-text">{{ m.content }}</span>
          </div>
          <a-avatar v-if="m.role === 'user'" style="background-color: #52c41a">我</a-avatar>
        </div>
      </div>

      <div class="input-bar">
        <a-textarea
          v-model:value="input"
          :auto-size="{ minRows: 1, maxRows: 3 }"
          placeholder="输入仓储相关问题，Enter 发送，Shift+Enter 换行"
          :disabled="sending"
          @keydown.enter.exact.prevent="onSend"
        />
        <a-button type="primary" :loading="sending" style="margin-top: 8px" @click="onSend">发送</a-button>
      </div>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref, watch } from 'vue'
import { RobotOutlined } from '@ant-design/icons-vue'
import { Space } from 'ant-design-vue'
import { chat, type ChatHistoryMessage } from '@/api/ai'

interface UIMessage extends ChatHistoryMessage {
  loading?: boolean
}

const STORAGE_KEY = 'wms_chat_history'
const MAX_HISTORY = 10
const suggestions = ['A4打印纸现在有多少库存？', '无线鼠标在哪个库位？库存多少？', '入库单和出库单有什么区别？']

const messages = ref<UIMessage[]>([])
const input = ref('')
const sending = ref(false)
const listRef = ref<HTMLElement | null>(null)

function persist() {
  const plain = messages.value
    .filter((m) => !m.loading)
    .slice(-MAX_HISTORY)
    .map((m) => ({ role: m.role, content: m.content }))
  localStorage.setItem(STORAGE_KEY, JSON.stringify(plain))
}

function scrollBottom() {
  nextTick(() => {
    const el = listRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

watch(messages, scrollBottom, { deep: true })

async function send(text: string) {
  const content = text.trim()
  if (!content || sending.value) return
  input.value = ''
  messages.value.push({ role: 'user', content })
  const loadingMsg: UIMessage = { role: 'assistant', content: '', loading: true }
  messages.value.push(loadingMsg)
  sending.value = true
  try {
    const history: ChatHistoryMessage[] = messages.value
      .filter((m) => !m.loading)
      .slice(-(MAX_HISTORY + 1), -1)
      .map((m) => ({ role: m.role, content: m.content }))
    const answer = await chat(content, history)
    loadingMsg.content = answer
    loadingMsg.loading = false
    persist()
  } catch (e: any) {
    loadingMsg.content = '请求失败：' + (e?.message || 'AI 服务暂时不可用')
    loadingMsg.loading = false
  } finally {
    sending.value = false
  }
}

function onSend() {
  send(input.value)
}

function clearHistory() {
  messages.value = []
  localStorage.removeItem(STORAGE_KEY)
}

onMounted(() => {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) messages.value = JSON.parse(raw)
  } catch {
    localStorage.removeItem(STORAGE_KEY)
  }
})
</script>

<style scoped>
.chat-page {
  height: calc(100vh - 96px);
}
.chat-card {
  height: 100%;
  display: flex;
  flex-direction: column;
}
.msg-list {
  flex: 1;
  min-height: 360px;
  max-height: calc(100vh - 300px);
  overflow-y: auto;
  padding: 12px 8px;
  background: #f7f9fc;
  border-radius: 8px;
}
.empty-tip {
  text-align: center;
  color: #888;
  padding: 40px 16px;
}
.sug-tag {
  cursor: pointer;
  padding: 4px 10px;
}
.msg-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 16px;
}
.msg-user {
  justify-content: flex-end;
}
.bubble {
  max-width: 72%;
  padding: 10px 14px;
  border-radius: 10px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}
.msg-ai .bubble {
  background: #fff;
  border: 1px solid #e8ecf1;
}
.msg-user .bubble {
  background: #1677ff;
  color: #fff;
}
.loading-dots {
  color: #888;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
.input-bar {
  margin-top: 12px;
}
</style>
