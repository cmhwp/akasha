<template>
  <a-dropdown trigger="click">
    <a-avatar :size="32" class="user-avatar" :style="{ cursor: 'pointer' }">
      <img v-if="avatar" :src="avatar" alt="avatar" />
      <span v-else>{{ nickname?.charAt(0) || 'U' }}</span>
    </a-avatar>
    <template #content>
      <div class="user-info">
        <a-avatar :size="40" class="user-avatar-large">
          <img v-if="avatar" :src="avatar" alt="avatar" />
          <span v-else>{{ nickname?.charAt(0) || 'U' }}</span>
        </a-avatar>
        <div class="user-detail">
          <div class="user-nickname">{{ nickname }}</div>
          <div class="user-username">@{{ username }}</div>
        </div>
      </div>
      <a-divider style="margin: 8px 0" />
      <a-doption @click="goToProfile">
        <icon-user />
        <span>个人资料</span>
      </a-doption>
      <a-doption @click="goToSettings">
        <icon-settings />
        <span>账号设置</span>
      </a-doption>
      <a-doption v-if="isAdmin" @click="goToAdmin">
        <icon-desktop />
        <span>管理后台</span>
      </a-doption>
      <a-divider style="margin: 8px 0" />
      <a-doption @click="handleLogout" class="logout-option">
        <icon-export />
        <span>退出登录</span>
      </a-doption>
    </template>
  </a-dropdown>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useTeamStore } from '@/stores/team'
import { useKbStore } from '@/stores/kb'
import { Message } from '@arco-design/web-vue'

const router = useRouter()
const userStore = useUserStore()
const teamStore = useTeamStore()
const kbStore = useKbStore()

const nickname = computed(() => userStore.nickname)
const username = computed(() => userStore.username)
const avatar = computed(() => userStore.avatar)
const isAdmin = computed(() => userStore.isAdmin)

onMounted(() => {
  // Ensure admin menu is visible even if userInfo doesn't carry isAdmin/admin fields.
  userStore.checkAdmin().catch(() => {})
})

function goToProfile() {
  router.push('/app/profile')
}

function goToSettings() {
  router.push('/app/settings')
}

function goToAdmin() {
  router.push('/admin')
}

function handleLogout() {
  userStore.logout()
  teamStore.clearState()
  kbStore.clearState()
  Message.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.user-avatar {
  background-color: var(--akasha-primary);
  color: white;
}

.user-avatar-large {
  background-color: var(--akasha-primary);
  color: white;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
}

.user-detail {
  flex: 1;
  min-width: 0;
}

.user-nickname {
  font-weight: 500;
  color: var(--akasha-text-title);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-username {
  font-size: 12px;
  color: var(--akasha-text-secondary);
}

.logout-option {
  color: var(--color-danger-6);
}
</style>
