<template>
  <div class="doc-edit">
    <div class="edit-header">
      <a-input
        v-model="title"
        placeholder="请输入标题"
        class="title-input"
        :disabled="!canEditDoc"
        @change="handleTitleChange"
      />
      <a-space>
        <a-tag v-if="collab.wsEnabled && !collab.connected" color="red">
          协作断线 <span v-if="collab.ws.connecting">· 重连中…</span>
        </a-tag>
        <a-tag v-else-if="collab.wsEnabled && collab.connected" color="green">协作已连接</a-tag>
        <a-tag v-if="!canManageDoc" color="gray">当前为编辑者（无发布/删除/协作者管理权限）</a-tag>

        <a-button type="text" :disabled="!canEditDoc" @click="ai.visible = true">AI</a-button>
        <!-- 在线用户指示器 -->
        <a-tooltip v-if="onlineUsers.length > 0" content="点击查看在线用户">
          <a-badge :count="onlineUsers.length" :offset="[-5, 5]">
            <a-button type="text" @click="showOnlineUsers = !showOnlineUsers">
              <template #icon><icon-user-group /></template>
            </a-button>
          </a-badge>
        </a-tooltip>

        <!-- 附件 -->
        <a-button type="text" @click="openAttachments">
          <template #icon><icon-attachment /></template>
          附件
        </a-button>

        <!-- 协作者 -->
        <a-tooltip content="需要文档管理权限" :disabled="canManageDoc">
          <a-button type="text" :disabled="!canManageDoc" @click="openPermissions">
            <template #icon><icon-user-add /></template>
            协作者
          </a-button>
        </a-tooltip>

        <a-tag v-if="saving" color="blue">保存中...</a-tag>
        <a-tag v-else-if="isDirty" color="orange">未保存</a-tag>
        <a-tag v-else color="green">已保存</a-tag>
        <a-button @click="handleSave" :loading="saving" :disabled="!canEditDoc">保存</a-button>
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
        <a-tooltip content="需要文档管理权限" :disabled="canManageDoc">
          <a-button status="danger" :disabled="!canManageDoc" @click="handleDelete">
            <template #icon><icon-delete /></template>
            删除
          </a-button>
        </a-tooltip>
        <a-tooltip content="需要文档管理权限" :disabled="canManageDoc">
          <a-button type="primary" :disabled="!canManageDoc" @click="handlePublish">发布</a-button>
        </a-tooltip>
      </a-space>
    </div>

    <div ref="wrapperRef" class="editor-wrapper">
      <div ref="editorRef" class="editor-container"></div>
      <div class="cursor-layer" aria-hidden="true">
        <div
          v-for="(s, idx) in selectionMarkers"
          :key="`sel-${s.userId}-${idx}`"
          class="remote-selection"
          :style="{
            top: `${s.top}px`,
            left: `${s.left}px`,
            width: `${s.width}px`,
            height: `${s.height}px`,
            background: s.color
          }"
        ></div>
        <div
          v-for="m in cursorMarkers"
          :key="m.userId"
          class="remote-cursor"
          :style="{ top: `${m.top}px`, left: `${m.left}px`, height: `${m.height}px`, background: m.color }"
        >
          <div class="remote-cursor-label" :style="{ background: m.color }">
            {{ m.label }}
          </div>
        </div>
      </div>
      <div v-if="debugEnabled" class="debug-panel">
        <div class="debug-title">Collab Debug</div>
        <div class="debug-row">mode: {{ collab.mode }}</div>
        <div class="debug-row">wsEnabled: {{ collab.wsEnabled }}</div>
        <div class="debug-row">connected: {{ collab.connected }}</div>
        <div class="debug-row">wsUrl: {{ collab.wsUrl }}</div>
        <div class="debug-row">onlineUsers: {{ onlineUsers.length }}</div>
        <div class="debug-row">cursorMarkers: {{ cursorMarkers.length }}</div>
        <div class="debug-row">editableFound: {{ debugState.editableFound }}</div>
        <div class="debug-row">editorReady: {{ debugState.editorReady }}</div>
        <div class="debug-row">last: {{ debugState.lastEvent }}</div>
      </div>

      <!-- 在线用户浮窗 -->
      <transition name="slide-fade">
        <div v-if="showOnlineUsers && onlineUsers.length > 0" class="online-users-panel">
          <div class="panel-header">
            <span class="panel-title">在线用户 ({{ onlineUsers.length }})</span>
            <a-button type="text" size="mini" @click="showOnlineUsers = false">
              <template #icon><icon-close /></template>
            </a-button>
          </div>
          <div class="panel-body">
            <div v-for="user in onlineUsers" :key="user.userId" class="online-user-item">
              <UserAvatar :text="user.username?.substring(0, 1)" :size="24" />
              <div class="user-name">{{ user.username }}</div>
              <a-space size="mini">
                <a-tag v-if="permissionLabelForUser(user.userId)" size="small" color="gray">
                  {{ permissionLabelForUser(user.userId) }}
                </a-tag>
                <a-tag v-if="isUserActive(user.userId)" size="small" color="orange">编辑中</a-tag>
                <a-tag v-if="user.cursor?.offset != null" size="small" color="blue">光标</a-tag>
                <a-tag v-else-if="user.cursor?.line != null && user.cursor?.column != null" size="small" color="blue">
                  光标 {{ user.cursor.line }}:{{ user.cursor.column }}
                </a-tag>
                <a-tag v-else color="green" size="small">在线</a-tag>
              </a-space>
            </div>
          </div>
        </div>
      </transition>
    </div>

    <!-- 协作者管理 -->
    <a-modal
      v-model:visible="permVisible"
      title="协作者"
      :footer="false"
      @cancel="permVisible = false"
      :width="640"
    >
      <a-space direction="vertical" fill style="width: 100%">
        <a-card title="邀请协作者" :bordered="false">
          <a-form :model="addPermForm" layout="inline">
            <a-form-item label="用户名" required>
              <a-input v-model="addPermForm.userIdText" placeholder="例如：chen" style="width: 180px" />
            </a-form-item>
            <a-form-item label="权限" required>
              <a-select v-model="addPermForm.permission" style="width: 140px">
                <a-option :value="1">只读</a-option>
                <a-option :value="2">可编辑</a-option>
                <a-option :value="3">可管理</a-option>
              </a-select>
            </a-form-item>
            <a-form-item>
              <a-button type="primary" :loading="addingPerm" @click="submitAddPermission">邀请</a-button>
            </a-form-item>
          </a-form>
        </a-card>

        <a-card title="协作者列表" :bordered="false">
          <a-table :data="permissions" :loading="permLoading" row-key="id" :pagination="false">
            <template #columns>
              <a-table-column title="用户" :width="240">
                <template #cell="{ record }">
                  <a-space>
                    <UserAvatar :text="(record.nickname || record.username || 'U').substring(0, 1)" :size="28" />
                    <div style="display:flex;flex-direction:column;min-width:0">
                      <div style="font-weight:500;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">
                        {{ record.nickname || record.username }}
                      </div>
                      <div style="font-size:12px;color:var(--akasha-text-secondary)">
                        {{ record.username }}
                      </div>
                    </div>
                  </a-space>
                </template>
              </a-table-column>
              <a-table-column title="权限" :width="180">
                <template #cell="{ record }">
                  <a-select
                    v-model="record.permission"
                    style="width: 160px"
                    @change="() => updatePermissionLevel(record.id, record.permission as number)"
                  >
                    <a-option :value="1">只读</a-option>
                    <a-option :value="2">可编辑</a-option>
                    <a-option :value="3">可管理</a-option>
                  </a-select>
                </template>
              </a-table-column>
              <a-table-column title="操作" :width="120">
                <template #cell="{ record }">
                  <a-button status="danger" size="small" @click="removePermissionRow(record.id)">移除</a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </a-card>
      </a-space>
    </a-modal>

    <!-- 附件管理 -->
    <a-modal
      v-model:visible="attachVisible"
      title="附件"
      :footer="false"
      @cancel="attachVisible = false"
      :width="720"
    >
      <a-space direction="vertical" fill style="width: 100%">
        <a-upload :show-file-list="false" :custom-request="handleAttachmentUpload">
          <a-button type="primary" :loading="attachUploading">
            <template #icon><icon-plus /></template>
            上传附件
          </a-button>
        </a-upload>

        <a-spin :loading="attachLoading" style="width: 100%">
          <a-table :data="attachments" :pagination="false" row-key="id">
            <template #columns>
              <a-table-column title="文件名">
                <template #cell="{ record }">
                  <a-space>
                    <icon-file />
                    <a-link :href="record.url" target="_blank">{{ record.filename }}</a-link>
                  </a-space>
                </template>
              </a-table-column>
              <a-table-column title="大小" :width="120">
                <template #cell="{ record }">
                  {{ formatFileSize(record.fileSize) }}
                </template>
              </a-table-column>
              <a-table-column title="操作" :width="160">
                <template #cell="{ record }">
                  <a-button size="small" type="text" @click="insertAttachmentLink(record)">插入</a-button>
                  <a-button size="small" type="text" status="danger" @click="removeAttachment(record)">删除</a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
          <a-empty v-if="!attachLoading && attachments.length === 0" description="暂无附件" />
        </a-spin>
      </a-space>
    </a-modal>

    <a-drawer v-model:visible="ai.visible" width="420px" title="AI 助手" :mask-closable="false">
      <a-space direction="vertical" fill>
        <a-alert
          type="warning"
          show-icon
          :closable="false"
          title="安全提示"
          content="AI Key 只放后端环境变量（KIMI_API_KEY），不要写进前端代码或发到群里。"
        />

        <a-form :model="ai.form" layout="vertical">
          <a-form-item label="功能">
            <a-select v-model="ai.form.task" :disabled="ai.loading">
              <a-option value="CONTINUE">续写</a-option>
              <a-option value="REWRITE">改写</a-option>
              <a-option value="POLISH">润色</a-option>
              <a-option value="SUMMARY">总结</a-option>
              <a-option value="TRANSLATE">翻译</a-option>
              <a-option value="TITLE">标题生成</a-option>
              <a-option value="OUTLINE">大纲生成</a-option>
              <a-option value="EXPLAIN">解释选中文本</a-option>
              <a-option value="KEYPOINTS">选中文本要点</a-option>
              <a-option value="QA_CITE">问答（含引用）</a-option>
            </a-select>
          </a-form-item>

          <a-form-item v-if="ai.form.task === 'TRANSLATE'" label="目标语言">
            <a-input v-model="ai.form.targetLang" placeholder="例如：中文 / English / 日本語" />
          </a-form-item>

          <a-form-item v-if="ai.form.task === 'QA_CITE'" label="问题" required>
            <a-textarea v-model="ai.form.prompt" placeholder="请输入你要问的问题" :auto-size="{ minRows: 2, maxRows: 6 }" />
          </a-form-item>
          <a-form-item v-else label="额外要求（可选）">
            <a-textarea v-model="ai.form.prompt" placeholder="例如：更正式 / 更简短 / 面向新人" :auto-size="{ minRows: 2, maxRows: 6 }" />
          </a-form-item>
        </a-form>

        <a-space>
          <a-button :loading="ai.loading" type="primary" :disabled="!canEditDoc" @click="runAi">生成</a-button>
          <a-button :disabled="ai.loading" @click="insertToc">一键目录（本地）</a-button>
          <a-button :disabled="ai.loading" @click="copyAiOutput">复制结果</a-button>
        </a-space>

        <a-divider />

        <a-form layout="vertical">
          <a-form-item label="选中文本（用于解释/要点/改写/润色更准确）">
            <a-textarea :model-value="ai.selection || ''" readonly :auto-size="{ minRows: 2, maxRows: 6 }" />
          </a-form-item>
          <a-form-item label="生成结果">
            <a-textarea v-model="ai.output" :auto-size="{ minRows: 6, maxRows: 16 }" />
          </a-form-item>
        </a-form>

        <a-space>
          <a-button type="outline" :disabled="!ai.output" @click="insertAiOutputAtCursor">插入到光标</a-button>
          <a-button type="outline" :disabled="!ai.output" @click="appendAiOutputToEnd">追加到文末</a-button>
          <a-button status="warning" :disabled="!ai.output" @click="replaceDocWithAiOutput">替换全文</a-button>
        </a-space>

        <a-card v-if="ai.citations.length > 0" title="引用定位（QA）" :bordered="false">
          <a-space direction="vertical" fill>
            <a-alert :closable="false" type="info" show-icon content="引用 start/end 是基于当前 Markdown 字符串的索引（0-based）。" />
            <div v-for="(c, idx) in ai.citations" :key="idx" class="ai-cite">
              <div class="ai-cite-meta">#{{ idx + 1 }} <span v-if="typeof c.start === 'number'">({{ c.start }}-{{ c.end }})</span></div>
              <div class="ai-cite-quote">{{ c.quote }}</div>
            </div>
          </a-space>
        </a-card>
      </a-space>
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, reactive, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useDocStore } from '@/stores/doc'
import { useCollab } from '@/composables/useCollab'
import { addPermission, deleteAttachment, deleteDoc, exportMarkdown, exportPdf, exportWord, getAttachments, getPermissions, publishDoc, removePermission, updatePermission, uploadAttachment } from '@/api/doc'
import { runDocAi, type AiDocCitation, type AiDocTask } from '@/api/ai'
import { Message, Modal } from '@arco-design/web-vue'
import { useDebounceFn, useEventListener } from '@vueuse/core'
import UserAvatar from '@/components/common/UserAvatar.vue'
import Vditor from 'vditor'
import 'vditor/dist/index.css'
import type { Attachment, DocPermission, PermissionLevel, TeamCapabilities } from '@/types'
import { ApiError } from '@/api/request'
import { useUserStore } from '@/stores/user'
import { resolveUser } from '@/api/user'
import { getKb } from '@/api/kb'
import { getTeamCapabilities } from '@/api/team'
import { apply as applyOt, compose as composeOt, fromDiff as otFromDiff, isEmpty as otIsEmpty, transform as transformOt, type TextOp } from '@/utils/textOt'

