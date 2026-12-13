<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getVenuesApi, toVenueArray, type Venue } from '@/api/venue'
import { notifyError } from '@/api/request'
import { formatMoney, formatTime } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const venues = ref<Venue[]>([])
const filter = reactive({
  keyword: '',
  type: '',
  minCapacity: undefined as number | undefined
})
const pageNum = ref(1)
const pageSize = 6

const typeOptions = [
  { label: '全部类型', value: '' },
  { label: '自习室', value: 'STUDY_ROOM' },
  { label: '会议室', value: 'MEETING_ROOM' },
  { label: '研讨室', value: 'SEMINAR_ROOM' }
]

const typeText = (type: string) => typeOptions.find((item) => item.value === type)?.label || type || '-'

const filtered = computed(() =>
  venues.value.filter((venue) => {
    const keyword = filter.keyword.trim()
    if (keyword && !`${venue.name}${venue.location}${venue.description}`.includes(keyword)) return false
    if (filter.type && venue.type !== filter.type) return false
    if (filter.minCapacity && (venue.capacity ?? 0) < filter.minCapacity) return false
    return true
  })
)

const paged = computed(() => {
  const start = (pageNum.value - 1) * pageSize
  return filtered.value.slice(start, start + pageSize)
})

async function loadVenues() {
  loading.value = true
  try {
    const payload = await getVenuesApi({ pageNum: 1, pageSize: 100 })
    venues.value = toVenueArray(payload)
  } catch (error) {
    venues.value = []
    notifyError(error, '场地列表加载失败')
  } finally {
    loading.value = false
  }
}

function goCalendar(venue: Venue) {
  router.push({ name: 'venueCalendar', params: { id: venue.id } })
}

onMounted(loadVenues)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>场地预约</h2>
        <div class="sub">按类型、人数筛选场地，进入日历挑选空闲时段</div>
      </div>
      <el-button :loading="loading" @click="loadVenues">
        <el-icon><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <el-card class="section-card" shadow="never">
      <el-form :inline="true" style="margin-bottom: -12px">
        <el-form-item label="关键词">
          <el-input v-model="filter.keyword" placeholder="场地名称 / 位置" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="filter.type" style="width: 150px">
            <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="至少容纳">
          <el-input-number v-model="filter.minCapacity" :min="1" :max="500" controls-position="right" style="width: 130px" />
        </el-form-item>
      </el-form>
    </el-card>

    <div v-loading="loading" class="venue-grid">
      <el-card v-for="venue in paged" :key="venue.id" class="venue-card" shadow="hover">
        <div class="venue-top">
          <div>
            <div class="venue-name">{{ venue.name }}</div>
            <div class="muted">{{ venue.location || '位置待补充' }}</div>
          </div>
          <el-tag size="small" effect="plain">{{ typeText(venue.type) }}</el-tag>
        </div>
        <div class="venue-meta">
          <span><el-icon><User /></el-icon> 容纳 {{ venue.capacity ?? '-' }} 人</span>
          <span><el-icon><Clock /></el-icon> {{ formatTime(venue.openTime) }} - {{ formatTime(venue.closeTime) }}</span>
          <span><el-icon><Money /></el-icon> {{ formatMoney(venue.basePrice) }}/小时</span>
        </div>
        <p class="venue-desc">{{ venue.description || '暂无描述' }}</p>
        <div class="venue-foot">
          <el-tag v-if="venue.status === 1" type="success" size="small">开放中</el-tag>
          <el-tag v-else type="info" size="small">暂停开放</el-tag>
          <el-button type="primary" size="small" @click="goCalendar(venue)">查看空闲时段</el-button>
        </div>
      </el-card>
    </div>

    <el-empty v-if="!loading && !filtered.length" description="没有匹配的场地" />

    <div class="pager">
      <el-pagination
        v-model:current-page="pageNum"
        :page-size="pageSize"
        :total="filtered.length"
        layout="prev, pager, next, total"
        background
      />
    </div>
  </div>
</template>

<style scoped>
.venue-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 14px;
}

.venue-card { border-radius: 12px; }
.venue-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 8px; }
.venue-name { font-size: 15px; font-weight: 600; margin-bottom: 4px; }
.venue-meta { display: flex; flex-direction: column; gap: 6px; margin: 12px 0; font-size: 13px; color: #4b5563; }
.venue-meta span { display: inline-flex; align-items: center; gap: 6px; }
.venue-desc { font-size: 13px; color: #6b7280; min-height: 38px; margin: 0 0 12px; }
.venue-foot { display: flex; justify-content: space-between; align-items: center; }
.pager { display: flex; justify-content: flex-end; margin-top: 16px; }
</style>
