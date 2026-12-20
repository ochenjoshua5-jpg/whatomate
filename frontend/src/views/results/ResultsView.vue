<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { campaignsService, chatbotService, contactsService } from '@/services/api'
import { useAuthStore } from '@/stores/auth'
import { BarChart3, CheckCheck, Eye, MessageSquare, Sparkles, Users } from '@/lib/icons'

const authStore = useAuthStore()
const loading = ref(true)
const loadError = ref(false)
const customerCount = ref(0)
const automationReplies = ref(0)
const campaigns = ref<any[]>([])

const totals = computed(() => campaigns.value.reduce((total, campaign) => ({
  sent: total.sent + (campaign.sent_count || 0),
  delivered: total.delivered + (campaign.delivered_count || 0),
  read: total.read + (campaign.read_count || 0),
  failed: total.failed + (campaign.failed_count || 0),
}), { sent: 0, delivered: 0, read: 0, failed: 0 }))

const deliveryRate = computed(() => totals.value.sent ? Math.round(totals.value.delivered / totals.value.sent * 100) : 0)
const readRate = computed(() => totals.value.delivered ? Math.round(totals.value.read / totals.value.delivered * 100) : 0)

function unpack(response: any) {
  return response?.data?.data || response?.data || {}
}

async function load() {
  loading.value = true
  loadError.value = false
  try {
    const jobs: Promise<void>[] = []
    if (authStore.hasPermission('campaigns', 'read')) {
      jobs.push(campaignsService.list({ page: 1, limit: 100 }).then(response => {
        campaigns.value = unpack(response).campaigns || []
      }))
    }
    if (authStore.hasPermission('contacts', 'read')) {
      jobs.push(contactsService.list({ page: 1, limit: 1 }).then(response => {
        const data = unpack(response)
        customerCount.value = data.total ?? (data.contacts || []).length
      }))
    }
    if (authStore.hasPermission('settings.chatbot', 'read')) {
      jobs.push(chatbotService.getSettings().then(response => {
        automationReplies.value = unpack(response).stats?.messages_handled || 0
      }))
    }
    await Promise.all(jobs)
  } catch {
    loadError.value = true
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="h-full scroll-y">
    <div class="simple-page vstack gap-6">
      <header class="simple-hero">
        <div class="vstack gap-2">
          <span data-page-icon><BarChart3 :size="20" aria-hidden="true" /></span>
          <h1>Results</h1>
          <p class="text-light">A simple view of how your customer messages are doing.</p>
        </div>
        <button type="button" class="outline" :disabled="loading" @click="load">Refresh</button>
      </header>

      <div v-if="loadError" role="alert" data-variant="danger" class="hstack justify-between gap-3">
        <span>We could not load your results. Your messages are not affected.</span>
        <button type="button" class="small" @click="load">Try again</button>
      </div>

      <section aria-label="Results summary" class="stat-grid">
        <article class="card vstack" data-widget="number">
          <header class="hstack justify-between"><h4>Messages sent</h4><MessageSquare :size="20" aria-hidden="true" /></header>
          <p data-widget-value>{{ loading ? '—' : totals.sent.toLocaleString() }}</p>
          <small class="text-light">Across the bulk sends shown here</small>
        </article>
        <article class="card vstack" data-widget="number">
          <header class="hstack justify-between"><h4>Delivered</h4><CheckCheck :size="20" aria-hidden="true" /></header>
          <p data-widget-value>{{ loading ? '—' : `${deliveryRate}%` }}</p>
          <small class="text-light">{{ totals.delivered.toLocaleString() }} reached a phone</small>
        </article>
        <article class="card vstack" data-widget="number">
          <header class="hstack justify-between"><h4>Read</h4><Eye :size="20" aria-hidden="true" /></header>
          <p data-widget-value>{{ loading ? '—' : `${readRate}%` }}</p>
          <small class="text-light">{{ totals.read.toLocaleString() }} were opened</small>
        </article>
        <article class="card vstack" data-widget="number">
          <header class="hstack justify-between"><h4>Customers</h4><Users :size="20" aria-hidden="true" /></header>
          <p data-widget-value>{{ loading ? '—' : customerCount.toLocaleString() }}</p>
          <small class="text-light">Saved in this workspace</small>
        </article>
        <article class="card vstack" data-widget="number">
          <header class="hstack justify-between"><h4>Automatic replies</h4><Sparkles :size="20" aria-hidden="true" /></header>
          <p data-widget-value>{{ loading ? '—' : automationReplies.toLocaleString() }}</p>
          <small class="text-light">Handled without a first team reply</small>
        </article>
      </section>

      <article class="card vstack gap-4">
        <header>
          <h2>What these numbers mean</h2>
          <p class="text-light">Delivery and read information comes from WhatsApp status updates. A read does not always mean a sale.</p>
        </header>
        <div class="simple-grid">
          <div><strong>Delivered</strong><p class="text-light">WhatsApp reported that the message reached the customer’s phone.</p></div>
          <div><strong>Read</strong><p class="text-light">The customer opened the message and allowed read receipts.</p></div>
          <div><strong>Failed</strong><p class="text-light">{{ totals.failed.toLocaleString() }} messages could not be delivered. Open Send messages to review them.</p></div>
        </div>
        <RouterLink to="/send">View sent messages</RouterLink>
      </article>
    </div>
  </div>
</template>
