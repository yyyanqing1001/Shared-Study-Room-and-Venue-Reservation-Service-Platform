<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  cancelReservationApi,
  createOrderApi,
  getMyReservationsApi,
  type ReservationVO
} from '@/api/reservation'
import { checkoutApi, generateTokenApi, type CheckinQrVO } from '@/api/checkin'
import { notifyError } from '@/api/request'
import { formatMoney, formatTime, reservationStatusText } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const reservations = ref<ReservationVO[]>([])
const qrVisible = ref(false)
const qr = ref<CheckinQrVO | null>(null)
const qrSeconds = ref(0)
let timer: number | undefined

async function load() {
  loading.value = true
  try {
    const list = await getMyReservationsApi()
    reservations.value = Array.isArray(list) ? list : []
  } catch (error) {
    reservations.value = []
    notifyError(error, '预约列表加载失败')
  } finally {
    loading.value = false
  }
}

async function pay(reservation: ReservationVO) {
  try {
    const order = await createOrderApi(reservation.id)
    router.push({ name: 'orderDetail', params: { orderNo: order.orderNo } })
  } catch (error) {
    notifyError(error, '订单创建失败')
  }
}

async function cancel(reservation: ReservationVO) {
  try {
    await ElMessageBox.confirm('取消后可能需要重新预约，确定取消该预约吗？', '取消预约', { type: 'warning' })
  } catch {
    return
  }
  try {
    await cancelReservationApi(reservation.id)
    ElMessage.success('已取消预约')
    await load()
  } catch (error) {
    notifyError(error, '取消失败')
  }
}

async function openQr(reservation: ReservationVO) {
  try {
    const result = await generateTokenApi(reservation.id)
    qr.value = result
    qrVisible.value = true
    startCountdown(result.expireTime)
  } catch (error) {
    notifyError(error, '生成签到码失败')
  }
}

function startCountdown(expireTime: string) {
  if (timer) window.clearInterval(timer)
  const deadline = new Date(expireTime).getTime()
  const tick = () => {
    qrSeconds.value = Math.max(0, Math.floor((deadline - Date.now()) / 1000))
    if (qrSeconds.value === 0 && timer) {
      window.clearInterval(timer)
      timer = undefined
    }
  }
  tick()
  timer = window.setInterval(tick, 1000)
}

async function checkout(reservation: ReservationVO) {
  try {
    const result = await checkoutApi({ reservationId: reservation.id })
    ElMessage.success(result.message || '签退成功')
    await load()
  } catch (error) {
    notifyError(error, '签退失败')
  }
}

function goReview(reservation: ReservationVO) {
  router.push({ name: 'reviews', query: { reservationId: String(reservation.id) } })
}

function goCheckinPage() {
  qrVisible.value = false
  router.push({ name: 'checkin' })
}

onMounted(load)
onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <div class="eyebrow">我的预约 · 全流程</div>
        <h2>我的预约</h2>
        <div class="sub">支付 → 生成签到码 → 现场签到 → 离场签退 → 评价</div>
      </div>
      <el-button :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <div class="metric-grid" style="margin-bottom: 20px">
      <div class="metric">
        <div class="label">待支付</div>
        <div class="value">{{ reservations.filter((r) => r.status === 'PENDING_PAY').length }}</div>
        <div class="hint">完成支付后即可生成签到码</div>
      </div>
      <div class="metric">
        <div class="label">可签到</div>
        <div class="value">{{ reservations.filter((r) => r.status === 'PAID').length }}</div>
        <div class="hint">开始前 30 分钟可入场核验</div>
      </div>
      <div class="metric">
        <div class="label">在场中</div>
        <div class="value">{{ reservations.filter((r) => r.status === 'CHECKED_IN').length }}</div>
        <div class="hint">离场请及时签退</div>
      </div>
      <div class="metric">
        <div class="label">已完成</div>
        <div class="value">{{ reservations.filter((r) => r.status === 'COMPLETED').length }}</div>
        <div class="hint">7 天内可提交评价</div>
      </div>
    </div>

    <el-card class="section-card" shadow="never">
      <el-table v-loading="loading" :data="reservations" style="width: 100%" empty-text="还没有预约，去场地列表挑一个吧">
        <el-table-column prop="venueName" label="场地" min-width="160" />
        <el-table-column label="日期" width="130">
          <template #default="{ row }">{{ row.reservationDate }}</template>
        </el-table-column>
        <el-table-column label="时段" min-width="150">
          <template #default="{ row }">
            {{ formatTime(row.startTime) }} - {{ formatTime(row.endTime) }}
          </template>
        </el-table-column>
        <el-table-column label="金额" width="110">
          <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="reservationStatusText(row.status).type" size="small" effect="light">
              {{ reservationStatusText(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reservationNo" label="预约号" min-width="150" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING_PAY'" type="primary" link @click="pay(row)">去支付</el-button>
            <el-button v-if="row.status === 'PAID'" type="primary" link @click="openQr(row)">签到码</el-button>
            <el-button v-if="row.status === 'CHECKED_IN'" type="primary" link @click="checkout(row)">签退</el-button>
            <el-button v-if="row.status === 'COMPLETED'" type="primary" link @click="goReview(row)">去评价</el-button>
            <el-button
              v-if="row.status === 'PENDING_PAY' || row.status === 'PAID'"
              type="danger"
              link
              @click="cancel(row)"
            >
              取消
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="qrVisible" title="一次性签到二维码" width="440px" @closed="qr = null">
      <div v-if="qr" class="qr-box">
        <img :src="qr.qrImage" alt="签到二维码" class="qr-img" />
        <div class="qr-info">
          <p><strong>{{ qr.venueName }}</strong></p>
          <p class="muted">{{ qr.reservationDate }} {{ formatTime(qr.startTime) }} - {{ formatTime(qr.endTime) }}</p>
          <p class="muted">预约号：{{ qr.reservationNo }}</p>
          <p class="muted">二维码内容：<span class="mono">{{ qr.qrContent }}</span></p>
          <el-tag :type="qrSeconds > 0 ? 'success' : 'danger'" size="small">
            {{ qrSeconds > 0 ? `剩余 ${qrSeconds} 秒失效` : '已失效，请重新生成' }}
          </el-tag>
          <p class="muted" style="margin-top: 10px">
            二维码里只有一次性随机码，不含预约 ID，扫一次即失效，转发给别人也用不了第二次。
          </p>
        </div>
      </div>
      <template #footer>
        <el-button @click="qrVisible = false">关闭</el-button>
        <el-button type="primary" @click="goCheckinPage">去签到页</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.qr-info {
  flex: 1;
  min-width: 200px;
  font-size: 14px;
  letter-spacing: -0.28px;
}
.qr-info p { margin: 0 0 8px; }
</style>
