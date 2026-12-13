<script setup lang="ts">
import { onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  checkinApi,
  checkoutApi,
  generateTokenApi,
  myCheckinRecordsApi,
  type CheckinQrVO,
  type CheckinVO
} from '@/api/checkin'
import { notifyError } from '@/api/request'
import { durationText, formatDateTime, formatTime } from '@/utils/format'

const route = useRoute()

const manualToken = ref('')
const checkinLoading = ref(false)
const lastResult = ref<CheckinVO | null>(null)

const generateForm = reactive({ reservationId: undefined as number | undefined })
const qr = ref<CheckinQrVO | null>(null)
const qrLoading = ref(false)
const qrSeconds = ref(0)

const checkoutTarget = reactive({ reservationId: undefined as number | undefined })
const checkoutLoading = ref(false)

const records = ref<CheckinVO[]>([])
const recordsLoading = ref(false)

const scanning = ref(false)
const scanSupported = typeof window !== 'undefined' && 'BarcodeDetector' in window
const videoRef = ref<HTMLVideoElement | null>(null)
let stream: MediaStream | null = null
let scanTimer: number | undefined
let qrTimer: number | undefined

async function loadRecords() {
  recordsLoading.value = true
  try {
    const list = await myCheckinRecordsApi()
    records.value = Array.isArray(list) ? list : []
  } catch (error) {
    records.value = []
    notifyError(error, '签到记录加载失败')
  } finally {
    recordsLoading.value = false
  }
}

async function doCheckin(token: string, source: 'QR' | 'MANUAL') {
  if (!token) {
    ElMessage.warning('请先扫码或输入签到码')
    return
  }
  checkinLoading.value = true
  try {
    const result = await checkinApi({ token, source })
    lastResult.value = result
    ElMessage.success(result.message || '签到成功')
    manualToken.value = ''
    await stopScan()
    await loadRecords()
  } catch (error) {
    notifyError(error, '签到失败')
  } finally {
    checkinLoading.value = false
  }
}

async function generate() {
  if (!generateForm.reservationId) {
    ElMessage.warning('请输入预约 ID')
    return
  }
  qrLoading.value = true
  try {
    const result = await generateTokenApi(generateForm.reservationId)
    qr.value = result
    startQrCountdown(result.expireTime)
  } catch (error) {
    qr.value = null
    notifyError(error, '生成签到码失败')
  } finally {
    qrLoading.value = false
  }
}

function startQrCountdown(expireTime: string) {
  if (qrTimer) window.clearInterval(qrTimer)
  const deadline = new Date(expireTime).getTime()
  const tick = () => {
    qrSeconds.value = Math.max(0, Math.floor((deadline - Date.now()) / 1000))
    if (qrSeconds.value === 0 && qrTimer) {
      window.clearInterval(qrTimer)
      qrTimer = undefined
    }
  }
  tick()
  qrTimer = window.setInterval(tick, 1000)
}

async function doCheckout() {
  if (!checkoutTarget.reservationId) {
    ElMessage.warning('请输入要签退的预约 ID')
    return
  }
  checkoutLoading.value = true
  try {
    const result = await checkoutApi({ reservationId: checkoutTarget.reservationId })
    ElMessage.success(result.message || '签退成功')
    await loadRecords()
  } catch (error) {
    notifyError(error, '签退失败')
  } finally {
    checkoutLoading.value = false
  }
}

/** 摄像头扫码：优先用浏览器原生 BarcodeDetector，不支持时提示改用手输码 */
async function startScan() {
  if (!scanSupported) {
    ElMessage.warning('当前浏览器不支持摄像头识码，请手动输入或粘贴签到码')
    return
  }
  try {
    stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } })
    scanning.value = true
    if (videoRef.value) {
      videoRef.value.srcObject = stream
      await videoRef.value.play()
    }
    const Detector = (window as unknown as {
      BarcodeDetector: new (options: { formats: string[] }) => {
        detect: (source: CanvasImageSource) => Promise<{ rawValue: string }[]>
      }
    }).BarcodeDetector
    const detector = new Detector({ formats: ['qr_code'] })
    scanTimer = window.setInterval(async () => {
      if (!videoRef.value) return
      try {
        const codes = await detector.detect(videoRef.value)
        if (codes.length && codes[0].rawValue) {
          const token = codes[0].rawValue.trim()
          await stopScan()
          manualToken.value = token
          await doCheckin(token, 'QR')
        }
      } catch {
        /* 单帧识别失败忽略，等下一帧 */
      }
    }, 500)
  } catch (error) {
    scanning.value = false
    notifyError(error, '摄像头打开失败，请允许摄像头权限或改用手输码')
  }
}

