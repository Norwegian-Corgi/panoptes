<script setup lang="ts">
import { computed } from 'vue'
import type { EventStatus } from '../api/types'

const props = defineProps<{ status: EventStatus }>()
const cls = computed(() => {
  switch (props.status) {
    case 'SUCCESS': return 'success'
    case 'FAILED': return 'failed'
    case 'SKIPPED': return 'skipped'
  }
})
</script>

<template>
  <span :class="['badge', cls]">{{ status }}</span>
</template>
