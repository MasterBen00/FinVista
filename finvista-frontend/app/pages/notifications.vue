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
const { size: offlineQueueSize, failedSize: offlineFailedSize, listFailed, requeueFailed, clearFailed, flush } = useOfflineSync()
const failedItems = computed(() => listFailed())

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

const retryFailedAction = (id: string) => {
  requeueFailed(id)
  toast.add({ title: t('text.retry_queued') })
}

const clearFailedActions = () => {
  clearFailed()
  toast.add({ title: t('text.failed_queue_cleared') })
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
      <template #header><h1 class="text-xl font-semibold">{{ t('text.notifications') }}</h1></template>

      <div class="grid gap-3 md:grid-cols-4">
        <UInput v-model="form.toEmail" :placeholder="t('text.email')" />
        <UInput v-model="form.subject" :placeholder="t('text.subject')" />
        <UInput v-model="form.body" :placeholder="t('text.body')" />
        <UButton @click="sendManualEmail">{{ t('text.send_email') }}</UButton>
      </div>

      <USeparator class="my-4" />

      <div class="grid gap-2 md:grid-cols-4">
        <USwitch v-model="preferences.budgetAlertEmail" :label="t('text.budget_alert_emails')" />
        <USwitch v-model="preferences.savingsGoalEmail" :label="t('text.savings_goal_emails')" />
        <USwitch v-model="preferences.recurringEmail" :label="t('text.recurring_emails')" />
        <USwitch v-model="preferences.systemEmail" :label="t('text.system_emails')" />
      </div>
      <div class="mt-3">
        <UButton size="sm" color="neutral" variant="soft" :loading="savingPrefs" @click="savePreferences">{{ t('text.save_preferences') }}</UButton>
      </div>

      <USeparator class="my-4" />

      <div class="flex flex-wrap items-center gap-2">
        <UBadge color="neutral" variant="soft">{{ t('text.browser_permission') }}: {{ browserPermission }}</UBadge>
        <UBadge color="neutral" variant="soft">{{ t('text.offline_queue') }}: {{ offlineQueueSize() }}</UBadge>
        <UBadge color="warning" variant="soft">{{ t('text.failed_queue') }}: {{ offlineFailedSize() }}</UBadge>
        <UBadge color="neutral" variant="soft">{{ t('text.push_devices') }}: {{ pushSubscriptions.length }}</UBadge>
        <UButton size="xs" color="neutral" variant="soft" @click="enableBrowserNotifications">{{ t('text.enable_browser_notifications') }}</UButton>
        <UButton size="xs" color="neutral" variant="soft" @click="flushOfflineActions">{{ t('text.sync_queued_actions') }}</UButton>
      </div>

      <div v-if="failedItems.length" class="mt-3 space-y-2 rounded-lg border border-warning/40 bg-warning/10 p-3">
        <div class="flex items-center justify-between gap-2">
          <p class="text-sm font-medium">{{ t('text.failed_offline_actions') }}</p>
          <UButton size="xs" color="warning" variant="soft" @click="clearFailedActions">{{ t('text.clear') }}</UButton>
        </div>
        <div class="max-h-48 space-y-2 overflow-y-auto">
          <div
            v-for="item in failedItems"
            :key="item.id"
            class="flex items-center justify-between gap-2 rounded-md border border-default/60 bg-default/80 px-2 py-1 text-xs"
          >
            <div class="min-w-0">
              <p class="truncate font-medium">{{ item.method }} {{ item.path }}</p>
              <p class="truncate text-muted">{{ item.lastError || t('text.sync_failed') }}</p>
            </div>
            <UButton size="xs" color="neutral" variant="soft" @click="retryFailedAction(item.id)">{{ t('text.retry') }}</UButton>
          </div>
        </div>
      </div>

      <div v-if="pushSubscriptions.length" class="mt-3 space-y-2">
        <p class="text-sm font-medium">{{ t('text.connected_devices') }}</p>
        <div v-for="sub in pushSubscriptions" :key="sub.id" class="flex items-center justify-between gap-2 rounded-lg border border-default/60 px-3 py-2 text-xs">
          <span class="truncate text-muted">{{ sub.endpoint }}</span>
          <UButton size="xs" color="error" variant="soft" @click="disconnectPushSubscription(sub.endpoint)">{{ t('text.disconnect') }}</UButton>
        </div>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <h2 class="text-lg font-semibold">{{ t('text.in_app_feed') }}</h2>
          <USelect
            v-model="filterType"
            :items="[
              { label: t('text.all'), value: 'ALL' },
              { label: t('text.budget'), value: 'BUDGET_ALERT' },
              { label: t('text.recurring'), value: 'RECURRING_APPLIED' },
              { label: t('text.goals'), value: 'SAVINGS_GOAL' },
              { label: t('text.system'), value: 'SYSTEM' },
              { label: t('text.email'), value: 'EMAIL' }
            ]"
            class="w-44"
            @update:model-value="load"
          />
          <USwitch v-model="unreadOnly" :label="t('text.unread_only')" @update:model-value="load" />
          <UButton size="xs" color="neutral" variant="soft" @click="load">{{ t('text.refresh') }}</UButton>
        </div>
      </template>

      <AppLoadingState v-if="loading" />
      <AppEmptyState v-else-if="!items.length" :title="t('text.no_notifications')" :description="t('text.try_changing_filters_or_wait')" />
      <div v-else class="space-y-2">
        <div v-for="n in items" :key="n.id" class="rounded-xl border border-default p-3">
          <div class="flex items-center justify-between gap-2">
            <p class="font-medium">{{ n.title }}</p>
            <UBadge :color="n.readAt ? 'neutral' : 'warning'" variant="soft">{{ n.type }}</UBadge>
          </div>
          <p class="text-sm text-muted">{{ n.message }}</p>
          <div class="mt-2 flex justify-end">
            <UButton v-if="!n.readAt" size="xs" variant="soft" @click="markRead(n.id)">{{ t('text.mark_read') }}</UButton>
          </div>
        </div>
      </div>
    </UCard>
  </div>
</template>
