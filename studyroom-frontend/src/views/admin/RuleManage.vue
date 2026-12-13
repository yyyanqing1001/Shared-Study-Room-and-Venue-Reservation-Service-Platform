<script setup lang="ts">
const columns = [
  { key: 'id', label: 'ID' },
  { key: 'venueId', label: '场地 ID' },
  { key: 'dayOfWeek', label: '星期' },
  { key: 'openTime', label: '开放时间' },
  { key: 'closeTime', label: '关闭时间' }
]
</script>

<template>
  <section class="card">
    <h2>规则维护</h2>
    <p class="muted">TODO: 对接开放规则与价格规则维护接口。</p>
    <table>
      <thead>
        <tr>
          <th v-for="column in columns" :key="column.key">{{ column.label }}</th>
        </tr>
      </thead>
      <tbody>
        <tr><td colspan="5" class="muted">暂无规则数据</td></tr>
      </tbody>
    </table>
  </section>
</template>
