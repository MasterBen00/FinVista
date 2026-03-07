<script setup lang="ts">
definePageMeta({ middleware: ['auth', 'admin'] })

const toast = useToast()
const { t } = useI18n()
const {
  getOverview,
  getUsers,
  getUserDetail,
  suspendUser,
  reactivateUser,
  revokeUserSessions,
  updateUserRole,
  updateUserPlan,
  getAuditLogs,
  getUser360AccessLogs,
  getEmailDeliveries,
  getRuntimeConfig,
  getAnalyticsOverview,
  exportAuditLogsCsv,
  triggerOpsTestAlert
} = useAdminApi()
const { getPolicy, updatePolicy } = usePlanAdminApi()
const { getAdminTickets, updateAdminTicket, addAdminMessage } = useSupportApi()

const targetEmail = ref('')
const searchUser = ref('')
const loading = ref(false)
const overview = ref<any | null>(null)
const runtime = ref<any | null>(null)
const analytics = ref<any | null>(null)
const users = ref<any[]>([])
const selectedUserDetail = ref<any | null>(null)
const selectedUserId = ref<string | null>(null)
const loadingUserAction = ref(false)
const suspendReason = ref('')
const auditLogs = ref<any[]>([])
const emailDeliveries = ref<any[]>([])
const supportTickets = ref<any[]>([])
const user360AccessLogs = ref<any[]>([])
const user360ActorEmail = ref('')
const supportStatus = ref<'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED' | 'ALL'>('OPEN')
const supportPriority = ref<'LOW' | 'MEDIUM' | 'HIGH' | 'ALL'>('ALL')
const supportAssignedEmail = ref('')
const supportSearch = ref('')
const auditStatus = ref<'SUCCESS' | 'FAILED' | 'ALL'>('ALL')
const auditAction = ref('')
const auditActorEmail = ref('')
const auditSearch = ref('')
const auditFromDate = ref('')
const auditToDate = ref('')
const policy = ref<any | null>(null)
const usersPage = ref(0)
const usersTotalPages = ref(1)
const auditPage = ref(0)
const auditTotalPages = ref(1)
const emailPage = ref(0)
const emailTotalPages = ref(1)
const supportPage = ref(0)
const supportTotalPages = ref(1)
const user360Page = ref(0)
const user360TotalPages = ref(1)
const analyticsFromDate = ref('')
const analyticsToDate = ref('')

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
    const [o, r, an, u, a, e, s, u360] = await Promise.all([
      loadOverview(),
      loadRuntime(),
      loadAnalytics(),
      loadUsers(),
      loadAudit(),
      loadEmails(),
      loadSupport(),
      loadUser360AccessLogs()
    ])
    overview.value = o
    runtime.value = r
    analytics.value = an
    users.value = u
    auditLogs.value = a
    emailDeliveries.value = e
    supportTickets.value = s
    user360AccessLogs.value = u360
  } catch (error: any) {
    toast.add({ title: t('Failed to load admin data'), description: error?.message || t('Try again'), color: 'error' })
  } finally {
    loading.value = false
  }
}

const loadOverview = () => getOverview()
const loadRuntime = () => getRuntimeConfig()
const loadAnalytics = () =>
  getAnalyticsOverview({
    fromDate: analyticsFromDate.value || undefined,
    toDate: analyticsToDate.value || undefined
  })

const loadUsers = async () => {
  const response = await getUsers({ search: searchUser.value.trim(), page: usersPage.value, size: 10 })
  usersTotalPages.value = Math.max(1, response.totalPages || 1)
  return response.items
}

const selectUser = async (id: string) => {
  try {
    selectedUserId.value = id
    selectedUserDetail.value = await getUserDetail(id)
    suspendReason.value = selectedUserDetail.value?.suspendedReason || ''
  } catch (error: any) {
    toast.add({ title: t('Failed to load user detail'), description: error?.message || t('Try again'), color: 'error' })
  }
}

