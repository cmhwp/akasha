import { ref, computed } from 'vue'
import { useKbStore } from '@/stores/kb'

export function useKb() {
  const kbStore = useKbStore()
  const loading = ref(false)

  const kbs = computed(() => kbStore.kbs)
  const currentKb = computed(() => kbStore.currentKb)
  const currentKbId = computed(() => kbStore.currentKbId)
  const catalog = computed(() => kbStore.catalog)

  async function fetchKbs(teamId: number) {
    loading.value = true
    try {
      return await kbStore.fetchKbs(teamId)
    } finally {
      loading.value = false
    }
  }

  async function fetchCatalog(kbId: number) {
    return await kbStore.fetchCatalog(kbId)
  }

  function setCurrentKb(kbId: number) {
    kbStore.setCurrentKb(kbId)
  }

  return {
    kbs,
    currentKb,
    currentKbId,
    catalog,
    loading,
    fetchKbs,
    fetchCatalog,
    setCurrentKb
  }
}
