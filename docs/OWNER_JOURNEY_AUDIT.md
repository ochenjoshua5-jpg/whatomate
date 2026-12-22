# Android owner journey audit

**Audit date:** 2026-12-20  
**Audited commit:** `3c3bb0aa66e786c1ba182905564c202575532bf2`  
**Builds on:** [`REDESIGN_AUDIT.md`](REDESIGN_AUDIT.md), [`../PRODUCTIZATION_BRIEF.md`](../PRODUCTIZATION_BRIEF.md), merged PR #1, and open PR #2  
**Goal tested on paper:** A nontechnical Ugandan shop owner, using only Android, installs Whatomate, connects the shop's existing WhatsApp Business number, and replies to a customer in under 10 minutes, excluding Meta approval.

This is a repository audit, not a usability-test result. No production Meta account, live hosted service, or Android device was exercised for this document. A flow is marked **blocked** whenever the repository cannot complete it as specified; it is not credited as working from code inspection alone.

## 1. Executive verdict

The current product does **not** meet the owner goal.

| Requirement | Current result | Main reason |
| --- | --- | --- |
| Install and open without technical setup | **Fail** | An APK without `WHATOMATE_DEFAULT_SERVER_URL` asks for a web address. Error and back paths expose “Change address.” |
| Many businesses use one hosted service | **Fail** | `/setup` creates the one first owner for the whole installation. A later business cannot create its own organization. |
| Owner signup with business name, email, password | **Fail** | First-install setup also requires full name and is global. `/register` is only a raw organization-ID join path. |
| One-time staff link or QR | **Fail** | “Copy invite link” exposes reusable `/register?org=<UUID>`; there is no signed, expiring, one-use invitation or QR. |
| One-button official WhatsApp connection with Coexistence | **Fail** | The owner first reaches a technical account page, chooses between two modes, and the flow uses a version-3 JavaScript SDK setup. |
| Supported browser and return to Android app | **Fail** | There is no Android app-link/deep-link callback or persisted handoff state. The WebView blocks multiple windows and has no native bridge. |
| Automated server-side code exchange and event subscription | **Partial** | Code exchange and subscription are attempted, but subscription failure is only logged and can still produce a success response. |
| Exactly four tabs | **Fail** | Current tabs are Chats, Customers, Send messages, Automations, and Results. |
| Common task within three taps | **Fail** | Replying from Home or from the post-connection screen needs four deliberate control activations; it is three only after already entering Chats. |
| Owner never sees prohibited technical terms | **Fail** | Normal and fallback paths expose address/server/API/account/ID/version/SDK/code/PIN language; Advanced exposes all prohibited terms. |
| Business type, hours, and products/services setup | **Fail** | No owner onboarding step collects these fields. |
| Five simple automation cards and vertical templates | **Fail** | Current screen offers five general playbooks, not the required welcome, away, price list, opening hours, and order-follow-up switches or five business-type templates. |
| AI drafts only; person sends; “talk to a person” | **Fail** | Existing AI/chatbot features can automate responses. Current starter fallbacks mention a team member, but there is no universal owner-facing draft-only rule or guaranteed phrase/action. |
| Simple connection health with one “Fix it” action | **Fail** | Owners see status, test, subscribe, configuration, and account-detail controls. |
| Notifications, offline drafts, weak-network retry | **Partial/Fail** | Web notifications/toasts and retry pieces exist, but Android push is absent and the offline page explicitly says replies are not stored. |
| Verified usage/cost meter | **Fail** | Send review deliberately says that a reliable estimate is not shown yet. |
| 360px owner journey E2E | **Fail** | The closest shell test uses 390×844. No current test uses a 360px viewport or completes install-to-first-reply. |

**Blocking conclusion:** on a shared, already-initialized hosted service, a new shop owner cannot sign up at all. On an empty installation, only the first business can proceed, and its Android/WhatsApp connection path remains technical and unverified.

## 2. Counting method

