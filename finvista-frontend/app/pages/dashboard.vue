<script setup lang="ts">
import type { Category } from '~/types/category'
import type { DashboardSummary } from '~/types/dashboard'
import type { InsightItem } from '~/types/insight'
import type { Transaction, TransactionPayload, TransactionType } from '~/types/transaction'
import { useAuthStore } from '~/stores/auth'

definePageMeta({ middleware: ['auth'] })

const authStore = useAuthStore()
const toast = useToast()
const { getSummary } = useDashboardApi()
const { listCategories } = useCategoryApi()
const { createTransaction } = useTransactionApi()
const { getInsights } = useInsightApi()

const loading = ref(true)
const submitting = ref(false)
const insightsLoading = ref(false)
const insightsRequested = ref(false)
const summary = ref<DashboardSummary | null>(null)
const categories = ref<Category[]>([])
const insights = ref<InsightItem[]>([])
const quickAddOpen = ref(false)

const form = reactive({
  type: 'EXPENSE' as TransactionType,
  amount: '',
  currency: 'BDT',
  category: '',
  description: '',
  notes: '',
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

const categoryChartSlices = computed(() => {
  const items = summary.value?.categoryBreakdown || []
  const total = items.reduce((acc, item) => acc + Number(item.amount), 0)
  if (!items.length || total <= 0) return []

  let start = 0
  return items.map((item, index) => {
    const amount = Number(item.amount)
    const pct = (amount / total) * 100
    const end = start + pct
    const color = chartPalette[index % chartPalette.length]
    const slice = {
      ...item,
      amount,
      pct,
      color,
      start,
      end
    }
    start = end
    return slice
  })
})

const pieBackground = computed(() => {
  if (!categoryChartSlices.value.length) {
    return 'conic-gradient(#E2E8F0 0 100%)'
  }
  const stops = categoryChartSlices.value.map((slice) => `${slice.color} ${slice.start}% ${slice.end}%`)
  return `conic-gradient(${stops.join(', ')})`
})

const trendSeries = computed(() => {
  const points = summary.value?.monthlyTrend || []
  if (!points.length) return { income: '', expense: '' }

  const maxY = Math.max(
    ...points.map((item) => Math.max(Number(item.income), Number(item.expense))),
    1
  )
  const width = 100
  const height = 40
  const stepX = points.length === 1 ? width : width / (points.length - 1)

  const mapPoint = (value: number, index: number) => {
    const x = index * stepX
    const y = height - (value / maxY) * height
    return `${x},${y}`
  }

  return {
    income: points.map((item, index) => mapPoint(Number(item.income), index)).join(' '),
    expense: points.map((item, index) => mapPoint(Number(item.expense), index)).join(' ')
  }
})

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
  form.transactionDate = new Date().toISOString().slice(0, 10)
}

const toPayload = (): TransactionPayload => ({
  type: form.type,
  amount: Number(form.amount),
  currency: form.currency.trim().toUpperCase(),
  category: form.category.trim(),
  description: form.description.trim(),
  notes: form.notes.trim(),
  transactionDate: form.transactionDate
})

const loadDashboard = async () => {
  loading.value = true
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
  } catch (error: any) {
    toast.add({ title: 'Failed to load dashboard', description: error?.message || 'Try again', color: 'error' })
  } finally {
    loading.value = false
  }
}

const loadInsights = async () => {
  insightsRequested.value = true
  insightsLoading.value = true
  try {
    insights.value = await getInsights(60)
  } catch (error: any) {
    insights.value = []
    toast.add({
      title: 'Failed to load AI insights',
      description: error?.message || 'Configure provider and try again',
      color: 'warning'
    })
  } finally {
    insightsLoading.value = false
  }
}

