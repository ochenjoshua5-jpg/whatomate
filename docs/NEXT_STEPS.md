# Next steps and remaining release gates

## Must finish before taking paying customers

1. **Verify Meta rules from official sources.** Record URLs, effective dates, pricing dimensions, service-window behavior, template rules, opt-in/opt-out requirements, messaging limits and the 2026-01-15 AI-provider terms. The current sandbox could not reach Meta hosts.
2. **Implement versioned pricing data and campaign budget enforcement.** The new send wizard intentionally says that a reliable estimate is unavailable rather than guessing.
3. **Add first-class opt-in proof and blocklist records.** The wizard requires an operator confirmation, but durable proof capture and server-enforced STOP handling still need models and policy checks.
4. **Replace organization-ID registration with signed, expiring, single-use invitations.** The login UI no longer advertises open registration, but the legacy API remains for compatibility.
5. **Add password recovery, email verification and MFA.** Define the mail provider and recovery abuse controls first.
6. **Verify an official Uganda payment-link provider.** Implement only through a provider-neutral interface after checking the provider’s official Uganda/mobile-money documentation and commercial terms.
7. **Introduce ordered database migrations and rollback policy.** GORM auto-migration is not enough for controlled SaaS releases.
8. **Clean production dependency advisories.** Re-run `npm audit`, determine runtime reachability, upgrade safely and document accepted exceptions.
9. **Complete tenant-isolation tests.** Cover WebSockets, queue jobs, media, imports, analytics, campaigns and calls.
10. **Build subscriptions/entitlements/support tooling** before claiming the system is a self-service SaaS.

## Product follow-up

- Continue setup after owner creation with Embedded Signup, connection test and test-message steps inside one wizard.
- Persist playbook installs/version/rollback rather than inferring the active starter from message text.
- Add business-information editing and grounded AI citations/confidence/handoff policy.
- Add CSV/XLSX preview, automatic column matching and duplicate resolution.
- Add weekly owner summaries and number-health warnings.
- Add customer-data export/deletion and configurable retention/media cleanup.
- Add in-app source/release/About screen.
- Add translations for all new simple-shell text; English currently provides fallback while existing locale structure remains intact.

## Quality follow-up

- Run Go tests/race tests in an environment with Go installed.
- Run full Playwright with PostgreSQL, Redis, workers and browser binaries.
- Add setup, send wizard, playbook/handoff, mobile-nav and offline E2E specs.
- Measure production Lighthouse performance/accessibility/PWA scores and remediate until each required category is 90+.
- Complete manual WCAG AA keyboard, screen-reader, contrast, 200%/400% zoom and reduced-motion checks.
- Capture before/after screenshots against representative data.
- Test root and subpath PWA installation on Chrome Android, Safari iOS, Edge and desktop Safari.
- Test the Android APK against a real HTTPS Whatomate deployment on API 26 and current Android: setup/login, WebSocket reconnect, uploads/downloads, back navigation, expiry/re-login, rotation, keyboard, and server reset.
- Provision and back up the Android release-signing key before calling any APK production-final; keep debug/evaluation artifacts explicitly qualified.
