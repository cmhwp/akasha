import { ref, computed } from 'vue'
import { useDocStore } from '@/stores/doc'
import { getDoc, getDraft, getPublished } from '@/api/doc'

export function useDoc() {
  const docStore = useDocStore()
  const loading = ref(false)

  const currentDoc = computed(() => docStore.currentDoc)
  const draftContent = computed(() => docStore.draftContent)
  const publishedContent = computed(() => docStore.publishedContent)
  const isDirty = computed(() => docStore.isDirty)
  const saving = computed(() => docStore.saving)

  async function loadDoc(docId: number) {
    loading.value = true
    try {
      await docStore.fetchDoc(docId)
      if (docStore.currentDoc?.status === 1) {
        await docStore.loadPublished(docId)
      } else {
        await docStore.loadDraft(docId)
      }
    } finally {
      loading.value = false
    }
  }

  async function saveDraft(content: string, title?: string) {
    return await docStore.saveDraft(content, title)
  }

  function updateContent(content: string) {
    docStore.updateContent(content)
  }

  function updateTitle(title: string) {
    docStore.updateTitle(title)
  }

  return {
    currentDoc,
    draftContent,
    publishedContent,
    isDirty,
    saving,
    loading,
    loadDoc,
    saveDraft,
    updateContent,
    updateTitle
  }
}
