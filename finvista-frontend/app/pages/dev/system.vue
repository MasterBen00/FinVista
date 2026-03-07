<script setup lang="ts">
import type { InsightStatus } from '~/types/insight'
import type { CurrencySyncStatus, OpsReadinessStatus, RetentionStatus } from '~/types/system'
import type { AdminPlanPolicy } from '~/composables/usePlanAdminApi'

definePageMeta({ middleware: ['auth', 'admin'] })

const toast = useToast()
const { t } = useI18n()
const authStore = useAuthStore()
const { getInsightStatus } = useInsightApi()
const { getCurrencySyncStatus, getRetentionStatus, getOpsReadiness } = useSystemApi()
const { getPolicy, updatePolicy } = usePlanAdminApi()

const loading = ref(false)
const planLoading = ref(false)
const insightStatus = ref<InsightStatus | null>(null)
const currencyStatus = ref<CurrencySyncStatus | null>(null)
const retentionStatus = ref<RetentionStatus | null>(null)
const opsReadiness = ref<OpsReadinessStatus | null>(null)
const policy = ref<AdminPlanPolicy | null>(null)

const admin = reactive({
  targetEmail: '',
  planOverride: 'PRO' as 'FREE' | 'PRO',
  aiInsightsEnabled: true,
  advancedReportsEnabled: true,
  familySharingEnabled: true,
  aiDailyLimit: 300,
  clearOverride: false
})

const loadStatus = async () => {
  loading.value = true
  try {
    const [insight, currency, retention, readiness] = await Promise.all([
      getInsightStatus(),
      getCurrencySyncStatus(),
      getRetentionStatus(),
      getOpsReadiness()
    ])
    insightStatus.value = insight
    currencyStatus.value = currency
    retentionStatus.value = retention
    opsReadiness.value = readiness
  } catch (error: any) {
    toast.add({ title: t('Failed to load system status'), description: error?.message || t('Try again'), color: 'error' })
  } finally {
    loading.value = false
  }
}

const loadPolicy = async () => {
  if (!admin.targetEmail.trim()) return
  planLoading.value = true
  try {
    policy.value = await getPolicy(admin.targetEmail.trim())
  } catch (error: any) {
    toast.add({ title: t('Failed to load plan policy'), description: error?.message || t('Check target email'), color: 'error' })
  } finally {
    planLoading.value = false
  }
}

const savePolicy = async () => {
  if (!admin.targetEmail.trim()) return
  planLoading.value = true
  try {
    policy.value = await updatePolicy({
      email: admin.targetEmail.trim(),
      planOverride: admin.clearOverride ? null : admin.planOverride,
      aiInsightsEnabled: admin.clearOverride ? null : admin.aiInsightsEnabled,
      advancedReportsEnabled: admin.clearOverride ? null : admin.advancedReportsEnabled,
      familySharingEnabled: admin.clearOverride ? null : admin.familySharingEnabled,
      aiDailyLimit: admin.clearOverride ? null : Number(admin.aiDailyLimit),
      clearOverride: admin.clearOverride
    })
    toast.add({ title: t('Plan override saved') })
  } catch (error: any) {
    toast.add({ title: t('Failed to save plan override'), description: error?.message || t('Try again'), color: 'error' })
  } finally {
    planLoading.value = false
  }
}

