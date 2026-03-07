<script setup lang="ts">
const props = withDefaults(defineProps<{
  title?: string
  description?: string
  retryLabel?: string
}>(), {
  title: 'Something went wrong',
  description: 'Please try again.',
  retryLabel: 'Retry'
})

const emit = defineEmits<{
  retry: []
}>()
</script>

<template>
  <div class="rounded-xl border border-error/30 bg-error/5 p-4">
    <p class="font-medium text-error">{{ props.title }}</p>
    <p class="mt-1 text-sm text-muted">{{ props.description }}</p>
    <UButton class="mt-3" size="sm" color="error" variant="soft" @click="emit('text.retry')">
      {{ props.retryLabel }}
    </UButton>
  </div>
</template>
