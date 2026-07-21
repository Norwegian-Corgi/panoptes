<script setup lang="ts">
import axios from 'axios'
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { agentsApi, agentTypesApi } from '../api/agents'
import type { AgentConfig, AgentConfigRequest, AgentType, ApiError } from '../api/types'
import JsonEditor from '../components/JsonEditor.vue'

const props = defineProps<{ id?: string }>()
const router = useRouter()

const isEdit = computed(() => Boolean(props.id))

const form = ref<AgentConfigRequest>({
  name: '',
  description: '',
  agentType: '',
  parameters: {},
  inputSchema: { type: 'object' },
  outputSchema: { type: 'object' },
  subscribesTo: [],
  schedule: '',
})
const subscribesToText = ref('')
const agentTypes = ref<AgentType[]>([])
const loading = ref(false)
const saving = ref(false)
const error = ref<string | null>(null)
const fieldErrors = ref<Record<string, string>>({})

const triggerInput = ref<unknown>({})
const triggerResult = ref<unknown | null>(null)
const triggerError = ref<string | null>(null)
const triggering = ref(false)

async function loadAgentTypes() {
  try {
    agentTypes.value = await agentTypesApi.list()
  } catch (e) {
    error.value = extractError(e)
  }
}

async function load() {
  if (!props.id) return
  loading.value = true
  try {
    const agent: AgentConfig = await agentsApi.get(props.id)
    form.value = {
      name: agent.name,
      description: agent.description,
      agentType: agent.agentType,
      parameters: agent.parameters,
      inputSchema: agent.inputSchema,
      outputSchema: agent.outputSchema,
      subscribesTo: agent.subscribesTo ?? [],
      schedule: agent.schedule ?? '',
    }
    subscribesToText.value = (agent.subscribesTo ?? []).join(', ')
  } catch (e) {
    error.value = extractError(e)
  } finally {
    loading.value = false
  }
}

function onTypeSelected() {
  if (isEdit.value) return
  const selected = agentTypes.value.find((t) => t.id === form.value.agentType)
  if (!selected) return
  form.value.inputSchema = selected.defaultInputSchema
  form.value.outputSchema = selected.defaultOutputSchema
  form.value.parameters = selected.defaultParameters
}

async function save() {
  saving.value = true
  error.value = null
  fieldErrors.value = {}
  const body: AgentConfigRequest = {
    ...form.value,
    schedule: form.value.schedule?.trim() ? form.value.schedule : null,
    subscribesTo: subscribesToText.value
      .split(',')
      .map((s) => s.trim())
      .filter((s) => s.length > 0),
  }
  try {
    let saved: AgentConfig
    if (isEdit.value && props.id) {
      saved = await agentsApi.update(props.id, body)
    } else {
      saved = await agentsApi.create(body)
    }
    router.push({ name: 'agent-detail', params: { id: saved.id } })
  } catch (e) {
    const apiErr = extractApiError(e)
    error.value = apiErr.message
    fieldErrors.value = apiErr.fieldErrors ?? {}
  } finally {
    saving.value = false
  }
}

async function remove() {
  if (!props.id) return
  if (!confirm(`Delete agent "${form.value.name}"?`)) return
  try {
    await agentsApi.delete(props.id)
    router.push({ name: 'agents' })
  } catch (e) {
    error.value = extractError(e)
  }
}

async function trigger() {
  if (!props.id) return
  triggering.value = true
  triggerResult.value = null
  triggerError.value = null
  try {
    triggerResult.value = await agentsApi.trigger(props.id, triggerInput.value)
  } catch (e) {
    triggerError.value = extractError(e)
  } finally {
    triggering.value = false
  }
}

function extractApiError(e: unknown): ApiError {
  if (axios.isAxiosError(e) && e.response?.data && typeof e.response.data === 'object') {
    return e.response.data as ApiError
  }
  return { message: extractError(e) }
}

