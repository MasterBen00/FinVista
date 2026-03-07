<script setup lang="ts">
import { useTheme } from '~/composables/useTheme'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()
const { preference, setPreference } = useTheme()
const route = useRoute()

const canInstall = ref(false)
const isOffline = ref(false)
const openDesktopGroup = ref<string | null>(null)
const mobileMenuOpen = ref(false)
const navMenuContainer = ref<HTMLElement | null>(null)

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

const closeMenus = () => {
  openDesktopGroup.value = null
  mobileMenuOpen.value = false
}

const toggleDesktopGroup = (label: string) => {
  mobileMenuOpen.value = false
  openDesktopGroup.value = openDesktopGroup.value === label ? null : label
}

const toggleMobileMenu = () => {
  openDesktopGroup.value = null
  mobileMenuOpen.value = !mobileMenuOpen.value
}

const onGlobalClick = (event: MouseEvent) => {
  const target = event.target as Node | null
  if (!target || !navMenuContainer.value) return
  if (!navMenuContainer.value.contains(target)) closeMenus()
}

const onGlobalKeyDown = (event: KeyboardEvent) => {
  if (event.key === 'Escape') closeMenus()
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
  window.addEventListener('click', onGlobalClick)
  window.addEventListener('keydown', onGlobalKeyDown)
})

onBeforeUnmount(() => {
  window.removeEventListener('online', onOnline)
  window.removeEventListener('offline', onOffline)
  window.removeEventListener('beforeinstallprompt', onBeforeInstallPrompt)
  window.removeEventListener('appinstalled', onInstalled)
  window.removeEventListener('click', onGlobalClick)
  window.removeEventListener('keydown', onGlobalKeyDown)
})

watch(
  () => route.fullPath,
  () => closeMenus()
)

const themeItems = [
  { label: 'System', value: 'system' },
  { label: 'Light', value: 'light' },
  { label: 'Dark', value: 'dark' }
] as const

const navGroups = [
  {
    label: 'Manage',
    items: [
      { label: 'Categories', to: '/categories' },
      { label: 'Accounts', to: '/accounts' },
      { label: 'Import', to: '/import' }
    ]
  },
  {
    label: 'Planning',
    items: [
      { label: 'Reports', to: '/reports' },
      { label: 'Budgets', to: '/budgets' },
      { label: 'Goals', to: '/goals' },
      { label: 'Recurring', to: '/recurring' }
    ]
  },
  {
    label: 'Sharing',
    items: [
      { label: 'Household', to: '/household' },
      { label: 'Notifications', to: '/notifications' }
    ]
  }
] as const
</script>

<template>
  <div class="min-h-screen bg-slate-50 text-slate-900 dark:bg-slate-950 dark:text-slate-100">
    <header class="sticky top-0 z-40 border-b border-slate-200 bg-white/80 backdrop-blur dark:border-slate-800 dark:bg-slate-900/80">
      <div class="mx-auto flex max-w-5xl items-center justify-between px-4 py-3">
        <NuxtLink to="/dashboard" class="text-lg font-semibold" @click="closeMenus">FinVista</NuxtLink>
        <div ref="navMenuContainer" class="relative z-50 flex items-center gap-2">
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

          <UButton variant="ghost" to="/pricing" @click="closeMenus">Pricing</UButton>

          <template v-if="authStore.isAuthenticated">
            <template v-if="authStore.user?.onboardingCompleted">
              <UButton variant="ghost" to="/dashboard" @click="closeMenus">Dashboard</UButton>
              <UButton variant="ghost" to="/transactions" @click="closeMenus">Transactions</UButton>

              <div v-for="group in navGroups" :key="group.label" class="relative hidden md:block">
                <button
                  type="button"
                  class="rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 hover:text-slate-900 dark:text-slate-200 dark:hover:bg-slate-800 dark:hover:text-slate-50"
                  :class="{ 'bg-slate-100 dark:bg-slate-800': openDesktopGroup === group.label }"
                  @click.stop="toggleDesktopGroup(group.label)"
                >
                  {{ group.label }}
                </button>
                <div
                  v-if="openDesktopGroup === group.label"
                  class="absolute right-0 z-[70] mt-2 w-44 rounded-lg border border-slate-200 bg-white p-1 shadow-lg dark:border-slate-700 dark:bg-slate-900"
                >
                  <NuxtLink
                    v-for="item in group.items"
                    :key="item.to"
                    :to="item.to"
                    class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800"
                    @click="closeMenus"
                  >
                    {{ item.label }}
                  </NuxtLink>
                </div>
              </div>
            </template>
            <UButton v-else variant="ghost" to="/onboarding" @click="closeMenus">Onboarding</UButton>

            <UButton variant="ghost" to="/profile" @click="closeMenus">Profile</UButton>
            <UButton v-if="authStore.user?.role === 'ADMIN'" variant="ghost" to="/admin" @click="closeMenus">Admin</UButton>
          </template>

          <div v-if="authStore.isAuthenticated && authStore.user?.onboardingCompleted" class="relative md:hidden">
            <button
              type="button"
              class="rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 hover:text-slate-900 dark:text-slate-200 dark:hover:bg-slate-800 dark:hover:text-slate-50"
              :class="{ 'bg-slate-100 dark:bg-slate-800': mobileMenuOpen }"
              @click.stop="toggleMobileMenu"
            >
              Menu
            </button>
            <div
              v-if="mobileMenuOpen"
              class="absolute right-0 z-[70] mt-2 w-48 rounded-lg border border-slate-200 bg-white p-1 shadow-lg dark:border-slate-700 dark:bg-slate-900"
            >
              <NuxtLink to="/reports" class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" @click="closeMenus">Reports</NuxtLink>
              <NuxtLink to="/categories" class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" @click="closeMenus">Categories</NuxtLink>
              <NuxtLink to="/accounts" class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" @click="closeMenus">Accounts</NuxtLink>
              <NuxtLink to="/budgets" class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" @click="closeMenus">Budgets</NuxtLink>
              <NuxtLink to="/goals" class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" @click="closeMenus">Goals</NuxtLink>
              <NuxtLink to="/recurring" class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" @click="closeMenus">Recurring</NuxtLink>
              <NuxtLink to="/import" class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" @click="closeMenus">Import</NuxtLink>
              <NuxtLink to="/household" class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" @click="closeMenus">Household</NuxtLink>
              <NuxtLink to="/notifications" class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" @click="closeMenus">Notifications</NuxtLink>
              <NuxtLink v-if="authStore.user?.role === 'ADMIN'" to="/admin" class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" @click="closeMenus">Admin</NuxtLink>
            </div>
          </div>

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
