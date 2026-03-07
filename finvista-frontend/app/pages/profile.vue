<script setup lang="ts">
definePageMeta({ middleware: ['auth'] })

const authStore = useAuthStore()
const toast = useToast()
const { upgrade } = useBillingApi()
const { getMyReferral } = useReferralApi()
const goToOnboarding = () => navigateTo('/onboarding?rerun=1')

await authStore.fetchMe()

const languageItems = [
  { label: 'English', value: 'en' },
  { label: 'Bangla', value: 'bn' }
] as const

const currencyItems = [
  { label: 'Bangladeshi Taka (BDT)', value: 'BDT' },
  { label: 'US Dollar (USD)', value: 'USD' },
  { label: 'Euro (EUR)', value: 'EUR' },
  { label: 'British Pound (GBP)', value: 'GBP' },
  { label: 'Indian Rupee (INR)', value: 'INR' },
  { label: 'UAE Dirham (AED)', value: 'AED' },
  { label: 'Saudi Riyal (SAR)', value: 'SAR' }
] as const

const form = reactive({
  fullName: authStore.user?.fullName || '',
  defaultCurrency: authStore.user?.defaultCurrency || 'BDT',
  language: (authStore.user?.language || 'en') as 'en' | 'bn'
})

const saving = ref(false)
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

const submit = async () => {
  saving.value = true
  try {
    await authStore.saveProfile({
      fullName: form.fullName.trim(),
      defaultCurrency: form.defaultCurrency.trim().toUpperCase(),
      language: form.language
    })
    toast.add({ title: 'Saved', description: 'Profile updated successfully.' })
  } catch (error: any) {
    toast.add({ title: 'Update failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    saving.value = false
  }
}

const onUpgrade = async () => {
  upgrading.value = true
  try {
    const updated = await upgrade()
    authStore.setUser(updated)
    toast.add({ title: 'Plan upgraded', description: 'You are now on Pro plan.' })
  } catch (error: any) {
    toast.add({ title: 'Upgrade failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    upgrading.value = false
  }
}

const copyReferral = async () => {
  if (!referral.value?.referralLink) return
  await navigator.clipboard.writeText(referral.value.referralLink)
  toast.add({ title: 'Referral link copied' })
}

const loadReferral = async () => {
  try {
    referral.value = await getMyReferral()
  } catch {
    referral.value = null
  }
}

await loadReferral()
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
  </div>
</template>
