<script setup lang="ts">
definePageMeta({ middleware: ['auth', 'admin'] })

const route = useRoute()
const toast = useToast()
const { t } = useI18n()
const { getUser360 } = useAdminApi()

const loading = ref(false)
const purpose = ref('')
const user360 = ref<any | null>(null)

const userId = computed(() => String(route.params.id || ''))

const loadOverview = async () => {
  const reason = purpose.value.trim()
  if (reason.length < 10) {
    toast.add({ title: t('text.purpose_required'), description: t('text.purpose_min_length'), color: 'warning' })
    return
  }
  loading.value = true
  try {
    user360.value = await getUser360(userId.value, reason)
  } catch (error: any) {
    toast.add({ title: t('text.failed_to_load_user_360'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="mx-auto w-full max-w-5xl space-y-6">
    <UCard>
      <template #header>
        <div class="flex items-center justify-between gap-2">
          <h1 class="text-2xl font-semibold">{{ t('text.user_360') }}</h1>
          <UButton color="neutral" variant="soft" to="/admin">{{ t('text.back_to_admin') }}</UButton>
        </div>
      </template>
      <UAlert
        color="info"
        variant="soft"
        :title="t('text.privacy_safe_admin_access')"
        :description="t('text.user_360_privacy_description')"
      />
      <div class="mt-3 grid gap-3 md:grid-cols-[1fr_auto]">
        <UInput v-model="purpose" :placeholder="t('text.user_360_purpose_placeholder')" />
        <UButton :loading="loading" @click="loadOverview">{{ t('text.load_user_360') }}</UButton>
      </div>
    </UCard>

    <template v-if="user360">
      <div class="grid gap-4 md:grid-cols-4">
        <UCard>
          <p class="text-xs text-muted">{{ t('text.user') }}</p>
          <p class="font-semibold">{{ user360.fullName }}</p>
          <p class="text-sm text-muted">{{ user360.maskedEmail }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">{{ t('text.role_plan') }}</p>
          <p class="font-semibold">{{ user360.role }} / {{ user360.plan }}</p>
          <p class="text-sm text-muted">{{ t('text.joined') }}: {{ new Date(user360.createdAt).toLocaleDateString() }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">{{ t('text.security') }}</p>
          <p class="font-semibold">{{ t('text.active_sessions') }}: {{ user360.activeSessions }}</p>
          <p class="text-sm text-muted">{{ t('text.total_sessions') }}: {{ user360.totalSessions }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">{{ t('text.support') }}</p>
          <p class="font-semibold">{{ user360.unresolvedSupportTicketCount }} {{ t('text.unresolved') }}</p>
          <p class="text-sm text-muted">{{ user360.supportTicketCount }} {{ t('text.total_tickets') }}</p>
        </UCard>
      </div>

      <div class="grid gap-4 md:grid-cols-2">
        <UCard>
          <template #header><h2 class="text-lg font-semibold">{{ t('text.activity_snapshot') }}</h2></template>
          <div class="space-y-2 text-sm">
            <p>{{ t('text.transactions') }}: <span class="font-medium">{{ user360.totalTransactions }}</span></p>
            <p>{{ t('text.last_transaction') }}: <span class="font-medium">{{ user360.lastTransactionDate || '-' }}</span></p>
            <p>{{ t('text.suspended') }}: <span class="font-medium">{{ user360.suspended ? t('text.yes') : t('text.no') }}</span></p>
          </div>
        </UCard>

        <UCard>
          <template #header><h2 class="text-lg font-semibold">{{ t('text.preferences') }}</h2></template>
          <div class="space-y-2 text-sm">
            <p>{{ t('text.currency') }}: <span class="font-medium">{{ user360.defaultCurrency }}</span></p>
            <p>{{ t('text.language') }}: <span class="font-medium">{{ user360.language }}</span></p>
            <p>{{ t('text.timezone') }}: <span class="font-medium">{{ user360.timezone }}</span></p>
            <p>{{ t('text.weekly_summary') }}: <span class="font-medium">{{ user360.weeklySummaryEmailEnabled ? t('text.enabled') : t('text.disabled') }}</span></p>
            <p>{{ t('text.nudge_opt_in') }}: <span class="font-medium">{{ user360.nudgeOptIn ? t('text.enabled') : t('text.disabled') }}</span></p>
          </div>
        </UCard>
      </div>

      <UCard>
        <template #header><h2 class="text-lg font-semibold">{{ t('text.recent_user_timeline') }}</h2></template>
        <AppEmptyState v-if="!user360.recentEvents?.length" :title="t('text.no_events')" />
        <div v-else class="space-y-2 text-sm">
          <div v-for="eventItem in user360.recentEvents" :key="`${eventItem.createdAt}-${eventItem.action}`" class="rounded-lg border border-default p-2">
            <div class="flex items-center justify-between gap-2">
              <p class="font-medium">{{ eventItem.action }}</p>
              <UBadge :color="eventItem.status === 'SUCCESS' ? 'success' : 'error'" variant="soft">{{ eventItem.status }}</UBadge>
            </div>
            <p class="text-muted">{{ eventItem.message || t('text.no_message') }}</p>
            <p class="text-xs text-muted">{{ new Date(eventItem.createdAt).toLocaleString() }}</p>
          </div>
        </div>
      </UCard>
    </template>
  </div>
</template>
