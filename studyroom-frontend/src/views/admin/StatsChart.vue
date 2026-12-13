<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import dayjs from 'dayjs'
import * as echarts from 'echarts'
import { getDashboardApi, type DashboardVO } from '@/api/stats'
import { notifyError } from '@/api/request'

const loading = ref(false)
const data = ref<DashboardVO | null>(null)
const range = ref<[string, string]>([
  dayjs().subtract(29, 'day').format('YYYY-MM-DD'),
  dayjs().format('YYYY-MM-DD')
])

const usageRef = ref<HTMLDivElement | null>(null)
const trendRef = ref<HTMLDivElement | null>(null)
const heatRef = ref<HTMLDivElement | null>(null)
const hotRef = ref<HTMLDivElement | null>(null)

let usageChart: echarts.ECharts | null = null
let trendChart: echarts.ECharts | null = null
let heatChart: echarts.ECharts | null = null
let hotChart: echarts.ECharts | null = null

function resizeAll() {
  usageChart?.resize()
  trendChart?.resize()
  heatChart?.resize()
  hotChart?.resize()
}

async function load() {
  loading.value = true
  try {
    data.value = await getDashboardApi({ from: range.value[0], to: range.value[1] })
    await nextTick()
    render()
  } catch (error) {
    notifyError(error, '统计数据加载失败')
  } finally {
    loading.value = false
  }
}

function render() {
  const payload = data.value
  if (!payload) return
  renderUsage(payload)
  renderTrend(payload)
  renderHeat(payload)
  renderHot(payload)
}

function renderUsage(payload: DashboardVO) {
  if (!usageRef.value) return
  usageChart = usageChart || echarts.init(usageRef.value)
  const names = payload.venueUsage.map((item) => item.venueName || `场地${item.venueId}`)
  const rates = payload.venueUsage.map((item) => Number(item.utilizationRate ?? 0))
  const counts = payload.venueUsage.map((item) => item.reservationCount)
  usageChart.setOption(
    {
      tooltip: {
        trigger: 'axis',
        formatter: (params: unknown) => {
          const list = params as { dataIndex: number }[]
          const index = list[0]?.dataIndex ?? 0
          const row = payload.venueUsage[index]
          return `${row.venueName}<br/>使用率：${row.utilizationRate}%<br/>预约笔数：${row.reservationCount}<br/>占用时长：${Math.round(Number(row.bookedMinutes))} 分钟`
        }
      },
      grid: { left: 90, right: 30, top: 20, bottom: 30 },
      xAxis: { type: 'value', name: '使用率(%)', max: 100 },
      yAxis: { type: 'category', data: names, inverse: true },
      series: [
        {
          type: 'bar',
          data: rates.map((value, index) => ({
            value,
            itemStyle: { color: value >= 60 ? '#2f6fed' : value >= 30 ? '#6ea8fe' : '#c7dbff' }
          })),
          barWidth: 18,
          label: { show: true, position: 'right', formatter: '{c}%' },
          tooltip: { show: false }
        }
      ],
      title: {
        text: `场地使用率（${payload.from} ~ ${payload.to}，共 ${counts.reduce((sum, n) => sum + n, 0)} 笔）`,
        textStyle: { fontSize: 13, color: '#6b7280', fontWeight: 'normal' }
      }
    },
    true
  )
}

function renderTrend(payload: DashboardVO) {
  if (!trendRef.value) return
  trendChart = trendChart || echarts.init(trendRef.value)
  const dates = payload.dailyTrend.map((item) => item.date)
  const counts = payload.dailyTrend.map((item) => item.reservationCount)
  const minutes = payload.dailyTrend.map((item) => Number(item.bookedMinutes ?? 0))
  trendChart.setOption(
    {
      tooltip: { trigger: 'axis' },
      legend: { data: ['预约笔数', '占用时长(分钟)'], right: 10 },
      grid: { left: 50, right: 60, top: 40, bottom: 40 },
      xAxis: { type: 'category', data: dates, axisLabel: { rotate: dates.length > 14 ? 45 : 0 } },
      yAxis: [
        { type: 'value', name: '笔数', minInterval: 1 },
        { type: 'value', name: '分钟' }
      ],
      series: [
        { name: '预约笔数', type: 'bar', data: counts, barMaxWidth: 18, itemStyle: { color: '#2f6fed' } },
        { name: '占用时长(分钟)', type: 'line', yAxisIndex: 1, smooth: true, data: minutes, itemStyle: { color: '#f59e0b' } }
      ],
      title: {
        text: '每日预约趋势',
        textStyle: { fontSize: 13, color: '#6b7280', fontWeight: 'normal' }
      }
    },
    true
  )
}

