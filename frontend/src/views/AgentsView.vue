<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { agentsApi } from '../api/agents'
import type { AgentConfig } from '../api/types'

const agents = ref<AgentConfig[]>([])
const loading = ref(false)
const error = ref<string | null>(null)
const router = useRouter()

async function load() {
  loading.value = true
  error.value = null
  try {
    agents.value = await agentsApi.list()
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

async function remove(agent: AgentConfig) {
  if (!confirm(`Delete agent "${agent.name}"?`)) return
  try {
    await agentsApi.delete(agent.id)
    await load()
  } catch (e) {
    error.value = (e as Error).message
  }
}

onMounted(load)
</script>

<template>
  <div class="row between" style="margin-bottom: 16px">
    <h1>Agents</h1>
    <button class="primary" @click="router.push({ name: 'agent-new' })">+ New agent</button>
  </div>

  <div v-if="error" class="error-banner">{{ error }}</div>

  <div v-if="loading" class="empty">Loading…</div>
  <div v-else-if="agents.length === 0" class="empty">
    No agents registered yet.
    <div style="margin-top: 12px">
      <RouterLink to="/agents/new" class="btn primary">Register your first agent</RouterLink>
    </div>
  </div>
  <table v-else>
    <thead>
      <tr>
        <th>Name</th>
        <th>JAR / class</th>
        <th>Schedule</th>
        <th>Subscribes to</th>
        <th style="width: 220px">Actions</th>
      </tr>
    </thead>
    <tbody>
      <tr v-for="agent in agents" :key="agent.id">
        <td>
          <RouterLink :to="{ name: 'agent-detail', params: { id: agent.id } }">
            <strong>{{ agent.name }}</strong>
          </RouterLink>
          <div v-if="agent.description" class="muted" style="font-size: 12px">
            {{ agent.description }}
          </div>
        </td>
        <td class="mono">
          {{ agent.jarFile }}<br />
          <span class="muted">{{ agent.className }}</span>
        </td>
        <td class="mono">
          <span v-if="agent.schedule">{{ agent.schedule }}</span>
          <span v-else class="muted">—</span>
        </td>
        <td class="mono">
          <span v-if="agent.subscribesTo && agent.subscribesTo.length">
            {{ agent.subscribesTo.join(', ') }}
          </span>
          <span v-else class="muted">—</span>
        </td>
        <td>
          <div class="row">
            <RouterLink :to="{ name: 'agent-detail', params: { id: agent.id } }" class="btn">
              Edit
            </RouterLink>
            <RouterLink :to="{ name: 'events', query: { agentId: agent.id } }" class="btn">
              Events
            </RouterLink>
            <button class="danger" @click="remove(agent)">Delete</button>
          </div>
        </td>
      </tr>
    </tbody>
  </table>
</template>
