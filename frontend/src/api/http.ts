import axios from 'axios'
import type { ApiError } from '../types'

const http = axios.create({
  baseURL: '/api',
  timeout: 30000
})

export function resolveErrorMessage(error: unknown): string {
  if (axios.isAxiosError<ApiError>(error)) {
    const data = error.response?.data
    if (data && typeof data.message === 'string' && data.message.trim()) {
      return data.message
    }
    if (!error.response) {
      return '无法连接服务，请确认后端服务已启动后重试'
    }
    return `请求失败（HTTP ${error.response.status}），请稍后重试`
  }
  if (error instanceof Error && error.message) {
    return error.message
  }
  return '操作失败，请稍后重试'
}

export default http
