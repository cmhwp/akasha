<template>
  <div class="loading-container">
    <a-spin :size="size" :tip="tip" />
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    size?: number
    tip?: string
  }>(),
  {
    size: 32
  }
)
</script>

<style scoped>
.loading-container {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 200px;
  width: 100%;
}
</style>
