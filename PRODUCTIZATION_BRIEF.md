# Whatomate: repository and productization brief

**Prepared:** 2026-12-20  
**Repository:** `ochenjoshua5-jpg/whatomate`  
**Working branch:** `arena/da4c7df0-whatomate`  
**Base commit:** `f6fa49eb3dec8653cfdc7afa3c58277f2a891085`

## 1. Executive summary

Whatomate is a substantial, working, open-source WhatsApp Business operations platform. It combines a team inbox, contact management, templates, campaigns, chatbot automation, agent handoff, analytics, APIs, webhooks, SSO, and WhatsApp voice calling/IVR in a multi-tenant application.

It is a strong technical starting point, but it is **not yet a repeatable commercial SaaS product**. The customer-facing application is mostly present. The missing layer is the commercial and operational control plane: secure customer onboarding, real invitations, billing, plans and entitlements, usage metering, tenant lifecycle management, production observability, backups and disaster recovery, privacy workflows, support tooling, and a distinct brand.

The best route to revenue is not a rewrite. Start by selling it as a **productized managed service** to a narrow customer segment, harden and automate each deployment, then introduce shared SaaS billing and self-service after learning from the first 5–10 paying customers.

## 2. What the repository contains

### Customer outcome

A business can connect one or more WhatsApp Business Accounts and let a team:

- receive and reply to WhatsApp conversations in a shared real-time inbox;
- assign conversations to users and teams;
- manage contacts, metadata, tags, notes, and canned responses;
- create and synchronize Meta message templates and WhatsApp Flows;
- run bulk campaigns with retries and delivery statistics;
- build keyword rules and visual chatbot flows;
- use OpenAI, Anthropic, or Google for AI responses;
- transfer bot conversations to human agents;
- configure outbound webhooks and custom actions;
- view message, campaign, chatbot, agent, and Meta analytics;
- use role-based permissions, API keys, audit logs, SSO, and multiple organizations;
- handle WhatsApp calling, IVR, call transfer, hold, recordings, and call logs.

### Technical architecture

- **Backend:** Go 1.26, Fastglue/fasthttp, GORM.
- **Frontend:** Vue 3, TypeScript, Pinia, Vue Router, Vite, Oat UI.
- **Primary data:** PostgreSQL.
- **Queue/cache/pub-sub:** Redis.
- **Realtime:** WebSockets.
- **Integrations:** Meta Graph/WhatsApp Cloud API, AI providers, OAuth/OIDC, outbound webhooks, S3.
- **Calling:** Pion WebRTC, STUN/TURN, UDP media ports, optional call recording.
- **Media/TTS:** local or S3 storage, ffmpeg, Piper, opus tools.
- **Packaging:** Docker image or a single Go binary with the Vue frontend embedded.
- **Scaling:** API and workers can run together or as separate processes.

A simplified flow is:

```text
Browser -> Go API + embedded Vue UI -> PostgreSQL
                    |               -> Redis queue/cache/pub-sub -> workers
                    |               -> Meta WhatsApp Cloud API
                    |               -> S3/local media
                    |               -> AI/OIDC/webhook integrations
                    +-- WebSocket realtime updates
                    +-- WebRTC/STUN/TURN for calling
Meta webhooks ------> Go API
```

### Repository size and maturity indicators

At this commit the repository has approximately:

- 208 Go files, including 92 Go test files;
- about 95,000 lines of Go, roughly half of which are tests;
- about 44,000 lines of frontend Vue/TypeScript/CSS;
- 38 GORM migration models;
- 232 unique HTTP method/path route registrations;
- 50 Vue views;
- 58 Playwright end-to-end spec files;
- 17 frontend unit-test files with 137 passing tests locally;
- 47 documentation pages;
- six bundled UI languages: English, Arabic, Spanish, Hindi, Portuguese, and Tamil.

Important code areas:

- `cmd/whatomate/main.go` — startup, dependency wiring, middleware, and routes.
- `internal/handlers/` — most application behavior and API handlers.
- `internal/models/` — tenant and business data models.
- `internal/database/postgres.go` — GORM auto-migration and seed logic.
- `internal/worker/` and `internal/queue/` — campaign/background processing.
- `internal/calling/` — WebRTC and IVR implementation.
- `internal/middleware/` — authentication, CSRF, and rate limiting.
- `pkg/whatsapp/` — Meta API client.
- `frontend/src/views/` — pages.
- `frontend/src/services/api.ts` — frontend API surface.
- `frontend/src/stores/` — frontend state.
- `frontend/e2e/` — end-to-end coverage.
- `docs/content/` — feature and API documentation.