Tap counts in this audit use these rules:

- Count every deliberate activation of an app, field, button, link, tab, dialog choice, or Android system-back action.
- Count field focus once per field. Typing, waiting, and scrolling are reported separately and do not add taps.
- Count the Android launcher tap as **Open app**. Store download, sideload permission, and Android package-installer prompts are not assigned a fixed count because there is no published store journey in the repository and OS prompts vary.
- Count from the screen named in each table. A task may therefore be within three taps after the owner is already in a destination while still exceeding three taps from Home.
- Meta-owned screens are not given a made-up count. Their steps vary by account state, business portfolio, verification, and billing. They are shown as **Meta-owned variable steps**.
- Hardware keyboard actions and implicit keyboard “Next/Go” shortcuts are not used to make counts look lower.

## 3. Current install-to-first-reply journey

### 3.1 APK without a baked hosted address: first ever business

This is the path taken by a fresh build when `WHATOMATE_DEFAULT_SERVER_URL` is empty and no address is saved.

| Step | Screen / route | Owner action | Tap | Running total | Finding |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | Android launcher | Open Whatomate | 1 | 1 | App opens “Connect Whatomate.” |
| 2 | Native address setup | Focus “Whatomate web address” | 1 | 2 | Owner must already know an HTTPS address. |
| 3 | Native address setup | Tap “Connect securely” | 1 | 3 | App calls `/api/setup/status`; this is operator setup, not shop-owner work. |
| 4 | `/setup` | Focus business name | 1 | 4 | Only available while the entire installation has no user. |
| 5 | `/setup` | Focus full name | 1 | 5 | Extra field beyond the requested three signup fields. |
| 6 | `/setup` | Focus email | 1 | 6 | — |
| 7 | `/setup` | Focus password | 1 | 7 | Requires 12 characters. |
| 8 | `/setup` | Focus confirm password | 1 | 8 | — |
| 9 | `/setup` | Tap “Create owner account” | 1 | 9 | Creates the installation's first owner and signs that person in. |

**Result after nine taps plus data entry:** Home is reached only for the first business on an empty installation. This is not repeatable signup for a shared service.

A release APK with a valid baked address removes steps 2–3, reducing this first-ever path to seven taps. That does not fix shared-business signup.

### 3.2 APK pointed at an already-initialized shared service: new business

| Step | Screen / route | Owner action | Tap | Running total | Finding |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | Android launcher | Open Whatomate | 1 | 1 | A release with a baked address can load the app directly. |
| 2 | `/login` | — | — | 1 | Router sees `setup_required=false` and shows sign-in. There is no “create my business” route. |

**Result:** **blocked.** The owner does not yet have credentials and cannot create a business. “Need access? Ask the business owner to add you” assumes a business already exists.

### 3.3 Existing owner's sign-in path

| Step | Screen / route | Owner action | Tap | Running total |
| ---: | --- | --- | ---: | ---: |
| 1 | Android launcher | Open Whatomate | 1 | 1 |
| 2 | `/login` | Focus email | 1 | 2 |
| 3 | `/login` | Focus password | 1 | 3 |
| 4 | `/login` | Tap “Sign in” | 1 | 4 |

SSO buttons may appear, adding a provider-owned flow whose count is not stable. Password reset and owner recovery are not implemented.

### 3.4 Current WhatsApp connection path

Starting on Home after the first owner has been created:

| Step | Screen / route | Owner action | Tap | Running total | Finding |
| ---: | --- | --- | ---: | ---: | --- |
| 1 | `/` | Tap “Start” beside “WhatsApp number connected” | 1 | 1 | Opens the technical `/settings/accounts` route. |
| 2 | `/settings/accounts` | Tap “Connect with Facebook” | 1 | 2 | “Add account” remains a competing manual action. |
| 3 | Connection-method dialog | Tap “Select mode” under the recommended mobile-app option | 1 | 3 | Owner must understand a choice between Coexistence and Classic Cloud API. |
| 4 | Meta-owned flow | Authenticate, choose/create assets, accept terms, select/verify number | variable | variable | Cannot be counted or timed from this repository. |
| 5 | Callback in spawning page | Code is posted to `/accounts/exchange-token` | 0 | variable | Server exchanges the code, discovers identifiers, creates/updates the account, and attempts subscription. |

