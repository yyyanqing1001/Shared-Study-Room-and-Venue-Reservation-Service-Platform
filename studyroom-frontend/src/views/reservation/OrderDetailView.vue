<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrderApi, payOrderApi, refundOrderApi, type OrderVO } from '@/api/reservation'
import { notifyError } from '@/api/request'
import { formatDateTime, formatMoney, formatTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const orderNo = String(route.params.orderNo)
const order = ref<OrderVO | null>(null)
const loading = ref(false)
const paying = ref(false)

const statusText = computed(() => {
  switch (order.value?.status) {
    case 'PENDING_PAY':
      return { text: '待支付', type: 'warning' as const }
    case 'PAID':
      return { text: '已支付', type: 'success' as const }
    case 'REFUNDING':
      return { text: '退款中', type: 'warning' as const }
    case 'REFUNDED':
      return { text: '已退款', type: 'info' as const }
    case 'CLOSED':
      return { text: '已关闭', type: 'info' as const }
    default:
      return { text: order.value?.status || '-', type: 'info' as const }
  }
})

async function load() {
  loading.value = true
  try {
    order.value = await getOrderApi(orderNo)
  } catch (error) {
    notifyError(error, '订单加载失败')
  } finally {
    loading.value = false
  }
}

async function pay() {
  if (!order.value) return
  paying.value = true
  try {
    await payOrderApi({ orderNo, payMethod: 'MOCK' })
    ElMessage.success('模拟支付成功，可到「我的预约」生成签到码')
    await load()
  } catch (error) {
    notifyError(error, '支付失败')
  } finally {
    paying.value = false
  }
}

async function refund() {
  if (!order.value) return
  try {
    const { value } = await ElMessageBox.prompt('请填写退款原因', '申请退款', {
      inputPlaceholder: '例如：临时有事无法到场'
    })
    await refundOrderApi(order.value.id, value || '用户申请退款')
    ElMessage.success('退款申请已提交')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      notifyError(error, '退款申请失败')
    }
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <div class="eyebrow">支付凭证 · 签到入口</div>
        <h2>订单详情</h2>
        <div class="sub">订单号 {{ orderNo }}</div>
      </div>
      <el-button @click="router.push({ name: 'myReservations' })">我的预约</el-button>
    </div>

    <el-card v-loading="loading" class="section-card" shadow="never">
      <template v-if="order">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="订单号">{{ order.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusText.type" size="small">{{ statusText.text }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="场地">{{ order.venueName }}</el-descriptions-item>
          <el-descriptions-item label="日期">{{ order.reservationDate }}</el-descriptions-item>
          <el-descriptions-item label="时段">
            {{ formatTime(order.startTime) }} - {{ formatTime(order.endTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="金额">
            <span class="amount">{{ formatMoney(order.amount) }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间" :span="2">{{ formatDateTime(order.createTime) }}</el-descriptions-item>
        </el-descriptions>

        <div class="actions">
          <el-button v-if="order.status === 'PENDING_PAY'" type="primary" :loading="paying" @click="pay">
            模拟支付
          </el-button>
          <el-button v-if="order.status === 'PAID'" type="warning" plain @click="refund">申请退款</el-button>
          <el-button v-if="order.status === 'PAID'" type="primary" plain @click="router.push({ name: 'myReservations' })">
            去生成签到码
          </el-button>
        </div>
        <p class="muted">支付为课程演示用的模拟支付，不对接真实支付渠道。</p>
      </template>
      <el-empty v-else-if="!loading" description="订单不存在或无权查看" />
    </el-card>
  </div>
</template>

<style scoped>
.amount {
  font-size: 26px;
  font-weight: 600;
  letter-spacing: -0.72px;
  color: var(--ink);
  font-variant-numeric: tabular-nums;
}
.actions {
  margin: var(--s-lg) 0 var(--s-sm);
  display: flex;
  gap: var(--s-xs);
  flex-wrap: wrap;
}
</style>
