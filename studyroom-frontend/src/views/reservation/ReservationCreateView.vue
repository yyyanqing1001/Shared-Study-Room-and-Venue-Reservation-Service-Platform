<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'
import { calculatePriceApi, getVenueApi, type Venue } from '@/api/venue'
import { createOrderApi, createReservationApi } from '@/api/reservation'
import { notifyError } from '@/api/request'
import { formatMoney, formatTime, toDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const venueId = ref(Number(route.query.venueId) || 0)
const date = ref(String(route.query.date || dayjs().format('YYYY-MM-DD')))
const start = ref(String(route.query.start || '09:00:00').slice(0, 5))
const end = ref(String(route.query.end || '10:00:00').slice(0, 5))

const venue = ref<Venue | null>(null)
const price = ref<number | null>(null)
const loading = ref(false)
const submitting = ref(false)

const durationMinutes = computed(() => {
  if (!start.value || !end.value) return 0
  const [sh, sm] = start.value.split(':').map(Number)
  const [eh, em] = end.value.split(':').map(Number)
  return (eh * 60 + em) - (sh * 60 + sm)
})

const durationHint = computed(() => {
  const minutes = durationMinutes.value
  if (minutes <= 0) return '结束时间必须晚于开始时间'
  if (minutes > 240) return '单次预约最长 4 小时，请缩短时段'
  return `${minutes} 分钟`
})

async function loadVenue() {
  if (!venueId.value) return
  try {
    venue.value = await getVenueApi(venueId.value)
    await calculate()
  } catch (error) {
    notifyError(error, '场地信息加载失败')
  }
}

async function calculate() {
  if (!venueId.value || durationMinutes.value <= 0) {
    price.value = null
    return
  }
  try {
    const amount = await calculatePriceApi(venueId.value, toDateTime(date.value, start.value), toDateTime(date.value, end.value))
    price.value = Number(amount ?? 0)
  } catch {
    // 计价接口未就绪时，用场地基础价估个预估价，仅做展示
    price.value = venue.value ? Number(venue.value.basePrice ?? 0) * (durationMinutes.value / 60) : null
  }
}

async function submit() {
  if (!venueId.value) {
    ElMessage.warning('请先选择场地')
    return
  }
  if (durationMinutes.value <= 0) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  if (durationMinutes.value > 240) {
    ElMessage.warning('单次预约不能超过 4 小时')
    return
  }
  submitting.value = true
  try {
    const reservation = await createReservationApi({
      venueId: venueId.value,
      reservationDate: date.value,
      startTime: start.value.length === 5 ? `${start.value}:00` : start.value,
      endTime: end.value.length === 5 ? `${end.value}:00` : end.value
    })
    const order = await createOrderApi(reservation.id)
    ElMessage.success('预约创建成功，请完成支付')
    router.push({ name: 'orderDetail', params: { orderNo: order.orderNo } })
  } catch (error) {
    notifyError(error, '预约失败')
  } finally {
    submitting.value = false
  }
}

onMounted(loadVenue)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <div class="eyebrow">确认时段 · 生成订单</div>
        <h2>新建预约</h2>
        <div class="sub">确认时段后创建预约单并生成订单</div>
      </div>
      <el-button @click="router.back()">返回</el-button>
    </div>

    <el-card class="section-card" shadow="never">
      <el-form label-width="96px" style="max-width: 620px">
        <el-form-item label="场地">
          <el-input v-model.number="venueId" type="number" style="width: 160px" @change="loadVenue" />
          <span class="muted" style="margin-left: 12px">
            {{ venue ? `${venue.name}（${venue.location}）` : '未选择场地' }}
          </span>
        </el-form-item>
        <el-form-item label="预约日期">
          <el-date-picker v-model="date" type="date" value-format="YYYY-MM-DD" :clearable="false" @change="calculate" />
        </el-form-item>
        <el-form-item label="开始时间">
          <el-time-select v-model="start" start="06:00" step="00:30" end="23:00" placeholder="开始时间" @change="calculate" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-time-select v-model="end" start="06:30" step="00:30" end="23:30" placeholder="结束时间" @change="calculate" />
        </el-form-item>
        <el-form-item label="时段时长">
          <span :style="{ color: durationMinutes > 240 || durationMinutes <= 0 ? '#dc2626' : '#111827' }">
            {{ durationHint }}
          </span>
        </el-form-item>
        <el-form-item label="预计费用">
          <span class="price">{{ price === null ? '待计算' : formatMoney(price) }}</span>
          <span class="muted" style="margin-left: 10px">最终金额以订单为准</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">创建预约并生成订单</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="section-card" shadow="never">
      <template #header>预约须知</template>
      <ul class="notes">
        <li>同一场地同一时段只允许一个预约，提交时后端会做冲突检测。</li>
        <li>支付完成后可在「我的预约」生成一次性签到二维码，到场扫码签到。</li>
        <li>签到最早可提前 30 分钟，离场请在「我的预约」点签退。</li>
        <li>预约结束后未签到会被记为爽约，未签退会记录超时违规，可在「违规与申诉」提交申诉。</li>
      </ul>
    </el-card>
  </div>
</template>

<style scoped>
.price {
  font-size: 24px;
  font-weight: 600;
  letter-spacing: -0.72px;
  color: var(--ink);
  font-variant-numeric: tabular-nums;
}
.notes {
  margin: 0;
  padding-left: 18px;
  color: var(--ink-2);
  font-size: 14px;
  letter-spacing: -0.28px;
  line-height: 1.8;
}
.notes li::marker { color: var(--steel); }
</style>
