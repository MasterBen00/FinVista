<script setup lang="ts">
useHead({ title: 'Privacy Policy - FinVista' })
</script>

<template>
  <div class="mx-auto max-w-3xl space-y-4">
    <UCard>
      <template #header><h1 class="text-2xl font-semibold">Privacy Policy</h1></template>
      <div class="space-y-3 text-sm leading-6">
        <p>FinVista stores only data needed to deliver personal finance features: profile, transactions, budgets, goals, and account settings.</p>
        <p>Authentication uses secure cookies and JWT. Passwords are hashed, never logged or returned.</p>
        <p>AI insights use transaction summaries. We avoid sharing unnecessary personal details with AI providers.</p>
        <p>You can export your data any time from the Profile page. You can also delete your account from Profile.</p>
        <p>Operational logs and delivery logs are retained for limited periods as defined by retention policy.</p>
      </div>
    </UCard>
  </div>
</template>
