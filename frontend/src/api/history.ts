import http from './http'
import type { HistorySummary, UploadDetail } from '../types'

export async function fetchHistoryList(): Promise<HistorySummary[]> {
  const response = await http.get<HistorySummary[]>('/history')
  return response.data
}

export async function fetchHistoryDetail(id: number | string): Promise<UploadDetail> {
  const response = await http.get<UploadDetail>(`/history/${id}`)
  return response.data
}

export function validDownloadUrl(id: number | string): string {
  return `/api/history/${id}/download/valid.csv`
}

export function invalidDownloadUrl(id: number | string): string {
  return `/api/history/${id}/download/invalid.csv`
}
