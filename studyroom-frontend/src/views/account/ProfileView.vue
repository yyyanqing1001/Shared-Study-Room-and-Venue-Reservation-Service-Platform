<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getUserApi, type UserVO } from '@/api/user'
import { useUserStore } from '@/stores/user'
import { visibleGroups } from '@/config/modules'

const router = useRouter()
const userStore = useUserStore()

const profile = ref<UserVO | null>(null)
const loading = ref(false)
const loadError = ref('')

const groups = computed(() => visibleGroups(userStore.isStaff))

const roleText: Record<string, string> = {
  USER: '普通用户',
  OPERATOR: '运营人员',
  CHECKER: '核验人员'
}

const info = computed(() => {
  const user = profile.value || userStore.userInfo
  if (!user) return []
  return [
    { key: '用户 ID', value: String(user.id ?? '-') },
    { key: '用户名', value: user.username || '-' },
    { key: '姓名', value: user.realName || '未填写' },
    { key: '手机号', value: user.phone || '未填写' },
    { key: '角色', value: roleText[user.role] || user.role || '-' }
  ]
})

async function loadProfile() {
  const id = userStore.userInfo?.id
  if (!id) return
  loading.value = true
  loadError.value = ''
  try {
    profile.value = await getUserApi(id)
    if (profile.value) userStore.updateUser(profile.value)
  } catch {
    // A 同学的接口未就绪时用本地登录态兜底，不影响页面使用
    loadError.value = '资料接口暂未就绪'
  } finally {
    loading.value = false
  }
}

function go(path: string) {
  router.push(path)
}

onMounted(loadProfile)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <div class="eyebrow">账号资料 · 功能入口</div>
        <h2>个人中心</h2>
        <div class="sub">四个模块的入口都留在这里，组员更新接口后按下方路径直接改前端调用层</div>
      </div>
      <el-button :loading="loading" @click="loadProfile">刷新资料</el-button>
    </div>

    <div class="profile-layout">
      <!-- 账号信息 -->
      <aside class="account-panel">
        <div class="account-head">
          <div class="account-mark">{{ (userStore.displayName || '未').slice(0, 1) }}</div>
          <div>
            <div class="account-name">{{ userStore.displayName }}</div>
            <div class="account-role">{{ roleText[userStore.userInfo?.role || 'USER'] }}</div>
          </div>
        </div>

        <div v-loading="loading" class="spec-list">
          <div v-for="row in info" :key="row.key" class="spec-row">
            <span class="spec-key">{{ row.key }}</span>
            <span class="spec-val">{{ row.value }}</span>
          </div>
        </div>

        <p v-if="loadError" class="account-note">
          {{ loadError }}，当前显示登录时缓存的账号信息。
        </p>

        <div class="account-actions">
          <el-button @click="router.push('/reservations/mine')">我的预约</el-button>
          <el-button type="primary" @click="router.push('/venues')">去预约场地</el-button>
        </div>
      </aside>

      <!-- 模块入口 -->
      <section class="modules">
        <div v-for="group in groups" :key="group.owner" class="module-group">
          <div class="group-head">
            <span class="group-owner">{{ group.owner }}</span>
            <div>
              <div class="group-title">{{ group.title }}</div>
              <div class="group-scope">{{ group.scope }}</div>
            </div>
          </div>

          <div class="module-list">
            <article v-for="mod in group.modules" :key="mod.key" class="module-card">
              <div class="module-top">
                <div>
                  <h3 class="module-name">{{ mod.name }}</h3>
                  <p class="module-desc">{{ mod.desc }}</p>
                </div>
                <div class="module-actions">
                  <el-button
                    v-for="route in mod.routes"
                    :key="route.to"
                    size="small"
                    type="primary"
                    plain
                    @click="go(route.to)"
                  >
                    {{ route.label }}
                  </el-button>
                </div>
              </div>

              <div class="module-meta">
                <div class="meta-row">
                  <span class="meta-key">前端调用层</span>
                  <code class="meta-code">{{ mod.apiFile }}</code>
                </div>
                <div class="meta-row">
                  <span class="meta-key">后端接口</span>
                  <span class="endpoint-list">
                    <code v-for="api in mod.endpoints" :key="api" class="endpoint">{{ api }}</code>
                  </span>
                </div>
                <div v-if="mod.pending" class="meta-row">
                  <span class="meta-key">待联调</span>
                  <span class="meta-note">{{ mod.pending }}</span>
                </div>
              </div>
            </article>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.profile-layout {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: var(--s-xl);
  align-items: start;
}

