# Whatomate business-product audit

**Date:** 2026-12-20  
**Scope:** product, customer journey, commercial readiness, security, operations, packaging, and maintainability.

## Product in one sentence

Whatomate is a mature multi-tenant WhatsApp Cloud API operations engine with an enterprise-style administration UI; it needs a simple business layer, safe first-run setup, playbooks, compliance/cost controls, and production operations to become a product a non-technical owner can buy and use.

## What already exists

### Daily customer communication

- Realtime shared inbox using WebSockets
- Text, media, templates, interactive buttons, reactions and replies
- Customer assignment, labels, metadata, notes and unread state
- Saved replies with slash shortcuts
- WhatsApp 24-hour-window data (`last_inbound_at`) and template sending paths
- Human handoff records, team queues and “resume chatbot” behavior

### Outbound messaging

- Meta template create/sync/publish/status handling
- Campaigns with recipient import, scheduling fields, start/pause/cancel/retry, workers and delivery/read/failure counters
- WhatsApp Forms (Flows)
- Contact import/export

### Automation and AI

- Greeting/fallback settings
- Keyword rules
- Visual graph-based conversation flows
- AI providers: OpenAI, Anthropic and Google
- Static or API-backed AI information sources
- Human transfer nodes and SLA/escalation settings
- Server-side custom actions

### Team and governance

- Organizations/workspaces and cross-workspace membership
- Admin/manager/agent system roles plus custom permissions
- Teams and assignment strategies
- API keys, SSO/OIDC, outbound webhooks and audit logs
- Per-organization branding/settings and phone masking

### Reporting

- Configurable dashboard widgets
- Message/chatbot/campaign metrics
- Agent performance
- Meta messaging/template/calling analytics
- WhatsApp number connection test including quality rating and messaging limit fields

### Calling

- Incoming/outgoing WhatsApp calls
- WebRTC bridge, STUN/TURN support, transfers, hold and recording
- Visual phone-menu builder, keypad routing and optional TTS

### Engineering/operations foundation

- Go single binary with embedded Vue frontend
- API and workers can run together or separately
- PostgreSQL, Redis queue/cache/pub-sub and S3/local storage
- Docker, Docker Compose, GoReleaser and CI
- Broad Go and Playwright coverage
- SSRF protections, cookie auth, CSRF, rate limiting capability and encrypted secret support

## What is missing for a real small-business customer

### P0: customer cannot safely start alone

1. **No secure first-run owner creation.** Migration creates `admin@admin.com / admin` by default.
2. **No setup state or guided wizard.** Business identity, WhatsApp connection and test send are spread across unrelated pages.
3. **No real invitation object.** An organization UUID is treated as an invitation.
4. **No email verification, password reset, account recovery or user MFA.**
5. **Normal install still requires terminal and config-file work.**
6. **Production does not enforce an encryption key or enabled rate limiting.**

### P0: not yet safe to sell as hosted SaaS

1. No subscriptions, entitlements, quotas, usage ledger, workspaces limits or billing lifecycle.
2. No built-in tenant suspension/grace-period behavior.
3. No first-class observability, alerting, backup/restore or disaster-recovery runbook.
4. GORM auto-migration is the primary schema mechanism; no ordered release migration history/rollback policy.
5. Retention, hard deletion/anonymization, legal hold and media cleanup are incomplete.
6. Dependency audit and frontend typecheck are not clean.
7. No systematic cross-tenant test matrix covering WebSockets, queue jobs, media, imports and calls.

### P1: product value is present but too difficult to activate

1. No industry playbooks or one-click starter automations.
2. No single “business information” workspace for FAQs, prices, hours and policies.
3. AI has no monthly spend cap, confidence/fallback policy or owner-friendly grounding status.
4. No campaign cost estimate/budget guard.
5. No opt-in proof model, QR/link capture flow, blocklist or automatic STOP handling visible as a complete feature.
6. No owner-friendly summary of number health, quality and messaging limit.
7. CSV import has no preview/auto-column matching; Excel is not accepted.
8. No no-code Google Sheets, Zapier/n8n or local payment-link setup.
9. No weekly owner summary.
10. Setup errors often expose Facebook/Meta/API terminology.

### P1: commercial customer experience

- No in-app trial/onboarding checklist
- No sample/demo workspace
- No status page/support entry point
- No plan/usage page
- No customer-facing backup/retention statement
- No published terms/privacy/acceptable-use/subprocessor documents
- No guided workspace closure/export/deletion

## What should be hidden by default

These are valuable but not part of a small owner’s daily job:

- Roles and permission matrix
- Routing teams/strategies
- API keys
- Webhooks
- SSO/OIDC
- Audit log detail
- Custom JavaScript/actions
- Raw Meta account IDs/tokens/API version
- Template internals and WhatsApp Forms builder
- Visual bot graph builder
- AI provider internals
- Calling infrastructure and phone-menu builder
- Custom analytics widget builder

Advanced mode must remain discoverable and must not weaken backend authorization.

## Recommended simple product model

### Five jobs