const route = useRoute()
const router = useRouter()
const docStore = useDocStore()
const userStore = useUserStore()

const debugEnabled = computed(() => route.query.debug === '1' || route.query.debug === 'true')
function dbg(...args: any[]) {
  if (!debugEnabled.value) return
  // console.debug is hidden unless "Verbose" is enabled in DevTools.
  // eslint-disable-next-line no-console
  console.log('[collab]', ...args)
  debugState.lastEvent = args.map(a => (typeof a === 'string' ? a : '')).filter(Boolean).join(' ') || 'event'
}

const VDITOR_CDN = import.meta.env.VITE_VDITOR_CDN || 'https://cdn.jsdelivr.net/npm/vditor@3.11.2'

const editorRef = ref<HTMLElement>()
const wrapperRef = ref<HTMLElement>()
const title = ref('')
const showOnlineUsers = ref(false)
let vditor: Vditor | null = null

const docId = computed(() => Number(route.params.docId))
const kbId = computed(() => Number(route.params.kbId))
const saving = computed(() => docStore.saving)
const isDirty = computed(() => docStore.isDirty)
const onlineUsers = computed(() => docStore.onlineUsers)

const teamCaps = ref<TeamCapabilities | null>(null)
const myDocPermission = computed<PermissionLevel | null>(() => {
  const me = permissions.value.find(p => p.userId === userStore.userId)
  return (me?.permission as PermissionLevel) || null
})