## 3. What is already strong

1. **The hard domain work is largely present.** Inbox, campaigns, templates, automation, handoff, analytics, and calling are much more than an MVP.
2. **Multi-tenancy is built into the data model.** Organizations, memberships, roles, permissions, organization switching, and per-organization settings already exist.
3. **There is meaningful automated testing.** The upstream checks for this exact commit report successful Go test, build, lint, E2E, image-build, and code-analysis jobs.
4. **Security foundations exist.** HTTP-only cookie auth, CSRF middleware, API keys, secret encryption support, role permissions, outbound request filtering against SSRF, audit logs, and production CORS checks are present.
5. **It is deployable without a complex frontend/backend split.** A single embedded binary is useful for dedicated customer deployments.
6. **It supports operational scaling.** Workers can be separated from the API, and Redis is already used for queues and pub/sub.
7. **Documentation is much better than a typical fork.** There are feature and API pages plus Docker and release workflows.

## 4. Current product-readiness assessment

These scores are directional, not formal certification.

| Area | Score | Assessment |
|---|---:|---|
| Core WhatsApp functionality | 8/10 | Broad and unusually complete |
| Application architecture | 7/10 | Solid modular monolith; suitable for early SaaS |
| Automated testing | 7/10 | Strong backend/E2E base, but frontend typecheck is absent from CI |
| UX and onboarding | 5/10 | Feature-rich admin UI, but not a guided self-service product journey |
| Security readiness | 5/10 | Good foundations, with several production blockers below |
| Reliability/operations | 4/10 | Health checks and workers exist; observability, backup, DR, and migration discipline need work |
| Billing/commercial controls | 1/10 | No billing, subscriptions, plans, entitlements, quotas, trials, or usage ledger |
| Privacy/compliance | 3/10 | Audit/export pieces exist; retention, deletion, legal, and consent workflows are incomplete |
| Brand/go-to-market | 2/10 | Still an upstream-branded public fork, not a differentiated offer |

## 5. Immediate blockers before selling it

### A. License and ownership strategy

The repository is a public fork of `shridarpatil/whatomate` and is licensed under **GNU AGPL v3**. The Go module path, Docker image references, release owner, links, and much of the branding still point to the upstream project.

AGPL does not stop charging for the software or a hosted service. It does mean, among other obligations, that users interacting with a modified network version must be offered the corresponding source for that version. Binary distribution also carries source and notice obligations.

Choose one of these strategies before investing heavily:

1. **AGPL managed service:** keep the fork compliant and monetize hosting, support, setup, integrations, templates, training, and service quality.
2. **Commercial license:** ask the upstream copyright holder whether a separate commercial license is available if proprietary modifications are essential.
3. **Independent implementation:** only if a lawyer confirms that a closed-source product is strategically necessary; this is expensive and should not be the default.

Also check the right to use the Whatomate name/logo separately from the code license. This section is practical guidance, not legal advice; use a qualified open-source lawyer for the final decision.

### B. Security blockers visible in the code/configuration

- `config.example.toml` and config defaults create `admin@admin.com` / `admin` when the first migration runs. Production startup does not reject these defaults.
- `app.encryption_key` is described as required in production, but startup currently does not enforce it. An empty key makes secret encryption a no-op.
- Rate limiting is disabled by default and production startup does not require it.
- Public registration is described as invitation-based, but the request only needs an organization UUID. There is no signed, expiring, one-time invitation entity/token.
- The registration UI checks for 8-character passwords while Go struct tags say 12. No in-repository validator call is obvious, so Fastglue behavior must be confirmed and server-side validation made explicit.
- There is no implemented email verification, password-reset flow, user MFA, CAPTCHA/bot defense, or customer account recovery flow. Some translation strings exist, but not the feature.
- `npm audit` currently reports 19 advisories: 1 critical, 4 high, 13 moderate, and 1 low. Several are development transitive dependencies, but `vue-i18n` is a direct production dependency with a reported fix available. Every finding needs triage rather than blindly running a forced major upgrade.
- Add tenant-isolation security tests for every resource and background job, not only handler-level happy paths.

### C. Quality gates currently missing

Local checks on 2026-12-20 showed:

