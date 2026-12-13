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
        <div class="eyebrow">自然语言 · 工具调用</div>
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
  height: 440px;
  overflow-y: auto;
  padding: var(--s-lg) var(--s-xl);
  background: var(--canvas-soft);
  border: 1px solid var(--hairline);
  border-radius: 0;
}

.chat-row { display: flex; gap: var(--s-sm); margin-bottom: var(--s-md); }
.chat-row.user { flex-direction: row-reverse; }

.avatar {
  width: 30px;
  height: 30px;
  border-radius: 0;
  background: var(--canvas);
  border: 1px solid var(--divider);
  color: var(--ink-2);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.chat-row.user .avatar { background: var(--ink); border-color: var(--ink); color: #fff; }

.bubble {
  max-width: 72%;
  background: var(--canvas);
  border: 1px solid var(--divider);
  border-radius: 8px;
  padding: var(--s-sm) var(--s-md);
  font-size: 14px;
  line-height: 1.5;
  letter-spacing: -0.28px;
  color: var(--ink);
}

.chat-row.user .bubble {
  background: var(--ink);
  border-color: var(--ink);
  color: #fff;
  border-radius: 8px;
}
.bubble-text { white-space: pre-wrap; word-break: break-word; }
.bubble-time {
  font-size: 11px;
  color: var(--steel);
  margin-top: 6px;
  text-align: right;
  letter-spacing: 0;
}
.chat-row.user .bubble-time { color: #bfbfbf; }
.tools {
  margin-top: var(--s-xs);
  font-size: 11px;
  letter-spacing: 0;
  color: var(--ink-2);
  background: var(--canvas-soft);
  border-left: 2px solid var(--dji-primary);
  padding: 4px 8px;
}
.chat-row.user .tools { background: rgba(255,255,255,.08); color: #d9d9d9; border-left-color: #fff; }

.quick {
  display: flex;
  gap: var(--s-xs);
  flex-wrap: wrap;
  margin: var(--s-md) 0;
  padding-top: var(--s-md);
  border-top: 1px solid var(--hairline);
}
.quick-tag { cursor: pointer; }
.quick-tag:hover { border-color: var(--dji-primary); color: var(--dji-primary); }

.chat-input {
  display: flex;
  gap: var(--s-sm);
  align-items: flex-end;
  padding-top: var(--s-md);
  border-top: 1px solid var(--hairline);
}
</style>
