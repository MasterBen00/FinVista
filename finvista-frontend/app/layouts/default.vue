<script setup lang="ts">
import {useAuthStore} from "../stores/auth";

const authStore = useAuthStore()

const onLogout = async () => {
  await authStore.logout()
  await navigateTo('/login')
}
</script>

<template>
  <div class="min-h-screen bg-slate-50 text-slate-900 dark:bg-slate-950 dark:text-slate-100">
    <header class="border-b border-slate-200 bg-white/80 backdrop-blur dark:border-slate-800 dark:bg-slate-900/80">
      <div class="mx-auto flex max-w-5xl items-center justify-between px-4 py-3">
        <NuxtLink to="/dashboard" class="text-lg font-semibold">FinVista</NuxtLink>
        <div class="flex items-center gap-3">
          <UButton v-if="authStore.isAuthenticated" variant="ghost" to="/reports">Reports</UButton>
          <UButton v-if="authStore.isAuthenticated" variant="ghost" to="/categories">Categories</UButton>
          <UButton v-if="authStore.isAuthenticated" variant="ghost" to="/transactions">Transactions</UButton>
          <UButton v-if="authStore.isAuthenticated" variant="ghost" to="/profile">Profile</UButton>
          <UButton v-if="authStore.isAuthenticated" color="neutral" variant="soft" @click="onLogout">Logout</UButton>
          <UButton v-else variant="soft" to="/login">Login</UButton>
        </div>
      </div>
    </header>
    <main class="mx-auto max-w-5xl px-4 py-6">
      <slot />
    </main>
  </div>
</template>