const runUserAction = async (fn: () => Promise<any>) => {
  if (!selectedUserId.value) return
  loadingUserAction.value = true
  try {
    selectedUserDetail.value = await fn()
    await loadAll()
  } catch (error: any) {
    toast.add({ title: t('User action failed'), description: error?.message || t('Try again'), color: 'error' })
  } finally {
    loadingUserAction.value = false
  }
}

const onSuspendUser = async () => {
  if (!selectedUserId.value) return
  const reason = suspendReason.value.trim()
  if (reason.length < 5) {
    toast.add({ title: t('text.suspension_reason_short'), color: 'warning' })
    return
  }
  await runUserAction(() => suspendUser(selectedUserId.value as string, reason))
}

const onReactivateUser = async () => {
  if (!selectedUserId.value) return
  await runUserAction(() => reactivateUser(selectedUserId.value as string))
}

const onRevokeSessions = async () => {
  if (!selectedUserId.value) return
  await runUserAction(() => revokeUserSessions(selectedUserId.value as string))
}

const onUpdateRole = async (role: 'USER' | 'ADMIN') => {
  if (!selectedUserId.value) return
  await runUserAction(() => updateUserRole(selectedUserId.value as string, role))
}

const onUpdatePlan = async (plan: 'FREE' | 'PRO') => {
  if (!selectedUserId.value) return
  await runUserAction(() => updateUserPlan(selectedUserId.value as string, plan))
}

const loadAudit = async () => {
  const response = await getAuditLogs({
    status: auditStatus.value === 'ALL' ? undefined : auditStatus.value,
    action: auditAction.value.trim() || undefined,
    actorEmail: auditActorEmail.value.trim() || undefined,
    search: auditSearch.value.trim() || undefined,
    fromDate: auditFromDate.value || undefined,
    toDate: auditToDate.value || undefined,
    page: auditPage.value,
    size: 10
  })
  auditTotalPages.value = Math.max(1, response.totalPages || 1)
  return response.items
}

const loadEmails = async () => {
  const response = await getEmailDeliveries({ page: emailPage.value, size: 10 })
  emailTotalPages.value = Math.max(1, response.totalPages || 1)
  return response.items
}

const loadSupport = async () => {
  const response = await getAdminTickets({
    status: supportStatus.value === 'ALL' ? undefined : supportStatus.value,
    priority: supportPriority.value === 'ALL' ? undefined : supportPriority.value,
    assignedEmail: supportAssignedEmail.value.trim() || undefined,
    search: supportSearch.value.trim() || undefined,
    page: supportPage.value,
    size: 10
  })
  supportTotalPages.value = Math.max(1, response.totalPages || 1)
  return response.items
}

const loadUser360AccessLogs = async () => {
  const response = await getUser360AccessLogs({
    actorEmail: user360ActorEmail.value.trim() || undefined,
    page: user360Page.value,
    size: 8
  })
  user360TotalPages.value = Math.max(1, response.totalPages || 1)
  return response.items
}

const changeUsersPage = async (next: number) => {
  if (next < 0 || next >= usersTotalPages.value) return
  usersPage.value = next
  users.value = await loadUsers()
}

const changeAuditPage = async (next: number) => {
  if (next < 0 || next >= auditTotalPages.value) return
  auditPage.value = next
  auditLogs.value = await loadAudit()
}

const changeEmailPage = async (next: number) => {
  if (next < 0 || next >= emailTotalPages.value) return
  emailPage.value = next
  emailDeliveries.value = await loadEmails()
}

const changeSupportPage = async (next: number) => {
  if (next < 0 || next >= supportTotalPages.value) return
  supportPage.value = next
  supportTickets.value = await loadSupport()
}

const changeUser360Page = async (next: number) => {
  if (next < 0 || next >= user360TotalPages.value) return
  user360Page.value = next
  user360AccessLogs.value = await loadUser360AccessLogs()
}

