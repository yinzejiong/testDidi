<script setup lang="ts">
import { computed } from 'vue'
import { DownloadOutlined } from '@ant-design/icons-vue'
import { invalidDownloadUrl, validDownloadUrl } from '../api/history'

const props = defineProps<{ id: number | string }>()

const validUrl = computed(() => validDownloadUrl(props.id))
const invalidUrl = computed(() => invalidDownloadUrl(props.id))
</script>

<template>
  <a-space wrap>
    <a-button type="primary" :href="validUrl" download="valid.csv">
      <template #icon>
        <DownloadOutlined />
      </template>
      下载 valid.csv
    </a-button>
    <a-button :href="invalidUrl" download="invalid.csv">
      <template #icon>
        <DownloadOutlined />
      </template>
      下载 invalid.csv
    </a-button>
  </a-space>
</template>
