<template>
  <a-layout class="admin-layout">
    <a-layout-sider :width="200" class="admin-sider">
      <div class="admin-logo">管理后台</div>
      <a-menu :selected-keys="[activeKey]" @menu-item-click="handleMenuClick">
        <a-menu-item key="users"><icon-user /> 用户管理</a-menu-item>
        <a-menu-item key="templates"><icon-apps /> 模板审核</a-menu-item>
        <a-menu-item key="template-categories"><icon-folder /> 模板分类</a-menu-item>
        <a-menu-item key="stats"><icon-bar-chart /> 系统统计</a-menu-item>
      </a-menu>
    </a-layout-sider>
    <a-layout-content class="admin-content">
      <router-view />
    </a-layout-content>
  </a-layout>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const activeKey = computed(() => {
  if (route.path.includes('template-categories')) return 'template-categories'
  if (route.path.includes('templates')) return 'templates'
  if (route.path.includes('stats')) return 'stats'
  return 'users'
})

function handleMenuClick(key: string) {
  router.push(`/admin/${key}`)
}
</script>

<style scoped>
.admin-layout { min-height: 100vh; }
.admin-sider { background: var(--akasha-bg-content); border-right: 1px solid var(--akasha-border-light); }
.admin-logo { padding: 16px; font-size: 18px; font-weight: 600; color: var(--akasha-primary); border-bottom: 1px solid var(--akasha-border-light); }
.admin-content { padding: 24px; background: var(--akasha-bg-base); }
</style>
