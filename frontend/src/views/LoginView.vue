<script setup lang="ts">
import axios from 'axios'
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '../auth/api'
import { login } from '../auth/session'

const route = useRoute()
const router = useRouter()

const username = ref('')
const password = ref('')
const error = ref<string | null>(null)
const submitting = ref(false)

async function submit() {
  error.value = null
  submitting.value = true
  try {
    const res = await authApi.login(username.value, password.value)
    login(res.token, res.username, res.expiresAt)
    const redirect = (route.query.redirect as string) ?? '/agents'
    await router.replace(redirect)
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.status === 401) {
      error.value = 'Invalid username or password'
    } else if (axios.isAxiosError(e) && e.response?.data?.message) {
      error.value = e.response.data.message
    } else {
      error.value = (e as Error).message
    }
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <h1>Panoptes</h1>
      <p class="muted">Sign in to continue.</p>

      <form @submit.prevent="submit">
        <div class="field">
          <label for="u">Username</label>
          <input id="u" v-model="username" autofocus autocomplete="username" />
        </div>
        <div class="field">
          <label for="p">Password</label>
          <input id="p" v-model="password" type="password" autocomplete="current-password" />
        </div>
        <div v-if="error" class="error-banner">{{ error }}</div>
        <button class="primary" type="submit" :disabled="submitting || !username || !password">
          {{ submitting ? 'Signing in…' : 'Sign in' }}
        </button>
      </form>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-bg);
}
.login-card {
  width: 360px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 32px;
  box-shadow: var(--shadow);
}
.login-card h1 {
  margin-bottom: 4px;
}
button {
  width: 100%;
}
</style>
