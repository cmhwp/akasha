<template>
  <a-modal
    v-model:visible="visible"
    :title="title"
    :ok-text="okText"
    :cancel-text="cancelText"
    :ok-button-props="{ status: okStatus }"
    :ok-loading="loading"
    @ok="handleOk"
    @cancel="handleCancel"
  >
    <slot>
      <div class="confirm-content">{{ content }}</div>
    </slot>
  </a-modal>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const props = withDefaults(
  defineProps<{
    title?: string
    content?: string
    okText?: string
    cancelText?: string
    okStatus?: 'normal' | 'warning' | 'danger' | 'success'
    onOk?: () => void | Promise<void>
    onCancel?: () => void
  }>(),
  {
    title: '确认',
    okText: '确定',
    cancelText: '取消',
    okStatus: 'normal'
  }
)

const visible = defineModel<boolean>('visible', { default: false })
const loading = ref(false)

async function handleOk() {
  if (props.onOk) {
    loading.value = true
    try {
      await props.onOk()
      visible.value = false
    } finally {
      loading.value = false
    }
  } else {
    visible.value = false
  }
}

function handleCancel() {
  if (props.onCancel) {
    props.onCancel()
  }
  visible.value = false
}
</script>

<style scoped>
.confirm-content {
  padding: 8px 0;
}
</style>
