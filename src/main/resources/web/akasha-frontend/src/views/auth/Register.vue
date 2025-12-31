<template>
  <div class="auth-container">
    <div class="auth-card">
      <div class="auth-header">
        <h1 class="auth-title">Akasha</h1>
        <p class="auth-subtitle">创建新账号</p>
      </div>

      <a-form ref="formRef" :model="form" :rules="rules" layout="vertical" @submit="handleSubmit">
        <a-form-item field="username" label="用户名">
          <a-input v-model="form.username" placeholder="请输入用户名 (4-50字符)" size="large">
            <template #prefix><icon-user /></template>
          </a-input>
        </a-form-item>

        <a-form-item field="password" label="密码">
          <a-input-password v-model="form.password" placeholder="请输入密码 (6-50字符)" size="large">
            <template #prefix><icon-lock /></template>
          </a-input-password>
        </a-form-item>

        <a-form-item field="confirmPassword" label="确认密码">
          <a-input-password v-model="form.confirmPassword" placeholder="请再次输入密码" size="large">
            <template #prefix><icon-lock /></template>
          </a-input-password>
        </a-form-item>

        <a-form-item>
          <a-button type="primary" html-type="submit" size="large" long :loading="loading">注册</a-button>
        </a-form-item>
      </a-form>

      <div class="auth-footer">
        <span>已有账号？</span>
        <router-link to="/login">立即登录</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { register } from '@/api/auth'
import { Message } from '@arco-design/web-vue'
import type { FormInstance } from '@arco-design/web-vue'

const router = useRouter()
const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '', password: '', confirmPassword: '' })

const rules = {
  username: [{ required: true, message: '请输入用户名' }, { minLength: 4, maxLength: 50, message: '用户名长度为4-50字符' }],
  password: [{ required: true, message: '请输入密码' }, { minLength: 6, maxLength: 50, message: '密码长度为6-50字符' }],
  confirmPassword: [{ required: true, message: '请确认密码' }, {
    validator: (value: string, callback: (error?: string) => void) => {
      if (value !== form.password) callback('两次输入的密码不一致')
      else callback()
    }
  }]
}

async function handleSubmit() {
  const errors = await formRef.value?.validate()
  if (errors) return
  loading.value = true
  try {
    await register({ username: form.username, password: form.password })
    Message.success('注册成功，请登录')
    router.push('/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-container {
  display: flex; justify-content: center; align-items: center; min-height: 100vh;
  background: linear-gradient(135deg, var(--akasha-primary-light) 0%, var(--akasha-bg-base) 100%);
}
.auth-card { width: 400px; padding: 40px; background-color: var(--akasha-bg-content); border-radius: var(--akasha-radius-lg); box-shadow: var(--akasha-shadow-lg); }
.auth-header { text-align: center; margin-bottom: 32px; }
.auth-title { font-size: 28px; font-weight: 600; color: var(--akasha-primary); margin: 0; }
.auth-subtitle { margin-top: 8px; color: var(--akasha-text-secondary); }
.auth-footer { text-align: center; margin-top: 16px; color: var(--akasha-text-secondary); }
.auth-footer a { margin-left: 4px; }
</style>