async function stopScan() {
  if (scanTimer) {
    window.clearInterval(scanTimer)
    scanTimer = undefined
  }
  scanning.value = false
  if (stream) {
    stream.getTracks().forEach((track) => track.stop())
    stream = null
  }
  if (videoRef.value) {
    videoRef.value.srcObject = null
  }
}

onMounted(async () => {
  await loadRecords()
  const id = route.query.reservationId
  if (typeof id === 'string' && Number(id) > 0) {
    generateForm.reservationId = Number(id)
    await generate()
  }
})

onUnmounted(() => {
  void stopScan()
  if (qrTimer) window.clearInterval(qrTimer)
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <div class="eyebrow">到场核验 · 一次性凭证</div>
        <h2>扫码签到</h2>
        <div class="sub">一次性二维码 → 到场签到 → 离场签退，重复扫码会被后端拦截</div>
      </div>
      <el-button :loading="recordsLoading" @click="loadRecords">
        <el-icon><Refresh /></el-icon>刷新记录
      </el-button>
    </div>

    <!-- 流程条 -->
    <div class="flow-band">
      <div class="flow-step">
        <span class="flow-num">01</span>
        <div>
          <div class="flow-title">生成签到码</div>
          <div class="flow-desc">已支付的预约可生成一次性二维码，默认 10 分钟失效</div>
        </div>
      </div>
      <div class="flow-step">
        <span class="flow-num">02</span>
        <div>
          <div class="flow-title">到场扫码</div>
          <div class="flow-desc">开始前 30 分钟起可核验，凭证用后即废</div>
        </div>
      </div>
      <div class="flow-step">
        <span class="flow-num">03</span>
        <div>
          <div class="flow-title">离场签退</div>
          <div class="flow-desc">回填在场时长；超时未签退自动签退并记违规</div>
        </div>
      </div>
    </div>

    <div class="two-col">
      <el-card class="section-card" shadow="never">
        <template #header>到场签到</template>

        <div v-if="scanning" class="scan-box">
          <video ref="videoRef" class="scan-video" muted playsinline />
          <el-button type="danger" plain style="margin-top: 10px" @click="stopScan">停止扫码</el-button>
        </div>
        <div v-else class="scan-entry">
          <el-button type="primary" :disabled="!scanSupported" @click="startScan">
            <el-icon><Camera /></el-icon>打开摄像头扫码
          </el-button>
          <span class="muted">
            {{ scanSupported ? '对准预约二维码即可自动识别' : '当前浏览器不支持摄像头识码，请使用下方手动输入' }}
          </span>
        </div>

        <el-divider>或手动输入签到码</el-divider>

        <div class="inline-form">
          <el-input v-model="manualToken" placeholder="粘贴/输入二维码中的一次性签到码" clearable />
          <el-button type="primary" :loading="checkinLoading" @click="doCheckin(manualToken, 'MANUAL')">
            签到
          </el-button>
        </div>

        <el-alert
          v-if="lastResult"
          :type="lastResult.success ? 'success' : 'error'"
          :closable="false"
          show-icon
          style="margin-top: 14px"
        >
          <template #title>{{ lastResult.message }}</template>
          <div class="muted">
            {{ lastResult.venueName }} · {{ lastResult.reservationDate }}
            {{ formatTime(lastResult.startTime) }} - {{ formatTime(lastResult.endTime) }}
            <span v-if="lastResult.checkinTime"> · 签到时间 {{ formatDateTime(lastResult.checkinTime) }}</span>
          </div>
        </el-alert>
      </el-card>

      <el-card class="section-card" shadow="never">
        <template #header>生成签到码</template>
        <div class="inline-form">
          <el-input-number v-model="generateForm.reservationId" :min="1" controls-position="right" placeholder="预约 ID" />
          <el-button type="primary" :loading="qrLoading" @click="generate">生成二维码</el-button>
        </div>
        <p class="muted" style="margin-top: 8px">
          只有「已支付」的预约可以生成，二维码内容是一次性随机码，不暴露预约 ID。
        </p>

        <div v-if="qr" class="qr-box" style="margin-top: 12px">
          <img :src="qr.qrImage" alt="签到二维码" class="qr-img" />
          <div class="qr-info">
            <p><strong>{{ qr.venueName }}</strong></p>
            <p class="muted">{{ qr.reservationDate }} {{ formatTime(qr.startTime) }} - {{ formatTime(qr.endTime) }}</p>
            <p class="muted mono">码：{{ qr.qrContent }}</p>
            <el-tag :type="qrSeconds > 0 ? 'success' : 'danger'" size="small">
              {{ qrSeconds > 0 ? `剩余 ${qrSeconds} 秒失效` : '已过期' }}
            </el-tag>
          </div>
        </div>

        <el-divider>离场签退</el-divider>
        <div class="inline-form">
          <el-input-number v-model="checkoutTarget.reservationId" :min="1" controls-position="right" placeholder="预约 ID" />
          <el-button type="primary" plain :loading="checkoutLoading" @click="doCheckout">签退</el-button>
        </div>
        <p class="muted" style="margin-top: 8px">超过预约结束时间仍未签退，系统会自动签退并记录超时违规。</p>
      </el-card>
    </div>

    <el-card class="section-card" shadow="never">
      <template #header>我的签到记录</template>
      <el-table v-loading="recordsLoading" :data="records" empty-text="还没有签到记录">
        <el-table-column prop="venueName" label="场地" min-width="150" />
        <el-table-column label="预约时间" min-width="200">
          <template #default="{ row }">
            {{ row.reservationDate }} {{ formatTime(row.startTime) }} - {{ formatTime(row.endTime) }}
          </template>
        </el-table-column>
        <el-table-column label="签到时间" min-width="160">
          <template #default="{ row }">{{ formatDateTime(row.checkinTime) }}</template>
        </el-table-column>
        <el-table-column label="签退时间" min-width="160">
          <template #default="{ row }">{{ row.checkoutTime ? formatDateTime(row.checkoutTime) : '未签退' }}</template>
        </el-table-column>
        <el-table-column label="在场时长" width="130">
          <template #default="{ row }">{{ row.stayMinutes ? durationText(row.stayMinutes) : '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.checkoutTime ? 'info' : 'success'" size="small">
              {{ row.checkoutTime ? '已签退' : '在场中' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
.flow-band {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 1px;
  background: var(--divider);
  border: 1px solid var(--divider);
  margin-bottom: var(--s-xl);
}
.flow-step {
  background: var(--canvas-soft);
  padding: var(--s-md) var(--s-xl);
  display: flex;
  gap: var(--s-sm);
  align-items: flex-start;
}
.flow-num {
  font-size: 12px;
  font-weight: 600;
  color: var(--steel);
  letter-spacing: 0;
  padding-top: 2px;
}
.flow-title {
  font-size: 16px;
  font-weight: 600;
  letter-spacing: -0.32px;
  color: var(--ink);
}
.flow-desc {
  font-size: 12px;
  color: var(--ink-2);
  letter-spacing: -0.24px;
  line-height: 1.5;
  margin-top: 2px;
}

.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: var(--s-md); }
@media (max-width: 1100px) {
  .two-col { grid-template-columns: 1fr; }
  .flow-band { grid-template-columns: 1fr; }
}
.inline-form { display: flex; gap: var(--s-sm); align-items: center; flex-wrap: wrap; }
.scan-box { display: flex; flex-direction: column; align-items: flex-start; gap: var(--s-sm); }
.scan-video {
  width: 100%;
  max-width: 320px;
  height: 220px;
  background: var(--media-black);
  border-radius: 0;
  object-fit: cover;
}
.scan-entry { display: flex; align-items: center; gap: var(--s-md); flex-wrap: wrap; }
.qr-info { flex: 1; min-width: 180px; font-size: 14px; letter-spacing: -0.28px; }
.qr-info p { margin: 0 0 8px; }
</style>
