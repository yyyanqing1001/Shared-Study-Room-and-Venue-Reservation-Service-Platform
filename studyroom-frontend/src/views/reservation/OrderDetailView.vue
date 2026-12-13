<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getOrderApi, payOrderApi, type OrderVO } from '@/api/reservation'
import { formatDateTime, formatMoney } from '@/utils/format'

const route = useRoute()
const orderNo = String(route.params.orderNo)
const order = ref<OrderVO | null>(null)
const error = ref('')

async function loadOrder() {
  error.value = ''
  try {
    order.value = await getOrderApi(orderNo)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '订单加载失败'
  }
}

async function pay() {
  try {
    await payOrderApi({ orderNo, payMethod: 'WECHAT' })
    await loadOrder()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '支付失败'
  }
}

onMounted(loadOrder)
</script>

<template>
  <section class="card">
    <h2>订单详情</h2>
    <p class="error">{{ error }}</p>
    <template v-if="order">
      <p>订单号：<span class="tag">{{ order.orderNo }}</span></p>
      <p>场地：{{ order.venueName }}</p>
      <p>预约日期：{{ order.reservationDate }} {{ order.startTime }} - {{ order.endTime }}</p>
      <p>金额：{{ formatMoney(order.amount) }}</p>
      <p>状态：{{ order.status }}</p>
      <p class="muted">创建时间：{{ formatDateTime(order.createTime) }}</p>
      <button v-if="order.status === 'PENDING_PAY'" @click="pay">立即支付</button>
    </template>
    <p v-else class="muted">暂无订单数据（后端接口待实现）。</p>
  </section>
</template>
