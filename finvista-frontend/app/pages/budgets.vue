<script setup lang="ts">
import type { Budget, BudgetPayload, BudgetStatus, BudgetRecommendation } from '~/types/budget'

definePageMeta({ middleware: ['auth'] })

const now = new Date()
const toast = useToast()
const { t } = useI18n()
const { listBudgets, getBudgetStatus, getBudgetRecommendations, checkAlerts, createBudget, deleteBudget } = useBudgetApi()

const budgets = ref<Budget[]>([])
const statuses = ref<BudgetStatus[]>([])
const recommendations = ref<BudgetRecommendation[]>([])
const month = ref(now.getMonth() + 1)
const year = ref(now.getFullYear())
const loading = ref(false)
const loadError = ref('')
const lastLoadedAt = ref<string | null>(null)

const form = reactive({
  category: '',
  amount: '',
  currency: 'BDT',
  alertThresholdPercent: 80
})

const load = async () => {
  loading.value = true
  loadError.value = ''
  try {
    const [b, s, r] = await Promise.all([
      listBudgets(month.value, year.value),
      getBudgetStatus(month.value, year.value),
      getBudgetRecommendations()
    ])
    budgets.value = b
    statuses.value = s
    recommendations.value = r
    lastLoadedAt.value = new Date().toISOString()
  } catch (error: any) {
    loadError.value = error?.message || 'Try again'
    toast.add({ title: t('text.failed_to_load_budgets'), description: loadError.value, color: 'error' })
  } finally {
    loading.value = false
  }
}

const submit = async () => {
  const payload: BudgetPayload = {
    category: form.category.trim(),
    month: month.value,
    year: year.value,
    amount: Number(form.amount || 0),
    currency: form.currency.trim().toUpperCase(),
    alertThresholdPercent: Number(form.alertThresholdPercent)
  }
  await createBudget(payload)
  form.category = ''
  form.amount = ''
  await load()
}

const runAlerts = async () => {
  await checkAlerts(month.value, year.value)
  toast.add({ title: t('text.alerts_checked_and_notifications_created_if_needed') })
}

const applyRecommendation = (item: BudgetRecommendation) => {
  form.category = item.category
  form.amount = Number(item.suggestedAmount || 0).toFixed(2)
  form.currency = item.currency || 'BDT'
}

await load()
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header>
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h1 class="text-xl font-semibold">{{ t('text.budgets_alerts') }}</h1>
          <AppFreshnessBadge :at="lastLoadedAt" label="Synced" />
        </div>
      </template>
      <div class="grid gap-3 md:grid-cols-6">
        <UInput v-model="month" type="number" min="1" max="12" />
        <UInput v-model="year" type="number" min="1970" max="2200" />
        <UInput v-model="form.category" placeholder="Category" />
        <UInput v-model="form.amount" type="number" step="0.01" placeholder="Amount" />
        <UInput v-model="form.alertThresholdPercent" type="number" min="1" max="100" />
        <div class="flex gap-2">
          <UButton @click="submit">Save</UButton>
          <UButton color="neutral" variant="soft" @click="load">Refresh</UButton>
        </div>
      </div>
      <div class="mt-3">
        <UButton size="sm" color="warning" variant="soft" @click="runAlerts">{{ t('text.check_alerts_now') }}</UButton>
      </div>
      <div class="sticky bottom-0 mt-3 border-t border-default bg-default/90 py-2 backdrop-blur md:hidden">
        <UButton block @click="submit">{{ t('text.save_budget') }}</UButton>
      </div>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('text.smart_recommendations') }}</h2></template>
      <AppErrorState
        v-if="loadError && !loading"
        :title="t('text.could_not_load_budget_data')"
        :description="loadError"
        @retry="load"
      />
      <div v-else-if="loading" class="text-sm text-muted">{{ t('Loading recommendations...') }}</div>
      <div v-else-if="!recommendations.length" class="text-sm text-muted">{{ t('Not enough expense history yet. Add more transactions to get recommendations.') }}</div>
      <div v-else class="space-y-2">
        <div v-for="item in recommendations" :key="item.category" class="rounded-xl border border-default p-3">
          <div class="flex items-center justify-between gap-3">
            <div>
              <p class="font-medium">{{ item.category }}</p>
              <p class="text-sm text-muted">{{ item.currency }} {{ Number(item.suggestedAmount).toFixed(2) }}</p>
              <p class="text-xs text-muted">{{ item.rationale }}</p>
            </div>
            <UButton size="xs" color="neutral" variant="soft" @click="applyRecommendation(item)">{{ t('text.use') }}</UButton>
          </div>
        </div>
      </div>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('text.status') }}</h2></template>
      <div v-if="loading" class="text-sm text-muted">{{ t('Loading...') }}</div>
      <div v-else-if="!statuses.length" class="text-sm text-muted">{{ t('No budgets for selected month.') }}</div>
      <div v-else class="space-y-2">
        <div v-for="s in statuses" :key="s.budgetId" class="rounded-xl border border-default p-3">
          <p class="font-medium">{{ s.category }} - {{ Number(s.spentPercent).toFixed(1) }}%</p>
          <p class="text-sm text-muted">Budget {{ s.budgetAmount }} | Spent {{ s.spentAmount }} | Remaining {{ s.remainingAmount }}</p>
          <p v-if="s.thresholdReached" class="text-xs text-amber-500">Threshold reached</p>
          <div class="mt-2">
            <UButton size="xs" color="error" variant="soft" @click="deleteBudget(s.budgetId).then(load)">Delete budget</UButton>
          </div>
        </div>
      </div>
    </UCard>
  </div>
</template>
