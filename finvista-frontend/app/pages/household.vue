<script setup lang="ts">
definePageMeta({ middleware: ['auth'] })

const { listHouseholds, createHousehold, addMember, removeMember } = useHouseholdApi()
const { sharedTransactions, sharedReportSummary, sharedBudgetStatus } = useHouseholdApi()
const { upgrade } = useBillingApi()
const authStore = useAuthStore()
const toast = useToast()
const items = ref<any[]>([])
const form = reactive({ name: '' })
const memberEmail = ref('')
const upgrading = ref(false)
const loading = ref(false)
const isPro = computed(() => authStore.user?.plan === 'PRO')
const selectedHouseholdId = ref<string>('')
const sharedLoading = ref(false)
const shared = reactive({
  transactionsCount: 0,
  income: '0',
  expense: '0',
  net: '0',
  budgetStatuses: [] as Array<{ category: string; spentPercent: number; overBudget: boolean }>
})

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
    toast.add({ title: 'Failed to load households', description: error?.message || 'Try again', color: 'error' })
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
    toast.add({ title: 'Shared data load failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    sharedLoading.value = false
  }
}

const submit = async () => {
  if (!isPro.value) return
  await createHousehold(form.name.trim())
  form.name = ''
  await load()
}

const add = async (householdId: string) => {
  if (!isPro.value) return
  if (!memberEmail.value.trim()) return
  await addMember(householdId, memberEmail.value.trim())
  memberEmail.value = ''
  await load()
}

const onUpgrade = async () => {
  upgrading.value = true
  try {
    const updated = await upgrade()
    authStore.setUser(updated)
    toast.add({ title: 'Plan upgraded', description: 'Family sharing is now unlocked.' })
    await load()
  } catch (error: any) {
    toast.add({ title: 'Upgrade failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    upgrading.value = false
  }
}

await Promise.all([authStore.fetchMe(), load()])
</script>

<template>
  <div class="space-y-6">
    <UAlert
      v-if="!isPro"
      color="warning"
      variant="soft"
      title="Family sharing is a Pro feature"
      description="Upgrade to Pro to create households and collaborate with members."
    >
      <template #actions>
        <UButton size="xs" color="warning" variant="solid" :loading="upgrading" @click="onUpgrade">Upgrade</UButton>
      </template>
    </UAlert>

    <UCard>
      <template #header><h1 class="text-xl font-semibold">Family Sharing / Household</h1></template>
      <form class="flex gap-2" @submit.prevent="submit">
        <UInput v-model="form.name" placeholder="Household name" :disabled="!isPro" />
        <UButton type="submit" :disabled="!isPro">Create</UButton>
      </form>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">Households</h2></template>
      <div v-if="loading" class="space-y-2">
        <USkeleton class="h-12 w-full" />
        <USkeleton class="h-12 w-full" />
      </div>
      <div v-if="!items.length" class="text-sm text-muted">No households yet.</div>
      <div v-else class="space-y-4">
        <div v-for="h in items" :key="h.id" class="rounded-xl border border-default p-3">
          <p class="font-medium">{{ h.name }}</p>
          <div class="mt-2 flex gap-2">
            <UInput v-model="memberEmail" placeholder="Member email" :disabled="!isPro" />
            <UButton size="sm" variant="soft" :disabled="!isPro" @click="add(h.id)">Add member</UButton>
          </div>
          <div class="mt-2 space-y-1">
            <div v-for="m in h.members" :key="m.userId" class="flex items-center justify-between text-sm">
              <span>{{ m.fullName }} ({{ m.email }}) - {{ m.role }}</span>
              <UButton v-if="m.role !== 'OWNER'" size="xs" color="error" variant="soft" @click="removeMember(h.id, m.userId).then(load)">Remove</UButton>
            </div>
          </div>
        </div>
      </div>
    </UCard>

    <UCard v-if="isPro && items.length">
      <template #header>
        <div class="flex items-center justify-between gap-3">
          <h2 class="text-lg font-semibold">Shared Snapshot</h2>
          <div class="flex items-center gap-2">
            <USelect
              v-model="selectedHouseholdId"
              :items="items.map(h => ({ label: h.name, value: h.id }))"
              class="w-56"
              @update:model-value="loadSharedSnapshot"
            />
            <UButton size="sm" color="neutral" variant="soft" :loading="sharedLoading" @click="loadSharedSnapshot">Refresh</UButton>
          </div>
        </div>
      </template>

      <div class="grid gap-3 md:grid-cols-4">
        <UCard>
          <p class="text-xs text-muted">Transactions (month)</p>
          <p class="text-lg font-semibold">{{ shared.transactionsCount }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Income</p>
          <p class="text-lg font-semibold text-emerald-600">{{ shared.income }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Expense</p>
          <p class="text-lg font-semibold text-rose-600">{{ shared.expense }}</p>
        </UCard>
        <UCard>
          <p class="text-xs text-muted">Net</p>
          <p class="text-lg font-semibold">{{ shared.net }}</p>
        </UCard>
      </div>

      <div class="mt-3 space-y-2">
        <p class="text-sm font-medium">Budget health</p>
        <div v-if="!shared.budgetStatuses.length" class="text-sm text-muted">No shared budget plans for this month.</div>
        <div v-for="item in shared.budgetStatuses.slice(0, 8)" :key="item.category" class="flex items-center justify-between text-sm">
          <span>{{ item.category }}</span>
          <UBadge :color="item.overBudget ? 'error' : item.spentPercent >= 80 ? 'warning' : 'success'" variant="soft">
            {{ item.spentPercent.toFixed(1) }}%
          </UBadge>
        </div>
      </div>
    </UCard>
  </div>
</template>
