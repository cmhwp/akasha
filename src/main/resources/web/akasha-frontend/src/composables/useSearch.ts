import { ref } from 'vue'
import { search as searchApi, type SearchParams } from '@/api/search'
import type { SearchHit } from '@/types'
import { useDebounceFn } from '@vueuse/core'

export function useSearch() {
  const loading = ref(false)
  const results = ref<SearchHit[]>([])
  const total = ref(0)
  const keyword = ref('')

  const doSearch = useDebounceFn(async (params: SearchParams) => {
    if (!params.q || !params.q.trim()) {
      results.value = []
      total.value = 0
      return
    }

    loading.value = true
    try {
      const res = await searchApi(params)
      results.value = res.hits
      total.value = res.total
    } catch (error) {
      console.error('Search failed:', error)
      results.value = []
      total.value = 0
    } finally {
      loading.value = false
    }
  }, 300)

  async function search(q: string, options: Partial<SearchParams> = {}) {
    keyword.value = q
    await doSearch({ q, ...options })
  }

  function clear() {
    keyword.value = ''
    results.value = []
    total.value = 0
  }

  return {
    keyword,
    results,
    total,
    loading,
    search,
    clear
  }
}
