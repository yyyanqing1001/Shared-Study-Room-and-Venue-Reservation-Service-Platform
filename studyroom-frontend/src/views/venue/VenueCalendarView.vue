<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'
import { getCalendarApi, getVenueApi, type TimeSlot, type Venue } from '@/api/venue'
import { listReviewsApi, reviewSummaryApi, type ReviewSummary, type ReviewVO } from '@/api/review'
import { notifyError } from '@/api/request'
import { formatMoney, formatTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const venueId = computed(() => Number(route.params.id))

const venue = ref<Venue | null>(null)
const date = ref(dayjs().format('YYYY-MM-DD'))
const slots = ref<TimeSlot[]>([])
const loading = ref(false)

const startIndex = ref<number | null>(null)
const endIndex = ref<number | null>(null)

const summary = ref<ReviewSummary | null>(null)
const reviews = ref<ReviewVO[]>([])

/** 只允许连续、且都可用的时段 */
const selectedSlots = computed(() => {
  if (startIndex.value === null || endIndex.value === null) return []
  return slots.value.slice(startIndex.value, endIndex.value + 1)
})

const selectedRange = computed(() => {
  const picked = selectedSlots.value
  if (!picked.length) return null
  return {
    start: picked[0].startTime,
    end: picked[picked.length - 1].endTime,
    price: picked.reduce((sum, slot) => sum + Number(slot.price ?? 0), 0)
  }
})

async function loadVenue() {
  try {
    venue.value = await getVenueApi(venueId.value)
  } catch (error) {
    notifyError(error, '场地信息加载失败')
  }
}

async function loadCalendar() {
  loading.value = true
  startIndex.value = null
  endIndex.value = null
  try {
    const result = await getCalendarApi(venueId.value, date.value)
    slots.value = result?.slots || []
  } catch (error) {
    slots.value = []
    notifyError(error, '日历加载失败')
  } finally {
    loading.value = false
  }
}

async function loadReviews() {
  try {
    summary.value = await reviewSummaryApi(venueId.value)
    const page = await listReviewsApi(venueId.value, undefined, 1, 5)
    reviews.value = page.list || []
  } catch {
    summary.value = null
    reviews.value = []
  }
}

function pick(index: number) {
  const slot = slots.value[index]
  if (!slot?.available) {
    ElMessage.warning('该时段已被预约，换一个吧')
    return
  }
  if (startIndex.value === null || endIndex.value === null) {
    startIndex.value = index
    endIndex.value = index
    return
  }
  if (index < startIndex.value) {
    startIndex.value = index
    endIndex.value = index
    return
  }
  // 往后扩展：中间不能有不可用时段
  const between = slots.value.slice(startIndex.value, index + 1)
  if (between.some((item) => !item.available)) {
    ElMessage.warning('所选区间包含已被预约的时段，已重新选择')
    startIndex.value = index
    endIndex.value = index
    return
  }
  endIndex.value = index
}

const isSelected = (index: number) => {
  if (startIndex.value === null || endIndex.value === null) return false
  return index >= startIndex.value && index <= endIndex.value
}

function goReserve() {
  if (!selectedRange.value) {
    ElMessage.warning('请先选择连续的空闲时段')
    return
  }
  router.push({
    name: 'reservationCreate',
    query: {
      venueId: String(venueId.value),
      date: date.value,
      start: selectedRange.value.start,
      end: selectedRange.value.end
    }
  })
}

watch(date, loadCalendar)
onMounted(async () => {
  await Promise.all([loadVenue(), loadCalendar(), loadReviews()])
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <div class="eyebrow">{{ venue?.location || '场地' }} · {{ venue?.capacity ?? '-' }} 人</div>
        <h2>{{ venue?.name || '场地日历' }}</h2>
        <div class="sub">
          开放 {{ formatTime(venue?.openTime) }} - {{ formatTime(venue?.closeTime) }} · 点起始时段再点结束时段即可选连续档期
        </div>
      </div>
      <el-button @click="router.back()">返回列表</el-button>
    </div>

    <el-card class="section-card" shadow="never">
      <div class="date-bar">
        <el-date-picker
          v-model="date"
          type="date"
          value-format="YYYY-MM-DD"
          :clearable="false"
          placeholder="选择日期"
          style="width: 180px"
        />
        <el-button :loading="loading" @click="loadCalendar">查询空闲时段</el-button>
        <span class="muted">点击起始时段，再点结束时段即可选出一段连续时间</span>
      </div>
    </el-card>

    <el-card v-loading="loading" class="section-card" shadow="never">
      <template #header>
        <div class="card-head">
          <span>{{ date }} 可预约时段</span>
          <span v-if="selectedRange" class="tag-soft">
            已选 {{ selectedRange.start }} - {{ selectedRange.end }}，预计 {{ formatMoney(selectedRange.price) }}
          </span>
        </div>
      </template>

      <div v-if="slots.length" class="slot-grid">
        <div
          v-for="(slot, index) in slots"
          :key="slot.startTime"
          class="slot"
          :class="{ disabled: !slot.available, selected: isSelected(index) }"
          @click="pick(index)"
        >
          <div class="slot-time">{{ formatTime(slot.startTime) }} - {{ formatTime(slot.endTime) }}</div>
          <div class="slot-meta">
            <template v-if="slot.available">{{ formatMoney(slot.price) }}</template>
            <template v-else>已被预约</template>
          </div>
        </div>
      </div>
      <el-empty v-else description="当天暂无排期，试试换个日期" />

      <div class="slot-foot">
        <el-button type="primary" :disabled="!selectedRange" @click="goReserve">去预约该时段</el-button>
      </div>
    </el-card>

    <el-card class="section-card" shadow="never">
      <template #header>
        <div class="card-head">
          <span>场地评价</span>
          <span v-if="summary" class="muted">
            {{ summary.reviewCount }} 条评价 · 平均 {{ summary.averageRating }} 分
          </span>
        </div>
      </template>
      <div v-if="reviews.length" class="review-list">
        <div v-for="review in reviews" :key="review.id" class="review-item">
          <div class="review-head">
            <strong>{{ review.displayName || review.username || '匿名同学' }}</strong>
            <el-rate :model-value="review.rating" disabled size="small" />
            <span class="muted">{{ review.createTime?.replace('T', ' ').slice(0, 16) }}</span>
          </div>
          <p class="review-content">{{ review.content || '（无文字评价）' }}</p>
          <p v-if="review.reply" class="review-reply">运营回复：{{ review.reply }}</p>
        </div>
      </div>
      <el-empty v-else description="还没有人评价这个场地" :image-size="70" />
    </el-card>
  </div>
</template>

<style scoped>
.date-bar {
  display: flex;
  align-items: center;
  gap: var(--s-sm);
  flex-wrap: wrap;
}
.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--s-sm);
}
.slot-foot {
  margin-top: var(--s-xl);
  padding-top: var(--s-lg);
  border-top: 1px solid var(--hairline);
  display: flex;
  justify-content: flex-end;
}
.review-list { display: flex; flex-direction: column; }
.review-item {
  border-bottom: 1px solid var(--hairline);
  padding: var(--s-md) 0;
}
.review-item:last-child { border-bottom: 0; padding-bottom: 0; }
.review-head { display: flex; align-items: center; gap: var(--s-sm); }
.review-content {
  margin: 6px 0 0;
  font-size: 14px;
  line-height: 1.5;
  letter-spacing: -0.28px;
  color: var(--ink);
}
.review-reply {
  margin: var(--s-xs) 0 0;
  font-size: 12px;
  color: var(--ink-2);
  background: var(--canvas-soft);
  padding: var(--s-xs) var(--s-sm);
  border-left: 2px solid var(--dji-primary);
  letter-spacing: -0.24px;
}
</style>