const loadPolicy = async () => {
  if (!targetEmail.value.trim()) return
  try {
    policy.value = await getPolicy(targetEmail.value.trim())
  } catch (error: any) {
    toast.add({ title: t('Policy load failed'), description: error?.message || t('Try again'), color: 'error' })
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
    toast.add({ title: t('Plan policy updated') })
    await loadAll()
  } catch (error: any) {
    toast.add({ title: t('Policy update failed'), description: error?.message || t('Try again'), color: 'error' })
  }
}

const downloadAuditCsv = async () => {
  try {
    const blob = await exportAuditLogsCsv({
      status: auditStatus.value === 'ALL' ? undefined : auditStatus.value,
      action: auditAction.value.trim() || undefined,
      actorEmail: auditActorEmail.value.trim() || undefined,
      search: auditSearch.value.trim() || undefined,
      fromDate: auditFromDate.value || undefined,
      toDate: auditToDate.value || undefined
    })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `finvista-audit-logs-${new Date().toISOString().slice(0, 10)}.csv`
    a.click()
    URL.revokeObjectURL(url)
  } catch (error: any) {
    toast.add({ title: t('Export failed'), description: error?.message || t('Try again'), color: 'error' })
  }
}

const supportStatusItems = [
  { label: 'Open', value: 'OPEN' },
  { label: 'In Progress', value: 'IN_PROGRESS' },
  { label: 'Resolved', value: 'RESOLVED' },
  { label: 'Closed', value: 'CLOSED' },
  { label: 'All', value: 'ALL' }
] as const

const supportPriorityItems = [
  { label: 'All priorities', value: 'ALL' },
  { label: 'High', value: 'HIGH' },
  { label: 'Medium', value: 'MEDIUM' },
  { label: 'Low', value: 'LOW' }
] as const

const auditStatusItems = [
  { label: 'All', value: 'ALL' },
  { label: 'Success', value: 'SUCCESS' },
  { label: 'Failed', value: 'FAILED' }
] as const

const statusColor = (status: string) => {
  if (status === 'OPEN') return 'warning'
  if (status === 'IN_PROGRESS') return 'primary'
  if (status === 'RESOLVED') return 'success'
  return 'neutral'
}

const supportUpdate = reactive<Record<string, {
  status: 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED'
  priority: 'LOW' | 'MEDIUM' | 'HIGH'
  assignedAdminEmail: string
  tagsText: string
  publicReply: string
  internalNote: string
}>>({})

const ensureSupportForm = (ticket: any) => {
  if (!supportUpdate[ticket.id]) {
    supportUpdate[ticket.id] = {
      status: ticket.status,
      priority: ticket.priority,
      assignedAdminEmail: ticket.assignedAdminEmail || '',
      tagsText: (ticket.tags || []).join(', '),
      publicReply: ticket.publicReply || '',
      internalNote: ticket.internalNote || ''
    }
  }
  return supportUpdate[ticket.id]
}

const saveSupportTicket = async (ticket: any) => {
  const state = ensureSupportForm(ticket)
  try {
    const updated = await updateAdminTicket(ticket.id, {
      status: state.status,
      priority: state.priority,
      assignedAdminEmail: state.assignedAdminEmail || undefined,
      tags: state.tagsText.split(',').map((x: string) => x.trim()).filter(Boolean),
      publicReply: state.publicReply || undefined,
      internalNote: state.internalNote || undefined
    })
    const idx = supportTickets.value.findIndex((it: any) => it.id === ticket.id)
    if (idx >= 0) supportTickets.value[idx] = updated
    toast.add({ title: t('Support ticket updated') })
  } catch (error: any) {
    toast.add({ title: t('Support update failed'), description: error?.message || t('Try again'), color: 'error' })
  }
}

const supportReplyDraft = reactive<Record<string, { text: string; internal: boolean }>>({})
const sendingSupportReply = ref<string | null>(null)

const ensureSupportReplyForm = (ticketId: string) => {
  if (!supportReplyDraft[ticketId]) {
    supportReplyDraft[ticketId] = { text: '', internal: false }
  }
  return supportReplyDraft[ticketId]
}

