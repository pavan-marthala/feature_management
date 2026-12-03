<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  label: string
  variant?: 'default' | 'success' | 'danger' | 'warning' | 'info' | 'indigo' | 'cyan'
}>()

const colorClass = computed(() => `badge--${props.variant || 'default'}`)
</script>

<template>
  <span class="badge" :class="colorClass">
    {{ label }}
  </span>
</template>

<style scoped>
.badge {
  display: inline-flex;
  align-items: center;
  padding: 3px 10px;
  font-size: 0.7rem;
  font-weight: 600;
  border-radius: var(--radius-full);
  text-transform: uppercase;
  letter-spacing: 0.05em;
  white-space: nowrap;
}

.badge--default {
  background: var(--bd);
  color: var(--tx2);
}
.badge--success {
  background: var(--onbg);
  color: var(--ontx);
}
.badge--danger {
  background: var(--dbg);
  color: var(--dtx);
}
.badge--warning {
  background: var(--wbg);
  color: var(--wtx);
}
.badge--info {
  background: var(--pribg);
  color: var(--pritx);
}
.badge--indigo {
  background: var(--pribg);
  color: var(--pritx);
}
.badge--cyan {
  background: var(--pribg);
  color: var(--pritx);
}
</style>
