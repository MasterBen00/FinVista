<script setup lang="ts">
import type { SupportTicketPriority, SupportTicketStatus } from '~/types/support'

definePageMeta({ middleware: ['auth'] })

const { t } = useI18n()
useHead({ title: `${t('Support')} - FinVista` })

const toast = useToast()
const { getMyTickets, createTicket, addUserMessage, rateTicket } = useSupportApi()
const { track } = useAnalytics()

const loading = ref(false)
const submitting = ref(false)
const tickets = ref<any[]>([])
const page = ref(0)
const totalPages = ref(1)
const statusFilter = ref<SupportTicketStatus | 'ALL'>('ALL')
const search = ref('')
const replyDraft = reactive<Record<string, string>>({})
const satisfactionDraft = reactive<Record<string, { rating: number; note: string }>>({})
const sendingReply = ref<string | null>(null)
const sendingRating = ref<string | null>(null)

const categoryItems = [
  { label: t('Bug report'), value: 'BUG' },
  { label: t('Account issue'), value: 'ACCOUNT' },
  { label: t('Billing question'), value: 'BILLING' },
  { label: t('Feature request'), value: 'FEATURE' },
  { label: t('General feedback'), value: 'FEEDBACK' }
] as const

const priorityItems = [
  { label: t('Low'), value: 'LOW' },
  { label: t('Medium'), value: 'MEDIUM' },
  { label: t('High'), value: 'HIGH' }
] as const

const ratingItems = [1, 2, 3, 4, 5].map((value) => ({ label: `${value} ⭐`, value }))

const statusColor = (status: SupportTicketStatus) => {
  if (status === 'OPEN') return 'warning'
  if (status === 'IN_PROGRESS') return 'primary'
  if (status === 'RESOLVED') return 'success'
  return 'neutral'
}

const form = reactive({
  subject: '',
  category: 'BUG',
  priority: 'MEDIUM' as SupportTicketPriority,
  message: ''
})

const loadTickets = async () => {
  loading.value = true
  try {
    const response = await getMyTickets({
      status: statusFilter.value === 'ALL' ? undefined : statusFilter.value,
      search: search.value.trim() || undefined,
      page: page.value,
      size: 10
    })
    tickets.value = response.items
    totalPages.value = Math.max(1, response.totalPages || 1)
  } catch (error: any) {
    toast.add({ title: t('Failed to load tickets'), description: error?.message || t('Try again'), color: 'error' })
  } finally {
    loading.value = false
  }
}

const applyFilters = async () => {
  page.value = 0
  await loadTickets()
}

const previousPage = async () => {
  if (page.value <= 0) return
  page.value -= 1
  await loadTickets()
}

const nextPage = async () => {
  if (page.value + 1 >= totalPages.value) return
  page.value += 1
  await loadTickets()
}

const submitTicket = async () => {
  if (!form.subject.trim() || form.message.trim().length < 10) {
    toast.add({ title: t('Validation error'), description: t('Subject and message are required.'), color: 'warning' })
    return
  }
  submitting.value = true
  try {
    const created = await createTicket({
      subject: form.subject.trim(),
      category: form.category,
      priority: form.priority,
      message: form.message.trim()
    })
    await track('support_ticket_created', { category: form.category, priority: form.priority })
    tickets.value = [created, ...tickets.value]
    form.subject = ''
    form.category = 'BUG'
    form.priority = 'MEDIUM'
    form.message = ''
    toast.add({ title: t('Support ticket submitted') })
  } catch (error: any) {
    toast.add({ title: t('Submit failed'), description: error?.message || t('Try again'), color: 'error' })
  } finally {
    submitting.value = false
  }
}

