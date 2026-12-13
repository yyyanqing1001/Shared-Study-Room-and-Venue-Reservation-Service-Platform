<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteReviewApi, myReviewsApi, reviewableApi, submitReviewApi, type ReviewVO, type ReviewableVO } from '@/api/review'
import { notifyError } from '@/api/request'
import { formatMoney, formatTime } from '@/utils/format'

const route = useRoute()
const activeTab = ref('pending')
const loading = ref(false)
const reviewable = ref<ReviewableVO[]>([])
const mine = ref<ReviewVO[]>([])

const dialogVisible = ref(false)
const submitting = ref(false)
const current = ref<ReviewableVO | null>(null)
const form = reactive({ rating: 5, content: '', anonymous: false })

async function load() {
  loading.value = true
  try {
    const [pending, published] = await Promise.all([reviewableApi(), myReviewsApi()])
    reviewable.value = Array.isArray(pending) ? pending : []
    mine.value = Array.isArray(published) ? published : []
  } catch (error) {
    reviewable.value = []
    mine.value = []
    notifyError(error, '评价数据加载失败')
  } finally {
    loading.value = false
  }
}

function openDialog(item: ReviewableVO) {
  current.value = item
  form.rating = 5
  form.content = ''
  form.anonymous = false
  dialogVisible.value = true
}

async function submit() {
  if (!current.value) return
  submitting.value = true
  try {
    await submitReviewApi({
      reservationId: current.value.reservationId,
      venueId: current.value.venueId,
      rating: form.rating,
      content: form.content,
      anonymous: form.anonymous
    })
    ElMessage.success('评价提交成功，感谢反馈')
    dialogVisible.value = false
    activeTab.value = 'mine'
    await load()
  } catch (error) {
    notifyError(error, '评价提交失败')
  } finally {
    submitting.value = false
  }
}

async function remove(review: ReviewVO) {
  try {
    await ElMessageBox.confirm('撤回后该预约将重新变为可评价状态，确定撤回吗？', '撤回评价', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteReviewApi(review.id)
    ElMessage.success('已撤回评价')
    await load()
  } catch (error) {
    notifyError(error, '撤回失败')
  }
}

onMounted(async () => {
  await load()
  const target = route.query.reservationId
  if (typeof target === 'string') {
    const item = reviewable.value.find((row) => String(row.reservationId) === target)
    if (item) {
      openDialog(item)
    } else {
      activeTab.value = 'mine'
    }
  }
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <div class="eyebrow">使用后反馈 · 场地评价</div>
        <h2>评价中心</h2>
        <div class="sub">只有「已完成」的预约才能评价，一条预约只能评价一次</div>
      </div>
      <el-button :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <el-card class="section-card" shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane :label="`待评价（${reviewable.length}）`" name="pending">
          <el-table v-loading="loading" :data="reviewable" empty-text="没有待评价的预约">
            <el-table-column prop="venueName" label="场地" min-width="150" />
            <el-table-column label="日期" width="130">
              <template #default="{ row }">{{ row.reservationDate }}</template>
            </el-table-column>
            <el-table-column label="时段" min-width="140">
              <template #default="{ row }">{{ formatTime(row.startTime) }} - {{ formatTime(row.endTime) }}</template>
            </el-table-column>
            <el-table-column label="金额" width="110">
              <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button type="primary" size="small" @click="openDialog(row)">去评价</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane :label="`我的评价（${mine.length}）`" name="mine">
          <div v-if="mine.length" class="review-list">
            <div v-for="review in mine" :key="review.id" class="review-item">
              <div class="review-head">
                <strong>{{ review.venueName || '场地' }}</strong>
                <el-rate :model-value="review.rating" disabled size="small" />
                <el-tag v-if="review.anonymous" size="small" type="info">匿名</el-tag>
                <span class="muted">{{ review.createTime?.replace('T', ' ').slice(0, 16) }}</span>
                <el-button type="danger" link style="margin-left: auto" @click="remove(review)">撤回</el-button>
              </div>
              <p class="review-content">{{ review.content || '（无文字评价）' }}</p>
              <p v-if="review.reply" class="review-reply">运营回复：{{ review.reply }}</p>
            </div>
          </div>
          <el-empty v-else description="还没有发表过评价" />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="dialogVisible" title="评价本次使用" width="480px">
      <div v-if="current">
        <p class="muted">{{ current.venueName }} · {{ current.reservationDate }} {{ formatTime(current.startTime) }} - {{ formatTime(current.endTime) }}</p>
        <el-form label-width="76px">
          <el-form-item label="评分">
            <el-rate v-model="form.rating" show-text :texts="['很差', '较差', '一般', '满意', '非常满意']" />
          </el-form-item>
          <el-form-item label="评价内容">
            <el-input
              v-model="form.content"
              type="textarea"
              :rows="4"
              maxlength="1000"
              show-word-limit
              placeholder="环境、桌面、网络、隔音……说说真实感受"
            />
          </el-form-item>
          <el-form-item label="匿名评价">
            <el-switch v-model="form.anonymous" />
            <span class="muted" style="margin-left: 10px">匿名后其他用户看不到你的用户名</span>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">提交评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.review-list { display: flex; flex-direction: column; }
.review-item {
  border-bottom: 1px solid var(--hairline);
  padding: var(--s-md) 0;
}
.review-item:last-child { border-bottom: 0; }
.review-head { display: flex; align-items: center; gap: var(--s-sm); flex-wrap: wrap; }
.review-content {
  margin: 6px 0 0;
  font-size: 14px;
  line-height: 1.5;
  letter-spacing: -0.28px;
  color: var(--ink);
}
.review-reply {
  margin: var(--s-xs) 0 0;
  font-size: 12px;
  color: var(--ink-2);
  background: var(--canvas-soft);
  padding: var(--s-xs) var(--s-sm);
  border-left: 2px solid var(--dji-primary);
  letter-spacing: -0.24px;
}
</style>
