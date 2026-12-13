<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { appealApi, listViolationsApi, type ViolationVO } from '@/api/checkin'
import { notifyError } from '@/api/request'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const rows = ref<ViolationVO[]>([])
const total = ref(0)
const query = reactive({ type: '', appealStatus: '', pageNum: 1, pageSize: 10 })

const dialogVisible = ref(false)
const submitting = ref(false)
const current = ref<ViolationVO | null>(null)
const appealReason = ref('')

const typeOptions = [
  { label: '全部类型', value: '' },
  { label: '爽约未签到', value: 'NO_SHOW' },
  { label: '超时未离场', value: 'OVERTIME' },
  { label: '迟到签到', value: 'LATE' },
  { label: '凭证滥用', value: 'ABUSE' }
]

const appealOptions = [
  { label: '全部申诉状态', value: '' },
  { label: '未申诉', value: 'NONE' },
  { label: '待处理', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' }
]

const appealTagType = (status: string) => {
  switch (status) {
    case 'PENDING':
      return 'warning'
    case 'APPROVED':
      return 'success'
    case 'REJECTED':
      return 'danger'
    default:
      return 'info'
  }
}

async function load() {
  loading.value = true
  try {
    const page = await listViolationsApi({
      type: query.type || undefined,
      appealStatus: query.appealStatus || undefined,
      pageNum: query.pageNum,
      pageSize: query.pageSize
    })
    rows.value = page.list || []
    total.value = page.total || 0
  } catch (error) {
    rows.value = []
    total.value = 0
    notifyError(error, '违规记录加载失败')
  } finally {
    loading.value = false
  }
}

function openAppeal(row: ViolationVO) {
  current.value = row
  appealReason.value = ''
  dialogVisible.value = true
}

async function submitAppeal() {
  if (!current.value) return
  if (!appealReason.value.trim()) {
    ElMessage.warning('请填写申诉理由')
    return
  }
  submitting.value = true
  try {
    await appealApi(current.value.id, appealReason.value.trim())
    ElMessage.success('申诉已提交，等待运营人员处理')
    dialogVisible.value = false
    await load()
  } catch (error) {
    notifyError(error, '申诉提交失败')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <div class="eyebrow">信用记录 · 申诉通道</div>
        <h2>违规与申诉</h2>
        <div class="sub">超时、爽约、迟到都会记录在此，对记录有异议可提交申诉</div>
      </div>
      <el-button :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <el-card class="section-card" shadow="never">
      <el-form :inline="true" style="margin-bottom: -6px">
        <el-form-item label="类型">
          <el-select v-model="query.type" style="width: 150px" @change="(query.pageNum = 1), load()">
            <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="申诉状态">
          <el-select v-model="query.appealStatus" style="width: 160px" @change="(query.pageNum = 1), load()">
            <el-option v-for="item in appealOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="section-card" shadow="never">
      <el-table v-loading="loading" :data="rows" empty-text="没有违规记录，保持得很好">
        <el-table-column prop="venueName" label="场地" min-width="140" />
        <el-table-column prop="reservationNo" label="预约号" min-width="140" />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">
            <el-tag type="danger" size="small" effect="plain">{{ row.typeDesc || row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" min-width="200" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'EFFECTIVE' ? 'danger' : 'info'" size="small">
              {{ row.status === 'EFFECTIVE' ? '生效中' : '已撤销' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="申诉" width="120">
          <template #default="{ row }">
            <el-tag :type="appealTagType(row.appealStatus)" size="small">
              {{ row.appealStatusDesc || row.appealStatus }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发生时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.occurTime || row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'EFFECTIVE' && row.appealStatus !== 'PENDING'"
              type="primary"
              link
              @click="openAppeal(row)"
            >
              申诉
            </el-button>
            <span v-else-if="row.appealStatus === 'PENDING'" class="muted">待处理</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          :page-size="query.pageSize"
          :total="total"
          layout="prev, pager, next, total"
          background
          @current-change="load"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" title="提交违规申诉" width="480px">
      <div v-if="current">
        <el-descriptions :column="1" border size="small" style="margin-bottom: 14px">
          <el-descriptions-item label="违规类型">{{ current.typeDesc || current.type }}</el-descriptions-item>
          <el-descriptions-item label="原因">{{ current.reason || '-' }}</el-descriptions-item>
          <el-descriptions-item label="处罚">{{ current.penalty || '-' }}</el-descriptions-item>
        </el-descriptions>
        <el-input
          v-model="appealReason"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="请说明当时情况，比如突发疾病、系统异常、场地被占用等"
        />
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAppeal">提交申诉</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: var(--s-lg); }
</style>
