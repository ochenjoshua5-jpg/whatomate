<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { campaignsService } from '@/services/api'
import { useAuthStore } from '@/stores/auth'
import { Megaphone, Plus, CheckCheck, Eye, AlertCircle, ArrowRight } from '@/lib/icons'
import { formatDate } from '@/lib/utils'

const authStore = useAuthStore()
const route = useRoute()
const loading = ref(true)
const failed = ref(false)
const campaigns = ref<any[]>([])
const canWrite = computed(() => authStore.hasPermission('campaigns', 'write'))

function unpack(response: any) {
  return response?.data?.data || response?.data || {}
}

async function load() {
  loading.value = true
  failed.value = false
  try {
    const response = await campaignsService.list({ page: 1, limit: 30 })
    campaigns.value = unpack(response).campaigns || []
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

function statusText(status: string) {
  const labels: Record<string, string> = {
    draft: 'Draft', scheduled: 'Scheduled', queued: 'Waiting to send', processing: 'Sending', running: 'Sending',
    paused: 'Paused', completed: 'Finished', failed: 'Needs attention', cancelled: 'Cancelled',
  }
  return labels[status] || status
}

function statusTone(status: string) {
  if (status === 'completed') return 'success'
  if (['failed', 'cancelled'].includes(status)) return 'danger'
  if (['queued', 'processing', 'running'].includes(status)) return 'info'
  if (status === 'paused') return 'warning'
  return 'neutral'
}

onMounted(load)
</script>

<template>
  <div class="h-full scroll-y">
    <div class="simple-page vstack gap-6">
      <header class="simple-hero">
        <div class="vstack gap-2">
          <span data-page-icon><Megaphone :size="20" aria-hidden="true" /></span>
          <h1>Send messages</h1>
          <p class="text-light">Send an approved WhatsApp message to customers who agreed to hear from you.</p>
        </div>
        <RouterLink v-if="canWrite" to="/send/new" class="button large"><Plus :size="20" aria-hidden="true" />New message</RouterLink>
      </header>

      <div v-if="route.query.sent" role="status" data-variant="success">
        <strong>Your message is queued.</strong> You can leave this page while it sends.
      </div>

      <div v-if="failed" role="alert" data-variant="danger" class="hstack justify-between gap-3">
        <span>We could not load sent messages.</span><button type="button" class="small" @click="load">Try again</button>
      </div>

      <section aria-labelledby="recent-sends-heading" class="vstack gap-3">
        <h2 id="recent-sends-heading">Recent sends</h2>
        <div v-if="loading" class="card" aria-busy="true">Loading messages…</div>
        <article v-else-if="!campaigns.length" class="card" data-empty>
          <Megaphone :size="36" aria-hidden="true" />
          <h3>No messages sent yet</h3>
          <p class="text-light">Your first bulk message takes three short steps.</p>
          <RouterLink v-if="canWrite" to="/send/new" class="button">Create your first message</RouterLink>
        </article>
        <div v-else class="vstack gap-3">
          <article v-for="campaign in campaigns" :key="campaign.id" class="card vstack gap-3">
            <header class="hstack justify-between flex-wrap gap-3">
              <div><h3>{{ campaign.name }}</h3><small class="text-light">Created {{ formatDate(campaign.created_at) }}</small></div>
              <span class="badge" :data-status="statusTone(campaign.status)">{{ statusText(campaign.status) }}</span>
            </header>
            <div class="simple-grid">
              <div class="hstack gap-2"><Megaphone :size="18" aria-hidden="true" /><span><strong>{{ campaign.sent_count || 0 }}</strong><small class="block text-light">Sent</small></span></div>
              <div class="hstack gap-2"><CheckCheck :size="18" aria-hidden="true" /><span><strong>{{ campaign.delivered_count || 0 }}</strong><small class="block text-light">Delivered</small></span></div>
              <div class="hstack gap-2"><Eye :size="18" aria-hidden="true" /><span><strong>{{ campaign.read_count || 0 }}</strong><small class="block text-light">Read</small></span></div>
              <div v-if="campaign.failed_count" class="hstack gap-2"><AlertCircle :size="18" aria-hidden="true" /><span><strong>{{ campaign.failed_count }}</strong><small class="block text-light">Failed</small></span></div>
            </div>
            <RouterLink :to="`/campaigns/${campaign.id}`">View details <ArrowRight :size="16" aria-hidden="true" /></RouterLink>
          </article>
        </div>
      </section>
    </div>
  </div>
</template>
