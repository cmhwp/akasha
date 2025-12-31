<template>
  <div class="kb-layout">
    <!-- 左侧目录树 -->
    <aside class="kb-sidebar">
      <div class="sidebar-header">
        <h3 class="kb-title" :title="kbStore.currentKb?.name || '知识库'">
          {{ kbStore.currentKb?.name || '知识库' }}
        </h3>
        <a-space>
          <a-tooltip content="新建" :disabled="!canEditKb">
            <a-button size="small" :disabled="!canEditKb" @click="handleCreateNode">
              <template #icon><icon-plus /></template>
            </a-button>
          </a-tooltip>
          <a-tooltip content="知识库设置" :disabled="!canManageKb">
            <a-button size="small" :disabled="!canManageKb" @click="router.push(`/app/kb/${kbId}/settings`)">
              <template #icon><icon-settings /></template>
            </a-button>
          </a-tooltip>
          <a-tooltip content="重命名" :disabled="!selectedNode || !canEditKb">
            <a-button size="small" :disabled="!selectedNode || !canEditKb" @click="openRename">
              <template #icon><icon-edit /></template>
            </a-button>
          </a-tooltip>
          <a-tooltip content="删除" :disabled="!selectedNode || !canEditKb">
            <a-button size="small" status="danger" :disabled="!selectedNode || !canEditKb" @click="handleDeleteSelected">
              <template #icon><icon-delete /></template>
            </a-button>
          </a-tooltip>
          <a-tooltip content="回收站" :disabled="!canEditKb">
            <a-button size="small" :disabled="!canEditKb" @click="trashVisible = true">
              <template #icon><icon-delete /></template>
            </a-button>
          </a-tooltip>
        </a-space>
      </div>
      <div class="catalog-tree">
        <a-spin :loading="kbStore.catalogLoading" style="width: 100%">
          <a-tree
            v-if="kbStore.catalog.length > 0"
            :data="treeData"
            :selected-keys="selectedKeys"
            :expanded-keys="kbStore.expandedKeys"
            draggable
            @select="handleSelect"
            @expand="handleExpand"
            @drop="handleDrop"
          />
          <a-empty v-else description="暂无内容" />
        </a-spin>
      </div>
    </aside>

    <!-- 右侧内容区 -->
    <main class="kb-content">
      <router-view v-if="currentDocId" />
      <div v-else class="empty-content">
        <icon-file :size="64" />
        <p>选择或创建一个文档开始</p>
      </div>
    </main>
  </div>

  <!-- 新建目录/文档 -->
  <a-modal
    v-model:visible="createVisible"
    title="新建"
    :ok-loading="creating"
    @ok="submitCreate"
    @cancel="resetCreate"
  >
    <a-form :model="createForm" layout="vertical">
      <a-form-item label="类型" required>
        <a-radio-group v-model="createForm.type">
          <a-radio :value="0">目录</a-radio>
          <a-radio :value="1">文档</a-radio>
        </a-radio-group>
      </a-form-item>
      <a-form-item label="名称" required>
        <a-input v-model="createForm.name" placeholder="请输入名称" allow-clear />
      </a-form-item>
      <a-form-item label="父目录">
        <a-select v-model="createForm.parentId" placeholder="根目录">
          <a-option :value="0">根目录</a-option>
          <a-option v-for="dir in dirOptions" :key="dir.id" :value="dir.id">
            {{ dir.name }}
          </a-option>
        </a-select>
      </a-form-item>
    </a-form>
  </a-modal>

  <!-- 重命名 -->
  <a-modal
    v-model:visible="renameVisible"
    title="重命名"
    :ok-loading="renaming"
    @ok="submitRename"
    @cancel="resetRename"
  >
    <a-form :model="renameForm" layout="vertical">
      <a-form-item label="名称" required>
        <a-input v-model="renameForm.name" placeholder="请输入名称" allow-clear />
      </a-form-item>
    </a-form>
  </a-modal>

  <!-- 回收站 -->
  <a-modal
    v-model:visible="trashVisible"
    title="回收站"
    :footer="false"
    :width="720"
    @cancel="trashVisible = false"
  >
    <a-spin :loading="trashLoading" style="width: 100%">
      <a-table :data="trashDocs" :pagination="false" row-key="id">
        <template #empty>
          <a-empty description="回收站为空" />
        </template>
        <template #columns>
          <a-table-column title="标题">
            <template #cell="{ record }">{{ record.title }}</template>
          </a-table-column>
          <a-table-column title="更新时间" :width="180">
            <template #cell="{ record }">{{ record.updatedAt || '-' }}</template>
          </a-table-column>
          <a-table-column title="操作" :width="140">
            <template #cell="{ record }">
              <a-space>
                <a-button size="small" type="primary" @click="handleRestore(record.id)">恢复</a-button>
                <a-button size="small" status="danger" @click="handlePurge(record.id, record.title)">彻底删除</a-button>
              </a-space>
            </template>
          </a-table-column>
        </template>
      </a-table>
    </a-spin>
  </a-modal>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
 import { useKbStore } from '@/stores/kb'
 import type { CatalogNode, CatalogType } from '@/types'
 import { Message, Modal } from '@arco-design/web-vue'
 import { createCatalogNode, deleteCatalogNode, moveCatalogNode, sortCatalog, updateCatalogNode } from '@/api/catalog'
 import { createDoc, deleteDoc, getDoc, getTrashDocs, purgeDoc, restoreDoc, saveDraft } from '@/api/doc'
 import { useTeamStore } from '@/stores/team'
 import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const kbStore = useKbStore()
