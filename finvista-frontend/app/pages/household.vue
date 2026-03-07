<script setup lang="ts">
import type { Household } from '~/types/household'

definePageMeta({ middleware: ['auth'] })

const { listHouseholds, createHousehold, addMember, removeMember, updateMemberPermissions, sharedTransactions, sharedReportSummary, sharedBudgetStatus } = useHouseholdApi()
const { upgrade } = useBillingApi()
const { track } = useAnalytics()
const authStore = useAuthStore()
const toast = useToast()
const { t } = useI18n()
const items = ref<Household[]>([])
const form = reactive({ name: '' })
const memberEmails = reactive<Record<string, string>>({})
const upgrading = ref(false)
const loading = ref(false)
const isPro = computed(() => authStore.user?.plan === 'PRO')
const selectedHouseholdId = ref<string>('')
const sharedLoading = ref(false)
const removeModalOpen = ref(false)
const pendingRemoval = ref<{ householdId: string; memberUserId: string; label: string } | null>(null)
const shared = reactive({
  transactionsCount: 0,
  income: '0',
  expense: '0',
  net: '0',
  budgetStatuses: [] as Array<{ category: string; spentPercent: number; overBudget: boolean }>
})

const selectedHousehold = computed(() => items.value.find((h) => h.id === selectedHouseholdId.value) || null)
const isOwnerOfSelected = computed(() => !!selectedHousehold.value && selectedHousehold.value.ownerUserId === authStore.user?.id)