- `npm run test:unit`: **passed**, 17 files / 137 tests.
- `npm run build`: **passed**.
- ESLint without auto-fix: **0 errors, 49 warnings**.
- `npm run typecheck`: **failed** with two errors:
  - unused `trigger` in `frontend/src/components/chat/TemplatePicker.vue`;
  - `"connecting"` is missing from a call-status union in `frontend/src/stores/calling.ts`.
- The current GitHub workflow builds the frontend but does not run frontend typecheck or frontend unit tests, so a green build can hide TypeScript failures.
- Go was not installed in the local sandbox, so Go tests were not rerun locally. The upstream CI checks for this exact commit are green, including Go tests and Playwright E2E.

A commercial release should require Go tests with race detection, frontend unit tests, typecheck, lint, production build, E2E smoke tests, dependency review, secret scanning, and container scanning.

### D. Commercial SaaS capabilities are absent

There is no implementation for:

- billing customers and payment-provider IDs;
- subscription states and trials;
- plans, prices, add-ons, coupons, or invoices;
- feature entitlements;
- usage events, rollups, quotas, or overages;
- per-tenant limits for agents, WABAs, campaigns, messages, AI usage, storage, calls, or automation;
- failed-payment/dunning behavior;
- suspension, grace periods, cancellation, reactivation, or tenant deletion;
- a commercial super-admin dashboard for tenant health and revenue operations.

These should be built as a separate domain/module rather than scattered `if plan == ...` checks.

### E. Production operations need completion

- Schema changes use GORM `AutoMigrate` plus hand-written index operations. Move to explicit, ordered, reversible/versioned migrations before many customer databases exist.
- There is no first-class metrics/tracing/alerting stack visible in the repository.
- Backups and restores are deployment responsibilities but no tested runbook is included.
- Define retention and cleanup jobs for messages, media, recordings, logs, audit records, queue data, and soft-deleted records.
- The audit-log documentation explicitly says records accumulate forever. The analytics documentation promises retention/aggregation, but a matching aggregation/retention implementation is not obvious and should be verified.
- Add queue recovery, poison-job/dead-letter handling, webhook delivery history/retry visibility, and operator runbooks.
- Require S3-compatible durable storage for hosted production rather than container-local media.
- Establish resource limits, load tests, and per-tenant safeguards before campaigns or calls from one tenant can affect all tenants.

## 6. Recommended product and business model

### Positioning

Do not initially market every feature. Lead with one understandable promise:

> **A managed WhatsApp team inbox and automation platform for businesses that need several staff members to sell and support customers from one official WhatsApp number.**

The primary package should include:

- shared inbox;
- agent/team routing;
- templates and campaigns;
- no-code automation with human handoff;
- contact tags/notes;
- operational analytics.

Treat AI, advanced integrations, SSO, calling/IVR, and dedicated infrastructure as paid upgrades. Calling is technically impressive but increases infrastructure and support complexity and may depend on customer/Meta eligibility.

### Initial ideal customer profile

Pick one segment for the first version instead of “every business.” Good candidates are:

- digital agencies or BPOs managing WhatsApp operations for multiple clients;
- retail/e-commerce teams with 3–30 support or sales agents;
- appointment-driven service businesses with repeat inbound questions;
- medium businesses currently sharing one phone or using WhatsApp Web informally.

For Uganda/East Africa, a useful differentiator could be a supported payment-link/mobile-money gateway integration and ready-made local workflows, but validate demand before building it. Sell outcomes such as faster response time, fewer lost leads, auditable agent work, and automated follow-up—not “237 API routes.”

### Offer ladder

1. **Paid pilot:** onboarding, one WABA, one workflow, training, and a 30-day success review.
2. **Managed standard:** recurring platform/support fee, shared hosted platform, defined agents/WABAs/automation usage.
3. **Managed dedicated:** isolated environment, custom domain, SSO, higher limits, support SLA, backups, and optional data residency.
4. **Agency/reseller:** multiple client organizations, branded portal options, consolidated operations, and wholesale support terms.
5. **Implementation add-ons:** CRM/e-commerce/payment integrations, custom bots, migration, campaign setup, training, and support retainers.

Use a one-time implementation fee plus a recurring subscription. Meter the expensive value drivers:

- agent seats;
- connected WABAs/numbers;
- automation sessions or campaign volume;
- AI usage;
- storage/recordings;
- call minutes or TURN usage;
- dedicated environment/support level.

Keep Meta conversation/message charges, AI charges, and other third-party costs transparent. Do not promise “unlimited” until usage and unit economics are measured.