The current Vue setup sends `featureType: whatsapp_business_app_onboarding`, `sessionInfoVersion: '3'`, and `version: 'v3'`. Current official Meta documentation says Embedded Signup versions 2 and 3 were deprecated on 2026-10-15, so this setup must not be shipped as the target flow.

The Android wrapper does not implement an external-browser handoff and return:

- no verified Android App Link or custom return URI is declared;
- no signed, expiring onboarding state is persisted for a browser callback;
- no route consumes an Android return;
- WebView settings disable multiple windows and JavaScript-opened windows;
- all non-host links open externally, but there is no matching path back into the app.

The code therefore does not establish that Meta Embedded Signup works in the Android app. A desktop/browser-oriented JavaScript callback is not evidence of Android success.

### 3.5 First reply after connection

Assumption: a customer has already sent a message, so the 24-hour customer-service window is open and the conversation appears in the inbox. Starting where the current connection callback leaves the owner, `/settings/accounts`:

| Step | Screen / route | Owner action | Tap | Running total |
| ---: | --- | --- | ---: | ---: |
| 1 | Mobile bottom navigation | Tap “Chats” | 1 | 1 |
| 2 | `/chat` | Tap the customer's conversation | 1 | 2 |
| 3 | `/chat/:contactId` | Focus “Type a message” | 1 | 3 |
| 4 | `/chat/:contactId` | Tap Send | 1 | 4 |

From inside Chats, selecting a conversation, focusing the composer, and sending is exactly **three taps**. From Home or the post-connection account screen it is **four**. A failed outgoing message adds one retry tap. If the 24-hour window is closed, the owner must choose an approved message and potentially fill parameters, so the path is longer.

### 3.6 Aggregate count

| Scenario | In-product taps before Meta | Meta-owned steps | Taps after Meta to first reply | Total known taps |
| --- | ---: | ---: | ---: | ---: |
| Empty installation, address-entry APK | 12 | variable | 4 | **16 + Meta** |
| Empty installation, baked-address APK | 10 | variable | 4 | **14 + Meta** |
| Existing shared installation, new business | 1 | not reached | not reached | **Blocked** |
| Returning connected owner from app open through sign-in and reply | 4 through sign-in | none | 4 from Home | **8** |

The under-10-minute goal is not currently measurable because the repeatable new-business path is blocked and Meta/Android return has not been exercised.

## 4. Normal, error, and fallback branches

### Android shell

| Branch | Extra owner action | Visible wording / issue | Outcome |
| --- | ---: | --- | --- |
| Invalid address | Tap Connect after entering it | Validation error; owner must diagnose an address | Stays on setup |
| Host is not Whatomate | Tap Connect | “setup check,” HTTP status, or “server” wording | Stays on setup |
| Wrong content type | Tap Connect | “JSON response” | Stays on setup |
| Network/certificate failure during check | Tap Connect | “internet connection,” “HTTPS certificate” | Stays on setup |
| Main page load failure | Tap “Try again” | “The server could not be reached” | Retries same address |
| Main page load failure, alternate | Tap “Change address” | Clears cookies and local web storage as well as address | Returns to technical setup and signs the owner out |
| Android back at app root | Back, then choose an item = 2 activations | Dialog offers Close app, Change address, About/source, Stay | Technical address control is always exposed |
| Renderer failure | Tap “Try again” | “Android web view stopped” | Reloads |
| External-link failure | No stable recovery | “No app can open this link” | Dead end until owner installs a handler |

### Account creation and staff access

