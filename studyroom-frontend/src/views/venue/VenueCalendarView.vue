<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getCalendarApi, type TimeSlot } from '@/api/venue'
import CalendarPanel from '@/components/CalendarPanel.vue'

const route = useRoute()
const router = useRouter()
const venueId = computed(() => Number(route.params.id))
const date = ref(new Date().toISOString().slice(0, 10))
const slots = ref<TimeSlot[]>([])
const error = ref('')

async function loadCalendar() {
  error.value = ''
  try {
    const result = await getCalendarApi(venueId.value, date.value)
    slots.value = result?.slots || []
  } catch (e) {
    slots.value = []
    error.value = e instanceof Error ? e.message : '日历加载失败'
  }
}

function selectSlot(slot: TimeSlot) {
  router.push({
    name: 'reservationCreate',
    query: {
      venueId: String(venueId.value),
      date: date.value,
      start: slot.startTime,
      end: slot.endTime
    }
  })
}

onMounted(loadCalendar)
</script>

<template>
  <section class="card">
    <h2>选择预约日期</h2>
    <div class="form-row">
      <input v-model="date" type="date" @change="loadCalendar" />
      <button @click="loadCalendar">查询</button>
    </div>
    <p class="error">{{ error }}</p>
  </section>
  <CalendarPanel :date="date" :slots="slots" @select="selectSlot" />
</template>