### Recommended route to repeatability

**Stage 1 — productized dedicated deployments:** deploy the same hardened stack for the first customers using a repeatable template, automated DNS/TLS, managed Postgres/Redis, S3, backups, monitoring, and upgrade scripts. Billing can initially be operational/manual.

**Stage 2 — shared SaaS:** after observing real usage, add self-service organization creation, automated subscriptions, plan enforcement, metering, tenant suspension, and support tooling.

**Stage 3 — channel product:** add agency/reseller controls, starter workflow packs, integration marketplace concepts, and a predictable onboarding/certification process.

This sequence gets revenue and feedback before building a speculative billing platform.

## 7. Deployment recommendation

This is not a good pure-Vercel backend. The backend expects long-lived WebSockets, Redis-backed workers, background subscribers, WebRTC UDP ports, optional native TTS/ffmpeg tools, and persistent processes.

Recommended production topology:

```text
CDN / TLS load balancer
        |
Go API containers (WebSocket capable)
        |---- PostgreSQL (managed, PITR backups)
        |---- Redis (managed, persistence appropriate to queue guarantees)
        |---- S3-compatible object storage
        |---- worker containers
        |---- monitoring/logging
        +---- STUN/TURN + UDP exposure when calling is enabled
```

- Vercel can host a separately built frontend, but the current embedded frontend is simpler and avoids extra CORS/WebSocket configuration.
- Supabase Postgres may be usable because this is standard PostgreSQL, but connection mode, SSL, pooling, migrations, extensions, backups, and egress should be tested. It does not replace Redis, workers, object storage, or the calling infrastructure.
- For early customers, use a long-running container/VM platform or Kubernetes only when operational scale justifies it.

## 8. Productization roadmap

### Phase 0 — decide the product (1 week)

- Pick AGPL service vs commercial-license strategy.
- Choose a new brand/domain or obtain permission to use the existing brand.
- Choose one initial customer segment and one primary promised outcome.
- Define who pays Meta/AI/calling charges.
- Define support hours, SLA boundaries, acceptable use, and data ownership.
- Decide shared SaaS vs dedicated-first; dedicated-first is recommended.

**Exit criteria:** written product one-pager, license decision, target customer, offer, and pilot terms.

### Phase 1 — establish a releasable baseline (1–2 weeks)

- Fix the two TypeScript failures and triage all dependency advisories.
- Add frontend typecheck and unit tests to CI.
- Make CI fail on new lint warnings or establish a ratchet from the current count.
- Add production dependency, container, SBOM, secret, and license scans.
- Replace insecure production defaults and enforce required secrets.
- Add release versioning, signed images/artifacts where practical, and a changelog.
- Build a smoke-test environment from an empty database and from the previous released database.

**Exit criteria:** one command builds a release; every required check is green; no unaccepted critical/high production vulnerability.

### Phase 2 — secure identity and tenancy (2–4 weeks)

- Implement signed, expiring, one-time invitations with role, email, org, inviter, and audit fields.
- Remove public “organization UUID is an invitation” behavior.
- Add explicit server-side input validation and align password rules across API/UI/docs.
- Add email verification, password reset, account recovery, session/device revocation, and optional MFA.
- Require rate limiting and encryption in production.
- Force first-admin setup or require non-default bootstrap credentials.
- Add systematic cross-tenant tests for handlers, WebSockets, queues, media, analytics, imports/exports, calls, and caches.
- Commission a security review before general availability.

**Exit criteria:** no user can join or access a tenant without an auditable authorization path; production cannot start with unsafe defaults.

### Phase 3 — make operations boring (2–4 weeks)

- Introduce versioned database migrations and upgrade/rollback policy.
- Add structured logs with request, tenant, user, job, webhook, and correlation IDs without logging secrets/message content by default.
- Add metrics, tracing, dashboards, alerts, queue health, and webhook delivery observability.
- Implement/test backup restore, point-in-time recovery, and disaster-recovery runbooks.
- Add retention/cleanup jobs and tenant-configurable policy where appropriate.
- Add dead-letter/replay tooling and idempotency guarantees for payment, Meta, and internal jobs.
- Run load tests for inbox, webhook bursts, campaigns, WebSockets, and worker concurrency.

**Exit criteria:** documented SLO, RPO, RTO, on-call alerts, and a demonstrated restore drill.

### Phase 4 — guided onboarding (2–3 weeks)