const canEditDoc = computed(() => {
  if (teamCaps.value?.canManageTeam) return true
  if (docStore.currentDoc?.createdBy === userStore.userId) return true
  return (myDocPermission.value ?? 0) >= 2
})

const canManageDoc = computed(() => {
  if (teamCaps.value?.canManageTeam) return true
  if (docStore.currentDoc?.createdBy === userStore.userId) return true
  return (myDocPermission.value ?? 0) >= 3
})

const ai = reactive<{
  visible: boolean
  loading: boolean
  selection: string
  output: string
  citations: AiDocCitation[]
  form: { task: AiDocTask; prompt: string; targetLang: string }
}>({
  visible: false,
  loading: false,
  selection: '',
  output: '',
  citations: [],
  form: { task: 'CONTINUE', prompt: '', targetLang: '中文' }
})

function getSelectedTextForAi() {
  try {
    const editable = editableEl.value
    if (!editable) return ''
    const sel = window.getSelection()
    if (!sel || sel.rangeCount === 0) return ''
    const r = sel.getRangeAt(0)
    if (!isInEditable(editable, r.startContainer) && !isInEditable(editable, r.endContainer)) return ''
    return (sel.toString() || '').trim()
  } catch {
    return ''
  }
}

async function runAi() {
  if (!vditor) return
  ai.selection = getSelectedTextForAi()
  const docContent = vditor.getValue() || ''

  if ((ai.form.task === 'EXPLAIN' || ai.form.task === 'KEYPOINTS') && !ai.selection) {
    Message.warning('请先在编辑器中选中文本')
    return
  }
  if (ai.form.task === 'QA_CITE' && !ai.form.prompt.trim()) {
    Message.warning('请输入问题')
    return
  }

  ai.loading = true
  try {
    const res = await runDocAi(docId.value, {
      task: ai.form.task,
      docContent,
      selection: ai.selection || undefined,
      prompt: ai.form.prompt || undefined,
      targetLang: ai.form.task === 'TRANSLATE' ? ai.form.targetLang : undefined
    })
    ai.output = (res?.output || '').trim()
    ai.citations = Array.isArray(res?.citations) ? (res.citations as AiDocCitation[]) : []
  } catch (e: any) {
    if (e instanceof ApiError) {
      Message.error(e.message || 'AI 请求失败')
    } else {
      Message.error('AI 请求失败')
    }
  } finally {
    ai.loading = false
  }
}

async function copyAiOutput() {
  if (!ai.output) return Message.warning('暂无结果')
  try {
    await navigator.clipboard.writeText(ai.output)
    Message.success('已复制')
  } catch {
    Message.warning('复制失败，请手动复制')
  }
}

function insertAiOutputAtCursor() {
  if (!vditor) return
  if (!ai.output) return Message.warning('暂无结果')
  vditor.insertValue(ai.output + '\n')
  Message.success('已插入到光标处')
}

function appendAiOutputToEnd() {
  if (!vditor) return
  if (!ai.output) return Message.warning('暂无结果')
  const cur = vditor.getValue() || ''
  const next = (cur.endsWith('\n') ? cur : cur + '\n') + ai.output + '\n'
  vditor.setValue(next)
  docStore.updateContent(next)
  Message.success('已追加到文末')
}

function replaceDocWithAiOutput() {
  if (!vditor) return
  if (!ai.output) return Message.warning('暂无结果')
  Modal.confirm({
    title: '确认替换全文？',
    content: '将用 AI 结果替换当前文档内容（可先复制结果备份）。',
    onOk: () => {
      vditor?.setValue(ai.output)
      docStore.updateContent(ai.output)
      Message.success('已替换')
    }
  })
}

