import axios, { type AxiosInstance, type AxiosRequestConfig, type AxiosResponse } from 'axios'
import { Message } from '@arco-design/web-vue'
import { getToken, removeToken } from '@/utils/storage'
import router from '@/router'
import type { ApiResponse } from '@/types'

export class ApiError extends Error {
  code: number
  constructor(code: number, message: string) {
    super(message)
    this.code = code
  }
}

// 创建 axios 实例
const request: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器 - 注入 Token
request.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应拦截器 - 统一错误处理
request.interceptors.response.use(
  (response: AxiosResponse<ApiResponse>) => {
    const { code, message, data } = response.data

    // 成功响应
    if (code === 200) {
      return data as any
    }

    // 业务错误处理
    handleBusinessError(code, message)
    return Promise.reject(new ApiError(code, message))
  },
  (error) => {
    // 网络错误处理
    if (error.response) {
      const { status, data } = error.response
      const message = data?.message || getHttpErrorMessage(status)

      if (status === 401 || data?.code === 1001) {
        handleUnauthorized()
      } else {
        Message.error(message)
      }
    } else if (error.code === 'ECONNABORTED') {
      Message.error('请求超时，请稍后重试')
    } else {
      Message.error('网络错误，请检查网络连接')
    }
    return Promise.reject(error)
  }
)

// 业务错误码处理
function handleBusinessError(code: number, message: string) {
  switch (code) {
    case 1001: // Token 过期
      handleUnauthorized()
      break
    case 1002: // 没有权限
      Message.error('没有权限访问')
      break
    case 1301: // 文档版本冲突
      // 交由具体页面处理（例如编辑器可提示加载最新草稿）
      break
    default:
      Message.error(message || '操作失败')
  }
}

// 处理未授权
function handleUnauthorized() {
  removeToken()
  Message.error('登录已过期，请重新登录')
  router.push('/login')
}

// HTTP 状态码错误信息
function getHttpErrorMessage(status: number): string {
  const messages: Record<number, string> = {
    400: '请求参数错误',
    401: '未授权，请登录',
    403: '拒绝访问',
    404: '请求资源不存在',
    500: '服务器内部错误',
    502: '网关错误',
    503: '服务不可用',
    504: '网关超时'
  }
  return messages[status] || `请求失败 (${status})`
}

// 导出请求方法
export function get<T = any>(url: string, config?: AxiosRequestConfig): Promise<T> {
  return request.get(url, config)
}

export function post<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
  return request.post(url, data, config)
}

export function put<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
  return request.put(url, data, config)
}

export function del<T = any>(url: string, config?: AxiosRequestConfig): Promise<T> {
  return request.delete(url, config)
}

// 文件上传
export function upload<T = any>(url: string, file: File, onProgress?: (percent: number) => void): Promise<T> {
  const formData = new FormData()
  formData.append('file', file)

  return request.post(url, formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    },
    onUploadProgress: (progressEvent) => {
      if (progressEvent.total && onProgress) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total)
        onProgress(percent)
      }
    }
  })
}

// 文件下载
export function download(url: string, filename?: string): Promise<void> {
  return request.get(url, {
    responseType: 'blob'
  }).then((response: AxiosResponse<Blob>) => {
    const blob = response.data
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = filename || 'download'
    link.click()
    URL.revokeObjectURL(link.href)
  })
}

export default request
