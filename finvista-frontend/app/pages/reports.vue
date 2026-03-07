<script setup lang="ts">
import type { FreelancerTaxSummary, ReportSchedule, ReportSummary, ReportTemplate } from '~/types/report'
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
import { defineAsyncComponent } from 'vue'

definePageMeta({ middleware: ['auth'] })
ChartJS.register(ArcElement, Tooltip, Legend, CategoryScale, LinearScale, PointElement, LineElement)
const Line = defineAsyncComponent(() => import('vue-chartjs').then(m => m.Line))
const Pie = defineAsyncComponent(() => import('vue-chartjs').then(m => m.Pie))

const toast = useToast()
const { t } = useI18n()
const { getSummary, exportCsv, exportPdf, getTemplates, getFreelancerSummary, listSchedules, createSchedule, deleteSchedule, toggleSchedule } = useReportApi()
const authStore = useAuthStore()
const { upgrade } = useBillingApi()
const { track } = useAnalytics()

const loading = ref(false)
const exportingCsv = ref(false)
const exportingPdf = ref(false)
const summary = ref<ReportSummary | null>(null)
const templates = ref<ReportTemplate[]>([])
const freelancer = ref<FreelancerTaxSummary | null>(null)
const schedules = ref<ReportSchedule[]>([])
const schedulesLoading = ref(false)
const creatingSchedule = ref(false)
const upgrading = ref(false)
const loadError = ref('')
const lastLoadedAt = ref<string | null>(null)
const transactionLimit = ref(100)
const deleteModalOpen = ref(false)
const pendingDeleteScheduleId = ref<string | null>(null)
const isPro = computed(() => authStore.user?.plan === 'PRO')
const modeItems = computed(() =>
  isPro.value
    ? [{ label: t('Monthly report'), value: 'month' }, { label: t('Custom range'), value: 'custom' }]
    : [{ label: t('Monthly report'), value: 'month' }]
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
const scheduleForm = reactive({
  templateKey: 'monthly_overview',
  frequency: 'MONTHLY' as 'DAILY' | 'WEEKLY' | 'MONTHLY',
  timezone: Intl.DateTimeFormat().resolvedOptions().timeZone || 'Asia/Dhaka',
  emailTo: authStore.user?.email || ''
})

const buildQuery = () => {
  if (filters.mode === 'month') {
    return { month: filters.month, year: filters.year, transactionLimit: transactionLimit.value }
  }
  return { fromDate: filters.fromDate, toDate: filters.toDate, transactionLimit: transactionLimit.value }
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
    toast.add({ title: t('text.pro_required'), description: t('Custom range reports are available on Pro.'), color: 'warning' })
    filters.mode = 'month'
    return
  }
  loading.value = true
  loadError.value = ''
  try {
    summary.value = await getSummary(buildQuery())
    await track('report_viewed', { mode: filters.mode, transactionLimit: transactionLimit.value })
    lastLoadedAt.value = new Date().toISOString()
  } catch (error: any) {
    loadError.value = error?.message || 'Try again'
    toast.add({ title: t('text.failed_to_load_report'), description: loadError.value, color: 'error' })
  } finally {
    loading.value = false
  }
}

const loadMoreTransactions = async () => {
  transactionLimit.value = Math.min(300, transactionLimit.value + 100)
  await loadSummary()
}

const loadExtras = async () => {
  try {
    templates.value = await getTemplates()
  } catch {
    templates.value = []
  }
  if (!isPro.value) {
    freelancer.value = null
    schedules.value = []
    return
  }
  schedulesLoading.value = true
  try {
    const year = filters.mode === 'month' ? filters.year : new Date(filters.fromDate).getFullYear()
    const [free, sched] = await Promise.all([getFreelancerSummary(year), listSchedules()])
    freelancer.value = free
    schedules.value = sched
  } catch {
    freelancer.value = null
    schedules.value = []
  } finally {
    schedulesLoading.value = false
  }
}

