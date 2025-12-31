import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { Document, DocumentContent, OnlineUser } from '@/types'
import { getDoc, getDraft, getPublished, saveDraft as saveDraftApi } from '@/api/doc'

export const useDocStore = defineStore('doc', () => {
  // 状态
  const currentDoc = ref<Document | null>(null)
  const draftContent = ref<string>('')
  const publishedContent = ref<string>('')
  const version = ref<number>(1)
  const isDirty = ref<boolean>(false)
  const onlineUsers = ref<OnlineUser[]>([])
  const loading = ref(false)
  const saving = ref(false)

  // 计算属性
  const docId = computed(() => currentDoc.value?.id)
  const docTitle = computed(() => currentDoc.value?.title || '未命名文档')
  const isPublished = computed(() => currentDoc.value?.status === 1)
  const isCollabMode = computed(() => currentDoc.value?.collabMode === 1)
  const onlineCount = computed(() => onlineUsers.value.length)

  // 获取文档信息
  async function fetchDoc(id: number) {
    loading.value = true
    try {
      currentDoc.value = await getDoc(id)
      version.value = currentDoc.value.version
      return currentDoc.value
    } finally {
      loading.value = false
    }
  }

  // 加载草稿内容
  async function loadDraft(id: number) {
    loading.value = true
    try {
      const data = await getDraft(id)
      draftContent.value = data.content || ''
      version.value = data.version
      if (currentDoc.value) {
        currentDoc.value.title = data.title
      }
      isDirty.value = false
      return data
    } finally {
      loading.value = false
    }
  }

  // 加载已发布内容
  async function loadPublished(id: number) {
    loading.value = true
    try {
      const data = await getPublished(id)
      publishedContent.value = data.content || ''
      return data
    } finally {
      loading.value = false
    }
  }

  // 保存草稿
  async function saveDraft(content: string, title?: string) {
    if (!currentDoc.value) return

    saving.value = true
    try {
      const result = await saveDraftApi(currentDoc.value.id, {
        content,
        title,
        version: version.value
      })
      version.value = result.version
      draftContent.value = content
      isDirty.value = false
      if (title) {
        currentDoc.value.title = title
      }
      return result
    } finally {
      saving.value = false
    }
  }

  // 更新内容 (本地)
  function updateContent(content: string) {
    draftContent.value = content
    isDirty.value = true
  }

  // 更新标题 (本地)
  function updateTitle(title: string) {
    if (currentDoc.value) {
      currentDoc.value.title = title
      isDirty.value = true
    }
  }

  // 应用远端草稿状态（用于 WS 协作同步）
  function applyRemoteDraft(content: string, remoteVersion?: number, remoteTitle?: string) {
    draftContent.value = content || ''
    if (typeof remoteVersion === 'number' && Number.isFinite(remoteVersion)) {
      version.value = remoteVersion
    }
    if (remoteTitle && currentDoc.value) {
      currentDoc.value.title = remoteTitle
    }
    isDirty.value = false
  }

  // 设置在线用户
  function setOnlineUsers(users: OnlineUser[]) {
    // Preserve ephemeral fields (cursor/selection/color) that may be missing in polling responses.
    const prev = onlineUsers.value
    onlineUsers.value = users.map((u) => {
      const old = prev.find(p => p.userId === u.userId)
      if (!old) return u
      return {
        ...u,
        color: u.color ?? old.color,
        cursor: u.cursor ?? old.cursor,
        selection: u.selection ?? old.selection
      } as OnlineUser
    })
  }

  function upsertOnlineUser(user: OnlineUser) {
    const idx = onlineUsers.value.findIndex(u => u.userId === user.userId)
    if (idx === -1) {
      onlineUsers.value.push(user)
    } else {
      onlineUsers.value[idx] = { ...onlineUsers.value[idx], ...user } as OnlineUser
    }
  }

  function patchOnlineUser(userId: number, patch: Partial<OnlineUser>) {
    const idx = onlineUsers.value.findIndex(u => u.userId === userId)
    if (idx === -1) return
    onlineUsers.value[idx] = { ...onlineUsers.value[idx], ...patch } as OnlineUser
  }

  // 添加在线用户
  function addOnlineUser(user: OnlineUser) {
    if (!onlineUsers.value.find(u => u.userId === user.userId)) {
      onlineUsers.value.push(user)
    }
  }

  // 移除在线用户
  function removeOnlineUser(userId: number) {
    onlineUsers.value = onlineUsers.value.filter(u => u.userId !== userId)
  }

  // 清除状态
  function clearState() {
    currentDoc.value = null
    draftContent.value = ''
    publishedContent.value = ''
    version.value = 1
    isDirty.value = false
    onlineUsers.value = []
  }

  return {
    currentDoc,
    draftContent,
    publishedContent,
    version,
    isDirty,
    onlineUsers,
    loading,
    saving,
    docId,
    docTitle,
    isPublished,
    isCollabMode,
    onlineCount,
    fetchDoc,
    loadDraft,
    loadPublished,
    saveDraft,
    updateContent,
    updateTitle,
    applyRemoteDraft,
    setOnlineUsers,
    upsertOnlineUser,
    patchOnlineUser,
    addOnlineUser,
    removeOnlineUser,
    clearState
  }
})
