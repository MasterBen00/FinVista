<script setup lang="ts">
const { locale } = useI18n()

useHead({ title: 'FAQ - FinVista' })

const isBangla = computed(() => String(locale.value || '').toLowerCase().startsWith('bn'))

const faqsEn = [
  {
    q: 'Is FinVista free to use?',
    a: 'Yes. Core features are free. Pro unlocks AI insights, advanced reports, and family sharing.'
  },
  {
    q: 'Where is my login token stored?',
    a: 'Authentication uses secure HTTP-only cookies. Access token is short-lived and refresh token is rotated for safety.'
  },
  {
    q: 'Can I export or delete my data?',
    a: 'Yes. From Profile, you can export your data and request account deletion.'
  },
  {
    q: 'How does AI insight work?',
    a: 'It analyzes recent transaction patterns and returns bilingual coaching suggestions. It is on-demand to control cost.'
  },
  {
    q: 'Why do I sometimes need to login again?',
    a: 'Your session depends on token expiry, refresh validity, and browser cookie settings. Remember-me extends refresh lifetime.'
  },
  {
    q: 'How do I contact support?',
    a: 'Go to Support page, create a ticket, and continue conversation in the ticket thread.'
  }
]

const faqsBn = [
  {
    q: 'FinVista কি ফ্রি?',
    a: 'হ্যাঁ। মূল ফিচারগুলো ফ্রি। Pro প্ল্যানে AI insights, advanced reports এবং family sharing পাওয়া যায়।'
  },
  {
    q: 'লগইন টোকেন কোথায় থাকে?',
    a: 'অথেনটিকেশন secure HTTP-only cookie দিয়ে হয়। Access token short-lived এবং refresh token নিরাপত্তার জন্য rotate হয়।'
  },
  {
    q: 'আমি কি আমার ডেটা export বা delete করতে পারি?',
    a: 'হ্যাঁ। Profile থেকে আপনি ডেটা export করতে এবং account deletion রিকোয়েস্ট দিতে পারবেন।'
  },
  {
    q: 'AI insight কীভাবে কাজ করে?',
    a: 'এটি সাম্প্রতিক transaction pattern বিশ্লেষণ করে bilingual পরামর্শ দেয়। খরচ নিয়ন্ত্রণের জন্য এটি on-demand।'
  },
  {
    q: 'কখনও কখনও আবার login করতে হয় কেন?',
    a: 'Token expiry, refresh validity, এবং browser cookie settings এর ওপর session নির্ভর করে। Remember-me দিলে refresh lifetime বাড়ে।'
  },
  {
    q: 'Support-এ যোগাযোগ করব কীভাবে?',
    a: 'Support পেজে ticket তৈরি করুন, তারপর ticket thread-এ কথোপকথন চালিয়ে যান।'
  }
]

const faqs = computed(() => (isBangla.value ? faqsBn : faqsEn))
</script>

<template>
  <div class="mx-auto max-w-3xl space-y-4">
    <UCard>
      <template #header>
        <h1 class="text-2xl font-semibold">{{ isBangla ? 'সাধারণ জিজ্ঞাসা (FAQ)' : 'Frequently Asked Questions' }}</h1>
      </template>
      <div class="space-y-3">
        <details
          v-for="item in faqs"
          :key="item.q"
          class="rounded-xl border border-default bg-muted/20 px-4 py-3"
        >
          <summary class="cursor-pointer select-none font-medium">{{ item.q }}</summary>
          <p class="mt-2 text-sm leading-6 text-muted">{{ item.a }}</p>
        </details>
      </div>
    </UCard>
  </div>
</template>