const teamStore = useTeamStore()
const userStore = useUserStore()

const kbId = computed(() => Number(route.params.kbId))
const currentDocId = computed(() => route.params.docId ? Number(route.params.docId) : null)

const selectedKeys = computed(() => (kbStore.selectedKey ? [kbStore.selectedKey] : []))
const selectedNode = computed<CatalogNode | null>(() => {
  if (!kbStore.selectedKey) return null
  const id = Number(kbStore.selectedKey)
  if (!Number.isFinite(id)) return null
  return findNodeById(kbStore.catalog, id)
})

const myTeamRole = computed(() => {
  return teamStore.currentTeamMembers.find(m => m.userId === userStore.userId)?.role || null
})

const canEditKb = computed(() => myTeamRole.value !== 'guest')
const canManageKb = computed(() => {
  const currentKb = kbStore.currentKb
  if (!currentKb) return false
  if (myTeamRole.value === 'owner' || myTeamRole.value === 'admin') return true
  return currentKb.createdBy === userStore.userId
})

// 回收站
const trashVisible = ref(false)
const trashLoading = ref(false)
const trashDocs = ref<any[]>([])

watch(trashVisible, async (v) => {
  if (!v) return
  trashLoading.value = true
  try {
    trashDocs.value = await getTrashDocs(kbId.value)
  } finally {
    trashLoading.value = false
  }
})

async function handleRestore(docId: number) {
  await restoreDoc(docId)
  Message.success('已恢复')
  trashDocs.value = await getTrashDocs(kbId.value)
  await kbStore.fetchCatalog(kbId.value)
}

async function handlePurge(docId: number, title?: string) {
  Modal.confirm({
    title: '确认彻底删除？',
    content: title ? `「${title}」将被彻底删除且无法恢复` : '该文档将被彻底删除且无法恢复',
    okButtonProps: { status: 'danger' },
    okText: '删除',
    cancelText: '取消',
    onOk: async () => {
      await purgeDoc(docId)
      Message.success('已彻底删除')
      trashDocs.value = await getTrashDocs(kbId.value)
      await kbStore.fetchCatalog(kbId.value)
    }
  })
}

const treeData = computed(() => {
  return transformTree(kbStore.catalog)
})

function transformTree(nodes: CatalogNode[]): any[] {
  return nodes.map(node => ({
    key: String(node.id),
    title: node.name,
    isLeaf: node.type === 1,
    children: node.children ? transformTree(node.children) : undefined,
    raw: node
  }))
}

function handleSelect(keys: string[], { node }: any) {
  const raw: CatalogNode | undefined = node?.raw
  if (!raw) return
  kbStore.setSelectedKey(String(raw.id))
  if (raw.type === 1 && raw.docId) {
    router.push(`/app/kb/${kbId.value}/doc/${raw.docId}`)
  }
}

function handleExpand(keys: string[]) {
  kbStore.setExpandedKeys(keys)
}

const createVisible = ref(false)
const creating = ref(false)
const createForm = reactive<{
  type: CatalogType
  name: string
  parentId: number
}>({
  type: 1,
  name: '',
  parentId: 0
})

const dirOptions = computed(() => {
  const dirs: Array<{ id: number; name: string }> = []
  const walk = (nodes: CatalogNode[]) => {
    for (const n of nodes) {
      if (n.type === 0) {
        dirs.push({ id: n.id, name: n.name })
        if (n.children?.length) walk(n.children)
      }
    }
  }
  walk(kbStore.catalog)
  return dirs
})

