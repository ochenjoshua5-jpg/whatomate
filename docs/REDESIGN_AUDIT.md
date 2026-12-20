# Whatomate UX redesign audit

**Audit date:** 2026-12-20  
**Audited commit:** `f6fa49eb3dec8653cfdc7afa3c58277f2a891085`  
**Method:** repository inspection of all 50 Vue views, router, navigation, shared components, stores, API services, English strings, backend routes/models, configuration, Docker packaging, and existing documentation. Click counts start on the authenticated dashboard, use the shortest visible path, and exclude typing/scrolling.

## Executive finding

Whatomate has a capable enterprise administration interface, not a small-business app. Its features are strong, but the default experience exposes the implementation model—accounts, templates, flows, AI contexts, API keys, webhooks, SSO, IVR, permissions—before it explains the owner’s jobs: answer customers, send an update, set an automatic reply, and understand results.

The redesign should preserve the existing API and advanced tools while adding a simple product shell over them. The default navigation should be exactly five jobs:

1. **Chats**
2. **Customers**
3. **Send Messages**
4. **Automations**
5. **Results**

Home remains the logo/home destination rather than a sixth labelled navigation item. **Advanced** is available from the user menu and is hidden by default.

## Baseline navigation and task measurements

| Measure | Current state | Target |
|---|---:|---:|
| Top-level sidebar destinations | 13 visible categories/items before permission filtering; many more nested pages | 5 primary items |
| Route-level screens | 49 named routes plus shell/dialog-only views | Keep capability, expose only 5 jobs by default |
| Fresh install to first message | Docker download, `.env`, `config.toml`, terminal, migration, default login, Meta setup; not achievable by a novice unaided | Under 10 minutes after service is running; zero config-file edits in normal path |
| Dashboard to reply | 1 click to Chats, then select a conversation | 1 click/tap to Chats; unread conversation directly from Home |
| Dashboard to bulk send | 1 click to Campaigns, 1 to create, then a long detail form/import/start sequence | 1 click to Send Messages; 3 guided steps |
| Dashboard to auto-reply | 1 click to Chatbot, then separate settings/keywords/flows/context pages | 1 click to Automations; activate a playbook in 3 steps or fewer |
| Dashboard to connect WhatsApp | Settings → Accounts → connect/manual setup | First-run wizard with one guided path |
| Mobile navigation | Overlay sidebar; tables stack on mobile | Persistent five-item bottom bar, 44px+ targets |
| Installable app | No manifest or service worker | Full PWA shell and install metadata |

## Screen-by-screen audit

Legend: **Keep** = remains in simple product; **Merge** = capability appears inside a simpler job; **Advanced** = retained but hidden by default; **Replace** = current screen remains for compatibility but normal path uses a new screen; **Delete** = remove from UI/code. This plan deletes no business data or mature capability.

### Public and account screens

| Screen / route | Primary user | Current shortest clicks | Jargon / friction | Decision |
|---|---|---:|---|---|
| Login `/login` | Every user | N/A | Default `admin@admin.com/admin`; no first-run detection; no recovery | **Replace normal first run** with setup wizard; keep login afterward |
| Register `/register?org=…` | Invited teammate | Link only | An organization UUID acts like an invitation; no expiry or recipient binding | **Replace** with signed invitation flow; keep route compatibility temporarily |
| SSO callback `/auth/sso/callback` | Enterprise user | Redirect only | SSO/OIDC errors are provider-oriented | **Advanced**, keep invisible transition screen |
| Not found `/:pathMatch` | Any user | N/A | Generic 404 | **Keep**, rewrite in plain language with Home action |

### Daily work

