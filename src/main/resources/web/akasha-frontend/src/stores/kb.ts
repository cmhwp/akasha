import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { KnowledgeBase, CatalogNode } from '@/types'
import { getTeamKbs, getKb } from '@/api/kb'
import { getCatalog } from '@/api/catalog'
import { getItem, setItem } from '@/utils/storage'

const EXPANDED_KEYS_PREFIX = 'akasha_catalog_expanded_'

export const useKbStore = defineStore('kb', () => {
  // 状态
  const kbs = ref<KnowledgeBase[]>([])
  const currentKbId = ref<number | null>(null)
  const currentKbDetail = ref<KnowledgeBase | null>(null)
  const catalog = ref<CatalogNode[]>([])
  const expandedKeys = ref<string[]>([])
  const selectedKey = ref<string | null>(null)
  const loading = ref(false)
  const catalogLoading = ref(false)

  // 计算属性
  const currentKb = computed(() => {
    if (currentKbId.value) {
      return kbs.value.find(kb => kb.id === currentKbId.value) || currentKbDetail.value
    }
    return null
  })

  // 获取团队下的知识库列表
  async function fetchKbs(teamId: number) {
    loading.value = true
    try {
      kbs.value = await getTeamKbs(teamId)
      return kbs.value
    } finally {
      loading.value = false
    }
  }

  // 设置当前知识库
  function setCurrentKb(kbId: number) {
    currentKbId.value = kbId
    // 加载保存的展开状态
    const savedKeys = getItem<string[]>(`${EXPANDED_KEYS_PREFIX}${kbId}`)
    if (savedKeys) {
      expandedKeys.value = savedKeys
    } else {
      expandedKeys.value = []
    }
  }

  // 获取知识库详情
  async function fetchKbDetail(kbId: number) {
    currentKbDetail.value = await getKb(kbId)
    return currentKbDetail.value
  }

  // 获取目录树
  async function fetchCatalog(kbId: number) {
    catalogLoading.value = true
    try {
      catalog.value = await getCatalog(kbId)
      return catalog.value
    } finally {
      catalogLoading.value = false
    }
  }

  // 更新展开的节点
  function setExpandedKeys(keys: string[]) {
    expandedKeys.value = keys
    if (currentKbId.value) {
      setItem(`${EXPANDED_KEYS_PREFIX}${currentKbId.value}`, keys)
    }
  }

  // 展开节点
  function expandNode(key: string) {
    if (!expandedKeys.value.includes(key)) {
      expandedKeys.value.push(key)
      if (currentKbId.value) {
        setItem(`${EXPANDED_KEYS_PREFIX}${currentKbId.value}`, expandedKeys.value)
      }
    }
  }

  // 折叠节点
  function collapseNode(key: string) {
    expandedKeys.value = expandedKeys.value.filter(k => k !== key)
    if (currentKbId.value) {
      setItem(`${EXPANDED_KEYS_PREFIX}${currentKbId.value}`, expandedKeys.value)
    }
  }

  // 设置选中节点
  function setSelectedKey(key: string | null) {
    selectedKey.value = key
  }

  // 添加知识库
  function addKb(kb: KnowledgeBase) {
    kbs.value.push(kb)
  }

  // 更新知识库信息
  function updateKb(kbId: number, data: Partial<KnowledgeBase>) {
    const index = kbs.value.findIndex(kb => kb.id === kbId)
    if (index !== -1) {
      kbs.value[index] = { ...kbs.value[index], ...data } as KnowledgeBase
    }
    if (currentKbDetail.value?.id === kbId) {
      currentKbDetail.value = { ...currentKbDetail.value, ...data } as KnowledgeBase
    }
  }

  // 移除知识库
  function removeKb(kbId: number) {
    kbs.value = kbs.value.filter(kb => kb.id !== kbId)
    if (currentKbId.value === kbId) {
      currentKbId.value = null
      currentKbDetail.value = null
      catalog.value = []
    }
  }

  // 清除状态
  function clearState() {
    kbs.value = []
    currentKbId.value = null
    currentKbDetail.value = null
    catalog.value = []
    expandedKeys.value = []
    selectedKey.value = null
  }

  return {
    kbs,
    currentKbId,
    currentKb,
    currentKbDetail,
    catalog,
    expandedKeys,
    selectedKey,
    loading,
    catalogLoading,
    fetchKbs,
    setCurrentKb,
    fetchKbDetail,
    fetchCatalog,
    setExpandedKeys,
    expandNode,
    collapseNode,
    setSelectedKey,
    addKb,
    updateKb,
    removeKb,
    clearState
  }
})
