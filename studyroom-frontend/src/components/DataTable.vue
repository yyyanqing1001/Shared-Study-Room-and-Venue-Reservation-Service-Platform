<script setup lang="ts">
interface Column {
  key: string
  label: string
}

defineProps<{ columns: Column[]; rows: Record<string, unknown>[] }>()
</script>

<template>
  <table>
    <thead>
      <tr>
        <th v-for="column in columns" :key="column.key">{{ column.label }}</th>
      </tr>
    </thead>
    <tbody>
      <tr v-for="(row, index) in rows" :key="index">
        <td v-for="column in columns" :key="column.key">{{ row[column.key] ?? '-' }}</td>
      </tr>
    </tbody>
  </table>
  <p v-if="!rows.length" class="muted">暂无数据</p>
</template>
