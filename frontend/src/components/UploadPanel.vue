<script setup lang="ts">
import { ref } from 'vue'
import type { UploadProps } from 'ant-design-vue'
import {
  CheckCircleOutlined,
  CloudUploadOutlined,
  CloseCircleOutlined,
  LoadingOutlined,
  ReloadOutlined
} from '@ant-design/icons-vue'
import { useValidationStore } from '../stores/validation'
import { useHistoryStore } from '../stores/history'

const emit = defineEmits<{ (e: 'uploaded', id: number): void }>()

const validationStore = useValidationStore()
const historyStore = useHistoryStore()
const lastFile = ref<File | null>(null)

const beforeUpload: UploadProps['beforeUpload'] = (file) => {
  void handleFile(file as File)
  return false
}

async function handleFile(file: File): Promise<void> {
  lastFile.value = file
  const ok = await validationStore.upload(file)
  if (ok) {
    await historyStore.refresh()
    if (validationStore.detail) {
      emit('uploaded', validationStore.detail.id)
    }
  }
}

function retry(): void {
  if (lastFile.value) {
    void handleFile(lastFile.value)
  }
}
</script>

<template>
  <section class="panel-card upload-panel">
    <div class="section-header">
      <div>
        <h2 class="section-title">
          <CloudUploadOutlined class="title-icon" />
          上传 CSV 文件
          <a-tag color="blue" class="upload-badge">≤ 1000 条 · ≤ 5MB</a-tag>
        </h2>
        <p class="section-subtitle">
          请上传 UTF-8 编码的 .csv 文件，表头需包含 name、email、department（顺序不限、区分大小写）
        </p>
      </div>
    </div>

    <a-upload-dragger
      class="upload-dragger"
      accept=".csv"
      :multiple="false"
      :show-upload-list="false"
      :disabled="validationStore.uploading"
      :before-upload="beforeUpload"
    >
      <p class="ant-upload-drag-icon">
        <LoadingOutlined v-if="validationStore.uploading" spin class="upload-loading-icon" />
        <CloudUploadOutlined v-else />
      </p>
      <p class="ant-upload-text">
        {{ validationStore.uploading ? '正在解析并校验数据，请稍候…' : '点击或将 CSV 文件拖拽到此区域上传' }}
      </p>
      <p class="ant-upload-hint">
        {{
          validationStore.uploading
            ? '校验完成后将自动展示统计结果与明细，并保存到历史记录'
            : '支持引号包裹逗号与转义引号；忽略空行；校验失败不会生成历史记录'
        }}
      </p>
    </a-upload-dragger>

    <div v-if="validationStore.uploading" class="uploading-bar">
      <a-spin size="small" />
      <span>正在校验 {{ lastFile?.name ?? '文件' }}…</span>
    </div>

    <a-alert
      v-if="validationStore.error"
      class="upload-error"
      type="error"
      show-icon
      :message="validationStore.error"
      :description="lastFile ? `文件：${lastFile.name}；本次上传未保存历史记录。` : undefined"
      closable
      @close="validationStore.clearError()"
    >
      <template #icon>
        <CloseCircleOutlined />
      </template>
      <template #action>
        <a-button size="small" type="primary" ghost @click="retry">
          <ReloadOutlined />
          重试
        </a-button>
      </template>
    </a-alert>

    <div v-else-if="validationStore.detail && !validationStore.uploading" class="upload-success">
      <CheckCircleOutlined class="success-icon" />
      <span>
        已成功校验 <strong>{{ validationStore.detail.filename }}</strong>，共
        {{ validationStore.detail.stats.total }} 条记录，结果已保存到历史记录。
      </span>
    </div>
  </section>
</template>

<style scoped>
.upload-badge {
  margin-left: 4px;
  font-weight: 400;
}

.upload-dragger {
  display: block;
}

.upload-loading-icon {
  color: var(--brand);
}

.uploading-bar {
  margin-top: 14px;
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--brand);
  font-size: 14px;
  background: #eff6ff;
  border: 1px solid #bfdbfe;
  border-radius: 10px;
  padding: 10px 14px;
}

.upload-error {
  margin-top: 16px;
}

.upload-success {
  margin-top: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #15803d;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 10px;
  padding: 10px 14px;
  font-size: 14px;
}

.success-icon {
  font-size: 16px;
}
</style>
