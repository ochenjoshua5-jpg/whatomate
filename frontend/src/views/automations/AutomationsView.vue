<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { chatbotService } from '@/services/api'
import { useAuthStore } from '@/stores/auth'
import { toast } from '@/lib/toast'
import { Sparkles, Clock, Calendar, Store, Info, UserPlus, Power, Settings2 } from '@/lib/icons'
import { useAdvancedMode } from '@/composables/useAdvancedMode'

interface AutomationSettings {
  enabled: boolean
  greeting_message: string
  fallback_message: string
  ai_enabled: boolean
}

interface Playbook {
  id: string
  name: string
  description: string
  icon: any
  greeting: string
  fallback: string
}

const authStore = useAuthStore()
const { advancedMode } = useAdvancedMode()
const loading = ref(true)
const saving = ref<string | null>(null)
const settings = ref<AutomationSettings>({ enabled: false, greeting_message: '', fallback_message: '', ai_enabled: false })
const canWrite = computed(() => authStore.hasPermission('settings.chatbot', 'write'))

const playbooks: Playbook[] = [
  {
    id: 'welcome',
    name: 'Welcome and business hours',
    description: 'Welcome customers, explain when your team replies, and ask how you can help.',
    icon: Clock,
    greeting: 'Hello! Thanks for contacting us. How can we help you today? A team member will reply as soon as possible during business hours.',
    fallback: 'Thanks for your message. I am passing this to a team member who can help.',
  },
  {
    id: 'appointments',
    name: 'Appointment requests',
    description: 'Ask what service and date the customer wants, then let your team confirm it.',
    icon: Calendar,
    greeting: 'Hello! To request an appointment, please tell us the service you need and your preferred date and time.',
    fallback: 'Thank you. A team member will check availability and confirm your appointment.',
  },
  {
    id: 'orders',
    name: 'Order questions',
    description: 'Collect an order number so your team can answer faster.',
    icon: Store,
    greeting: 'Hello! Are you placing a new order or checking an existing one? If you have an order number, please send it here.',
    fallback: 'Thank you. A team member will check your order and reply soon.',
  },
  {
    id: 'faq',
    name: 'Common questions',
    description: 'Invite questions about prices, location, opening times, or services.',
    icon: Info,
    greeting: 'Hello! You can ask us about our prices, services, location, or opening times. What would you like to know?',
    fallback: 'I do not have a sure answer yet. A team member will help you.',
  },
  {
    id: 'leads',
    name: 'New customer follow-up',
    description: 'Ask what a new customer needs and how they want your team to help.',
    icon: UserPlus,
    greeting: 'Welcome! Please tell us what you are looking for and the best time for our team to contact you.',
    fallback: 'Thanks. A team member will follow up with you soon.',
  },
]

const activePlaybook = computed(() => playbooks.find(playbook => playbook.greeting === settings.value.greeting_message)?.id || null)

function unpack(response: any) {
  return response?.data?.data || response?.data || {}
}

async function load() {
  loading.value = true
  try {
    const response = await chatbotService.getSettings()
    settings.value = { ...settings.value, ...(unpack(response).settings || {}) }
  } catch {
    toast.error('We could not load automatic replies. Please try again.')
  } finally {
    loading.value = false
  }
}

async function activate(playbook: Playbook) {
  if (!canWrite.value) return
  saving.value = playbook.id
  try {
    await chatbotService.updateSettings({
      enabled: true,
      greeting_message: playbook.greeting,
      fallback_message: playbook.fallback,
      session_timeout_minutes: 30,
    })
    settings.value = { ...settings.value, enabled: true, greeting_message: playbook.greeting, fallback_message: playbook.fallback }
    toast.success(`${playbook.name} is on`, { description: 'New conversations will use this reply. You can pause it any time.' })
  } catch {
    toast.error('We could not turn on this reply. Nothing was changed.')
  } finally {
    saving.value = null
  }
}

async function toggleEnabled() {
  if (!canWrite.value) return
  saving.value = 'toggle'
  try {
    const enabled = !settings.value.enabled
    await chatbotService.updateSettings({ enabled })
    settings.value.enabled = enabled
    toast.success(enabled ? 'Automatic replies are on' : 'Automatic replies are paused')
  } catch {
    toast.error('We could not change automatic replies. Please try again.')
  } finally {
    saving.value = null
  }
}

onMounted(load)
</script>

<template>
  <div class="h-full scroll-y">
    <div class="simple-page vstack gap-6">
      <header class="simple-hero">
        <div class="vstack gap-2">
          <span data-page-icon><Sparkles :size="20" aria-hidden="true" /></span>
          <h1>Automations</h1>
          <p class="text-light">Choose a ready-made reply. You can change the words later.</p>
        </div>
        <button v-if="settings.greeting_message && canWrite" type="button" class="outline" :disabled="saving !== null" @click="toggleEnabled">
          <Power :size="18" aria-hidden="true" />
          {{ settings.enabled ? 'Pause replies' : 'Turn replies on' }}
        </button>
      </header>

      <div v-if="!loading && settings.enabled" role="status" data-variant="success" class="hstack gap-3">
        <span><strong>Automatic replies are on.</strong> A team member can take over any chat at any time.</span>
      </div>
      <div v-else-if="!loading && settings.greeting_message" role="status" data-variant="warning">
        Your reply is saved but paused. Customers will wait for a team member.
      </div>

      <section aria-labelledby="playbooks-heading" class="vstack gap-3">
        <div>
          <h2 id="playbooks-heading">Start with a playbook</h2>
          <p class="text-light">Activating a playbook replaces the current welcome and fallback replies. It does not send a message by itself.</p>
        </div>
        <div class="simple-grid">
          <article v-for="playbook in playbooks" :key="playbook.id" class="card vstack gap-4">
            <header class="hstack gap-3">
              <span data-page-icon><component :is="playbook.icon" :size="20" aria-hidden="true" /></span>
              <div class="flex-1"><h3>{{ playbook.name }}</h3><p class="text-light">{{ playbook.description }}</p></div>
            </header>
            <details>
              <summary>Preview the reply</summary>
              <div class="vstack gap-2 p-3">
                <small class="text-light">First reply</small>
                <p>{{ playbook.greeting }}</p>
                <small class="text-light">When it needs a person</small>
                <p>{{ playbook.fallback }}</p>
              </div>
            </details>
            <button
              type="button"
              :class="activePlaybook === playbook.id && settings.enabled ? 'outline' : ''"
              :disabled="!canWrite || saving !== null || (activePlaybook === playbook.id && settings.enabled)"
              :aria-busy="saving === playbook.id"
              @click="activate(playbook)"
            >
              {{ activePlaybook === playbook.id && settings.enabled ? 'Active' : 'Activate playbook' }}
            </button>
          </article>
        </div>
      </section>

      <article class="card vstack gap-3">
        <header><h2>Need a person?</h2></header>
        <p>When an automatic reply cannot help, it tells the customer that a team member will reply. Your team can open the chat and take over.</p>
        <RouterLink to="/chat">Open chats</RouterLink>
      </article>

      <article v-if="advancedMode" class="card hstack justify-between flex-wrap gap-3">
        <div><strong>Advanced automation builder</strong><p class="text-light">Use keywords, visual flows, AI information, and team handoff rules.</p></div>
        <RouterLink to="/chatbot" class="button outline"><Settings2 :size="18" aria-hidden="true" />Open advanced tools</RouterLink>
      </article>
    </div>
  </div>
</template>
