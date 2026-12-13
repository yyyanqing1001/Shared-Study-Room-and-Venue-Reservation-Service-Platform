<script setup lang="ts">
import DataTable from '@/components/DataTable.vue'

const columns = [
  { key: 'id', label: 'ID' },
  { key: 'name', label: '场地名称' },
  { key: 'location', label: '位置' },
  { key: 'capacity', label: '容量' },
  { key: 'status', label: '状态' }
]
</script>

<template>
  <section class="card">
    <h2>场地维护</h2>
    <p class="muted">TODO: 对接运营端场地增删改查接口。</p>
    <DataTable :columns="columns" :rows="[]" />
  </section>
</template>
