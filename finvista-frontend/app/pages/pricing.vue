<script setup lang="ts">
const authStore = useAuthStore()
const { getPricing, upgrade } = useBillingApi()
const toast = useToast()

const plans = ref<any[]>([])
const loading = ref(false)
const upgrading = ref(false)

const load = async () => {
  loading.value = true
  try {
    plans.value = await getPricing()
  } catch (error: any) {
    toast.add({ title: 'Failed to load pricing', description: error?.message || 'Try again', color: 'error' })
  } finally {
    loading.value = false
  }
}

const onUpgrade = async () => {
  if (!authStore.isAuthenticated) {
    await navigateTo('/login')
    return
  }
  upgrading.value = true
  try {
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
