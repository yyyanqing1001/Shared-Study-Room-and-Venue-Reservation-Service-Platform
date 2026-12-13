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
    <div class="auth-card">
      <div class="auth-brand">
        <div class="auth-logo">静</div>
        <h1>共享自习室与场地预约平台</h1>
        <p>场地查空 · 时段预约 · 扫码签到 · 运营分析</p>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="handleLogin">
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
        <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="handleLogin">
          登录
        </el-button>
      </el-form>
      <div class="auth-foot">
        还没有账号？<router-link to="/register">立即注册</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: radial-gradient(circle at 20% 20%, #dbeafe, #f5f7fb 55%, #eef2ff);
  padding: 24px;
}

.auth-card {
  width: 380px;
  background: #fff;
  border-radius: 16px;
  padding: 32px 28px 24px;
  box-shadow: 0 18px 50px rgba(15, 23, 42, 0.12);
}

.auth-brand { text-align: center; margin-bottom: 22px; }

.auth-logo {
  width: 48px;
  height: 48px;
  margin: 0 auto 12px;
  border-radius: 14px;
  background: linear-gradient(135deg, #4f8dfd, #2f6fed);
  color: #fff;
  font-size: 22px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.auth-brand h1 { font-size: 18px; margin: 0 0 6px; }
.auth-brand p { margin: 0; font-size: 12px; color: #6b7280; }

.auth-foot { margin-top: 16px; text-align: center; font-size: 13px; color: #6b7280; }
</style>
