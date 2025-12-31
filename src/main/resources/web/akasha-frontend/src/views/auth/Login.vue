<template>
  <div class="auth-container">
    <div class="auth-card">
      <div class="auth-header">
        <h1 class="auth-title">Akasha</h1>
        <p class="auth-subtitle">知识库管理系统</p>
      </div>

      <a-form ref="formRef" :model="form" :rules="rules" layout="vertical" @submit="handleSubmit">
        <a-form-item field="username" label="用户名">
          <a-input v-model="form.username" placeholder="请输入用户名" size="large">
            <template #prefix><icon-user /></template>
          </a-input>
        </a-form-item>

        <a-form-item field="password" label="密码">
          <a-input-password v-model="form.password" placeholder="请输入密码" size="large">
            <template #prefix><icon-lock /></template>
          </a-input-password>
        </a-form-item>

        <a-form-item>
          <a-button type="primary" html-type="submit" size="large" long :loading="loading">
            登录
          </a-button>
        </a-form-item>
      </a-form>

      <div class="auth-footer">
        <span>还没有账号？</span>
        <router-link to="/register">立即注册</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { Message } from '@arco-design/web-vue'
import type { FormInstance } from '@arco-design/web-vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名' }],
  password: [{ required: true, message: '请输入密码' }]
}

async function handleSubmit() {
  const errors = await formRef.value?.validate()
  if (errors) return
  loading.value = true
  try {
    await userStore.login(form)
    Message.success('登录成功')
    router.push((route.query.redirect as string) || '/app/spaces')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, var(--akasha-primary-light) 0%, var(--akasha-bg-base) 100%);
}
.auth-card {
  width: 400px;
  padding: 40px;
  background-color: var(--akasha-bg-content);
  border-radius: var(--akasha-radius-lg);
  box-shadow: var(--akasha-shadow-lg);
}
.auth-header { text-align: center; margin-bottom: 32px; }
.auth-title { font-size: 28px; font-weight: 600; color: var(--akasha-primary); margin: 0; }
.auth-subtitle { margin-top: 8px; color: var(--akasha-text-secondary); }
.auth-footer { text-align: center; margin-top: 16px; color: var(--akasha-text-secondary); }
.auth-footer a { margin-left: 4px; }
</style>
