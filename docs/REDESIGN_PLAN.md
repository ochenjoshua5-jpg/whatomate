# Simple-app redesign implementation plan

**Written before implementation:** 2026-12-20

## Constraints and decisions

- Arena fixes this session to `arena/da4c7df0-whatomate`; the requested `redesign/simple-app` branch cannot be created or checked out. All work remains on the Arena branch and a PR will use it as the head branch.
- Preserve API compatibility and advanced routes.
- Official WhatsApp Cloud API only.
- Simple mode is a presentation preference, not authorization.
- Embedded Signup is the preferred connection route when app credentials are configured; manual fields remain Advanced.
- Current Meta pricing/policy and Uganda payment-provider selection cannot be verified from the network available to this sandbox. Their implementation is gated rather than guessed.
- “Perfect” is replaced with tested acceptance criteria. Lighthouse scores are reported only after measurement, never promised from code inspection.

## Phase 1 — release baseline and PWA shell

1. Fix current TypeScript failures.
2. Add typecheck and frontend unit tests to CI.
3. Add manifest, icons, service worker registration and offline shell.
4. Add five-job navigation and mobile bottom navigation.
5. Replace the complex dashboard default with a simple Home while retaining custom dashboard as Advanced.

## Phase 2 — safe first-run setup

1. Stop generating default admin credentials when none are explicitly configured.
2. Add one-time setup status/create endpoints protected by a database transaction/advisory lock.
3. Validate owner email, full name, business name and 12+ character password server-side.
4. Seed organization roles, settings, chatbot settings, owner membership and default widgets.
5. Add setup route/guard and four-step wizard.
6. Reuse Embedded Signup/account endpoints and test connection.
7. Add test-message step using existing contact/message APIs.
8. Persist onboarding completion/progress in organization settings.

## Phase 3 — simple job screens

1. Home: unread, sent today and automation summary with three main actions.
2. Chats: reduce default controls, keep saved replies/assign/label one tap away.
3. Customers: rename, improve empty state and guided import.
4. Send Messages: add 3-step wrapper over existing campaign APIs.
5. Automations: playbook catalog and basic welcome/hours/FAQ/away presets.
6. Results: fixed 5–6 cards and one chart; detailed/custom reports Advanced.
7. Team: simple Admin/Agent invitation surface.

## Phase 4 — business safety

1. Signed one-time invitations.
2. Opt-in proof and blocklist models.
3. STOP/resume processing and server-side send guard.
4. Versioned official rate cards and campaign estimate after policy verification.
5. Monthly budget/warning/hard-stop policy.
6. Plain service-window and number-health surfaces.
7. Data export/deletion workflow.

## Phase 5 — integrations and packaging

1. CSV/XLSX preview and auto matching.
2. Provider-neutral payment-link interface; choose a Uganda provider only after official verification.
3. Google Sheets/automation connector setup.
4. Durable generated install secrets and zero-edit Compose defaults.
5. Backup/restore scripts and runbook.
6. Desktop/mobile wrapper roadmap; keep PWA as the implemented baseline.

## Test gates after each implementation slice

- `npm run typecheck`
- `npm run test:unit`
- ESLint without auto-fix
- `npm run build`
- Go test/race suite when Go is available
- Playwright focused tests, then full suite when PostgreSQL/Redis/browser services are available
- `git diff --check`

## E2E scenarios to add

- empty installation → owner setup → login/home;
- connect/test WhatsApp with mocked Meta response;
- send a test message;
- activate a playbook and verify created settings/rules;
- AI grounded answer and human fallback/handoff;
- campaign recipient/message/review flow with cost estimate;
- mobile bottom navigation and offline shell;
- keyboard-only setup and 200% zoom smoke checks.

## Rollback strategy

- Existing advanced routes remain available.
- New simple routes wrap existing services rather than replacing backend handlers.
- Setup endpoint is disabled permanently after the first user exists.
- New database changes are additive until migration tooling is introduced.
- Advanced-mode preference can restore the current navigation during rollout.
