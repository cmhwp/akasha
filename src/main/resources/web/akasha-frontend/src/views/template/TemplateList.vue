<template>
  <div class="page-container">
    <div class="page-header">
      <h1>模板中心</h1>
      <a-space>
        <a-button type="primary" @click="openCreate">
          <template #icon><icon-plus /></template>
          创建模板
        </a-button>
      </a-space>
    </div>
    <a-spin :loading="loading">
      <a-tabs default-active-key="market">
        <a-tab-pane key="market" title="上架模板">
          <div v-if="marketTemplates.length > 0" class="template-grid">
            <a-card v-for="tpl in marketTemplates" :key="tpl.id" hoverable>
              <template #cover>
                <div class="tpl-cover-wrap">
                  <img v-if="tpl.coverUrl" class="tpl-cover" :src="tpl.coverUrl" alt="cover" />
                  <div v-else class="tpl-cover-placeholder">无封面</div>
                </div>
              </template>
              <template #title>
                <a-space size="mini">
                  <span>{{ tpl.name }}</span>
                  <a-tag v-if="tpl.isSystem" color="arcoblue">官方</a-tag>
                </a-space>
              </template>
              <a-card-meta :description="tpl.description || '暂无描述'" />
              <template #actions>
                <a-space>
                  <a-button type="text" @click="openPreview(tpl.id)">查看</a-button>
                  <a-button type="text" @click="handleUse(tpl.id)">使用模板</a-button>
                </a-space>
              </template>
            </a-card>
          </div>
          <a-empty v-else description="暂无上架模板" />
        </a-tab-pane>

        <a-tab-pane key="mine" title="我的模板">
          <div v-if="myTemplates.length > 0" class="template-grid">
            <a-card v-for="tpl in myTemplates" :key="tpl.id" hoverable>
              <template #cover>
                <div class="tpl-cover-wrap">
                  <img v-if="tpl.coverUrl" class="tpl-cover" :src="tpl.coverUrl" alt="cover" />
                  <div v-else class="tpl-cover-placeholder">无封面</div>
                </div>
              </template>
              <template #title>
                <a-space size="mini">
                  <span>{{ tpl.name }}</span>
                  <a-tag v-if="tpl.status === 1" color="orange">待审核</a-tag>
                  <a-tag v-else-if="tpl.status === 2" color="green">已上架</a-tag>
                  <a-tooltip v-else-if="tpl.status === 3" :content="tpl.rejectReason || '已驳回'">
                    <a-tag color="red">已驳回</a-tag>
                  </a-tooltip>
                </a-space>
              </template>
              <a-card-meta :description="tpl.description || '暂无描述'" />
              <template #actions>
                <a-space>
                  <a-button type="text" @click="openPreview(tpl.id)">查看</a-button>
                  <a-button type="text" @click="openEdit(tpl.id)">编辑</a-button>
                  <a-button type="text" status="danger" @click="handleDelete(tpl.id, tpl.name)">删除</a-button>
                </a-space>
              </template>
            </a-card>
          </div>
          <a-empty v-else description="你还没有模板" />
        </a-tab-pane>
      </a-tabs>
    </a-spin>

    <a-modal
      v-model:visible="createVisible"
      title="创建模板"
      :ok-loading="creating"
      @ok="submitCreate"
      @cancel="resetCreate"
      :width="760"
    >
      <a-form :model="createForm" layout="vertical">
        <a-form-item label="AI 一句话生成">
          <a-space align="start">
            <a-textarea
              v-model="createAi.idea"
              placeholder="例如：周报模板，包含本周目标/进展/风险/下周计划，并提供示例"
              :auto-size="{ minRows: 2, maxRows: 4 }"
              style="width: 460px"
            />
            <a-space direction="vertical">
              <a-button :loading="createAi.loading" @click="aiGenerateForCreate">AI 生成</a-button>
              <a-button :loading="createAi.loading" @click="aiReviewForCreate">AI 质检</a-button>
            </a-space>
          </a-space>
          <div v-if="createAi.tags.length || createAi.coverCopy" style="margin-top: 8px">
            <a-space wrap>
              <a-tag v-for="t in createAi.tags" :key="t" color="arcoblue">{{ t }}</a-tag>
              <a-tag v-if="createAi.coverCopy" color="green">封面文案：{{ createAi.coverCopy }}</a-tag>
              <a-tag v-if="createAi.score != null" color="orange">质检分：{{ createAi.score }}</a-tag>
            </a-space>
          </div>
        </a-form-item>
        <a-form-item label="模板名称" required>
          <a-input v-model="createForm.name" placeholder="请输入模板名称" />
        </a-form-item>
        <a-form-item label="描述">
          <a-textarea v-model="createForm.description" placeholder="可选" :auto-size="{ minRows: 2, maxRows: 4 }" />
        </a-form-item>
        <a-form-item label="分类">
          <a-select v-model="createForm.category" placeholder="请选择分类" allow-clear allow-search>
            <a-option v-for="c in categoryOptions" :key="c.id" :value="c.name">{{ c.name }}</a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="封面">
          <a-space>
            <a-input v-model="createForm.coverUrl" placeholder="可选：上传封面或粘贴 URL" style="width: 420px" />
            <a-upload :show-file-list="false" :custom-request="handleCreateCoverUpload">
              <a-button :loading="coverUploading">上传到 MinIO</a-button>
            </a-upload>
          </a-space>
        </a-form-item>
        <a-form-item label="内容 (Markdown)" required>
          <div ref="createEditorRef" class="tpl-editor"></div>
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:visible="editVisible"
      title="编辑模板"
      :ok-loading="editing"
      @ok="submitEdit"
      @cancel="resetEdit"
      :width="760"
    >
      <a-form :model="editForm" layout="vertical">
        <a-form-item label="AI 一句话生成 / 质检">
          <a-space align="start">
            <a-textarea
              v-model="editAi.idea"
              placeholder="例如：会议纪要模板，包含参会人/议题/结论/行动项"
              :auto-size="{ minRows: 2, maxRows: 4 }"
              style="width: 460px"
            />
            <a-space direction="vertical">
              <a-button :loading="editAi.loading" @click="aiGenerateForEdit">AI 生成</a-button>
              <a-button :loading="editAi.loading" @click="aiReviewForEdit">AI 质检</a-button>
            </a-space>
          </a-space>
          <div v-if="editAi.tags.length || editAi.coverCopy" style="margin-top: 8px">
            <a-space wrap>
              <a-tag v-for="t in editAi.tags" :key="t" color="arcoblue">{{ t }}</a-tag>
              <a-tag v-if="editAi.coverCopy" color="green">封面文案：{{ editAi.coverCopy }}</a-tag>
              <a-tag v-if="editAi.score != null" color="orange">质检分：{{ editAi.score }}</a-tag>
            </a-space>
          </div>
        </a-form-item>
        <a-form-item label="模板名称" required>
          <a-input v-model="editForm.name" placeholder="请输入模板名称" />
        </a-form-item>
        <a-form-item label="描述">
          <a-textarea v-model="editForm.description" placeholder="可选" :auto-size="{ minRows: 2, maxRows: 4 }" />
        </a-form-item>
        <a-form-item label="分类">
          <a-select v-model="editForm.category" placeholder="请选择分类" allow-clear allow-search>
            <a-option v-for="c in categoryOptions" :key="c.id" :value="c.name">{{ c.name }}</a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="封面">
          <a-space>
            <a-input v-model="editForm.coverUrl" placeholder="可选：上传封面或粘贴 URL" style="width: 420px" />
            <a-upload :show-file-list="false" :custom-request="handleEditCoverUpload">
              <a-button :loading="editCoverUploading">上传到 MinIO</a-button>
            </a-upload>
          </a-space>
        </a-form-item>
        <a-form-item label="内容 (Markdown)" required>
          <div ref="editEditorRef" class="tpl-editor"></div>
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:visible="useModalVisible"
      title="使用模板创建文档"
      :ok-loading="using"
      @ok="submitUse"
      @cancel="resetUse"
    >
      <a-form :model="useForm" layout="vertical">
        <a-form-item label="知识库" required>
          <a-select v-model="useForm.kbId" placeholder="请选择知识库">
            <a-option v-for="kb in kbOptions" :key="kb.id" :value="kb.id">
              {{ kb.name }}
            </a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="文档标题 (可选)">
          <a-input v-model="useForm.title" placeholder="不填则使用模板名" allow-clear />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:visible="previewVisible" title="模板预览" :footer="false" :width="900" @cancel="closePreview">
      <a-spin :loading="previewLoading" style="width: 100%">
        <div ref="previewRef" class="tpl-preview"></div>
      </a-spin>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Message, Modal } from '@arco-design/web-vue'
