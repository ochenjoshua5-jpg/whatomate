<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { accountsService, campaignsService, templatesService } from '@/services/api'
import { toast } from '@/lib/toast'
import { ArrowLeft, ArrowRight, Check, Megaphone, ShieldCheck, Users } from '@/lib/icons'

interface Account { id: string; name: string; status?: string; phone_number?: string }
interface Template { id: string; name: string; display_name?: string; body_content?: string; status: string; language?: string; header_type?: string }
interface Recipient { phone_number: string; recipient_name?: string; template_params?: Record<string, string> }

const router = useRouter()
const step = ref(1)
const accounts = ref<Account[]>([])
const templates = ref<Template[]>([])
const loadingChoices = ref(true)
const loadingTemplates = ref(false)
const sending = ref(false)
const recipientText = ref('')
const confirmedOptIn = ref(false)
const accountName = ref('')
const templateId = ref('')
const campaignName = ref(`Customer update — ${new Date().toLocaleDateString()}`)
const parameterValues = ref<Record<string, string>>({})

function unpack(response: any) {
  return response?.data?.data || response?.data || {}
}

const recipients = computed<Recipient[]>(() => {
  const seen = new Set<string>()
  const parsed: Recipient[] = []
  for (const line of recipientText.value.split(/\r?\n/)) {
    const value = line.trim()
    if (!value) continue
    const parts = value.split(',').map(part => part.trim())
    const rawPhone = parts.length > 1 ? parts[parts.length - 1] : parts[0]
    const name = parts.length > 1 ? parts.slice(0, -1).join(', ') : ''
    const phone = rawPhone.replace(/[^0-9]/g, '')
    if (phone.length < 7 || phone.length > 15 || seen.has(phone)) continue
    seen.add(phone)
    parsed.push({ phone_number: phone, recipient_name: name || undefined })
  }
  return parsed
})

const invalidLineCount = computed(() => recipientText.value.split(/\r?\n/).filter(line => line.trim()).length - recipients.value.length)
const selectedTemplate = computed(() => templates.value.find(template => template.id === templateId.value) || null)
const mediaTemplate = computed(() => ['IMAGE', 'VIDEO', 'DOCUMENT'].includes(selectedTemplate.value?.header_type || ''))
const parameterNames = computed(() => {
  const text = selectedTemplate.value?.body_content || ''
  const matches = text.match(/\{\{([^}]+)\}\}/g) || []
  return [...new Set(matches.map(match => match.replace(/[{}]/g, '').trim()))]
})
const parametersReady = computed(() => parameterNames.value.every(name => parameterValues.value[name]?.trim()))
const canContinueRecipients = computed(() => recipients.value.length > 0 && confirmedOptIn.value)
const canContinueMessage = computed(() => accountName.value && templateId.value && campaignName.value.trim() && parametersReady.value && !mediaTemplate.value)

watch(accountName, async name => {
  templateId.value = ''
  templates.value = []
  if (!name) return
  loadingTemplates.value = true
  try {
    const response = await templatesService.list({ status: 'APPROVED', account: name, limit: 100 })
    templates.value = unpack(response).templates || []
  } catch {
    toast.error('We could not load approved messages for this number.')
  } finally {
    loadingTemplates.value = false
  }
})

watch(templateId, () => { parameterValues.value = {} })

onMounted(async () => {
  try {
    const response = await accountsService.list()
    accounts.value = unpack(response).accounts || []
    const active = accounts.value.find(account => account.status === 'active') || accounts.value[0]
    if (active) accountName.value = active.name
  } catch {
    toast.error('We could not load your connected WhatsApp numbers.')
  } finally {
    loadingChoices.value = false
  }
})

