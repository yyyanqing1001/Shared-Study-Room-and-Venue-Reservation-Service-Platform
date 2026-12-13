<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { loginApi } from '@/api/user'
import { notifyError } from '@/api/request'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const result = await loginApi({ username: form.username, password: form.password })
    // A 同学的登录接口接入 JWT 后会返回 token；未返回时用 dev 占位，
    // D 模块接口靠请求头 X-User-Id 识别身份，先保证页面可联调。
    const token = result.token || result.accessToken || `dev-${result.id}`
    const { token: _t, accessToken: _a, ...user } = result
    void _t
    void _a
    userStore.setLogin(token, user)
    ElMessage.success(`欢迎回来，${user.realName || user.username}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/venues'
    router.push(redirect)
  } catch (error) {
    notifyError(error, '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <section class="auth-visual">
      <router-link to="/venues" class="auth-logo">
        <span class="logo-mark">静</span>
        <span class="logo-text">共享自习室</span>
      </router-link>

      <div class="auth-copy">
        <div class="eyebrow">校园场地 · 统一预约</div>
        <h1>安静的空间，<br />按小时预约。</h1>
        <p class="auth-lede">
          自习室、会议室、研讨室实时查空。选好时段在线支付，到场扫码签到，离场自动结算在场时长。
        </p>

        <div class="auth-points">
          <div class="auth-point">
            <span class="auth-point-num">01</span>
            <div>
              <div class="auth-point-title">实时空档</div>
              <div class="auth-point-desc">按日期与时段查看占用情况，连续时段一次选中</div>
            </div>
          </div>
          <div class="auth-point">
            <span class="auth-point-num">02</span>
            <div>
              <div class="auth-point-title">扫码签到</div>
              <div class="auth-point-body">一次性二维码凭证，防重放；超时未签到自动记爽约</div>
            </div>
          </div>
          <div class="auth-point">
            <span class="auth-point-num">03</span>
            <div>
              <div class="auth-point-title">使用分析</div>
              <div class="auth-point-body">场地使用率、热门时段与评价沉淀，运营侧一屏掌握</div>
            </div>
          </div>
        </div>
      </div>

      <div class="auth-visual-foot">周一至周日 08:00 - 22:00</div>
    </section>

    <section class="auth-panel">
      <div class="auth-panel-inner">
        <h2 class="auth-title">登录</h2>
        <p class="muted auth-sub">使用学号账号进入预约系统</p>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="auth-form"
          @submit.prevent="handleLogin"
        >
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" size="large" autocomplete="username" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              size="large"
              show-password
              autocomplete="current-password"
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <el-button type="primary" size="large" class="auth-submit" :loading="loading" @click="handleLogin">
            登录
          </el-button>
        </el-form>

        <div class="auth-foot">
          还没有账号？<router-link to="/register">立即注册</router-link>
        </div>
      </div>
      <div class="auth-panel-legal">© {{ new Date().getFullYear() }} 共享自习室 · 教学项目</div>
    </section>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  background: var(--canvas);
}

/* 左侧：文案区 */
.auth-visual {
  padding: var(--s-section) var(--s-huge);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: var(--s-xxxl);
  border-right: 1px solid var(--divider);
}
.auth-logo {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  color: var(--ink);
}
.auth-logo:hover { text-decoration: none; }
.auth-copy { max-width: 540px; }
.auth-copy .eyebrow {
  color: var(--dji-tier);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: -0.24px;
  margin-bottom: var(--s-md);
}
.auth-copy h1 {
  font-size: 48px;
  font-weight: 600;
  line-height: 1.08;
  letter-spacing: -1.44px;
  margin: 0 0 var(--s-lg);
}
.auth-lede {
  font-size: 16px;
  line-height: 1.5;
  letter-spacing: -0.32px;
  color: var(--ink-2);
  margin: 0 0 var(--s-xxl);
  max-width: 460px;
}
.auth-points {
  border-top: 1px solid var(--hairline);
}
.auth-point {
  display: flex;
  gap: var(--s-md);
  padding: var(--s-md) 0;
  border-bottom: 1px solid var(--hairline);
}
.auth-point-num {
  font-size: 12px;
  font-weight: 600;
  color: var(--steel);
  letter-spacing: 0;
  padding-top: 3px;
  min-width: 22px;
}
.auth-point-title {
  font-size: 16px;
  font-weight: 600;
  letter-spacing: -0.32px;
  color: var(--ink);
}
.auth-point-desc,
.auth-point-body {
  font-size: 14px;
  color: var(--ink-2);
  letter-spacing: -0.28px;
  line-height: 1.43;
  margin-top: 2px;
}
.auth-visual-foot {
  font-size: 12px;
  color: var(--ink-3);
  letter-spacing: -0.24px;
}

/* 右侧：表单面板 */
.auth-panel {
  background: var(--canvas-soft);
  padding: var(--s-section) var(--s-huge) var(--s-xxl);
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.auth-panel-inner { width: 100%; max-width: 380px; margin: 0 auto; }
.auth-title {
  font-size: 32px;
  font-weight: 600;
  line-height: 1.125;
  letter-spacing: -0.96px;
  margin: 0;
}
.auth-sub { margin: 6px 0 var(--s-xxl); }
.auth-form :deep(.el-form-item) { margin-bottom: var(--s-lg); }
.auth-submit { width: 100%; margin-top: var(--s-xs); }
.auth-foot {
  margin-top: var(--s-xl);
  padding-top: var(--s-lg);
  border-top: 1px solid var(--divider);
  text-align: center;
  font-size: 14px;
  color: var(--ink-2);
  letter-spacing: -0.28px;
}
.auth-panel-legal {
  max-width: 380px;
  margin: var(--s-xxl) auto 0;
  width: 100%;
  font-size: 12px;
  color: var(--ink-3);
  letter-spacing: -0.24px;
}

@media (max-width: 900px) {
  .auth-page { grid-template-columns: 1fr; }
  .auth-visual {
    padding: var(--s-xxl) var(--s-xl);
    border-right: 0;
    border-bottom: 1px solid var(--divider);
    gap: var(--s-xl);
  }
  .auth-copy h1 { font-size: 32px; letter-spacing: -0.96px; }
  .auth-points { display: none; }
  .auth-panel { padding: var(--s-xxl) var(--s-xl); }
}
</style>
