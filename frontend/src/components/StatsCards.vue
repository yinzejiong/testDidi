<script setup lang="ts">
import { CheckCircleOutlined, CloseCircleOutlined, FileTextOutlined } from '@ant-design/icons-vue'
import type { Stats } from '../types'

defineProps<{ stats: Stats }>()
</script>

<template>
  <div class="stats-grid">
    <div class="stat-card total">
      <div class="stat-icon">
        <FileTextOutlined />
      </div>
      <div class="stat-body">
        <span class="stat-label">总记录数</span>
        <span class="stat-value">{{ stats.total }}</span>
      </div>
    </div>
    <div class="stat-card valid">
      <div class="stat-icon">
        <CheckCircleOutlined />
      </div>
      <div class="stat-body">
        <span class="stat-label">合格记录</span>
        <span class="stat-value">{{ stats.valid }}</span>
      </div>
    </div>
    <div class="stat-card invalid">
      <div class="stat-icon">
        <CloseCircleOutlined />
      </div>
      <div class="stat-body">
        <span class="stat-label">不合格记录</span>
        <span class="stat-value">{{ stats.invalid }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  border-radius: 12px;
  padding: 16px 18px;
  border: 1px solid transparent;
}

.stat-card.total {
  background: linear-gradient(135deg, #eff6ff, #f8fbff);
  border-color: #dbeafe;
}

.stat-card.valid {
  background: linear-gradient(135deg, #f0fdf4, #f8fff9);
  border-color: #dcfce7;
}

.stat-card.invalid {
  background: linear-gradient(135deg, #fef2f2, #fffafa);
  border-color: #fee2e2;
}

.stat-icon {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  background: #fff;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.06);
}

.stat-card.total .stat-icon {
  color: var(--brand);
}

.stat-card.valid .stat-icon {
  color: var(--success);
}

.stat-card.invalid .stat-icon {
  color: var(--danger);
}

.stat-body {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.stat-label {
  font-size: 13px;
  color: var(--text-secondary);
}

.stat-value {
  font-size: 26px;
  font-weight: 700;
  line-height: 1.2;
  color: var(--text-main);
}

@media (max-width: 640px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
