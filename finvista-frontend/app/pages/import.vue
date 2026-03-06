<script setup lang="ts">
definePageMeta({ middleware: ['auth'] })

const toast = useToast()
const { importCsv, downloadTemplate } = useImportApi()
const file = ref<File | null>(null)
const type = ref<'GENERIC' | 'BKASH' | 'NAGAD'>('GENERIC')
const result = ref<any>(null)

const onSelect = (event: Event) => {
  const target = event.target as HTMLInputElement
  file.value = target.files?.[0] || null
}

const runImport = async () => {
  if (!file.value) return
  result.value = await importCsv(type.value, file.value)
  toast.add({ title: `Imported ${result.value.importedCount} row(s)` })
}

const getTemplate = async () => {
  const blob = await downloadTemplate(type.value)
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `${type.value.toLowerCase()}-template.csv`
  link.click()
  URL.revokeObjectURL(url)
}
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header><h1 class="text-xl font-semibold">CSV Import (Generic / bKash / Nagad)</h1></template>
      <div class="grid gap-3 md:grid-cols-4">
        <USelect v-model="type" :items="[{label:'Generic',value:'GENERIC'},{label:'bKash',value:'BKASH'},{label:'Nagad',value:'NAGAD'}]" />
        <input type="file" accept=".csv" @change="onSelect" />
        <UButton @click="runImport">Import</UButton>
        <UButton color="neutral" variant="soft" @click="getTemplate">Download template</UButton>
      </div>
    </UCard>

    <UCard v-if="result">
      <template #header><h2 class="text-lg font-semibold">Import result</h2></template>
      <p class="text-sm">Imported rows: {{ result.importedCount }}</p>
      <div v-if="result.errors?.length" class="mt-2 space-y-1 text-xs text-rose-500">
        <p v-for="err in result.errors" :key="err">{{ err }}</p>
      </div>
    </UCard>
  </div>
</template>
