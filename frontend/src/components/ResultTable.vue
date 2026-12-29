<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { TableColumnType } from 'ant-design-vue'
import type { ValidationRecord } from '../types'

const props = defineProps<{ records: ValidationRecord[] }>()

const currentPage = ref(1)

const columns: TableColumnType<ValidationRecord>[] = [
  { title: '序号', dataIndex: 'seq', key: 'seq', width: 80, align: 'center' },
  { title: '姓名', dataIndex: 'name', key: 'name', width: 150 },
  { title: '邮箱', dataIndex: 'email', key: 'email', minWidth: 220 },
  { title: '部门', dataIndex: 'department', key: 'department', width: 140 },
  { title: '校验结果', dataIndex: 'valid', key: 'valid', width: 110, align: 'center' },
  { title: '错误原因', dataIndex: 'errors', key: 'errors', minWidth: 220 }
]

const pagination = computed(() => ({
  current: currentPage.value,
  pageSize: 20,
  showSizeChanger: false,
  showTotal: (total: number) => `共 ${total} 条`,
  onChange: (page: number) => {
    currentPage.value = page
  }
}))

watch(
  () => props.records,
  () => {
    currentPage.value = 1
  }
)
</script>

<template>
  <a-table
    :columns="columns"
    :data-source="records"
    :pagination="pagination"
    row-key="seq"
    size="middle"
    :scroll="{ x: 900 }"
  >
    <template #bodyCell="{ column, record }">
      <template v-if="column.key === 'seq'">
        <span class="seq-badge">{{ record.seq }}</span>
      </template>
      <template v-else-if="column.key === 'name'">
        <span v-if="record.name">{{ record.name }}</span>
        <span v-else class="empty-value">（空）</span>
      </template>
      <template v-else-if="column.key === 'email'">
        <span v-if="record.email">{{ record.email }}</span>
        <span v-else class="empty-value">（空）</span>
      </template>
      <template v-else-if="column.key === 'department'">
        <span v-if="record.department">{{ record.department }}</span>
        <span v-else class="empty-value">-</span>
      </template>
      <template v-else-if="column.key === 'valid'">
        <a-tag :color="record.valid ? 'success' : 'error'">
          {{ record.valid ? '合格' : '不合格' }}
        </a-tag>
      </template>
      <template v-else-if="column.key === 'errors'">
        <span v-if="record.errors.length" class="error-text">{{ record.errors.join('；') }}</span>
        <span v-else class="empty-value">-</span>
      </template>
    </template>
    <template #emptyText>
      <a-empty description="暂无校验记录" />
    </template>
  </a-table>
</template>

<style scoped>
.seq-badge {
  display: inline-flex;
  min-width: 26px;
  height: 24px;
  padding: 0 6px;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  background: #f1f5f9;
  color: #475569;
  font-size: 12px;
  font-weight: 600;
}

.empty-value {
  color: #94a3b8;
}

.error-text {
  color: #b91c1c;
  font-size: 13px;
}
</style>
