# Reference repositories

**Reviewed:** 2026-12-20  
**Source boundary:** GitHub repository metadata, README and repository license files only. External product sites and hosted documentation were not reachable from this environment. These projects are design/architecture references; no source code was copied.

## Selection

The ten repositories were specified by the product owner and represent high-visibility inbox, workflow, chatbot and WhatsApp projects. Star counts are a point-in-time signal, not a quality ranking.

| Repository | Approx. stars | Observed license | Why it is relevant |
|---|---:|---|---|
| `chatwoot/chatwoot` | 41.7k | MIT for community code; enterprise directory separately licensed | Mature agent inbox and customer-support information architecture |
| `n8n-io/n8n` | 214k | Sustainable Use License plus separately licensed enterprise files | Templates, progressive no-code workflows and integrations |
| `botpress/botpress` | 15k | MIT for this repository’s packages | AI/bot integration boundaries and developer tooling |
| `baptisteArno/typebot.io` | 10.7k | Current repository file: FSL-1.1-Apache-2.0; README badge/text is inconsistent | Conversational visual builder and reusable themes/templates |
| `evolution-foundation/evolution-api` (redirected from `EvolutionAPI/evolution-api`) | 10.4k | Apache-2.0 text with additional brand/usage-notice conditions | Provider adapters, event/queue/media integrations and operational API surface |
| `matiasbattocchia/open-bsp-api` | 687 | Unlicense | Official Cloud API multi-tenant model, inbox, campaign safety and portability ideas |
| `wppconnect-team/wppconnect` | 3.6k | LGPL-3.0-or-later | Session lifecycle lessons; unofficial Web channel to avoid |
| `tulir/whatsmeow` | 8.2k | MPL-2.0 | Robust Go event/client design; unofficial Web channel to avoid |
| `WhiskeySockets/Baileys` | 12k | README states MIT; GitHub license endpoint returned no file | Protocol/session lessons; unofficial Web channel to avoid |
| `wwebjs/whatsapp-web.js` (redirected from `pedroslopez/whatsapp-web.js`) | 23k | Apache-2.0 | Browser-session operational risk and explicit block-risk warning |

License labels above are observations, not legal approval. Re-check the exact version and all repository-specific files before using any dependency or code.

## Ideas to adopt

### 1. Chatwoot

**Observed:** a conversation-first support product, centralized inbox, contact profiles, labels, teams, custom views, automation and a separate help-center concept.

**Adopt:**

- Make the inbox the primary daily surface.
- Keep customer context beside the conversation, but collapse secondary detail.
- Use clear states such as open/waiting/resolved rather than exposing automation internals.
- Put assignment and handoff inside the conversation.
- Separate owner setup from agent work.

**Do not copy:** enterprise-only implementation or assets; use only information-architecture lessons.

### 2. n8n

**Observed:** a simple quick start, a large template catalog, visual building for advanced users, model/provider flexibility, human approvals and extensive integrations.

**Adopt:**

- Lead with ready-made playbooks, not a blank canvas.
- Separate “use a template” from “build from scratch.”
- Keep provider-neutral interfaces.
- Show execution status and actionable failures.
- Preserve the graph builder under Advanced.

**Do not copy:** source or enterprise/fair-code features. The Sustainable Use License is not a permissive source for a competing hosted product.

### 3. Typebot

**Observed:** a polished visual conversational builder, reusable themes, test/share workflow, blocks for common integrations, variables and detailed completion/drop-off analytics.

**Adopt:**

- Preview automations before activation.
- Use a small library of understandable blocks in simple mode.
- Offer reusable playbook templates and a guided fill-in form.
- Show where users leave an automation.

**Do not copy:** code. The current license file restricts competing use, and its README/license badge is inconsistent enough to require legal review.

### 4. Botpress

**Observed:** modular integrations, bot/plugin packages, generated integration templates and cloud-oriented AI agent tooling.

**Adopt:**

- Treat AI providers and business tools as adapters.
- Define explicit inputs/outputs and test harnesses for integrations.
- Keep advanced AI/tool configuration separate from the owner’s “business information.”