import Vditor from 'vditor'
import 'vditor/dist/index.css'
import { createDocFromTemplate, createTemplate, deleteTemplate, getTemplate, getTemplates, updateTemplate, uploadTemplateCover, type Template } from '@/api/template'
import { useTeamStore } from '@/stores/team'
import { useKbStore } from '@/stores/kb'
import { useUserStore } from '@/stores/user'
import { listTemplateCategories, type TemplateCategory } from '@/api/templateCategory'
import { aiGenerateTemplate, aiReviewTemplate } from '@/api/aiTemplate'

const router = useRouter()
const teamStore = useTeamStore()
const kbStore = useKbStore()
const userStore = useUserStore()

const VDITOR_CDN = import.meta.env.VITE_VDITOR_CDN || 'https://cdn.jsdelivr.net/npm/vditor@3.11.2'

const loading = ref(false)
const templates = ref<Template[]>([])
const categories = ref<TemplateCategory[]>([])

const myTemplates = computed(() => templates.value.filter(t => t.createdBy === userStore.userId))
const marketTemplates = computed(() => templates.value.filter(t => t.isSystem || t.status === 2))

const kbOptions = computed(() => kbStore.kbs)
const categoryOptions = computed(() => categories.value)

const createVisible = ref(false)
const creating = ref(false)
const createForm = reactive<{ name: string; description: string; category: string; coverUrl: string; content: string }>({
  name: '',
  description: '',
  category: '',
  coverUrl: '',
  content: ''
})
const createEditorRef = ref<HTMLElement | null>(null)
let createVditor: Vditor | null = null
const coverUploading = ref(false)
const createAi = reactive<{ idea: string; loading: boolean; tags: string[]; coverCopy: string; score: number | null }>({
  idea: '',
  loading: false,
  tags: [],
  coverCopy: '',
  score: null
})