function extractError(e: unknown): string {
  if (axios.isAxiosError(e)) {
    const data = e.response?.data as ApiError | undefined
    return data?.message ?? e.message
  }
  return (e as Error).message ?? String(e)
}

onMounted(async () => {
  await loadAgentTypes()
  await load()
})
</script>

<template>
  <div class="row between" style="margin-bottom: 16px">
    <h1>{{ isEdit ? form.name || 'Agent' : 'New agent' }}</h1>
    <RouterLink to="/agents" class="btn">← Back to agents</RouterLink>
  </div>

  <div v-if="loading" class="empty">Loading…</div>
  <template v-else>
    <div v-if="error" class="error-banner">{{ error }}</div>

    <div class="card">
      <h2>Configuration</h2>

      <div class="field">
        <label>Name</label>
        <input type="text" v-model="form.name" placeholder="hello-agent" />
        <div v-if="fieldErrors.name" class="error">{{ fieldErrors.name }}</div>
        <div v-else class="hint">Lowercase slug; used in event routing (agent.&lt;name&gt;).</div>
      </div>

      <div class="field">
        <label>Description</label>
        <input type="text" v-model="form.description" placeholder="What does this agent do?" />
      </div>

      <div class="field">
        <label>Agent type</label>
        <select v-model="form.agentType" @change="onTypeSelected">
          <option value="" disabled>Select a type…</option>
          <option v-for="t in agentTypes" :key="t.id" :value="t.id">
            {{ t.displayName }} — {{ t.description }}
          </option>
        </select>
        <div v-if="fieldErrors.agentType" class="error">{{ fieldErrors.agentType }}</div>
      </div>

      <div class="row">
        <div class="field grow">
          <label>Schedule (Quartz cron)</label>
          <input type="text" v-model="form.schedule" placeholder="0 */5 * * * ?" />
          <div class="hint">Leave blank for no schedule. Example: */30 * * * * ? (every 30s)</div>
        </div>
        <div class="field grow">
          <label>Subscribes to</label>
          <input
            type="text"
            v-model="subscribesToText"
            placeholder="agent.producer, alert.raised"
          />
          <div class="hint">Comma-separated event types. Fires this agent when a matching event is emitted.</div>
        </div>
      </div>

      <JsonEditor
        v-model="form.parameters"
        label="Parameters"
        hint="Static configuration passed to the agent as context.getParameters()."
        :rows="5"
      />
      <JsonEditor
        v-model="form.inputSchema"
        label="Input schema (JSON Schema)"
        :rows="6"
      />
      <JsonEditor
        v-model="form.outputSchema"
        label="Output schema (JSON Schema)"
        :rows="6"
      />

      <div class="row">
        <button class="primary" :disabled="saving" @click="save">
          {{ saving ? 'Saving…' : isEdit ? 'Save changes' : 'Create agent' }}
        </button>
        <button v-if="isEdit" class="danger" @click="remove">Delete</button>
      </div>
    </div>

    <div v-if="isEdit" class="card">
      <h2>Manual trigger</h2>
      <p class="muted">
        Send input JSON to this agent as a MANUAL trigger. Response shows the returned payload or
        the error that prevented execution.
      </p>
      <JsonEditor v-model="triggerInput" label="Input" :rows="5" />
      <div class="row">
        <button class="primary" :disabled="triggering" @click="trigger">
          {{ triggering ? 'Running…' : 'Trigger' }}
        </button>
        <RouterLink :to="{ name: 'events', query: { agentId: props.id } }" class="btn">
          View this agent's events
        </RouterLink>
      </div>
      <div v-if="triggerError" class="error-banner" style="margin-top: 16px">
        {{ triggerError }}
      </div>
      <div v-if="triggerResult !== null" style="margin-top: 16px">
        <h3>Result</h3>
        <pre class="code">{{ JSON.stringify(triggerResult, null, 2) }}</pre>
      </div>
    </div>
  </template>
</template>
