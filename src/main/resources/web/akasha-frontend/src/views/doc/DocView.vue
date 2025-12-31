<template>
  <div class="doc-view">
    <a-spin :loading="loading" style="width: 100%">
      <div v-if="doc" class="doc-layout">
        <div class="doc-main">
          <div class="doc-content">
            <div class="doc-header">
              <div class="doc-header-left">
                <h1>{{ doc.title }}</h1>
                <div class="doc-meta">
                  <a-space>
                    <span class="meta-item">
                      <icon-user />
                      {{ doc.createdBy }}
                    </span>
                    <span class="meta-item">
                      <icon-clock-circle />
                      {{ formatDate(doc.updatedAt || doc.createdAt || '') }}
                    </span>
                    <a-tag v-if="doc.status === 0" color="orange">草稿</a-tag>
                    <a-tag v-else-if="doc.status === 1" color="green">已发布</a-tag>
                    <a-tag v-else color="gray">已归档</a-tag>
                  </a-space>
                </div>
              </div>
              <a-space>
                <a-dropdown trigger="click" @select="handleExport">
                  <a-button>
                    <template #icon><icon-download /></template>
                    导出
                  </a-button>
                  <template #content>
                    <a-doption value="md">Markdown</a-doption>
                    <a-doption value="pdf">PDF</a-doption>
                    <a-doption value="word">Word</a-doption>
                  </template>
                </a-dropdown>
                <a-button type="primary" @click="goEdit">
                  <template #icon><icon-edit /></template>
                  编辑
                </a-button>
                <a-button status="danger" @click="handleDelete">
                  <template #icon><icon-delete /></template>
                  删除
                </a-button>
              </a-space>
            </div>
            <div ref="previewRef" class="doc-body"></div>
          </div>

          <!-- 评论区 -->
          <div class="doc-comments">
            <a-divider />
            <CommentList :key="docId" :doc-id="docId" />
          </div>
        </div>

        <!-- 右侧边栏：在线用户 -->
        <div class="doc-sidebar">
          <a-card title="在线用户" :bordered="false">
            <div v-if="onlineUsers.length === 0" class="empty-users">
              <icon-user />
              <span>暂无其他用户</span>
            </div>
            <div v-else class="online-users">
              <div v-for="user in onlineUsers" :key="user.userId" class="online-user">
                <UserAvatar :text="user.username?.substring(0, 1)" :size="32" />
                <div class="user-info">
                  <div class="user-name">{{ user.username }}</div>
                  <div class="user-status">正在浏览</div>
                </div>
              </div>
            </div>
          </a-card>

          <a-card title="附件" :bordered="false" style="margin-top: 12px">
            <a-spin :loading="attachLoading" style="width: 100%">
              <a-space v-if="attachments.length > 0" direction="vertical" fill>
                <a-link v-for="a in attachments" :key="a.id" :href="a.url" target="_blank">
                  <a-space>
                    <icon-attachment />
                    <span>{{ a.filename }}</span>
                  </a-space>
                </a-link>
              </a-space>
              <a-empty v-else description="暂无附件" />
            </a-spin>
          </a-card>
        </div>
      </div>
    </a-spin>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useDocStore } from '@/stores/doc'
import { useAppStore } from '@/stores/app'
import { formatDate } from '@/utils/format'
import CommentList from '@/components/comment/CommentList.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import { deleteDoc, exportMarkdown, exportPdf, exportWord, getAttachments, getOnlineUsers } from '@/api/doc'
import Vditor from 'vditor'
import 'vditor/dist/index.css'
import { Message, Modal } from '@arco-design/web-vue'
import type { Attachment } from '@/types'
import { ApiError } from '@/api/request'

const route = useRoute()
const router = useRouter()
const docStore = useDocStore()
const appStore = useAppStore()

const VDITOR_CDN = import.meta.env.VITE_VDITOR_CDN || 'https://cdn.jsdelivr.net/npm/vditor@3.11.2'

const loading = ref(true)
const previewRef = ref<HTMLDivElement>()

const doc = computed(() => docStore.currentDoc)
const renderedContent = computed(() => docStore.publishedContent || docStore.draftContent)
const onlineUsers = computed(() => docStore.onlineUsers)

const docId = computed(() => Number(route.params.docId))
const kbId = computed(() => Number(route.params.kbId))

const attachments = ref<Attachment[]>([])
const attachLoading = ref(false)

let onlineTimer: number | null = null

async function fetchAttachments() {
  attachLoading.value = true
  try {
    attachments.value = await getAttachments(docId.value)
  } finally {
    attachLoading.value = false
  }
}

