<script setup lang="ts">
import type { NotificationPreference, NotificationType } from '~/types/notification'

definePageMeta({ middleware: ['auth'] })

const {
  listNotifications,
  markNotificationRead,
  sendEmail,
  getPreferences,
  updatePreferences,
  listPushSubscriptions,
  unsubscribePush
} = useNotificationApi()
const { t } = useI18n()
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
const browserPermission = ref<NotificationPermission>('default')
const pushSubscriptions = ref<{ id: string; endpoint: string; active: boolean; createdAt: string; updatedAt: string }[]>([])
const { size: offlineQueueSize, flush } = useOfflineSync()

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

const loadPushSubscriptions = async () => {
  pushSubscriptions.value = await listPushSubscriptions()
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
  toast.add({ title: t('text.email_queued'), description: t('Delivery tracking updated in backend.') })
  await load()
}

const savePreferences = async () => {
  savingPrefs.value = true
  try {
    const saved = await updatePreferences({ ...preferences })
    Object.assign(preferences, saved)
    toast.add({ title: t('text.preferences_saved') })
  } finally {
    savingPrefs.value = false
  }
}

await Promise.all([load(), loadPreferences(), loadPushSubscriptions()])

onMounted(() => {
  browserPermission.value = Notification.permission
})

const enableBrowserNotifications = async () => {
  if (!('Notification' in window)) {
    toast.add({ title: t('text.not_supported'), description: t('Browser notifications are not supported in this browser.'), color: 'warning' })
    return
  }
  const permission = await Notification.requestPermission()
  browserPermission.value = permission
  if (permission === 'granted') {
    toast.add({ title: t('text.notifications_enabled') })
    await loadPushSubscriptions()
  }
}

const flushOfflineActions = async () => {
  const sent = await flush()
  toast.add({ title: t('text.offline_queue_synced'), description: t('notifications.queuedActionsSent', { count: sent }) })
}

const disconnectPushSubscription = async (endpoint: string) => {
  await unsubscribePush(endpoint)
  toast.add({ title: t('text.browser_notification_device_disconnected') })
  await loadPushSubscriptions()
}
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

      <USeparator class="my-4" />

      <div class="flex flex-wrap items-center gap-2">
        <UBadge color="neutral" variant="soft">Browser permission: {{ browserPermission }}</UBadge>
        <UBadge color="neutral" variant="soft">Offline queue: {{ offlineQueueSize() }}</UBadge>
        <UBadge color="neutral" variant="soft">Push devices: {{ pushSubscriptions.length }}</UBadge>
        <UButton size="xs" color="neutral" variant="soft" @click="enableBrowserNotifications">Enable browser notifications</UButton>
        <UButton size="xs" color="neutral" variant="soft" @click="flushOfflineActions">Sync queued actions</UButton>
      </div>

      <div v-if="pushSubscriptions.length" class="mt-3 space-y-2">
        <p class="text-sm font-medium">Connected devices</p>
        <div v-for="sub in pushSubscriptions" :key="sub.id" class="flex items-center justify-between gap-2 rounded-lg border border-default/60 px-3 py-2 text-xs">
          <span class="truncate text-muted">{{ sub.endpoint }}</span>
          <UButton size="xs" color="error" variant="soft" @click="disconnectPushSubscription(sub.endpoint)">Disconnect</UButton>
        </div>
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
