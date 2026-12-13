<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { appealOptions } from './violationMeta'
import { handleAppealApi, listViolationsApi, scanViolationsApi, type ViolationVO } from '@/api/checkin'
import { notifyError } from '@/api/request'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const rows = ref<ViolationVO[]>([])
const total = ref(0)
const query = reactive({ type: '', status: '', appealStatus: 'PENDING', userId: undefined as number | undefined, pageNum: 1, pageSize: 10 })

const dialogVisible = ref(false)
const submitting = ref(false)
const scanning = ref(false)
const current = ref<ViolationVO | null>(null)
const remark = ref('')

async function load() {
  loading.value = true
  try {
    const page = await listViolationsApi({
      type: query.type || undefined,
      status: query.status || undefined,
      appealStatus: query.appealStatus || undefined,
      userId: query.userId,
      pageNum: query.pageNum,
      pageSize: query.pageSize
    })
    rows.value = page.list || []
    total.value = page.total || 0
  } catch (error) {
    rows.value = []
    total.value = 0
    notifyError(error, '违规列表加载失败')
  } finally {
    loading.value = false
  }
}

function openHandle(row: ViolationVO) {
  current.value = row
  remark.value = ''
  dialogVisible.value = true
}

async function handle(approved: boolean) {
  if (!current.value) return
  submitting.value = true
  try {
    await handleAppealApi(current.value.id, approved, remark.value || (approved ? '申诉通过，撤销违规' : '申诉驳回'))
    ElMessage.success(approved ? '已通过申诉并撤销违规' : '已驳回申诉')
    dialogVisible.value = false
    await load()
  } catch (error) {
    notifyError(error, '处理申诉失败')
  } finally {
    submitting.value = false
  }
}

async function scan() {
  scanning.value = true
  try {
    const created = await scanViolationsApi()
    ElMessage.success(`扫描完成，新增违规 ${created} 条`)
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
  <div>
    <div class="toolbar">
      <el-select v-model="query.appealStatus" style="width: 170px" @change="(query.pageNum = 1), load()">
        <el-option v-for="item in appealOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="query.status" style="width: 150px" @change="(query.pageNum = 1), load()">
        <el-option label="全部状态" value="" />
        <el-option label="生效中" value="EFFECTIVE" />
        <el-option label="已撤销" value="REVOKED" />
      </el-select>
      <el-input-number v-model="query.userId" :min="1" controls-position="right" placeholder="用户ID" style="width: 140px" />
      <el-button @click="load">查询</el-button>
      <el-button type="warning" plain :loading="scanning" @click="scan">执行超时/爽约扫描</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" empty-text="没有符合条件的违规记录">
      <el-table-column prop="username" label="用户" width="120" />
      <el-table-column prop="venueName" label="场地" min-width="130" />
      <el-table-column prop="reservationNo" label="预约号" min-width="130" />
      <el-table-column label="类型" width="120">
        <template #default="{ row }">
          <el-tag type="danger" size="small" effect="plain">{{ row.typeDesc || row.type }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="原因" min-width="180" show-overflow-tooltip />
      <el-table-column label="申诉状态" width="120">
        <template #default="{ row }">
          <el-tag size="small" :type="row.appealStatus === 'PENDING' ? 'warning' : row.appealStatus === 'APPROVED' ? 'success' : row.appealStatus === 'REJECTED' ? 'danger' : 'info'">
            {{ row.appealStatusDesc || row.appealStatus }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="申诉时间" width="170">
        <template #default="{ row }">{{ formatDateTime(row.appealTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.appealStatus === 'PENDING'" type="primary" link @click="openHandle(row)">处理申诉</el-button>
          <span v-else class="muted">-</span>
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

    <el-dialog v-model="dialogVisible" title="处理申诉" width="520px">
      <div v-if="current">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="用户">{{ current.username }}（ID {{ current.userId }}）</el-descriptions-item>
          <el-descriptions-item label="违规">{{ current.typeDesc || current.type }}</el-descriptions-item>
          <el-descriptions-item label="原因">{{ current.reason || '-' }}</el-descriptions-item>
          <el-descriptions-item label="申诉理由">{{ current.appealReason || '-' }}</el-descriptions-item>
        </el-descriptions>
        <el-input v-model="remark" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="处理意见（选填）" style="margin-top: 12px" />
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="danger" plain :loading="submitting" @click="handle(false)">驳回申诉</el-button>
        <el-button type="primary" :loading="submitting" @click="handle(true)">通过并撤销违规</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  gap: var(--s-sm);
  align-items: center;
  flex-wrap: wrap;
  margin-bottom: var(--s-md);
}
.pager { display: flex; justify-content: flex-end; margin-top: var(--s-lg); }
</style>