async function loadDocView(targetDocId: number) {
  if (!Number.isFinite(targetDocId) || targetDocId <= 0) return

  if (onlineTimer != null) {
    window.clearInterval(onlineTimer)
    onlineTimer = null
  }

  // Reset per-doc view state to avoid showing stale data during route switches.
  attachments.value = []
  docStore.setOnlineUsers([])

  loading.value = true
  try {
    await docStore.fetchDoc(targetDocId)
    if (docStore.currentDoc?.status === 1) {
      await docStore.loadPublished(targetDocId)
    } else {
      try {
        await docStore.loadDraft(targetDocId)
      } catch (e: any) {
        if (e instanceof ApiError && e.code === 1302) {
          Message.error('无权限查看草稿内容')
        } else {
          throw e
        }
      }
    }
    await fetchAttachments()
    // 仅轮询在线用户，不主动启用 WS（WS 由编辑页按需握手开启）
    const refresh = async () => {
      const users = await getOnlineUsers(targetDocId)
      docStore.setOnlineUsers(users)
    }
    await refresh()
    onlineTimer = window.setInterval(refresh, 6000)
  } finally {
    loading.value = false
  }
}

onUnmounted(() => {
  if (onlineTimer != null) {
    window.clearInterval(onlineTimer)
    onlineTimer = null
  }
})

function goEdit() {
  router.push(`/app/kb/${kbId.value}/doc/${docId.value}/edit`)
}

function handleDelete() {
  Modal.confirm({
    title: '确认删除文档？',
    content: doc.value?.title || '文档',
    okButtonProps: { status: 'danger' },
    onOk: async () => {
      await deleteDoc(docId.value)
      Message.success('文档已删除')
      router.push(`/app/kb/${kbId.value}`)
    }
  })
}

function safeFilename(name: string) {
  return (name || 'document')
    .replace(/[\\/:*?"<>|]+/g, '_')
    .replace(/\s+/g, ' ')
    .trim()
}

async function handleExport(value: string | number | Record<string, any> | undefined) {
  const title = safeFilename(doc.value?.title || `doc-${docId.value}`)
  if (value === 'md') return exportMarkdown(docId.value, `${title}.md`)
  if (value === 'pdf') return exportPdf(docId.value, `${title}.pdf`)
  if (value === 'word') return exportWord(docId.value, `${title}.docx`)
}

watch(
  docId,
  async (id) => {
    await loadDocView(id)
  },
  { immediate: true }
)

watch(
  renderedContent,
  async (md) => {
    if (!previewRef.value) return
    previewRef.value.innerHTML = ''
    await Vditor.preview(previewRef.value, md || '', { cdn: VDITOR_CDN, mode: appStore.isDark ? 'dark' : 'light' })
  },
  { immediate: true }
)
</script>

<style scoped>
.doc-view {
  padding: 24px;
  max-width: 1400px;
  margin: 0 auto;
}

.doc-layout {
  display: flex;
  gap: 24px;
}

.doc-main {
  flex: 1;
  min-width: 0;
}

.doc-content {
  background: var(--akasha-bg-card);
  border-radius: 8px;
  padding: 32px;
}

.doc-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 32px;
  padding-bottom: 24px;
  border-bottom: 1px solid var(--akasha-border-light);
}

.doc-header-left {
  flex: 1;
}

.doc-header h1 {
  margin: 0 0 12px 0;
  font-size: 32px;
  font-weight: 600;
  color: var(--akasha-text-title);
}

.doc-meta {
  display: flex;
  align-items: center;
  gap: 16px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: var(--akasha-text-secondary);
}

.doc-body {
  line-height: 1.8;
  font-size: 16px;
  color: var(--akasha-text-body);
}

.doc-comments {
  margin-top: 48px;
  background: var(--akasha-bg-card);
  border-radius: 8px;
  padding: 32px;
}

.doc-sidebar {
  width: 280px;
  flex-shrink: 0;
}

.empty-users {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 24px;
  color: var(--akasha-text-secondary);
  font-size: 14px;
}

.online-users {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.online-user {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px;
  border-radius: 6px;
  transition: background 0.2s;
}

.online-user:hover {
  background: var(--akasha-bg-hover);
}

.user-info {
  flex: 1;
  min-width: 0;
}

.user-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--akasha-text-title);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-status {
  font-size: 12px;
  color: var(--akasha-text-secondary);
}

@media (max-width: 1024px) {
  .doc-layout {
    flex-direction: column;
  }

  .doc-sidebar {
    width: 100%;
  }
}
</style>
