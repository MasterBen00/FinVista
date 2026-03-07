<script setup lang="ts">
import type { Account, AccountPayload, AccountType } from '~/types/account'

definePageMeta({ middleware: ['auth'] })

const toast = useToast()
const { t } = useI18n()
const { currencyItems } = useCurrencies()
const { listAccounts, createAccount, deleteAccount } = useAccountApi()
const items = ref<Account[]>([])
const loading = ref(false)
const saving = ref(false)

const form = reactive({
  name: '',
  type: 'CASH' as AccountType,
  currency: 'BDT',
  openingBalance: '',
  isDefault: false
})

const typeItems = ['CASH', 'BANK', 'MOBILE_WALLET', 'CARD', 'OTHER'].map(v => ({ label: v, value: v }))

const load = async () => {
  loading.value = true
  try {
    items.value = await listAccounts()
  } catch (e: any) {
    toast.add({ title: t('accounts.loadFailed'), description: e?.message || t('common.tryAgain'), color: 'error' })
  } finally {
    loading.value = false
  }
}

const submit = async () => {
  if (!form.name.trim() || !form.currency.trim()) return
  saving.value = true
  try {
    const payload: AccountPayload = {
      name: form.name.trim(),
      type: form.type,
      currency: form.currency.trim().toUpperCase(),
      openingBalance: Number(form.openingBalance || 0),
      isDefault: form.isDefault
    }
    await createAccount(payload)
    form.name = ''
    form.openingBalance = ''
    await load()
    toast.add({ title: t('accounts.saved') })
  } catch (e: any) {
    toast.add({ title: t('accounts.saveFailed'), description: e?.message || t('common.tryAgain'), color: 'error' })
  } finally {
    saving.value = false
  }
}

const remove = async (id: string) => {
  await deleteAccount(id)
  await load()
}

await load()
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header><h1 class="text-xl font-semibold">{{ t('accounts.title') }}</h1></template>
      <form class="grid gap-3 md:grid-cols-5" @submit.prevent="submit">
        <UInput v-model="form.name" :placeholder="t('accounts.accountName')" />
        <USelect v-model="form.type" :items="typeItems" />
        <USelect v-model="form.currency" :items="currencyItems" />
        <UInput v-model="form.openingBalance" type="number" step="0.01" :placeholder="t('accounts.openingBalance')" />
        <UButton type="submit" :loading="saving">{{ t('accounts.addAccount') }}</UButton>
      </form>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('accounts.accountList') }}</h2></template>
      <div v-if="loading" class="text-sm text-muted">{{ t('common.loading') }}</div>
      <div v-else-if="!items.length" class="text-sm text-muted">{{ t('accounts.noAccounts') }}</div>
      <div v-else class="space-y-2">
        <div v-for="acc in items" :key="acc.id" class="flex items-center justify-between rounded-xl border border-default p-3">
          <div>
            <p class="font-medium">{{ acc.name }} <span class="text-xs text-muted">({{ acc.type }})</span></p>
            <p class="text-sm text-muted">{{ acc.currency }} {{ Number(acc.currentBalance).toFixed(2) }}</p>
          </div>
          <UButton size="xs" color="error" variant="soft" @click="remove(acc.id)">{{ t('common.delete') }}</UButton>
        </div>
      </div>
    </UCard>
  </div>
</template>
