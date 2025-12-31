const TOKEN_KEY = 'akasha_token'
const USER_KEY = 'akasha_user'

// Token 操作
export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string): void {
  localStorage.setItem(TOKEN_KEY, token)
}

export function removeToken(): void {
  localStorage.removeItem(TOKEN_KEY)
}

// 用户信息操作
export function getStoredUser<T>(): T | null {
  const user = localStorage.getItem(USER_KEY)
  if (user) {
    try {
      return JSON.parse(user) as T
    } catch {
      return null
    }
  }
  return null
}

export function setStoredUser<T>(user: T): void {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function removeStoredUser(): void {
  localStorage.removeItem(USER_KEY)
}

// 清除所有存储
export function clearStorage(): void {
  removeToken()
  removeStoredUser()
}

// 通用存储操作
export function getItem<T>(key: string, defaultValue?: T): T | null {
  const value = localStorage.getItem(key)
  if (value) {
    try {
      return JSON.parse(value) as T
    } catch {
      return value as unknown as T
    }
  }
  return defaultValue ?? null
}

export function setItem(key: string, value: any): void {
  if (typeof value === 'string') {
    localStorage.setItem(key, value)
  } else {
    localStorage.setItem(key, JSON.stringify(value))
  }
}

export function removeItem(key: string): void {
  localStorage.removeItem(key)
}