const sendSupportReply = async (ticket: any) => {
  const state = ensureSupportReplyForm(ticket.id)
  const message = state.text.trim()
  if (!message) return
  sendingSupportReply.value = ticket.id
  try {
    const updated = await addAdminMessage(ticket.id, { message, internal: state.internal })
    const idx = supportTickets.value.findIndex((it: any) => it.id === ticket.id)
    if (idx >= 0) supportTickets.value[idx] = updated
    supportReplyDraft[ticket.id] = { text: '', internal: false }
    toast.add({ title: t('Reply sent') })
  } catch (error: any) {
    toast.add({ title: t('Reply failed'), description: error?.message || t('Try again'), color: 'error' })
  } finally {
    sendingSupportReply.value = null
  }
}

const sendTestAlert = async () => {
  try {
    await triggerOpsTestAlert()
    toast.add({ title: t('Ops alert sent') })
  } catch (error: any) {
    toast.add({ title: t('Ops alert failed'), description: error?.message || t('Try again'), color: 'error' })
  }
}
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header><h1 class="text-2xl font-semibold">{{ t('Admin Dashboard') }}</h1></template>
      <div class="grid gap-3 md:grid-cols-2">
        <UInput v-model="searchUser" :placeholder="t('Search users (email/name)')" />
        <UButton :loading="loading" @click="loadAll">{{ t('Load Admin Data') }}</UButton>
      </div>
    </UCard>

    <div v-if="overview" class="grid gap-3 md:grid-cols-4">
      <UCard><p class="text-xs text-muted">{{ t('Total users') }}</p><p class="text-xl font-semibold">{{ overview.totalUsers }}</p></UCard>
      <UCard><p class="text-xs text-muted">{{ t('Pro users') }}</p><p class="text-xl font-semibold">{{ overview.proUsers }}</p></UCard>
      <UCard><p class="text-xs text-muted">{{ t('Households') }}</p><p class="text-xl font-semibold">{{ overview.households }}</p></UCard>
      <UCard><p class="text-xs text-muted">{{ t('Transactions this month') }}</p><p class="text-xl font-semibold">{{ overview.transactionsThisMonth }}</p></UCard>
      <UCard><p class="text-xs text-muted">{{ t('Free users') }}</p><p class="text-xl font-semibold">{{ overview.freeUsers }}</p></UCard>
      <UCard><p class="text-xs text-muted">{{ t('Failed emails') }}</p><p class="text-xl font-semibold">{{ overview.failedEmailDeliveries }}</p></UCard>
      <UCard><p class="text-xs text-muted">{{ t('Open support tickets') }}</p><p class="text-xl font-semibold">{{ overview.openSupportTickets }}</p></UCard>
      <UCard><p class="text-xs text-muted">{{ t('Overdue support SLA') }}</p><p class="text-xl font-semibold">{{ overview.overdueSupportTickets }}</p></UCard>
    </div>

    <UCard v-if="runtime">
      <template #header><h2 class="text-lg font-semibold">{{ t('Runtime Config Snapshot') }}</h2></template>
      <div class="grid gap-2 text-sm md:grid-cols-2">
        <p>Billing provider: <span class="font-medium">{{ runtime.billingProvider }}</span></p>
        <p>Pro price: <span class="font-medium">{{ runtime.billingProMonthlyPrice }} {{ runtime.billingCurrency }}</span></p>
        <p>Mail provider: <span class="font-medium">{{ runtime.mailProvider }}</span></p>
        <p>Mail failover: <span class="font-medium">{{ runtime.mailFailoverOrder }}</span></p>
        <p>Redis RL enabled: <span class="font-medium">{{ runtime.redisRateLimitEnabled ? 'Yes' : 'No' }}</span></p>
        <p>Redis prefix: <span class="font-medium">{{ runtime.redisRateLimitPrefix }}</span></p>
      </div>
      <div class="mt-3 flex justify-end">
        <UButton size="xs" color="neutral" variant="soft" @click="sendTestAlert">{{ t('Send Ops Test Alert') }}</UButton>
      </div>
    </UCard>

    <UCard v-if="analytics">
      <template #header>
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h2 class="text-lg font-semibold">{{ t('Product Analytics') }}</h2>
          <div class="flex items-center gap-2">
            <UInput v-model="analyticsFromDate" type="date" aria-label="Analytics from date" />
            <UInput v-model="analyticsToDate" type="date" aria-label="Analytics to date" />
            <UButton size="xs" color="neutral" variant="soft" @click="loadAll">{{ t('Refresh') }}</UButton>
          </div>
        </div>
      </template>
      <div class="grid gap-3 md:grid-cols-5">
        <UCard v-for="stage in analytics.funnel" :key="stage.key">
          <p class="text-xs text-muted">{{ stage.label }}</p>
          <p class="text-lg font-semibold">{{ stage.users }}</p>
          <p class="text-xs text-muted">{{ Number(stage.conversionFromPreviousPercent).toFixed(2) }}%</p>
        </UCard>
      </div>
      <div class="mt-3 rounded-xl border border-default p-3">
        <p class="mb-2 text-sm font-medium">{{ t('Top events') }}</p>
        <div v-if="!analytics.topEvents?.length" class="text-sm text-muted">{{ t('No data') }}</div>
        <div v-else class="space-y-1 text-sm">
          <div v-for="eventItem in analytics.topEvents" :key="eventItem.eventName" class="flex items-center justify-between">
            <span class="text-muted">{{ eventItem.eventName }}</span>
            <span class="font-medium">{{ eventItem.total }}</span>
          </div>
        </div>
      </div>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('Plan Override') }}</h2></template>
      <div class="grid gap-3 md:grid-cols-3">
        <UInput v-model="targetEmail" :placeholder="t('Target user email')" />
        <UButton color="neutral" variant="soft" @click="loadPolicy">{{ t('Load User Policy') }}</UButton>
        <UButton @click="savePolicy">{{ t('Save Override') }}</UButton>
      </div>
      <div class="mt-3 grid gap-2 md:grid-cols-5">
        <USelect v-model="overrideForm.planOverride" :items="[{ label: 'PRO', value: 'PRO' }, { label: 'FREE', value: 'FREE' }]" />
        <USwitch v-model="overrideForm.aiInsightsEnabled" label="AI" />
        <USwitch v-model="overrideForm.advancedReportsEnabled" label="Reports" />
        <USwitch v-model="overrideForm.familySharingEnabled" label="Family" />
        <UInput v-model.number="overrideForm.aiDailyLimit" type="number" min="0" :placeholder="t('AI daily limit')" />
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
        <template #header><h2 class="text-lg font-semibold">{{ t('Users') }}</h2></template>
        <AppEmptyState v-if="!users.length" :title="t('No users')" />
        <div v-else class="space-y-2 text-sm">
          <div v-for="u in users" :key="u.id" class="rounded-lg border border-default p-2">
            <div class="flex items-center justify-between gap-2">
              <p class="font-medium">{{ u.fullName }} ({{ u.email }})</p>
              <div class="flex items-center gap-2">
                <UButton size="xs" color="neutral" variant="soft" @click="selectUser(u.id)">{{ t('text.manage') }}</UButton>
                <UButton size="xs" color="primary" variant="soft" :to="`/admin/users/${u.id}`">{{ t('text.open_360') }}</UButton>
              </div>
            </div>
            <p class="text-muted">Plan: {{ u.plan }} | Role: {{ u.role }} | Currency: {{ u.defaultCurrency }} | Language: {{ u.language }}</p>
            <p v-if="u.suspended" class="text-xs text-error">{{ t('text.suspended') }}</p>
          </div>
        </div>
        <div v-if="selectedUserDetail" class="mt-3 space-y-2 rounded-lg border border-default p-3 text-sm">
          <p class="font-semibold">{{ selectedUserDetail.fullName }} ({{ selectedUserDetail.email }})</p>
          <p class="text-muted">
            Tx: {{ selectedUserDetail.totalTransactions }} | Active sessions: {{ selectedUserDetail.activeSessions }} | Last tx: {{ selectedUserDetail.lastTransactionDate || '-' }}
          </p>
          <div class="grid gap-2 md:grid-cols-2">
            <USelect
              :model-value="selectedUserDetail.role"
              :items="[{ label: 'USER', value: 'USER' }, { label: 'ADMIN', value: 'ADMIN' }]"
              @update:model-value="onUpdateRole(($event || 'USER') as 'USER' | 'ADMIN')"
            />
            <USelect
              :model-value="selectedUserDetail.plan"
              :items="[{ label: 'FREE', value: 'FREE' }, { label: 'PRO', value: 'PRO' }]"
              @update:model-value="onUpdatePlan(($event || 'FREE') as 'FREE' | 'PRO')"
            />
            <UInput v-model="suspendReason" class="md:col-span-2" :placeholder="t('text.suspension_reason_min')" />
          </div>
          <div class="flex flex-wrap gap-2">
            <UButton size="xs" color="warning" variant="soft" :loading="loadingUserAction" @click="onSuspendUser">{{ t('Suspend') }}</UButton>
            <UButton size="xs" color="success" variant="soft" :loading="loadingUserAction" @click="onReactivateUser">{{ t('Reactivate') }}</UButton>
            <UButton size="xs" color="error" variant="soft" :loading="loadingUserAction" @click="onRevokeSessions">{{ t('text.revoke_sessions') }}</UButton>
          </div>
        </div>
        <div class="mt-3 flex items-center justify-end gap-2">
          <UButton size="xs" color="neutral" variant="soft" :disabled="usersPage <= 0" @click="changeUsersPage(usersPage - 1)">{{ t('Previous') }}</UButton>
          <span class="text-xs text-muted">{{ usersPage + 1 }} / {{ usersTotalPages }}</span>
          <UButton size="xs" color="neutral" variant="soft" :disabled="usersPage + 1 >= usersTotalPages" @click="changeUsersPage(usersPage + 1)">{{ t('Next') }}</UButton>
        </div>
      </UCard>

      <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('Recent Audit Logs') }}</h2></template>
      <div class="mb-3 grid gap-2 md:grid-cols-3">
        <USelect v-model="auditStatus" :items="auditStatusItems" aria-label="Filter audit by status" />
        <UInput v-model="auditAction" :placeholder="t('Action contains')" aria-label="Filter audit by action" />
        <UInput v-model="auditActorEmail" :placeholder="t('Actor email')" aria-label="Filter audit by actor email" />
        <UInput v-model="auditSearch" class="md:col-span-2" :placeholder="t('Search message/target')" aria-label="Search audit logs" />
        <div class="grid gap-2 sm:grid-cols-2">
          <UInput v-model="auditFromDate" type="date" aria-label="Audit from date" />
          <UInput v-model="auditToDate" type="date" aria-label="Audit to date" />
        </div>
      </div>
      <div class="mb-3 flex justify-end">
        <UButton size="xs" color="neutral" variant="soft" icon="i-lucide-download" @click="downloadAuditCsv">
          {{ t('Export CSV') }}
        </UButton>
      </div>
      <AppEmptyState v-if="!auditLogs.length" :title="t('No audit logs')" />
        <div v-else class="space-y-2 text-sm">
          <div v-for="log in auditLogs" :key="log.id" class="rounded-lg border border-default p-2">
            <p class="font-medium">{{ log.action }} ({{ log.status }})</p>
            <p class="text-muted">{{ log.actorEmail || 'system' }} | {{ log.createdAt }}</p>
          </div>
        </div>
      <div class="mt-3 flex items-center justify-end gap-2">
        <UButton size="xs" color="neutral" variant="soft" :disabled="auditPage <= 0" @click="changeAuditPage(auditPage - 1)">{{ t('Previous') }}</UButton>
        <span class="text-xs text-muted">{{ auditPage + 1 }} / {{ auditTotalPages }}</span>
        <UButton size="xs" color="neutral" variant="soft" :disabled="auditPage + 1 >= auditTotalPages" @click="changeAuditPage(auditPage + 1)">{{ t('Next') }}</UButton>
      </div>
      </UCard>
    </div>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('Recent Email Deliveries') }}</h2></template>
      <AppEmptyState v-if="!emailDeliveries.length" :title="t('No email deliveries')" />
      <div v-else class="space-y-2 text-sm">
        <div v-for="mail in emailDeliveries" :key="mail.id" class="rounded-lg border border-default p-2">
          <p class="font-medium">{{ mail.toEmail }} | {{ mail.status }}</p>
          <p class="text-muted">Provider: {{ mail.provider }} | Template: {{ mail.templateKey }} | Attempts: {{ mail.attemptCount }}</p>
        </div>
      </div>
      <div class="mt-3 flex items-center justify-end gap-2">
        <UButton size="xs" color="neutral" variant="soft" :disabled="emailPage <= 0" @click="changeEmailPage(emailPage - 1)">{{ t('Previous') }}</UButton>
        <span class="text-xs text-muted">{{ emailPage + 1 }} / {{ emailTotalPages }}</span>
        <UButton size="xs" color="neutral" variant="soft" :disabled="emailPage + 1 >= emailTotalPages" @click="changeEmailPage(emailPage + 1)">{{ t('Next') }}</UButton>
      </div>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('text.user_360_access_logs') }}</h2></template>
      <div class="mb-3 grid gap-2 md:grid-cols-[1fr_auto]">
        <UInput v-model="user360ActorEmail" :placeholder="t('text.actor_email_filter')" />
        <UButton size="sm" color="neutral" variant="soft" @click="loadAll">{{ t('text.refresh') }}</UButton>
      </div>
      <AppEmptyState v-if="!user360AccessLogs.length" :title="t('text.no_events')" />
      <div v-else class="space-y-2 text-sm">
        <div v-for="log in user360AccessLogs" :key="log.id" class="rounded-lg border border-default p-2">
          <p class="font-medium">{{ log.actorEmail || 'system' }} {{ t('text.viewed_user_360') }}</p>
          <p class="text-muted">{{ log.message || '-' }}</p>
          <p class="text-xs text-muted">{{ log.createdAt }}</p>
        </div>
      </div>
      <div class="mt-3 flex items-center justify-end gap-2">
        <UButton size="xs" color="neutral" variant="soft" :disabled="user360Page <= 0" @click="changeUser360Page(user360Page - 1)">{{ t('text.previous') }}</UButton>
        <span class="text-xs text-muted">{{ user360Page + 1 }} / {{ user360TotalPages }}</span>
        <UButton size="xs" color="neutral" variant="soft" :disabled="user360Page + 1 >= user360TotalPages" @click="changeUser360Page(user360Page + 1)">{{ t('text.next') }}</UButton>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h2 class="text-lg font-semibold">{{ t('Support Inbox') }}</h2>
          <div class="flex flex-wrap items-center gap-2">
            <USelect v-model="supportStatus" class="w-36" :items="supportStatusItems" aria-label="Filter by support status" />
            <USelect v-model="supportPriority" class="w-40" :items="supportPriorityItems" aria-label="Filter by support priority" />
            <UInput v-model="supportAssignedEmail" class="w-52" :placeholder="t('Assigned admin email')" aria-label="Filter by assigned admin email" />
            <UInput v-model="supportSearch" class="w-52" :placeholder="t('Search user/subject')" aria-label="Search support tickets" />
            <UButton size="xs" color="neutral" variant="soft" @click="loadAll">{{ t('Refresh') }}</UButton>
          </div>
        </div>
      </template>
      <AppEmptyState v-if="!supportTickets.length" :title="t('No support tickets')" />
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
          <div class="mt-2 space-y-2 rounded-lg border border-default/70 bg-muted/20 p-2">
            <div
              v-for="message in (ticket.messages || [])"
              :key="message.id"
              class="rounded-lg p-2 text-sm"
              :class="message.internal ? 'border border-dashed border-warning/60 bg-warning/10' : 'bg-muted'"
            >
              <p class="font-medium">
                {{ message.authorRole }}<span v-if="message.authorName"> ({{ message.authorName }})</span>
                <span class="text-xs text-muted"> · {{ new Date(message.createdAt).toLocaleString() }}</span>
              </p>
              <p class="mt-1 whitespace-pre-wrap">{{ message.message }}</p>
            </div>
          </div>
          <div class="mt-2 flex flex-wrap items-center gap-2">
            <UBadge v-if="ticket.slaDueAt" color="neutral" variant="soft">{{ t('SLA') }}: {{ ticket.slaDueAt }}</UBadge>
            <UBadge v-if="ticket.assignedAdminEmail" color="primary" variant="soft">{{ t('Assigned') }}: {{ ticket.assignedAdminEmail }}</UBadge>
            <UBadge v-for="tag in (ticket.tags || [])" :key="tag" color="neutral" variant="outline">{{ tag }}</UBadge>
          </div>
          <div class="mt-3 grid gap-2 md:grid-cols-2">
            <USelect v-model="ensureSupportForm(ticket).status" :items="supportStatusItems.filter(i => i.value !== 'ALL')" aria-label="Update support status" />
            <USelect v-model="ensureSupportForm(ticket).priority" :items="supportPriorityItems.filter(i => i.value !== 'ALL')" aria-label="Update support priority" />
            <UInput v-model="ensureSupportForm(ticket).assignedAdminEmail" placeholder="assigned_admin@email.com" aria-label="Assign support ticket" />
            <UInput v-model="ensureSupportForm(ticket).tagsText" placeholder="tag1, tag2, onboarding" aria-label="Support tags" />
            <UTextarea
              v-model="ensureSupportForm(ticket).publicReply"
              :rows="3"
              class="md:col-span-2"
              :placeholder="t('Public reply visible to user')"
              aria-label="Public support reply"
            />
            <UTextarea
              v-model="ensureSupportForm(ticket).internalNote"
              :rows="3"
              class="md:col-span-2"
              :placeholder="t('Internal note for support team only')"
              aria-label="Internal support note"
            />
            <div class="md:col-span-2 flex justify-end">
              <UButton size="sm" aria-label="Save support ticket changes" @click="saveSupportTicket(ticket)">{{ t('Save') }}</UButton>
            </div>
          </div>
          <div class="mt-3 grid gap-2 md:grid-cols-[1fr_auto_auto]">
            <UInput
              v-model="ensureSupportReplyForm(ticket.id).text"
              :placeholder="t('Reply in ticket thread')"
              :aria-label="`Thread reply for ${ticket.id}`"
              @keydown.enter.prevent="sendSupportReply(ticket)"
            />
            <USwitch v-model="ensureSupportReplyForm(ticket.id).internal" label="Internal" />
            <UButton
              size="sm"
              color="neutral"
              variant="soft"
              :loading="sendingSupportReply === ticket.id"
              :disabled="!ensureSupportReplyForm(ticket.id).text.trim()"
              :aria-label="`Send thread reply for ${ticket.id}`"
              @click="sendSupportReply(ticket)"
            >
              {{ t('Send') }}
            </UButton>
          </div>
        </div>
      </div>
      <div class="mt-3 flex items-center justify-end gap-2">
        <UButton size="xs" color="neutral" variant="soft" :disabled="supportPage <= 0" @click="changeSupportPage(supportPage - 1)">{{ t('Previous') }}</UButton>
        <span class="text-xs text-muted">{{ supportPage + 1 }} / {{ supportTotalPages }}</span>
        <UButton size="xs" color="neutral" variant="soft" :disabled="supportPage + 1 >= supportTotalPages" @click="changeSupportPage(supportPage + 1)">{{ t('Next') }}</UButton>
      </div>
    </UCard>
  </div>
</template>