function renderHeat(payload: DashboardVO) {
  if (!heatRef.value) return
  heatChart = heatChart || echarts.init(heatRef.value)
  const hours = payload.hourlyHeat.map((item) => item.label)
  const counts = payload.hourlyHeat.map((item) => item.reservationCount)
  const minutes = payload.hourlyHeat.map((item) => Number(item.bookedMinutes ?? 0))
  heatChart.setOption(
    {
      tooltip: {
        trigger: 'axis',
        formatter: (params: unknown) => {
          const list = params as { dataIndex: number }[]
          const index = list[0]?.dataIndex ?? 0
          const row = payload.hourlyHeat[index]
          return `${row.label}<br/>预约笔数：${row.reservationCount}<br/>占用分钟：${Math.round(Number(row.bookedMinutes))}`
        }
      },
      grid: { left: 46, right: 20, top: 30, bottom: 46 },
      xAxis: { type: 'category', data: hours, axisLabel: { interval: 1 } },
      yAxis: { type: 'value', name: '笔数', minInterval: 1 },
      visualMap: {
        show: false,
        min: 0,
        max: Math.max(1, ...minutes),
        inRange: { color: ['#dbeafe', '#93c5fd', '#3b82f6', '#1d4ed8'] }
      },
      series: [
        {
          type: 'bar',
          data: minutes.map((value, index) => ({ value, count: counts[index] })),
          barMaxWidth: 20
        }
      ],
      title: {
        text: '按小时热门时段（柱高=占用分钟）',
        textStyle: { fontSize: 13, color: '#6b7280', fontWeight: 'normal' }
      }
    },
    true
  )
}

function renderHot(payload: DashboardVO) {
  if (!hotRef.value) return
  hotChart = hotChart || echarts.init(hotRef.value)
  const labels = payload.hotSlots.map((item) => item.label).reverse()
  const counts = payload.hotSlots.map((item) => item.reservationCount).reverse()
  hotChart.setOption(
    {
      tooltip: { trigger: 'axis' },
      grid: { left: 70, right: 30, top: 20, bottom: 30 },
      xAxis: { type: 'value', name: '笔数', minInterval: 1 },
      yAxis: { type: 'category', data: labels },
      series: [
        {
          type: 'bar',
          data: counts,
          barWidth: 16,
          itemStyle: { color: '#10b981' },
          label: { show: true, position: 'right' }
        }
      ],
      title: {
        text: '热门开始时段 Top 10',
        textStyle: { fontSize: 13, color: '#6b7280', fontWeight: 'normal' }
      }
    },
    true
  )
}

watch(
  () => range.value,
  () => {
    if (range.value?.[0] && range.value?.[1]) load()
  }
)

onMounted(async () => {
  await load()
  window.addEventListener('resize', resizeAll)
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeAll)
  usageChart?.dispose()
  trendChart?.dispose()
  heatChart?.dispose()
  hotChart?.dispose()
})
</script>

<template>
  <div v-loading="loading">
    <div class="toolbar">
      <el-date-picker
        v-model="range"
        type="daterange"
        value-format="YYYY-MM-DD"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        :clearable="false"
        style="width: 280px"
      />
      <span class="muted">默认统计最近 30 天；聚合由后端 SQL 按场地 / 日期 / 小时完成</span>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>

    <div class="chart-grid">
      <div class="chart-box">
        <div ref="usageRef" class="chart" />
      </div>
      <div class="chart-box">
        <div ref="trendRef" class="chart" />
      </div>
      <div class="chart-box">
        <div ref="heatRef" class="chart" />
      </div>
      <div class="chart-box">
        <div ref="hotRef" class="chart" />
      </div>
    </div>

    <el-table v-if="data" :data="data.venueUsage" style="margin-top: 16px" size="small">
      <el-table-column prop="venueName" label="场地" min-width="160" />
      <el-table-column prop="reservationCount" label="预约笔数" width="110" />
      <el-table-column label="占用时长" width="140">
        <template #default="{ row }">{{ Math.round(Number(row.bookedMinutes)) }} 分钟</template>
      </el-table-column>
      <el-table-column prop="openMinutesPerDay" label="日营业分钟" width="120" />
      <el-table-column label="使用率" width="180">
        <template #default="{ row }">
          <el-progress :percentage="Number(row.utilizationRate)" :stroke-width="10" />
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.toolbar { display: flex; align-items: center; gap: 12px; margin-bottom: 14px; flex-wrap: wrap; }
.chart-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.chart-box { background: #fff; border: 1px solid var(--border); border-radius: 12px; padding: 10px; }
@media (max-width: 1100px) { .chart-grid { grid-template-columns: 1fr; } }
</style>
