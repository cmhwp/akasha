<template>
  <div class="page-container">
    <div class="page-header">
      <h1>空间设置</h1>
      <a-space>
        <a-button @click="goMembers">
          <template #icon><icon-user-group /></template>
          成员管理
        </a-button>
        <a-button v-if="caps?.canViewAuditLogs" @click="goAuditLogs">
          <template #icon><icon-list /></template>
          审计日志
        </a-button>
        <a-button v-if="caps?.canDeleteTeam" status="danger" @click="handleDelete">解散空间</a-button>
      </a-space>
    </div>

    <a-spin :loading="loading" style="width: 100%">
      <a-card v-if="team" title="基本信息">
        <a-form :model="form" layout="vertical" @submit="handleSubmit">
          <a-form-item field="name" label="空间名称" required>
            <a-input v-model="form.name" :disabled="!canManage" placeholder="请输入空间名称" />
          </a-form-item>
          <a-form-item field="description" label="空间描述">
            <a-textarea v-model="form.description" :disabled="!canManage" placeholder="请输入空间描述" />
          </a-form-item>
          <a-form-item field="avatar" label="空间头像 (URL)">
            <a-input v-model="form.avatar" :disabled="!canManage" placeholder="https://..." />
          </a-form-item>
          <a-form-item>
            <a-button type="primary" html-type="submit" :loading="saving" :disabled="!canManage">保存</a-button>
          </a-form-item>
        </a-form>
      </a-card>
    </a-spin>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Message, Modal } from '@arco-design/web-vue'
import { deleteTeam, getTeam, getTeamCapabilities, updateTeam } from '@/api/team'
import { useTeamStore } from '@/stores/team'
import type { Team, TeamCapabilities } from '@/types'

const route = useRoute()
const router = useRouter()
const teamStore = useTeamStore()

const teamId = computed(() => Number(route.params.teamId))
const loading = ref(false)
const saving = ref(false)
const team = ref<Team | null>(null)
const caps = ref<TeamCapabilities | null>(null)
const canManage = computed(() => caps.value?.canManageTeam ?? false)

const form = reactive({
  name: '',
  description: '',
  avatar: ''
})

onMounted(async () => {
  loading.value = true
  try {
    const [teamDetail, teamCaps] = await Promise.all([
      getTeam(teamId.value),
      getTeamCapabilities(teamId.value)
    ])
    team.value = teamDetail
    caps.value = teamCaps

    if (!canManage.value) {
      Message.error('无权限访问空间设置')
      router.replace('/app/dashboard')
      return
    }

    form.name = team.value.name
    form.description = team.value.description || ''
    form.avatar = team.value.avatar || ''
  } finally {
    loading.value = false
  }
})

async function handleSubmit() {
  if (!form.name.trim()) return Message.warning('请输入空间名称')
  if (!canManage.value) return Message.error('无权限')
  saving.value = true
  try {
    const updated = await updateTeam(teamId.value, {
      name: form.name,
      description: form.description || undefined,
      avatar: form.avatar || undefined
    })
    team.value = updated
    teamStore.updateTeam(teamId.value, updated)
    Message.success('保存成功')
  } finally {
    saving.value = false
  }
}

function goMembers() {
  router.push(`/app/teams/${teamId.value}/members`)
}

function goAuditLogs() {
  router.push(`/app/teams/${teamId.value}/audit-logs`)
}

function handleDelete() {
  if (!caps.value?.canDeleteTeam) return Message.error('无权限（仅 owner 可解散空间）')
  Modal.confirm({
    title: '确认解散空间？',
    content: '解散后空间及其成员关系将被移除，此操作不可恢复。',
    okButtonProps: { status: 'danger' },
    onOk: async () => {
      await deleteTeam(teamId.value)
      teamStore.removeTeam(teamId.value)
      Message.success('空间已解散')
      router.push('/app/spaces')
    }
  })
}
</script>

<style scoped>
.page-container { max-width: 800px; margin: 0 auto; padding: 24px; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.page-header h1 { margin: 0; }
</style>
