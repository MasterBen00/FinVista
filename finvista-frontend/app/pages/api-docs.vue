<script setup lang="ts">
const { t } = useI18n()
const config = useRuntimeConfig()

useHead({
  title: `${t('API Docs')} - FinVista`,
  script: [
    {
      src: 'https://cdn.redoc.ly/redoc/latest/bundles/redoc.standalone.js',
      defer: true
    }
  ]
})

const specUrl = computed(() => {
  const base = (config.public.apiBaseUrl || '').replace(/\/$/, '')
  return base ? `${base}/v3/api-docs.yaml` : '/v3/api-docs.yaml'
})

const renderError = ref('')
const container = ref<HTMLElement | null>(null)

declare global {
  interface Window {
    Redoc?: {
      init: (specOrSpecUrl: string, options?: Record<string, unknown>, element?: Element | null) => void
    }
  }
}

const renderRedoc = () => {
  if (!import.meta.client || !container.value) return
  if (!window.Redoc?.init) {
    renderError.value = t('Unable to load Redoc script right now.')
    return
  }
  renderError.value = ''
  window.Redoc.init(
    specUrl.value,
    {
      hideDownloadButton: false,
      disableSearch: false,
      hideHostname: true,
      pathInMiddlePanel: true,
      requiredPropsFirst: true,
      theme: {
        colors: {
          primary: { main: '#0ea5a3' },
          text: { primary: '#0f172a', secondary: '#334155' },
          http: {
            get: '#2563eb',
            post: '#0f766e',
            put: '#ca8a04',
            delete: '#dc2626',
            options: '#6366f1',
            patch: '#0891b2'
          }
        },
        sidebar: {
          width: '320px',
          backgroundColor: '#0b1220',
          textColor: '#cbd5e1',
          activeTextColor: '#22d3ee'
        },
        rightPanel: { backgroundColor: '#0f172a', textColor: '#cbd5e1' },
        typography: {
          fontFamily: '"IBM Plex Sans", ui-sans-serif, system-ui, sans-serif',
          headings: { fontFamily: '"IBM Plex Sans", ui-sans-serif, system-ui, sans-serif' },
          code: { fontFamily: '"JetBrains Mono", ui-monospace, SFMono-Regular, monospace' }
        }
      }
    },
    container.value
  )
}

onMounted(async () => {
  const waitUntil = Date.now() + 5000
  while (!window.Redoc?.init && Date.now() < waitUntil) {
    await new Promise(resolve => setTimeout(resolve, 80))
  }
  renderRedoc()
})

watch(specUrl, () => renderRedoc())
</script>

<template>
  <section class="api-docs-page relative left-1/2 right-1/2 w-screen -translate-x-1/2">
    <div class="mx-auto w-full max-w-[1400px] px-4 py-6 md:px-6">
      <div class="docs-hero rounded-2xl p-5 md:p-7">
        <div class="flex flex-wrap items-start justify-between gap-4">
          <div class="space-y-2">
            <p class="text-xs font-semibold uppercase tracking-[0.18em] text-cyan-300">FinVista Developer</p>
            <h1 class="text-3xl font-semibold text-white md:text-4xl">{{ t('API Docs') }}</h1>
            <p class="max-w-3xl text-sm text-slate-200 md:text-base">
              {{ t('Reference for FinVista backend APIs powered by OpenAPI and Redoc.') }}
            </p>
          </div>
          <div class="flex flex-wrap gap-2">
            <UButton color="neutral" variant="soft" :to="`${specUrl}`" target="_blank">
              {{ t('Open raw OpenAPI') }}
            </UButton>
            <UButton color="neutral" variant="soft" to="/swagger-ui.html" target="_blank">
              Swagger UI
            </UButton>
          </div>
        </div>
      </div>

      <UAlert
        v-if="renderError"
        class="mt-4"
        color="warning"
        variant="soft"
        :title="t('Docs load warning')"
        :description="renderError"
      />

      <div class="docs-shell mt-4 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
        <div ref="container" class="api-canvas min-h-[78vh] w-full" />
      </div>
    </div>
  </section>
</template>

<style scoped>
.api-docs-page {
  background:
    radial-gradient(1200px 500px at 8% -10%, rgba(56, 189, 248, 0.22), transparent 60%),
    radial-gradient(1000px 450px at 92% -20%, rgba(14, 165, 233, 0.18), transparent 58%),
    linear-gradient(180deg, #f8fafc 0%, #f1f5f9 100%);
}

.docs-hero {
  background:
    linear-gradient(135deg, rgba(14, 116, 144, 0.95), rgba(15, 23, 42, 0.96)),
    radial-gradient(circle at 10% 10%, rgba(103, 232, 249, 0.2), transparent 40%);
  border: 1px solid rgba(148, 163, 184, 0.24);
}

:deep(.redoc-wrap) {
  font-family: "IBM Plex Sans", ui-sans-serif, system-ui, sans-serif !important;
}

:deep(.menu-content) {
  border-right: 1px solid #1e293b !important;
}

:deep(.api-content) {
  background: #ffffff !important;
}
</style>
