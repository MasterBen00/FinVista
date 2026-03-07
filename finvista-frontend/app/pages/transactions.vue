<script setup lang="ts">
import type { Transaction, TransactionPayload, TransactionType } from '~/types/transaction'
import type { Category } from '~/types/category'
import type { DateValue } from '@internationalized/date'
import { parseDate } from '@internationalized/date'

definePageMeta({ middleware: ['auth'] })

const toast = useToast()
const { listTransactions, createTransaction, updateTransaction, deleteTransaction } = useTransactionApi()
const { listCategories } = useCategoryApi()

const loading = ref(false)
const submitting = ref(false)
const editingId = ref<string | null>(null)
const ALL_TYPES = 'ALL' as const
const ALL_CATEGORIES = 'ALL' as const

const filters = reactive({
  search: '',
  type: ALL_TYPES as typeof ALL_TYPES | TransactionType,
  category: ALL_CATEGORIES,
  dateFrom: '',
  dateTo: '',
  month: null as number | null,
  year: null as number | null,
  page: 0,
  size: 15
})

const transactions = ref<Transaction[]>([])
const categories = ref<Category[]>([])
const totalElements = ref(0)
const totalPages = ref(0)

const form = reactive({
  type: 'EXPENSE' as TransactionType,
  amount: '',
  currency: 'BDT',
  category: '',
  description: '',
  notes: '',
  receiptUrl: '',
  fromAccount: '',
  toAccount: '',
  transactionDate: new Date().toISOString().slice(0, 10)
})

const filterDateFromValue = computed<DateValue | undefined>({
  get: () => (filters.dateFrom ? parseDate(filters.dateFrom) : undefined),
  set: (value) => {
    filters.dateFrom = value ? value.toString() : ''
  }
})

const filterDateToValue = computed<DateValue | undefined>({
  get: () => (filters.dateTo ? parseDate(filters.dateTo) : undefined),
  set: (value) => {
    filters.dateTo = value ? value.toString() : ''
  }
})

const transactionDateValue = computed<DateValue | undefined>({
  get: () => (form.transactionDate ? parseDate(form.transactionDate) : undefined),
  set: (value) => {
    form.transactionDate = value ? value.toString() : ''
  }
})

const displayDate = (value?: DateValue) => {
  if (!value) return 'Select date'
  return value.toString()
}

const fieldErrors = reactive({
  amount: '',
  category: '',
  transactionDate: '',
  transfer: ''
})

const typeItems = [
  { label: 'Expense', value: 'EXPENSE' },
  { label: 'Income', value: 'INCOME' },
  { label: 'Transfer', value: 'TRANSFER' }
] as const

const filterCategoryItems = computed(() => {
  const set = new Set(categories.value.map((item) => item.name))
  return [{ label: 'All categories', value: ALL_CATEGORIES }, ...Array.from(set).map((name) => ({ label: name, value: name }))]
})

const formCategoryItems = computed(() =>
  categories.value
    .filter((item) => item.type === form.type)
    .map((item) => ({ label: item.name, value: item.name }))
)

watch(
  () => form.type,
  () => {
    const valid = formCategoryItems.value.some((item) => item.value === form.category)
    if (!valid) {
      form.category = ''
    }
  }
)

const resetForm = () => {
  editingId.value = null
  form.type = 'EXPENSE'
  form.amount = ''
  form.currency = 'BDT'
  form.category = ''
  form.description = ''
  form.notes = ''
  form.receiptUrl = ''
  form.fromAccount = ''
  form.toAccount = ''
  form.transactionDate = new Date().toISOString().slice(0, 10)
  fieldErrors.amount = ''
  fieldErrors.category = ''
  fieldErrors.transactionDate = ''
  fieldErrors.transfer = ''
}

const toPayload = (): TransactionPayload => ({
  type: form.type,
  amount: Number(form.amount),
  currency: form.currency.trim().toUpperCase(),
  category: form.category.trim(),
  description: form.description.trim(),
  notes: form.notes.trim(),
  receiptUrl: form.receiptUrl.trim(),
  fromAccount: form.fromAccount.trim(),
  toAccount: form.toAccount.trim(),
  transactionDate: form.transactionDate
})

const buildQuery = () => {
  const query: Record<string, string | number> = {
    page: filters.page,
    size: filters.size
  }
  if (filters.search.trim()) query.search = filters.search.trim()
  if (filters.type !== ALL_TYPES) query.type = filters.type
  if (filters.category !== ALL_CATEGORIES) query.category = filters.category.trim()
  if (filters.dateFrom) query.dateFrom = filters.dateFrom
  if (filters.dateTo) query.dateTo = filters.dateTo
  if (filters.month) query.month = filters.month
  if (filters.year) query.year = filters.year
  return query
}

const loadTransactions = async () => {
  loading.value = true
  try {
    const page = await listTransactions(buildQuery())
    transactions.value = page.items
    totalElements.value = page.totalElements
    totalPages.value = page.totalPages
  } catch (error: any) {
    toast.add({ title: 'Failed to load transactions', description: error?.message || 'Try again', color: 'error' })
  } finally {
    loading.value = false
  }
}

