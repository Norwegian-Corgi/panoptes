<script setup lang="ts">
import type { EventStatus } from '../api/types'

const props = defineProps<{ status: EventStatus }>()
const cls = props.status === 'SUCCESS' ? 'success' : 'failed'
</script>

<template>
  <span :class="['badge', cls]">{{ status }}</span>
</template>
