<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const menus = computed(() => {
  const items = [
    { path: '/venues', match: '/venues', label: '场地预约' },
    { path: '/reservations/mine', match: '/reservations', label: '我的预约' },
    { path: '/checkin', match: '/checkin', label: '扫码签到' },
    { path: '/reviews', match: '/reviews', label: '评价中心' },
    { path: '/violations', match: '/violations', label: '违规与申诉' },
    { path: '/agent', match: '/agent', label: 'AI 助手' }
  ]
  if (userStore.isStaff) {
    items.push({ path: '/admin', match: '/admin', label: '运营后台' })
  }
  items.push({ path: '/account', match: '/account', label: '个人中心' })
  return items
})

const isActive = (match: string) => route.path === match || route.path.startsWith(`${match}/`)

const today = computed(() =>
  new Intl.DateTimeFormat('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' }).format(new Date())
)

const footerCols = [
  {
    title: '预约服务',
    links: [
      { label: '场地列表', to: '/venues' },
      { label: '我的预约', to: '/reservations/mine' },
      { label: '扫码签到', to: '/checkin' }
    ]
  },
  {
    title: '使用规则',
    links: [
      { label: '评价中心', to: '/reviews' },
      { label: '违规与申诉', to: '/violations' },
      { label: '签到规则', to: '/checkin' }
    ]
  },
  {
    title: '支持',
    links: [
      { label: 'AI 预约助手', to: '/agent' },
      { label: '运营后台', to: '/admin' },
      { label: '功能入口', to: '/account' }
    ]
  }
]

function logout() {
  userStore.logout()
  router.push('/login')
}
</script>

<template>
  <div class="site-shell">
    <!-- 公告条 -->
    <div class="announce-bar">
      <div class="announce-inner">
        <span class="dot"></span>
        <span>扫码签到已上线，预约开始前 30 分钟即可入场核验</span>
        <router-link to="/checkin" class="announce-link">了解流程 ›</router-link>
      </div>
    </div>

    <!-- 顶部导航 -->
    <header class="site-nav">
      <div class="nav-inner">
        <router-link to="/venues" class="site-logo">
          <span class="logo-mark">静</span>
          <span>
            <span class="logo-text">共享自习室</span>
            <span class="logo-sub">场地预约服务平台</span>
          </span>
        </router-link>

        <nav class="nav-links">
          <router-link
            v-for="item in menus"
            :key="item.path"
            :to="item.path"
            class="nav-link"
            :class="{ 'is-active': isActive(item.match) }"
          >
            {{ item.label }}
          </router-link>
        </nav>

        <div class="nav-actions">
          <span v-if="userStore.isStaff" class="region-pill is-tier">运营 / 核验</span>
          <router-link to="/account" class="nav-user" title="个人中心 / 功能入口">
            {{ userStore.displayName }}
          </router-link>
          <el-button type="primary" size="small" @click="logout">退出登录</el-button>
        </div>
      </div>
    </header>

    <!-- 内容 -->
    <main class="site-main">
      <router-view />
    </main>

    <!-- 页脚 -->
    <footer class="site-footer">
      <div class="footer-inner">
        <div class="footer-top">
          <div class="footer-brand">
            <span class="logo-mark">静</span>
            <div>
              <div class="footer-title">共享自习室与场地预约服务平台</div>
              <div class="footer-tagline">{{ today }} · 校园场地统一预约</div>
            </div>
          </div>
          <router-link to="/venues" class="footer-pill">+ 立即预约</router-link>
        </div>

        <div class="footer-cols">
          <div v-for="col in footerCols" :key="col.title" class="footer-col">
            <h4>{{ col.title }}</h4>
            <router-link v-for="link in col.links" :key="link.label" :to="link.to">
              {{ link.label }}
            </router-link>
          </div>
          <div class="footer-col">
            <h4>开放时间</h4>
            <span>周一至周日 08:00 - 22:00</span>
            <span>节假日以公告为准</span>
            <span>超时 15 分钟未签到将记爽约</span>
          </div>
        </div>

        <div class="footer-legal">
          <span>© {{ new Date().getFullYear() }} 共享自习室与场地预约服务平台 · 课程项目</span>
          <span>数据仅用于教学演示</span>
        </div>
      </div>
    </footer>
  </div>
</template>