| Branch | Current behavior | Risk |
| --- | --- | --- |
| Two owners race first setup | One receives “This app is already set up” and a Sign in link | Second business is not onboarded. |
| Owner wants to add staff | Advanced tools → Advanced settings → Users → Copy invite link | At least four activations from the user menu before sharing; no QR. |
| Recipient opens invite | `/register?org=<UUID>` asks full name, email, password and confirmation | Raw organization identifier is reusable, not expiring, not recipient-bound, and not auditable as a one-time invitation. |
| Owner creates staff directly | Users → Add user | Owner must choose role/system concepts and can set a password for someone else. |

### WhatsApp connection

| Branch | Current behavior | Risk |
| --- | --- | --- |
| Embedded configuration missing | “Connect with Facebook” disappears; “Add account” opens the manual form | Owner must supply App ID, phone/business IDs, access key, app secret, version, and verification value. |
| SDK still loading | Empty-state connect button is disabled; top action can open dialog, then reports SDK not loaded | No single recovery action or plain-language status. |
| Owner cancels Meta login | “Facebook login was cancelled” | Repeats the same multi-step route. |
| Meta callback lacks code | “Incomplete data from Facebook: missing authorization code” | Provider/developer wording is exposed. |
| Code exchange fails | Backend/provider error can be shown by `getErrorMessage` | Raw technical failure can reach the owner. |
| Standard number registration fails | Account may remain `pending_registration`; UI says phone registration is required | Owner is sent toward technical account details. |
| Event subscription fails | Backend logs the failure but continues saving and can return success | UI can say connected while incoming messages never arrive. |
| Active account succeeds | UI may reveal a generated “2FA PIN” | Secret/operational burden is put on the owner. |
| Owner opens the connected row | Technical account-detail screen | Test, Subscribe, App ID, IDs, access key, app secret, callback settings, version, and manual configuration are exposed. |

### First reply

| Branch | Extra activations | Current behavior |
| --- | ---: | --- |
| No conversations | Add-customer button + form fields + Create | A created customer is not an inbound message and does not open a service window. The empty state only says “No contacts found.” |
| No contact selected | Select conversation | Large blank panel says “Select a conversation.” |
| Customer-service window closed | Open approved-message picker + choose/fill/send | “24-hour messaging window” and “template” terminology is shown. |
| Send request fails | Retry = 1 | Failed bubble can be tapped/retried, but the current composer draft is not persisted offline. |
| Device offline before app loads | “Try again” after reconnect = 1 | Offline page says customer messages and replies are not stored on the device. |

## 5. Route-by-route owner task inventory

Counts start on authenticated Home and use the shortest visible current path. “Data-entry taps” count field focus; typing is excluded.

| Owner job | Current route and shortest path | Navigation/action taps | Data-entry taps | Result |
| --- | --- | ---: | ---: | --- |
| Reply to an inbound customer | Home → Open chats → conversation → composer → Send | 3 plus composer focus | 1 | Four total activations; three only when already in Chats. |
| Add a customer | Customers → Add contact → phone → optional name → Create | 3 | 1 required, 2 typical | Four required or five typical activations. Account and tags can add more. |
| Message a saved customer | Customers → Message → composer → Send | 3 plus composer focus | 1 | Four total; may be blocked by the 24-hour window. |
| Send a bulk offer/update | Send messages → New message → recipient field → opt-in box → Choose message → connected number → approved message → optional variables/name → Review → Send | 7 minimum action/selection activations | 1 recipient field plus optional variables/name | No cost estimate; uses “Send messages,” not required “Send Offer.” |
| Turn on a starter automatic reply | Automations → Activate playbook | 2 | 0 | Quick, but cards do not match required on/off automations or vertical setup. |
| Pause automatic replies | Automations → Pause replies | 2 | 0 | Meets three-tap target, but an automated chatbot can send rather than only draft. |
| View results | Results tab | 1 | 0 | Fifth destination, contrary to exactly four. |
| Connect WhatsApp | Home Start → Connect with Facebook → select recommended mode | 3 before Meta | 0 | Technical route and variable Meta steps; Android return unimplemented. |
| Retry connection-page load | Try again | 1 | 0 | No friendly health diagnosis. |
| Add staff using current invite link | User menu → Advanced tools on → Advanced settings → Users → Copy invite link | 5 on first use | 0 | Link is reusable raw organization membership, not a one-time invite or QR. |
| Sign out | User menu → Log out | 2 | 0 | — |
| Change language/theme | User menu → control | 2+ | 0 | User menu mixes daily status, profile, technical mode, theme, language, and sign-out. |

