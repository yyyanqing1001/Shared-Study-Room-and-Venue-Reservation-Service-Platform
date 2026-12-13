<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getStatsApi, type StatsVO } from '@/api/stats'
import { scanViolationsApi } from '@/api/checkin'
import { notifyError } from '@/api/request'
import StatsChart from './StatsChart.vue'
import ViolationManage from './ViolationManage.vue'
import VenueManage from './VenueManage.vue'
import RuleManage from './RuleManage.vue'
import { formatMoney } from '@/utils/format'

const active = ref('stats')
const stats = ref<StatsVO | null>(null)
const loading = ref(false)
const scanning = ref(false)

async function load() {
  loading.value = true
  try {
    stats.value = await getStatsApi()
  } catch (error) {
    stats.value = null
    notifyError(error, '运营概览加载失败')
  } finally {
    loading.value = false
  }
}

async function scan() {
  scanning.value = true
  try {
    const created = await scanViolationsApi()
    ElMessage.success(`扫描完成，本次新增违规 ${created} 条`)
    await load()
  } catch (error) {
    notifyError(error, '扫描失败')
  } finally {
    scanning.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <div class="eyebrow">运营视角 · 指标与治理</div>
        <h2>运营后台</h2>
        <div class="sub">使用率、热门时段、违规处理一站查看</div>
      </div>
      <div>
        <el-button :loading="scanning" @click="scan">手动执行超时/爽约扫描</el-button>
        <el-button :loading="loading" @click="load">
          <el-icon><Refresh /></el-icon>刷新指标
        </el-button>
      </div>
    </div>

    <div v-loading="loading" class="metric-grid" style="margin-bottom: 16px">
      <div class="metric">
        <div class="label">累计预约</div>
        <div class="value">{{ stats?.totalReservations ?? '-' }}</div>
        <div class="hint">含全部状态</div>
      </div>
      <div class="metric">
        <div class="label">累计订单</div>
        <div class="value">{{ stats?.totalOrders ?? '-' }}</div>
        <div class="hint">收入 {{ formatMoney(stats?.totalRevenue) }}</div>
      </div>
      <div class="metric">
        <div class="label">签到记录</div>
        <div class="value">{{ stats?.totalCheckins ?? '-' }}</div>
        <div class="hint">到场人次</div>
      </div>
      <div class="metric">
        <div class="label">平均评分</div>
        <div class="value">{{ stats?.averageRating ?? '-' }}</div>
        <div class="hint">共 {{ stats?.totalReviews ?? 0 }} 条评价</div>
      </div>
      <div class="metric">
        <div class="label">生效违规</div>
        <div class="value">{{ stats?.activeViolationCount ?? '-' }}</div>
        <div class="hint">累计 {{ stats?.violationCount ?? 0 }} 条</div>
      </div>
      <div class="metric">
        <div class="label">待处理申诉</div>
        <div class="value">{{ stats?.pendingAppealCount ?? '-' }}</div>
        <div class="hint">需要运营处理</div>
      </div>
    </div>

    <div class="admin-tabs">
      <el-tabs v-model="active">
        <el-tab-pane label="统计分析" name="stats">
          <StatsChart v-if="active === 'stats'" />
        </el-tab-pane>
        <el-tab-pane label="违规处理" name="violations">
          <ViolationManage v-if="active === 'violations'" />
        </el-tab-pane>
        <el-tab-pane label="场地维护" name="venues">
          <VenueManage v-if="active === 'venues'" />
        </el-tab-pane>
        <el-tab-pane label="规则与计价" name="rules">
          <RuleManage v-if="active === 'rules'" />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>
