import { ref, onMounted } from 'vue'
import { login } from '@/api/auth'
import type { LoginDTO } from '@/types'
import { useUserStore } from '@/stores/user'

export function useAuth() {
  const userStore = useUserStore()
  const loading = ref(false)

  async function loginUser(credentials: LoginDTO) {
    loading.value = true
    try {
      const result = await userStore.login(credentials)
      return result
    } finally {
      loading.value = false
    }
  }

  function logoutUser() {
    userStore.logout()
  }

  return {
    user: userStore.userInfo,
    isLoggedIn: userStore.isLoggedIn,
    isAdmin: userStore.isAdmin,
    loading,
    login: loginUser,
    logout: logoutUser
  }
}