const sendReply = async (ticketId: string) => {
  const message = (replyDraft[ticketId] || '').trim()
  if (!message) return
  sendingReply.value = ticketId
  try {
    const updated = await addUserMessage(ticketId, { message })
    const idx = tickets.value.findIndex((item: any) => item.id === ticketId)
    if (idx >= 0) tickets.value[idx] = updated
    replyDraft[ticketId] = ''
    toast.add({ title: t('Reply sent') })
  } catch (error: any) {
    toast.add({ title: t('Reply failed'), description: error?.message || t('Try again'), color: 'error' })
  } finally {
    sendingReply.value = null
  }
}

const submitSatisfaction = async (ticket: any) => {
  const state = satisfactionDraft[ticket.id] || { rating: 5, note: '' }
  sendingRating.value = ticket.id
  try {
    const updated = await rateTicket(ticket.id, {
      rating: state.rating,
      note: state.note.trim() || undefined
    })
    const idx = tickets.value.findIndex((item: any) => item.id === ticket.id)
    if (idx >= 0) tickets.value[idx] = updated
    toast.add({ title: t('Rating submitted') })
  } catch (error: any) {
    toast.add({ title: t('Rating failed'), description: error?.message || t('Try again'), color: 'error' })
  } finally {
    sendingRating.value = null
  }
}

const canRate = (ticket: any) => (ticket.status === 'RESOLVED' || ticket.status === 'CLOSED') && !ticket.satisfactionRating

await loadTickets()
</script>

