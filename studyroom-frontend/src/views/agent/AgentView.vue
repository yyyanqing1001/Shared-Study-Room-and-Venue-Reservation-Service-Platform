<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { chatApi } from '@/api/agent'
import { notifyError } from '@/api/request'

interface Message {
  role: 'user' | 'assistant'
  content: string
  tools?: string
  time: string
}

const messages = ref<Message[]>([
  {
    role: 'assistant',
    content: '你好，我是自习室预约助手。你可以直接告诉我需求，例如「明天下午想要一个 4 人左右的安静研讨室，预算 40 元以内」。',
    time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  }
])
const input = ref('')
const loading = ref(false)
const conversationId = ref<number | undefined>(undefined)
const scrollRef = ref<HTMLDivElement | null>(null)

const quickPrompts = [
  '帮我查一下明天上午还有空的场地',
  '今晚 8 点两个人在图书馆附近有什么可以约的',
  '帮我算一下 A101 明天 9 点到 11 点多少钱',
  '我下周有哪些预约'
]

async function scrollToBottom() {
  await nextTick()
  if (scrollRef.value) {
    scrollRef.value.scrollTop = scrollRef.value.scrollHeight
  }
}

function now() {
  return new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

async function send(text?: string) {
  const content = (text ?? input.value).trim()
  if (!content || loading.value) return
  messages.value.push({ role: 'user', content, time: now() })
  input.value = ''
  loading.value = true
  await scrollToBottom()
  try {
    const result = await chatApi({ conversationId: conversationId.value, message: content })
    conversationId.value = result.conversationId
    messages.value.push({
      role: 'assistant',
      content: result.reply || '（模型没有返回内容）',
      tools: result.usedTools,
      time: now()
    })
  } catch (error) {
    messages.value.push({
      role: 'assistant',
      content: '抱歉，这次没能处理成功，请稍后再试。',
      time: now()
    })
    notifyError(error, 'AI 对话失败')
  } finally {
    loading.value = false
    await scrollToBottom()
  }
}

function clear() {
  conversationId.value = undefined
  messages.value = messages.value.slice(0, 1)
  ElMessage.success('已开始新会话')
}
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>AI 预约助手</h2>
        <div class="sub">自然语言描述需求，助手会调用查场地、查可用性、算费用等工具</div>
      </div>
      <el-button @click="clear">新会话</el-button>
    </div>

    <el-card class="section-card" shadow="never">
      <div ref="scrollRef" class="chat-body">
        <div v-for="(message, index) in messages" :key="index" class="chat-row" :class="message.role">
          <div class="avatar">{{ message.role === 'user' ? '我' : 'AI' }}</div>
          <div class="bubble">
            <div class="bubble-text">{{ message.content }}</div>
            <div v-if="message.tools" class="tools">调用工具：{{ message.tools }}</div>
            <div class="bubble-time">{{ message.time }}</div>
          </div>
        </div>
        <div v-if="loading" class="chat-row assistant">
          <div class="avatar">AI</div>
          <div class="bubble"><el-skeleton :rows="1" animated /></div>
        </div>
      </div>

      <div class="quick">
        <el-tag v-for="prompt in quickPrompts" :key="prompt" class="quick-tag" effect="plain" @click="send(prompt)">
          {{ prompt }}
        </el-tag>
      </div>

      <div class="chat-input">
        <el-input
          v-model="input"
          type="textarea"
          :rows="2"
          resize="none"
          placeholder="描述你的预约需求，Enter 发送 / Shift+Enter 换行"
          @keydown.enter.exact.prevent="send()"
        />
        <el-button type="primary" :loading="loading" style="height: 56px" @click="send()">发送</el-button>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.chat-body {
  height: 420px;
  overflow-y: auto;
  padding: 8px 4px;
  background: #fafbfd;
  border: 1px solid var(--border);
  border-radius: 12px;
}

.chat-row { display: flex; gap: 10px; margin-bottom: 14px; }
.chat-row.user { flex-direction: row-reverse; }

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: #e0e7ff;
  color: #3730a3;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.chat-row.user .avatar { background: #2f6fed; color: #fff; }

.bubble {
  max-width: 72%;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 10px 12px;
  font-size: 13px;
  line-height: 1.7;
}

.chat-row.user .bubble { background: #2f6fed; border-color: #2f6fed; color: #fff; }
.bubble-text { white-space: pre-wrap; word-break: break-word; }
.bubble-time { font-size: 11px; color: #9ca3af; margin-top: 6px; text-align: right; }
.chat-row.user .bubble-time { color: #dbeafe; }
.tools { margin-top: 6px; font-size: 11px; color: #6b7280; background: #f3f4f6; border-radius: 6px; padding: 4px 8px; }

.quick { display: flex; gap: 8px; flex-wrap: wrap; margin: 12px 0; }
.quick-tag { cursor: pointer; }

.chat-input { display: flex; gap: 10px; align-items: flex-end; }
</style>
