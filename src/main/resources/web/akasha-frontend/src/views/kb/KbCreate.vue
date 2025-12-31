<template>
  <div class="page-container">
    <h1>创建知识库</h1>
    <a-form :model="form" layout="vertical" @submit="handleSubmit">
      <a-form-item field="name" label="知识库名称" required>
        <a-input v-model="form.name" :disabled="!canCreateKb" placeholder="请输入知识库名称" />
      </a-form-item>
      <a-form-item field="description" label="描述">
        <a-textarea v-model="form.description" :disabled="!canCreateKb" placeholder="请输入描述" />
      </a-form-item>
      <a-form-item field="visibility" label="可见性">
        <a-radio-group v-model="form.visibility" :disabled="!canCreateKb">
          <a-radio :value="0">私有</a-radio>
          <a-radio :value="1">团队可见</a-radio>
          <a-radio :value="2">公开</a-radio>
        </a-radio-group>
      </a-form-item>
      <a-form-item>
        <a-space>
          <a-tooltip content="guest 角色无权限创建知识库" :disabled="canCreateKb">
            <a-button type="primary" html-type="submit" :loading="loading" :disabled="!canCreateKb">创建</a-button>
          </a-tooltip>
          <a-button @click="$router.back()">取消</a-button>
        </a-space>
      </a-form-item>
    </a-form>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { createKb } from '@/api/kb'
import { getTeamCapabilities } from '@/api/team'
import { useTeamStore } from '@/stores/team'
import { useKbStore } from '@/stores/kb'
import { Message } from '@arco-design/web-vue'
import type { KbVisibility } from '@/types'

const router = useRouter()
const teamStore = useTeamStore()
const kbStore = useKbStore()
const loading = ref(false)
const form = reactive<{ name: string; description: string; visibility: KbVisibility }>({
  name: '',
  description: '',
  visibility: 1
})

const canCreateKb = ref(false)

onMounted(async () => {
  if (!teamStore.currentTeamId) {
    Message.warning('请先选择空间')
    router.replace('/app/spaces')
    return
  }
  const caps = await getTeamCapabilities(teamStore.currentTeamId)
  canCreateKb.value = !!caps.canCreateKb
  if (!canCreateKb.value) {
    Message.error('当前为 guest 角色，无法创建知识库')
    router.replace('/app/dashboard')
    return
  }
})

async function handleSubmit() {
  if (!form.name.trim()) return Message.warning('请输入知识库名称')
  if (!teamStore.currentTeamId) {
    Message.warning('请先选择空间')
    router.push('/app/spaces')
    return
  }
  if (!canCreateKb.value) return Message.error('无权限创建知识库')
  loading.value = true
  try {
    const kb = await createKb({ ...form, teamId: teamStore.currentTeamId })
    kbStore.addKb(kb)
    Message.success('创建成功')
    router.push(`/app/kb/${kb.id}`)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.page-container { max-width: 600px; margin: 0 auto; padding: 24px; }
h1 { margin-bottom: 24px; }
</style>
