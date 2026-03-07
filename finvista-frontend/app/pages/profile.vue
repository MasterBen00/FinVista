<script setup lang="ts">
definePageMeta({ middleware: ['auth'] })

const authStore = useAuthStore()
const toast = useToast()
const { t } = useI18n()
const { currencyItems } = useCurrencies()
const { upgrade } = useBillingApi()
const { getMyReferral } = useReferralApi()
const { exportMyData, deleteMyAccount, listSessions, revokeSession } = useAuthApi()
const { getPreferences, updatePreferences } = useEngagementApi()
const goToOnboarding = () => navigateTo('/onboarding?rerun=1')

await authStore.fetchMe()

const languageItems = [
  { label: 'English', value: 'en' },
  { label: 'Bangla', value: 'bn' }
] as const

const form = reactive({
  fullName: authStore.user?.fullName || '',
  defaultCurrency: authStore.user?.defaultCurrency || 'BDT',
  language: (authStore.user?.language || 'en') as 'en' | 'bn'
})

const saving = ref(false)
const savingEngagement = ref(false)
const upgrading = ref(false)
const referral = ref<{ referralCode: string; referralLink: string; successfulReferrals: number; rewardCredits: number; eligiblePendingRewards: number } | null>(null)
const initials = computed(() =>
  (form.fullName || authStore.user?.fullName || 'U')
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map(part => part[0]?.toUpperCase() || '')
    .join('')
)
const exportingData = ref(false)
const deletingAccount = ref(false)
const confirmDeleteOpen = ref(false)
const sessions = ref<any[]>([])
const sessionsLoading = ref(false)
const revokingSessionId = ref<string | null>(null)
const engagementPrefs = reactive({
  timezone: authStore.user?.timezone || 'Asia/Dhaka',
  weeklySummaryEmailEnabled: authStore.user?.weeklySummaryEmailEnabled ?? true,
  nudgeOptIn: authStore.user?.nudgeOptIn ?? true
})

