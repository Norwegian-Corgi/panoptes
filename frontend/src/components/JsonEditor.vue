<script setup lang="ts">
import { ref, watch } from 'vue'

const props = withDefaults(
  defineProps<{
    modelValue: unknown
    label?: string
    rows?: number
    hint?: string
  }>(),
  { rows: 6 }
)
const emit = defineEmits<{
  (e: 'update:modelValue', value: unknown): void
}>()

const text = ref(stringify(props.modelValue))
const error = ref<string | null>(null)

function stringify(value: unknown): string {
  if (value == null) return ''
  try {
    return JSON.stringify(value, null, 2)
  } catch {
    return String(value)
  }
}

watch(
  () => props.modelValue,
  (val) => {
    const external = stringify(val)
    if (external !== text.value) {
      text.value = external
      error.value = null
    }
  }
)

function onInput(event: Event) {
  const value = (event.target as HTMLTextAreaElement).value
  text.value = value
  if (value.trim() === '') {
    error.value = null
    emit('update:modelValue', null)
    return
  }
  try {
    const parsed = JSON.parse(value)
    error.value = null
    emit('update:modelValue', parsed)
  } catch (e) {
    error.value = (e as Error).message
  }
}
</script>

<template>
  <div class="field">
    <label v-if="label">{{ label }}</label>
    <textarea :rows="rows" :value="text" @input="onInput" spellcheck="false" />
    <div v-if="hint && !error" class="hint">{{ hint }}</div>
    <div v-if="error" class="error">Invalid JSON: {{ error }}</div>
  </div>
</template>