await Promise.all([authStore.fetchMe(), loadStatus()])
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header>
        <div class="flex items-center justify-between">
          <h1 class="text-xl font-semibold">{{ t('System Debug') }}</h1>
          <UButton size="sm" color="neutral" variant="soft" :loading="loading" @click="loadStatus">{{ t('Refresh') }}</UButton>
        </div>
      </template>
      <p class="text-sm text-muted">{{ t('Operational view for AI, currency sync, retention policy, and admin plan overrides.') }}</p>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('Ops Readiness') }}</h2></template>
      <div v-if="opsReadiness" class="grid gap-2 text-sm md:grid-cols-2">
        <p>Environment: <span class="font-medium">{{ opsReadiness.environment || '-' }}</span></p>
        <p>Release: <span class="font-medium">{{ opsReadiness.release || '-' }}</span></p>
        <p>Alerts enabled: <span class="font-medium">{{ opsReadiness.alertsEnabled ? 'Yes' : 'No' }}</span></p>
        <p>Admin emails configured: <span class="font-medium">{{ opsReadiness.adminEmailsConfigured ? 'Yes' : 'No' }}</span></p>
        <p>Slack webhook configured: <span class="font-medium">{{ opsReadiness.slackWebhookConfigured ? 'Yes' : 'No' }}</span></p>
        <p>Auth refresh failures (last hour): <span class="font-medium">{{ opsReadiness.authRefreshFailuresLastHour }}</span></p>
        <p>Auth refresh success (last hour): <span class="font-medium">{{ opsReadiness.authRefreshSuccessLastHour }}</span></p>
      </div>
    </UCard>

    <div class="grid gap-4 md:grid-cols-2">
      <UCard>
        <template #header><h2 class="text-lg font-semibold">{{ t('AI Insights Provider') }}</h2></template>
        <div v-if="insightStatus" class="space-y-2 text-sm">
          <p>{{ t('Configured provider') }}: <span class="font-medium">{{ insightStatus.configuredProvider }}</span></p>
          <p>{{ t('Active provider') }}: <span class="font-medium">{{ insightStatus.activeProvider }}</span></p>
          <p>{{ t('Failover order') }}: <span class="font-medium">{{ insightStatus.failoverOrder.join(' -> ') }}</span></p>
          <p>Plan: <span class="font-medium">{{ insightStatus.plan }}</span></p>
          <p>Last success: <span class="font-medium">{{ insightStatus.lastSuccessAt || '-' }}</span></p>
          <p>Last error: <span class="font-medium">{{ insightStatus.lastError || '-' }}</span></p>
        </div>
      </UCard>

      <UCard>
        <template #header><h2 class="text-lg font-semibold">{{ t('Currency Sync') }}</h2></template>
        <div v-if="currencyStatus" class="space-y-2 text-sm">
          <p>Enabled: <span class="font-medium">{{ currencyStatus.enabled ? 'Yes' : 'No' }}</span></p>
          <p>Provider URL: <span class="font-medium">{{ currencyStatus.providerBaseUrl }}</span></p>
          <p>Base currency: <span class="font-medium">{{ currencyStatus.baseCurrency }}</span></p>
          <p>Last rate date: <span class="font-medium">{{ currencyStatus.lastRateDate || '-' }}</span></p>
          <p>Last successful sync: <span class="font-medium">{{ currencyStatus.lastSuccessfulSyncAt || '-' }}</span></p>
          <p>Last error: <span class="font-medium">{{ currencyStatus.lastError || '-' }}</span></p>
        </div>
      </UCard>
    </div>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('Retention and Backup Policy') }}</h2></template>
      <div v-if="retentionStatus" class="grid gap-2 text-sm md:grid-cols-2">
        <p>Audit log retention: <span class="font-medium">{{ retentionStatus.auditLogRetentionDays }} days</span></p>
        <p>Webhook retention: <span class="font-medium">{{ retentionStatus.webhookRetentionDays }} days</span></p>
        <p>Email delivery retention: <span class="font-medium">{{ retentionStatus.emailDeliveryRetentionDays }} days</span></p>
        <p>Password reset retention: <span class="font-medium">{{ retentionStatus.passwordResetRetentionDays }} days</span></p>
        <p class="md:col-span-2">Backup policy: <span class="font-medium">{{ retentionStatus.backupPolicy }}</span></p>
      </div>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('Admin Plan Override') }}</h2></template>
      <div class="grid gap-3 md:grid-cols-1">
        <UInput v-model="admin.targetEmail" :placeholder="t('Target user email')" />
      </div>

      <div class="mt-3 grid gap-2 md:grid-cols-5">
        <USelect v-model="admin.planOverride" :items="[{ label: 'PRO', value: 'PRO' }, { label: 'FREE', value: 'FREE' }]" />
        <USwitch v-model="admin.aiInsightsEnabled" label="AI" />
        <USwitch v-model="admin.advancedReportsEnabled" label="Reports" />
        <USwitch v-model="admin.familySharingEnabled" label="Family" />
        <UInput v-model.number="admin.aiDailyLimit" type="number" min="0" :placeholder="t('AI daily limit')" />
      </div>

      <div class="mt-3 flex flex-wrap items-center gap-3">
        <USwitch v-model="admin.clearOverride" label="Clear override" />
        <UButton size="sm" color="neutral" variant="soft" :loading="planLoading" @click="loadPolicy">{{ t('Load policy') }}</UButton>
        <UButton size="sm" :loading="planLoading" @click="savePolicy">{{ t('Save override') }}</UButton>
      </div>

      <div v-if="policy" class="mt-4 rounded-xl border border-default p-3 text-sm">
        <p><span class="font-medium">User:</span> {{ policy.email }}</p>
        <p><span class="font-medium">Effective plan:</span> {{ policy.effectivePlan }}</p>
        <p><span class="font-medium">AI enabled:</span> {{ policy.aiInsightsEnabled ? 'Yes' : 'No' }}</p>
        <p><span class="font-medium">Advanced reports:</span> {{ policy.advancedReportsEnabled ? 'Yes' : 'No' }}</p>
        <p><span class="font-medium">Family sharing:</span> {{ policy.familySharingEnabled ? 'Yes' : 'No' }}</p>
        <p><span class="font-medium">AI daily limit:</span> {{ policy.aiDailyLimit }}</p>
        <p><span class="font-medium">Has override:</span> {{ policy.hasOverride ? 'Yes' : 'No' }}</p>
      </div>
    </UCard>
  </div>
</template>
