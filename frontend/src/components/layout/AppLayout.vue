<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/stores/auth'
import { MessageSquare, Menu } from '@/lib/icons'
import { wsService } from '@/services/websocket'
import { authService } from '@/services/api'
import OrganizationSwitcher from './OrganizationSwitcher.vue'
import UserMenu from './UserMenu.vue'
import SettingsNav from './SettingsNav.vue'
import ActiveCallPanel from '@/components/calling/ActiveCallPanel.vue'
import { ScrollToTop } from '@/components/shared'
import { navigationSections, simpleNavigationItems, type NavItem, type NavSection } from './navigation'
import { useAdvancedMode } from '@/composables/useAdvancedMode'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const { advancedMode } = useAdvancedMode()
const layout = ref<HTMLElement | null>(null)

const branding: { name?: string; logo_url?: string } = (window as any).__BRANDING__ ?? {}
const appName = branding.name || 'Whatomate'
const logoUrl = branding.logo_url || ''

onMounted(() => {
  if (!authStore.isAuthenticated) return
  authStore.refreshUserData()
  wsService.connect(async () => {
    try {
      const response = await authService.getWSToken()
      return response.data.data.token
    } catch {
      return null
    }
  })
})

function canSee(item: NavItem) {
  if (item.childPermissions) return item.childPermissions.some(permission => authStore.hasPermission(permission, 'read'))
  return !item.permission || authStore.hasPermission(item.permission, 'read')
}

function isItemActive(path: string) {
  if (path === '/chat') return route.path.startsWith('/chat') && !route.path.startsWith('/chatbot')
  if (path === '/contacts') return route.path.startsWith('/contacts')
  if (path === '/send') return route.path.startsWith('/send')
  if (path === '/automations') return route.path.startsWith('/automations')
  if (path === '/results') return route.path.startsWith('/results')
  if (path === '/advanced/dashboard') return route.path === '/advanced/dashboard'
  return route.path === path || (path !== '/' && route.path.startsWith(`${path}/`))
}

function filterItems(items: NavSection['items']) {
  return items.filter(canSee).map(item => {
    const children = item.children?.filter(canSee)
    let path = item.path
    if (item.childPermissions && item.permission && !authStore.hasPermission(item.permission, 'read') && children?.length) {
      path = children[0].path
    }
    return { ...item, path, active: isItemActive(item.path), children }
  })
}

const navSections = computed(() => navigationSections
  .filter(section => !section.advanced || advancedMode.value)
  .map(section => ({ ...section, items: filterItems(section.items) }))
  .filter(section => section.items.length > 0))

const mainSections = computed(() => navSections.value.filter(section => !section.pinBottom))
const bottomSections = computed(() => navSections.value.filter(section => section.pinBottom))
const mobileItems = computed(() => simpleNavigationItems.filter(canSee).map(item => ({ ...item, active: isItemActive(item.path) })))
const isSettings = computed(() => route.path === '/settings' || route.path.startsWith('/settings/'))

const sidebarOpen = ref(false)
let observer: MutationObserver | null = null
onMounted(() => {
  if (!layout.value) return
  sidebarOpen.value = layout.value.hasAttribute('data-sidebar-open')
  observer = new MutationObserver(() => {
    sidebarOpen.value = layout.value?.hasAttribute('data-sidebar-open') ?? false
  })
  observer.observe(layout.value, { attributes: true, attributeFilter: ['data-sidebar-open'] })
})
onUnmounted(() => observer?.disconnect())

function closeMobileSidebar() {
  if (window.matchMedia('(max-width: 768px)').matches) layout.value?.removeAttribute('data-sidebar-open')
}

async function handleLogout() {
  await authStore.logout()
  router.push('/login')
}
</script>

<template>
  <div ref="layout" data-sidebar-layout data-simple-shell>
    <a href="#main-content" class="skip-link">{{ $t('nav.skipToMain') }}</a>

    <header data-sidebar-header>
      <button type="button" data-sidebar-toggle :aria-label="t('nav.toggleMenu')" :aria-expanded="sidebarOpen">
        <Menu :size="20" aria-hidden="true" />
      </button>
      <RouterLink to="/" class="hstack gap-2 simple-brand" :aria-label="`${appName} home`">
        <img v-if="logoUrl" :src="logoUrl" alt="" data-org-logo="small">
        <MessageSquare v-else :size="20" aria-hidden="true" />
        <strong>{{ appName }}</strong>
      </RouterLink>
    </header>

    <aside data-sidebar :aria-label="t('nav.sidebar')">
      <header class="vstack gap-2">
        <RouterLink to="/" class="simple-brand hstack gap-2" :aria-label="`${appName} home`" @click="closeMobileSidebar">
          <img v-if="logoUrl" :src="logoUrl" alt="" data-org-logo>
          <MessageSquare v-else :size="24" aria-hidden="true" />
          <strong>{{ appName }}</strong>
        </RouterLink>
        <OrganizationSwitcher />
      </header>

      <nav :aria-label="t('nav.mainNavigation')">
        <ul>
          <template v-for="section in mainSections" :key="section.label || 'simple'">
            <li v-if="section.label" role="presentation">
              <small class="text-lighter">{{ $t(section.label) }}</small>
            </li>
            <li v-for="item in section.items" :key="item.path">
              <RouterLink :to="item.path" :aria-current="item.active ? 'page' : undefined" @click="closeMobileSidebar">
                <component :is="item.icon" :size="18" aria-hidden="true" />
                <span>{{ $t(item.name) }}</span>
              </RouterLink>
              <ul v-if="item.children && item.active">
                <li v-for="child in item.children" :key="child.path">
                  <RouterLink :to="child.path" :aria-current="route.path === child.path ? 'page' : undefined" @click="closeMobileSidebar">
                    <component :is="child.icon" :size="16" aria-hidden="true" />
                    <span>{{ $t(child.name) }}</span>
                  </RouterLink>
                </li>
              </ul>
            </li>
          </template>
        </ul>
      </nav>

      <nav v-if="bottomSections.length" data-pinned :aria-label="t('nav.secondaryNavigation')">
        <ul>
          <template v-for="section in bottomSections" :key="section.label || 'advanced-bottom'">
            <li v-for="item in section.items" :key="item.path">
              <RouterLink :to="item.path" :aria-current="item.active ? 'page' : undefined" @click="closeMobileSidebar">
                <component :is="item.icon" :size="18" aria-hidden="true" />
                <span>{{ $t(item.name) }}</span>
              </RouterLink>
            </li>
          </template>
        </ul>
      </nav>

      <footer><UserMenu @logout="handleLogout" /></footer>
    </aside>

    <main id="main-content" class="scroll-y min-h-0">
      <div :class="isSettings ? 'settings-shell' : 'h-full'">
        <SettingsNav v-if="isSettings" />
        <div class="h-full min-h-0 min-w-0">
          <RouterView v-slot="{ Component, route: viewRoute }">
            <Transition name="page" mode="out-in">
              <component :is="Component" :key="viewRoute.meta.stableKey ? String(viewRoute.name) : viewRoute.path" />
            </Transition>
          </RouterView>
        </div>
      </div>
      <ActiveCallPanel />
      <ScrollToTop />
    </main>

    <nav data-mobile-bottom-nav :aria-label="t('nav.mainNavigation')">
      <RouterLink v-for="item in mobileItems" :key="item.path" :to="item.path" :aria-current="item.active ? 'page' : undefined">
        <component :is="item.icon" :size="21" aria-hidden="true" />
        <span>{{ $t(item.name) }}</span>
      </RouterLink>
    </nav>
  </div>
</template>
