<script setup lang="ts">
import type { InsightStatus } from '~/types/insight'
import type { CurrencySyncStatus, RetentionStatus } from '~/types/system'
import type { AdminPlanPolicy } from '~/composables/usePlanAdminApi'

definePageMeta({ middleware: ['auth'] })

const toast = useToast()
const authStore = useAuthStore()
const { getInsightStatus } = useInsightApi()
const { getCurrencySyncStatus, getRetentionStatus } = useSystemApi()
const { getPolicy, updatePolicy } = usePlanAdminApi()

const loading = ref(false)
const planLoading = ref(false)
const insightStatus = ref<InsightStatus | null>(null)
const currencyStatus = ref<CurrencySyncStatus | null>(null)
const retentionStatus = ref<RetentionStatus | null>(null)
const policy = ref<AdminPlanPolicy | null>(null)

const admin = reactive({
  key: '',
  email: '',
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
    const [insight, currency, retention] = await Promise.all([
      getInsightStatus(),
      getCurrencySyncStatus(),
      getRetentionStatus()
    ])
    insightStatus.value = insight
    currencyStatus.value = currency
    retentionStatus.value = retention
  } catch (error: any) {
    toast.add({ title: 'Failed to load system status', description: error?.message || 'Try again', color: 'error' })
  } finally {
    loading.value = false
  }
}

const loadPolicy = async () => {
  if (!admin.key.trim() || !admin.targetEmail.trim()) return
  planLoading.value = true
  try {
    policy.value = await getPolicy(admin.targetEmail.trim(), admin.key.trim())
  } catch (error: any) {
    toast.add({ title: 'Failed to load plan policy', description: error?.message || 'Check admin key/email', color: 'error' })
  } finally {
    planLoading.value = false
  }
}

const savePolicy = async () => {
  if (!admin.key.trim() || !admin.targetEmail.trim()) return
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
    }, admin.key.trim(), admin.email.trim() || authStore.user?.email || 'admin@local')
    toast.add({ title: 'Plan override saved' })
  } catch (error: any) {
    toast.add({ title: 'Failed to save plan override', description: error?.message || 'Try again', color: 'error' })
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
          <h1 class="text-xl font-semibold">System Debug</h1>
          <UButton size="sm" color="neutral" variant="soft" :loading="loading" @click="loadStatus">Refresh</UButton>
        </div>
      </template>
      <p class="text-sm text-muted">Operational view for AI, currency sync, retention policy, and admin plan overrides.</p>
    </UCard>

    <div class="grid gap-4 md:grid-cols-2">
      <UCard>
        <template #header><h2 class="text-lg font-semibold">AI Insights Provider</h2></template>
        <div v-if="insightStatus" class="space-y-2 text-sm">
          <p>Configured provider: <span class="font-medium">{{ insightStatus.configuredProvider }}</span></p>
          <p>Active provider: <span class="font-medium">{{ insightStatus.activeProvider }}</span></p>
          <p>Failover order: <span class="font-medium">{{ insightStatus.failoverOrder.join(' -> ') }}</span></p>
          <p>Plan: <span class="font-medium">{{ insightStatus.plan }}</span></p>
          <p>Last success: <span class="font-medium">{{ insightStatus.lastSuccessAt || '-' }}</span></p>
          <p>Last error: <span class="font-medium">{{ insightStatus.lastError || '-' }}</span></p>
        </div>
      </UCard>

      <UCard>
        <template #header><h2 class="text-lg font-semibold">Currency Sync</h2></template>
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
      <template #header><h2 class="text-lg font-semibold">Retention and Backup Policy</h2></template>
      <div v-if="retentionStatus" class="grid gap-2 text-sm md:grid-cols-2">
        <p>Audit log retention: <span class="font-medium">{{ retentionStatus.auditLogRetentionDays }} days</span></p>
        <p>Webhook retention: <span class="font-medium">{{ retentionStatus.webhookRetentionDays }} days</span></p>
        <p>Email delivery retention: <span class="font-medium">{{ retentionStatus.emailDeliveryRetentionDays }} days</span></p>
        <p>Password reset retention: <span class="font-medium">{{ retentionStatus.passwordResetRetentionDays }} days</span></p>
        <p class="md:col-span-2">Backup policy: <span class="font-medium">{{ retentionStatus.backupPolicy }}</span></p>
      </div>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">Admin Plan Override</h2></template>
      <div class="grid gap-3 md:grid-cols-3">
        <UInput v-model="admin.key" type="password" placeholder="X-Admin-Key" />
        <UInput v-model="admin.email" placeholder="Admin email (optional)" />
        <UInput v-model="admin.targetEmail" placeholder="Target user email" />
      </div>

      <div class="mt-3 grid gap-2 md:grid-cols-5">
        <USelect v-model="admin.planOverride" :items="[{ label: 'PRO', value: 'PRO' }, { label: 'FREE', value: 'FREE' }]" />
        <USwitch v-model="admin.aiInsightsEnabled" label="AI" />
        <USwitch v-model="admin.advancedReportsEnabled" label="Reports" />
        <USwitch v-model="admin.familySharingEnabled" label="Family" />
        <UInput v-model.number="admin.aiDailyLimit" type="number" min="0" placeholder="AI daily limit" />
      </div>

      <div class="mt-3 flex flex-wrap items-center gap-3">
        <USwitch v-model="admin.clearOverride" label="Clear override" />
        <UButton size="sm" color="neutral" variant="soft" :loading="planLoading" @click="loadPolicy">Load policy</UButton>
        <UButton size="sm" :loading="planLoading" @click="savePolicy">Save override</UButton>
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
