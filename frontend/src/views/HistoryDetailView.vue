<script setup lang="ts">
import { onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeftOutlined } from '@ant-design/icons-vue'
import ResultPanel from '../components/ResultPanel.vue'
import { useValidationStore } from '../stores/validation'

const route = useRoute()
const router = useRouter()
const validationStore = useValidationStore()

function load(): void {
  const id = route.params.id
  if (typeof id === 'string' && id.trim()) {
    void validationStore.loadDetail(id)
  }
}

function backToWorkbench(): void {
  void router.push('/')
}

onMounted(load)
watch(
  () => route.params.id,
  () => {
    if (route.name === 'history-detail') {
      load()
    }
  }
)
</script>

<template>
  <div class="detail-view">
    <div v-if="validationStore.detailLoading" class="panel-card loading-card">
      <a-spin size="large" tip="正在加载历史详情…" />
    </div>

    <div v-else-if="validationStore.detailError" class="panel-card error-card">
      <a-result status="warning" title="无法加载历史详情" :sub-title="validationStore.detailError">
        <template #extra>
          <a-space>
            <a-button type="primary" @click="backToWorkbench">
              <template #icon>
                <ArrowLeftOutlined />
              </template>
              返回工作台
            </a-button>
            <a-button @click="load">重试</a-button>
          </a-space>
        </template>
      </a-result>
    </div>

    <ResultPanel v-else-if="validationStore.detail" :detail="validationStore.detail" show-back />
  </div>
</template>

<style scoped>
.detail-view {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.loading-card {
  min-height: 320px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.error-card {
  padding: 24px;
}
</style>
