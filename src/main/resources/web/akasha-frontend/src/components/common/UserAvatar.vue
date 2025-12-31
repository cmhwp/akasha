<template>
  <a-avatar :size="size" :style="avatarStyle" v-bind="$attrs" shape="circle">
    <img v-if="src" :src="src" :alt="alt" />
    <span v-else-if="text">{{ text }}</span>
    <icon-user v-else />
  </a-avatar>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    src?: string | null
    text?: string | null
    alt?: string
    size?: number
    color?: string
  }>(),
  {
    size: 32,
    alt: 'avatar',
    color: 'var(--akasha-primary)'
  }
)

const avatarStyle = computed(() => ({
  backgroundColor: props.src ? 'transparent' : props.color,
  color: 'white'
}))
</script>