**Caution:** the GitHub repository is a development hub, not evidence that all hosted Botpress product code is available under the same terms.

### 5. Evolution API

**Observed:** multiple channel/provider adapters, queues, event streams, S3/MinIO, integrations with Chatwoot/Typebot/n8n/AI, authentication and manager tooling.

**Adopt:**

- Strong provider boundary around WhatsApp calls.
- Durable queue/event integration patterns and media abstraction.
- Health/connection state surfaced to operators.
- No-code connectors as optional adapters.

**Reject for this product:** its Baileys/QR path. This product will use official Meta Cloud API only.

**License caution:** the current repository adds branding and usage-notice conditions to Apache text. Do not copy code without a specific legal review.

### 6. OpenBSP API

**Observed:** multi-tenant official Cloud API support, inbox, AI agents, campaigns that consider messaging limits/template quality, contact opt-out handling, import/export, data deletion and n8n/MCP tooling. It also includes an unofficial WhatsApp Web bridge.

**Adopt as design ideas:**

- Official Cloud API account/address abstraction.
- Campaign pause/guardrail decisions tied to account/template health.
- Opt-out as a server-enforced send policy.
- Data portability and deletion as product features.
- Integration tools receive conversation context through a narrow interface.

**Reject:** unofficial bridge/QR mode and unnecessary multi-channel expansion during the first product phase.

### 7. WPPConnect

**Observed:** browser automation, multiple sessions, QR pairing, broad WhatsApp Web features and explicit session/browser operational requirements.

**Learn from but do not adopt:**

- Session state needs health monitoring and private storage.
- Upstream web-client changes can break integrations suddenly.
- Chromium/Puppeteer materially increases deployment complexity.

The product decision is official Cloud API only, so WPPConnect is not a runtime dependency.

### 8. whatsmeow

**Observed:** a Go library for WhatsApp Web multidevice events, receipts, retries, app state and group operations.

**Learn from but do not adopt:**

- Typed events and retry receipts are useful architectural patterns.
- A client protocol library should be isolated behind an adapter.

It is an unofficial WhatsApp Web client and provides capabilities that differ from the official business platform. It is out of scope.

### 9. Baileys

**Observed:** a reverse-engineered WhatsApp Web library with explicit non-affiliation disclaimer, protocol/security update burden and warnings against misuse/spam.

**Documented reason to avoid:**

- not the official Business Cloud API;
- protocol and security churn;
- account/policy risk;
- QR/session credential operations;
- encourages capabilities that do not map cleanly to approved business messaging.

No Baileys dependency or QR connection path should be added.

### 10. whatsapp-web.js

**Observed:** a Node client that runs through the WhatsApp Web browser app. Its README explicitly says blocking is possible and that unofficial clients/bots are not considered safe.

**Documented reason to avoid:**

- browser/Chromium dependency;
- fragile web-client coupling;
- persistent session credentials;
- explicit account blocking risk;
- no official template/quality/limit model.

No whatsapp-web.js dependency should be added.

## Cross-reference conclusions

### Product patterns worth using

1. Conversation-first daily navigation (Chatwoot)
2. Templates/playbooks before a blank builder (n8n, Typebot)
3. Progressive disclosure from preset to visual canvas (n8n, Typebot)
4. Provider-neutral integration contracts (n8n, Botpress, Evolution)
5. Server-enforced campaign/opt-out safety (OpenBSP)
6. Explicit connection health and actionable failures (Evolution, unofficial libraries’ operational lessons)
7. Data export/deletion as customer features (OpenBSP, Chatwoot positioning)
8. Official Cloud API only for a commercial small-business product

### Patterns deliberately rejected

- QR-code or linked-device onboarding
- Unofficial WhatsApp Web protocols
- Exposing an API-first console as the owner product
- Starting users on an empty automation canvas
- Copying source from fair-code, source-available or specially conditioned repositories
- Expanding to every channel before the WhatsApp product is simple and reliable

## Research limitation

Meta official documentation and Ugandan payment-provider official documentation were outside the sandbox’s allowed network hosts. Current policy, pricing and provider availability were therefore **not verified** in this research. They remain release gates and must not be filled from third-party repository claims.
