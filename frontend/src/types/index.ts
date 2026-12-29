export interface Stats {
  total: number
  valid: number
  invalid: number
}

export interface ValidationRecord {
  seq: number
  name: string
  email: string
  department: string
  valid: boolean
  errors: string[]
}

export interface UploadDetail {
  id: number
  filename: string
  uploadedAt: string
  stats: Stats
  records: ValidationRecord[]
}

export interface HistorySummary {
  id: number
  filename: string
  uploadedAt: string
  stats: Stats
}

export interface ApiError {
  code: string
  message: string
}

export type RecordFilter = 'all' | 'valid' | 'invalid'
