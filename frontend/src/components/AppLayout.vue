<script setup lang="ts">
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { logout, username } from '../auth/session'

const router = useRouter()

async function signOut() {
  logout()
  await router.replace('/login')
}
</script>

<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">Panoptes</div>
      <nav>
        <RouterLink to="/agents" class="nav-link">Agents</RouterLink>
        <RouterLink to="/events" class="nav-link">Events</RouterLink>
      </nav>
      <div class="footer">
        <div class="user-row">
          <div>
            <div class="user-label">Signed in as</div>
            <div class="user-name">{{ username ?? 'unknown' }}</div>
          </div>
          <button class="sign-out" @click="signOut" title="Sign out">Sign out</button>
        </div>
        <div class="tagline">Lightweight agent orchestration</div>
      </div>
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
  padding-top: 20px;
  border-top: 1px solid #374049;
}
.user-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 12px;
}
.user-label {
  font-size: 11px;
  color: #6a7280;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}
.user-name {
  font-size: 13px;
  color: #f7f8fa;
  font-weight: 600;
}
.sign-out {
  font-size: 12px;
  padding: 4px 8px;
  background: transparent;
  color: #cbd2d9;
  border: 1px solid #374049;
}
.sign-out:hover {
  background: #2b3138;
  color: #fff;
}
.tagline {
  font-size: 11px;
  color: #6a7280;
}
.content {
  flex: 1;
  padding: 24px 32px;
  overflow: auto;
}
</style>
