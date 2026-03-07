<script setup lang="ts">
import type { Category } from '~/types/category'
import type { DashboardSummary } from '~/types/dashboard'
import type { CashflowForecast, InsightAction, InsightAnomaly, InsightItem, InsightStatus } from '~/types/insight'
import type { Transaction, TransactionPayload, TransactionType } from '~/types/transaction'
import {
  ArcElement,
  CategoryScale,
  Chart as ChartJS,
  Legend,
  LineElement,
  LinearScale,
  PointElement,
  Tooltip
} from 'chart.js'
import { useAuthStore } from '~/stores/auth'
import { Line, Pie } from 'vue-chartjs'

definePageMeta({ middleware: ['auth'] })
ChartJS.register(ArcElement, Tooltip, Legend, CategoryScale, LinearScale, PointElement, LineElement)

const authStore = useAuthStore()
const { t } = useI18n()
const { currencyItems } = useCurrencies()
const toast = useToast()
const { upgrade } = useBillingApi()
const { getSummary } = useDashboardApi()
const { listCategories } = useCategoryApi()
const { createTransaction } = useTransactionApi()
const { getInsights, getInsightStatus, getActions, getForecast, getAnomalies } = useInsightApi()

const loading = ref(true)
const submitting = ref(false)
const insightsLoading = ref(false)
const upgrading = ref(false)
const insightsRequested = ref(false)
const insightStatus = ref<InsightStatus | null>(null)
const summary = ref<DashboardSummary | null>(null)
const categories = ref<Category[]>([])
const insights = ref<InsightItem[]>([])
const actions = ref<InsightAction[]>([])
const forecast = ref<CashflowForecast | null>(null)
const anomalies = ref<InsightAnomaly[]>([])
const quickAddOpen = ref(false)
const loadError = ref('')
const lastLoadedAt = ref<string | null>(null)
const showFirstVisitTips = ref(false)
const isPro = computed(() => authStore.user?.plan === 'PRO')

const form = reactive({
  type: 'EXPENSE' as TransactionType,
  amount: '',
  currency: 'BDT',
  category: '',
  description: '',
  notes: '',
  fromAccount: '',
  toAccount: '',
  transactionDate: new Date().toISOString().slice(0, 10)
})

const chartPalette = ['#0EA5E9', '#10B981', '#F59E0B', '#EF4444', '#8B5CF6', '#14B8A6', '#EC4899', '#64748B']

const formCategoryItems = computed(() =>
  categories.value
    .filter((item) => item.type === form.type)
    .map((item) => ({ label: item.name, value: item.name }))
)

watch(
  () => form.type,
  () => {
    const valid = formCategoryItems.value.some((item) => item.value === form.category)
    if (!valid) form.category = ''
  }
)

const monthlyIncome = computed(() => Number(summary.value?.monthIncome || 0))
const monthlyExpense = computed(() => Number(summary.value?.monthExpense || 0))
const monthlySavings = computed(() => monthlyIncome.value - monthlyExpense.value)

const categoryChartSlices = computed(() =>
  (summary.value?.categoryBreakdown || []).map((item, index) => ({
    category: item.category,
    amount: Number(item.amount),
    color: chartPalette[index % chartPalette.length]
  }))
)

const pieData = computed(() => ({
  labels: categoryChartSlices.value.map((item) => item.category),
  datasets: [
    {
      data: categoryChartSlices.value.map((item) => item.amount),
      backgroundColor: categoryChartSlices.value.map((item) => item.color),
      borderWidth: 0
    }
  ]
}))

const pieOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: { display: false }
  }
}

const trendData = computed(() => ({
  labels: (summary.value?.monthlyTrend || []).map((item) => item.label),
  datasets: [
    {
      label: 'Income',
      data: (summary.value?.monthlyTrend || []).map((item) => Number(item.income)),
      borderColor: '#10B981',
      backgroundColor: 'rgba(16, 185, 129, 0.15)',
      tension: 0.3,
      fill: false
    },
    {
      label: 'Expense',
      data: (summary.value?.monthlyTrend || []).map((item) => Number(item.expense)),
      borderColor: '#EF4444',
      backgroundColor: 'rgba(239, 68, 68, 0.15)',
      tension: 0.3,
      fill: false
    }
  ]
}))

const trendOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      labels: {
        color: '#94A3B8'
      }
    }
  },
  scales: {
    x: {
      ticks: { color: '#94A3B8' },
      grid: { color: 'rgba(148, 163, 184, 0.15)' }
    },
    y: {
      ticks: { color: '#94A3B8' },
      grid: { color: 'rgba(148, 163, 184, 0.15)' }
    }
  }
}

const formatMoney = (value: string | number) => {
  const amount = Number(value || 0)
  const currency = authStore.user?.defaultCurrency || 'BDT'
  return `${currency} ${amount.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
}

const formatAmount = (tx: Transaction) =>
  `${tx.currency} ${Number(tx.amount).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`

const resetForm = () => {
  form.type = 'EXPENSE'
  form.amount = ''
  form.currency = authStore.user?.defaultCurrency || 'BDT'
  form.category = ''
  form.description = ''
  form.notes = ''
  form.fromAccount = ''
  form.toAccount = ''
  form.transactionDate = new Date().toISOString().slice(0, 10)
}

const toPayload = (): TransactionPayload => ({
  type: form.type,
  amount: Number(form.amount),
  currency: form.currency.trim().toUpperCase(),
  category: form.category.trim(),
  description: form.description.trim(),
  notes: form.notes.trim(),
  fromAccount: form.fromAccount.trim(),
  toAccount: form.toAccount.trim(),
  transactionDate: form.transactionDate
})

const loadDashboard = async () => {
  loading.value = true
  loadError.value = ''
  try {
    const [profile, dashboard, categoryItems] = await Promise.all([
      authStore.fetchMe(),
      getSummary(12),
      listCategories()
    ])
    void profile
    summary.value = dashboard
    categories.value = categoryItems
    if (!form.currency) {
      form.currency = authStore.user?.defaultCurrency || 'BDT'
    }
    lastLoadedAt.value = new Date().toISOString()
  } catch (error: any) {
    loadError.value = error?.message || 'Try again'
    toast.add({ title: t('text.failed_to_load_dashboard'), description: loadError.value, color: 'error' })
  } finally {
    loading.value = false
  }
}

const loadInsights = async () => {
  if (!isPro.value) {
    toast.add({ title: t('text.pro_required'), description: t('Upgrade to Pro to use AI insights.'), color: 'warning' })
    return
  }
  insightsRequested.value = true
  insightsLoading.value = true
  try {
    const [insightItems, actionItems, forecastItem, anomalyItems] = await Promise.all([
      getInsights(60),
      getActions(),
      getForecast(30),
      getAnomalies()
    ])
    insights.value = insightItems
    actions.value = actionItems
    forecast.value = forecastItem
    anomalies.value = anomalyItems
  } catch (error: any) {
    insights.value = []
    actions.value = []
    forecast.value = null
    anomalies.value = []
    toast.add({
      title: t('text.failed_to_load_ai_insights'),
      description: error?.message || t('text.configure_provider_and_try_again'),
      color: 'warning'
    })
  } finally {
    insightsLoading.value = false
  }
}

const onUpgrade = async () => {
  upgrading.value = true
  try {
    const updated = await upgrade()
    authStore.setUser(updated)
    toast.add({ title: t('text.plan_upgraded'), description: t('AI insights are now unlocked.') })
  } catch (error: any) {
    toast.add({ title: t('text.upgrade_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    upgrading.value = false
  }
}

const loadInsightStatus = async () => {
  try {
    insightStatus.value = await getInsightStatus()
  } catch {
    insightStatus.value = null
  }
}

const submitQuickAdd = async () => {
  if (!form.category.trim() || !form.amount || Number(form.amount) <= 0 || !form.transactionDate) {
    toast.add({ title: t('text.invalid_transaction'), description: t('Category, amount, and date are required.'), color: 'error' })
    return
  }
  if (form.type === 'TRANSFER') {
    if (!form.fromAccount.trim() || !form.toAccount.trim()) {
      toast.add({ title: t('text.transfer_account_required'), description: t('Fill both from and to account.'), color: 'error' })
      return
    }
    if (form.fromAccount.trim().toLowerCase() === form.toAccount.trim().toLowerCase()) {
      toast.add({ title: t('text.invalid_transfer_accounts'), description: t('From and to account must be different.'), color: 'error' })
      return
    }
  }
  submitting.value = true
  try {
    await createTransaction(toPayload())
    toast.add({ title: t('text.transaction_added') })
    quickAddOpen.value = false
    resetForm()
    await loadDashboard()
  } catch (error: any) {
    toast.add({ title: t('text.save_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    submitting.value = false
  }
}

await Promise.all([loadDashboard(), loadInsightStatus()])

onMounted(() => {
  if (!import.meta.client) return
  const seen = localStorage.getItem('finvista_dashboard_tips_seen')
  showFirstVisitTips.value = !seen
})

const dismissTips = () => {
  showFirstVisitTips.value = false
  if (import.meta.client) {
    localStorage.setItem('finvista_dashboard_tips_seen', '1')
  }
}
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header>
        <div class="flex items-center justify-between">
          <div>
            <h1 class="text-xl font-semibold">{{ t('text.dashboard') }}</h1>
            <p class="text-sm text-muted">{{ t('text.welcome_back') }} {{ authStore.user?.fullName }}</p>
          </div>
          <div class="flex items-center gap-2">
            <AppFreshnessBadge :at="lastLoadedAt" label="Updated" />
            <UButton color="neutral" variant="soft" @click="loadDashboard">{{ t('text.refresh') }}</UButton>
          </div>
        </div>
      </template>

      <UAlert
        v-if="showFirstVisitTips"
        class="mb-4"
        color="info"
        variant="soft"
        :title="t('text.quick_tips')"
        :description="t('Use + to add transactions fast, click Load Insights only when needed, and use Reports for monthly review.')"
      >
        <template #actions>
          <UButton size="xs" color="neutral" variant="soft" @click="dismissTips">{{ t('text.got_it') }}</UButton>
        </template>
      </UAlert>

      <AppErrorState
        v-if="loadError && !loading"
        :title="t('text.could_not_load_dashboard')"
        :description="loadError"
        @retry="loadDashboard"
      />

      <div v-else-if="loading" class="grid gap-3 md:grid-cols-4">
        <USkeleton class="h-20 w-full" />
        <USkeleton class="h-20 w-full" />
        <USkeleton class="h-20 w-full" />
        <USkeleton class="h-20 w-full" />
      </div>

      <div v-else class="grid gap-3 md:grid-cols-4">
        <UCard>
          <p class="text-xs text-muted">{{ t('text.current_balance') }}</p>
          <p class="mt-1 text-lg font-semibold">{{ formatMoney(summary?.currentBalance || 0) }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">{{ t('text.this_month_income') }}</p>
          <p class="mt-1 text-lg font-semibold text-emerald-600">{{ formatMoney(monthlyIncome) }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">{{ t('text.this_month_expense') }}</p>
          <p class="mt-1 text-lg font-semibold text-rose-600">{{ formatMoney(monthlyExpense) }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">{{ t('text.savings_rate') }}</p>
          <p class="mt-1 text-lg font-semibold">{{ Number(summary?.savingsRate || 0).toFixed(2) }}%</p>
          <p class="text-xs text-muted">{{ t('text.saved') }} {{ formatMoney(monthlySavings) }}</p>
        </UCard>
      </div>
    </UCard>

    <div class="grid gap-6 lg:grid-cols-2">
      <UCard>
        <template #header>
          <h2 class="text-lg font-semibold">Category Breakdown (This Month)</h2>
        </template>

        <div class="flex flex-col gap-4 md:flex-row md:items-center">
          <div class="h-56 w-full md:w-1/2">
            <ClientOnly>
              <Pie v-if="categoryChartSlices.length" :data="pieData" :options="pieOptions" />
              <template #fallback>
                <USkeleton class="h-full w-full" />
              </template>
            </ClientOnly>
          </div>
          <div class="flex-1 space-y-2">
            <div v-if="!categoryChartSlices.length" class="text-sm text-muted">No expense data for this month.</div>
            <div v-for="slice in categoryChartSlices" :key="slice.category" class="flex items-center justify-between gap-3 text-sm">
              <div class="flex items-center gap-2">
                <span class="h-3 w-3 rounded-full" :style="{ backgroundColor: slice.color }" />
                <span>{{ slice.category }}</span>
              </div>
              <span class="font-medium">{{ formatMoney(slice.amount) }}</span>
            </div>
          </div>
        </div>
      </UCard>

      <UCard>
        <template #header>
          <h2 class="text-lg font-semibold">Income vs Expense (12 Months)</h2>
        </template>

        <div v-if="!(summary?.monthlyTrend?.length)" class="text-sm text-muted">No trend data yet.</div>
        <div v-else class="h-64">
          <ClientOnly>
            <Line :data="trendData" :options="trendOptions" />
            <template #fallback>
              <USkeleton class="h-full w-full" />
            </template>
          </ClientOnly>
        </div>
      </UCard>
    </div>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between">
          <div class="space-y-1">
          <h2 class="text-lg font-semibold">{{ t('text.ai_insights') }}</h2>
            <p v-if="insightStatus" class="text-xs text-muted">
              Provider: {{ insightStatus.activeProvider }} | Plan: {{ insightStatus.plan }} |
              <span :class="insightStatus.healthy ? 'text-emerald-500' : 'text-rose-500'">
                {{ insightStatus.healthy ? 'Healthy' : 'Issue detected' }}
              </span>
            </p>
            <p v-if="insightStatus" class="text-xs text-muted">
              Quota: {{ insightStatus.maxRequestsPerWindow }}/{{ insightStatus.windowSeconds }}s, daily {{ insightStatus.dailyLimit }}
            </p>
          </div>
          <UButton size="sm" color="neutral" variant="soft" :loading="insightsLoading" @click="loadInsights">
            {{ insightsRequested ? t('text.refresh_insights') : t('text.load_insights') }}
          </UButton>
        </div>
      </template>

      <UAlert
        v-if="!isPro"
        color="warning"
        variant="soft"
        :title="t('text.ai_insights_are_a_pro_feature')"
        :description="t('Upgrade your plan to unlock AI coaching insights.')"
        class="mb-3"
      >
        <template #actions>
          <UButton size="xs" color="warning" variant="solid" :loading="upgrading" @click="onUpgrade">{{ t('text.upgrade') }}</UButton>
        </template>
      </UAlert>

      <UAlert
        v-else-if="insightStatus && insightStatus.dailyLimit <= 5"
        color="warning"
        variant="soft"
        title="Usage limit approaching"
        description="You are on a lower AI quota. Upgrade plan policy for more frequent coaching refresh."
        class="mb-3"
      />

      <div v-if="insightsLoading" class="grid gap-3 md:grid-cols-2">
        <USkeleton class="h-28 w-full" />
        <USkeleton class="h-28 w-full" />
      </div>

      <div v-else-if="!insightsRequested" class="text-sm text-muted">
        {{ t('AI insights are off by default to reduce cost. Click "Load Insights" when you need them.') }}
      </div>

      <div v-else-if="!insights.length" class="text-sm text-muted">
        Insights unavailable right now. Configure AI provider or refresh later.
      </div>

      <div v-else class="grid gap-3 md:grid-cols-2">
        <UCard v-for="item in insights" :key="`${item.title}-${item.emoji}`">
          <div class="space-y-2">
            <p class="text-base font-semibold">{{ item.emoji }} {{ item.title }}</p>
            <p class="text-sm">{{ item.textEn }}</p>
            <p class="text-sm text-muted">{{ item.textBn }}</p>
          </div>
        </UCard>
      </div>

      <div v-if="insightsRequested && actions.length" class="mt-4 grid gap-3 md:grid-cols-2">
        <UCard v-for="action in actions" :key="`${action.title}-${action.route}`" class="border-primary/20">
          <p class="text-sm font-semibold">{{ action.title }}</p>
          <p class="mt-1 text-sm">{{ action.textEn }}</p>
          <p class="text-xs text-muted">{{ action.textBn }}</p>
          <div class="mt-2 flex items-center justify-between">
            <UBadge :color="action.priority === 'high' ? 'error' : action.priority === 'medium' ? 'warning' : 'success'" variant="soft">
              {{ action.priority }}
            </UBadge>
            <UButton size="xs" color="neutral" variant="soft" :to="action.route">Take action</UButton>
          </div>
        </UCard>
      </div>

      <div v-if="insightsRequested && forecast" class="mt-4 grid gap-3 md:grid-cols-4">
        <UCard>
          <p class="text-xs text-muted">Forecast horizon</p>
          <p class="text-base font-semibold">{{ forecast.daysProjected }} days</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Projected balance</p>
          <p class="text-base font-semibold">{{ formatMoney(forecast.projectedBalance) }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Projected income</p>
          <p class="text-base font-semibold text-emerald-600">{{ formatMoney(forecast.projectedIncome) }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Projected expense</p>
          <p class="text-base font-semibold text-rose-600">{{ formatMoney(forecast.projectedExpense) }}</p>
        </UCard>
      </div>

      <UCard v-if="insightsRequested && anomalies.length" class="mt-4">
        <template #header><h3 class="text-sm font-semibold">Potential spending anomalies</h3></template>
        <div class="space-y-2">
          <div v-for="item in anomalies" :key="item.transactionId" class="flex items-center justify-between gap-3 rounded-lg border border-default p-2 text-sm">
            <div>
              <p class="font-medium">{{ item.category }} · {{ item.transactionDate }}</p>
              <p class="text-xs text-muted">{{ item.reasonEn }}</p>
            </div>
            <div class="text-right">
              <p class="font-semibold">{{ formatMoney(item.amount) }}</p>
              <UBadge :color="item.severity === 'high' ? 'error' : 'warning'" variant="soft">{{ item.severity }}</UBadge>
            </div>
          </div>
        </div>
      </UCard>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between">
          <h2 class="text-lg font-semibold">{{ t('text.recent_transactions') }}</h2>
          <UButton size="sm" variant="soft" to="/transactions">{{ t('text.view_all') }}</UButton>
        </div>
      </template>

      <div v-if="loading" class="space-y-2">
        <USkeleton class="h-14 w-full" />
        <USkeleton class="h-14 w-full" />
      </div>

      <div v-else-if="!summary?.recentTransactions?.length" class="py-8 text-sm text-muted">
        {{ t('No recent transactions yet.') }}
      </div>

      <div v-else class="space-y-3">
        <div
          v-for="tx in summary?.recentTransactions"
          :key="tx.id"
          class="rounded-xl border border-default p-3"
        >
          <div class="flex flex-wrap items-start justify-between gap-3">
            <div>
              <div class="flex items-center gap-2">
                <UBadge :color="tx.type === 'INCOME' ? 'success' : tx.type === 'EXPENSE' ? 'error' : 'info'" variant="soft">
                  {{ tx.type }}
                </UBadge>
                <span class="text-sm text-muted">{{ tx.category }}</span>
              </div>
              <p class="mt-1 font-semibold">{{ formatAmount(tx) }}</p>
              <p v-if="tx.description" class="text-sm text-muted">{{ tx.description }}</p>
              <p v-if="tx.type === 'TRANSFER' && (tx.fromAccount || tx.toAccount)" class="text-sm text-muted">
                {{ tx.fromAccount || '-' }} -> {{ tx.toAccount || '-' }}
              </p>
            </div>
            <span class="text-xs text-muted">{{ tx.transactionDate }}</span>
          </div>
        </div>
      </div>
    </UCard>

    <button
      class="fixed bottom-6 right-6 flex h-14 w-14 items-center justify-center rounded-full bg-primary text-2xl text-inverted shadow-lg"
      type="button"
      @click="quickAddOpen = true"
    >
      +
    </button>

    <UModal v-model:open="quickAddOpen" :title="t('text.quick_add_transaction')">
      <template #body>
        <form class="grid gap-3 md:grid-cols-2" @submit.prevent="submitQuickAdd">
          <USelect v-model="form.type" :items="[{ label: 'Expense', value: 'EXPENSE' }, { label: 'Income', value: 'INCOME' }, { label: 'Transfer', value: 'TRANSFER' }]" />
          <UInput v-model="form.amount" type="number" min="0.01" step="0.01" placeholder="Amount" required />
          <USelect v-model="form.currency" :items="currencyItems" />
          <USelect v-model="form.category" :items="formCategoryItems" placeholder="Category" required />
          <template v-if="form.type === 'TRANSFER'">
            <UInput v-model="form.fromAccount" placeholder="From account" />
            <UInput v-model="form.toAccount" placeholder="To account" />
          </template>
          <UInput v-model="form.transactionDate" type="date" required />
          <UInput v-model="form.description" placeholder="Description (optional)" />
          <UTextarea v-model="form.notes" class="md:col-span-2" placeholder="Notes (optional)" :rows="3" />
          <div class="md:col-span-2 flex justify-end gap-2">
            <UButton type="button" color="neutral" variant="soft" @click="quickAddOpen = false">{{ t('text.cancel') }}</UButton>
            <UButton type="submit" :loading="submitting">{{ t('text.save') }}</UButton>
          </div>
        </form>
      </template>
    </UModal>
  </div>
</template>