const load = async () => {
  if (!isPro.value) {
    items.value = []
    return
  }
  loading.value = true
  try {
    items.value = await listHouseholds()
    if (!selectedHouseholdId.value && items.value.length) {
      selectedHouseholdId.value = items.value[0].id
      await loadSharedSnapshot()
    }
  } catch (error: any) {
    toast.add({ title: t('text.failed_to_load_households'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    loading.value = false
  }
}

const loadSharedSnapshot = async () => {
  if (!isPro.value || !selectedHouseholdId.value) return
  sharedLoading.value = true
  try {
    const now = new Date()
    const month = now.getMonth() + 1
    const year = now.getFullYear()
    const [txPage, report, budgets] = await Promise.all([
      sharedTransactions(selectedHouseholdId.value, { page: 0, size: 50, month, year }),
      sharedReportSummary(selectedHouseholdId.value, { month, year }),
      sharedBudgetStatus(selectedHouseholdId.value, { month, year })
    ])
    shared.transactionsCount = txPage.totalElements
    shared.income = report.totalIncome
    shared.expense = report.totalExpense
    shared.net = report.netAmount
    shared.budgetStatuses = budgets.map((item) => ({
      category: item.category,
      spentPercent: item.spentPercent,
      overBudget: item.overBudget
    }))
  } catch (error: any) {
    toast.add({ title: t('text.shared_data_load_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    sharedLoading.value = false
  }
}

const submit = async () => {
  if (!isPro.value || !form.name.trim()) return
  await createHousehold(form.name.trim())
  form.name = ''
  await load()
}

const add = async (householdId: string) => {
  if (!isPro.value) return
  const email = (memberEmails[householdId] || '').trim()
  if (!email) return
  await addMember(householdId, email)
  memberEmails[householdId] = ''
  await load()
}

const savePermissions = async (householdId: string, member: any) => {
  await updateMemberPermissions(householdId, member.userId, {
    canViewTransactions: !!member.canViewTransactions,
    canViewReports: !!member.canViewReports,
    canViewBudgets: !!member.canViewBudgets
  })
  toast.add({ title: t('text.member_permissions_updated') })
  await load()
}

const onUpgrade = async () => {
  upgrading.value = true
  try {
    await track('upgrade_checkout_started', { source: 'household' })
    const updated = await upgrade()
    authStore.setUser(updated)
    toast.add({ title: t('text.plan_upgraded'), description: t('text.family_sharing_unlocked') })
    await load()
  } catch (error: any) {
    toast.add({ title: t('text.upgrade_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    upgrading.value = false
  }
}

const askRemoveMember = (householdId: string, memberUserId: string, label: string) => {
  pendingRemoval.value = { householdId, memberUserId, label }
  removeModalOpen.value = true
}

const confirmRemoveMember = async () => {
  if (!pendingRemoval.value) return
  await removeMember(pendingRemoval.value.householdId, pendingRemoval.value.memberUserId)
  toast.add({ title: t('text.member_removed') })
  removeModalOpen.value = false
  pendingRemoval.value = null
  await load()
}

await Promise.all([authStore.fetchMe(), load()])
</script>

<template>
  <div class="space-y-6">
    <UAlert
      v-if="!isPro"
      color="warning"
      variant="soft"
      :title="t('text.family_sharing_is_pro_feature')"
      :description="t('text.upgrade_to_pro_households')"
    >
      <template #actions>
        <UButton size="xs" color="warning" variant="solid" :loading="upgrading" @click="onUpgrade">{{ t('text.upgrade') }}</UButton>
      </template>
    </UAlert>

    <UCard>
      <template #header><h1 class="text-xl font-semibold">{{ t('text.family_sharing_household') }}</h1></template>
      <form class="flex gap-2" @submit.prevent="submit">
        <UInput v-model="form.name" :placeholder="t('text.household_name')" :disabled="!isPro" />
        <UButton type="submit" :disabled="!isPro">{{ t('text.create') }}</UButton>
      </form>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('text.households') }}</h2></template>
      <AppLoadingState v-if="loading" />
      <AppEmptyState v-else-if="!items.length" :title="t('text.no_households_yet')" :description="t('text.create_household_start_shared_finance')" />
      <div v-else class="space-y-4">
        <div v-for="h in items" :key="h.id" class="rounded-xl border border-default p-3">
          <p class="font-medium">{{ h.name }}</p>
          <div class="mt-2 flex gap-2">
            <UInput v-model="memberEmails[h.id]" :placeholder="t('text.member_email')" :disabled="!isPro || h.ownerUserId !== authStore.user?.id" />
            <UButton size="sm" variant="soft" :disabled="!isPro || h.ownerUserId !== authStore.user?.id" @click="add(h.id)">{{ t('text.add_member') }}</UButton>
          </div>
          <div class="mt-3 space-y-2">
            <div v-for="m in h.members" :key="m.userId" class="rounded-lg border border-default/60 p-2 text-sm">
              <div class="flex items-center justify-between gap-2">
                <span>{{ m.fullName }} ({{ m.email }}) - {{ m.role }}</span>
                <UButton
                  v-if="m.role !== 'OWNER' && h.ownerUserId === authStore.user?.id"
                  size="xs"
                  color="error"
                  variant="soft"
                  @click="askRemoveMember(h.id, m.userId, `${m.fullName} (${m.email})`)"
                >
                  {{ t('text.remove') }}
                </UButton>
              </div>

              <div v-if="m.role !== 'OWNER'" class="mt-2 grid gap-2 md:grid-cols-4">
                <USwitch v-model="m.canViewTransactions" :label="t('text.transactions')" :disabled="h.ownerUserId !== authStore.user?.id" />
                <USwitch v-model="m.canViewReports" :label="t('text.reports')" :disabled="h.ownerUserId !== authStore.user?.id" />
                <USwitch v-model="m.canViewBudgets" :label="t('text.budgets')" :disabled="h.ownerUserId !== authStore.user?.id" />
                <div class="flex items-center">
                  <UButton
                    size="xs"
                    color="neutral"
                    variant="soft"
                    :disabled="h.ownerUserId !== authStore.user?.id"
                    @click="savePermissions(h.id, m)"
                  >
                    {{ t('text.save_permissions') }}
                  </UButton>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </UCard>

    <UCard v-if="isPro && items.length">
      <template #header>
        <div class="flex items-center justify-between gap-3">
          <h2 class="text-lg font-semibold">{{ t('text.shared_snapshot') }}</h2>
          <div class="flex items-center gap-2">
            <USelect
              v-model="selectedHouseholdId"
              :items="items.map(h => ({ label: h.name, value: h.id }))"
              class="w-56"
              @update:model-value="loadSharedSnapshot"
            />
            <UButton size="sm" color="neutral" variant="soft" :loading="sharedLoading" @click="loadSharedSnapshot">{{ t('text.refresh') }}</UButton>
          </div>
        </div>
      </template>

      <AppLoadingState v-if="sharedLoading" />
      <div v-else class="grid gap-3 md:grid-cols-4">
        <UCard>
          <p class="text-xs text-muted">{{ t('text.transactions_month') }}</p>
          <p class="text-lg font-semibold">{{ shared.transactionsCount }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">{{ t('text.income') }}</p>
          <p class="text-lg font-semibold text-emerald-600">{{ shared.income }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">{{ t('text.expense') }}</p>
          <p class="text-lg font-semibold text-rose-600">{{ shared.expense }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">{{ t('text.net') }}</p>
          <p class="text-lg font-semibold">{{ shared.net }}</p>
        </UCard>
      </div>

      <div class="mt-3 space-y-2">
        <p class="text-sm font-medium">{{ t('text.budget_health') }}</p>
        <AppEmptyState v-if="!shared.budgetStatuses.length" :title="t('text.no_shared_budget_plans')" :description="t('text.create_shared_budgets_track_spending')" />
        <div v-for="item in shared.budgetStatuses.slice(0, 8)" :key="item.category" class="flex items-center justify-between text-sm">
          <span>{{ item.category }}</span>
          <UBadge :color="item.overBudget ? 'error' : item.spentPercent >= 80 ? 'warning' : 'success'" variant="soft">
            {{ item.spentPercent.toFixed(1) }}%
          </UBadge>
        </div>
      </div>
    </UCard>

    <UModal v-model:open="removeModalOpen" :title="t('text.remove_household_member')">
      <template #body>
        <p class="text-sm text-muted">
          Remove
          <span class="font-medium text-highlighted">{{ pendingRemoval?.label || 'this member' }}</span>
          {{ t('text.from_the_household') }}
        </p>
      </template>
      <template #footer>
        <div class="flex w-full justify-end gap-2">
          <UButton color="neutral" variant="soft" @click="removeModalOpen = false">{{ t('text.cancel') }}</UButton>
          <UButton color="error" @click="confirmRemoveMember">{{ t('text.remove') }}</UButton>
        </div>
      </template>
    </UModal>
  </div>
</template>
