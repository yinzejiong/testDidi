<script setup lang="ts">
import { onMounted } from 'vue'
import { SafetyCertificateOutlined } from '@ant-design/icons-vue'
import UploadPanel from '../components/UploadPanel.vue'
import ResultPanel from '../components/ResultPanel.vue'
import HistoryList from '../components/HistoryList.vue'
import { useValidationStore } from '../stores/validation'
import { useHistoryStore } from '../stores/history'

const validationStore = useValidationStore()
const historyStore = useHistoryStore()

const rules = [
  '表头必须包含 name、email、department，顺序不限、区分大小写；允许存在额外列（将被忽略）',
  '所有字段去除首尾空白；姓名与邮箱为必填项，邮箱需符合基本格式（非空且包含 @ 与域名）',
  '仅对通过必填与格式校验的记录按邮箱忽略大小写去重，保留第一条；被排除的记录不占用邮箱',
  '无效记录不占用邮箱；每条记录可同时展示多个错误原因，按文档顺序逐条校验'
]

onMounted(() => {
  void historyStore.refresh()
})
</script>

<template>
  <div class="workbench">
    <UploadPanel />

    <ResultPanel v-if="validationStore.detail && !validationStore.detailLoading" :detail="validationStore.detail" />

    <section v-else class="panel-card rules-panel">
      <div class="section-header">
        <div>
          <h2 class="section-title">
            <SafetyCertificateOutlined class="title-icon" />
            校验规则说明
          </h2>
          <p class="section-subtitle">上传 CSV 后，系统将按以下规则逐条校验并展示结果</p>
        </div>
      </div>
      <ul class="rules-list">
        <li v-for="(rule, index) in rules" :key="index">
          <span class="rule-index">{{ index + 1 }}</span>
          <span>{{ rule }}</span>
        </li>
      </ul>
    </section>

    <HistoryList />
  </div>
</template>

<style scoped>
.workbench {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.rules-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  gap: 12px;
}

.rules-list li {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  font-size: 14px;
  line-height: 1.7;
  color: #334155;
}

.rule-index {
  flex: none;
  width: 22px;
  height: 22px;
  margin-top: 2px;
  border-radius: 50%;
  background: #eff6ff;
  color: var(--brand);
  font-size: 12px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
</style>
