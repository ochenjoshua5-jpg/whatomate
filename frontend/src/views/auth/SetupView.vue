<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { setupService } from '@/services/api'
import { useAuthStore } from '@/stores/auth'
import { markSetupComplete } from '@/router'
import { MessageSquare, ShieldCheck, Eye, EyeOff, CheckCircle2 } from '@/lib/icons'

const router = useRouter()
const authStore = useAuthStore()
const businessName = ref('')
const fullName = ref('')
const email = ref('')
const password = ref('')
const confirmPassword = ref('')
const showPassword = ref(false)
const submitting = ref(false)
const error = ref('')

const passwordRules = computed(() => [
  { label: 'At least 12 characters', met: password.value.length >= 12 },
  { label: 'Passwords match', met: Boolean(password.value) && password.value === confirmPassword.value },
])
const valid = computed(() => businessName.value.trim().length >= 2 && fullName.value.trim().length >= 2 && /\S+@\S+\.\S+/.test(email.value) && passwordRules.value.every(rule => rule.met))

async function submit() {
  if (!valid.value || submitting.value) return
  submitting.value = true
  error.value = ''
  try {
    const response = await setupService.complete({
      business_name: businessName.value.trim(),
      full_name: fullName.value.trim(),
      email: email.value.trim().toLowerCase(),
      password: password.value,
    })
    const user = (response.data as any).data?.user || (response.data as any).user
    if (!user) throw new Error('Owner was created but sign-in did not finish')
    authStore.setAuth({ user })
    markSetupComplete()
    await router.replace('/')
  } catch (err: any) {
    if (err.response?.status === 409) {
      markSetupComplete()
      error.value = 'This app is already set up. Go to sign in.'
    } else {
      error.value = err.response?.data?.message || 'We could not finish setup. Check your details and try again.'
    }
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="setup-page scroll-y">
    <div class="setup-wrap vstack gap-5">
      <header class="vstack gap-3 align-center">
        <span class="setup-logo"><MessageSquare :size="32" aria-hidden="true" /></span>
        <div class="align-center"><h1>Set up your business</h1><p class="text-light">Create the owner account. This can only be done once.</p></div>
      </header>

      <ol class="wizard-steps" aria-label="Setup progress">
        <li aria-current="step"><strong>1</strong> <span>Business owner</span></li>
        <li><strong>2</strong> <span>Connect WhatsApp</span></li>
        <li><strong>3</strong> <span>Send a test</span></li>
      </ol>

      <article class="card vstack gap-5">
        <header><h2>Tell us about you</h2><p class="text-light">You will use this email and password to sign in.</p></header>
        <form class="vstack gap-4" @submit.prevent="submit">
          <label data-field>Business name<input v-model="businessName" required minlength="2" maxlength="120" autocomplete="organization" placeholder="Amina's Shop" /></label>
          <label data-field>Your full name<input v-model="fullName" required minlength="2" maxlength="120" autocomplete="name" placeholder="Amina N." /></label>
          <label data-field>Email address<input v-model="email" required type="email" autocomplete="email" placeholder="you@example.com" /></label>
          <label data-field>
            Password
            <span class="relative block">
              <input v-model="password" required :type="showPassword ? 'text' : 'password'" minlength="12" maxlength="200" autocomplete="new-password" class="w-100" />
              <button type="button" class="ghost icon password-toggle" :aria-label="showPassword ? 'Hide password' : 'Show password'" @click="showPassword = !showPassword">
                <EyeOff v-if="showPassword" :size="18" aria-hidden="true" /><Eye v-else :size="18" aria-hidden="true" />
              </button>
            </span>
          </label>
          <label data-field>Confirm password<input v-model="confirmPassword" required :type="showPassword ? 'text' : 'password'" minlength="12" maxlength="200" autocomplete="new-password" /></label>
          <ul class="unstyled vstack gap-1" aria-live="polite">
            <li v-for="rule in passwordRules" :key="rule.label" class="hstack gap-2" :class="rule.met ? '' : 'text-light'">
              <CheckCircle2 :size="16" aria-hidden="true" />{{ rule.label }}
            </li>
          </ul>
          <div v-if="error" role="alert" data-variant="danger">{{ error }} <RouterLink v-if="error.includes('already set up')" to="/login">Sign in</RouterLink></div>
          <button type="submit" class="large w-100" :disabled="!valid || submitting" :aria-busy="submitting">
            <ShieldCheck :size="20" aria-hidden="true" />Create owner account
          </button>
        </form>
      </article>
      <p class="align-center text-light">Your password is stored as a secure hash. Whatomate never shows it back to you.</p>
    </div>
  </main>
</template>

<style scoped>
.setup-page{min-height:100dvh;padding:clamp(1rem,4vw,3rem);background:var(--background)}
.setup-wrap{width:min(100%,34rem);margin-inline:auto}.setup-logo{display:grid;place-items:center;width:4rem;height:4rem;border-radius:1rem;color:var(--primary-foreground);background:var(--primary)}
.setup-page :is(h1,h2,p){margin:0}.password-toggle{position:absolute;inset-inline-end:.25rem;top:50%;translate:0 -50%}.relative input{padding-inline-end:3rem}
</style>
