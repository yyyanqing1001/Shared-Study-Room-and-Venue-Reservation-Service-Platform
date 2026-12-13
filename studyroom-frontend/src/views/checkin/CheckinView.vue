<script setup lang="ts">
import { ref } from 'vue'
import { checkinApi, generateTokenApi, type CheckinVO } from '@/api/checkin'

const reservationId = ref(0)
const token = ref('')
const result = ref<CheckinVO | null>(null)
const error = ref('')
const generatedToken = ref('')

async function generate() {
  error.value = ''
  try {
    generatedToken.value = await generateTokenApi(reservationId.value)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '生成签到码失败'
  }
}

async function checkin() {
  error.value = ''
  try {
    result.value = await checkinApi({ token: token.value })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '签到失败'
  }
}
</script>

<template>
  <section class="card">
    <h2>扫码签到（运营端）</h2>
    <div class="form-row">
      <label>预约 ID</label>
      <input v-model.number="reservationId" type="number" min="1" />
      <button class="btn-secondary" @click="generate">生成签到码</button>
    </div>
    <p v-if="generatedToken" class="tag">签到码：{{ generatedToken }}</p>
    <div class="form-row">
      <label>输入签到码</label>
      <input v-model="token" placeholder="请输入签到码" />
      <button @click="checkin">签到</button>
    </div>
    <p v-if="result" class="muted">
      {{ result.message }}（{{ result.success ? '成功' : '失败' }}）· 预约 {{ result.reservationId }}
    </p>
    <p class="error">{{ error }}</p>
  </section>
</template>
