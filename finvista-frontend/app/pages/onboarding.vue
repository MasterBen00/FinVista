<script setup lang="ts">
import type { OnboardingBudgetItem } from '~/types/onboarding'

definePageMeta({ middleware: ['auth'] })

const authStore = useAuthStore()
const toast = useToast()
const { t } = useI18n()
const route = useRoute()
const { getStatus, complete, seedSampleData } = useOnboardingApi()
const { track } = useAnalytics()

const loading = ref(true)
const submitting = ref(false)
const status = ref<any>(null)
const isRerun = computed(() => authStore.user?.onboardingCompleted || route.query.rerun === '1')
const currentStep = ref(1)
const totalSteps = 3

const currencyItems = [
  { label: 'Bangladeshi Taka (BDT)', value: 'BDT' },
  { label: 'US Dollar (USD)', value: 'USD' },
  { label: 'Euro (EUR)', value: 'EUR' },
  { label: 'Indian Rupee (INR)', value: 'INR' }
]

const languageItems = [
  { label: 'English', value: 'en' },
  { label: 'Bangla', value: 'bn' }
]

const form = reactive({
  fullName: '',
  defaultCurrency: 'BDT',
  language: 'en' as 'en' | 'bn',
  seedSampleData: false
})

const budgets = ref<OnboardingBudgetItem[]>([
  { category: 'Food', type: 'EXPENSE', amount: 8000, alertThresholdPercent: 80 },
  { category: 'Transport', type: 'EXPENSE', amount: 2500, alertThresholdPercent: 80 },
  { category: 'Entertainment', type: 'EXPENSE', amount: 3000, alertThresholdPercent: 85 }
])

const addBudget = () => {
  budgets.value.push({ category: '', type: 'EXPENSE', amount: 0, alertThresholdPercent: 80 })
}

const removeBudget = (index: number) => {
  budgets.value.splice(index, 1)
}

