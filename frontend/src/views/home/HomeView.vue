<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { accountsService, campaignsService, chatbotService, contactsService } from '@/services/api'
import { MessageSquare, Megaphone, Sparkles, Users, CheckCircle2, CircleDot, ArrowRight, Settings } from '@/lib/icons'

const authStore = useAuthStore()
const loading = ref(true)
const accountCount = ref(0)
const customerCount = ref(0)
const unreadCount = ref(0)
const sentCount = ref(0)
const automationOn = ref(false)

const firstName = computed(() => authStore.user?.full_name?.trim().split(/\s+/)[0] || 'there')
const canConnect = computed(() => authStore.hasPermission('accounts', 'read'))
const canSend = computed(() => authStore.hasPermission('campaigns', 'read'))
const canAutomate = computed(() => authStore.hasPermission('settings.chatbot', 'read'))

const setupSteps = computed(() => [
  { label: 'Business account created', done: true, to: '/profile' },
  { label: 'WhatsApp number connected', done: accountCount.value > 0, to: '/settings/accounts' },
  { label: 'First customer added', done: customerCount.value > 0, to: '/contacts' },
  { label: 'Automatic reply turned on', done: automationOn.value, to: '/automations' },
])
const completedSteps = computed(() => setupSteps.value.filter(step => step.done).length)

function unpack(response: any) {
  return response?.data?.data || response?.data || {}
}

onMounted(async () => {
  const requests: Promise<void>[] = []
  if (authStore.hasPermission('accounts', 'read')) {
    requests.push(accountsService.list().then(response => {
      accountCount.value = (unpack(response).accounts || []).length
    }).catch(() => undefined))
  }
  if (authStore.hasPermission('contacts', 'read')) {
    requests.push(contactsService.list({ page: 1, limit: 50 }).then(response => {
      const data = unpack(response)
      const contacts = data.contacts || []
      customerCount.value = data.total ?? contacts.length
      unreadCount.value = contacts.reduce((sum: number, contact: any) => sum + (contact.unread_count || 0), 0)
    }).catch(() => undefined))
  }
  if (canSend.value) {
    requests.push(campaignsService.list({ page: 1, limit: 25 }).then(response => {
      sentCount.value = (unpack(response).campaigns || []).reduce((sum: number, campaign: any) => sum + (campaign.sent_count || 0), 0)
    }).catch(() => undefined))
  }
  if (canAutomate.value) {
    requests.push(chatbotService.getSettings().then(response => {
      automationOn.value = Boolean(unpack(response).settings?.enabled)
    }).catch(() => undefined))
  }
  await Promise.all(requests)
  loading.value = false
})
</script>

<template>
  <div class="h-full scroll-y">
    <div class="simple-page vstack gap-6">
      <section class="simple-hero">
        <div class="vstack gap-2">
          <small class="text-light">{{ authStore.user?.organization_name || 'Your business' }}</small>
          <h1>Good to see you, {{ firstName }}.</h1>
          <p class="text-light">Reply to customers, send an update, or turn on a helpful automatic reply.</p>
        </div>
        <RouterLink v-if="unreadCount > 0" to="/chat" class="button large">
          <MessageSquare :size="20" aria-hidden="true" />
          Reply to {{ unreadCount }} unread {{ unreadCount === 1 ? 'message' : 'messages' }}
        </RouterLink>
        <RouterLink v-else to="/chat" class="button large">
          <MessageSquare :size="20" aria-hidden="true" />
          Open chats
        </RouterLink>
      </section>

      <section aria-labelledby="today-heading" class="vstack gap-3">
        <div class="hstack justify-between"><h2 id="today-heading">Today</h2><RouterLink to="/results">See results</RouterLink></div>
        <div class="stat-grid">
          <article class="card vstack" data-widget="number">
            <header><h4>Unread messages</h4></header>
            <p data-widget-value>{{ loading ? '—' : unreadCount.toLocaleString() }}</p>
            <small class="text-light">Waiting for your team</small>
          </article>
          <article class="card vstack" data-widget="number">
            <header><h4>Customers</h4></header>
            <p data-widget-value>{{ loading ? '—' : customerCount.toLocaleString() }}</p>
            <small class="text-light">Saved in this workspace</small>
          </article>
          <article class="card vstack" data-widget="number">
            <header><h4>Messages sent</h4></header>
            <p data-widget-value>{{ loading ? '—' : sentCount.toLocaleString() }}</p>
            <small class="text-light">From recent bulk sends</small>
          </article>
          <article class="card vstack" data-widget="number">
            <header><h4>Automatic replies</h4></header>
            <p data-widget-value>{{ loading ? '—' : automationOn ? 'On' : 'Off' }}</p>
            <small class="text-light">You can pause them any time</small>
          </article>
        </div>
      </section>

      <section aria-labelledby="quick-actions-heading" class="vstack gap-3">
        <h2 id="quick-actions-heading">What would you like to do?</h2>
        <div class="simple-actions">
          <RouterLink to="/chat" class="card simple-action vstack gap-2">
            <MessageSquare :size="24" aria-hidden="true" />
            <strong>Reply to a customer</strong>
            <small>Read and answer WhatsApp messages.</small>
          </RouterLink>
          <RouterLink v-if="canSend" to="/send/new" class="card simple-action vstack gap-2">
            <Megaphone :size="24" aria-hidden="true" />
            <strong>Send to many</strong>
            <small>Use an approved message for opted-in customers.</small>
          </RouterLink>
          <RouterLink v-if="canAutomate" to="/automations" class="card simple-action vstack gap-2">
            <Sparkles :size="24" aria-hidden="true" />
            <strong>Set up an automatic reply</strong>
            <small>Start from a ready-made business playbook.</small>
          </RouterLink>
          <RouterLink to="/contacts" class="card simple-action vstack gap-2">
            <Users :size="24" aria-hidden="true" />
            <strong>Add a customer</strong>
            <small>Save a phone number and start a chat.</small>
          </RouterLink>
        </div>
      </section>

      <section v-if="completedSteps < setupSteps.length" aria-labelledby="setup-heading">
        <article class="card vstack gap-4">
          <header class="hstack justify-between flex-wrap gap-2">
            <div>
              <h2 id="setup-heading">Finish setting up</h2>
              <p class="text-light">{{ completedSteps }} of {{ setupSteps.length }} steps complete</p>
            </div>
            <Settings :size="24" aria-hidden="true" />
          </header>
          <progress class="setup-progress" :value="completedSteps" :max="setupSteps.length">{{ completedSteps }} of {{ setupSteps.length }}</progress>
          <ul class="vstack gap-2 unstyled">
            <li v-for="step in setupSteps" :key="step.label" class="hstack gap-3">
              <CheckCircle2 v-if="step.done" :size="20" class="text-success" aria-hidden="true" />
              <CircleDot v-else :size="20" class="text-light" aria-hidden="true" />
              <span class="flex-1">{{ step.label }}</span>
              <RouterLink v-if="!step.done && (step.to !== '/settings/accounts' || canConnect)" :to="step.to" :aria-label="`Do step: ${step.label}`">
                Start <ArrowRight :size="16" aria-hidden="true" />
              </RouterLink>
            </li>
          </ul>
        </article>
      </section>
    </div>
  </div>
</template>