const submitQuickAdd = async () => {
  if (!form.category.trim() || !form.amount || Number(form.amount) <= 0 || !form.transactionDate) {
    toast.add({ title: 'Invalid transaction', description: 'Category, amount, and date are required.', color: 'error' })
    return
  }
  submitting.value = true
  try {
    await createTransaction(toPayload())
    toast.add({ title: 'Transaction added' })
    quickAddOpen.value = false
    resetForm()
    await loadDashboard()
  } catch (error: any) {
    toast.add({ title: 'Save failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    submitting.value = false
  }
}

await loadDashboard()
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header>
        <div class="flex items-center justify-between">
          <div>
            <h1 class="text-xl font-semibold">Dashboard</h1>
            <p class="text-sm text-muted">Welcome back, {{ authStore.user?.fullName }}</p>
          </div>
          <UButton color="neutral" variant="soft" @click="loadDashboard">Refresh</UButton>
        </div>
      </template>

      <div v-if="loading" class="grid gap-3 md:grid-cols-4">
        <USkeleton class="h-20 w-full" />
        <USkeleton class="h-20 w-full" />
        <USkeleton class="h-20 w-full" />
        <USkeleton class="h-20 w-full" />
      </div>

      <div v-else class="grid gap-3 md:grid-cols-4">
        <UCard>
          <p class="text-xs text-muted">Current Balance</p>
          <p class="mt-1 text-lg font-semibold">{{ formatMoney(summary?.currentBalance || 0) }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">This Month Income</p>
          <p class="mt-1 text-lg font-semibold text-emerald-600">{{ formatMoney(monthlyIncome) }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">This Month Expense</p>
          <p class="mt-1 text-lg font-semibold text-rose-600">{{ formatMoney(monthlyExpense) }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Savings Rate</p>
          <p class="mt-1 text-lg font-semibold">{{ Number(summary?.savingsRate || 0).toFixed(2) }}%</p>
          <p class="text-xs text-muted">Saved: {{ formatMoney(monthlySavings) }}</p>
        </UCard>
      </div>
    </UCard>

    <div class="grid gap-6 lg:grid-cols-2">
      <UCard>
        <template #header>
          <h2 class="text-lg font-semibold">Category Breakdown (This Month)</h2>
        </template>

        <div class="flex flex-col gap-4 md:flex-row md:items-center">
          <div class="mx-auto h-44 w-44 rounded-full border border-default" :style="{ background: pieBackground }" />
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
        <div v-else class="space-y-3">
          <svg viewBox="0 0 100 40" class="h-52 w-full rounded-lg border border-default bg-slate-50 p-2 dark:bg-slate-900">
            <polyline :points="trendSeries.income" fill="none" stroke="#10B981" stroke-width="1.5" />
            <polyline :points="trendSeries.expense" fill="none" stroke="#EF4444" stroke-width="1.5" />
          </svg>
          <div class="flex flex-wrap items-center gap-4 text-sm">
            <div class="flex items-center gap-2"><span class="h-2 w-2 rounded-full bg-emerald-500" />Income</div>
            <div class="flex items-center gap-2"><span class="h-2 w-2 rounded-full bg-rose-500" />Expense</div>
          </div>
          <div class="grid grid-cols-3 gap-2 text-xs text-muted md:grid-cols-4">
            <span v-for="item in summary?.monthlyTrend" :key="item.label">{{ item.label }}</span>
          </div>
        </div>
      </UCard>
    </div>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between">
          <h2 class="text-lg font-semibold">AI Insights</h2>
          <UButton size="sm" color="neutral" variant="soft" :loading="insightsLoading" @click="loadInsights">
            {{ insightsRequested ? 'Refresh Insights' : 'Load Insights' }}
          </UButton>
        </div>
      </template>

      <div v-if="insightsLoading" class="grid gap-3 md:grid-cols-2">
        <USkeleton class="h-28 w-full" />
        <USkeleton class="h-28 w-full" />
      </div>

      <div v-else-if="!insightsRequested" class="text-sm text-muted">
        AI insights are off by default to reduce cost. Click "Load Insights" when you need them.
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
    </UCard>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between">
          <h2 class="text-lg font-semibold">Recent Transactions</h2>
          <UButton size="sm" variant="soft" to="/transactions">View all</UButton>
        </div>
      </template>

      <div v-if="loading" class="space-y-2">
        <USkeleton class="h-14 w-full" />
        <USkeleton class="h-14 w-full" />
      </div>

      <div v-else-if="!summary?.recentTransactions?.length" class="py-8 text-sm text-muted">
        No recent transactions yet.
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

    <div v-if="quickAddOpen" class="fixed inset-0 z-50 flex items-end justify-center bg-black/40 p-4 md:items-center">
      <div class="w-full max-w-lg rounded-2xl border border-default bg-default p-4 shadow-2xl">
        <div class="mb-4 flex items-center justify-between">
          <h3 class="text-lg font-semibold">Quick Add Transaction</h3>
          <UButton color="neutral" variant="ghost" @click="quickAddOpen = false">Close</UButton>
        </div>
        <form class="grid gap-3 md:grid-cols-2" @submit.prevent="submitQuickAdd">
          <USelect v-model="form.type" :items="[{ label: 'Expense', value: 'EXPENSE' }, { label: 'Income', value: 'INCOME' }, { label: 'Transfer', value: 'TRANSFER' }]" />
          <UInput v-model="form.amount" type="number" min="0.01" step="0.01" placeholder="Amount" required />
          <UInput v-model="form.currency" maxlength="3" placeholder="Currency" required />
          <USelect v-model="form.category" :items="formCategoryItems" placeholder="Category" required />
          <UInput v-model="form.transactionDate" type="date" required />
          <UInput v-model="form.description" placeholder="Description (optional)" />
          <UTextarea v-model="form.notes" class="md:col-span-2" placeholder="Notes (optional)" :rows="3" />
          <div class="md:col-span-2 flex justify-end gap-2">
            <UButton type="button" color="neutral" variant="soft" @click="quickAddOpen = false">Cancel</UButton>
            <UButton type="submit" :loading="submitting">Save</UButton>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
