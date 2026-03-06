<script setup lang="ts">
import type { ReportSummary } from '~/types/report'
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
import { Line, Pie } from 'vue-chartjs'

definePageMeta({ middleware: ['auth'] })
ChartJS.register(ArcElement, Tooltip, Legend, CategoryScale, LinearScale, PointElement, LineElement)

const toast = useToast()
const { getSummary, exportCsv, exportPdf } = useReportApi()
const authStore = useAuthStore()
const { upgrade } = useBillingApi()

const loading = ref(false)
const exportingCsv = ref(false)
const exportingPdf = ref(false)
const summary = ref<ReportSummary | null>(null)
const upgrading = ref(false)
const isPro = computed(() => authStore.user?.plan === 'PRO')
const modeItems = computed(() =>
  isPro.value
    ? [{ label: 'Monthly report', value: 'month' }, { label: 'Custom range', value: 'custom' }]
    : [{ label: 'Monthly report', value: 'month' }]
)

const chartPalette = ['#10B981', '#EF4444', '#0EA5E9', '#F59E0B', '#8B5CF6', '#14B8A6', '#EC4899']

const now = new Date()
const filters = reactive({
  mode: 'month' as 'month' | 'custom',
  month: now.getMonth() + 1,
  year: now.getFullYear(),
  fromDate: new Date(now.getFullYear(), now.getMonth(), 1).toISOString().slice(0, 10),
  toDate: new Date(now.getFullYear(), now.getMonth() + 1, 0).toISOString().slice(0, 10)
})

const buildQuery = () => {
  if (filters.mode === 'month') {
    return { month: filters.month, year: filters.year }
  }
  return { fromDate: filters.fromDate, toDate: filters.toDate }
}