const editVisible = ref(false)
const editing = ref(false)
const editForm = reactive<{ id: number | null; name: string; description: string; category: string; coverUrl: string; content: string }>({
  id: null,
  name: '',
  description: '',
  category: '',
  coverUrl: '',
  content: ''
})
const editEditorRef = ref<HTMLElement | null>(null)
let editVditor: Vditor | null = null
const editCoverUploading = ref(false)
const editAi = reactive<{ idea: string; loading: boolean; tags: string[]; coverCopy: string; score: number | null }>({
  idea: '',
  loading: false,
  tags: [],
  coverCopy: '',
  score: null
})

const useModalVisible = ref(false)
const using = ref(false)
const useForm = reactive<{ templateId: number | null; kbId: number | null; title: string }>({
  templateId: null,
  kbId: null,
  title: ''
})

onMounted(async () => {
  await refreshTemplates()
  categories.value = await listTemplateCategories()
})

async function refreshTemplates() {
  loading.value = true
  try {
    templates.value = await getTemplates()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  createVisible.value = true
}

function resetCreate() {
  createVisible.value = false
  createForm.name = ''
  createForm.description = ''
  createForm.category = ''
  createForm.coverUrl = ''
  createForm.content = ''
  createAi.idea = ''
  createAi.loading = false
  createAi.tags = []
  createAi.coverCopy = ''
  createAi.score = null
  createVditor?.destroy()
  createVditor = null
}

async function submitCreate() {
  if (!createForm.name.trim()) return Message.warning('请输入模板名称')
  const content = createVditor?.getValue() || ''
  if (!content.trim()) return Message.warning('请输入模板内容')

  creating.value = true
  try {
    await createTemplate({
      name: createForm.name.trim(),
      description: createForm.description.trim() || undefined,
      category: createForm.category.trim() || undefined,
      coverUrl: createForm.coverUrl.trim() || undefined,
      content
    })
    Message.success('已提交审核')
    resetCreate()
    await refreshTemplates()
  } finally {
    creating.value = false
  }
}

async function openEdit(id: number) {
  const tpl = await getTemplate(id)
  editForm.id = id
  editForm.name = tpl.name || ''
  editForm.description = tpl.description || ''
  editForm.category = tpl.category || ''
  editForm.coverUrl = tpl.coverUrl || ''
  editForm.content = tpl.content || ''
  editVisible.value = true
  // Best-effort: in case editor is already ready (e.g. fast reopen), sync content.
  await nextTick()
  editVditor?.setValue(editForm.content || '')
}

function resetEdit() {
  editVisible.value = false
  editForm.id = null
  editForm.name = ''
  editForm.description = ''
  editForm.category = ''
  editForm.coverUrl = ''
  editForm.content = ''
  editAi.idea = ''
  editAi.loading = false
  editAi.tags = []
  editAi.coverCopy = ''
  editAi.score = null
  editVditor?.destroy()
  editVditor = null
}

async function aiGenerateForCreate() {
  const idea = createAi.idea.trim()
  if (!idea) return Message.warning('请输入一句话需求')
  createAi.loading = true
  try {
    const res = await aiGenerateTemplate({ idea, categories: categoryOptions.value.map(c => c.name) })
    if (res.name) createForm.name = res.name
    if (res.description && !createForm.description) createForm.description = res.description
    if (res.category) createForm.category = res.category
    if (res.coverCopy) createAi.coverCopy = res.coverCopy
    createAi.tags = Array.isArray(res.tags) ? res.tags : []
    const md = res.markdown || ''
    if (md && createVditor) {
      createVditor.setValue(md)
    } else if (md) {
      createForm.content = md
    }
    Message.success('AI 生成完成')
  } finally {
    createAi.loading = false
  }
}

async function aiReviewForCreate() {
  const md = createVditor?.getValue() || createForm.content || ''
  if (!md.trim()) return Message.warning('请先填写模板内容')
  createAi.loading = true
  try {
    const res = await aiReviewTemplate({ markdown: md, categories: categoryOptions.value.map(c => c.name) })
    createAi.score = typeof res.score === 'number' ? res.score : null
    if (res.suggestedCategory && !createForm.category) createForm.category = res.suggestedCategory
    createAi.tags = Array.isArray(res.suggestedTags) && res.suggestedTags.length ? res.suggestedTags : createAi.tags
    if (res.coverCopy) createAi.coverCopy = res.coverCopy
    Modal.info({
      title: 'AI 质检结果',
      content: `评分：${createAi.score ?? '-'}\n\n问题：\n${(res.issues || []).map(i => `- ${i}`).join('\n') || '无'}\n\n占位符建议：\n${(res.placeholderSuggestions || []).map(i => `- ${i}`).join('\n') || '无'}`
    })
  } finally {
    createAi.loading = false
  }
}

async function aiGenerateForEdit() {
  const idea = editAi.idea.trim()
  if (!idea) return Message.warning('请输入一句话需求')
  editAi.loading = true
  try {
    const res = await aiGenerateTemplate({ idea, categories: categoryOptions.value.map(c => c.name) })
    if (res.name && !editForm.name) editForm.name = res.name
    if (res.description && !editForm.description) editForm.description = res.description
    if (res.category && !editForm.category) editForm.category = res.category
    if (res.coverCopy) editAi.coverCopy = res.coverCopy
    editAi.tags = Array.isArray(res.tags) ? res.tags : []
    const md = res.markdown || ''
    if (md && editVditor) {
      editVditor.setValue(md)
    } else if (md) {
      editForm.content = md
    }
    Message.success('AI 生成完成')
  } finally {
    editAi.loading = false
  }
}

async function aiReviewForEdit() {
  const md = editVditor?.getValue() || editForm.content || ''
  if (!md.trim()) return Message.warning('请先填写模板内容')
  editAi.loading = true
  try {
    const res = await aiReviewTemplate({ markdown: md, categories: categoryOptions.value.map(c => c.name) })
    editAi.score = typeof res.score === 'number' ? res.score : null
    if (res.suggestedCategory && !editForm.category) editForm.category = res.suggestedCategory
    editAi.tags = Array.isArray(res.suggestedTags) && res.suggestedTags.length ? res.suggestedTags : editAi.tags
    if (res.coverCopy) editAi.coverCopy = res.coverCopy
    Modal.info({
      title: 'AI 质检结果',
      content: `评分：${editAi.score ?? '-'}\n\n问题：\n${(res.issues || []).map(i => `- ${i}`).join('\n') || '无'}\n\n占位符建议：\n${(res.placeholderSuggestions || []).map(i => `- ${i}`).join('\n') || '无'}`
    })
  } finally {
    editAi.loading = false
  }
}

async function submitEdit() {
  if (!editForm.id) return
  if (!editForm.name.trim()) return Message.warning('请输入模板名称')
  const content = editVditor?.getValue() || ''
  if (!content.trim()) return Message.warning('请输入模板内容')

  editing.value = true
  try {
    await updateTemplate(editForm.id, {
      name: editForm.name.trim(),
      description: editForm.description.trim() || undefined,
      category: editForm.category.trim() || undefined,
      coverUrl: editForm.coverUrl.trim() || undefined,
      content
    })
    Message.success('已保存并重新进入审核')
    resetEdit()
    await refreshTemplates()
  } finally {
    editing.value = false
  }
}

function handleDelete(id: number, name: string) {
  Modal.confirm({
    title: '确认删除模板？',
    content: name,
    okButtonProps: { status: 'danger' },
    onOk: async () => {
      await deleteTemplate(id)
      Message.success('已删除')
      await refreshTemplates()
    }
  })
}

async function handleUse(id: number) {
  if (!teamStore.currentTeamId) return Message.warning('请先选择空间')
  if (kbStore.kbs.length === 0) await kbStore.fetchKbs(teamStore.currentTeamId)
  if (kbStore.kbs.length === 0) return Message.warning('当前团队暂无知识库，请先创建知识库')

  useForm.templateId = id
  useForm.kbId = kbStore.currentKbId || kbStore.kbs[0]?.id || null
  useForm.title = ''
  useModalVisible.value = true
}

function resetUse() {
  useModalVisible.value = false
  useForm.templateId = null
  useForm.kbId = null
  useForm.title = ''
}

async function submitUse() {
  if (!useForm.templateId) return
  if (!useForm.kbId) return Message.warning('请选择知识库')

  using.value = true
  try {
    const doc = await createDocFromTemplate(
      useForm.templateId,
      useForm.kbId,
      undefined,
      useForm.title ? useForm.title : undefined
    )
    Message.success('创建成功')
    resetUse()
    router.push(`/app/kb/${doc.kbId}/doc/${doc.id}/edit`)
  } finally {
    using.value = false
  }
}

// --- Preview ---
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

watch(createVisible, async (v) => {
  if (!v) return
  await nextTick()
  if (!createEditorRef.value) return
  createVditor?.destroy()
  createVditor = new Vditor(createEditorRef.value, {
    height: 360,
    mode: 'ir',
    cdn: VDITOR_CDN,
    cache: { enable: false },
    placeholder: '请输入模板内容（Markdown）...'
  })
})

watch(editVisible, async (v) => {
  if (!v) return
  await nextTick()
  if (!editEditorRef.value) return
  editVditor?.destroy()
  editVditor = new Vditor(editEditorRef.value, {
    height: 360,
    mode: 'ir',
    cdn: VDITOR_CDN,
    cache: { enable: false },
    placeholder: '请输入模板内容（Markdown）...',
    after: () => {
      // Vditor needs after() to ensure setValue works reliably.
      editVditor?.setValue(editForm.content || '')
    }
  })
})

onUnmounted(() => {
  createVditor?.destroy()
  editVditor?.destroy()
})

async function handleCreateCoverUpload(option: any) {
  const file: File | undefined = option?.fileItem?.file
  if (!file) return
  coverUploading.value = true
  try {
    const url = await uploadTemplateCover(file)
    createForm.coverUrl = url
    option?.onSuccess?.(url)
  } catch (e: any) {
    option?.onError?.(e)
  } finally {
    coverUploading.value = false
  }
}

async function handleEditCoverUpload(option: any) {
  const file: File | undefined = option?.fileItem?.file
  if (!file) return
  editCoverUploading.value = true
  try {
    const url = await uploadTemplateCover(file)
    editForm.coverUrl = url
    option?.onSuccess?.(url)
  } catch (e: any) {
    option?.onError?.(e)
  } finally {
    editCoverUploading.value = false
  }
}
</script>

<style scoped>
.page-container { max-width: 1200px; margin: 0 auto; padding: 24px; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 24px; }
.page-header h1 { margin: 0; }
.template-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 16px; }
.tpl-cover-wrap { height: 140px; background: var(--color-fill-2); border-bottom: 1px solid var(--akasha-border-light); display: flex; align-items: center; justify-content: center; overflow: hidden; }
.tpl-cover { width: 100%; height: 100%; object-fit: cover; display: block; }
.tpl-cover-placeholder { font-size: 12px; color: var(--akasha-text-secondary); }
.tpl-editor { border: 1px solid var(--akasha-border-light); border-radius: 8px; overflow: hidden; }
.tpl-preview { min-height: 320px; padding: 12px 8px; }
</style>
