<script setup lang="ts">
import { ref } from 'vue'
import { chatApi } from '@/api/agent'

interface Message {
  role: 'user' | 'assistant'
  content: string
}

const messages = ref<Message[]>([])
const input = ref('')
const loading = ref(false)
const error = ref('')

async function send() {
  const text = input.value.trim()
  if (!text) return
  messages.value.push({ role: 'user', content: text })
  input.value = ''
  loading.value = true
  error.value = ''
  try {
    const result = await chatApi({ message: text })
    messages.value.push({ role: 'assistant', content: result.reply })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '对话失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="card">
    <h2>AI 对话助手</h2>
    <div class="card" style="min-height: 240px">
      <p v-for="(message, index) in messages" :key="index">
        <strong>{{ message.role === 'user' ? '我' : '助手' }}：</strong>{{ message.content }}
      </p>
      <p v-if="!messages.length" class="muted">输入问题开始对话（后端 AI 接口待实现）。</p>
    </div>
    <div class="form-row" style="max-width: 100%; flex-direction: row; gap: 8px">
      <input v-model="input" style="flex: 1" placeholder="例如：帮我查一下明天的空闲场地" @keyup.enter="send" />
      <button :disabled="loading" @click="send">发送</button>
    </div>
    <p class="error">{{ error }}</p>
  </section>
</template>
