import type { Router } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getToken } from '@/utils/storage'

export function setupRouterGuards(router: Router) {
  router.beforeEach(async (to, _from, next) => {
    // 设置页面标题
    document.title = to.meta.title ? `${to.meta.title} - Akasha` : 'Akasha'

    const token = getToken()
    const userStore = useUserStore()

    // 需要登录的页面
    if (to.meta.requiresAuth) {
      if (!token) {
        // 未登录，跳转登录页
        next({ path: '/login', query: { redirect: to.fullPath } })
        return
      }

      // 已有 token，但还没获取用户信息
      if (!userStore.userInfo) {
        try {
          await userStore.fetchUserInfo()
        } catch {
          // 获取用户信息失败，清除 token 并跳转登录
          userStore.logout()
          next({ path: '/login', query: { redirect: to.fullPath } })
          return
        }
      }

      // 需要管理员权限
      if (to.meta.requiresAdmin) {
        if (!userStore.isAdmin) {
          const ok = await userStore.checkAdmin()
          if (!ok) {
            next({ path: '/app/spaces' })
            return
          }
        }
      }
    }

    // 已登录用户访问登录/注册页，跳转到首页
    if (to.meta.guest && token) {
      next({ path: '/app/spaces' })
      return
    }

    next()
  })

  router.afterEach(() => {
    // 路由切换后的处理，如关闭加载状态等
  })
}
