<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeftOutlined, TableOutlined } from '@ant-design/icons-vue'
import type { RecordFilter, UploadDetail } from '../types'
import { formatDateTime } from '../utils/format'
import StatsCards from './StatsCards.vue'
import DownloadButtons from './DownloadButtons.vue'
import ResultTable from './ResultTable.vue'

const props = withDefaults(
  defineProps<{
    detail: UploadDetail
    showBack?: boolean
  }>(),
  { showBack: false }
)

const router = useRouter()
const filter = ref<RecordFilter>('all')

const filterOptions = computed(() => [
  { label: `全部 (${props.detail.stats.total})`, value: 'all' as RecordFilter },
  { label: `合格 (${props.detail.stats.valid})`, value: 'valid' as RecordFilter },
  { label: `不合格 (${props.detail.stats.invalid})`, value: 'invalid' as RecordFilter }
])

const filteredRecords = computed(() => {
  if (filter.value === 'valid') {
    return props.detail.records.filter((record) => record.valid)
  }
  if (filter.value === 'invalid') {
    return props.detail.records.filter((record) => !record.valid)
  }
  return props.detail.records
})

function backToWorkbench(): void {
  void router.push('/')
}
</script>

<template>
  <section class="panel-card result-panel">
    <div class="section-header">
      <div>
        <h2 class="section-title">
          <TableOutlined class="title-icon" />
          校验结果
          <a-tag color="geekblue" class="file-tag">{{ detail.filename }}</a-tag>
        </h2>
        <p class="section-subtitle">
          上传时间：{{ formatDateTime(detail.uploadedAt) }}
          <template v-if="showBack"> · 历史记录 #{{ detail.id }}</template>
        </p>
      </div>
      <a-space wrap>
        <a-button v-if="showBack" @click="backToWorkbench">
          <template #icon>
            <ArrowLeftOutlined />
          </template>
          返回工作台
        </a-button>
        <DownloadButtons :id="detail.id" />
      </a-space>
    </div>

    <StatsCards :stats="detail.stats" class="result-stats" />

    <div class="filter-bar">
      <a-segmented v-model:value="filter" :options="filterOptions" />
      <span class="filter-count">当前显示 {{ filteredRecords.length }} 条记录</span>
    </div>

    <ResultTable :records="filteredRecords" />
  </section>
</template>

<style scoped>
.file-tag {
  font-weight: 400;
  margin-left: 4px;
}

.result-stats {
  margin-bottom: 18px;
}

.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.filter-count {
  font-size: 13px;
  color: var(--text-secondary);
}
</style>