### Current mobile destinations

The bottom bar has five permission-filtered items:

1. Chats
2. Customers
3. Send messages
4. Automations
5. Results

The required end state has exactly four:

1. Chats
2. Customers
3. Send Offer
4. More

Home is currently reached by tapping the Whatomate brand, not by a bottom tab. Advanced tools are toggled from the user menu rather than located at **More → Advanced**.

## 6. Owner-visible wording inventory

### 6.1 Acceptance-criterion prohibited words

A word is considered exposed when an owner can reach it through normal controls, an error, or the current Advanced toggle. Source-code-only occurrences do not count.

| Prohibited concept | Current owner-visible examples | Path | Required treatment |
| --- | --- | --- | --- |
| URL / address | “Whatomate web address,” example `https://…`, “Change address,” callback URL in advanced settings | First open, load error, back dialog, account detail | No normal owner wording. Keep address change behind a deliberate hidden developer gesture. |
| Server | “server,” “that server,” “Whatomate server,” “server could not be reached” | Native setup and error paths | Replace with “Whatomate is unavailable” and one retry/help action. |
| API | “WhatsApp Business API,” “API version,” “API keys,” “API response” | WhatsApp pages and Advanced | Hide from owner paths. |
| Webhook | “Subscribe app to receive webhooks,” “Webhook configuration,” Webhooks navigation | Account detail and Advanced | Hide; connection flow performs and verifies subscription itself. |
| Token | “Access token,” “webhook verify token,” token-oriented backend errors | Manual account setup/detail | Hide; never echo provider errors containing it. |
| WABA / business-account identifier | Business Account ID and WABA-oriented analytics/internal errors | Account detail and Advanced reports | Show connected phone/business name only. |
| Phone Number ID | Table column and account form/detail | WhatsApp accounts | Hide. |
| JSON | “JSON response,” “JSON format,” response body/headers | Native address error and Advanced builders | Replace owner error; keep only in developer-only tools. |
| Docker | Not found in the current rendered owner UI | Documentation/deployment only | Keep out of owner UI. |

### 6.2 Other confusing or implementation-oriented wording

| Current wording | Where seen | Why it is a problem | Plain-language direction |
| --- | --- | --- | --- |
| Account / WhatsApp accounts | Setup checklist and account screens | Sounds like a technical resource rather than the shop's number | “WhatsApp number” |
| Connect with Facebook | Account list | Meta owns both brands, but the owner is connecting WhatsApp | “Connect WhatsApp” |
| Choose connection method | Connection dialog | Makes the owner decide architecture | Remove choice; use Coexistence automatically when eligible |
| Sync with mobile app / Coexistence | Connection dialog | “Coexistence” is provider jargon | “Keep using WhatsApp Business on this phone” |
| Direct cloud API / Classic | Connection dialog | Technical and destructive choice | Advanced/operator-only fallback |
| SDK | Connection loading error | Developer term | “Connection is still getting ready” |
| Authorization code | Callback error | Developer term | “WhatsApp did not finish connecting” |
| Phone registration / pending registration | Post-connect status | Internal lifecycle | “WhatsApp needs one more step” with one Fix it action |
| 2FA PIN | Success toast | Secret-management burden and unclear purpose | Store securely; expose only in a protected recovery path if officially required |
| Incoming / outgoing defaults | Account list/detail | Routing implementation | Hidden |
| Template | Chats and advanced message pages | Meta term is unfamiliar | “Approved message” in owner UI |
| Campaign | Details/routes | Marketing-system term | “Offer” or “send” |
| Contact | Chats, dialogs, error strings | Required owner language is customer | “Customer” |
| Workspace / organization | Home, settings, users | Multi-tenant implementation | “Business” |
| Opted-in | Home/send | Compliance concept without a recording flow | “Agreed to receive offers,” with recorded date/source |
| Marketing opt-out | Chat/customer detail | Legal implementation phrase | “Does not want offers” |
| Service window | Chat expiration state | Meta policy term | “The customer last wrote more than 24 hours ago” |
| Chatbot / agent / transfer / queue | Chat and user menu | Call-center terminology | “Automatic reply,” “team member,” “waiting for your team” |
| Playbook | Automations | Product jargon for a novice | “Ready-made reply” |
| Bulk send | Home/results | Understandable to some, but impersonal | “Send an offer to customers” |
| SSO / credentials | Login/Advanced | Enterprise terminology | “Company sign-in” or hidden |
| Secure hash | Setup footer | Implementation detail does not help completion | “Your password stays private” |
| Source commit / AGPL-3.0 | Android About | Legally useful, but not a daily task | Keep under More → About, not onboarding |

