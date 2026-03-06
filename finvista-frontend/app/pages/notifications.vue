<script setup lang="ts">
import type { NotificationPreference, NotificationType } from '~/types/notification'

definePageMeta({ middleware: ['auth'] })

const { listNotifications, markNotificationRead, sendEmail, getPreferences, updatePreferences } = useNotificationApi()
const toast = useToast()
const items = ref<any[]>([])
const loading = ref(false)
const filterType = ref<NotificationType | 'ALL'>('ALL')
const unreadOnly = ref(false)
const savingPrefs = ref(false)
const form = reactive({
  toEmail: '',
  subject: '',
  body: ''
})
const preferences = reactive<NotificationPreference>({
  budgetAlertEmail: false,
  savingsGoalEmail: false,
  recurringEmail: false,
  systemEmail: false
})

const load = async () => {
  loading.value = true
  try {
    items.value = await listNotifications({ type: filterType.value, unreadOnly: unreadOnly.value })
  } finally {
    loading.value = false
  }
}

const loadPreferences = async () => {
  const data = await getPreferences()
  Object.assign(preferences, data)
}

const markRead = async (id: string) => {
  await markNotificationRead(id)
  await load()
}

const sendManualEmail = async () => {
  await sendEmail(form.toEmail.trim(), form.subject.trim(), form.body.trim())
  form.toEmail = ''
  form.subject = ''
  form.body = ''
  toast.add({ title: 'Email queued', description: 'Delivery tracking updated in backend.' })
  await load()
}

const savePreferences = async () => {
  savingPrefs.value = true
  try {
    const saved = await updatePreferences({ ...preferences })
    Object.assign(preferences, saved)
    toast.add({ title: 'Preferences saved' })
  } finally {
    savingPrefs.value = false
  }
}

await Promise.all([load(), loadPreferences()])
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header><h1 class="text-xl font-semibold">Notifications</h1></template>

      <div class="grid gap-3 md:grid-cols-4">
        <UInput v-model="form.toEmail" placeholder="Email" />
        <UInput v-model="form.subject" placeholder="Subject" />
        <UInput v-model="form.body" placeholder="Body" />
        <UButton @click="sendManualEmail">Send Email</UButton>
      </div>

      <USeparator class="my-4" />

      <div class="grid gap-2 md:grid-cols-4">
        <USwitch v-model="preferences.budgetAlertEmail" label="Budget alert emails" />
        <USwitch v-model="preferences.savingsGoalEmail" label="Savings goal emails" />
        <USwitch v-model="preferences.recurringEmail" label="Recurring emails" />
        <USwitch v-model="preferences.systemEmail" label="System emails" />
      </div>
      <div class="mt-3">
        <UButton size="sm" color="neutral" variant="soft" :loading="savingPrefs" @click="savePreferences">Save preferences</UButton>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <h2 class="text-lg font-semibold">In-app feed</h2>
          <USelect
            v-model="filterType"
            :items="[
              { label: 'All', value: 'ALL' },
              { label: 'Budget', value: 'BUDGET_ALERT' },
              { label: 'Recurring', value: 'RECURRING_APPLIED' },
              { label: 'Goals', value: 'SAVINGS_GOAL' },
              { label: 'System', value: 'SYSTEM' },
              { label: 'Email', value: 'EMAIL' }
            ]"
            class="w-44"
            @update:model-value="load"
          />
          <USwitch v-model="unreadOnly" label="Unread only" @update:model-value="load" />
          <UButton size="xs" color="neutral" variant="soft" @click="load">Refresh</UButton>
        </div>
      </template>

      <AppLoadingState v-if="loading" />
      <AppEmptyState v-else-if="!items.length" title="No notifications" description="Try changing filters or wait for new events." />
      <div v-else class="space-y-2">
        <div v-for="n in items" :key="n.id" class="rounded-xl border border-default p-3">
          <div class="flex items-center justify-between gap-2">
            <p class="font-medium">{{ n.title }}</p>
            <UBadge :color="n.readAt ? 'neutral' : 'warning'" variant="soft">{{ n.type }}</UBadge>
          </div>
          <p class="text-sm text-muted">{{ n.message }}</p>
          <div class="mt-2 flex justify-end">
            <UButton v-if="!n.readAt" size="xs" variant="soft" @click="markRead(n.id)">Mark read</UButton>
          </div>
        </div>
      </div>
    </UCard>
  </div>
</template>
