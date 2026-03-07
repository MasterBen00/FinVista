<script setup lang="ts">
definePageMeta({ middleware: ['auth', 'admin'] })

const toast = useToast()
const { getOverview, getUsers, getAuditLogs, getEmailDeliveries, getRuntimeConfig, exportAuditLogsCsv } = useAdminApi()
const { getPolicy, updatePolicy } = usePlanAdminApi()
const { getAdminTickets, updateAdminTicket } = useSupportApi()

const targetEmail = ref('')
const searchUser = ref('')
const loading = ref(false)
const overview = ref<any | null>(null)
const runtime = ref<any | null>(null)
const users = ref<any[]>([])
const auditLogs = ref<any[]>([])
const emailDeliveries = ref<any[]>([])
const supportTickets = ref<any[]>([])
const supportStatus = ref<'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED' | 'ALL'>('OPEN')
const policy = ref<any | null>(null)

const overrideForm = reactive({
  planOverride: 'PRO' as 'FREE' | 'PRO',
  aiInsightsEnabled: true,
  advancedReportsEnabled: true,
  familySharingEnabled: true,
  aiDailyLimit: 300,
  clearOverride: false
})

const loadAll = async () => {
  loading.value = true
  try {
    const [o, r, u, a, e, s] = await Promise.all([
      getOverview(),
      getRuntimeConfig(),
      getUsers({ search: searchUser.value.trim(), page: 0, size: 10 }),
      getAuditLogs({ page: 0, size: 10 }),
      getEmailDeliveries({ page: 0, size: 10 }),
      getAdminTickets({ status: supportStatus.value === 'ALL' ? undefined : supportStatus.value, page: 0, size: 10 })
    ])
    overview.value = o
    runtime.value = r
    users.value = u.items
    auditLogs.value = a.items
    emailDeliveries.value = e.items
    supportTickets.value = s.items
  } catch (error: any) {
    toast.add({ title: 'Failed to load admin data', description: error?.message || 'Check key and try again', color: 'error' })
  } finally {
    loading.value = false
  }
}

const loadPolicy = async () => {
  if (!targetEmail.value.trim()) return
  try {
    policy.value = await getPolicy(targetEmail.value.trim())
  } catch (error: any) {
    toast.add({ title: 'Policy load failed', description: error?.message || 'Try again', color: 'error' })
  }
}

const savePolicy = async () => {
  if (!targetEmail.value.trim()) return
  try {
    policy.value = await updatePolicy({
      email: targetEmail.value.trim(),
      planOverride: overrideForm.clearOverride ? null : overrideForm.planOverride,
      aiInsightsEnabled: overrideForm.clearOverride ? null : overrideForm.aiInsightsEnabled,
      advancedReportsEnabled: overrideForm.clearOverride ? null : overrideForm.advancedReportsEnabled,
      familySharingEnabled: overrideForm.clearOverride ? null : overrideForm.familySharingEnabled,
      aiDailyLimit: overrideForm.clearOverride ? null : Number(overrideForm.aiDailyLimit),
      clearOverride: overrideForm.clearOverride
    })
    toast.add({ title: 'Plan policy updated' })
    await loadAll()
  } catch (error: any) {
    toast.add({ title: 'Policy update failed', description: error?.message || 'Try again', color: 'error' })
  }
}

const downloadAuditCsv = async () => {
  try {
    const blob = await exportAuditLogsCsv()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `finvista-audit-logs-${new Date().toISOString().slice(0, 10)}.csv`
    a.click()
    URL.revokeObjectURL(url)
  } catch (error: any) {
    toast.add({ title: 'Export failed', description: error?.message || 'Try again', color: 'error' })
  }
}

const supportStatusItems = [
  { label: 'Open', value: 'OPEN' },
  { label: 'In Progress', value: 'IN_PROGRESS' },
  { label: 'Resolved', value: 'RESOLVED' },
  { label: 'Closed', value: 'CLOSED' },
  { label: 'All', value: 'ALL' }
] as const

const statusColor = (status: string) => {
  if (status === 'OPEN') return 'warning'
  if (status === 'IN_PROGRESS') return 'primary'
  if (status === 'RESOLVED') return 'success'
  return 'neutral'
}

