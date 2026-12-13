<script setup lang="ts">
import type { TimeSlot } from '@/api/venue'

defineProps<{ date: string; slots: TimeSlot[] }>()
const emit = defineEmits<{ select: [slot: TimeSlot] }>()
</script>

<template>
  <section class="card">
    <h2>{{ date }} 可预约时段</h2>
    <div class="grid">
      <button
        v-for="slot in slots"
        :key="slot.startTime"
        :disabled="!slot.available"
        @click="emit('select', slot)"
      >
        {{ slot.startTime }} - {{ slot.endTime }} · ¥{{ slot.price }}
      </button>
    </div>
    <p v-if="!slots.length" class="muted">暂无时段数据（后端接口待实现）。</p>
  </section>
</template>