### 6.3 One-primary-action review

| Screen | Competing primary actions today |
| --- | --- |
| Native address setup | Connect, deploy guide, source/licence |
| Home | Open chats plus up to four quick-action cards plus setup starts |
| WhatsApp account list | Connect with Facebook and Add account; repeated again in empty state |
| Connection method dialog | Two equally available “Select mode” buttons |
| Account detail | Test, Subscribe, Profile, Save, Delete, manual fields |
| Customers | Import/Export and Add contact |
| Chat composer | Emoji, saved responses, approved messages, attachment, and Send all compete in one row |
| Send wizard | Better constrained, but account/message/name/variables remain on one step and cost is unknown |

## 7. Product and implementation gaps by planned PR

### Step 2 — shared hosted service and no-address Android flow

- Bake exactly one production origin into the release APK.
- Remove address/deploy controls from first run, load errors, and root-back choices.
- Keep a developer override only behind an intentional hidden action and a warning that it signs the device out.
- Do not call a free Northflank Sandbox deployment production-grade or guaranteed; it has operator authorization/payment-method and reliability constraints.

### Step 3 — business signup and one-time staff invitations

- Separate installation bootstrap from public business creation.
- Create an organization and owner membership transactionally for each signup.
- Ask for business name, email, and password on the first signup screen; collect owner name later only when needed.
- Add signed, random, hashed, expiring, recipient/role-bound, one-use invitations with revocation and audit history.
- Provide WhatsApp share and QR from the same invitation; never encode the organization UUID as authority.
- Preserve tenant scoping in handlers, queues, WebSockets, caches, files, and analytics.

### Step 4 — official Embedded Signup with Coexistence

- Use Meta's current Embedded Signup version, not v3.
- Begin from one “Connect WhatsApp” button and prefer WhatsApp Business app onboarding.
- Use a supported external browser on Android and a verified return link with state/nonce, expiry, one-time use, and organization/user binding.
- Exchange the returned code only on the server.
- For Coexistence, skip number registration when Meta says it is already registered.
- Treat event-subscription failure as incomplete setup, not success.
- Subscribe the required Coexistence fields, verify receipt, and show only “WhatsApp is working” or one “Fix it” action.
- Keep identifiers and secrets out of responses and owner-visible errors.

### Step 5 — four destinations

- Replace the five-item bottom bar with Chats, Customers, Send Offer, More.
- Put Home content, automations, results, team, health, notifications, profile, about/source, and Advanced inside More or contextual entry points.
- Make unread reply reachable in no more than three activations from first authenticated screen, for example by opening Chats as the default or deep-linking directly to the first unread conversation.

### Step 6 — simple automations and business templates

