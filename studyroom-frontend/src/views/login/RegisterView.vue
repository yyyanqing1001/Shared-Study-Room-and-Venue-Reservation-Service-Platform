<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { registerApi } from '@/api/user'

const username = ref('')
const password = ref('')
const realName = ref('')
const phone = ref('')
const error = ref('')
const message = ref('')
const router = useRouter()

async function handleRegister() {
  error.value = ''
  message.value = ''
  try {
    await registerApi({
      username: username.value,
      password: password.value,
      realName: realName.value,
      phone: phone.value
    })
    message.value = '注册成功，请登录'
    router.push('/login')
  } catch (e) {
    error.value = e instanceof Error ? e.message : '注册失败'
  }
}
</script>

<template>
  <section class="card">
    <h2>注册</h2>
    <form @submit.prevent="handleRegister">
      <div class="form-row">
        <label for="username">用户名</label>
        <input id="username" v-model="username" />
      </div>
      <div class="form-row">
        <label for="password">密码</label>
        <input id="password" v-model="password" type="password" />
      </div>
      <div class="form-row">
        <label for="realName">姓名</label>
        <input id="realName" v-model="realName" />
      </div>
      <div class="form-row">
        <label for="phone">手机号</label>
        <input id="phone" v-model="phone" />
      </div>
      <button type="submit">注册</button>
    </form>
    <p class="error">{{ error }}</p>
    <p class="muted">{{ message }}</p>
    <p class="muted">已有账号？<router-link to="/login">去登录</router-link></p>
  </section>
</template>