const supportUpdate = reactive<Record<string, { status: 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED'; adminNote: string }>>({})

const ensureSupportForm = (ticket: any) => {
  if (!supportUpdate[ticket.id]) {
    supportUpdate[ticket.id] = { status: ticket.status, adminNote: ticket.adminNote || '' }
  }
  return supportUpdate[ticket.id]
}

const saveSupportTicket = async (ticket: any) => {
  const state = ensureSupportForm(ticket)
  try {
    const updated = await updateAdminTicket(ticket.id, { status: state.status, adminNote: state.adminNote || undefined })
    const idx = supportTickets.value.findIndex((it: any) => it.id === ticket.id)
    if (idx >= 0) supportTickets.value[idx] = updated
    toast.add({ title: 'Support ticket updated' })
  } catch (error: any) {
    toast.add({ title: 'Support update failed', description: error?.message || 'Try again', color: 'error' })
  }
}
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header><h1 class="text-2xl font-semibold">Admin Dashboard</h1></template>
      <div class="grid gap-3 md:grid-cols-2">
        <UInput v-model="searchUser" placeholder="Search users (email/name)" />
        <UButton :loading="loading" @click="loadAll">Load Admin Data</UButton>
      </div>
    </UCard>

    <div v-if="overview" class="grid gap-3 md:grid-cols-3">
      <UCard><p class="text-xs text-muted">Total users</p><p class="text-xl font-semibold">{{ overview.totalUsers }}</p></UCard>
      <UCard><p class="text-xs text-muted">Pro users</p><p class="text-xl font-semibold">{{ overview.proUsers }}</p></UCard>
      <UCard><p class="text-xs text-muted">Households</p><p class="text-xl font-semibold">{{ overview.households }}</p></UCard>
      <UCard><p class="text-xs text-muted">Transactions this month</p><p class="text-xl font-semibold">{{ overview.transactionsThisMonth }}</p></UCard>
      <UCard><p class="text-xs text-muted">Free users</p><p class="text-xl font-semibold">{{ overview.freeUsers }}</p></UCard>
      <UCard><p class="text-xs text-muted">Failed emails</p><p class="text-xl font-semibold">{{ overview.failedEmailDeliveries }}</p></UCard>
    </div>

    <UCard v-if="runtime">
      <template #header><h2 class="text-lg font-semibold">Runtime Config Snapshot</h2></template>
      <div class="grid gap-2 text-sm md:grid-cols-2">
        <p>Billing provider: <span class="font-medium">{{ runtime.billingProvider }}</span></p>
        <p>Pro price: <span class="font-medium">{{ runtime.billingProMonthlyPrice }} {{ runtime.billingCurrency }}</span></p>
        <p>Mail provider: <span class="font-medium">{{ runtime.mailProvider }}</span></p>
        <p>Mail failover: <span class="font-medium">{{ runtime.mailFailoverOrder }}</span></p>
        <p>Redis RL enabled: <span class="font-medium">{{ runtime.redisRateLimitEnabled ? 'Yes' : 'No' }}</span></p>
        <p>Redis prefix: <span class="font-medium">{{ runtime.redisRateLimitPrefix }}</span></p>
      </div>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">Plan Override</h2></template>
      <div class="grid gap-3 md:grid-cols-3">
        <UInput v-model="targetEmail" placeholder="Target user email" />
        <UButton color="neutral" variant="soft" @click="loadPolicy">Load User Policy</UButton>
        <UButton @click="savePolicy">Save Override</UButton>
      </div>
      <div class="mt-3 grid gap-2 md:grid-cols-5">
        <USelect v-model="overrideForm.planOverride" :items="[{ label: 'PRO', value: 'PRO' }, { label: 'FREE', value: 'FREE' }]" />
        <USwitch v-model="overrideForm.aiInsightsEnabled" label="AI" />
        <USwitch v-model="overrideForm.advancedReportsEnabled" label="Reports" />
        <USwitch v-model="overrideForm.familySharingEnabled" label="Family" />
        <UInput v-model.number="overrideForm.aiDailyLimit" type="number" min="0" placeholder="AI daily limit" />
      </div>
      <div class="mt-2"><USwitch v-model="overrideForm.clearOverride" label="Clear override" /></div>
      <div v-if="policy" class="mt-3 rounded-xl border border-default p-3 text-sm">
        <p>User: <span class="font-medium">{{ policy.email }}</span></p>
        <p>Plan: <span class="font-medium">{{ policy.effectivePlan }}</span></p>
        <p>AI: <span class="font-medium">{{ policy.aiInsightsEnabled ? 'Yes' : 'No' }}</span></p>
      </div>
    </UCard>

    <div class="grid gap-4 lg:grid-cols-2">
      <UCard>
        <template #header><h2 class="text-lg font-semibold">Users</h2></template>
        <AppEmptyState v-if="!users.length" title="No users" />
        <div v-else class="space-y-2 text-sm">
          <div v-for="u in users" :key="u.id" class="rounded-lg border border-default p-2">
            <p class="font-medium">{{ u.fullName }} ({{ u.email }})</p>
            <p class="text-muted">Plan: {{ u.plan }} | Currency: {{ u.defaultCurrency }} | Language: {{ u.language }}</p>
          </div>
        </div>
      </UCard>

      <UCard>
      <template #header><h2 class="text-lg font-semibold">Recent Audit Logs</h2></template>
      <div class="mb-3 flex justify-end">
        <UButton size="xs" color="neutral" variant="soft" icon="i-lucide-download" @click="downloadAuditCsv">
          Export CSV
        </UButton>
      </div>
      <AppEmptyState v-if="!auditLogs.length" title="No audit logs" />
        <div v-else class="space-y-2 text-sm">
          <div v-for="log in auditLogs" :key="log.id" class="rounded-lg border border-default p-2">
            <p class="font-medium">{{ log.action }} ({{ log.status }})</p>
            <p class="text-muted">{{ log.actorEmail || 'system' }} | {{ log.createdAt }}</p>
          </div>
        </div>
      </UCard>
    </div>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">Recent Email Deliveries</h2></template>
      <AppEmptyState v-if="!emailDeliveries.length" title="No email deliveries" />
      <div v-else class="space-y-2 text-sm">
        <div v-for="mail in emailDeliveries" :key="mail.id" class="rounded-lg border border-default p-2">
          <p class="font-medium">{{ mail.toEmail }} | {{ mail.status }}</p>
          <p class="text-muted">Provider: {{ mail.provider }} | Template: {{ mail.templateKey }} | Attempts: {{ mail.attemptCount }}</p>
        </div>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h2 class="text-lg font-semibold">Support Inbox</h2>
          <div class="flex items-center gap-2">
            <USelect v-model="supportStatus" class="w-36" :items="supportStatusItems" />
            <UButton size="xs" color="neutral" variant="soft" @click="loadAll">Refresh</UButton>
          </div>
        </div>
      </template>
      <AppEmptyState v-if="!supportTickets.length" title="No support tickets" />
      <div v-else class="space-y-3">
        <div v-for="ticket in supportTickets" :key="ticket.id" class="rounded-xl border border-default p-3">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <p class="font-medium">{{ ticket.subject }}</p>
            <div class="flex items-center gap-2">
              <UBadge :color="statusColor(ticket.status)" variant="soft">{{ ticket.status }}</UBadge>
              <UBadge color="neutral" variant="outline">{{ ticket.priority }}</UBadge>
            </div>
          </div>
          <p class="text-sm text-muted">{{ ticket.userName }} ({{ ticket.userEmail }}) | {{ ticket.category }} | {{ ticket.createdAt }}</p>
          <p class="mt-2 whitespace-pre-wrap text-sm">{{ ticket.message }}</p>
          <div class="mt-3 grid gap-2 md:grid-cols-[180px_minmax(0,1fr)_auto]">
            <USelect v-model="ensureSupportForm(ticket).status" :items="supportStatusItems.filter(i => i.value !== 'ALL')" />
            <UInput v-model="ensureSupportForm(ticket).adminNote" placeholder="Admin note for user (optional)" />
            <UButton size="sm" @click="saveSupportTicket(ticket)">Save</UButton>
          </div>
        </div>
      </div>
    </UCard>
  </div>
</template>
