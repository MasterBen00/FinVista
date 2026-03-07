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
const commandOpen = ref(false)
const commandQuery = ref('')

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
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    commandOpen.value = true
    return
  }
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

const primaryNav = [
  { label: 'Dashboard', to: '/dashboard' },
  { label: 'Transactions', to: '/transactions' },
  { label: 'Reports', to: '/reports' },
  { label: 'Budgets', to: '/budgets' },
  { label: 'Profile', to: '/profile' }
] as const

const moreNav = computed(() =>
  navGroups.flatMap(group => group.items).filter(item => !primaryNav.some(p => p.to === item.to))
)

const commandItems = computed(() => {
  const base = [
    ...primaryNav,
    ...moreNav.value,
    { label: 'Pricing', to: '/pricing' },
    { label: 'API Docs', to: '/api-docs' },
    { label: 'Support', to: '/support' },
    { label: 'FAQ', to: '/faq' },
    { label: 'Privacy', to: '/privacy' },
    { label: 'Terms', to: '/terms' },
    ...(authStore.user?.role === 'ADMIN' ? [{ label: 'Admin', to: '/admin' }] : [])
  ]
  const q = commandQuery.value.trim().toLowerCase()
  if (!q) return base
  return base.filter(item => item.label.toLowerCase().includes(q) || item.to.includes(q))
})

const goCommand = async (to: string) => {
  commandOpen.value = false
  commandQuery.value = ''
  await navigateTo(to)
}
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
          <UButton color="neutral" variant="soft" size="sm" @click="commandOpen = true">Cmd/Ctrl+K</UButton>

          <UButton variant="ghost" to="/pricing" @click="closeMenus">Pricing</UButton>

          <template v-if="authStore.isAuthenticated">
            <template v-if="authStore.user?.onboardingCompleted">
              <UButton
                v-for="item in primaryNav"
                :key="item.to"
                variant="ghost"
                :to="item.to"
                class="hidden md:inline-flex"
                @click="closeMenus"
              >
                {{ item.label }}
              </UButton>

              <div class="relative hidden md:block">
                <button
                  type="button"
                  class="rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 hover:text-slate-900 dark:text-slate-200 dark:hover:bg-slate-800 dark:hover:text-slate-50"
                  :class="{ 'bg-slate-100 dark:bg-slate-800': openDesktopGroup === 'More' }"
                  @click.stop="toggleDesktopGroup('More')"
                >
                  More
                </button>
                <div
                  v-if="openDesktopGroup === 'More'"
                  class="absolute right-0 z-[70] mt-2 w-44 rounded-lg border border-slate-200 bg-white p-1 shadow-lg dark:border-slate-700 dark:bg-slate-900"
                >
                  <NuxtLink
                    v-for="item in moreNav"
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
              <NuxtLink
                v-for="item in [...primaryNav, ...moreNav]"
                :key="item.to"
                :to="item.to"
                class="block rounded-md px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800"
                @click="closeMenus"
              >
                {{ item.label }}
              </NuxtLink>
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
    <footer class="border-t border-slate-200 bg-white/70 px-4 py-4 text-xs text-slate-600 dark:border-slate-800 dark:bg-slate-900/70 dark:text-slate-300">
      <div class="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-2">
        <p>FinVista</p>
        <div class="flex flex-wrap items-center gap-3">
          <NuxtLink to="/api-docs" class="hover:underline">API Docs</NuxtLink>
          <NuxtLink to="/privacy" class="hover:underline">Privacy</NuxtLink>
          <NuxtLink to="/terms" class="hover:underline">Terms</NuxtLink>
          <NuxtLink to="/faq" class="hover:underline">FAQ</NuxtLink>
          <NuxtLink to="/support" class="hover:underline">Support</NuxtLink>
        </div>
      </div>
    </footer>

    <UModal v-model:open="commandOpen" title="Quick command">
      <template #body>
        <div class="space-y-3">
          <UInput v-model="commandQuery" placeholder="Type a page name..." autofocus />
          <div class="max-h-72 space-y-1 overflow-y-auto">
            <button
              v-for="item in commandItems"
              :key="item.to"
              type="button"
              class="w-full rounded-md px-3 py-2 text-left text-sm transition hover:bg-muted"
              @click="goCommand(item.to)"
            >
              <span class="font-medium">{{ item.label }}</span>
              <span class="ml-2 text-xs text-muted">{{ item.to }}</span>
            </button>
            <p v-if="!commandItems.length" class="text-sm text-muted">No matching command.</p>
          </div>
        </div>
      </template>
    </UModal>
  </div>
</template>