const submit = async () => {
  saving.value = true
  try {
    await authStore.saveProfile({
      fullName: form.fullName.trim(),
      defaultCurrency: form.defaultCurrency.trim().toUpperCase(),
      language: form.language
    })
    toast.add({ title: t('text.saved_2'), description: t('Profile updated successfully.') })
  } catch (error: any) {
    toast.add({ title: t('text.update_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    saving.value = false
  }
}

const onUpgrade = async () => {
  upgrading.value = true
  try {
    const updated = await upgrade()
    authStore.setUser(updated)
    toast.add({ title: t('text.plan_upgraded'), description: t('You are now on Pro plan.') })
  } catch (error: any) {
    toast.add({ title: t('text.upgrade_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    upgrading.value = false
  }
}

const copyReferral = async () => {
  if (!referral.value?.referralLink) return
  await navigator.clipboard.writeText(referral.value.referralLink)
  toast.add({ title: t('text.referral_link_copied') })
}

const loadReferral = async () => {
  try {
    referral.value = await getMyReferral()
  } catch {
    referral.value = null
  }
}

const onExportData = async () => {
  exportingData.value = true
  try {
    const payload = await exportMyData()
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `finvista-data-export-${new Date().toISOString().slice(0, 10)}.json`
    a.click()
    URL.revokeObjectURL(url)
    toast.add({ title: 'Data export downloaded' })
  } catch (error: any) {
    toast.add({ title: 'Export failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    exportingData.value = false
  }
}

const onDeleteAccount = async () => {
  deletingAccount.value = true
  try {
    await deleteMyAccount()
    authStore.setUser(null)
    toast.add({ title: 'Account deleted' })
    await navigateTo('/login')
  } catch (error: any) {
    toast.add({ title: 'Delete failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    deletingAccount.value = false
    confirmDeleteOpen.value = false
  }
}

const loadSessions = async () => {
  sessionsLoading.value = true
  try {
    sessions.value = await listSessions()
  } catch (error: any) {
    toast.add({ title: 'Failed to load sessions', description: error?.message || 'Try again', color: 'error' })
  } finally {
    sessionsLoading.value = false
  }
}

const loadEngagementPrefs = async () => {
  try {
    const payload = await getPreferences()
    engagementPrefs.timezone = payload.timezone
    engagementPrefs.weeklySummaryEmailEnabled = payload.weeklySummaryEmailEnabled
    engagementPrefs.nudgeOptIn = payload.nudgeOptIn
  } catch {
    // no-op
  }
}

const saveEngagementPrefs = async () => {
  savingEngagement.value = true
  try {
    const payload = await updatePreferences({
      timezone: engagementPrefs.timezone.trim(),
      weeklySummaryEmailEnabled: engagementPrefs.weeklySummaryEmailEnabled,
      nudgeOptIn: engagementPrefs.nudgeOptIn
    })
    engagementPrefs.timezone = payload.timezone
    engagementPrefs.weeklySummaryEmailEnabled = payload.weeklySummaryEmailEnabled
    engagementPrefs.nudgeOptIn = payload.nudgeOptIn
    await authStore.fetchMe()
    toast.add({ title: 'Reminder preferences saved' })
  } catch (error: any) {
    toast.add({ title: 'Preference update failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    savingEngagement.value = false
  }
}

const onRevokeSession = async (id: string) => {
  revokingSessionId.value = id
  try {
    await revokeSession(id)
    toast.add({ title: 'Session revoked' })
    await loadSessions()
  } catch (error: any) {
    toast.add({ title: 'Revoke failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    revokingSessionId.value = null
  }
}

await loadReferral()
await loadSessions()
await loadEngagementPrefs()
</script>

<template>
  <div class="mx-auto w-full max-w-4xl space-y-6">
    <UCard class="relative overflow-hidden border-0 bg-gradient-to-br from-emerald-500/15 via-cyan-500/10 to-sky-500/15">
      <div class="pointer-events-none absolute -right-14 -top-14 h-40 w-40 rounded-full bg-cyan-400/20 blur-2xl" />
      <div class="pointer-events-none absolute -bottom-16 -left-16 h-44 w-44 rounded-full bg-emerald-400/15 blur-2xl" />
      <div class="relative flex flex-wrap items-center gap-4">
        <div class="flex h-14 w-14 items-center justify-center rounded-2xl bg-white/70 text-lg font-bold text-slate-800 shadow-sm dark:bg-slate-900/70 dark:text-slate-100">
          {{ initials }}
        </div>
        <div class="min-w-0 flex-1">
          <h1 class="truncate text-2xl font-semibold text-slate-900 dark:text-slate-100">
            {{ form.fullName || 'Your Profile' }}
          </h1>
          <p class="truncate text-sm text-slate-600 dark:text-slate-300">
            {{ authStore.user?.email || 'No email available' }}
          </p>
        </div>
        <UBadge color="neutral" variant="soft" class="whitespace-nowrap">
          {{ authStore.user?.plan || 'FREE' }} Plan
        </UBadge>
      </div>
    </UCard>

    <form class="grid gap-6 md:grid-cols-2" @submit.prevent="submit">
      <UCard class="md:col-span-2">
        <template #header>
          <div>
            <h2 class="text-base font-semibold">Identity</h2>
            <p class="text-sm text-muted">How your name appears across FinVista.</p>
          </div>
        </template>
        <div class="grid gap-4 sm:grid-cols-[170px_minmax(0,1fr)] sm:items-center">
          <label for="profile-full-name" class="text-sm font-medium sm:text-right">Full name</label>
          <UInput
            id="profile-full-name"
            v-model="form.fullName"
            autocomplete="name"
            placeholder="Your full name"
            required
          />
        </div>
      </UCard>

      <UCard>
        <template #header>
          <div>
            <h2 class="text-base font-semibold">Preferences</h2>
            <p class="text-sm text-muted">Default choices for your finance tracking.</p>
          </div>
        </template>
        <div class="space-y-4">
          <div class="grid gap-2">
            <label for="profile-currency" class="text-sm font-medium">Default currency</label>
            <USelect
              id="profile-currency"
              v-model="form.defaultCurrency"
              :items="currencyItems"
            />
            <p class="text-xs text-muted">Pick your default money unit for totals and reports.</p>
          </div>
          <div class="grid gap-2">
            <label for="profile-language" class="text-sm font-medium">Language</label>
            <USelect id="profile-language" v-model="form.language" :items="languageItems" />
          </div>
          <div class="grid gap-2">
            <label for="profile-timezone" class="text-sm font-medium">Timezone</label>
            <UInput id="profile-timezone" v-model="engagementPrefs.timezone" placeholder="Asia/Dhaka" />
          </div>
          <div class="grid gap-2">
            <USwitch v-model="engagementPrefs.weeklySummaryEmailEnabled" label="Weekly summary reminders" />
            <USwitch v-model="engagementPrefs.nudgeOptIn" label="Inactivity nudges" />
            <div>
              <UButton type="button" size="xs" color="neutral" variant="soft" :loading="savingEngagement" @click="saveEngagementPrefs">
                Save reminder preferences
              </UButton>
            </div>
          </div>
        </div>
      </UCard>

      <UCard class="flex flex-col justify-between">
        <template #header>
          <div>
            <h2 class="text-base font-semibold">Account</h2>
            <p class="text-sm text-muted">Basic account details from your current session.</p>
          </div>
        </template>
        <div class="space-y-3 text-sm">
          <div class="flex items-center justify-between gap-3">
            <span class="text-muted">Email</span>
            <span class="truncate font-medium">{{ authStore.user?.email || '-' }}</span>
          </div>
          <div class="flex items-center justify-between gap-3">
            <span class="text-muted">Language</span>
            <span class="font-medium">{{ form.language === 'bn' ? 'Bangla' : 'English' }}</span>
          </div>
          <div class="flex items-center justify-between gap-3">
            <span class="text-muted">Currency</span>
            <span class="font-medium">{{ form.defaultCurrency.toUpperCase() || 'BDT' }}</span>
          </div>
          <div class="flex items-center justify-between gap-3">
            <span class="text-muted">Plan</span>
            <span class="font-medium">{{ authStore.user?.plan || 'FREE' }}</span>
          </div>
          <div class="pt-2">
            <div class="flex flex-wrap gap-2">
              <UButton size="xs" color="neutral" variant="soft" @click="goToOnboarding">Run onboarding again</UButton>
              <UButton size="xs" color="neutral" variant="soft" :loading="exportingData" @click="onExportData">Export my data</UButton>
              <UButton size="xs" color="error" variant="soft" @click="confirmDeleteOpen = true">Delete account</UButton>
              <UButton size="xs" color="neutral" variant="soft" to="/dev/system">Open system debug</UButton>
            </div>
          </div>
        </div>
      </UCard>

      <UCard class="md:col-span-2">
        <template #header>
          <div>
            <h2 class="text-base font-semibold">Referral & growth</h2>
            <p class="text-sm text-muted">Invite friends and track successful signups.</p>
          </div>
        </template>
        <div v-if="!referral" class="text-sm text-muted">Referral data unavailable right now.</div>
        <div v-else class="space-y-3">
          <div class="grid gap-2 md:grid-cols-3">
            <UCard>
              <p class="text-xs text-muted">Referral code</p>
              <p class="text-base font-semibold">{{ referral.referralCode }}</p>
            </UCard>
            <UCard>
              <p class="text-xs text-muted">Successful referrals</p>
              <p class="text-base font-semibold">{{ referral.successfulReferrals }}</p>
            </UCard>
            <UCard>
              <p class="text-xs text-muted">Share link</p>
              <p class="truncate text-sm">{{ referral.referralLink }}</p>
            </UCard>
          </div>
          <div class="grid gap-2 md:grid-cols-2">
            <UCard>
              <p class="text-xs text-muted">Reward credits</p>
              <p class="text-base font-semibold">{{ referral.rewardCredits }}</p>
            </UCard>
            <UCard>
              <p class="text-xs text-muted">Pending eligible rewards</p>
              <p class="text-base font-semibold">{{ referral.eligiblePendingRewards }}</p>
            </UCard>
          </div>
          <UButton color="neutral" variant="soft" icon="i-lucide-copy" @click="copyReferral">Copy referral link</UButton>
        </div>
      </UCard>

      <UCard class="md:col-span-2">
        <template #header>
          <div class="flex items-center justify-between gap-2">
            <div>
              <h2 class="text-base font-semibold">Active sessions</h2>
              <p class="text-sm text-muted">Manage devices that can access your account.</p>
            </div>
            <UButton size="xs" color="neutral" variant="soft" :loading="sessionsLoading" @click="loadSessions">Refresh</UButton>
          </div>
        </template>
        <AppEmptyState v-if="!sessions.length" title="No active sessions" />
        <div v-else class="space-y-2">
          <div v-for="session in sessions" :key="session.id" class="rounded-lg border border-default p-3 text-sm">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <p class="font-medium">{{ session.current ? 'Current device' : 'Device session' }}</p>
              <UBadge :color="session.revokedAt ? 'neutral' : 'success'" variant="soft">
                {{ session.revokedAt ? 'Revoked' : 'Active' }}
              </UBadge>
            </div>
            <p class="text-muted">{{ session.userAgent || 'Unknown user agent' }}</p>
            <p class="text-xs text-muted">IP: {{ session.ipAddress || '-' }} | Created: {{ new Date(session.createdAt).toLocaleString() }}</p>
            <p class="text-xs text-muted">Last used: {{ session.lastUsedAt ? new Date(session.lastUsedAt).toLocaleString() : '-' }}</p>
            <div class="mt-2 flex justify-end">
              <UButton
                v-if="!session.current && !session.revokedAt"
                size="xs"
                color="error"
                variant="soft"
                :loading="revokingSessionId === session.id"
                @click="onRevokeSession(session.id)"
              >
                Revoke session
              </UButton>
            </div>
          </div>
        </div>
      </UCard>

      <div class="md:col-span-2">
        <UCard>
          <div class="flex flex-wrap items-center justify-between gap-3">
            <p class="text-sm text-muted">Save your changes to apply them across dashboard and reports.</p>
            <div class="flex items-center gap-2">
              <UButton
                v-if="authStore.user?.plan !== 'PRO'"
                type="button"
                color="warning"
                variant="soft"
                :loading="upgrading"
                icon="i-lucide-crown"
                @click="onUpgrade"
              >
                Upgrade to Pro
              </UButton>
              <UButton type="submit" :loading="saving || authStore.loading" icon="i-lucide-save">
                Save changes
              </UButton>
            </div>
          </div>
        </UCard>
      </div>
    </form>

    <UModal v-model:open="confirmDeleteOpen" title="Delete account">
      <template #body>
        <p class="text-sm text-muted">
          This will disable your account and logout all sessions immediately. This action cannot be undone.
        </p>
      </template>
      <template #footer>
        <div class="flex w-full justify-end gap-2">
          <UButton color="neutral" variant="soft" @click="confirmDeleteOpen = false">Cancel</UButton>
          <UButton color="error" :loading="deletingAccount" @click="onDeleteAccount">Delete permanently</UButton>
        </div>
      </template>
    </UModal>
  </div>
</template>
