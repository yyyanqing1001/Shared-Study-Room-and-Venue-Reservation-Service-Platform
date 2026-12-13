<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getStatsApi, type StatsVO } from '@/api/checkin'

const stats = ref<StatsVO | null>(null)
const error = ref('')

onMounted(async () => {
  try {
    stats.value = await getStatsApi()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '统计加载失败'
  }
})
</script>

<template>
  <section class="card">
    <h2>统计概览</h2>
    <p class="error">{{ error }}</p>
    <div v-if="stats" class="grid">
      <div class="card"><p class="muted">累计预约</p><h2>{{ stats.totalReservations }}</h2></div>
      <div class="card"><p class="muted">累计订单</p><h2>{{ stats.totalOrders }}</h2></div>
      <div class="card"><p class="muted">累计收入</p><h2>¥{{ stats.totalRevenue }}</h2></div>
      <div class="card"><p class="muted">平均评分</p><h2>{{ stats.averageRating }}</h2></div>
      <div class="card"><p class="muted">违约次数</p><h2>{{ stats.violationCount }}</h2></div>
    </div>
    <p v-else class="muted">暂无统计数据（后端接口待实现）。</p>
  </section>
</template>
