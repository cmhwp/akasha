<template>
  <div class="page-container">
    <h1>账号设置</h1>
    <a-card title="修改密码">
      <a-form :model="form" layout="vertical" @submit="handleSubmit">
        <a-form-item label="当前密码" required>
          <a-input-password v-model="form.oldPassword" placeholder="请输入当前密码" />
        </a-form-item>
        <a-form-item label="新密码" required>
          <a-input-password v-model="form.newPassword" placeholder="请输入新密码" />
        </a-form-item>
        <a-form-item label="确认新密码" required>
          <a-input-password v-model="form.confirmPassword" placeholder="请确认新密码" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" html-type="submit" :loading="loading">修改密码</a-button>
        </a-form-item>
      </a-form>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { changePassword } from '@/api/auth'
import { Message } from '@arco-design/web-vue'

const loading = ref(false)
const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

async function handleSubmit() {
  if (!form.oldPassword || !form.newPassword) return Message.warning('请填写完整')
  if (form.newPassword !== form.confirmPassword) return Message.warning('两次密码输入不一致')
  loading.value = true
  try {
    await changePassword({ oldPassword: form.oldPassword, newPassword: form.newPassword })
    Message.success('密码修改成功')
    form.oldPassword = ''
    form.newPassword = ''
    form.confirmPassword = ''
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.page-container { max-width: 600px; margin: 0 auto; padding: 24px; }
h1 { margin-bottom: 24px; }
</style>