- Ask business type, opening hours, and products/services before offering automations.
- Create independent on/off cards for welcome, away, price list, opening hours, and order follow-up.
- Prefill shop, salon, clinic, school, and restaurant wording.
- Every automatic path must visibly offer “talk to a person.”
- Any generative AI feature drafts text for review; only a human taps Send.

### Step 7 — reliability and cost

- Add Android notification permission and a small, official push delivery design rather than relying only on an active WebSocket.
- Persist unsent drafts locally per business/customer, encrypt or minimize sensitive local content, and clear drafts after confirmed send/sign-out.
- Distinguish queued, sending, accepted, delivered, and failed; retry safely with idempotency.
- Record bulk-message consent source/time and enforce opt-out/STOP before queueing and in workers.
- Build cost from current rate data and delivered-message pricing events; do not hard-code “free.”

## 8. Ranking the five out-of-the-box ideas

Scores use **5 = highest**. For cost and risk, a lower score is better. “Free” means no new paid SaaS dependency; it does not erase Meta messaging charges, hosting limits, or operator time.

| Rank | Idea | Owner value | Build cost | Product/technical risk | Why / decision |
| ---: | --- | ---: | ---: | ---: | --- |
| 1 | Shareable `wa.me` QR poster | 5 | 1 | 1 | Cheapest direct growth loop. It gets customers to initiate the chat, opening a service window and avoiding cold-list behavior. Generate locally, include preview/download/share, and use the connected public number plus optional prefilled greeting. **Build first after connection is reliable.** |
| 2 | Pre-connection demo mode | 4 | 2 | 1 | Lets an owner understand Chats, Customers, Offer, and More before Meta approval. Use clearly labelled synthetic data, no network send, and a persistent “Connect WhatsApp” action. **Build second.** |
| 3 | Unanswered-customer daily summary | 5 | 3 | 2 | Strong retention and “lost sale” value using existing unread/last-message data. Start with in-app/Android notification and an owner-selected time; avoid exposing message text on a locked screen by default. **Build third.** |
| 4 | Forwarded price-list quick replies | 4 | 3 | 3 | Valuable for shops, but forwarded text/images/files vary. Begin with pasted/forwarded text, deterministic extraction, duplicate detection, and mandatory human review. Do not promise image OCR or automatic sending in the first version. **Prototype after templates.** |
| 5 | Voice-note setup | 4 | 5 | 4 | Accessible for busy owners, but reliable transcription introduces model download/compute, microphone permission, language/accent quality, privacy, APK-size, and correction UX. The Android shell currently denies microphone access. A fully free high-quality transcription path is not established. **Defer.** |

**Cheapest winners:** `wa.me` QR poster and demo mode. They create owner value without a paid AI service and have bounded safety risks.

## 9. Current official Meta constraints to carry into implementation

The following was checked against official Meta developer documentation on 2026-12-20. It is a coding gate, not proof that the current app works.

1. Current Embedded Signup documentation says versions 2 and 3 were deprecated on **2026-10-15** and integrations must use version 4.
2. Current documentation describes Embedded Signup as compatible with desktop and mobile, while an older overview still says it works only in web browsers and not mobile browsers. Because the official pages conflict, Step 4 must verify the generated version-4 implementation in Meta's Embedded Signup Builder/Integration Helper and on a real supported Android browser before claiming support.
3. A completed flow returns an exchangeable code and account/phone identifiers. The code must be sent to the service and exchanged server-to-server for a business token.
4. Post-flow work includes subscribing the app to events. Standard Cloud onboarding registers the number; Coexistence skips registration because the WhatsApp Business app number is already registered.
5. Coexistence is the official path that allows the business to keep using the WhatsApp Business app and preserve history while using a partner app concurrently.
6. Advanced access/App Review is required for the WhatsApp management and messaging permissions before broad customer onboarding. A default limit of 10 newly onboarded businesses in a rolling seven days applies before higher approval limits.
7. Embedded Signup documentation says Tech Provider/Tech Partner customers must add a payment method before messaging, while the current pricing page says service messages inside the free monthly tier can be delivered without one. This official-document conflict must be tested with the actual partner/account type; making Whatomate free cannot remove a Meta billing requirement.
8. Pricing is per delivered business-to-user message. Effective 2026-10-01, each business phone number receives 1,000 free service messages per month; unused allowance does not roll over, and Meta charges service messages after the free tier. User-to-business messages are not charged by Meta. Template categories and free-entry-point rules differ.
9. Service replies are free-form only while the 24-hour customer-service window is open. Outside it, an approved message is required.
10. Bulk sends still require valid consent. The existing worker blocks contacts already marked as opted out, but the wizard only asks for an unrecorded checkbox and there is no complete global STOP workflow proven by the owner journey.
11. The repository currently has Graph version fallbacks/defaults at v18, v21, and v24 in different layers. Step 4 must centralize a currently supported version and test every call; Embedded Signup flow version 4 is a separate version choice.