<template>
  <div class="mx-auto max-w-5xl space-y-4">
    <UCard>
      <template #header><h1 class="text-2xl font-semibold">{{ t('Support') }}</h1></template>
      <div class="mb-3 flex justify-end">
        <UButton color="neutral" variant="soft" to="/faq">FAQ</UButton>
      </div>
      <div class="grid gap-3 md:grid-cols-2">
        <UInput v-model="form.subject" :placeholder="t('Subject')" aria-label="Support ticket subject" />
        <div class="grid gap-3 sm:grid-cols-2">
          <USelect v-model="form.category" :items="categoryItems" aria-label="Support ticket category" />
          <USelect v-model="form.priority" :items="priorityItems" aria-label="Support ticket priority" />
        </div>
        <UTextarea
          v-model="form.message"
          class="md:col-span-2"
          :rows="6"
          :placeholder="t('Describe your issue or feedback. Include steps and screenshots link if relevant.')"
          aria-label="Support ticket message"
        />
        <div class="md:col-span-2 flex justify-end">
          <UButton :loading="submitting" aria-label="Submit support ticket" @click="submitTicket">{{ t('Submit ticket') }}</UButton>
        </div>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between gap-2">
          <h2 class="text-lg font-semibold">{{ t('My Tickets') }}</h2>
          <UButton size="xs" color="neutral" variant="soft" :loading="loading" @click="loadTickets">{{ t('Refresh') }}</UButton>
        </div>
      </template>
      <div class="mb-3 grid gap-2 md:grid-cols-3">
        <USelect
          v-model="statusFilter"
          :items="[
            { label: t('All'), value: 'ALL' },
            { label: t('Open'), value: 'OPEN' },
            { label: t('In Progress'), value: 'IN_PROGRESS' },
            { label: t('Resolved'), value: 'RESOLVED' },
            { label: t('Closed'), value: 'CLOSED' }
          ]"
          aria-label="Filter support tickets by status"
        />
        <UInput
          v-model="search"
          :placeholder="t('Search subject, category, or message')"
          aria-label="Search my support tickets"
          @keydown.enter.prevent="applyFilters"
        />
        <UButton color="neutral" variant="soft" @click="applyFilters">{{ t('Apply filters') }}</UButton>
      </div>
      <AppEmptyState v-if="!tickets.length" :title="t('No tickets yet')" :description="t('Submit a ticket and track status here.')" />
      <div v-else class="space-y-3">
        <div v-for="ticket in tickets" :key="ticket.id" class="rounded-xl border border-default p-3">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <p class="font-medium">{{ ticket.subject }}</p>
            <div class="flex items-center gap-2">
              <UBadge variant="soft">{{ ticket.category }}</UBadge>
              <UBadge :color="statusColor(ticket.status)" variant="soft">{{ ticket.status }}</UBadge>
              <UBadge color="neutral" variant="outline">{{ ticket.priority }}</UBadge>
            </div>
          </div>
          <div class="mt-2 space-y-2 rounded-lg border border-default/70 bg-muted/20 p-2">
            <div
              v-for="message in (ticket.messages || [])"
              :key="message.id"
              class="rounded-lg p-2 text-sm"
              :class="message.authorRole === 'USER' ? 'bg-primary/10' : 'bg-muted'"
            >
              <p class="font-medium">
                {{ message.authorRole === 'USER' ? t('You') : t('Support') }}
                <span class="text-xs text-muted">· {{ new Date(message.createdAt).toLocaleString() }}</span>
              </p>
              <p class="mt-1 whitespace-pre-wrap">{{ message.message }}</p>
            </div>
          </div>
          <div class="mt-2 text-xs text-muted">
            <p>{{ t('Created') }}: {{ new Date(ticket.createdAt).toLocaleString() }}</p>
            <p v-if="ticket.assignedAdminEmail">{{ t('Assigned') }}: {{ ticket.assignedAdminEmail }}</p>
            <p v-if="ticket.firstResponseAt">{{ t('First response') }}: {{ new Date(ticket.firstResponseAt).toLocaleString() }}</p>
            <p v-if="ticket.slaDueAt">{{ t('SLA due') }}: {{ new Date(ticket.slaDueAt).toLocaleString() }}</p>
          </div>
          <div class="mt-3 grid gap-2 md:grid-cols-[1fr_auto]">
            <UInput
              v-model="replyDraft[ticket.id]"
              :placeholder="t('Add a reply...')"
              :aria-label="`Reply to ticket ${ticket.id}`"
              @keydown.enter.prevent="sendReply(ticket.id)"
            />
            <UButton
              color="neutral"
              variant="soft"
              :loading="sendingReply === ticket.id"
              :disabled="!replyDraft[ticket.id]?.trim()"
              :aria-label="`Send reply for ticket ${ticket.id}`"
              @click="sendReply(ticket.id)"
            >
              {{ t('Send reply') }}
            </UButton>
          </div>
          <div v-if="canRate(ticket)" class="mt-3 rounded-lg border border-default/70 p-2">
            <p class="text-sm font-medium">{{ t('Rate support experience') }}</p>
            <div class="mt-2 grid gap-2 md:grid-cols-[12rem_1fr_auto]">
              <USelect
                v-model="(satisfactionDraft[ticket.id] ||= { rating: 5, note: '' }).rating"
                :items="ratingItems"
                aria-label="Support satisfaction rating"
              />
              <UInput
                v-model="(satisfactionDraft[ticket.id] ||= { rating: 5, note: '' }).note"
                :placeholder="t('Optional feedback note')"
                aria-label="Support satisfaction note"
              />
              <UButton
                :loading="sendingRating === ticket.id"
                :aria-label="`Submit satisfaction for ticket ${ticket.id}`"
                @click="submitSatisfaction(ticket)"
              >
                {{ t('Submit') }}
              </UButton>
            </div>
          </div>
          <p v-else-if="ticket.satisfactionRating" class="mt-2 text-sm text-muted">
            {{ t('Your rating') }}: {{ ticket.satisfactionRating }} ⭐
          </p>
        </div>
      </div>
      <div class="mt-3 flex items-center justify-end gap-2">
        <UButton size="xs" color="neutral" variant="soft" :disabled="page <= 0" @click="previousPage">{{ t('Previous') }}</UButton>
        <span class="text-xs text-muted">{{ page + 1 }} / {{ totalPages }}</span>
        <UButton size="xs" color="neutral" variant="soft" :disabled="page + 1 >= totalPages" @click="nextPage">{{ t('Next') }}</UButton>
      </div>
    </UCard>
  </div>
</template>
