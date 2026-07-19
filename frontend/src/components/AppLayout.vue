<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
</script>

<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">Panoptes</div>
      <nav>
        <RouterLink to="/agents" class="nav-link">Agents</RouterLink>
        <RouterLink to="/events" class="nav-link">Events</RouterLink>
      </nav>
      <div class="footer">Lightweight agent orchestration</div>
    </aside>
    <main class="content">
      <RouterView />
    </main>
  </div>
</template>

<style scoped>
.layout {
  display: flex;
  min-height: 100vh;
}
.sidebar {
  flex: 0 0 220px;
  background: #1f2328;
  color: #f7f8fa;
  padding: 20px 16px;
  display: flex;
  flex-direction: column;
}
.brand {
  font-weight: 700;
  font-size: 18px;
  padding-bottom: 20px;
  border-bottom: 1px solid #374049;
  margin-bottom: 20px;
}
nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
}
.nav-link {
  padding: 8px 12px;
  border-radius: 6px;
  color: #cbd2d9;
  font-weight: 500;
}
.nav-link:hover {
  background: #2b3138;
  color: #fff;
  text-decoration: none;
}
.nav-link.router-link-active {
  background: #2b6ecb;
  color: #fff;
}
.footer {
  font-size: 12px;
  color: #6a7280;
  padding-top: 20px;
  border-top: 1px solid #374049;
}
.content {
  flex: 1;
  padding: 24px 32px;
  overflow: auto;
}
</style>
