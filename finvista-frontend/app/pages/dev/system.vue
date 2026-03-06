<script setup lang="ts">
import type { InsightStatus } from '~/types/insight'
import type { CurrencySyncStatus } from '~/types/system'

definePageMeta({ middleware: ['auth'] })

const toast = useToast()
const { getInsightStatus } = useInsightApi()
const { getCurrencySyncStatus } = useSystemApi()

const loading = ref(false)
const insightStatus = ref<InsightStatus | null>(null)
const currencyStatus = ref<CurrencySyncStatus | null>(null)

const loadStatus = async () => {
  loading.value = true
  try {
    const [insight, currency] = await Promise.all([
      getInsightStatus(),
      getCurrencySyncStatus()
    ])
    insightStatus.value = insight
    currencyStatus.value = currency
  } catch (error: any) {
    toast.add({ title: 'Failed to load system status', description: error?.message || 'Try again', color: 'error' })
  } finally {
    loading.value = false
  }
}

await loadStatus()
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
      <p class="text-sm text-muted">Hidden operational view for AI and currency sync health.</p>
    </UCard>

    <div class="grid gap-4 md:grid-cols-2">
      <UCard>
        <template #header>
          <h2 class="text-lg font-semibold">AI Insights Provider</h2>
        </template>
        <div v-if="insightStatus" class="space-y-2 text-sm">
          <p>Configured provider: <span class="font-medium">{{ insightStatus.configuredProvider }}</span></p>
          <p>Active provider: <span class="font-medium">{{ insightStatus.activeProvider }}</span></p>
          <p>Failover order: <span class="font-medium">{{ insightStatus.failoverOrder.join(' -> ') }}</span></p>
          <p>Plan: <span class="font-medium">{{ insightStatus.plan }}</span></p>
          <p>Supported: <span class="font-medium">{{ insightStatus.supported ? 'Yes' : 'No' }}</span></p>
          <p>Healthy: <span class="font-medium">{{ insightStatus.healthy ? 'Yes' : 'No' }}</span></p>
          <p>Last success: <span class="font-medium">{{ insightStatus.lastSuccessAt || '-' }}</span></p>
          <p>Last error: <span class="font-medium">{{ insightStatus.lastError || '-' }}</span></p>
          <p>Cooldown: <span class="font-medium">{{ insightStatus.cooldownSeconds }}s</span></p>
          <p>Window limit: <span class="font-medium">{{ insightStatus.maxRequestsPerWindow }} / {{ insightStatus.windowSeconds }}s</span></p>
          <p>Daily limit: <span class="font-medium">{{ insightStatus.dailyLimit }}</span></p>
        </div>
      </UCard>

      <UCard>
        <template #header>
          <h2 class="text-lg font-semibold">Currency Sync</h2>
        </template>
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
  </div>
</template>
