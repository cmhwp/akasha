<template>
  <div class="comment-item">
    <div class="comment-main">
      <UserAvatar
        :src="comment.creatorAvatar"
        :text="(comment.creatorName || 'U').charAt(0)"
        :size="level === 0 ? 36 : 32"
        class="comment-avatar"
      />

      <div class="comment-content">
        <div class="comment-header">
          <span class="comment-author">{{ comment.creatorName }}</span>
          <!-- 显示@提及 -->
          <template v-if="comment.replyToName && level > 0">
            <span class="reply-arrow">→</span>
            <span class="reply-to">@{{ comment.replyToName }}</span>
          </template>
          <span class="comment-time">{{ formatRelativeTime(comment.createdAt) }}</span>
        </div>

        <div class="comment-body">{{ comment.content }}</div>

        <div v-if="comment.quoteText" class="comment-quote">
          <icon-quote />
          <span>{{ comment.quoteText }}</span>
        </div>

        <div class="comment-actions" v-if="!readonly">
          <a-button type="text" size="mini" @click="handleReply">
            <template #icon><icon-message /></template>
            回复
          </a-button>
          <a-button type="text" size="mini" @click="handleEdit" v-if="canEdit">
            <template #icon><icon-edit /></template>
            编辑
          </a-button>
          <a-button type="text" size="mini" status="danger" @click="handleDelete" v-if="canDelete">
            <template #icon><icon-delete /></template>
            删除
          </a-button>
        </div>
      </div>
    </div>

    <!-- 子评论 - 最多显示2层，超过2层的扁平化显示 -->
    <div v-if="replies.length > 0 && level < maxLevel" class="comment-children">
      <div class="children-toggle">
        <a-button type="text" size="mini" @click="toggleReplies">
          <template #icon>
            <icon-right v-if="collapsed" />
            <icon-down v-else />
          </template>
          {{ collapsed ? `展开回复 (${replies.length})` : '收起回复' }}
        </a-button>
      </div>
      <div v-show="!collapsed">
        <CommentItem
          v-for="child in replies"
          :key="child.id"
          :comment="child"
          :level="level + 1"
          :max-level="maxLevel"
          :readonly="readonly"
          @reply="$emit('reply', $event)"
          @edit="$emit('edit', $event)"
          @delete="$emit('delete', $event)"
        />
      </div>
    </div>

    <!-- 达到最大层级时，扁平化显示所有深层回复 -->
    <div v-if="replies.length > 0 && level === maxLevel" class="comment-children-flat">
      <div class="flat-replies-hint">
        <icon-double-down />
        <span>共 {{ flattenedReplies.length }} 条回复</span>
        <a-button type="text" size="mini" @click="toggleReplies">
          <template #icon>
            <icon-right v-if="collapsed" />
            <icon-down v-else />
          </template>
          {{ collapsed ? '展开' : '收起' }}
        </a-button>
      </div>
      <div v-show="!collapsed">
        <CommentItem
          v-for="child in flattenedReplies"
          :key="child.id"
          :comment="child"
          :level="maxLevel + 1"
          :max-level="maxLevel"
          :readonly="readonly"
          @reply="$emit('reply', $event)"
          @edit="$emit('edit', $event)"
          @delete="$emit('delete', $event)"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watchEffect } from 'vue'
import { useUserStore } from '@/stores/user'
import { formatRelativeTime } from '@/utils/format'
import UserAvatar from '@/components/common/UserAvatar.vue'
import type { Comment } from '@/types'

const props = withDefaults(
  defineProps<{
    comment: Comment
    level?: number
    maxLevel?: number
    readonly?: boolean
  }>(),
  {
    level: 0,
    maxLevel: 2
  }
)

const emit = defineEmits<{
  reply: [comment: Comment]
  edit: [comment: Comment]
  delete: [comment: Comment]
}>()

const userStore = useUserStore()

const replies = computed(() => props.comment.replies || [])

const collapsed = ref(false)
watchEffect(() => {
  // Default: collapse nested replies (level >= 1), and collapse deep flattened replies when many.
  if (props.level >= 1) {
    collapsed.value = true
    return
  }
  if (props.level === props.maxLevel && flattenedReplies.value.length > 3) {
    collapsed.value = true
    return
  }
  collapsed.value = false
})

// 扁平化所有子回复（用于超过最大层级时）
const flattenedReplies = computed(() => {
  const result: Comment[] = []
  const flatten = (comments: Comment[]) => {
    comments.forEach((c) => {
      result.push(c)
      if (c.replies && c.replies.length > 0) {
        flatten(c.replies)
      }
    })
  }
  flatten(replies.value)
  return result
})

const canEdit = computed(() => {
  return props.comment.createdBy === userStore.userId
})

const canDelete = computed(() => {
  return props.comment.createdBy === userStore.userId || userStore.isAdmin
})

function handleReply() {
  emit('reply', props.comment)
}

function handleEdit() {
  emit('edit', props.comment)
}

function handleDelete() {
  emit('delete', props.comment)
}

function toggleReplies() {
  collapsed.value = !collapsed.value
}
</script>

<style scoped>
.comment-item {
  margin-bottom: 16px;
}

.comment-main {
  display: flex;
  gap: 12px;
}

.comment-avatar {
  flex-shrink: 0;
  background-color: var(--akasha-primary);
  color: white;
}

.comment-content {
  flex: 1;
  min-width: 0;
}

.comment-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.comment-author {
  font-weight: 500;
  color: var(--akasha-text-title);
}

.reply-arrow {
  color: var(--akasha-text-disabled);
  font-size: 12px;
}

.reply-to {
  font-size: 13px;
  color: var(--akasha-primary);
  font-weight: 500;
}

.comment-time {
  font-size: 12px;
  color: var(--akasha-text-disabled);
}

.comment-body {
  color: var(--akasha-text-body);
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}

.comment-quote {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  padding: 8px 12px;
  background: var(--color-fill-2);
  border-radius: 4px;
  font-size: 13px;
  color: var(--akasha-text-secondary);
}

.comment-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.comment-children {
  margin-left: 48px;
  margin-top: 12px;
  padding-left: 16px;
  border-left: 2px solid var(--akasha-border-light);
}

.children-toggle {
  margin-bottom: 8px;
}

.comment-children-flat {
  margin-left: 48px;
  margin-top: 12px;
  padding: 16px;
  background: var(--color-fill-1);
  border-radius: 8px;
}

.flat-replies-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--akasha-border-light);
  font-size: 13px;
  color: var(--akasha-text-secondary);
  justify-content: space-between;
}
</style>