async function send() {
  if (!canContinueMessage.value || sending.value) return
  sending.value = true
  let campaignId = ''
  try {
    const createdResponse = await campaignsService.create({
      name: campaignName.value.trim(),
      whatsapp_account: accountName.value,
      template_id: templateId.value,
    })
    const campaign = unpack(createdResponse)
    campaignId = campaign.id
    const params = Object.fromEntries(Object.entries(parameterValues.value).map(([key, value]) => [key, value.trim()]))
    await campaignsService.addRecipients(campaignId, recipients.value.map(recipient => ({
      ...recipient,
      template_params: Object.keys(params).length ? params : undefined,
    })))
    await campaignsService.start(campaignId)
    toast.success('Your message is queued', { description: `It will be sent to ${recipients.value.length} customers.` })
    router.replace({ path: '/send', query: { sent: campaignId } })
  } catch {
    toast.error(campaignId ? 'The message was saved as a draft, but it was not sent.' : 'We could not create this message. Nothing was sent.', {
      description: campaignId ? 'Open the draft details to fix the problem safely.' : 'Check your connection and try again.',
    })
    if (campaignId) router.push(`/campaigns/${campaignId}`)
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <div class="h-full scroll-y">
    <div class="simple-page">
      <div class="wizard-shell vstack gap-5">
        <header class="vstack gap-3">
          <RouterLink to="/send" class="hstack gap-2"><ArrowLeft :size="16" aria-hidden="true" />Back to sent messages</RouterLink>
          <div><h1>Send a message</h1><p class="text-light">Three steps. You will review everything before sending.</p></div>
          <ol class="wizard-steps" aria-label="Send message steps">
            <li :aria-current="step === 1 ? 'step' : undefined"><strong>1</strong> <span>Customers</span></li>
            <li :aria-current="step === 2 ? 'step' : undefined"><strong>2</strong> <span>Message</span></li>
            <li :aria-current="step === 3 ? 'step' : undefined"><strong>3</strong> <span>Review</span></li>
          </ol>
        </header>

        <article v-if="step === 1" class="card vstack gap-4">
          <header class="hstack gap-3"><span data-page-icon><Users :size="20" aria-hidden="true" /></span><div><h2>Who should receive it?</h2><p class="text-light">Add one customer per line. Use a country code, for example 256700123456.</p></div></header>
          <label data-field>
            Customer phone numbers
            <textarea v-model="recipientText" class="phone-list" placeholder="Amina, 256700123456&#10;John, 256711234567" aria-describedby="recipient-help" />
          </label>
          <p id="recipient-help" class="text-light">You can write “Name, phone” or only the phone number. Duplicate numbers are removed.</p>
          <div v-if="recipientText.trim()" role="status" :data-variant="invalidLineCount ? 'warning' : 'success'">
            {{ recipients.length }} valid {{ recipients.length === 1 ? 'customer' : 'customers' }}<span v-if="invalidLineCount">. {{ invalidLineCount }} lines need a valid, unique phone number.</span>
          </div>
          <label class="hstack items-start gap-3">
            <input v-model="confirmedOptIn" type="checkbox" />
            <span><strong>These customers agreed to receive this kind of message.</strong><small class="block text-light">Keep your proof of permission. Do not send to bought or scraped lists.</small></span>
          </label>
          <footer class="hstack justify-end"><button type="button" :disabled="!canContinueRecipients" @click="step = 2">Choose message <ArrowRight :size="18" aria-hidden="true" /></button></footer>
        </article>

        <article v-else-if="step === 2" class="card vstack gap-4">
          <header class="hstack gap-3"><span data-page-icon><Megaphone :size="20" aria-hidden="true" /></span><div><h2>What do you want to send?</h2><p class="text-light">WhatsApp requires an approved message for a bulk send.</p></div></header>
          <div v-if="!loadingChoices && !accounts.length" role="alert" data-variant="warning">
            <strong>No WhatsApp number is connected.</strong> Ask an admin to connect one before sending.
            <RouterLink to="/settings/accounts">Connect a number</RouterLink>
          </div>
          <label data-field>
            Connected WhatsApp number
            <select v-model="accountName" :disabled="loadingChoices">
              <option value="">Choose a number</option>
              <option v-for="account in accounts" :key="account.id" :value="account.name">{{ account.phone_number || account.name }}</option>
            </select>
          </label>
          <label data-field>
            Approved message
            <select v-model="templateId" :disabled="!accountName || loadingTemplates">
              <option value="">{{ loadingTemplates ? 'Loading approved messages…' : 'Choose a message' }}</option>
              <option v-for="template in templates" :key="template.id" :value="template.id">{{ template.display_name || template.name }}{{ template.language ? ` · ${template.language}` : '' }}</option>
            </select>
          </label>
          <div v-if="selectedTemplate" class="card vstack gap-2" data-variant="secondary">
            <small class="text-light">Message preview</small><p class="pre-wrap">{{ selectedTemplate.body_content }}</p>
          </div>
          <div v-if="mediaTemplate" role="alert" data-variant="warning">This message needs an image, video, or file. Open Advanced tools to send it safely.</div>
          <label v-for="(name, index) in parameterNames" :key="name" data-field>
            Value for {{ name || `field ${index + 1}` }}
            <input v-model="parameterValues[name]" :placeholder="`Enter ${name || `field ${index + 1}`}`" />
          </label>
          <label data-field>Message name<input v-model="campaignName" maxlength="100" /></label>
          <footer class="hstack justify-between gap-3"><button type="button" class="outline" @click="step = 1"><ArrowLeft :size="18" aria-hidden="true" />Back</button><button type="button" :disabled="!canContinueMessage" @click="step = 3">Review <ArrowRight :size="18" aria-hidden="true" /></button></footer>
        </article>

        <article v-else class="card vstack gap-5">
          <header class="hstack gap-3"><span data-page-icon><ShieldCheck :size="20" aria-hidden="true" /></span><div><h2>Review before sending</h2><p class="text-light">Nothing has been sent yet.</p></div></header>
          <dl data-facts>
            <dt>Customers</dt><dd><strong>{{ recipients.length }}</strong> opted-in {{ recipients.length === 1 ? 'customer' : 'customers' }}</dd>
            <dt>WhatsApp number</dt><dd>{{ accounts.find(account => account.name === accountName)?.phone_number || accountName }}</dd>
            <dt>Approved message</dt><dd>{{ selectedTemplate?.display_name || selectedTemplate?.name }}</dd>
            <dt>Message name</dt><dd>{{ campaignName }}</dd>
            <dt>Timing</dt><dd>Send now</dd>
          </dl>
          <div role="note" data-variant="warning">
            <strong>Cost estimate is not shown yet.</strong> Meta may charge for delivered template messages. Current official Meta pricing must be configured before Whatomate can show a reliable estimate.
          </div>
          <div role="note" data-variant="info">WhatsApp may slow or stop a send based on your number quality and messaging limit. You can follow progress on the next screen.</div>
          <details><summary>Preview message</summary><p class="pre-wrap p-3">{{ selectedTemplate?.body_content }}</p></details>
          <footer class="hstack justify-between gap-3"><button type="button" class="outline" :disabled="sending" @click="step = 2"><ArrowLeft :size="18" aria-hidden="true" />Back</button><button type="button" :disabled="sending" :aria-busy="sending" @click="send"><Check :size="18" aria-hidden="true" />Send to {{ recipients.length }}</button></footer>
        </article>
      </div>
    </div>
  </div>
</template>