function handleCreateNode() {
  createForm.type = route.query.create === 'folder' ? 0 : 1
  createForm.name = ''
  createForm.parentId = guessParentDirId()
  createVisible.value = true
}

function guessParentDirId(): number {
  if (!kbStore.selectedKey) return 0
  const selectedId = Number(kbStore.selectedKey)
  const node = findNodeById(kbStore.catalog, selectedId)
  if (!node) return 0
  if (node.type === 0) return node.id
  return node.parentId ?? 0
}

function resetCreate() {
  createVisible.value = false
  createForm.name = ''
  createForm.parentId = 0
}

async function submitCreate() {
  const name = createForm.name.trim()
  if (!name) return Message.warning('请输入名称')
  creating.value = true
  try {
    if (createForm.type === 0) {
      await createCatalogNode(kbId.value, {
        parentId: createForm.parentId,
        name,
        type: 0
      })
      Message.success('创建成功')
      if (createForm.parentId > 0) kbStore.expandNode(String(createForm.parentId))
      await kbStore.fetchCatalog(kbId.value)
      resetCreate()
      return
    }

    const doc = await createDoc({
      kbId: kbId.value,
      title: name,
      parentCatalogId: createForm.parentId,
      content: ''
    })
    Message.success('创建成功')
    if (createForm.parentId > 0) kbStore.expandNode(String(createForm.parentId))
    await kbStore.fetchCatalog(kbId.value)
    resetCreate()
    router.push(`/app/kb/${kbId.value}/doc/${doc.id}/edit`)
  } finally {
    creating.value = false
  }
}

async function handleDrop({ dragNode, dropNode, dropPosition }: any) {
  const dragRaw: CatalogNode | undefined = dragNode?.raw
  const dropRaw: CatalogNode | undefined = dropNode?.raw
  if (!dragRaw || !dropRaw) return

  const childrenMap = buildChildrenMap(kbStore.catalog)
  const oldParentId = dragRaw.parentId ?? 0

  let targetParentId = 0
  let insertIndex = 0

  if (dropPosition === 0) {
    if (dropRaw.type !== 0) return Message.warning('不能移动到文档下')
    targetParentId = dropRaw.id
    insertIndex = (childrenMap.get(targetParentId) || []).length
  } else {
    targetParentId = dropRaw.parentId ?? 0
    const siblings = (childrenMap.get(targetParentId) || []).map(n => n.id)
    const dropIndex = siblings.indexOf(dropRaw.id)
    if (dropIndex === -1) return
    insertIndex = dropPosition < 0 ? dropIndex : dropIndex + 1
  }

  const oldSiblings = (childrenMap.get(oldParentId) || []).map(n => n.id)
  const oldIndex = oldSiblings.indexOf(dragRaw.id)
  const isSameParent = oldParentId === targetParentId
  if (isSameParent && oldIndex !== -1 && oldIndex < insertIndex) {
    insertIndex -= 1
  }

  await moveCatalogNode(dragRaw.id, { targetParentId, sortOrder: insertIndex })

  // 目标父目录排序
  const targetSiblings = (childrenMap.get(targetParentId) || []).map(n => n.id).filter(id => id !== dragRaw.id)
  targetSiblings.splice(Math.max(0, Math.min(insertIndex, targetSiblings.length)), 0, dragRaw.id)
  await sortCatalog(kbId.value, targetSiblings)

  // 原父目录排序 (跨目录移动时需要)
  if (!isSameParent) {
    const newOldSiblings = oldSiblings.filter(id => id !== dragRaw.id)
    await sortCatalog(kbId.value, newOldSiblings)
  }

  await kbStore.fetchCatalog(kbId.value)
}

function buildChildrenMap(nodes: CatalogNode[]) {
  const map = new Map<number, CatalogNode[]>()
  const walk = (list: CatalogNode[]) => {
    for (const n of list) {
      const parentId = n.parentId ?? 0
      if (!map.has(parentId)) map.set(parentId, [])
      map.get(parentId)!.push(n)
      if (n.children?.length) walk(n.children)
    }
  }
  walk(nodes)
  return map
}

function findNodeById(nodes: CatalogNode[], id: number): CatalogNode | null {
  for (const n of nodes) {
    if (n.id === id) return n
    if (n.children?.length) {
      const found = findNodeById(n.children, id)
      if (found) return found
    }
  }
  return null
}

// ============ 重命名/删除 ============
const renameVisible = ref(false)
const renaming = ref(false)
const renameForm = reactive<{ name: string }>({
  name: ''
})