const load = async () => {
  loading.value = true
  try {
    await authStore.fetchMe()
    status.value = await getStatus()
    form.fullName = authStore.user?.fullName || ''
    form.defaultCurrency = authStore.user?.defaultCurrency || 'BDT'
    form.language = (authStore.user?.language || 'en') as 'en' | 'bn'
  } catch (error: any) {
    toast.add({ title: t('text.failed_to_load_onboarding'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    loading.value = false
  }
}

const useSampleDataOnly = async () => {
  submitting.value = true
  try {
    await track('onboarding_sample_started', { rerun: isRerun.value })
    await seedSampleData()
    await track('onboarding_sample_completed', { rerun: isRerun.value })
    await authStore.fetchMe()
    toast.add({ title: t('text.sample_data_ready'), description: t('You can now explore FinVista with demo records.') })
    await navigateTo('/dashboard')
  } catch (error: any) {
    toast.add({ title: t('text.sample_data_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    submitting.value = false
  }
}

const finish = async () => {
  const validBudgets = budgets.value.filter(item => item.category.trim() && item.amount > 0)
  submitting.value = true
  try {
    await complete({
      fullName: form.fullName.trim(),
      defaultCurrency: form.defaultCurrency,
      language: form.language,
      seedSampleData: form.seedSampleData,
      budgets: validBudgets
    })
    await track('onboarding_completed', {
      rerun: isRerun.value,
      withSampleData: form.seedSampleData,
      budgetCount: validBudgets.length
    })
    await authStore.fetchMe()
    toast.add({ title: t('text.setup_complete'), description: t('Your workspace is ready.') })
    await navigateTo('/dashboard')
  } catch (error: any) {
    toast.add({ title: t('text.onboarding_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    submitting.value = false
  }
}

const nextStep = () => {
  currentStep.value = Math.min(totalSteps, currentStep.value + 1)
}

const prevStep = () => {
  currentStep.value = Math.max(1, currentStep.value - 1)
}

await load()
</script>

<template>
  <div class="mx-auto max-w-4xl space-y-6">
    <UCard class="border-0 bg-gradient-to-br from-cyan-500/15 via-sky-500/10 to-emerald-500/10">
      <template #header>
        <h1 class="text-2xl font-semibold">Welcome to FinVista</h1>
      </template>
      <p class="text-sm text-muted">Set your preferences, starter budgets, and optionally load sample data in one flow.</p>
      <UBadge v-if="isRerun" color="neutral" variant="soft" class="mt-2">Re-running onboarding setup</UBadge>
      <div class="mt-4">
        <UProgress :model-value="(currentStep / totalSteps) * 100" />
        <p class="mt-2 text-xs text-muted">Step {{ currentStep }} of {{ totalSteps }}</p>
      </div>
    </UCard>

    <UCard v-if="loading">
      <AppLoadingState />
    </UCard>

    <template v-else>
      <UCard v-show="currentStep === 1">
        <template #header><h2 class="text-lg font-semibold">1. Profile & locale</h2></template>
        <div class="grid gap-3 md:grid-cols-3">
          <UInput v-model="form.fullName" placeholder="Full name" />
          <USelect v-model="form.defaultCurrency" :items="currencyItems" />
          <USelect v-model="form.language" :items="languageItems" />
        </div>
        <div class="mt-4 flex justify-end">
          <UButton @click="nextStep">Next</UButton>
        </div>
      </UCard>

      <UCard v-show="currentStep === 2">
        <template #header><h2 class="text-lg font-semibold">2. Guided starter budgets</h2></template>
        <div class="space-y-3">
          <div v-for="(item, idx) in budgets" :key="idx" class="grid gap-2 rounded-lg border border-default p-3 md:grid-cols-5">
            <UInput v-model="item.category" placeholder="Category (Food, Rent...)" />
            <USelect v-model="item.type" :items="[{ label: 'Expense', value: 'EXPENSE' }]" />
            <UInput v-model.number="item.amount" type="number" min="0" placeholder="Budget amount" />
            <UInput v-model.number="item.alertThresholdPercent" type="number" min="1" max="100" placeholder="Alert %" />
            <UButton color="error" variant="soft" @click="removeBudget(idx)">Remove</UButton>
          </div>
          <UButton color="neutral" variant="soft" @click="addBudget">Add budget row</UButton>
        </div>
        <div class="mt-4 flex justify-between">
          <UButton color="neutral" variant="soft" @click="prevStep">Back</UButton>
          <UButton @click="nextStep">Next</UButton>
        </div>
      </UCard>

      <UCard v-show="currentStep === 3">
        <template #header><h2 class="text-lg font-semibold">3. Data mode</h2></template>
        <div class="space-y-3">
          <USwitch v-model="form.seedSampleData" label="Also seed sample transactions while finishing setup" />
          <p class="text-sm text-muted">
            Sample mode helps first-time users explore reports, insights, and dashboards instantly.
          </p>
          <div class="flex flex-wrap gap-2">
            <UButton color="neutral" variant="soft" :loading="submitting" @click="prevStep">Back</UButton>
            <UButton :loading="submitting" @click="finish">Finish setup</UButton>
            <UButton color="neutral" variant="soft" :loading="submitting" @click="useSampleDataOnly">
              Quick start with sample data
            </UButton>
            <UButton
              v-if="isRerun"
              color="neutral"
              variant="ghost"
              :loading="submitting"
              @click="navigateTo('/dashboard')"
            >
              Skip
            </UButton>
          </div>
        </div>
      </UCard>

      <UCard v-if="status" class="bg-muted/30">
        <p class="text-sm font-medium">Current account state</p>
        <p class="mt-1 text-sm text-muted">
          Transactions: {{ status.hasTransactions ? 'Yes' : 'No' }} |
          Budgets: {{ status.hasBudgets ? 'Yes' : 'No' }} |
          Custom categories: {{ status.hasCustomCategories ? 'Yes' : 'No' }}
        </p>
        <p class="mt-1 text-xs text-muted">You can rerun onboarding anytime from Profile.</p>
      </UCard>
    </template>
  </div>
</template>
