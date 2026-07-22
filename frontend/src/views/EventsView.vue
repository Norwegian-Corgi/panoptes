<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { eventsApi } from '../api/events'
import type { EventResponse, EventStatus } from '../api/types'
import StatusBadge from '../components/StatusBadge.vue'

const route = useRoute()
const router = useRouter()

const events = ref<EventResponse[]>([])
const loading = ref(false)
const error = ref<string | null>(null)

const filters = ref({
  agentId: (route.query.agentId as string) ?? '',
  status: (route.query.status as EventStatus | '') ?? '',
  since: (route.query.since as string) ?? '',
  limit: Number(route.query.limit ?? 100),
})

async function load() {
  loading.value = true
  error.value = null
  try {
    events.value = await eventsApi.list({
      agentId: filters.value.agentId || undefined,
      status: (filters.value.status as EventStatus) || undefined,
      since: filters.value.since || undefined,
      limit: filters.value.limit,
    })
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

function applyFilters() {
  router.replace({
    query: {
      ...(filters.value.agentId ? { agentId: filters.value.agentId } : {}),
      ...(filters.value.status ? { status: filters.value.status } : {}),
      ...(filters.value.since ? { since: filters.value.since } : {}),
      ...(filters.value.limit !== 100 ? { limit: String(filters.value.limit) } : {}),
    },
  })
  load()
}

function clearFilters() {
  filters.value = { agentId: '', status: '', since: '', limit: 100 }
  applyFilters()
}

function formatTime(iso: string): string {
  return new Date(iso).toLocaleString()
}

function snippet(event: EventResponse): string {
  if (event.status === 'SUCCESS' && event.payload) {
    const json = JSON.stringify(event.payload)
    return json.length > 80 ? json.slice(0, 77) + '…' : json
  }
  if (event.errorMessage) {
    return event.errorMessage.length > 80
      ? event.errorMessage.slice(0, 77) + '…'
      : event.errorMessage
  }
  return ''
}

watch(() => route.query, load)
onMounted(load)
</script>

<template>
  <div class="row between" style="margin-bottom: 16px">
    <h1>Events</h1>
    <button @click="load">Refresh</button>
  </div>

  <div class="card">
    <div class="row wrap">
      <div class="field grow" style="margin: 0">
        <label>Agent ID</label>
        <input v-model="filters.agentId" placeholder="Any" />
      </div>
      <div class="field" style="margin: 0; min-width: 160px">
        <label>Status</label>
        <select v-model="filters.status">
          <option value="">Any</option>
          <option value="SUCCESS">SUCCESS</option>
          <option value="FAILED">FAILED</option>
          <option value="SKIPPED">SKIPPED</option>
        </select>
      </div>
      <div class="field grow" style="margin: 0">
        <label>Since (ISO 8601)</label>
        <input v-model="filters.since" placeholder="2026-07-19T10:00:00Z" />
      </div>
      <div class="field" style="margin: 0; width: 100px">
        <label>Limit</label>
        <input v-model.number="filters.limit" type="number" min="1" max="1000" />
      </div>
      <div class="row" style="align-self: flex-end">
        <button class="primary" @click="applyFilters">Apply</button>
        <button @click="clearFilters">Clear</button>
      </div>
    </div>
  </div>

  <div v-if="error" class="error-banner">{{ error }}</div>

  <div v-if="loading" class="empty">Loading…</div>
  <div v-else-if="events.length === 0" class="empty">No events match these filters.</div>
  <table v-else>
    <thead>
      <tr>
        <th>Time</th>
        <th>Agent</th>
        <th>Trigger</th>
        <th>Status</th>
        <th>Duration</th>
        <th>Preview</th>
      </tr>
    </thead>
    <tbody>
      <tr v-for="event in events" :key="event.id">
        <td class="mono">{{ formatTime(event.createdAt) }}</td>
        <td>
          <RouterLink :to="{ name: 'event-detail', params: { id: event.id } }">
            {{ event.agentName }}
          </RouterLink>
          <div class="muted" style="font-size: 11px">{{ event.eventType }}</div>
        </td>
        <td><span class="badge neutral">{{ event.triggerType }}</span></td>
        <td><StatusBadge :status="event.status" /></td>
        <td class="mono">{{ event.durationMs }}ms</td>
        <td class="mono" style="max-width: 400px; word-break: break-word">
          {{ snippet(event) }}
        </td>
      </tr>
    </tbody>
  </table>
</template>
