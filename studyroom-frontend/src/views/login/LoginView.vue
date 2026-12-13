<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { loginApi } from '@/api/user'
import { useUserStore } from '@/stores/user'

const username = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)
const router = useRouter()
const userStore = useUserStore()

async function handleLogin() {
  error.value = ''
  loading.value = true
  try {
    const user = await loginApi({ username: username.value, password: password.value })
    // TODO: 后端接入 JWT 后改用登录接口返回的真实 token
    userStore.setLogin('mock-token', user)
    router.push('/venues')
  } catch (e) {
    error.value = e instanceof Error ? e.message : '登录失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="card">
    <h2>登录</h2>
    <form @submit.prevent="handleLogin">
      <div class="form-row">
        <label for="username">用户名</label>
        <input id="username" v-model="username" autocomplete="username" />
      </div>
      <div class="form-row">
        <label for="password">密码</label>
        <input id="password" v-model="password" type="password" autocomplete="current-password" />
      </div>
      <button type="submit" :disabled="loading">登录</button>
    </form>
    <p class="error">{{ error }}</p>
    <p class="muted">还没有账号？<router-link to="/register">去注册</router-link></p>
    <p class="muted">后端登录逻辑待实现，当前页面仅完成接口对接骨架。</p>
  </section>
</template>