| Job | Owner question | Existing capability reused |
|---|---|---|
| Chats | “Who needs a reply?” | Inbox, assignment, saved replies, handoff |
| Customers | “Who are my customers?” | Contacts, labels, notes, imports, history |
| Send Messages | “How do I update many people safely?” | Templates, campaigns, scheduler, workers |
| Automations | “What can reply or follow up for me?” | Greeting, rules, flows, AI, handoff |
| Results | “Is this helping my business?” | Dashboard, delivery, reply and agent metrics |

### First-use journey

1. Create owner account with a 12+ character password.
2. Name the business and add a logo.
3. Connect an official WhatsApp number using Embedded Signup when globally configured.
4. Test the connection.
5. Send a test message to the owner.
6. Choose one playbook.
7. Invite a teammate only if needed.

### Playbook definition

A playbook is not a new automation engine. It is a safe preset that composes existing templates, rules, flows and settings. It contains:

- owner questions/schema;
- generated draft Meta templates requiring review/approval;
- one or more local automatic replies;
- optional graph flow;
- handoff/fallback behavior;
- activation validation;
- install/version state and rollback metadata.

Initial playbooks:

- Welcome, business hours and FAQ
- Appointment request and reminder
- Order enquiry/status
- Payment reminder and receipt follow-up
- Lead follow-up
- Feedback/review request
- Opted-in offer broadcast

The product must never claim a template is active until Meta approves it.

## Compliance and cost gaps that require verified policy inputs

The requested current Meta policy/pricing research cannot be completed from this sandbox because outbound access is restricted to GitHub-related and package-registry hosts; Meta official documentation is not reachable. No current rate or policy claim should be implemented from memory or third-party summaries.

Before cost/compliance features ship, verify from official Meta sources and record the effective date:

- exact billing unit and rate-card lookup dimensions;
- service-window rules and what can be sent inside/outside it;
- template categories, approval, pacing and quality behavior;
- opt-in and opt-out obligations;
- messaging limits and quality status fields;
- current AI Provider terms, including the stated 2026-01-15 update;
- Cloud API/Embedded Signup permissions, app review and Tech Provider requirements.

Implement pricing as dated, versioned data—not constants spread through handlers. Show “estimate” and the data effective date. Add a kill switch if the rate card is stale.

The same limitation applies to selecting a Uganda payment provider: official provider documentation must be checked before committing to an integration. Build a provider-neutral payment-link interface first.

## Proposed architecture additions

Keep the modular monolith. Add cohesive domains rather than microservices:

- `setup`: one-time bootstrap and onboarding state
- `playbooks`: catalog, installs, inputs, versions and activation
- `compliance`: opt-ins, opt-outs, blocklist and send policy
- `budgets`: usage events, estimates, monthly caps and hard-stop decisions
- `billing`: plans, entitlements, subscriptions and workspace lifecycle
- `integrations`: provider-neutral payment links and no-code connectors
- `summaries`: weekly owner report jobs

Each domain should have server-side policy enforcement. UI hiding is never enforcement.

## Prioritized implementation plan

### Phase 1 — safe first run and simple shell

- one-time setup status/create endpoints with transaction/race protection;
- remove default admin fallback;
- enforce production encryption/rate-limit requirements or generate durable secrets in packaged install;
- setup wizard and route guard;
- business identity persistence;
- Embedded Signup reuse plus manual advanced fallback;
- test-message step;
- five-item desktop/mobile navigation and Advanced preference;
- simple Home.

### Phase 2 — playbooks and owner-friendly automations

- playbook catalog/schema/installer;
- welcome/hours/FAQ/away starter pack;
- business information editor;
- automatic handoff fallback;
- activation status and rollback;
- simple Team invite flow.

### Phase 3 — send guardrails

- three-step Send Messages flow;
- recipient segments;
- dated rate-card model and estimate endpoint after official verification;
- monthly budget and hard stop;
- opt-in proof, STOP handling and blocklist;
- plain service-window explanation;
- number health card.

### Phase 4 — customer/import/integrations

- CSV/XLSX parser with preview and auto-match;
- duplicate/conflict resolution;
- Google Sheets and automation connector setup;
- provider-neutral payment-link interface;
- first Uganda provider only after official availability verification.

### Phase 5 — Results, packaging and SaaS controls

- 5–6 result cards plus weekly owner summary;
- PWA/offline shell/install prompts;
- generated durable install secrets, safe Compose defaults and backup scripts;
- subscriptions, plans, entitlements, usage limits and support console;
- versioned migrations, monitoring, alerts and restore drills.

## Success measures

- First test send in under 10 minutes after opening the app
- No terminal or config edit after a packaged deployment is launched
- Exactly five primary destinations
- Reply, customer add, bulk send start and playbook activation reachable in ≤3 clicks
- No unexplained jargon in the simple shell
- 44px minimum primary tap targets and persistent mobile bottom navigation
- WCAG AA automated checks plus keyboard/screen-reader/200% zoom manual matrix
- Lighthouse 90+ measured against a production build on representative hardware/network
- Setup, playbook, handoff and guarded campaign E2E coverage
- No unsafe production defaults and no unaccepted critical/high production dependency risk
