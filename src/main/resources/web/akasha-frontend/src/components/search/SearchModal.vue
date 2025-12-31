<template>
  <a-modal
    v-model:visible="visible"
    :footer="false"
    :closable="false"
    :mask-closable="true"
    :width="600"
    class="search-modal"
    @cancel="handleClose"
  >
    <div class="search-container">
      <a-input-group>
        <a-input
          v-model="keyword"
          placeholder="搜索文档..."
          size="large"
          allow-clear
          @input="handleSearch"
          @keydown="handleKeydown"
        >
          <template #prefix>
            <icon-search />
          </template>
        </a-input>
        <a-button type="text" :disabled="loading" @click="aiMode = !aiMode">{{ aiMode ? 'AI语义' : '关键词' }}</a-button>
      </a-input-group>

      <a-tabs v-model:active-key="tab" size="small" style="padding: 8px 12px 0">
        <a-tab-pane key="search" title="搜索" />
        <a-tab-pane v-if="currentKbId" key="qa" title="问答(当前KB)" />
      </a-tabs>

      <div v-if="loading" class="search-loading">
        <a-spin />
      </div>

      <div v-else-if="tab === 'qa' && currentKbId" class="search-results">
        <div style="padding: 12px 16px">
          <a-textarea
            v-model="qaQuestion"
            placeholder="基于当前知识库提问…"
            :auto-size="{ minRows: 2, maxRows: 5 }"
          />
          <a-space style="margin-top: 8px">
            <a-button type="primary" size="small" :loading="qaLoading" @click="submitQa">提问</a-button>
            <a-button size="small" :disabled="qaLoading" @click="qaAnswer = ''; qaCitations = []">清空</a-button>
          </a-space>

          <div v-if="qaAnswer" style="margin-top: 12px; white-space: pre-wrap; line-height: 1.6">
            {{ qaAnswer }}
          </div>
          <div v-if="qaCitations.length > 0" style="margin-top: 10px">
            <div style="font-size: 12px; color: var(--akasha-text-secondary); margin-bottom: 6px">引用</div>
            <div v-for="(c, idx) in qaCitations" :key="idx" class="search-item" style="cursor: pointer" @click="openDoc(c.docId)">
              <div class="search-item-title">
                <icon-file />
                <span>#{{ idx + 1 }} {{ c.title || ('doc-' + c.docId) }}</span>
              </div>
              <div class="search-item-highlight">{{ c.quote }}</div>
            </div>
          </div>
        </div>
      </div>

      <div v-else-if="results.length > 0" class="search-results">
        <div
          v-for="(item, index) in results"
          :key="item.id"
          class="search-item"
          :class="{ active: activeIndex === index }"
          @click="handleSelect(item)"
          @mouseenter="activeIndex = index"
        >
          <div class="search-item-title">
            <icon-file />
            <span v-html="item.title"></span>
          </div>
          <div class="search-item-highlight" v-html="item.highlight"></div>
          <div class="search-item-meta">
            <span>{{ item.kbName }}</span>
            <span class="separator">·</span>
            <span>{{ item.teamName }}</span>
          </div>
        </div>
      </div>

      <div v-else-if="keyword && !loading" class="search-empty">
        <icon-empty />
        <span>没有找到相关文档</span>
      </div>

      <div class="search-tips">
        <span><kbd>↑</kbd><kbd>↓</kbd> 导航</span>
        <span><kbd>Enter</kbd> 选择</span>
        <span><kbd>Esc</kbd> 关闭</span>
      </div>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAppStore } from '@/stores/app'
import { search } from '@/api/search'
import { aiKbQa, aiSemanticSearch, type AiKbQaCitation } from '@/api/aiSearch'
import type { SearchHit } from '@/types'
import { useDebounceFn } from '@vueuse/core'

const router = useRouter()
const route = useRoute()
const appStore = useAppStore()

const keyword = ref('')
const results = ref<SearchHit[]>([])
const loading = ref(false)
const activeIndex = ref(0)
const aiMode = ref(false)
const tab = ref<'search' | 'qa'>('search')

const currentKbId = computed<number | null>(() => {
  const kbId = Number((route.params as any)?.kbId)
  return Number.isFinite(kbId) && kbId > 0 ? kbId : null
})