const onExportCsv = async () => {
  if (!isPro.value) {
    toast.add({ title: t('text.pro_required'), description: t('CSV export is a Pro feature.'), color: 'warning' })
    return
  }
  exportingCsv.value = true
  try {
    const blob = await exportCsv(buildQuery())
    await track('report_exported', { format: 'csv', mode: filters.mode })
    downloadBlob(blob, 'finvista-report.csv')
  } catch (error: any) {
    toast.add({ title: t('text.csv_export_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    exportingCsv.value = false
  }
}

const onExportPdf = async () => {
  if (!isPro.value) {
    toast.add({ title: t('text.pro_required'), description: t('PDF export is a Pro feature.'), color: 'warning' })
    return
  }
  exportingPdf.value = true
  try {
    const blob = await exportPdf(buildQuery())
    await track('report_exported', { format: 'pdf', mode: filters.mode })
    downloadBlob(blob, 'finvista-report.pdf')
  } catch (error: any) {
    toast.add({ title: t('text.pdf_export_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    exportingPdf.value = false
  }
}

const onUpgrade = async () => {
  upgrading.value = true
  try {
    await track('upgrade_checkout_started', { source: 'reports' })
    const updated = await upgrade()
    authStore.setUser(updated)
    toast.add({ title: t('text.plan_upgraded'), description: t('Advanced reports are now unlocked.') })
  } catch (error: any) {
    toast.add({ title: t('text.upgrade_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    upgrading.value = false
  }
}

const submitSchedule = async () => {
  if (!isPro.value) return
  creatingSchedule.value = true
  try {
    const item = await createSchedule({
      templateKey: scheduleForm.templateKey,
      frequency: scheduleForm.frequency,
      timezone: scheduleForm.timezone,
      emailTo: scheduleForm.emailTo.trim()
    })
    schedules.value = [item, ...schedules.value]
    toast.add({ title: t('text.schedule_created') })
  } catch (error: any) {
    toast.add({ title: t('text.schedule_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    creatingSchedule.value = false
  }
}

const removeSchedule = (id: string) => {
  pendingDeleteScheduleId.value = id
  deleteModalOpen.value = true
}

const confirmRemoveSchedule = async () => {
  if (!pendingDeleteScheduleId.value) return
  try {
    await deleteSchedule(pendingDeleteScheduleId.value)
    schedules.value = schedules.value.filter(item => item.id !== pendingDeleteScheduleId.value)
    deleteModalOpen.value = false
    pendingDeleteScheduleId.value = null
  } catch (error: any) {
    toast.add({ title: t('text.delete_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  }
}

const toggleScheduleItem = async (item: ReportSchedule) => {
  try {
    const updated = await toggleSchedule(item.id, !item.active)
    schedules.value = schedules.value.map(entry => (entry.id === updated.id ? updated : entry))
  } catch (error: any) {
    toast.add({ title: t('text.update_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  }
}

await Promise.all([authStore.fetchMe(), loadSummary(), loadExtras()])
if (!scheduleForm.emailTo) {
  scheduleForm.emailTo = authStore.user?.email || ''
}
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header>
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h1 class="text-xl font-semibold">{{ t('text.reports') }}</h1>
          <AppFreshnessBadge :at="lastLoadedAt" :label="t('Updated')" />
        </div>
      </template>

      <div class="grid gap-3 md:grid-cols-4">
        <USelect
          v-model="filters.mode"
          :items="modeItems"
        />

        <template v-if="filters.mode === 'month'">
          <UInput v-model="filters.month" type="number" min="1" max="12" :placeholder="t('Month')" />
          <UInput v-model="filters.year" type="number" min="1970" max="2200" :placeholder="t('Year')" />
        </template>

        <template v-else>
          <UInput v-model="filters.fromDate" type="date" />
          <UInput v-model="filters.toDate" type="date" />
        </template>
      </div>

      <div class="mt-3 flex flex-wrap gap-2">
        <UButton :loading="loading" @click="loadSummary">{{ t('text.generate_summary') }}</UButton>
        <UButton color="neutral" variant="soft" @click="loadExtras">{{ t('text.refresh_pro_insights') }}</UButton>
        <UButton color="neutral" variant="soft" :loading="exportingCsv" :disabled="!isPro" @click="onExportCsv">{{ t('text.export_csv') }}</UButton>
        <UButton color="neutral" variant="soft" :loading="exportingPdf" :disabled="!isPro" @click="onExportPdf">{{ t('text.export_pdf') }}</UButton>
        <UBadge color="neutral" variant="soft">
          {{ t('text.summary_currency') }} {{ summary?.summaryCurrency || authStore.user?.defaultCurrency || 'BDT' }}
        </UBadge>
      </div>

      <div class="mt-3 grid gap-3 md:grid-cols-3">
        <USelect
          v-model="scheduleForm.templateKey"
          :items="templates.map(item => ({ label: `${item.title}${item.proOnly ? ' (Pro)' : ''}`, value: item.key }))"
        />
        <USelect
          v-model="scheduleForm.frequency"
          :items="[
            { label: 'Daily', value: 'DAILY' },
            { label: 'Weekly', value: 'WEEKLY' },
            { label: 'Monthly', value: 'MONTHLY' }
          ]"
        />
          <UInput v-model="scheduleForm.emailTo" type="email" :placeholder="t('Schedule email recipient')" />
      </div>

      <UAlert
        v-if="!isPro"
        class="mt-3"
        color="warning"
        variant="soft"
        :title="t('text.advanced_reports_are_a_pro_feature')"
        :description="t('Custom date range and CSV/PDF export are available on Pro.')"
      >
        <template #actions>
          <UButton size="xs" color="warning" variant="solid" :loading="upgrading" @click="onUpgrade">{{ t('text.upgrade') }}</UButton>
        </template>
      </UAlert>

      <AppErrorState
        v-if="loadError && !loading"
        :title="t('text.could_not_load_report')"
        :description="loadError"
        @retry="loadSummary"
      />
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
          <h2 class="text-lg font-semibold">{{ t('Income vs Expense') }}</h2>
        </template>
        <div v-if="!summary" class="text-sm text-muted">{{ t('No data available.') }}</div>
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
          <h2 class="text-lg font-semibold">{{ t('Top Categories') }}</h2>
        </template>
        <div v-if="!summary?.totalsByCategory?.length" class="text-sm text-muted">{{ t('No data available.') }}</div>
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
        <h2 class="text-lg font-semibold">{{ t('Category Totals') }}</h2>
      </template>
      <div class="space-y-2">
        <div v-for="item in summary.totalsByCategory.slice(0, 10)" :key="item.category" class="flex items-center justify-between text-sm">
          <span>{{ item.category }}</span>
          <span class="font-medium">{{ formatMoney(item.amount) }}</span>
        </div>
      </div>
    </UCard>

    <UCard v-if="isPro && freelancer">
      <template #header><h2 class="text-lg font-semibold">{{ t('Freelancer Tax Summary') }} ({{ freelancer.year }})</h2></template>
      <div class="grid gap-3 md:grid-cols-3">
        <UCard>
          <p class="text-xs text-muted">Freelance income</p>
          <p class="text-base font-semibold text-emerald-600">{{ formatMoney(freelancer.freelanceIncome) }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Estimated reserve (15%)</p>
          <p class="text-base font-semibold">{{ formatMoney(freelancer.estimatedTaxReserve) }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Avg monthly freelance income</p>
          <p class="text-base font-semibold">{{ formatMoney(freelancer.avgMonthlyFreelanceIncome) }}</p>
        </UCard>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between gap-3">
          <h2 class="text-lg font-semibold">{{ t('Scheduled report emails') }}</h2>
          <UButton size="sm" :loading="creatingSchedule" :disabled="!isPro" @click="submitSchedule">{{ t('Create schedule') }}</UButton>
        </div>
      </template>
      <AppLoadingState v-if="schedulesLoading" />
      <div v-else-if="!schedules.length" class="text-sm text-muted">{{ t('No schedules configured yet.') }}</div>
      <div v-else class="space-y-2">
        <div v-for="item in schedules" :key="item.id" class="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-default p-3">
          <div>
            <p class="font-medium">{{ item.templateKey }} · {{ item.frequency }}</p>
            <p class="text-xs text-muted">To: {{ item.emailTo }} · Next run: {{ new Date(item.nextRunAt).toLocaleString() }}</p>
          </div>
          <div class="flex items-center gap-2">
            <UButton size="xs" color="neutral" variant="soft" @click="toggleScheduleItem(item)">
              {{ item.active ? 'Pause' : 'Resume' }}
            </UButton>
            <UButton size="xs" color="error" variant="soft" @click="removeSchedule(item.id)">Delete</UButton>
          </div>
        </div>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between">
          <h2 class="text-lg font-semibold">{{ t('text.transactions') }}</h2>
          <UBadge color="neutral" variant="soft">{{ summary?.transactionCount || 0 }} {{ t('total') }}</UBadge>
        </div>
      </template>

      <div v-if="loading" class="space-y-2">
        <USkeleton class="h-14 w-full" />
        <USkeleton class="h-14 w-full" />
      </div>

      <div v-else-if="!summary?.transactions?.length" class="py-8 text-sm text-muted">
        {{ t('No transactions found for this period.') }}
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
        <div class="flex justify-center pt-2" v-if="summary.transactionCount > summary.transactions.length">
          <UButton size="sm" color="neutral" variant="soft" @click="loadMoreTransactions">
            {{ t('Load more') }} ({{ summary.transactions.length }} / {{ summary.transactionCount }})
          </UButton>
        </div>
      </div>
    </UCard>

    <UModal v-model:open="deleteModalOpen" title="Delete schedule">
      <template #body>
        <p class="text-sm text-muted">{{ t('Delete this scheduled report email?') }}</p>
      </template>
      <template #footer>
        <div class="flex w-full justify-end gap-2">
          <UButton color="neutral" variant="soft" @click="deleteModalOpen = false">{{ t('text.cancel') }}</UButton>
          <UButton color="error" @click="confirmRemoveSchedule">{{ t('text.delete') }}</UButton>
        </div>
      </template>
    </UModal>
  </div>
</template>
