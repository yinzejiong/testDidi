<script setup lang="ts">
import { FileDoneOutlined } from '@ant-design/icons-vue'
</script>

<template>
  <div class="app">
    <header class="app-header">
      <div class="header-inner">
        <div class="brand">
          <div class="brand-icon">
            <FileDoneOutlined />
          </div>
          <div>
            <h1>CSV 数据校验台</h1>
            <p>上传、校验、筛选与下载，历史结果本地持久化</p>
          </div>
        </div>
        <nav class="header-nav">
          <router-link to="/" class="nav-link" exact-active-class="router-link-active">工作台</router-link>
          <a class="nav-link" href="/swagger-ui/index.html" target="_blank" rel="noopener">API 文档</a>
        </nav>
      </div>
    </header>
    <main class="page-shell">
      <router-view />
    </main>
    <footer class="app-footer">CSV 数据校验台 · 本地单用户版本</footer>
  </div>
</template>
