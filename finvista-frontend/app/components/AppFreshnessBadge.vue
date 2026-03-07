<script setup lang="ts">
const props = defineProps<{
  at?: string | Date | null
  label?: string
}>()

const text = computed(() => {
  if (!props.at) return 'Not synced yet'
  const value = typeof props.at === 'string' ? new Date(props.at) : props.at
  if (!value || Number.isNaN(value.getTime())) return 'Not synced yet'
  return value.toLocaleString()
})
</script>

<template>
  <UBadge color="neutral" variant="soft" class="whitespace-nowrap">
    {{ props.label || 'Updated' }}: {{ text }}
  </UBadge>
</template>
