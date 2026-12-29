import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchHistoryList } from '../api/history'
import { resolveErrorMessage } from '../api/http'
import type { HistorySummary } from '../types'

export const useHistoryStore = defineStore('history', () => {
  const items = ref<HistorySummary[]>([])
  const loading = ref(false)
  const error = ref('')

  async function refresh(): Promise<void> {
    loading.value = true
    error.value = ''
    try {
      items.value = await fetchHistoryList()
    } catch (err) {
      error.value = resolveErrorMessage(err)
    } finally {
      loading.value = false
    }
  }

  return { items, loading, error, refresh }
})
