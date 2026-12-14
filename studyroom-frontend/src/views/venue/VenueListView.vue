<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getVenuesApi, isVenueOpen, toVenueArray, type Venue } from '@/api/venue'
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

/** 瓦片上的大号字标：取场地名首字 */
const wordmark = (venue: Venue) => (venue.name || '场').trim().slice(0, 1)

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
        <div class="eyebrow">可用于预约 {{ filtered.length }} 个场地</div>
        <h2>场地预约</h2>
        <div class="sub">按类型与人数筛选，进入日历挑选连续的可用时段</div>
      </div>
      <el-button @click="loadVenues" :loading="loading">刷新列表</el-button>
    </div>

    <!-- 筛选条 -->
    <div class="filter-bar">
      <div class="filter-item">
        <span class="filter-label">关键词</span>
        <el-input v-model="filter.keyword" placeholder="场地名称 / 位置" clearable />
      </div>
      <div class="filter-item">
        <span class="filter-label">类型</span>
        <el-select v-model="filter.type">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="filter-label">至少容纳</span>
        <el-input-number v-model="filter.minCapacity" :min="1" :max="500" controls-position="right" />
      </div>
      <div class="filter-tail">
        <span class="muted">已选 {{ filter.type ? typeText(filter.type) : '全部类型' }}</span>
      </div>
    </div>

    <!-- 瓦片网格 -->
    <div v-loading="loading" class="venue-grid">
      <article v-for="venue in paged" :key="venue.id" class="venue-tile">
        <div class="tile-stage">
          <div class="tile-mark">{{ wordmark(venue) }}</div>
          <div class="tile-badge">{{ isVenueOpen(venue.status) ? '开放中' : '暂停开放' }}</div>
        </div>

        <div class="tile-body">
          <div class="tile-eyebrow">{{ typeText(venue.type) }}</div>
          <h3 class="tile-name">{{ venue.name }}</h3>
          <p class="tile-desc">{{ venue.description || '暂无描述' }}</p>

          <div class="tile-specs">
            <div class="tile-spec">
              <span class="tile-spec-val">{{ venue.capacity ?? '-' }}</span>
              <span class="tile-spec-cap">容纳人数</span>
            </div>
            <div class="tile-spec">
              <span class="tile-spec-val">{{ formatMoney(venue.basePrice) }}</span>
              <span class="tile-spec-cap">每小时</span>
            </div>
            <div class="tile-spec">
              <span class="tile-spec-val">{{ formatTime(venue.openTime) }}–{{ formatTime(venue.closeTime) }}</span>
              <span class="tile-spec-cap">开放时段</span>
            </div>
          </div>

          <div class="tile-actions">
            <el-button type="primary" @click="goCalendar(venue)">查看空闲时段</el-button>
            <button class="text-link" type="button" @click="goCalendar(venue)">
              {{ venue.location || '位置待补充' }} ›
            </button>
          </div>
        </div>
      </article>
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
/* 筛选条：软灰面板，方角 */
.filter-bar {
  display: flex;
  align-items: flex-end;
  gap: var(--s-md);
  flex-wrap: wrap;
  padding: var(--s-md) var(--s-xl);
  background: var(--canvas-soft);
  border: 1px solid var(--hairline);
  margin-bottom: var(--s-xxl);
}
.filter-item { display: flex; flex-direction: column; gap: 6px; min-width: 180px; }
.filter-item :deep(.el-select),
.filter-item :deep(.el-input-number) { width: 100%; }
.filter-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-3);
  letter-spacing: -0.24px;
}
.filter-tail { margin-left: auto; padding-bottom: 10px; }

/* 瓦片：方角、1px 细线、无阴影 */
.venue-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: var(--s-md);
}
.venue-tile {
  background: var(--canvas);
  border: 1px solid var(--divider);
  display: flex;
  flex-direction: column;
  transition: border-color 0.15s;
}
.venue-tile:hover { border-color: var(--card-border); }

/* 渲染区：浅灰底 + 大字标 */
.tile-stage {
  position: relative;
  background: var(--fog);
  aspect-ratio: 16 / 9;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}
.tile-mark {
  font-size: 96px;
  font-weight: 600;
  line-height: 1;
  letter-spacing: -0.05em;
  color: #dcdcdc;
  user-select: none;
}
.tile-badge {
  position: absolute;
  top: var(--s-md);
  left: var(--s-md);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: -0.24px;
  color: var(--dji-tier);
  background: #fff;
  padding: 3px 8px;
}

.tile-body { padding: var(--s-xl); display: flex; flex-direction: column; flex: 1 0 auto; }
.tile-eyebrow {
  font-size: 12px;
  font-weight: 600;
  color: var(--dji-tier);
  letter-spacing: -0.24px;
}
.tile-name {
  font-size: 24px;
  font-weight: 400;
  line-height: 1.17;
  letter-spacing: -0.72px;
  color: var(--ink);
  margin: 6px 0 var(--s-xs);
}
.tile-desc {
  font-size: 14px;
  line-height: 1.43;
  letter-spacing: -0.28px;
  color: var(--ink-2);
  margin: 0 0 var(--s-lg);
  min-height: 40px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.tile-specs {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  border-top: 1px solid var(--hairline);
  padding-top: var(--s-md);
  margin-top: auto;
}
.tile-spec { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.tile-spec-val {
  font-size: 16px;
  font-weight: 600;
  color: var(--ink);
  letter-spacing: -0.32px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.tile-spec-cap {
  font-size: 12px;
  color: var(--steel);
  letter-spacing: -0.24px;
}

.tile-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--s-sm);
  margin-top: var(--s-lg);
}
.text-link {
  background: none;
  border: 0;
  padding: 0;
  font-family: inherit;
  font-size: 14px;
  letter-spacing: -0.28px;
  color: var(--dji-link);
  cursor: pointer;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.text-link:hover { color: var(--dji-store-blue); }

.pager { display: flex; justify-content: flex-end; margin-top: var(--s-xl); }

@media (max-width: 640px) {
  .venue-grid { grid-template-columns: 1fr; }
  .tile-mark { font-size: 72px; }
  .tile-actions { flex-direction: column; align-items: stretch; }
}
</style>