Create a first-run checklist that gets a customer to a successful message quickly:

1. create organization;
2. verify email and accept terms;
3. choose a plan or start a trial;
4. connect Meta through Embedded Signup;
5. validate webhook/subscription/account health;
6. send/receive a test message;
7. invite agents;
8. import contacts with consent fields;
9. install a starter workflow/template pack;
10. show a launch-readiness screen.

Add clear empty states, integration diagnostics, setup progress, and actionable errors.

**Exit criteria:** a target customer can reach first successful test conversation in under 15 minutes without developer help, excluding Meta approval time.

### Phase 5 — commercial control plane (3–6 weeks)

Build provider-neutral domains for:

- `plans`, `plan_features`, and `prices`;
- `billing_customers` and `subscriptions`;
- `entitlements` and overrides;
- append-only `usage_events` with idempotency keys;
- `usage_rollups` and quota windows;
- payment webhook inbox with idempotent processing;
- trial, active, past-due, grace, suspended, cancelled, and deleted states;
- tenant suspension that preserves inbound data safely while blocking paid actions as defined;
- invoices/receipts links and billing-admin UI;
- internal tenant health/support dashboard.

Centralize checks behind an entitlement/usage service. Do not scatter payment-provider calls or plan-name checks across handlers.

**Exit criteria:** subscription state and limits are enforced consistently, auditable, testable, and independent of one payment gateway.

### Phase 6 — compliance and go-to-market (parallel, 2–4 weeks)

- Publish privacy policy, terms, acceptable-use policy, support policy, subprocessors, and deletion/retention policy.
- Add organization export, account closure, hard-delete/anonymization workflows, and legal hold rules.
- Record opt-in source/time and provide configurable opt-out keyword automation.
- Document Meta policy responsibilities and campaign-consent requirements.
- Create demo data, a sales demo, pricing page, onboarding video, status page, and customer runbooks.
- Build 2–3 vertical starter packs with measurable outcomes.
- Create a repeatable pilot scorecard: activation, first-value time, response time, automation rate, agent adoption, support tickets, and gross margin.

**Exit criteria:** a salesperson/partner can sell, onboard, and support the product using documented processes.

## 9. Definition of “product-ready”

Do not use “perfect” as the finish line. Use measurable gates:

- all tests, typecheck, build, scans, and migrations pass in CI;
- no unaccepted critical/high production vulnerabilities;
- no production startup with default admin credentials, missing encryption, or unsafe CORS/rate-limit settings;
- tenant-isolation test matrix is complete;
- first successful test conversation in under 15 minutes;
- backup restore and disaster-recovery drill has passed;
- subscription and usage enforcement is idempotent and auditable;
- support can identify tenant, request, message, webhook, and job failures without database surgery;
- documented SLO/RPO/RTO and incident process;
- legal/license obligations and customer-facing policies are published;
- unit economics are known for each plan;
- at least five paying customers repeatedly use the core workflow and renew.

## 10. Copy/paste prompt for Claude Code