const qaQuestion = ref('')
const qaLoading = ref(false)
const qaAnswer = ref('')
const qaCitations = ref<AiKbQaCitation[]>([])

const visible = computed({
  get: () => appStore.searchModalVisible,
  set: (val) => {
    if (!val) appStore.hideSearchModal()
  }
})

watch(visible, (val) => {
  if (val) {
    keyword.value = ''
    results.value = []
    activeIndex.value = 0
    aiMode.value = false
    tab.value = 'search'
    qaQuestion.value = ''
    qaAnswer.value = ''
    qaCitations.value = []
  }
})

const doSearch = useDebounceFn(async (q: string) => {
  if (!q.trim()) {
    results.value = []
    return
  }

  loading.value = true
  try {
    if (aiMode.value) {
      const res = await aiSemanticSearch({ q, kbId: currentKbId.value || undefined, size: 10 })
      results.value = res.hits
    } else {
      const res = await search({ q, size: 10, kbId: currentKbId.value || undefined })
      results.value = res.hits
    }
    activeIndex.value = 0
  } catch {
    results.value = []
  } finally {
    loading.value = false
  }
}, 300)

function handleSearch() {
  doSearch(keyword.value)
}

function handleKeydown(e: KeyboardEvent) {
  switch (e.key) {
    case 'ArrowDown':
      e.preventDefault()
      activeIndex.value = Math.min(activeIndex.value + 1, results.value.length - 1)
      break
    case 'ArrowUp':
      e.preventDefault()
      activeIndex.value = Math.max(activeIndex.value - 1, 0)
      break
    case 'Enter':
      e.preventDefault()
      if (results.value[activeIndex.value]) {
        handleSelect(results.value[activeIndex.value]!)
      }
      break
    case 'Escape':
      handleClose()
      break
  }
}

function handleSelect(item: SearchHit) {
  handleClose()
  router.push(`/app/doc/${item.id}`)
}

function openDoc(docId: number) {
  handleClose()
  router.push(`/app/doc/${docId}`)
}

function handleClose() {
  appStore.hideSearchModal()
}

async function submitQa() {
  const kbId = currentKbId.value
  if (!kbId) return
  const q = qaQuestion.value.trim() || keyword.value.trim()
  if (!q) return
  qaLoading.value = true
  try {
    const res = await aiKbQa(kbId, { question: q })
    qaAnswer.value = res.answer || ''
    qaCitations.value = Array.isArray(res.citations) ? (res.citations as AiKbQaCitation[]) : []
  } finally {
    qaLoading.value = false
  }
}
</script>

<style scoped>
.search-modal :deep(.arco-modal-body) {
  padding: 0;
}

.search-container {
  display: flex;
  flex-direction: column;
}

.search-container :deep(.arco-input-wrapper) {
  border: none;
  border-bottom: 1px solid var(--akasha-border-light);
  border-radius: 0;
}

.search-loading {
  display: flex;
  justify-content: center;
  padding: 40px;
}

.search-results {
  max-height: 400px;
  overflow-y: auto;
}

.search-item {
  padding: 12px 16px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.search-item:hover,
.search-item.active {
  background-color: var(--color-fill-2);
}

.search-item-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 500;
  color: var(--akasha-text-title);
}

.search-item-title :deep(em) {
  color: var(--akasha-primary);
  font-style: normal;
}

.search-item-highlight {
  margin-top: 4px;
  font-size: 13px;
  color: var(--akasha-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.search-item-highlight :deep(em) {
  color: var(--akasha-primary);
  font-style: normal;
  font-weight: 500;
}

.search-item-meta {
  margin-top: 4px;
  font-size: 12px;
  color: var(--akasha-text-disabled);
}

.search-item-meta .separator {
  margin: 0 4px;
}

.search-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 40px;
  color: var(--akasha-text-secondary);
}

.search-tips {
  display: flex;
  justify-content: center;
  gap: 16px;
  padding: 12px;
  font-size: 12px;
  color: var(--akasha-text-disabled);
  border-top: 1px solid var(--akasha-border-light);
}

.search-tips kbd {
  padding: 2px 6px;
  background-color: var(--color-fill-2);
  border-radius: 4px;
  font-family: inherit;
}
</style>
