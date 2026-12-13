<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const router = useRouter()

const displayName = computed(() => userStore.userInfo?.realName || userStore.userInfo?.username || '未登录')

function logout() {
  userStore.logout()
  router.push('/login')
}
</script>

<template>
  <header class="app-header">
    <span class="logo">自习室预约系统</span>
    <nav>
      <router-link to="/venues">场地预约</router-link>
      <router-link to="/reservations/new">新建预约</router-link>
      <router-link to="/checkin">扫码签到</router-link>
      <router-link v-if="userStore.isAdmin" to="/admin">运营后台</router-link>
      <router-link to="/agent">AI 助手</router-link>
    </nav>
    <span class="muted">{{ displayName }}</span>
    <button v-if="userStore.isLoggedIn" class="btn-secondary" @click="logout">退出</button>
    <router-link v-else to="/login">登录</router-link>
  </header>
  <main class="app-main">
    <router-view />
  </main>
</template>
