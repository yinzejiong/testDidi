import http from './http'
import type { UploadDetail } from '../types'

export async function uploadCsv(file: File): Promise<UploadDetail> {
  const formData = new FormData()
  formData.append('file', file)
  const response = await http.post<UploadDetail>('/uploads', formData)
  return response.data
}