const loadCategories = async () => {
  try {
    categories.value = await listCategories()
  } catch (error: any) {
    toast.add({ title: 'Failed to load categories', description: error?.message || 'Try again', color: 'error' })
  }
}

const applyFilters = async () => {
  filters.page = 0
  await loadTransactions()
}

const clearFilters = async () => {
  filters.search = ''
  filters.type = ALL_TYPES
  filters.category = ALL_CATEGORIES
  filters.dateFrom = ''
  filters.dateTo = ''
  filters.month = null
  filters.year = null
  filters.page = 0
  await loadTransactions()
}

const saveTransaction = async () => {
  fieldErrors.amount = ''
  fieldErrors.category = ''
  fieldErrors.transactionDate = ''
  fieldErrors.transfer = ''

  if (!form.amount || Number(form.amount) <= 0) {
    fieldErrors.amount = 'Enter an amount greater than 0.'
  }
  if (!form.category.trim()) {
    fieldErrors.category = 'Category is required.'
  }
  if (!form.transactionDate) {
    fieldErrors.transactionDate = 'Date is required.'
  }
  if (form.type === 'TRANSFER') {
    if (!form.fromAccount.trim() || !form.toAccount.trim()) {
      fieldErrors.transfer = 'Both from and to account are required for transfer.'
    } else if (form.fromAccount.trim().toLowerCase() === form.toAccount.trim().toLowerCase()) {
      fieldErrors.transfer = 'From and to account must be different.'
    }
  }
  if (fieldErrors.amount || fieldErrors.category || fieldErrors.transactionDate || fieldErrors.transfer) {
    toast.add({ title: 'Invalid transaction', description: 'Please fix the highlighted fields.', color: 'error' })
    return
  }
  submitting.value = true
  try {
    if (editingId.value) {
      await updateTransaction(editingId.value, toPayload())
      toast.add({ title: 'Transaction updated' })
    } else {
      await createTransaction(toPayload())
      toast.add({ title: 'Transaction added' })
    }
    resetForm()
    await loadTransactions()
  } catch (error: any) {
    toast.add({ title: 'Save failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    submitting.value = false
  }
}

const editTransaction = (tx: Transaction) => {
  editingId.value = tx.id
  form.type = tx.type
  form.amount = tx.amount
  form.currency = tx.currency
  form.category = tx.category
  form.description = tx.description || ''
  form.notes = tx.notes || ''
  form.receiptUrl = tx.receiptUrl || ''
  form.fromAccount = tx.fromAccount || ''
  form.toAccount = tx.toAccount || ''
  form.transactionDate = tx.transactionDate
}

const removeTransaction = async (id: string) => {
  const ok = confirm('Delete this transaction?')
  if (!ok) return
  try {
    await deleteTransaction(id)
    toast.add({ title: 'Transaction deleted' })
    await loadTransactions()
  } catch (error: any) {
    toast.add({ title: 'Delete failed', description: error?.message || 'Try again', color: 'error' })
  }
}

const previousPage = async () => {
  if (filters.page <= 0) return
  filters.page -= 1
  await loadTransactions()
}

const nextPage = async () => {
  if (filters.page + 1 >= totalPages.value) return
  filters.page += 1
  await loadTransactions()
}

const formatAmount = (tx: Transaction) =>
  `${tx.currency} ${Number(tx.amount).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`

await Promise.all([loadTransactions(), loadCategories()])
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header>
        <h1 class="text-xl font-semibold">Transactions</h1>
      </template>
      <div class="grid gap-3 md:grid-cols-3">
        <UInput v-model="filters.search" placeholder="Search description/notes" />
        <USelect v-model="filters.type" :items="[{ label: 'All types', value: ALL_TYPES }, ...typeItems]" />
        <USelect v-model="filters.category" :items="filterCategoryItems" />
        <UPopover>
          <UButton color="neutral" variant="outline" class="justify-start font-normal">
            {{ filters.dateFrom ? `From: ${displayDate(filterDateFromValue)}` : 'From date' }}
          </UButton>
          <template #content>
            <UCalendar v-model="filterDateFromValue" class="p-2" />
          </template>
        </UPopover>
        <UPopover>
          <UButton color="neutral" variant="outline" class="justify-start font-normal">
            {{ filters.dateTo ? `To: ${displayDate(filterDateToValue)}` : 'To date' }}
          </UButton>
          <template #content>
            <UCalendar v-model="filterDateToValue" class="p-2" />
          </template>
        </UPopover>
        <div class="grid grid-cols-2 gap-3">
          <UInput v-model="filters.month" type="number" min="1" max="12" placeholder="Month" />
          <UInput v-model="filters.year" type="number" min="1970" max="2200" placeholder="Year" />
        </div>
      </div>
      <div class="mt-3 flex flex-wrap gap-2">
        <UButton color="neutral" variant="soft" @click="clearFilters">Reset</UButton>
        <UButton @click="applyFilters">Apply filters</UButton>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <h2 class="text-lg font-semibold">{{ editingId ? 'Edit transaction' : 'Add transaction' }}</h2>
      </template>
      <form class="grid gap-3 md:grid-cols-2" @submit.prevent="saveTransaction">
        <USelect v-model="form.type" :items="typeItems" />
        <UInput v-model="form.amount" type="number" min="0.01" step="0.01" placeholder="Amount" required />
        <p v-if="fieldErrors.amount" class="text-xs text-red-500 md:col-span-2">{{ fieldErrors.amount }}</p>
        <UInput
          v-model="form.currency"
          maxlength="3"
          placeholder="Currency (BDT)"
          required
          @blur="form.currency = form.currency.trim().toUpperCase()"
        />
        <USelect v-model="form.category" :items="formCategoryItems" placeholder="Select category" required />
        <p v-if="fieldErrors.category" class="text-xs text-red-500 md:col-span-2">{{ fieldErrors.category }}</p>
        <template v-if="form.type === 'TRANSFER'">
          <UInput v-model="form.fromAccount" placeholder="From account (e.g. Cash)" />
          <UInput v-model="form.toAccount" placeholder="To account (e.g. Bank)" />
          <p v-if="fieldErrors.transfer" class="text-xs text-red-500 md:col-span-2">{{ fieldErrors.transfer }}</p>
        </template>
        <UPopover>
          <UButton color="neutral" variant="outline" class="justify-start font-normal">
            {{ form.transactionDate ? displayDate(transactionDateValue) : 'Transaction date' }}
          </UButton>
          <template #content>
            <UCalendar v-model="transactionDateValue" class="p-2" />
          </template>
        </UPopover>
        <p v-if="fieldErrors.transactionDate" class="text-xs text-red-500 md:col-span-2">{{ fieldErrors.transactionDate }}</p>
        <UInput v-model="form.description" placeholder="Description (optional)" />
        <UInput v-model="form.receiptUrl" placeholder="Receipt URL (optional)" />
        <UTextarea v-model="form.notes" class="md:col-span-2" placeholder="Notes (optional)" :rows="3" />
        <div class="md:col-span-2 flex flex-wrap gap-2">
          <UButton type="submit" :loading="submitting">{{ editingId ? 'Update' : 'Add' }}</UButton>
          <UButton v-if="editingId" type="button" color="neutral" variant="soft" @click="resetForm">Cancel edit</UButton>
        </div>
      </form>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between gap-3">
          <h2 class="text-lg font-semibold">History</h2>
          <UBadge color="neutral" variant="soft">{{ totalElements }} total</UBadge>
        </div>
      </template>

      <div v-if="loading" class="space-y-2">
        <USkeleton class="h-16 w-full" />
        <USkeleton class="h-16 w-full" />
      </div>

      <div v-else-if="!transactions.length" class="py-8 text-sm text-muted">
        No transactions found. Add your first transaction above.
      </div>

      <div v-else class="space-y-3">
        <div
          v-for="tx in transactions"
          :key="tx.id"
          class="rounded-xl border border-default p-3"
        >
          <div class="flex flex-wrap items-start justify-between gap-3">
            <div class="space-y-1">
              <div class="flex items-center gap-2">
                <UBadge :color="tx.type === 'INCOME' ? 'success' : tx.type === 'EXPENSE' ? 'error' : 'info'" variant="soft">
                  {{ tx.type }}
                </UBadge>
                <span class="text-sm text-muted">{{ tx.category }}</span>
              </div>
              <p class="font-semibold">{{ formatAmount(tx) }}</p>
              <p v-if="tx.description" class="text-sm text-muted">{{ tx.description }}</p>
              <p v-if="tx.notes" class="text-sm text-muted">{{ tx.notes }}</p>
              <a
                v-if="tx.receiptUrl"
                :href="tx.receiptUrl"
                target="_blank"
                rel="noopener noreferrer"
                class="text-sm text-primary-600 hover:underline"
              >
                View receipt
              </a>
              <p v-if="tx.type === 'TRANSFER' && (tx.fromAccount || tx.toAccount)" class="text-sm text-muted">
                {{ tx.fromAccount || '-' }} -> {{ tx.toAccount || '-' }}
              </p>
            </div>
            <div class="flex flex-wrap items-center gap-2">
              <span class="text-xs text-muted">{{ tx.transactionDate }}</span>
              <UButton size="xs" color="neutral" variant="soft" @click="editTransaction(tx)">Edit</UButton>
              <UButton size="xs" color="error" variant="soft" @click="removeTransaction(tx.id)">Delete</UButton>
            </div>
          </div>
        </div>
      </div>

      <div class="mt-4 flex items-center justify-between">
        <UButton size="sm" color="neutral" variant="soft" :disabled="filters.page <= 0" @click="previousPage">Previous</UButton>
        <span class="text-sm text-muted">
          Page {{ filters.page + 1 }} / {{ Math.max(totalPages, 1) }}
        </span>
        <UButton size="sm" color="neutral" variant="soft" :disabled="filters.page + 1 >= totalPages" @click="nextPage">Next</UButton>
      </div>
    </UCard>
  </div>
</template>
