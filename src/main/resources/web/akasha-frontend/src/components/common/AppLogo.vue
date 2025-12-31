<template>
  <div class="app-logo">
    <div class="logo-icon">
      <icon-book :size="size" />
    </div>
    <span v-if="showText" class="logo-text" :style="{ fontSize: textSize }">Akasha</span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    size?: number
    showText?: boolean
  }>(),
  {
    size: 24,
    showText: true
  }
)

const textSize = computed(() => `${props.size}px`)
</script>

<style scoped>
.app-logo {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--akasha-primary);
}

.logo-icon {
  display: flex;
  align-items: center;
  justify-content: center;
}

.logo-text {
  font-weight: 600;
  line-height: 1;
}
</style>