| Screen / route | Primary user | Current shortest clicks | Jargon / friction | Decision |
|---|---|---:|---|---|
| Dashboard `/` | Owner/manager | 0 | Custom widget builder, data sources, metrics, filters, chart types, layout editing | **Replace** default with simple Home; move widget builder to Advanced |
| Chat `/chat/:contactId?` | Agent/owner | 1 | Feature-rich 2,699-line view; assignment, templates, media and metadata compete with reply action | **Keep and simplify**; messaging-app layout; progressive contact panel |
| Contacts `/contacts` | Owner/agent | 1 | “Import/Export”, exact CSV headers, separate tags administration | **Rename Customers**, keep; guided import preview and inline labels |
| Contact detail `/contacts/:id` | Owner/agent | 2 | Metadata and administrative fields precede customer story | **Merge** into one customer profile with chat/history/notes |
| Profile `/profile` | Every user | User menu | Acceptable; password/notification settings distributed elsewhere | **Keep** under user menu |

### Outbound messaging

| Screen / route | Primary user | Current shortest clicks | Jargon / friction | Decision |
|---|---|---:|---|---|
| Campaign list `/campaigns` | Owner/marketer | 1 | “Campaign”, statuses, delivery internals | **Rename Send Messages**, show simple sends/history |
| Campaign detail/new `/campaigns/:id` | Owner/marketer | 2 | 1,304-line form; requires template/account/recipient import knowledge; start/pause/retry concepts | **Replace normal path** with 3-step send wizard; keep report/edit route |
| Template list `/templates` | Admin/marketer | 1 | Meta template status/category/sync terminology | **Merge** into message step; **Advanced** library remains |
| Template detail `/templates/:id` | Admin/marketer | 2 | Header types, variable modes, authentication/zero-tap, Meta publishing rules | **Advanced**; simple guided template creation from playbooks |
| WhatsApp Flow list `/flows` | Technical admin | 1 | Meta Flow lifecycle and JSON-like structure | **Advanced** |

### Automations

| Screen / route | Primary user | Current shortest clicks | Jargon / friction | Decision |
|---|---|---:|---|---|
| Chatbot overview `/chatbot` | Owner/admin | 1 | “Chatbot”, sessions, contexts, rules, flows | **Rename Automations** and replace default with playbooks |
| Chatbot settings `/settings/chatbot` | Admin | 2 | Provider keys, SLA/escalation, session timeouts | **Merge** basic controls into Automations; advanced settings retained |
| Keyword rules `/chatbot/keywords` | Owner/admin | 2 | Match type, regex, priority, response types | **Merge** as “When someone says…” simple rule; advanced editor retained |
| Keyword detail `/chatbot/keywords/:id` | Admin | 3 | Regex, priorities and technical response configuration | **Advanced** |
| Bot flows `/chatbot/flows` | Admin | 2 | Flow terminology | **Advanced** visual builder library |
| New/edit bot flow `/chatbot/flows/new`, `/:id/edit` | Technical admin | 3 | Nodes, edges, scripts, API fetches and branching | **Advanced** |
| AI knowledge list `/chatbot/ai` | Owner/admin | 2 | “AI contexts”, priorities, providers and API source | **Merge** into “Business information” |
| AI knowledge detail `/chatbot/ai/:id` | Owner/admin | 3 | Context type, API configuration and priority | **Replace normal path** with paste/upload FAQ form; advanced editor remains |
| Human handoffs `/chatbot/transfers` | Agent/manager | 2 | Transfers, queues, SLA, escalation | **Merge** active handoff into Chats; manager queue in Advanced |

### Results

| Screen / route | Primary user | Current shortest clicks | Jargon / friction | Decision |
|---|---|---:|---|---|
| Agent analytics `/analytics/agents` | Manager | 1 | Transfers, SLA concepts, multiple charts | **Merge** a few outcome cards into Results; detailed view Advanced |
| Meta insights `/analytics/meta-insights` | Analyst/admin | 1 | WABA, granularity, pricing analytics, cache refresh | **Advanced** |
| Current custom dashboard `/` | Analyst/admin | 0 | Arbitrary data sources/metrics/operators | **Advanced** as “Custom reports” |

