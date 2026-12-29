import { defineStore } from 'pinia'
import { ref } from 'vue'
import { uploadCsv } from '../api/uploads'
import { fetchHistoryDetail } from '../api/history'
import { resolveErrorMessage } from '../api/http'
import type { UploadDetail } from '../types'

export const useValidationStore = defineStore('validation', () => {
  const detail = ref<UploadDetail | null>(null)
  const uploading = ref(false)
  const detailLoading = ref(false)
  const error = ref('')
  const detailError = ref('')

  async function upload(file: File): Promise<boolean> {
    uploading.value = true
    error.value = ''
    try {
      detail.value = await uploadCsv(file)
      return true
    } catch (err) {
      error.value = resolveErrorMessage(err)
      return false
    } finally {
      uploading.value = false
    }
  }

  async function loadDetail(id: number | string): Promise<boolean> {
    detailLoading.value = true
    detailError.value = ''
    detail.value = null
    try {
      detail.value = await fetchHistoryDetail(id)
      return true
    } catch (err) {
      detailError.value = resolveErrorMessage(err)
      return false
    } finally {
      detailLoading.value = false
    }
  }

  function clearError(): void {
    error.value = ''
  }

  return { detail, uploading, detailLoading, error, detailError, upload, loadDetail, clearError }
})
