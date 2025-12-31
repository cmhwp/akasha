<template>
  <a-layout class="main-layout">
    <!-- 顶部导航栏 -->
    <a-layout-header class="main-header">
      <Navbar />
    </a-layout-header>

    <!-- 主内容区 -->
    <a-layout-content class="main-content">
      <router-view v-slot="{ Component }">
          <component :is="Component" />
      </router-view>
    </a-layout-content>
  </a-layout>

  <!-- 全局搜索弹窗 -->
  <SearchModal />
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useAppStore } from '@/stores/app'
import Navbar from './Navbar.vue'
import SearchModal from '@/components/search/SearchModal.vue'

const appStore = useAppStore()

onMounted(() => {
  appStore.init()
})
</script>

<style scoped>
.main-layout {
  min-height: 100vh;
  background-color: var(--akasha-bg-base);
}

.main-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  height: 56px;
  padding: 0;
  background-color: var(--akasha-bg-content);
  border-bottom: 1px solid var(--akasha-border-light);
}

.main-content {
  margin-top: 56px;
  min-height: calc(100vh - 56px);
}
</style>