const formatMoney = (value: string | number) => {
  const amount = Number(value || 0)
  const currency = summary.value?.summaryCurrency || authStore.user?.defaultCurrency || 'BDT'
  return `${currency} ${amount.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
}

const categoryPieData = computed(() => ({
  labels: (summary.value?.totalsByCategory || []).slice(0, 8).map((item) => item.category),
  datasets: [
    {
      data: (summary.value?.totalsByCategory || []).slice(0, 8).map((item) => Number(item.amount)),
      backgroundColor: chartPalette,
      borderWidth: 0
    }
  ]
}))

const typeLineData = computed(() => {
  const income = Number(summary.value?.totalIncome || 0)
  const expense = Number(summary.value?.totalExpense || 0)
  const net = Number(summary.value?.netAmount || 0)
  return {
    labels: ['Income', 'Expense', 'Net'],
    datasets: [
      {
        label: 'Amount',
        data: [income, expense, net],
        borderColor: '#0EA5E9',
        backgroundColor: 'rgba(14,165,233,0.2)',
        pointBackgroundColor: ['#10B981', '#EF4444', '#0EA5E9'],
        tension: 0.25,
        fill: false
      }
    ]
  }
})

const chartOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      labels: { color: '#94A3B8' }
    }
  },
  scales: {
    x: {
      ticks: { color: '#94A3B8' },
      grid: { color: 'rgba(148,163,184,0.2)' }
    },
    y: {
      ticks: { color: '#94A3B8' },
      grid: { color: 'rgba(148,163,184,0.2)' }
    }
  }
}

const downloadBlob = (blob: Blob, filename: string) => {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

const loadSummary = async () => {
  if (!isPro.value && filters.mode === 'custom') {
    toast.add({ title: 'Pro required', description: 'Custom range reports are available on Pro.', color: 'warning' })
    filters.mode = 'month'
    return
  }
  loading.value = true
  try {
    summary.value = await getSummary(buildQuery())
  } catch (error: any) {
    toast.add({ title: 'Failed to load report', description: error?.message || 'Try again', color: 'error' })
  } finally {
    loading.value = false
  }
}

const onExportCsv = async () => {
  if (!isPro.value) {
    toast.add({ title: 'Pro required', description: 'CSV export is a Pro feature.', color: 'warning' })
    return
  }
  exportingCsv.value = true
  try {
    const blob = await exportCsv(buildQuery())
    downloadBlob(blob, 'finvista-report.csv')
  } catch (error: any) {
    toast.add({ title: 'CSV export failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    exportingCsv.value = false
  }
}

const onExportPdf = async () => {
  if (!isPro.value) {
    toast.add({ title: 'Pro required', description: 'PDF export is a Pro feature.', color: 'warning' })
    return
  }
  exportingPdf.value = true
  try {
    const blob = await exportPdf(buildQuery())
    downloadBlob(blob, 'finvista-report.pdf')
  } catch (error: any) {
    toast.add({ title: 'PDF export failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    exportingPdf.value = false
  }
}

const onUpgrade = async () => {
  upgrading.value = true
  try {
    const updated = await upgrade()
    authStore.setUser(updated)
    toast.add({ title: 'Plan upgraded', description: 'Advanced reports are now unlocked.' })
  } catch (error: any) {
    toast.add({ title: 'Upgrade failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    upgrading.value = false
  }
}

await Promise.all([authStore.fetchMe(), loadSummary()])
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header>
        <h1 class="text-xl font-semibold">Reports</h1>
      </template>

      <div class="grid gap-3 md:grid-cols-4">
        <USelect
          v-model="filters.mode"
          :items="modeItems"
        />

        <template v-if="filters.mode === 'month'">
          <UInput v-model="filters.month" type="number" min="1" max="12" placeholder="Month" />
          <UInput v-model="filters.year" type="number" min="1970" max="2200" placeholder="Year" />
        </template>

        <template v-else>
          <UInput v-model="filters.fromDate" type="date" />
          <UInput v-model="filters.toDate" type="date" />
        </template>
      </div>

      <div class="mt-3 flex flex-wrap gap-2">
        <UButton :loading="loading" @click="loadSummary">Generate summary</UButton>
        <UButton color="neutral" variant="soft" :loading="exportingCsv" :disabled="!isPro" @click="onExportCsv">Export CSV</UButton>
        <UButton color="neutral" variant="soft" :loading="exportingPdf" :disabled="!isPro" @click="onExportPdf">Export PDF</UButton>
        <UBadge color="neutral" variant="soft">
          Summary currency: {{ summary?.summaryCurrency || authStore.user?.defaultCurrency || 'BDT' }}
        </UBadge>
      </div>

      <UAlert
        v-if="!isPro"
        class="mt-3"
        color="warning"
        variant="soft"
        title="Advanced reports are a Pro feature"
        description="Custom date range and CSV/PDF export are available on Pro."
      >
        <template #actions>
          <UButton size="xs" color="warning" variant="solid" :loading="upgrading" @click="onUpgrade">Upgrade</UButton>
        </template>
      </UAlert>
    </UCard>

    <div class="grid gap-3 md:grid-cols-4">
      <UCard>
        <p class="text-xs text-muted">Income</p>
        <p class="mt-1 text-lg font-semibold text-emerald-600">{{ formatMoney(summary?.totalIncome || 0) }}</p>
      </UCard>
      <UCard>
        <p class="text-xs text-muted">Expense</p>
        <p class="mt-1 text-lg font-semibold text-rose-600">{{ formatMoney(summary?.totalExpense || 0) }}</p>
      </UCard>
      <UCard>
        <p class="text-xs text-muted">Net</p>
        <p class="mt-1 text-lg font-semibold">{{ formatMoney(summary?.netAmount || 0) }}</p>
      </UCard>
      <UCard>
        <p class="text-xs text-muted">Savings Rate</p>
        <p class="mt-1 text-lg font-semibold">{{ Number(summary?.savingsRate || 0).toFixed(2) }}%</p>
      </UCard>
    </div>

    <div class="grid gap-6 lg:grid-cols-2">
      <UCard>
        <template #header>
          <h2 class="text-lg font-semibold">Income vs Expense</h2>
        </template>
        <div v-if="!summary" class="text-sm text-muted">No data available.</div>
        <div v-else class="h-64">
          <ClientOnly>
            <Line :data="typeLineData" :options="chartOptions" />
            <template #fallback>
              <USkeleton class="h-full w-full" />
            </template>
          </ClientOnly>
        </div>
      </UCard>

      <UCard>
        <template #header>
          <h2 class="text-lg font-semibold">Top Categories</h2>
        </template>
        <div v-if="!summary?.totalsByCategory?.length" class="text-sm text-muted">No data available.</div>
        <div v-else class="h-64">
          <ClientOnly>
            <Pie :data="categoryPieData" :options="{ responsive: true, maintainAspectRatio: false }" />
            <template #fallback>
              <USkeleton class="h-full w-full" />
            </template>
          </ClientOnly>
        </div>
      </UCard>
    </div>

    <UCard v-if="summary?.totalsByCategory?.length">
      <template #header>
        <h2 class="text-lg font-semibold">Category Totals</h2>
      </template>
      <div class="space-y-2">
        <div v-for="item in summary.totalsByCategory.slice(0, 10)" :key="item.category" class="flex items-center justify-between text-sm">
          <span>{{ item.category }}</span>
          <span class="font-medium">{{ formatMoney(item.amount) }}</span>
        </div>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between">
          <h2 class="text-lg font-semibold">Transactions</h2>
          <UBadge color="neutral" variant="soft">{{ summary?.transactionCount || 0 }} total</UBadge>
        </div>
      </template>

      <div v-if="loading" class="space-y-2">
        <USkeleton class="h-14 w-full" />
        <USkeleton class="h-14 w-full" />
      </div>

      <div v-else-if="!summary?.transactions?.length" class="py-8 text-sm text-muted">
        No transactions found for this period.
      </div>

      <div v-else class="space-y-2">
        <div v-for="tx in summary.transactions" :key="tx.id" class="rounded-xl border border-default p-3">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div>
              <p class="font-medium">{{ tx.category }} · {{ tx.type }}</p>
              <p class="text-xs text-muted">{{ tx.transactionDate }}{{ tx.description ? ` · ${tx.description}` : '' }}</p>
            </div>
            <span class="font-semibold">{{ tx.currency }} {{ Number(tx.amount).toFixed(2) }}</span>
          </div>
        </div>
      </div>
    </UCard>
  </div>
</template>
