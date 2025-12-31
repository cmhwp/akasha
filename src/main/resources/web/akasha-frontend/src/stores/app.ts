import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getItem, setItem } from '@/utils/storage'

const THEME_KEY = 'akasha_theme'
const SIDEBAR_COLLAPSED_KEY = 'akasha_sidebar_collapsed'

export type ThemeMode = 'light' | 'dark' | 'system'

export const useAppStore = defineStore('app', () => {
  // 状态
  const theme = ref<ThemeMode>(getItem<ThemeMode>(THEME_KEY) || 'light')
  const sidebarCollapsed = ref<boolean>(getItem<boolean>(SIDEBAR_COLLAPSED_KEY) || false)
  const globalLoading = ref(false)
  const searchModalVisible = ref(false)

  // 计算属性
  const isDark = computed(() => {
    if (theme.value === 'system') {
      return window.matchMedia('(prefers-color-scheme: dark)').matches
    }
    return theme.value === 'dark'
  })

  // 设置主题
  function setTheme(mode: ThemeMode) {
    theme.value = mode
    setItem(THEME_KEY, mode)
    applyTheme()
  }

  // 应用主题
  function applyTheme() {
    if (isDark.value) {
      document.body.setAttribute('arco-theme', 'dark')
    } else {
      document.body.removeAttribute('arco-theme')
    }
  }

  // 切换主题
  function toggleTheme() {
    setTheme(isDark.value ? 'light' : 'dark')
  }

  // 切换侧边栏
  function toggleSidebar() {
    sidebarCollapsed.value = !sidebarCollapsed.value
    setItem(SIDEBAR_COLLAPSED_KEY, sidebarCollapsed.value)
  }

  // 设置侧边栏状态
  function setSidebarCollapsed(collapsed: boolean) {
    sidebarCollapsed.value = collapsed
    setItem(SIDEBAR_COLLAPSED_KEY, collapsed)
  }

  // 显示全局搜索
  function showSearchModal() {
    searchModalVisible.value = true
  }

  // 隐藏全局搜索
  function hideSearchModal() {
    searchModalVisible.value = false
  }

  // 设置全局加载状态
  function setGlobalLoading(loading: boolean) {
    globalLoading.value = loading
  }

  // 初始化
  function init() {
    applyTheme()

    // 监听系统主题变化
    if (theme.value === 'system') {
      window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', applyTheme)
    }
  }

  return {
    theme,
    sidebarCollapsed,
    globalLoading,
    searchModalVisible,
    isDark,
    setTheme,
    toggleTheme,
    toggleSidebar,
    setSidebarCollapsed,
    showSearchModal,
    hideSearchModal,
    setGlobalLoading,
    init
  }
})