```text
Act as a principal SaaS architect, product engineer, security reviewer, and pragmatic product manager. Inspect this repository directly before making recommendations. Do not rewrite it from scratch.

Repository context:
- This is ochenjoshua5-jpg/whatomate, a public fork of shridarpatil/whatomate.
- Current branch: arena/da4c7df0-whatomate.
- Base commit: f6fa49eb3dec8653cfdc7afa3c58277f2a891085.
- License: GNU AGPL v3. Preserve notices and explicitly identify commercial/license implications.
- Product: multi-tenant WhatsApp Business team inbox, templates, campaigns, chatbot/AI automation, human handoff, analytics, SSO, API keys, webhooks, and WhatsApp calling/IVR.
- Backend: Go 1.26, Fastglue/fasthttp, GORM, PostgreSQL, Redis, WebSockets, worker processes, Pion WebRTC, S3/local storage.
- Frontend: Vue 3, TypeScript, Pinia, Vue Router, Vite, Oat UI.
- Packaging: Docker and a single binary with an embedded frontend.
- Scale indicators: about 38 DB models, 232 unique method/path routes, 50 Vue views, 92 Go test files, 58 Playwright specs, and 47 docs pages.

Business goal:
Turn this into a repeatable product that can be sold to many customers, initially as a productized managed service and later as shared SaaS. The initial promise is a managed WhatsApp team inbox and automation platform for businesses with multiple sales/support agents. I want to avoid a rewrite and keep upstream merges practical.

Known findings to verify in code:
1. There is no billing, subscription, plan, entitlement, quota, or usage-metering domain.
2. Registration treats an organization UUID as an invitation; there is no signed one-time invite entity.
3. Default bootstrap credentials are admin@admin.com / admin.
4. Production startup checks JWT length and CORS but appears not to require app.encryption_key or enabled rate limiting.
5. Empty encryption_key causes encryption to become a no-op.
6. Frontend registration says 8-character passwords while Go validation tags say 12; verify whether request validation tags are actually enforced.
7. No implemented email verification, password reset, account recovery, user MFA, or CAPTCHA flow is visible.
8. PostgreSQL changes primarily use GORM AutoMigrate rather than a versioned migration system.
9. First-class metrics, tracing, alerting, backup/restore, DR, and retention tooling are not visible.
10. Audit records are documented as accumulating forever. Analytics docs claim retention/aggregation; verify implementation against docs.
11. Local frontend results: unit tests pass (137), build passes, ESLint has 49 warnings, but typecheck fails in TemplatePicker.vue and stores/calling.ts.
12. npm audit reported 19 advisories (1 critical, 4 high, 13 moderate, 1 low); distinguish production risk from dev-only transitive risk.
13. Current CI does not visibly run frontend typecheck or frontend unit tests.
14. This cannot be deployed as a pure serverless Vercel backend because it uses WebSockets, Redis workers, persistent subscribers, WebRTC UDP, and native media/TTS tools.

Your task:
A. Validate every finding by citing file paths and relevant symbols/lines. Mark each as confirmed, partially confirmed, disproved, or unknown.
B. Produce a current-state architecture map, data-flow map, trust boundaries, and top 15 technical/product risks.
C. Recommend whether to begin with dedicated deployments or shared multi-tenant SaaS, including trade-offs and a migration path.
D. Design a provider-neutral commercial control plane: plans, prices, subscriptions, entitlements, usage events/rollups, quotas, payment webhooks, trial/dunning/suspension/cancellation, tenant deletion, and admin support tooling. Show schema and service boundaries, but do not implement yet.
E. Threat-model tenant isolation, auth, registration/invites, cookies/CSRF, API keys, Meta webhooks, outbound webhooks, custom JS actions, media, queues, WebSockets, imports, calling, and secrets.
F. Propose a production topology for long-running containers, PostgreSQL, Redis, S3, workers, monitoring, backups, and optional STUN/TURN. Explain where Supabase and Vercel can and cannot fit.
G. Produce a prioritized P0/P1/P2 backlog. Every item must include: reason, exact files/modules likely touched, acceptance criteria, tests, dependencies, risk, and effort estimate.
H. Turn the backlog into a sequence of small pull requests, preferably 1–3 engineering days each. Put security and release-baseline work before new features.
I. Identify which changes should be kept outside the upstream-heavy application core so future upstream merges remain manageable.
J. Propose a narrow first customer segment, offer ladder, value metrics, pricing dimensions, onboarding funnel, and pilot success criteria. Do not invent market prices; state what research is needed.
K. Define measurable GA gates for security, reliability, onboarding, support, compliance, and unit economics.

Rules:
- Inspect code; do not rely only on this prompt.
- Label facts separately from assumptions and recommendations.
- Preserve the Go/Vue modular-monolith architecture unless evidence strongly justifies a change.
- Do not recommend microservices merely for fashion.
- Do not implement code until the audit and PR plan are approved.
- Prefer central policy/entitlement interfaces over scattered plan-name checks.
- Make all webhook and usage processing idempotent.
- Include migration, rollback, observability, and test strategy for every major change.
- Treat AGPL compliance and upstream attribution as release requirements, not an afterthought.
- End with the 10 highest-value questions that must be answered by the product owner.
```

## 11. The first ten decisions for the owner

1. Will the product remain AGPL, or will you seek a commercial license?
2. Will you use a new name and brand?
3. Which one customer segment will the first five pilots serve?
4. What single business result will the product promise?
5. Will early customers receive dedicated instances or share one deployment?
6. Who pays Meta, AI, storage, and calling costs?
7. Which payment methods and currencies must be supported first?
8. What support hours, response times, backup RPO, and recovery RTO will you sell?
9. Which data must be retained, exported, anonymized, or deleted, and for how long?
10. Which three integrations or workflow packs will make the product meaningfully different from the upstream project?
