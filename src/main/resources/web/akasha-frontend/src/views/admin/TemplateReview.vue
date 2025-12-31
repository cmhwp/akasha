<template>
  <div class="page-container">
    <div class="page-header">
      <h1>模板审核</h1>
      <a-space>
        <a-select v-model="filter" style="width: 160px">
          <a-option value="pending">待审核</a-option>
          <a-option value="approved">已上架</a-option>
          <a-option value="rejected">已驳回</a-option>
          <a-option value="all">全部</a-option>
        </a-select>
        <a-button @click="refresh">刷新</a-button>
      </a-space>
    </div>

    <a-table :data="filtered" :loading="loading" :pagination="false" row-key="id">
      <template #columns>
        <a-table-column title="模板" :width="320">
          <template #cell="{ record }">
            <div class="tpl-name">{{ record.name }}</div>
            <div class="tpl-sub">{{ record.description || '暂无描述' }}</div>
          </template>
        </a-table-column>
        <a-table-column title="创建者" :width="200">
          <template #cell="{ record }">
            {{ record.creatorName || record.createdBy }}
          </template>
        </a-table-column>
        <a-table-column title="状态" :width="140">
          <template #cell="{ record }">
            <a-tag v-if="record.status === 1" color="orange">待审核</a-tag>
            <a-tag v-else-if="record.status === 2" color="green">已上架</a-tag>
            <a-tooltip v-else-if="record.status === 3" :content="record.rejectReason || '已驳回'">
              <a-tag color="red">已驳回</a-tag>
            </a-tooltip>
            <a-tag v-else color="gray">草稿</a-tag>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="220">
          <template #cell="{ record }">
            <a-space>
              <a-button size="small" @click="openPreview(record.id)">查看</a-button>
              <a-button
                size="small"
                type="primary"
                :disabled="record.isSystem || record.status === 2"
                @click="handleApprove(record.id)"
              >
                通过
              </a-button>
              <a-button
                size="small"
                status="danger"
                :disabled="record.isSystem || record.status === 3"
                @click="handleReject(record.id)"
              >
                驳回
              </a-button>
            </a-space>
          </template>
        </a-table-column>
      </template>
    </a-table>

    <a-modal v-model:visible="previewVisible" title="模板预览" :footer="false" :width="900" @cancel="closePreview">
      <a-spin :loading="previewLoading" style="width: 100%">
        <div ref="previewRef" class="preview"></div>
      </a-spin>
    </a-modal>

    <a-modal
      v-model:visible="rejectVisible"
      title="驳回模板"
      :ok-loading="rejecting"
      @ok="submitReject"
      @cancel="resetReject"
    >
      <a-form layout="vertical">
        <a-form-item label="驳回原因（可选）">
          <a-input v-model="rejectReason" placeholder="原因..." />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import Vditor from 'vditor'
import 'vditor/dist/index.css'
import { approveTemplate, rejectTemplate } from '@/api/admin'
import { getTemplate, getTemplates, type Template } from '@/api/template'

const VDITOR_CDN = import.meta.env.VITE_VDITOR_CDN || 'https://cdn.jsdelivr.net/npm/vditor@3.11.2'

const loading = ref(false)
const templates = ref<Template[]>([])
const filter = ref<'pending' | 'approved' | 'rejected' | 'all'>('pending')

const filtered = computed(() => {
  if (filter.value === 'all') return templates.value.filter(t => !t.isSystem)
  const s = filter.value === 'pending' ? 1 : filter.value === 'approved' ? 2 : 3
  return templates.value.filter(t => !t.isSystem && t.status === s)
})

async function refresh() {
  loading.value = true
  try {
    templates.value = await getTemplates()
  } finally {
    loading.value = false
  }
}

onMounted(refresh)

async function handleApprove(id: number) {
  await approveTemplate(id)
  Message.success('已通过')
  await refresh()
}

async function handleReject(id: number) {
  rejectId.value = id
  rejectReason.value = ''
  rejectVisible.value = true
}

const previewVisible = ref(false)
const previewLoading = ref(false)
const previewRef = ref<HTMLDivElement | null>(null)

async function openPreview(id: number) {
  previewVisible.value = true
  previewLoading.value = true
  try {
    const tpl = await getTemplate(id)
    await nextTick()
    if (previewRef.value) {
      previewRef.value.innerHTML = ''
      await Vditor.preview(previewRef.value, tpl.content || '', { cdn: VDITOR_CDN, mode: 'light' })
    }
  } finally {
    previewLoading.value = false
  }
}

function closePreview() {
  previewVisible.value = false
  if (previewRef.value) previewRef.value.innerHTML = ''
}

const rejectVisible = ref(false)
const rejectId = ref<number | null>(null)
const rejectReason = ref('')
const rejecting = ref(false)

function resetReject() {
  rejectVisible.value = false
  rejectId.value = null
  rejectReason.value = ''
}

async function submitReject() {
  if (!rejectId.value) return
  rejecting.value = true
  try {
    await rejectTemplate(rejectId.value, rejectReason.value.trim() || undefined)
    Message.success('已驳回')
    resetReject()
    await refresh()
  } finally {
    rejecting.value = false
  }
}
</script>

<style scoped>
.page-container { max-width: 1200px; margin: 0 auto; padding: 24px; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.page-header h1 { margin: 0; }
.tpl-name { font-weight: 600; color: var(--color-text-1); }
.tpl-sub { font-size: 12px; color: var(--color-text-3); margin-top: 4px; }
.preview { min-height: 320px; padding: 12px 8px; }
</style>
