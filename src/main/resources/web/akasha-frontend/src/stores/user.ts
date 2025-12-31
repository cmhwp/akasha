import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { User } from '@/types'
import { login as loginApi, getCurrentUser, updateProfile as updateProfileApi } from '@/api/auth'
import type { LoginDTO, UpdateProfileDTO } from '@/types'
import { getToken, setToken, removeToken, setStoredUser, removeStoredUser, getStoredUser } from '@/utils/storage'
import { listUsers } from '@/api/admin'

export const useUserStore = defineStore('user', () => {
  // 状态
  const token = ref<string | null>(getToken())
  const userInfo = ref<User | null>(getStoredUser<User>())
  const adminChecked = ref(false)
  const adminFlag = ref(false)

  // 计算属性
  const isLoggedIn = computed(() => !!token.value && !!userInfo.value)
  const isAdmin = computed(() => userInfo.value?.admin === true || userInfo.value?.isAdmin === 1 || adminFlag.value)
  const userId = computed(() => userInfo.value?.id)
  const username = computed(() => userInfo.value?.username)
  const nickname = computed(() => userInfo.value?.nickname || userInfo.value?.username)
  const avatar = computed(() => userInfo.value?.avatar)

  // 登录
  async function login(credentials: LoginDTO) {
    const result = await loginApi(credentials)
    token.value = result.token
    userInfo.value = result.user
    adminChecked.value = false
    adminFlag.value = false
    setToken(result.token)
    setStoredUser(result.user)
    return result
  }

  // 退出登录
  function logout() {
    token.value = null
    userInfo.value = null
    adminChecked.value = false
    adminFlag.value = false
    removeToken()
    removeStoredUser()
  }

  // 获取用户信息
  async function fetchUserInfo() {
    if (!token.value) return null
    const user = await getCurrentUser()
    userInfo.value = user
    setStoredUser(user)
    return user
  }

  async function checkAdmin(): Promise<boolean> {
    if (adminChecked.value) return adminFlag.value
    adminChecked.value = true
    try {
      await listUsers({ page: 1, size: 1 })
      adminFlag.value = true
    } catch {
      adminFlag.value = false
    }
    return adminFlag.value
  }

  // 更新用户信息
  async function updateProfile(data: UpdateProfileDTO) {
    const user = await updateProfileApi(data)
    userInfo.value = user
    setStoredUser(user)
    return user
  }

  // 更新头像 (本地更新)
  function setAvatar(avatarUrl: string) {
    if (userInfo.value) {
      userInfo.value = { ...userInfo.value, avatar: avatarUrl }
      setStoredUser(userInfo.value)
    }
  }

  return {
    token,
    userInfo,
    adminChecked,
    isLoggedIn,
    isAdmin,
    userId,
    username,
    nickname,
    avatar,
    login,
    logout,
    fetchUserInfo,
    checkAdmin,
    updateProfile,
    setAvatar
  }
})
