<template>
  <div class="comment-section">
    <div class="comment-header">
      <h3>评论 ({{ totalCount }})</h3>
    </div>

    <CommentForm v-if="!readonly" @submit="handleSubmit" />

    <a-spin :loading="loading" style="width: 100%">
      <div v-if="comments.length > 0" class="comment-list">
        <CommentItem
          v-for="comment in comments"
          :key="comment.id"
          :comment="comment"
          :readonly="readonly"
          @reply="handleReply"
          @edit="handleEdit"
          @delete="handleDelete"
        />
      </div>
      <a-empty v-else description="暂无评论" />
    </a-spin>

    <a-modal
      v-model:visible="replyVisible"
      title="回复评论"
      :ok-loading="replying"
      @ok="submitReply"
      @cancel="cancelReply"
    >
      <div class="reply-quote" v-if="replyTo">
        <div class="quote-author">{{ replyTo.creatorName }}</div>
        <div class="quote-content">{{ replyTo.content }}</div>
      </div>
      <a-textarea
        v-model="replyContent"
        placeholder="写下你的回复..."
        :max-length="500"
        show-word-limit
        :auto-size="{ minRows: 3, maxRows: 6 }"
      />
    </a-modal>

    <a-modal
      v-model:visible="editVisible"
      title="编辑评论"
      :ok-loading="editing"
      @ok="submitEdit"
      @cancel="cancelEdit"
    >
      <a-textarea
        v-model="editContent"
        placeholder="请输入内容..."
        :max-length="500"
        show-word-limit
        :auto-size="{ minRows: 3, maxRows: 8 }"
      />
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { Message } from '@arco-design/web-vue'
import { createComment, deleteComment as deleteCommentApi, getComments, updateComment as updateCommentApi } from '@/api/doc'
import type { Comment } from '@/types'
import CommentForm from './CommentForm.vue'
import CommentItem from './CommentItem.vue'

const props = defineProps<{
  docId: number
  readonly?: boolean
}>()

const loading = ref(false)
const comments = ref<Comment[]>([])
const totalCount = computed(() => {
  const walk = (list: Comment[]): number =>
    list.reduce<number>((acc, c) => acc + 1 + walk(c.replies || []), 0)
  return walk(comments.value)
})

const replyVisible = ref(false)
const replying = ref(false)
const replyTo = ref<Comment | null>(null)
const replyContent = ref('')

const editVisible = ref(false)
const editing = ref(false)
const editTarget = ref<Comment | null>(null)
const editContent = ref('')

async function fetchComments() {
  loading.value = true
  try {
    comments.value = await getComments(props.docId)
  } finally {
    loading.value = false
  }
}

onMounted(fetchComments)

watch(
  () => props.docId,
  async () => {
    // Route switches reuse the component instance; refresh for the new docId.
    cancelReply()
    cancelEdit()
    comments.value = []
    await fetchComments()
  }
)

async function handleSubmit(content: string) {
  await createComment(props.docId, { content })
  Message.success('评论成功')
  await fetchComments()
}

function handleReply(comment: Comment) {
  replyTo.value = comment
  replyContent.value = ''
  replyVisible.value = true
}

async function submitReply() {
  if (!replyTo.value) return
  if (!replyContent.value.trim()) return Message.warning('请输入回复内容')

  replying.value = true
  try {
    await createComment(props.docId, {
      content: replyContent.value,
      parentId: replyTo.value.id
    })
    Message.success('回复成功')
    cancelReply()
    await fetchComments()
  } finally {
    replying.value = false
  }
}

function cancelReply() {
  replyVisible.value = false
  replyTo.value = null
  replyContent.value = ''
}

function handleEdit(comment: Comment) {
  editTarget.value = comment
  editContent.value = comment.content || ''
  editVisible.value = true
}

function cancelEdit() {
  editVisible.value = false
  editTarget.value = null
  editContent.value = ''
}

async function submitEdit() {
  if (!editTarget.value) return
  if (!editContent.value.trim()) return Message.warning('请输入内容')

  editing.value = true
  try {
    await updateCommentApi(editTarget.value.id, editContent.value)
    Message.success('更新成功')
    cancelEdit()
    await fetchComments()
  } finally {
    editing.value = false
  }
}

async function handleDelete(comment: Comment) {
  await deleteCommentApi(comment.id)
  Message.success('删除成功')
  await fetchComments()
}
</script>

<style scoped>
.comment-section { padding: 16px 0; }
.comment-header { margin-bottom: 16px; }
.comment-header h3 { margin: 0; font-size: 16px; font-weight: 500; }
.comment-list { margin-top: 16px; }
.reply-quote { margin-bottom: 12px; padding: 12px; background: var(--color-fill-2); border-radius: 4px; border-left: 3px solid var(--akasha-primary); }
.quote-author { font-size: 12px; font-weight: 500; color: var(--akasha-text-secondary); margin-bottom: 4px; }
.quote-content { font-size: 13px; color: var(--akasha-text-primary); }
</style>