function insertToc() {
  if (!vditor) return
  const md = vditor.getValue() || ''
  const lines = md.split(/\r?\n/)
  const toc: string[] = []
  for (const line of lines) {
    const m = /^(#{1,6})\s+(.+?)\s*$/.exec(line)
    if (!m) continue
    const level = (m[1] || '').length
    const text = (m[2] || '').replace(/\s+#.*$/, '').trim()
    if (!text) continue
    const indent = '  '.repeat(Math.max(0, level - 1))
    toc.push(`${indent}- ${text}`)
  }
  if (toc.length === 0) {
    Message.warning('未检测到标题（# 标题）')
    return
  }
  vditor.insertValue(`\n## 目录\n\n${toc.join('\n')}\n\n`)
  Message.success('已插入目录')
}

// 协作会话 UI：用于展示“编辑中”
const userActivity = reactive<Record<number, number>>({})
const activityNow = ref(Date.now())
let activityTimer: number | null = null

function markUserActive(userId: number) {
  userActivity[userId] = Date.now()
  activityNow.value = Date.now()
}

function isUserActive(userId: number) {
  const last = userActivity[userId]
  if (!last) return false
  return activityNow.value - last <= 1500
}

type CursorMarker = {
  userId: number
  top: number
  left: number
  height: number
  color: string
  label: string
}
const cursorMarkers = ref<CursorMarker[]>([])

type SelectionMarker = {
  userId: number
  top: number
  left: number
  width: number
  height: number
  color: string
}
const selectionMarkers = ref<SelectionMarker[]>([])
const editorReady = ref(false)
const editableEl = ref<HTMLElement | null>(null)
const debugState = reactive<{ editableFound: boolean; editorReady: boolean; lastEvent: string }>({
  editableFound: false,
  editorReady: false,
  lastEvent: ''
})

// 协作握手 (按需启用 WS)
const collab = useCollab(docId)
const applyingRemote = ref(false)
const wsSubs = reactive<{ sync?: any; op?: any; cursor?: any; selection?: any }>({})

const clientId = (() => {
  const key = 'akasha:collab:clientId'
  try {
    const existing = localStorage.getItem(key)
    if (existing) return existing
    const id = (crypto as any)?.randomUUID ? (crypto as any).randomUUID() : `c_${Date.now()}_${Math.random().toString(16).slice(2)}`
    localStorage.setItem(key, id)
    return id
  } catch {
    return `c_${Date.now()}_${Math.random().toString(16).slice(2)}`
  }
})()

let nextSeq = 1
const shadowContent = ref<string>('') // server doc at shadowRevision
const shadowRevision = ref<number>(1)
let outstanding: TextOp = [] // sent, waiting for echo
let outstandingSeq: number | null = null
let buffer: TextOp = [] // local edits after outstanding

function recomputeLocalView() {
  const base = applyOt(shadowContent.value, outstanding)
  return applyOt(base, buffer)
}

function setEditorValueSafely(value: string) {
  if (!vditor) return
  applyingRemote.value = true
  vditor.setValue(value)
  applyingRemote.value = false
}

function trySendOutstanding() {
  if (!collab.wsEnabled.value || !collab.connected.value) return
  if (outstandingSeq != null) return
  if (otIsEmpty(buffer)) return

  outstanding = buffer
  buffer = []
  outstandingSeq = nextSeq++
  const baseRevision = shadowRevision.value

  collab.ws.publish(`/app/doc/${docId.value}/op`, {
    type: 'OP',
    baseRevision,
    clientId,
    seq: outstandingSeq,
    ops: outstanding
  })
  dbg('op send', { baseRevision, seq: outstandingSeq })
}

const permVisible = ref(false)
const permLoading = ref(false)
const permissions = ref<DocPermission[]>([])
const addingPerm = ref(false)
const addPermForm = reactive<{ userIdText: string; permission: PermissionLevel }>({
  userIdText: '',
  permission: 2
})

async function openPermissions() {
  if (!canManageDoc.value) {
    Message.error('需要文档管理权限')
    return
  }
  permVisible.value = true
  await fetchPermissions()
}

async function fetchPermissions() {
  permLoading.value = true
  try {
    permissions.value = await getPermissions(docId.value)
  } finally {
    permLoading.value = false
  }
}

function permissionLabelForUser(userId: number) {
  const p = permissions.value.find(x => x.userId === userId)
  if (!p) return null
  if (p.permission === 3) return '管理'
  if (p.permission === 2) return '编辑'
  return '只读'
}

async function submitAddPermission() {
  if (!canManageDoc.value) return Message.error('需要文档管理权限')
  const username = addPermForm.userIdText.trim()
  if (!username) return Message.warning('请输入用户名')
  const u = await resolveUser(username)
  if (!u?.id) return Message.error('未找到该用户名')
  const userId = Number(u.id)
  addingPerm.value = true
  try {
    await addPermission(docId.value, { userId, permission: addPermForm.permission })
    Message.success('已邀请')
    addPermForm.userIdText = ''
    await fetchPermissions()
  } finally {
    addingPerm.value = false
  }
}

async function updatePermissionLevel(permissionId: number, permission: number) {
  if (!canManageDoc.value) return Message.error('需要文档管理权限')
  await updatePermission(permissionId, permission)
  Message.success('已更新')
  await fetchPermissions()
}

async function removePermissionRow(permissionId: number) {
  if (!canManageDoc.value) return Message.error('需要文档管理权限')
  await removePermission(permissionId)
  Message.success('已移除')
  await fetchPermissions()
}

// ============ 附件 ============
const attachVisible = ref(false)
const attachLoading = ref(false)
const attachUploading = ref(false)
const attachments = ref<Attachment[]>([])

async function fetchAttachments() {
  attachLoading.value = true
  try {
    attachments.value = await getAttachments(docId.value)
  } finally {
    attachLoading.value = false
  }
}

async function openAttachments() {
  attachVisible.value = true
  await fetchAttachments()
}

function formatFileSize(bytes: number) {
  if (!Number.isFinite(bytes) || bytes <= 0) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  let size = bytes
  let u = 0
  while (size >= 1024 && u < units.length - 1) {
    size /= 1024
    u += 1
  }
  return `${size.toFixed(size >= 10 || u === 0 ? 0 : 1)} ${units[u]}`
}

function isImage(mimeType: string) {
  return /^image\//.test(mimeType || '')
}

function insertAttachmentLink(att: Attachment) {
  if (!vditor) return
  const snippet = isImage(att.mimeType)
    ? `![${att.filename}](${att.url})\n`
    : `[${att.filename}](${att.url})\n`
  vditor.insertValue(snippet)
  Message.success('已插入到编辑器')
}

async function removeAttachment(att: Attachment) {
  Modal.confirm({
    title: '确认删除附件？',
    content: att.filename,
    okButtonProps: { status: 'danger' },
    onOk: async () => {
      await deleteAttachment(att.id)
      Message.success('已删除')
      await fetchAttachments()
    }
  })
}

async function handleAttachmentUpload(option: any) {
  const file: File | undefined = option?.fileItem?.file
  if (!file) return
  attachUploading.value = true
  try {
    await uploadAttachment(docId.value, file, (p) => option?.onProgress?.(p / 100))
    Message.success('上传成功')
    option?.onSuccess?.()
    await fetchAttachments()
  } catch (e: any) {
    option?.onError?.(e)
  } finally {
    attachUploading.value = false
  }
}

const autoSave = useDebounceFn(async () => {
  if (docStore.isDirty && vditor) {
    try {
      await docStore.saveDraft(vditor.getValue(), title.value)
    } catch (e: any) {
      if (e instanceof ApiError && e.code === 1301) {
        await handleVersionConflict()
        return
      }
      throw e
    }
  }
}, 3000)

function handleTitleChange() {
  docStore.updateTitle(title.value)
  if (!collab.wsEnabled.value) autoSave()
}

async function handleSave() {
  if (vditor) {
    try {
      await docStore.saveDraft(vditor.getValue(), title.value)
      Message.success('保存成功')
    } catch (e: any) {
      if (e instanceof ApiError && e.code === 1301) {
        await handleVersionConflict()
        return
      }
      throw e
    }
  }
}

async function handlePublish() {
  if (vditor) {
    try {
      await docStore.saveDraft(vditor.getValue(), title.value)
      await publishDoc(docId.value)
      Message.success('发布成功')
      router.push(`/app/kb/${kbId.value}/doc/${docId.value}`)
    } catch (e: any) {
      if (e instanceof ApiError && e.code === 1301) {
        await handleVersionConflict()
        return
      }
      throw e
    }
  }
}

async function handleVersionConflict() {
  if (!vditor) return
  const local = vditor.getValue()

  await new Promise<void>((resolve) => {
    Modal.confirm({
      title: '文档版本冲突',
      content: '文档已被他人修改，是否加载最新草稿并覆盖当前内容？（建议先复制当前内容备份）',
      okText: '加载最新草稿',
      cancelText: '取消',
      onOk: async () => {
        try {
          if (local) {
            try {
              await navigator.clipboard.writeText(local)
              Message.info('已复制当前内容到剪贴板')
            } catch {
              // ignore
            }
          }
          await docStore.loadDraft(docId.value)
          title.value = docStore.currentDoc?.title || title.value
          vditor?.setValue(docStore.draftContent || '')
          Message.success('已加载最新草稿')
        } finally {
          resolve()
        }
      },
      onCancel: () => resolve()
    })
  })
}

function handleDelete() {
  Modal.confirm({
    title: '确认删除文档？',
    content: title.value || '文档',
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
  const t = safeFilename(title.value || `doc-${docId.value}`)
  if (value === 'md') return exportMarkdown(docId.value, `${t}.md`)
  if (value === 'pdf') return exportPdf(docId.value, `${t}.pdf`)
  if (value === 'word') return exportWord(docId.value, `${t}.docx`)
}

onMounted(async () => {
  await docStore.fetchDoc(docId.value)
  try {
    await docStore.loadDraft(docId.value)
  } catch (e: any) {
    if (e instanceof ApiError && e.code === 1302) {
      Message.error('没有文档编辑权限')
      router.replace(`/app/doc/${docId.value}`)
      return
    }
    throw e
  }
  title.value = docStore.currentDoc?.title || ''
  // 获取 team capabilities（用于按钮权限控制）
  try {
    const kb = await getKb(kbId.value)
    teamCaps.value = await getTeamCapabilities(kb.teamId)
  } catch {
    // ignore
  }
  // 预加载协作者权限，用于在线用户浮窗标注权限
  fetchPermissions().catch(() => {})

  if (activityTimer == null) {
    activityTimer = window.setInterval(() => {
      activityNow.value = Date.now()
    }, 800)
  }

  vditor = new Vditor(editorRef.value!, {
    height: 'calc(100vh - 120px)',
    mode: 'ir',
    placeholder: '开始编写...',
    cdn: VDITOR_CDN,
    upload: {
      multiple: true,
      handler: async (files) => {
        const errFiles: string[] = []
        const succMap: Record<string, string> = {}
        for (const f of files) {
          try {
            const att = await uploadAttachment(docId.value, f)
            succMap[f.name] = att.url
          } catch {
            errFiles.push(f.name)
          }
        }
        await fetchAttachments()
        return JSON.stringify({ msg: '', code: 0, data: { errFiles, succMap } })
      }
    },
    cache: { enable: false },
    input: (value) => {
      docStore.updateContent(value)
      if (!applyingRemote.value && collab.wsEnabled.value) {
        const current = recomputeLocalView()
        const op = otFromDiff(current, value)
        if (!otIsEmpty(op)) {
          buffer = composeOt(buffer, op)
          // local apply immediately by setting to typed value (already), then attempt to send
          trySendOutstanding()
        }
        scheduleUpdateCursorMarkersNextFrame()
        return
      }
      autoSave()
      scheduleUpdateCursorMarkersNextFrame()
    },
    after: () => {
      vditor?.setValue(docStore.draftContent)
      editorReady.value = true
      debugState.editorReady = true
      shadowContent.value = docStore.draftContent || ''
      shadowRevision.value = docStore.version
      scheduleUpdateCursorMarkersNextFrame()
    }
  })

  // 按需协作：多人编辑时才启用 WS
  await collab.start()
  dbg('collab.start done', { mode: collab.mode.value, wsEnabled: collab.wsEnabled.value, wsUrl: collab.wsUrl.value })
})

function teardownWsSubscriptions() {
  dbg('teardownWsSubscriptions')
  if (wsSubs.sync) {
    wsSubs.sync.unsubscribe()
    wsSubs.sync = null
  }
  if (wsSubs.op) {
    wsSubs.op.unsubscribe()
    wsSubs.op = null
  }
  if (wsSubs.cursor) {
    wsSubs.cursor.unsubscribe()
    wsSubs.cursor = null
  }
  if (wsSubs.selection) {
    wsSubs.selection.unsubscribe()
    wsSubs.selection = null
  }
}

function setupWsSubscriptions() {
  teardownWsSubscriptions()
  dbg('setupWsSubscriptions')
  wsSubs.sync = collab.ws.subscribe(`/user/queue/doc/${docId.value}/sync`, async (msg) => {
    try {
      const data = JSON.parse(msg.body || '{}')
      if (data.type !== 'SYNC') return
      const content = String(data.content || '')
      const revision = typeof data.revision === 'number' ? data.revision : undefined

      if (vditor) {
        // Conflict-safe apply on reconnect/SYNC.
        try {
          const local = vditor.getValue()
          const localDirty = !!docStore.isDirty
          if (!applyingRemote.value && localDirty && local && local !== content) {
            const key = `akasha:doc:${docId.value}:conflict:${Date.now()}`
            try {
              sessionStorage.setItem(key, local)
            } catch {
              // ignore
            }
            try {
              await navigator.clipboard.writeText(local)
              Message.warning('重连同步：已加载服务端最新草稿，本地内容已复制到剪贴板（也已尝试写入会话备份）')
            } catch {
              Message.warning('重连同步：已加载服务端最新草稿，本地内容已写入会话备份（无法写入剪贴板）')
            }
          }
        } catch {
          // ignore
        }
        applyingRemote.value = true
        vditor.setValue(content)
        applyingRemote.value = false
      }
      docStore.applyRemoteDraft(content, revision)
      shadowContent.value = content
      if (typeof revision === 'number' && Number.isFinite(revision)) {
        shadowRevision.value = revision
        docStore.version = revision
      }
      outstanding = []
      outstandingSeq = null
      buffer = []
      scheduleUpdateCursorMarkersNextFrame()
    } catch {
      // ignore
    }
  })

  wsSubs.op = collab.ws.subscribe(`/user/queue/doc/${docId.value}/op`, (msg) => {
    try {
      const data = JSON.parse(msg.body || '{}')
      if (data.type !== 'OP') return
      const revision = typeof data.revision === 'number' ? data.revision : undefined
      const opClientId = String(data.clientId || '')
      const seq = typeof data.seq === 'number' ? data.seq : undefined
      const ops = (data.ops || []) as TextOp
      if (!revision || !Array.isArray(ops)) return

      // Our own echo => ACK outstanding, but use server-transformed ops to update shadow.
      if (opClientId === clientId && outstandingSeq != null && seq === outstandingSeq) {
        shadowContent.value = applyOt(shadowContent.value, ops)
        shadowRevision.value = revision
        docStore.version = revision
        outstanding = []
        outstandingSeq = null
        // Promote buffer to outstanding (send next) after updating shadow
        const local = recomputeLocalView()
        docStore.applyRemoteDraft(local, revision)
        setEditorValueSafely(local)
        trySendOutstanding()
        dbg('op ack', { revision, seq })
        return
      }

      // Remote op
      shadowContent.value = applyOt(shadowContent.value, ops)
      shadowRevision.value = revision
      docStore.version = revision
      // Rebase outstanding/buffer against remote op
      if (!otIsEmpty(outstanding)) {
        outstanding = transformOt(outstanding, ops, clientId, opClientId)
      }
      if (!otIsEmpty(buffer)) {
        buffer = transformOt(buffer, ops, clientId, opClientId)
      }
      const local = recomputeLocalView()
      docStore.applyRemoteDraft(local, revision)
      setEditorValueSafely(local)
      scheduleUpdateCursorMarkersNextFrame()
    } catch {
      // ignore
    }
  })

  wsSubs.cursor = collab.ws.subscribe(`/topic/doc/${docId.value}/cursor`, (msg) => {
    try {
      const data = JSON.parse(msg.body || '{}')
      if (data.type !== 'CURSOR') return
      const userId = Number(data.userId)
      if (!Number.isFinite(userId) || userId <= 0) return
      if (data.cursor && typeof data.cursor === 'object') {
        docStore.patchOnlineUser(userId, { cursor: data.cursor })
      }
      markUserActive(userId)
      dbg('cursor recv', data)
      scheduleUpdateCursorMarkers()
    } catch {
      // ignore
    }
  })

  wsSubs.selection = collab.ws.subscribe(`/topic/doc/${docId.value}/selection`, (msg) => {
    try {
      const data = JSON.parse(msg.body || '{}')
      if (data.type !== 'SELECTION') return
      const userId = Number(data.userId)
      if (!Number.isFinite(userId) || userId <= 0) return
      if (data.selection && typeof data.selection === 'object') {
        docStore.patchOnlineUser(userId, { selection: data.selection })
      }
      markUserActive(userId)
      dbg('selection recv', data)
      scheduleUpdateCursorMarkers()
    } catch {
      // ignore
    }
  })
}

watch([collab.wsEnabled, collab.connected], ([enabled, connected]) => {
  dbg('ws state', { enabled, connected })
  if (enabled && connected) {
    setupWsSubscriptions()
    window.setTimeout(() => {
      // Bootstrap: request SYNC and send buffered ops if any
      collab.ws.publish(`/app/doc/${docId.value}/sync-request`, {})
      trySendOutstanding()
    }, 120)
  } else {
    teardownWsSubscriptions()
  }
})

function offsetToLineCol(text: string, offset: number) {
  const safeOffset = Math.max(0, Math.min(offset, text.length))
  const before = text.slice(0, safeOffset)
  const lines = before.split('\n')
  const line = lines.length
  const column = (lines[lines.length - 1]?.length ?? 0) + 1
  return { line, column }
}

function findEditable(wrapper: HTMLElement): HTMLElement | null {
  // Prefer current active element if it's editable and within wrapper (Vditor can have multiple editable nodes).
  const active = document.activeElement as HTMLElement | null
  if (active && wrapper.contains(active) && active.getAttribute('contenteditable') != null) {
    return active
  }

  // Prefer cached node if still attached
  if (editableEl.value && wrapper.contains(editableEl.value)) return editableEl.value

  // Vditor IR/WYSIWYG uses contenteditable areas. Attribute might be "true" / "" / missing value.
  const candidates = [
    '[contenteditable]',
    '.vditor-ir [contenteditable]',
    '.vditor-wysiwyg [contenteditable]',
    '.vditor-sv [contenteditable]',
    '.vditor-ir',
    '.vditor-wysiwyg',
    '.vditor-sv'
  ]

  for (const sel of candidates) {
    const el = wrapper.querySelector(sel) as HTMLElement | null
    if (el) return el
  }

  dbg('findEditable: not found', {
    hasVditor: !!wrapper.querySelector('.vditor'),
    ir: !!wrapper.querySelector('.vditor-ir'),
    wysiwyg: !!wrapper.querySelector('.vditor-wysiwyg'),
    sv: !!wrapper.querySelector('.vditor-sv'),
    contenteditableCount: wrapper.querySelectorAll('[contenteditable]').length
  })
  return null
}

function getEditableRoot(editable: HTMLElement): Node {
  return (editable as any).shadowRoot ? (editable as any).shadowRoot : editable
}

function countLinearChars(root: Node): number {
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT | NodeFilter.SHOW_ELEMENT, {
    acceptNode(node: Node) {
      if (node.nodeType === Node.TEXT_NODE) return NodeFilter.FILTER_ACCEPT
      if (node.nodeType === Node.ELEMENT_NODE) {
        const el = node as Element
        if (el.tagName === 'BR') return NodeFilter.FILTER_ACCEPT
      }
      return NodeFilter.FILTER_SKIP
    }
  } as any)

  let total = 0
  let current: Node | null = walker.nextNode()
  while (current) {
    if (current.nodeType === Node.TEXT_NODE) {
      const text = current.nodeValue ?? ''
      // Vditor IR may insert ZWSP for caret handling; ignore it to keep offsets stable across clients.
      total += text.replace(/\u200B|\uFEFF/g, '').length
    } else if (current.nodeType === Node.ELEMENT_NODE && (current as Element).tagName === 'BR') {
      total += 1
    }
    current = walker.nextNode()
  }
  return total
}

function isInEditable(editable: HTMLElement, node: Node | null | undefined) {
  if (!node) return false
  if (editable.contains(node)) return true
  const root = (node as any).getRootNode?.()
  if (root && (root as any).host) {
    let host = (root as any).host as Node | null
    while (host) {
      if (host === editable) return true
      const hostRoot = (host as any).getRootNode?.()
      host = hostRoot && (hostRoot as any).host ? (hostRoot as any).host : null
    }
  }
  return false
}

function getCaretOffsetInEditable(editable: HTMLElement): number | null {
  const sel = window.getSelection()
  if (!sel || sel.rangeCount === 0) return null
  const range = sel.getRangeAt(0)

  const container =
    isInEditable(editable, range.endContainer) ? range.endContainer
    : isInEditable(editable, range.startContainer) ? range.startContainer
    : null

  if (!container) return null

  const root = getEditableRoot(editable)
  const pre = range.cloneRange()
  pre.selectNodeContents(root)
  if (container === range.endContainer) {
    pre.setEnd(range.endContainer, range.endOffset)
  } else {
    pre.setEnd(range.startContainer, range.startOffset)
  }
  // IMPORTANT: do not use `Range#toString()` as it inserts implicit newlines for <br>/<div>/<p> etc.
  // We count only text nodes + <br> (as "\n") to keep offsets stable across different DOM structures.
  return countLinearChars(pre.cloneContents())
}

function rangeFromOffset(root: Node, offset: number): Range | null {
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT | NodeFilter.SHOW_ELEMENT, {
    acceptNode(node: Node) {
      if (node.nodeType === Node.TEXT_NODE) return NodeFilter.FILTER_ACCEPT
      if (node.nodeType === Node.ELEMENT_NODE) {
        const el = node as Element
        if (el.tagName === 'BR') return NodeFilter.FILTER_ACCEPT
      }
      return NodeFilter.FILTER_SKIP
    }
  } as any)
  let current: Node | null = walker.nextNode()
  let remaining = Math.max(0, offset)
  while (current) {
    if (current.nodeType === Node.TEXT_NODE) {
      const text = current.nodeValue ?? ''
      const logicalLen = text.replace(/\u200B|\uFEFF/g, '').length
      if (remaining <= logicalLen) {
        // Map logical offset (ignoring ZWSP) back to DOM offset
        let domIndex = 0
        let logicalIndex = 0
        while (domIndex < text.length && logicalIndex < remaining) {
          const ch = text[domIndex]
          if (ch !== '\u200B' && ch !== '\uFEFF') {
            logicalIndex++
          }
          domIndex++
        }
        const r = document.createRange()
        r.setStart(current, domIndex)
        r.setEnd(current, Math.min(domIndex + 1, text.length))
        return r
      }
      remaining -= logicalLen
    } else if (current.nodeType === Node.ELEMENT_NODE && (current as Element).tagName === 'BR') {
      if (remaining === 0) {
        const r = document.createRange()
        r.selectNode(current)
        return r
      }
      remaining -= 1
    }
    current = walker.nextNode()
  }
  return null
}

function caretPointFromOffset(root: Node, offset: number): { left: number; top: number; height: number } | null {
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT | NodeFilter.SHOW_ELEMENT, {
    acceptNode(node: Node) {
      if (node.nodeType === Node.TEXT_NODE) return NodeFilter.FILTER_ACCEPT
      if (node.nodeType === Node.ELEMENT_NODE) {
        const el = node as Element
        if (el.tagName === 'BR') return NodeFilter.FILTER_ACCEPT
      }
      return NodeFilter.FILTER_SKIP
    }
  } as any)

  let current: Node | null = walker.nextNode()
  let remaining = Math.max(0, offset)
  while (current) {
    if (current.nodeType === Node.TEXT_NODE) {
      const textNode = current
      const text = textNode.nodeValue ?? ''
      const logicalLen = text.replace(/\u200B|\uFEFF/g, '').length
      if (remaining <= logicalLen) {
        // Map logical offset to DOM offset
        let domIndex = 0
        let logicalIndex = 0
        while (domIndex < text.length && logicalIndex < remaining) {
          const ch = text[domIndex]
          if (ch !== '\u200B' && ch !== '\uFEFF') {
            logicalIndex++
          }
          domIndex++
        }

        const collapsed = document.createRange()
        collapsed.setStart(textNode, domIndex)
        collapsed.setEnd(textNode, domIndex)
        const rect0 = collapsed.getClientRects()?.[0]
        if (rect0 && rect0.height > 0) {
          return { left: rect0.left, top: rect0.top, height: rect0.height }
        }

        // Fallback: derive caret x from a neighbor character rect.
        // If caret is at end, use last char rect.right; otherwise use char at domIndex rect.left.
        const fallback = document.createRange()
        if (domIndex >= text.length) {
          // Find last visible char (non-ZWSP)
          let last = text.length - 1
          while (last >= 0 && (text[last] === '\u200B' || text[last] === '\uFEFF')) last--
          if (last >= 0) {
            fallback.setStart(textNode, last)
            fallback.setEnd(textNode, Math.min(last + 1, text.length))
            const r = fallback.getClientRects()?.[0] || fallback.getBoundingClientRect()
            return { left: r.right, top: r.top, height: r.height || 16 }
          }
        } else {
          fallback.setStart(textNode, domIndex)
          fallback.setEnd(textNode, Math.min(domIndex + 1, text.length))
          const r = fallback.getClientRects()?.[0] || fallback.getBoundingClientRect()
          return { left: r.left, top: r.top, height: r.height || 16 }
        }
        return null
      }
      remaining -= logicalLen
    } else if (current.nodeType === Node.ELEMENT_NODE && (current as Element).tagName === 'BR') {
      if (remaining === 0) {
        const r = document.createRange()
        r.selectNode(current)
        const rc = r.getClientRects()?.[0] || r.getBoundingClientRect()
        return { left: rc.left, top: rc.top, height: rc.height || 16 }
      }
      remaining -= 1
    }
    current = walker.nextNode()
  }
  return null
}

function rangeFromOffsets(root: Node, startOffset: number, endOffset: number): Range | null {
  const start = Math.max(0, Math.min(startOffset, endOffset))
  const end = Math.max(startOffset, endOffset)
  const r1 = rangeFromOffset(root, start)
  const r2 = rangeFromOffset(root, end)
  if (!r1 || !r2) return null
  const r = document.createRange()
  r.setStart(r1.startContainer, r1.startOffset)
  r.setEnd(r2.endContainer, r2.endOffset)
  return r
}

const updateCursorMarkers = () => {
  const wrapper = wrapperRef.value
  const root = editorRef.value
  if (!wrapper || !root) {
    cursorMarkers.value = []
    selectionMarkers.value = []
    return
  }

  if (!editorReady.value) {
    cursorMarkers.value = []
    selectionMarkers.value = []
    return
  }

  const editable = findEditable(wrapper)
  editableEl.value = editable
  debugState.editableFound = !!editable
  if (!editable) {
    dbg('updateCursorMarkers: editable not found')
    cursorMarkers.value = []
    selectionMarkers.value = []
    return
  }

  dbg('updateCursorMarkers: editable ok', {
    tag: editable.tagName,
    class: editable.className,
    contenteditable: editable.getAttribute('contenteditable')
  })
  const wrapperRect = wrapper.getBoundingClientRect()
  const editableRect = editable.getBoundingClientRect()
  const totalChars = countLinearChars(getEditableRoot(editable))
  const editableRoot = getEditableRoot(editable)

  const markers: CursorMarker[] = []
  const selections: SelectionMarker[] = []
  for (const u of onlineUsers.value) {
    if (!u.cursor) continue
    if (u.userId === userStore.userId) continue

    const off = typeof u.cursor.offset === 'number' ? u.cursor.offset : null
    if (off == null) continue

    const caret = caretPointFromOffset(editableRoot, off)
    if (!caret) {
      dbg('updateCursorMarkers: rangeFromOffset null', { userId: u.userId, offset: off, total: totalChars })
      continue
    }
    markers.push({
      userId: u.userId,
      top: caret.top - wrapperRect.top,
      left: caret.left - wrapperRect.left,
      height: Math.max(14, Math.min(28, caret.height || 16)),
      color: u.color || '#4ECDC4',
      label: u.nickname || u.username || `U${u.userId}`
    })

    const s = u.selection
    if (s && typeof s.startOffset === 'number' && typeof s.endOffset === 'number' && s.startOffset !== s.endOffset) {
      const sr = rangeFromOffsets(editableRoot, s.startOffset, s.endOffset)
      if (sr) {
        const rects = Array.from(sr.getClientRects()).slice(0, 120)
        for (const rc of rects) {
          const w = rc.width
          const h = rc.height
          if (!Number.isFinite(w) || !Number.isFinite(h) || w <= 0 || h <= 0) continue
          selections.push({
            userId: u.userId,
            top: rc.top - wrapperRect.top,
            left: rc.left - wrapperRect.left,
            width: w,
            height: Math.max(12, Math.min(40, h)),
            color: u.color || '#4ECDC4'
          })
        }
      }
    }
  }
  cursorMarkers.value = markers
  selectionMarkers.value = selections
  dbg('updateCursorMarkers', { markers: markers.length, users: onlineUsers.value.length, editableTop: editableRect.top - wrapperRect.top })

  // Vditor IR may update DOM asynchronously after `setValue()`. If we render too early, the editable may still be empty.
  if (
    markers.length === 0 &&
    totalChars === 0 &&
    onlineUsers.value.some(u => u.userId !== userStore.userId && u.cursor?.offset != null)
  ) {
    window.setTimeout(() => scheduleUpdateCursorMarkersNextFrame(), 120)
  }
}

const scheduleUpdateCursorMarkers = useDebounceFn(updateCursorMarkers, 50)
const scheduleUpdateCursorMarkersNextFrame = () => {
  window.requestAnimationFrame(() => scheduleUpdateCursorMarkers())
}

const publishCursorSelection = useDebounceFn(() => {
  if (!collab.wsEnabled.value || !collab.connected.value) return
  const wrapper = wrapperRef.value
  if (!wrapper) return

  if (!editorReady.value) return

  const editable = findEditable(wrapper)
  editableEl.value = editable
  debugState.editableFound = !!editable
  if (!editable) {
    dbg('publishCursorSelection: editable not found')
    return
  }

  const caretOffset = getCaretOffsetInEditable(editable)
  if (caretOffset == null) {
    const sel = window.getSelection()
    dbg('publishCursorSelection: caretOffset null', {
      activeTag: (document.activeElement as any)?.tagName,
      activeClass: (document.activeElement as any)?.className,
      anchorInEditable: !!(sel?.anchorNode && isInEditable(editable, sel.anchorNode)),
      focusInEditable: !!(sel?.focusNode && isInEditable(editable, sel.focusNode)),
      anchorType: sel?.anchorNode?.nodeType,
      focusType: sel?.focusNode?.nodeType,
      hasShadowRoot: !!(editable as any).shadowRoot
    })
    return
  }
  collab.ws.publish(`/app/doc/${docId.value}/cursor`, { cursor: { offset: caretOffset } })
  dbg('cursor send', { offset: caretOffset })

  // selection offsets: best-effort using current Range string length
  const sel = window.getSelection()
  if (sel && sel.rangeCount > 0) {
    const range = sel.getRangeAt(0)
    if (isInEditable(editable, range.startContainer)) {
      const root = getEditableRoot(editable)
      const preStart = range.cloneRange()
      preStart.selectNodeContents(root)
      preStart.setEnd(range.startContainer, range.startOffset)
      const startOffset = countLinearChars(preStart.cloneContents())

      const preEnd = range.cloneRange()
      preEnd.selectNodeContents(root)
      preEnd.setEnd(range.endContainer, range.endOffset)
      const endOffset = countLinearChars(preEnd.cloneContents())

      collab.ws.publish(`/app/doc/${docId.value}/selection`, {
        selection: { startOffset, endOffset }
      })
      dbg('selection send', { startOffset, endOffset })
    }
  }

  scheduleUpdateCursorMarkers()
}, 80)

const publishCursorSelectionSoon = useDebounceFn(() => {
  window.setTimeout(() => publishCursorSelection(), 0)
}, 0)

useEventListener(wrapperRef, 'keyup', () => publishCursorSelection())
useEventListener(wrapperRef, 'mouseup', () => publishCursorSelection())
useEventListener(document, 'selectionchange', () => publishCursorSelectionSoon())

watch(onlineUsers, () => scheduleUpdateCursorMarkers(), { deep: true })

useEventListener('keydown', (e: KeyboardEvent) => {
  if ((e.ctrlKey || e.metaKey) && e.key === 's') {
    e.preventDefault()
    handleSave()
  }
})

onUnmounted(() => {
  if (activityTimer != null) {
    window.clearInterval(activityTimer)
    activityTimer = null
  }
  vditor?.destroy()
  teardownWsSubscriptions()
  docStore.clearState()
  collab.stop()
})
</script>

<style scoped>
.doc-edit {
  height: calc(100vh - 56px);
  display: flex;
  flex-direction: column;
}

.edit-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid var(--akasha-border-light);
  background: var(--akasha-bg-content);
}

