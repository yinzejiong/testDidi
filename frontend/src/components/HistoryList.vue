<script setup lang="ts">
import { useRouter } from 'vue-router'
import type { TableColumnType } from 'ant-design-vue'
import { FileTextOutlined, HistoryOutlined, ReloadOutlined } from '@ant-design/icons-vue'
import { useHistoryStore } from '../stores/history'
import { invalidDownloadUrl, validDownloadUrl } from '../api/history'
import { formatDateTime } from '../utils/format'
import type { HistorySummary } from '../types'

const router = useRouter()
const historyStore = useHistoryStore()

const columns: TableColumnType<HistorySummary>[] = [
  { title: '文件名', dataIndex: 'filename', key: 'filename', minWidth: 190 },
  { title: '上传时间', dataIndex: 'uploadedAt', key: 'uploadedAt', width: 180 },
  { title: '总数', dataIndex: ['stats', 'total'], key: 'total', width: 80, align: 'center' },
  { title: '合格', dataIndex: ['stats', 'valid'], key: 'valid', width: 80, align: 'center' },
  { title: '不合格', dataIndex: ['stats', 'invalid'], key: 'invalid', width: 90, align: 'center' },
  { title: '操作', key: 'actions', width: 330 }
]

function goDetail(id: number): void {
  void router.push(`/history/${id}`)
}

function refresh(): void {
  void historyStore.refresh()
}
</script>

<template>
  <section class="panel-card history-panel">
    <div class="section-header">
      <div>
        <h2 class="section-title">
          <HistoryOutlined class="title-icon" />
          历史记录
        </h2>
        <p class="section-subtitle">按上传时间倒序展示，刷新页面或重启服务后仍可查看详情与重新下载</p>
      </div>
      <a-button :loading="historyStore.loading" @click="refresh">
        <template #icon>
          <ReloadOutlined />
        </template>
        刷新
      </a-button>
    </div>

    <a-alert
      v-if="historyStore.error"
      type="error"
      show-icon
      class="history-error"
      :message="historyStore.error"
    >
      <template #action>
        <a-button size="small" type="primary" ghost @click="refresh">重试</a-button>
      </template>
    </a-alert>

    <a-table
      :columns="columns"
      :data-source="historyStore.items"
      :loading="historyStore.loading"
      row-key="id"
      size="middle"
      :pagination="{ pageSize: 10, hideOnSinglePage: true }"
      :scroll="{ x: 900 }"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'filename'">
          <span class="file-name">
            <FileTextOutlined class="file-icon" />
            {{ record.filename }}
          </span>
        </template>
        <template v-else-if="column.key === 'uploadedAt'">
          {{ formatDateTime(record.uploadedAt) }}
        </template>
        <template v-else-if="column.key === 'total'">
          <span class="count-text">{{ record.stats.total }}</span>
        </template>
        <template v-else-if="column.key === 'valid'">
          <a-tag color="success">{{ record.stats.valid }}</a-tag>
        </template>
        <template v-else-if="column.key === 'invalid'">
          <a-tag :color="record.stats.invalid > 0 ? 'error' : 'default'">
            {{ record.stats.invalid }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'actions'">
          <a-space :size="8" wrap>
            <a-button size="small" type="primary" ghost @click="goDetail(record.id)">查看详情</a-button>
            <a-button size="small" :href="validDownloadUrl(record.id)">下载 valid.csv</a-button>
            <a-button size="small" :href="invalidDownloadUrl(record.id)">下载 invalid.csv</a-button>
          </a-space>
        </template>
      </template>
      <template #emptyText>
        <a-empty description="暂无历史上传记录" />
      </template>
    </a-table>
  </section>
</template>

<style scoped>
.history-error {
  margin-bottom: 14px;
}

.file-name {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-weight: 500;
  color: var(--text-main);
  word-break: break-all;
}

.file-icon {
  color: var(--brand);
}

.count-text {
  font-weight: 600;
}
</style>
