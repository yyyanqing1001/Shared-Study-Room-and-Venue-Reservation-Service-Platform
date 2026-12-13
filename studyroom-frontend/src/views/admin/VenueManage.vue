<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getVenuesApi, isVenueOpen, toVenueArray, type Venue } from '@/api/venue'
import { reviewSummaryApi } from '@/api/review'
import { notifyError } from '@/api/request'
import { formatMoney, formatTime } from '@/utils/format'

const loading = ref(false)
const rows = ref<Venue[]>([])
const ratings = ref<Record<number, { average: number; count: number }>>({})

async function load() {
  loading.value = true
  try {
    rows.value = toVenueArray(await getVenuesApi({ pageNum: 1, pageSize: 200 }))
    const entries = await Promise.all(
      rows.value.map(async (venue) => {
        try {
          const summary = await reviewSummaryApi(venue.id)
          return [venue.id, { average: Number(summary.averageRating ?? 0), count: Number(summary.reviewCount ?? 0) }] as const
        } catch {
          return [venue.id, { average: 0, count: 0 }] as const
        }
      })
    )
    ratings.value = Object.fromEntries(entries)
  } catch (error) {
    rows.value = []
    notifyError(error, '场地数据加载失败')
  } finally {
    loading.value = false
  }
}

const statusText = (status?: string | number) => (isVenueOpen(status) ? '开放中' : '暂停开放')

onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <el-button :loading="loading" @click="load">刷新场地</el-button>
      <span class="muted">场地新增 / 修改接口属于 B/A 同学的运营端模块，前端已按现有只读接口展示</span>
    </div>

    <el-table v-loading="loading" :data="rows" empty-text="暂无场地数据">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="场地名称" min-width="150" />
      <el-table-column prop="type" label="类型" width="120" />
      <el-table-column prop="location" label="位置" min-width="150" />
      <el-table-column prop="capacity" label="容量" width="90" />
      <el-table-column label="价格" width="120">
        <template #default="{ row }">{{ formatMoney(row.basePrice) }}/时</template>
      </el-table-column>
      <el-table-column label="开放时间" width="150">
        <template #default="{ row }">{{ formatTime(row.openTime) }} - {{ formatTime(row.closeTime) }}</template>
      </el-table-column>
      <el-table-column label="评分" width="140">
        <template #default="{ row }">
          <span v-if="ratings[row.id]?.count">
            {{ ratings[row.id].average }} 分 · {{ ratings[row.id].count }} 条
          </span>
          <span v-else class="muted">暂无评价</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="isVenueOpen(row.status) ? 'success' : 'info'" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: var(--s-sm);
  margin-bottom: var(--s-md);
  flex-wrap: wrap;
}
</style>