/* 账号面板 */
.account-panel {
  border: 1px solid var(--divider);
  background: var(--canvas);
  padding: var(--s-xl);
  position: sticky;
  top: 88px;
}
.account-head { display: flex; align-items: center; gap: var(--s-sm); }
.account-mark {
  width: 44px;
  height: 44px;
  background: var(--ink);
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.account-name {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: -0.36px;
  color: var(--ink);
}
.account-role {
  font-size: 12px;
  color: var(--dji-tier);
  font-weight: 600;
  letter-spacing: -0.24px;
  margin-top: 2px;
}
.spec-list {
  margin-top: var(--s-lg);
  border-top: 1px solid var(--hairline);
  min-height: 60px;
}
.spec-row {
  display: flex;
  justify-content: space-between;
  gap: var(--s-sm);
  padding: 10px 0;
  border-bottom: 1px solid var(--hairline);
  font-size: 14px;
  letter-spacing: -0.28px;
}
.spec-key { color: var(--ink-3); flex: none; }
.spec-val { color: var(--ink); text-align: right; word-break: break-all; }
.account-note {
  margin: var(--s-md) 0 0;
  font-size: 12px;
  line-height: 1.5;
  color: var(--ink-2);
  background: var(--canvas-soft);
  border-left: 2px solid var(--dji-tier);
  padding: var(--s-xs) var(--s-sm);
  letter-spacing: -0.24px;
}
.account-actions {
  margin-top: var(--s-xl);
  display: flex;
  flex-direction: column;
  gap: var(--s-xs);
}
.account-actions :deep(.el-button) { width: 100%; margin: 0; }

/* 模块分组 */
.modules { display: flex; flex-direction: column; gap: var(--s-xxl); }
.group-head {
  display: flex;
  align-items: flex-start;
  gap: var(--s-sm);
  padding-bottom: var(--s-sm);
  border-bottom: 1px solid var(--ink);
  margin-bottom: var(--s-md);
}
.group-owner {
  width: 24px;
  height: 24px;
  background: var(--ink);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
  margin-top: 2px;
}
.group-title {
  font-size: 16px;
  font-weight: 600;
  letter-spacing: -0.32px;
  color: var(--ink);
}
.group-scope {
  font-size: 12px;
  color: var(--ink-3);
  letter-spacing: -0.24px;
  margin-top: 2px;
}

.module-list { display: flex; flex-direction: column; gap: 1px; background: var(--divider); }
.module-card {
  background: var(--canvas);
  padding: var(--s-lg) var(--s-xl);
}
.module-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--s-lg);
}
.module-name {
  font-size: 20px;
  font-weight: 600;
  line-height: 1.4;
  letter-spacing: -0.6px;
  color: var(--ink);
  margin: 0;
}
.module-desc {
  margin: 4px 0 0;
  font-size: 14px;
  line-height: 1.5;
  letter-spacing: -0.28px;
  color: var(--ink-2);
  max-width: 640px;
}
.module-actions {
  display: flex;
  gap: var(--s-xs);
  flex-wrap: wrap;
  flex: none;
  justify-content: flex-end;
}

.module-meta {
  margin-top: var(--s-md);
  padding-top: var(--s-sm);
  border-top: 1px solid var(--hairline);
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.meta-row { display: flex; gap: var(--s-sm); align-items: flex-start; }
.meta-key {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-3);
  letter-spacing: -0.24px;
  flex: none;
  width: 76px;
  padding-top: 1px;
}
.meta-code {
  font-family: "JetBrains Mono", ui-monospace, Consolas, monospace;
  font-size: 12px;
  color: var(--dji-primary);
  letter-spacing: 0;
  background: var(--canvas-soft);
  padding: 1px 6px;
}
.endpoint-list { display: flex; gap: 6px; flex-wrap: wrap; }
.endpoint {
  font-family: "JetBrains Mono", ui-monospace, Consolas, monospace;
  font-size: 11px;
  letter-spacing: 0;
  color: var(--ink-2);
  background: var(--canvas-soft);
  border: 1px solid var(--hairline);
  padding: 1px 6px;
}
.meta-note {
  font-size: 12px;
  color: var(--ink-2);
  letter-spacing: -0.24px;
  line-height: 1.5;
}

@media (max-width: 1023px) {
  .profile-layout { grid-template-columns: 1fr; }
  .account-panel { position: static; }
  .module-top { flex-direction: column; gap: var(--s-sm); }
  .module-actions { justify-content: flex-start; }
}
</style>