Official sources:

- [Embedded Signup](https://developers.facebook.com/docs/whatsapp/embedded-signup/)
- [Manage messaging accounts](https://developers.facebook.com/docs/whatsapp/embedded-signup/manage-accounts)
- [Client phone numbers](https://developers.facebook.com/docs/whatsapp/embedded-signup/manage-accounts/phone-numbers)
- [Cloud API registration](https://developers.facebook.com/docs/whatsapp/cloud-api/reference/registration)
- [WhatsApp webhooks](https://developers.facebook.com/docs/whatsapp/cloud-api/guides/set-up-webhooks/)
- [Service messages](https://developers.facebook.com/docs/whatsapp/cloud-api/guides/send-messages)
- [Pricing](https://developers.facebook.com/docs/whatsapp/pricing/)

## 10. Test evidence and missing proof

### Existing evidence inspected

- PR #2's seven checks are green at the audited commit.
- Android URL validation, release lint/build, frontend unit/build checks, backend checks, and deployment smoke qualification exist in CI.
- The simple-shell E2E confirms five destinations at desktop and at 390×844.
- Send-wizard E2E confirms recipient review, opt-in checkbox, approved-message choice, and the explicit absence of a cost estimate.
- Automation E2E confirms a starter playbook can be activated and includes a team-member fallback.

### Not tested and therefore not claimed

- Fresh Android install on a physical 360px-wide device.
- Play Store install or update.
- Hosted new-business signup, because it is not implemented.
- One-time staff link or QR, because it is not implemented.
- Meta Embedded Signup version 4.
- External-browser Android handoff and return.
- Coexistence with an existing Ugandan WhatsApp Business number.
- Incoming event receipt after subscription.
- End-to-end first reply under 10 minutes.
- Android push while the app is closed.
- Offline draft recovery and weak-network retry.
- Verified Uganda-specific template-message cost estimates.

## 11. Definition of done for the implementation sequence

The product goal can be claimed only after one automated 360px journey and one real-device acceptance run prove:

1. Release APK opens with no address prompt.
2. A second independent business can sign up with business name, email, and password.
3. Business data cannot cross tenant boundaries.
4. The owner taps one Connect WhatsApp action, completes current official Coexistence in an external supported browser, and returns to the same signed-in business.
5. The service exchanges the code, finishes all required post-flow work, receives an event, and shows “WhatsApp is working.”
6. A seeded/incoming customer is opened and receives a human-sent reply in no more than three app activations from the first authenticated destination.
7. Elapsed median time is below 10 minutes, excluding Meta approval but including data entry and network waits.
8. Error runs for offline, callback replay, wrong tenant/state, subscription failure, expired service window, and failed send each provide one safe recovery action.
9. No owner-path screenshot, accessibility tree, toast, or error includes URL, server, API, webhook, token, WABA, Phone Number ID, JSON, or Docker.
10. AGPL source and notices remain reachable under More → About without entering the onboarding path.