.title-input {
  flex: 1;
  max-width: 600px;
  font-size: 18px;
  font-weight: 500;
}

.title-input :deep(.arco-input) {
  border: none;
  background: transparent;
}

.editor-wrapper {
  flex: 1;
  position: relative;
}

.editor-container {
  height: 100%;
}

.cursor-layer {
  position: absolute;
  inset: 0;
  pointer-events: none;
  /* Vditor内部有非常大的z-index（如 1000001），这里必须更高才能覆盖在编辑器之上 */
  z-index: 2000002;
}

.debug-panel {
  position: absolute;
  left: 12px;
  bottom: 12px;
  z-index: 10000;
  width: 320px;
  padding: 10px 12px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.75);
  color: #fff;
  font-size: 12px;
  line-height: 18px;
  pointer-events: none;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", "Courier New", monospace;
}

.debug-title {
  font-weight: 700;
  margin-bottom: 6px;
}

.debug-row {
  opacity: 0.95;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.remote-cursor {
  position: absolute;
  width: 3px;
  border-radius: 2px;
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.65);
}

.remote-cursor-label {
  position: absolute;
  top: -18px;
  left: 4px;
  font-size: 12px;
  line-height: 16px;
  padding: 0 6px;
  border-radius: 10px;
  color: #fff;
  white-space: nowrap;
  transform: translateY(-2px);
}

