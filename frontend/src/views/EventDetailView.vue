<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { eventsApi } from '../api/events'
import type { EventResponse } from '../api/types'
import StatusBadge from '../components/StatusBadge.vue'

const props = defineProps<{ id: string }>()
const event = ref<EventResponse | null>(null)
const loading = ref(false)
const error = ref<string | null>(null)

async function load() {
  loading.value = true
  error.value = null
  try {
    event.value = await eventsApi.get(props.id)
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

function pretty(value: unknown): string {
  return value == null ? '' : JSON.stringify(value, null, 2)
}

onMounted(load)
</script>

<template>
  <div class="row between" style="margin-bottom: 16px">
    <h1>Event</h1>
    <RouterLink to="/events" class="btn">← Back to events</RouterLink>
  </div>

  <div v-if="loading" class="empty">Loading…</div>
  <div v-else-if="error" class="error-banner">{{ error }}</div>
  <template v-else-if="event">
    <div class="card">
      <div class="row wrap" style="gap: 24px">
        <div>
          <div class="muted" style="font-size: 12px">Status</div>
          <StatusBadge :status="event.status" />
        </div>
        <div>
          <div class="muted" style="font-size: 12px">Trigger</div>
          <span class="badge neutral">{{ event.triggerType }}</span>
        </div>
        <div>
          <div class="muted" style="font-size: 12px">Agent</div>
          <RouterLink :to="{ name: 'agent-detail', params: { id: event.agentId } }">
            {{ event.agentName }}
          </RouterLink>
        </div>
        <div>
          <div class="muted" style="font-size: 12px">Event type</div>
          <span class="mono">{{ event.eventType }}</span>
        </div>
        <div>
          <div class="muted" style="font-size: 12px">Duration</div>
          <span class="mono">{{ event.durationMs }}ms</span>
        </div>
        <div>
          <div class="muted" style="font-size: 12px">Triggered by</div>
          <span class="mono">{{ event.triggeredBy }}</span>
        </div>
        <div>
          <div class="muted" style="font-size: 12px">Created at</div>
          <span class="mono">{{ new Date(event.createdAt).toLocaleString() }}</span>
        </div>
      </div>
    </div>

    <div class="card">
      <h2>Input</h2>
      <pre class="code">{{ pretty(event.input) }}</pre>
    </div>

    <div v-if="event.status === 'SUCCESS'" class="card">
      <h2>Payload</h2>
      <pre class="code">{{ pretty(event.payload) }}</pre>
    </div>

    <div v-else class="card">
      <h2>Error</h2>
      <div class="error-banner" style="margin: 0">{{ event.errorMessage }}</div>
    </div>
  </template>
</template>
