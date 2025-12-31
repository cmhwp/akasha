<template>
  <div class="page-container">
    <h1>创建空间</h1>
    <a-form :model="form" layout="vertical" @submit="handleSubmit">
      <a-form-item field="name" label="空间名称" required>
        <a-input v-model="form.name" placeholder="请输入空间名称" />
      </a-form-item>
      <a-form-item field="description" label="空间描述">
        <a-textarea v-model="form.description" placeholder="请输入空间描述" />
      </a-form-item>
      <a-form-item>
        <a-space>
          <a-button type="primary" html-type="submit" :loading="loading">创建</a-button>
          <a-button @click="$router.back()">取消</a-button>
        </a-space>
      </a-form-item>
    </a-form>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { createTeam } from '@/api/team'
import { useTeamStore } from '@/stores/team'
import { Message } from '@arco-design/web-vue'

const router = useRouter()
const teamStore = useTeamStore()
const loading = ref(false)
const form = reactive({ name: '', description: '' })

async function handleSubmit() {
  if (!form.name.trim()) return Message.warning('请输入空间名称')
  loading.value = true
  try {
    const team = await createTeam(form)
    teamStore.addTeam(team)
    teamStore.setCurrentTeam(team.id)
    Message.success('创建成功')
    router.push('/app/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.page-container { max-width: 600px; margin: 0 auto; padding: 24px; }
h1 { margin-bottom: 24px; }
</style>