function openRename() {
  if (!selectedNode.value) return Message.warning('请先选择一个节点')
  renameForm.name = selectedNode.value.name || ''
  renameVisible.value = true
}

function resetRename() {
  renameVisible.value = false
  renameForm.name = ''
}

async function submitRename() {
  const node = selectedNode.value
  if (!node) return
  const name = renameForm.name.trim()
  if (!name) return Message.warning('请输入名称')

  renaming.value = true
  try {
    if (node.type === 0) {
      await updateCatalogNode(node.id, { name })
    } else if (node.type === 1 && node.docId) {
      const d = await getDoc(node.docId)
      await saveDraft(node.docId, { title: name, version: d.version })
    }
    Message.success('已重命名')
    resetRename()
    await kbStore.fetchCatalog(kbId.value)
  } finally {
    renaming.value = false
  }
}

function collectDocIds(nodes: CatalogNode[]): number[] {
  const ids: number[] = []
  const walk = (list: CatalogNode[]) => {
    for (const n of list) {
      if (n.type === 1 && n.docId) ids.push(n.docId)
      if (n.children?.length) walk(n.children)
    }
  }
  walk(nodes)
  return ids
}

async function handleDeleteSelected() {
  const node = selectedNode.value
  if (!node) return Message.warning('请先选择一个节点')

  Modal.confirm({
    title: node.type === 0 ? '确认删除目录？' : '确认删除文档？',
    content: node.name,
    okButtonProps: { status: 'danger' },
    onOk: async () => {
      if (node.type === 1 && node.docId) {
        await deleteDoc(node.docId)
        Message.success('文档已删除')
      } else if (node.type === 0) {
        // 先删除目录下的文档，避免留下“无目录入口”的文档
        const docIds = collectDocIds([node])
        for (const id of docIds) {
          await deleteDoc(id)
        }
        await deleteCatalogNode(node.id)
        Message.success('目录已删除')
      }

      kbStore.setSelectedKey(null)
      await kbStore.fetchCatalog(kbId.value)

      // 若当前正在查看/编辑被删除的文档，回到知识库首页
      if (currentDocId.value && node.type === 1 && node.docId === currentDocId.value) {
        router.push(`/app/kb/${kbId.value}`)
      }
    }
  })
}

function findCatalogIdByDocId(nodes: CatalogNode[], docId: number): number | null {
  for (const n of nodes) {
    if (n.type === 1 && n.docId === docId) return n.id
    if (n.children?.length) {
      const found = findCatalogIdByDocId(n.children, docId)
      if (found) return found
    }
  }
  return null
}

onMounted(async () => {
  kbStore.setCurrentKb(kbId.value)
  await kbStore.fetchKbDetail(kbId.value)
  await kbStore.fetchCatalog(kbId.value)
  if (teamStore.currentTeamId && teamStore.currentTeamMembers.length === 0) {
    await teamStore.fetchTeamMembers(teamStore.currentTeamId)
  }
})

watch(() => route.params.kbId, async (newId) => {
  if (newId) {
    kbStore.setCurrentKb(Number(newId))
    await kbStore.fetchCatalog(Number(newId))
  }
})

watch(
  () => route.params.docId,
  (docId) => {
    if (!docId) {
      kbStore.setSelectedKey(null)
      return
    }
    const catalogId = findCatalogIdByDocId(kbStore.catalog, Number(docId))
    if (catalogId) {
      kbStore.setSelectedKey(String(catalogId))
    }
  },
  { immediate: true }
)

watch(
  () => route.query.create,
  (val) => {
    if (val === 'doc' || val === 'folder') {
      handleCreateNode()
      const { create, ...rest } = route.query as any
      router.replace({ query: rest })
    }
  }
)
</script>

<style scoped>
.kb-layout { display: flex; height: calc(100vh - 56px); }
.kb-sidebar { width: 280px; border-right: 1px solid var(--akasha-border-light); background: var(--akasha-bg-sidebar); display: flex; flex-direction: column; }
.sidebar-header { display: flex; justify-content: space-between; align-items: center; padding: 16px; border-bottom: 1px solid var(--akasha-border-light); }
.kb-title { margin: 0; font-size: 16px; max-width: 150px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.catalog-tree { flex: 1; overflow-y: auto; padding: 8px; }
.kb-content { flex: 1; overflow-y: auto; background: var(--akasha-bg-content); }
.empty-content { display: flex; flex-direction: column; align-items: center; justify-content: center; height: 100%; color: var(--akasha-text-secondary); }
.empty-content p { margin-top: 16px; }
</style>
