<script setup lang="ts">
import type { SupportTicketPriority, SupportTicketStatus } from '~/types/support'

definePageMeta({ middleware: ['auth'] })

useHead({ title: 'Support - FinVista' })

const toast = useToast()
const { getMyTickets, createTicket } = useSupportApi()

const loading = ref(false)
const submitting = ref(false)
const tickets = ref<any[]>([])

const categoryItems = [
  { label: 'Bug report', value: 'BUG' },
  { label: 'Account issue', value: 'ACCOUNT' },
  { label: 'Billing question', value: 'BILLING' },
  { label: 'Feature request', value: 'FEATURE' },
  { label: 'General feedback', value: 'FEEDBACK' }
] as const

const priorityItems = [
  { label: 'Low', value: 'LOW' },
  { label: 'Medium', value: 'MEDIUM' },
  { label: 'High', value: 'HIGH' }
] as const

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
    tickets.value = await getMyTickets()
  } catch (error: any) {
    toast.add({ title: 'Failed to load tickets', description: error?.message || 'Try again', color: 'error' })
  } finally {
    loading.value = false
  }
}

const submitTicket = async () => {
  submitting.value = true
  try {
    const created = await createTicket({
      subject: form.subject.trim(),
      category: form.category,
      priority: form.priority,
      message: form.message.trim()
    })
    tickets.value = [created, ...tickets.value]
    form.subject = ''
    form.category = 'BUG'
    form.priority = 'MEDIUM'
    form.message = ''
    toast.add({ title: 'Support ticket submitted' })
  } catch (error: any) {
    toast.add({ title: 'Submit failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    submitting.value = false
  }
}

await loadTickets()
</script>

<template>
  <div class="mx-auto max-w-4xl space-y-4">
    <UCard>
      <template #header><h1 class="text-2xl font-semibold">Support</h1></template>
      <div class="grid gap-3 md:grid-cols-2">
        <UInput v-model="form.subject" placeholder="Subject" />
        <div class="grid gap-3 sm:grid-cols-2">
          <USelect v-model="form.category" :items="categoryItems" />
          <USelect v-model="form.priority" :items="priorityItems" />
        </div>
        <UTextarea
          v-model="form.message"
          class="md:col-span-2"
          :rows="6"
          placeholder="Describe your issue or feedback. Include steps and screenshots link if relevant."
        />
        <div class="md:col-span-2 flex justify-end">
          <UButton :loading="submitting" @click="submitTicket">Submit ticket</UButton>
        </div>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between gap-2">
          <h2 class="text-lg font-semibold">My Tickets</h2>
          <UButton size="xs" color="neutral" variant="soft" :loading="loading" @click="loadTickets">Refresh</UButton>
        </div>
      </template>
      <AppEmptyState v-if="!tickets.length" title="No tickets yet" description="Submit a ticket and track status here." />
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
          <p class="mt-2 whitespace-pre-wrap text-sm text-muted">{{ ticket.message }}</p>
          <p v-if="ticket.adminNote" class="mt-2 rounded-lg bg-muted px-2 py-1 text-sm">
            <span class="font-medium">Admin note:</span> {{ ticket.adminNote }}
          </p>
          <p class="mt-2 text-xs text-muted">Created: {{ ticket.createdAt }}</p>
        </div>
      </div>
    </UCard>
  </div>
</template>
