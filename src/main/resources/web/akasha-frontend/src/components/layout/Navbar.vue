<template>
  <div class="navbar">
    <!-- 左侧: Logo + 团队切换 -->
    <div class="navbar-left">
      <router-link to="/app/dashboard" class="navbar-logo">
        <span class="logo-text">Akasha</span>
      </router-link>

      <a-divider direction="vertical" />

      <TeamSwitcher />
    </div>

    <!-- 中间: 搜索框 -->
    <div class="navbar-center">
      <a-input-search
        class="global-search"
        placeholder="搜索文档... (Ctrl+K)"
        readonly
        @click="handleSearchClick"
      >
        <template #prefix>
          <icon-search />
        </template>
      </a-input-search>
    </div>

    <!-- 右侧: 操作按钮 + 用户菜单 -->
    <div class="navbar-right">
      <a-button type="primary" @click="handleCreateDoc">
        <template #icon><icon-plus /></template>
        新建文档
      </a-button>

      <a-tooltip content="切换主题">
        <a-button class="icon-btn" @click="toggleTheme">
          <template #icon>
            <icon-sun-fill v-if="!appStore.isDark" />
            <icon-moon-fill v-else />
          </template>
        </a-button>
      </a-tooltip>

      <UserDropdown />
    </div>
  </div>
</template>

<script setup lang="ts">
import { useAppStore } from '@/stores/app'
import { useKbStore } from '@/stores/kb'
import { useRouter } from 'vue-router'
import { useEventListener } from '@vueuse/core'
import TeamSwitcher from './TeamSwitcher.vue'
import UserDropdown from './UserDropdown.vue'

const appStore = useAppStore()
const kbStore = useKbStore()
const router = useRouter()

function handleSearchClick() {
  appStore.showSearchModal()
}

function toggleTheme() {
  appStore.toggleTheme()
}

function handleCreateDoc() {
  const kbId = kbStore.currentKbId
  if (kbId) {
    router.push({ path: `/app/kb/${kbId}`, query: { create: 'doc' } })
    return
  }
  router.push('/app/kb/create')
}

// 快捷键: Ctrl+K 打开搜索
useEventListener('keydown', (e: KeyboardEvent) => {
  if ((e.ctrlKey || e.metaKey) && e.key === 'k') {
    e.preventDefault()
    appStore.showSearchModal()
  }
})
</script>

<style scoped>
.navbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 100%;
  padding: 0 20px;
}

.navbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.navbar-logo {
  display: flex;
  align-items: center;
  text-decoration: none;
}

.logo-text {
  font-size: 20px;
  font-weight: 600;
  color: var(--akasha-primary);
}

.navbar-center {
  flex: 1;
  max-width: 480px;
  margin: 0 24px;
}

.global-search {
  cursor: pointer;
}

.global-search :deep(.arco-input) {
  cursor: pointer;
}

.navbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.icon-btn {
  padding: 0 8px;
}
</style>
