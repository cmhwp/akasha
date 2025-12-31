<template>
  <div class="page-container">
    <div class="page-header">
      <h1>知识库设置</h1>
      <a-button v-if="canManage" status="danger" @click="handleDelete">删除知识库</a-button>
    </div>

    <a-spin :loading="loading" style="width: 100%">
      <a-card v-if="kb" title="基本信息">
        <a-form :model="form" layout="vertical" @submit="handleSubmit">
          <a-form-item field="name" label="知识库名称" required>
            <a-input v-model="form.name" :disabled="!canManage" placeholder="请输入知识库名称" />
          </a-form-item>
          <a-form-item field="description" label="描述">
            <a-textarea v-model="form.description" :disabled="!canManage" placeholder="请输入描述" />
          </a-form-item>
          <a-form-item field="visibility" label="可见性">
            <a-radio-group v-model="form.visibility" :disabled="!canManage">
              <a-radio :value="0">私有</a-radio>
              <a-radio :value="1">团队可见</a-radio>
              <a-radio :value="2">公开</a-radio>
            </a-radio-group>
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
import { deleteKb, getKb, updateKb } from '@/api/kb'
import { getTeamCapabilities } from '@/api/team'
import { useKbStore } from '@/stores/kb'
import { useUserStore } from '@/stores/user'
import type { KnowledgeBase, KbVisibility, TeamCapabilities } from '@/types'

const route = useRoute()
const router = useRouter()
const kbStore = useKbStore()
const userStore = useUserStore()

const kbId = computed(() => Number(route.params.kbId))
const loading = ref(false)
const saving = ref(false)
const kb = ref<KnowledgeBase | null>(null)
const caps = ref<TeamCapabilities | null>(null)
const canManage = computed(() => {
  if (!kb.value) return false
  if (caps.value?.canManageTeam) return true
  return kb.value.createdBy === userStore.userId
})

const form = reactive<{ name: string; description: string; visibility: KbVisibility }>({
  name: '',
  description: '',
  visibility: 1
})

onMounted(async () => {
  loading.value = true
  try {
    const kbDetail = await getKb(kbId.value)
    kb.value = kbDetail

    caps.value = await getTeamCapabilities(kbDetail.teamId)

    if (!canManage.value) {
      Message.error('无权限访问知识库设置')
      router.replace(`/app/kb/${kbId.value}`)
      return
    }

    form.name = kb.value.name
    form.description = kb.value.description || ''
    form.visibility = kb.value.visibility
  } finally {
    loading.value = false
  }
})

async function handleSubmit() {
  if (!form.name.trim()) return Message.warning('请输入知识库名称')
  if (!canManage.value) return Message.error('无权限')
  saving.value = true
  try {
    const updated = await updateKb(kbId.value, {
      name: form.name,
      description: form.description || undefined,
      visibility: form.visibility
    })
    kb.value = updated
    kbStore.updateKb(kbId.value, updated)
    Message.success('保存成功')
  } finally {
    saving.value = false
  }
}

function handleDelete() {
  if (!canManage.value) return Message.error('无权限')
  Modal.confirm({
    title: '确认删除知识库？',
    content: '删除后知识库及其内容将不可访问，请谨慎操作。',
    okButtonProps: { status: 'danger' },
    onOk: async () => {
      await deleteKb(kbId.value)
      kbStore.removeKb(kbId.value)
      Message.success('知识库已删除')
      router.push('/app/dashboard')
    }
  })
}
</script>

<style scoped>
.page-container { max-width: 800px; margin: 0 auto; padding: 24px; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.page-header h1 { margin: 0; }
</style>
