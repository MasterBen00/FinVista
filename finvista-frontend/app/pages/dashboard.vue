<script setup lang="ts">
import {useAuthStore} from "../stores/auth";

definePageMeta({ middleware: ['auth'] })

const authStore = useAuthStore()
await authStore.fetchMe()
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header>
        <h1 class="text-xl font-semibold">Dashboard</h1>
      </template>
      <p class="text-sm text-slate-600 dark:text-slate-300">
        Welcome, {{ authStore.user?.fullName }}.
      </p>
      <p class="mt-2 text-sm text-slate-600 dark:text-slate-300">
        Auth and profile MVP foundation is active. Next step is transactions, categories, and analytics cards.
      </p>
    </UCard>
  </div>
</template>
