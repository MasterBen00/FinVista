<script setup lang="ts">
import { useTheme } from '~/composables/useTheme'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()
const { preference, setPreference } = useTheme()
const canInstall = ref(false)
const isOffline = ref(false)
let deferredInstallPrompt: BeforeInstallPromptEvent | null = null
const onOnline = () => (isOffline.value = false)
const onOffline = () => (isOffline.value = true)
const onBeforeInstallPrompt = (event: Event) => {
  event.preventDefault()
  deferredInstallPrompt = event as BeforeInstallPromptEvent
  canInstall.value = true
}
const onInstalled = () => {
  deferredInstallPrompt = null
  canInstall.value = false
}

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed'; platform: string }>
}

const onLogout = async () => {
  await authStore.logout()
  await navigateTo('/login')
}

const onInstallClick = async () => {
  if (!deferredInstallPrompt) return
  await deferredInstallPrompt.prompt()
  await deferredInstallPrompt.userChoice
  deferredInstallPrompt = null
  canInstall.value = false
}

onMounted(() => {
  isOffline.value = !navigator.onLine
  window.addEventListener('online', onOnline)
  window.addEventListener('offline', onOffline)
  window.addEventListener('beforeinstallprompt', onBeforeInstallPrompt)
  window.addEventListener('appinstalled', onInstalled)
})

onBeforeUnmount(() => {
  window.removeEventListener('online', onOnline)
  window.removeEventListener('offline', onOffline)
  window.removeEventListener('beforeinstallprompt', onBeforeInstallPrompt)
  window.removeEventListener('appinstalled', onInstalled)
})

const themeItems = [
  { label: 'System', value: 'system' },
  { label: 'Light', value: 'light' },
  { label: 'Dark', value: 'dark' }
] as const
</script>

<template>
  <div class="min-h-screen bg-slate-50 text-slate-900 dark:bg-slate-950 dark:text-slate-100">
    <header class="border-b border-slate-200 bg-white/80 backdrop-blur dark:border-slate-800 dark:bg-slate-900/80">
      <div class="mx-auto flex max-w-5xl items-center justify-between px-4 py-3">
        <NuxtLink to="/dashboard" class="text-lg font-semibold">FinVista</NuxtLink>
        <div class="flex items-center gap-3">
          <UBadge v-if="isOffline" color="warning" variant="soft">Offline</UBadge>
          <UButton
            v-if="canInstall"
            color="primary"
            variant="soft"
            size="sm"
            icon="i-lucide-download"
            @click="onInstallClick"
          >
            Install
          </UButton>
          <USelect
            v-model="preference"
            :items="themeItems"
            class="w-28"
            @update:model-value="(value) => setPreference(value as 'system' | 'light' | 'dark')"
          />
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