### Workspace and content settings

| Screen / route | Primary user | Current shortest clicks | Jargon / friction | Decision |
|---|---|---:|---|---|
| General settings `/settings` | Owner/admin | 1 | Meta App ID/Config ID/secret mixed with name/logo; calling settings | **Split**: business profile in simple setup; technical/calling in Advanced |
| WhatsApp accounts `/settings/accounts` | Owner/admin | 2 | Account, Phone Number ID, API version, coexistence/classic modes | **Replace normal path** with Connect WhatsApp wizard; list Advanced |
| WhatsApp account detail `/settings/accounts/:id` | Technical admin | 3 | App ID, Phone ID, Business ID, access token, webhook, API version | **Advanced**; only friendly health summary in normal UI |
| Business profile dialog | Owner/admin | 3 | Embedded modal is acceptable but buried | **Merge** into setup/business profile |
| Quick replies `/settings/canned-responses` | Agent lead | 2 | “Canned responses” | **Rename Saved replies**, link from Chats/Automations |
| Quick reply detail `/settings/canned-responses/:id` | Agent lead | 3 | Shortcut/button configuration | **Keep** under Automations/Advanced depending complexity |
| Labels `/settings/tags` | Owner/admin | 2 | “Tags” is understandable but separate administration adds clicks | **Merge** into Customers; call them Labels |
| Team list `/settings/users` | Owner/admin | 2 | Users, roles, super admin, organization membership | **Replace normal path** with simple Team page |
| User detail `/settings/users/:id` | Owner/admin | 3 | Role IDs and member ownership concepts | **Merge** into Team; advanced account controls retained |
| Teams `/settings/teams` | Manager/admin | 2 | Assignment strategy, per-agent timeout | **Advanced**; “groups” only when needed |
| Team detail `/settings/teams/:id` | Manager/admin | 3 | Round robin/load balanced/manual and timeouts | **Advanced** |
| Roles `/settings/roles` | Technical admin | 2 | RBAC concepts implied; custom roles | **Advanced** |
| Role detail `/settings/roles/:id` | Technical admin | 3 | Permission matrix, resource/action grants | **Advanced** |

### Integrations, security and calling

| Screen / route | Primary user | Current shortest clicks | Jargon / friction | Decision |
|---|---|---:|---|---|
| API keys `/settings/api-keys` | Developer | 2 | API, prefix, expiry | **Advanced** |
| API key detail `/settings/api-keys/:id` | Developer | 3 | Secret handling and API use | **Advanced** |
| Webhooks `/settings/webhooks` | Developer | 2 | Endpoint, events, signatures | **Advanced** |
| Webhook detail `/settings/webhooks/:id` | Developer | 3 | Headers, secret, payload/event terms | **Advanced** |
| Custom actions `/settings/custom-actions` | Developer/admin | 2 | Webhook, JavaScript, redirect and config | **Advanced** |
| SSO `/settings/sso` | Enterprise admin | 2 | SSO, OAuth2/OIDC, callback URL, client ID/secret | **Advanced** |
| Audit logs `/settings/audit-logs` | Compliance/admin | 2 | Resource/action/change internals | **Advanced**, relabel “Activity history” |
| Audit detail `/settings/audit-logs/:id` | Compliance/admin | 3 | Before/after raw changes | **Advanced** |
| Call logs `/calling/logs` | Call agent/manager | 1 | Mostly understandable | **Advanced** until calling enabled; then expose contextual call action in Chats |
| Call transfers `/calling/transfers` | Call agent/manager | 1 | Transfer states and connection internals | **Advanced** |
| IVR flows `/calling/ivr-flows` | Technical call admin | 1 | IVR | **Advanced**, relabel “Phone menu” |
| IVR editor `/calling/ivr-flows/:id/edit` | Technical call admin | 2 | IVR, DTMF, nodes, HTTP callbacks, timings | **Advanced** only |

