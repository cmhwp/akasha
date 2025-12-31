<template>
  <div style="padding: 24px">
    <a-spin :loading="true" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getDoc } from '@/api/doc'

const route = useRoute()
const router = useRouter()

const docId = computed(() => Number(route.params.docId))
const isEdit = computed(() => route.path.endsWith('/edit'))

onMounted(async () => {
  const doc = await getDoc(docId.value)
  const target = isEdit.value
    ? `/app/kb/${doc.kbId}/doc/${docId.value}/edit`
    : `/app/kb/${doc.kbId}/doc/${docId.value}`
  router.replace(target)
})
</script>
