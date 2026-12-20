import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'
import { i18n, initLocale } from './i18n'

import './assets/fonts.css'
// Oat UI from the pinned npm package (@knadh/oat); bundled by Vite, so it's still self-hosted.
import '@knadh/oat/oat.min.css'
import '@knadh/oat/js/index.js'
import './assets/theme.css'
import './assets/layout.css'

const app = createApp(App)

app.use(createPinia())
app.use(router)
app.use(i18n)

await initLocale()
app.mount('#app')

// Keep customer data online-only, but cache the application shell so an
// installed app can explain that it is offline and recover cleanly.
if ('serviceWorker' in navigator && import.meta.env.PROD) {
  window.addEventListener('load', () => {
    const configuredBase = ((window as any).__BASE_PATH__ ?? '').replace(/\/$/, '')
    const serviceWorkerURL = `${configuredBase}/sw.js` || '/sw.js'
    const scope = `${configuredBase}/` || '/'
    navigator.serviceWorker.register(serviceWorkerURL, { scope }).catch(() => undefined)
  })
}
