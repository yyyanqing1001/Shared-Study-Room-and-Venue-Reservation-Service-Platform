<script setup lang="ts">
import { ref } from 'vue'
import VenueManage from './VenueManage.vue'
import RuleManage from './RuleManage.vue'
import StatsChart from './StatsChart.vue'

type Tab = 'venues' | 'rules' | 'stats'
const active = ref<Tab>('venues')
const tabs: { key: Tab; label: string }[] = [
  { key: 'venues', label: '场地维护' },
  { key: 'rules', label: '规则维护' },
  { key: 'stats', label: '统计图表' }
]
</script>

<template>
  <section class="card">
    <h2>运营后台</h2>
    <div style="display: flex; gap: 8px; margin-bottom: 16px">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        :class="active === tab.key ? '' : 'btn-secondary'"
        @click="active = tab.key"
      >
        {{ tab.label }}
      </button>
    </div>
    <VenueManage v-if="active === 'venues'" />
    <RuleManage v-else-if="active === 'rules'" />
    <StatsChart v-else />
  </section>
</template>
