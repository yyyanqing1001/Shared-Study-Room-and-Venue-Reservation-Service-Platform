<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { calculatePriceApi, getVenuesApi, isVenueOpen, toVenueArray, type Venue } from '@/api/venue'
import { notifyError } from '@/api/request'
import { formatMoney, formatTime, toDateTime } from '@/utils/format'

const venues = ref<Venue[]>([])
const loading = ref(false)
const calculating = ref(false)
const result = ref<number | null>(null)
const error = ref('')

const form = reactive({
  venueId: undefined as number | undefined,
  date: dayjs().format('YYYY-MM-DD'),
  start: '09:00',
  end: '11:00'
})

async function load() {
  loading.value = true
  try {
    venues.value = toVenueArray(await getVenuesApi({ pageNum: 1, pageSize: 200 }))
  } catch (err) {
    notifyError(err, '场地加载失败')
  } finally {
    loading.value = false
  }
}

async function calculate() {
  error.value = ''
  result.value = null
  if (!form.venueId) {
    error.value = '请选择场地'
    return
  }
  calculating.value = true
  try {
    const amount = await calculatePriceApi(
      form.venueId,
      toDateTime(form.date, form.start),
      toDateTime(form.date, form.end)
    )
    result.value = Number(amount ?? 0)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '计价失败'
    result.value = null
  } finally {
    calculating.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="开放规则 / 价格规则的维护接口由场地模块负责，这里提供规则只读视图与计价试算，两者都调用真实后端接口"
      style="margin-bottom: 14px"
    />

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>场地开放规则</template>
          <el-table v-loading="loading" :data="venues" size="small" empty-text="暂无数据">
            <el-table-column prop="name" label="场地" min-width="130" />
            <el-table-column label="每日开放" width="150">
              <template #default="{ row }">{{ formatTime(row.openTime) }} - {{ formatTime(row.closeTime) }}</template>
            </el-table-column>
            <el-table-column label="基础价" width="110">
              <template #default="{ row }">{{ formatMoney(row.basePrice) }}/时</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="isVenueOpen(row.status) ? 'success' : 'info'" size="small">
                  {{ isVenueOpen(row.status) ? '开放中' : '暂停' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="never">
          <template #header>计价试算</template>
          <el-form label-width="80px">
            <el-form-item label="场地">
              <el-select v-model="form.venueId" placeholder="选择场地" style="width: 100%">
                <el-option v-for="venue in venues" :key="venue.id" :label="`${venue.name}（${venue.location}）`" :value="venue.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="日期">
              <el-date-picker v-model="form.date" type="date" value-format="YYYY-MM-DD" :clearable="false" style="width: 100%" />
            </el-form-item>
            <el-form-item label="开始">
              <el-time-select v-model="form.start" start="06:00" step="00:30" end="23:00" style="width: 100%" />
            </el-form-item>
            <el-form-item label="结束">
              <el-time-select v-model="form.end" start="06:30" step="00:30" end="23:30" style="width: 100%" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="calculating" @click="calculate">计算费用</el-button>
            </el-form-item>
          </el-form>

          <el-alert v-if="result !== null" type="success" :closable="false" show-icon>
            <template #title>预计费用 {{ formatMoney(result) }}</template>
            价格规则按时段/用户类型配置，最终以订单金额为准
          </el-alert>
          <el-alert v-if="error" type="error" :closable="false" show-icon :title="error" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>