## Jargon inventory and plain-language replacements

| Current term | Default UI wording | Where technical wording may remain |
|---|---|---|
| Campaign | Send to many / bulk message | Advanced delivery report |
| Contact | Customer | API and data model |
| Chatbot | Automatic replies | Advanced automation builder |
| Keyword rule | “When someone says…” | Advanced rule editor |
| AI context | Business information / answer source | Advanced AI settings |
| Agent transfer | Ask a team member / hand to a person | Advanced queue report |
| Template | Approved message | Advanced template library |
| WhatsApp Flow | WhatsApp form | Advanced |
| Account / WABA | Connected WhatsApp number | Advanced technical details |
| Access token | Secure connection key | Advanced only |
| App ID / Business ID / Phone Number ID | Hidden during Embedded Signup; guided labels in manual fallback | Advanced only |
| Webhook | Connection to another app | Advanced only |
| API key | Developer access key | Advanced only |
| SSO / OIDC | Company sign-in | Advanced only |
| Roles / permissions / RBAC | Admin or Agent | Advanced only |
| Tenant / organization | Business / workspace | Never in normal UI |
| IVR | Phone menu | Advanced only |
| DTMF | Keypad choice | Advanced only |
| SLA | Reply target | Advanced reports |
| Queue | Waiting for a person | Team manager view |
| Meta Insights | WhatsApp delivery and cost details | Advanced reports |

## Keep / hide / merge / delete summary

### Keep and elevate

- Chat inbox and realtime updates
- Customers, labels, notes and conversation history
- Quick replies
- Embedded Signup and account connection test
- Campaign worker, delivery tracking and scheduling
- Basic automatic replies and human handoff
- Simple outcome analytics
- Organization name/logo and team invitations

### Merge into five jobs

- Templates into **Send Messages**
- Keywords, greetings, away messages and AI information into **Automations**
- Handoff and assignment into **Chats**
- Tags, import/export and customer detail into **Customers**
- Dashboard, agent analytics and campaign outcomes into **Results**

### Hide under Advanced

- Custom dashboard builder
- WhatsApp technical account fields
- Template laboratory and WhatsApp Forms builder
- Visual chatbot flow builder
- Detailed AI provider/context configuration
- Roles and permission matrix
- Team routing strategies
- API keys, webhooks, custom actions and SSO
- Audit details
- Calling, phone menus and transfer administration
- Meta analytics internals

### Delete from the default experience

- Default admin credentials
- Raw API errors shown to owners
- Separate navigation entries for every backend resource
- Technical identifiers in lists when a phone number/business name is available
- Configuration-file requirements for the normal installation path

No mature backend capability should be deleted in the first redesign. Removal can be considered only after usage analytics and migration support exist.

## Accessibility and mobile audit

### Existing positives

- Skip link and semantic main/sidebar regions
- ARIA labels on many controls
- Keyboard-aware charts and flow resize controls
- Mobile stacked tables
- Dark/light color mode
- Responsive chat columns

### Gaps to close

- Mobile uses an overlay sidebar instead of persistent job navigation.
- Dense tables/forms produce long phone screens with multiple competing actions.
- Several icon/action controls are visually small; establish a minimum 44×44px touch target.
- The large Chat, Campaign, Template and Flow views need 200% zoom testing.
- Some errors are raw provider/backend strings.
- Focus movement after dialogs, route changes and async errors needs an explicit test matrix.
- Add reduced-motion handling, visible focus checks, AA contrast automation and screen-reader labels for all charts/status-only color.

## Redesign decision

Build a new simple shell and guided setup without breaking existing routes or API contracts. Advanced mode is a UI preference, not a permission boundary. Permissions remain enforced by the backend. The simple shell should compose existing stores/services first; backend work is limited to secure initial setup, persisted onboarding state, playbook orchestration, compliance/budget data, and missing integrations.
