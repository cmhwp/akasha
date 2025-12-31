<template>
  <div class="empty-state">
    <div class="empty-icon">
      <component :is="icon" :size="iconSize" />
    </div>
    <div class="empty-title" v-if="title">{{ title }}</div>
    <div class="empty-description" v-if="description">{{ description }}</div>
    <div class="empty-actions" v-if="$slots.default">
      <slot></slot>
    </div>
  </div>
</template>

<script setup lang="ts">
import { type Component } from 'vue'
import { IconEmpty } from '@arco-design/web-vue/es/icon'

withDefaults(
  defineProps<{
    icon?: Component
    iconSize?: number
    title?: string
    description?: string
  }>(),
  {
    icon: IconEmpty as any,
    iconSize: 64
  }
)
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
  color: var(--akasha-text-secondary);
}

.empty-icon {
  opacity: 0.5;
  margin-bottom: 16px;
}

.empty-title {
  font-size: 16px;
  font-weight: 500;
  color: var(--akasha-text-title);
  margin-bottom: 8px;
}

.empty-description {
  font-size: 14px;
  color: var(--akasha-text-secondary);
  margin-bottom: 16px;
}

.empty-actions {
  margin-top: 8px;
}
</style>
