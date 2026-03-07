<script setup lang="ts">
const authStore = useAuthStore()
const { getPricing, upgrade } = useBillingApi()
const { getCurrentPolicy } = usePlanAdminApi()
const toast = useToast()
const { track } = useAnalytics()

const plans = ref<any[]>([])
const loading = ref(false)
const upgrading = ref(false)
const policy = ref<any | null>(null)

const load = async () => {
  loading.value = true
  try {
    plans.value = await getPricing()
    if (authStore.isAuthenticated) {
      try {
        policy.value = await getCurrentPolicy()
      } catch {
        policy.value = null
      }
    } else {
      policy.value = null
    }
  } catch (error: any) {
    toast.add({ title: 'Failed to load pricing', description: error?.message || 'Try again', color: 'error' })
  } finally {
    loading.value = false
  }
}

const onUpgrade = async () => {
  if (!authStore.isAuthenticated) {
    await track('upgrade_nudge_viewed', { source: 'pricing', unauthenticated: true })
    await navigateTo('/login')
    return
  }
  upgrading.value = true
  try {
    await track('upgrade_checkout_started', { source: 'pricing' })
    const updated = await upgrade()
    authStore.setUser(updated)
    toast.add({ title: 'Upgraded', description: 'Your Pro plan is now active.' })
  } catch (error: any) {
    toast.add({ title: 'Checkout started', description: error?.message || 'Complete checkout in provider page.' })
  } finally {
    upgrading.value = false
  }
}

await load()
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header><h1 class="text-2xl font-semibold">Pricing</h1></template>
      <p class="text-sm text-muted">Choose the plan that matches your finance journey.</p>
      <div v-if="policy" class="mt-3 grid gap-2 text-sm md:grid-cols-3">
        <UCard>
          <p class="text-xs text-muted">AI daily quota</p>
          <p class="font-semibold">{{ policy.aiDailyLimit }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Report exports/month</p>
          <p class="font-semibold">{{ policy.monthlyReportExports }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Max household members</p>
          <p class="font-semibold">{{ policy.maxHouseholdMembers }}</p>
        </UCard>
      </div>
    </UCard>

    <AppLoadingState v-if="loading" />

    <div v-else class="grid gap-4 md:grid-cols-2">
      <UCard v-for="plan in plans" :key="plan.plan" :class="plan.plan === 'PRO' ? 'border-primary/40' : ''">
        <template #header>
          <div class="flex items-center justify-between">
            <h2 class="text-xl font-semibold">{{ plan.plan }}</h2>
            <UBadge :color="plan.plan === 'PRO' ? 'primary' : 'neutral'" variant="soft">{{ plan.plan === 'PRO' ? 'Popular' : 'Starter' }}</UBadge>
          </div>
        </template>

        <p class="text-3xl font-bold">
          {{ Number(plan.monthlyPrice).toFixed(2) }}
          <span class="text-sm font-medium text-muted">{{ plan.currency }}/month</span>
        </p>

        <ul class="mt-4 space-y-2 text-sm text-muted">
          <li v-for="item in plan.highlights" :key="item">- {{ item }}</li>
        </ul>

        <div class="mt-6">
          <UButton
            v-if="plan.plan === 'PRO'"
            :loading="upgrading"
            color="primary"
            class="w-full"
            @click="onUpgrade"
          >
            Upgrade to Pro
          </UButton>
          <UButton v-else color="neutral" variant="soft" class="w-full" to="/register">Get Started Free</UButton>
        </div>
      </UCard>
    </div>
  </div>
</template>