.remote-selection {
  position: absolute;
  border-radius: 4px;
  opacity: 0.18;
}

/* 在线用户浮窗 */
.online-users-panel {
  position: absolute;
  top: 16px;
  right: 16px;
  width: 280px;
  background: var(--akasha-bg-card);
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  z-index: 100;
  overflow: hidden;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: var(--akasha-bg-content);
  border-bottom: 1px solid var(--akasha-border-light);
}

.panel-title {
  font-size: 14px;
  font-weight: 500;
  color: var(--akasha-text-title);
}

.panel-body {
  padding: 12px;
  max-height: 300px;
  overflow-y: auto;
}

.online-user-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px;
  border-radius: 6px;
  margin-bottom: 4px;
  transition: background 0.2s;
}

.online-user-item:hover {
  background: var(--akasha-bg-hover);
}

.user-name {
  flex: 1;
  font-size: 14px;
  color: var(--akasha-text-body);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 动画 */
.slide-fade-enter-active,
.slide-fade-leave-active {
  transition: all 0.3s ease;
}

.slide-fade-enter-from {
  transform: translateX(20px);
  opacity: 0;
}

.slide-fade-leave-to {
  transform: translateX(20px);
  opacity: 0;
}

.ai-cite {
  padding: 10px 12px;
  border: 1px solid var(--akasha-border-light);
  border-radius: 8px;
  background: var(--akasha-bg-card);
}

.ai-cite-meta {
  font-size: 12px;
  color: var(--akasha-text-secondary);
  margin-bottom: 6px;
}

.ai-cite-quote {
  font-size: 13px;
  color: var(--akasha-text-body);
  white-space: pre-wrap;
  line-height: 1.5;
}
</style>
