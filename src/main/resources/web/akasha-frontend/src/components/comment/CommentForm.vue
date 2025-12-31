<template>
  <div class="comment-form">
    <a-textarea
      v-model="content"
      placeholder="写下你的评论..."
      :max-length="500"
      show-word-limit
      :auto-size="{ minRows: 3, maxRows: 6 }"
    />
    <div class="comment-form-actions">
      <a-button type="primary" :disabled="!content.trim()" :loading="submitting" @click="handleSubmit">
        发表评论
      </a-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const emit = defineEmits<{
  submit: [content: string]
}>()

const content = ref('')
const submitting = ref(false)

async function handleSubmit() {
  if (!content.value.trim()) return

  submitting.value = true
  try {
    emit('submit', content.value)
    content.value = ''
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.comment-form {
  margin-bottom: 16px;
}

.comment-form-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}
</style>
