<template>
  <div class="page-container">
    <h1>个人资料</h1>
    <a-form :model="form" layout="vertical" @submit="handleSubmit">
      <a-form-item label="头像">
        <a-space>
          <a-avatar :size="80" :image-url="userStore.avatar || undefined">
            {{ userStore.nickname?.charAt(0) || 'U' }}
          </a-avatar>
          <a-upload :show-file-list="false" :custom-request="handleAvatarUpload">
            <a-button :loading="avatarUploading">更换头像</a-button>
          </a-upload>
        </a-space>
      </a-form-item>
      <a-form-item label="用户名">
        <a-input :model-value="userStore.username" disabled />
      </a-form-item>
      <a-form-item label="昵称">
        <a-input v-model="form.nickname" placeholder="请输入昵称" />
      </a-form-item>
      <a-form-item label="邮箱">
        <a-input v-model="form.email" placeholder="请输入邮箱" />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" html-type="submit" :loading="loading">保存</a-button>
      </a-form-item>
    </a-form>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { Message } from '@arco-design/web-vue'
import { uploadAvatar } from '@/api/auth'

const userStore = useUserStore()
const loading = ref(false)
const avatarUploading = ref(false)
const form = reactive({ nickname: '', email: '' })

onMounted(() => {
  form.nickname = userStore.userInfo?.nickname || ''
  form.email = userStore.userInfo?.email || ''
})

async function handleSubmit() {
  loading.value = true
  try {
    await userStore.updateProfile(form)
    Message.success('保存成功')
  } finally {
    loading.value = false
  }
}

async function handleAvatarUpload(option: any) {
  const file: File | undefined = option?.fileItem?.file
  if (!file) return
  avatarUploading.value = true
  try {
    const url = await uploadAvatar(file)
    userStore.setAvatar(url)
    Message.success('头像更新成功')
    option?.onSuccess?.(url)
  } catch (e: any) {
    option?.onError?.(e)
  } finally {
    avatarUploading.value = false
  }
}
</script>

<style scoped>
.page-container { max-width: 600px; margin: 0 auto; padding: 24px; }
h1 { margin-bottom: 24px; }
</style>
