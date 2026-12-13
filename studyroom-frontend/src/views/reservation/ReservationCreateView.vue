<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createOrderApi, createReservationApi } from '@/api/reservation'
import { toDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const venueId = ref(Number(route.query.venueId) || 0)
const date = ref(String(route.query.date || new Date().toISOString().slice(0, 10)))
const start = ref(String(route.query.start || '09:00'))
const end = ref(String(route.query.end || '10:00'))
const error = ref('')
const loading = ref(false)

const preview = computed(() => `${date.value} ${start.value} - ${end.value}`)

async function submit() {
  error.value = ''
  loading.value = true
  try {
    // 时间与日期拼接成后端可解析的 LocalTime / LocalDate
    const reservation = await createReservationApi({
      venueId: venueId.value,
      reservationDate: date.value,
      startTime: start.value,
      endTime: end.value
    })
    const order = await createOrderApi(reservation.id)
    router.push({ name: 'orderDetail', params: { orderNo: order.orderNo } })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '预约失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="card">
    <h2>新建预约</h2>
    <div class="form-row">
      <label>场地 ID</label>
      <input v-model.number="venueId" type="number" min="1" />
    </div>
    <div class="form-row">
      <label>日期</label>
      <input v-model="date" type="date" />
    </div>
    <div class="form-row">
      <label>开始时间</label>
      <input v-model="start" type="time" />
    </div>
    <div class="form-row">
      <label>结束时间</label>
      <input v-model="end" type="time" />
    </div>
    <p class="muted">预约时段：{{ preview }}（{{ toDateTime(date, start) }} 起）</p>
    <button :disabled="loading" @click="submit">提交预约并生成订单</button>
    <p class="error">{{ error }}</p>
  </section>
</template>
