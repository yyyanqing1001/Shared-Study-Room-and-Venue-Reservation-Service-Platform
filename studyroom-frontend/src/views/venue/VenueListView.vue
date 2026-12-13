<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getVenuesApi, type Venue, type VenueQuery } from '@/api/venue'
import { formatMoney } from '@/utils/format'

const router = useRouter()
const venues = ref<Venue[]>([])
const keyword = ref('')
const error = ref('')

const columns = [
  { key: 'name', label: '场地名称' },
  { key: 'type', label: '类型' },
  { key: 'location', label: '位置' },
  { key: 'capacity', label: '容纳人数' },
  { key: 'basePrice', label: '基础价格' },
  { key: 'openTime', label: '开放时间' }
]

async function loadVenues() {
  error.value = ''
  try {
    const query: VenueQuery = keyword.value ? { keyword: keyword.value } : {}
    const list = await getVenuesApi(query)
    venues.value = Array.isArray(list) ? list : []
  } catch (e) {
    venues.value = []
    error.value = e instanceof Error ? e.message : '场地列表加载失败'
  }
}

onMounted(loadVenues)
</script>

<template>
  <section class="card">
    <h2>场地列表</h2>
    <div class="form-row">
      <input v-model="keyword" placeholder="搜索场地名称" @keyup.enter="loadVenues" />
      <button @click="loadVenues">搜索</button>
    </div>
    <p class="error">{{ error }}</p>
    <table>
      <thead>
        <tr>
          <th v-for="column in columns" :key="column.key">{{ column.label }}</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="venue in venues" :key="venue.id">
          <td>{{ venue.name }}</td>
          <td>{{ venue.type }}</td>
          <td>{{ venue.location }}</td>
          <td>{{ venue.capacity }}</td>
          <td>{{ formatMoney(venue.basePrice) }}</td>
          <td>{{ venue.openTime }} - {{ venue.closeTime }}</td>
          <td>
            <router-link :to="`/venues/${venue.id}/calendar`">查看日历</router-link>
          </td>
        </tr>
      </tbody>
    </table>
    <p v-if="!venues.length && !error" class="muted">暂无场地数据（后端接口待实现）。</p>
  </section>
</template>
