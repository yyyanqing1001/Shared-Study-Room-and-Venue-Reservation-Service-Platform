<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { registerApi } from '@/api/user'
import { notifyError } from '@/api/request'

const router = useRouter()
const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
  confirm: '',
  realName: '',
  phone: ''
})

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度 3~20', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  confirm: [
    {
      validator: (_rule, value: string, callback) => {
        if (!value) return callback(new Error('请再次输入密码'))
        if (value !== form.password) return callback(new Error('两次输入的密码不一致'))
        callback()
      },
      trigger: 'blur'
    }
  ],
  phone: [{ pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

async function handleRegister() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await registerApi({
      username: form.username,
      password: form.password,
      realName: form.realName,
      phone: form.phone
    })
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (error) {
    notifyError(error, '注册失败')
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
        <div class="eyebrow">创建账号 · 开始预约</div>
        <h1>一个账号，<br />打通预约与签到。</h1>
        <p class="auth-lede">
          注册后即可查看场地空档、创建预约、生成签到二维码。姓名用于现场核验，建议填写真实姓名。
        </p>
        <div class="auth-spec">
          <div class="auth-spec-row">
            <span class="auth-spec-key">用户名</span>
            <span class="auth-spec-val">3~20 位字母或数字</span>
          </div>
          <div class="auth-spec-row">
            <span class="auth-spec-key">密码</span>
            <span class="auth-spec-val">至少 6 位</span>
          </div>
          <div class="auth-spec-row">
            <span class="auth-spec-key">手机号</span>
            <span class="auth-spec-val">选填，用于到达提醒</span>
          </div>
        </div>
      </div>

      <div class="auth-visual-foot">注册即表示同意《场地使用与签到规则》</div>
    </section>

    <section class="auth-panel">
      <div class="auth-panel-inner">
        <h2 class="auth-title">注册</h2>
        <p class="muted auth-sub">填写基本信息即可开始使用</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="auth-form">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="3~20 位字母或数字" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="至少 6 位" />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirm">
            <el-input v-model="form.confirm" type="password" show-password placeholder="再输入一次密码" />
          </el-form-item>
          <el-form-item label="姓名" prop="realName">
            <el-input v-model="form.realName" placeholder="用于签到核验，可后补" />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="选填" />
          </el-form-item>
          <el-button type="primary" class="auth-submit" :loading="loading" @click="handleRegister">注册</el-button>
        </el-form>

        <div class="auth-foot">已有账号？<router-link to="/login">去登录</router-link></div>
      </div>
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

.auth-visual {
  padding: var(--s-section) var(--s-huge);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: var(--s-xxxl);
  border-right: 1px solid var(--divider);
}
.auth-logo { display: inline-flex; align-items: center; gap: 10px; text-decoration: none; color: var(--ink); }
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
.auth-spec { border-top: 1px solid var(--hairline); }
.auth-spec-row {
  display: flex;
  justify-content: space-between;
  gap: var(--s-md);
  padding: var(--s-sm) 0;
  border-bottom: 1px solid var(--hairline);
  font-size: 14px;
  letter-spacing: -0.28px;
}
.auth-spec-key { color: var(--ink-2); }
.auth-spec-val { color: var(--ink); }
.auth-visual-foot { font-size: 12px; color: var(--ink-3); letter-spacing: -0.24px; }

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
.auth-sub { margin: 6px 0 var(--s-xl); }
.auth-form :deep(.el-form-item) { margin-bottom: var(--s-md); }
.auth-submit { width: 100%; margin-top: var(--s-xs); }
.auth-foot {
  margin-top: var(--s-lg);
  padding-top: var(--s-md);
  border-top: 1px solid var(--divider);
  text-align: center;
  font-size: 14px;
  color: var(--ink-2);
  letter-spacing: -0.28px;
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
  .auth-spec { display: none; }
  .auth-panel { padding: var(--s-xxl) var(--s-xl); }
}
</style>
