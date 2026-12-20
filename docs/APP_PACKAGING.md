# App packaging

**Updated:** 2026-12-20

## Implemented baseline: installable PWA

The Vue application now includes:

- a web app manifest;
- 192px, 512px and maskable icons;
- a production service worker;
- a safe offline explanation page;
- mobile viewport/safe-area metadata;
- a persistent five-job mobile bottom bar;
- standalone display metadata and Chats/Send shortcuts.

The service worker caches only the application shell and static assets. It deliberately bypasses `/api/` and WebSocket traffic and does not create an offline customer-message store. A user who loses connection sees an explanation and retry action rather than stale business data.

### PWA verification

Test from a production HTTPS build (localhost is also considered secure by browsers):

1. manifest loads with `application/manifest+json`;
2. service worker installs and controls the page after reload;
3. install prompt or browser install menu is available;
4. installed app opens at the configured base path;
5. Chats and Send shortcuts resolve at root and subpath deployments;
6. offline navigation shows the cached shell/offline explanation;
7. API requests are not served from Cache Storage;
8. icon safe zones pass Android maskable preview;
9. Lighthouse PWA checks pass in Chrome’s current audit set.

Do not claim a PWA score until this is measured on a deployed production build.

## Desktop options (documented, not shipped)

### Tauri — recommended if a desktop wrapper is required

Use Tauri 2 around the hosted/PWA frontend. Prefer a hosted URL or a thin local shell; do not embed a second backend/database unless an offline product is intentionally designed.

Advantages:

- small package compared with Chromium bundling;
- native updater and signing support;
- Rust permission/capability model;
- tray and notification integration.

Release requirements:

- Windows Authenticode signing;
- Apple Developer ID, hardened runtime and notarization;
- signed update manifest with staged rollout and rollback;
- deep-link allowlist;
- no arbitrary shell or filesystem capability;
- AGPL source link and exact release tag in About.

### Electron — fallback only

Choose Electron only when a Chromium-specific feature or existing Electron team outweighs package size and update surface. Enable context isolation, disable Node integration in renderer pages, use a strict CSP, expose a tiny preload API, sign updates, and pin Electron security releases.

## Android APK (implemented)

The Android project is in [`mobile/android`](../mobile/android). It is a small first-party WebView shell rather than a Capacitor remote-URL build.

Why this approach was selected:

- Whatomate's frontend expects same-origin `/api` and `/ws` routes and credentialed HttpOnly cookies.
- A bundled static frontend would need a separate, carefully configured API origin and would change cookie and WebSocket behavior.
- Capacitor documents its remote `server.url` option as intended for live reload, not production.
- Loading the operator's complete HTTPS Whatomate deployment keeps API, WebSocket, CSRF, cookie, tenancy, and permission enforcement on the existing origin.
- The native surface stays small enough to audit and does not require an npm/native-plugin dependency tree.

### User flow

A trusted operator may configure a default server through `WHATOMATE_DEFAULT_SERVER_URL`. The public workflow leaves it blank by default, so the first screen asks for the business's HTTPS Whatomate address. A plain host name is safely upgraded to `https://`; explicit HTTP is still rejected. Before saving a user-entered address, the app checks `<address>/api/setup/status` for the expected JSON envelope. The saved address contains no credentials and can be changed from the back-button menu. People without an address can open the zero-dollar hosted deployment guide directly from this screen.

This runtime address flow makes the evaluation APK useful without committing a deployment URL. Vercel and Supabase were checked on 2026-12-20, but splitting the existing worker/WebSocket architecture across those products would be incomplete. The APK instead links to the zero-dollar, always-on Docker deployment guide; no fixed service URL or credential is embedded.

### Security boundary

- Android 8.0 (API 26) or newer is required.
- Cleartext traffic is disabled in both the manifest and network-security configuration.
- Only system certificate authorities are trusted; certificate errors are never bypassed.
- Main-frame navigation stays in the WebView only for the selected HTTPS origin. Other web, email, and telephone links open in an external app.
- Mixed content, third-party cookies, file/content URL access, popups, geolocation, camera, and microphone access are disabled.
- There is no JavaScript-to-native bridge.
- HttpOnly cookies remain in Android's WebView cookie store and are not copied into Java preferences or JavaScript storage.
- File selection remains user initiated. Same-origin downloads go to the app's external-files download directory and include that origin's cookie.
- Changing the server clears cookies and Web Storage to avoid carrying a session to another installation.
- The APK contains no Meta token, database credential, signing password, or other service secret.

A wrapper does not make WhatsApp Cloud API messaging offline. Do not promise offline send.

### GitHub Actions build

[`.github/workflows/android-apk.yml`](../.github/workflows/android-apk.yml) runs unit tests and release lint, builds debug and release variants, verifies the selected APK signature, generates a SHA-256 checksum, and uploads the APK plus verification files for 30 days.

The toolchain is pinned to:

- Java 21;
- Android compile/target SDK 37 and minimum SDK 26;
- Android Gradle Plugin 9.4.1;
- Gradle 9.9.4, with the distribution SHA-256 checked by the wrapper;
- immutable commit SHAs for GitHub Actions.

The committed wrapper bootstrap JAR and scripts come from Capacitor Android 9.2.0's Gradle 9.8.2 wrapper template; CI checks their exact SHA-256 before use. The wrapper then downloads the checksum-pinned Gradle 9.9.4 distribution from Gradle's official GitHub release.

Run **Android APK** from the Actions tab. `server_url` is optional and must be HTTPS. `version_name` uses semantic version form such as `1.2.3`.

Every artifact is explicitly qualified:

- without signing secrets: `evaluation-debug-signed` — installable for evaluation, debuggable, and **not a production final release**;
- with all signing secrets: `production-signed-release` — optimized and signed for production.

Each artifact also contains `SHA256SUMS.txt`, `SIGNATURE.txt`, and `BUILD-INFO.txt`. The build fails if only some signing values are supplied.

### Production signing

Never commit a keystore or password. Add these four repository Actions secrets:

- `WHATOMATE_ANDROID_KEYSTORE_BASE64` — base64 of the release keystore;
- `WHATOMATE_ANDROID_STORE_PASSWORD`;
- `WHATOMATE_ANDROID_KEY_ALIAS`;
- `WHATOMATE_ANDROID_KEY_PASSWORD`.

Keep an encrypted offline backup. Android updates must use the same key. Before calling an APK final, also test login, setup, API calls, live WebSocket messages, uploads/downloads, keyboard behavior, safe areas, back navigation, server changes, and expiry/re-login on real supported devices.

## Release artifact checklist

- [ ] frontend production build and Go binary from the same commit
- [ ] manifest/service worker version changed when shell behavior changes
- [ ] Linux amd64/arm64 container image and SBOM
- [ ] image signed and digest recorded
- [ ] source archive/tag available for the exact AGPL build
- [ ] third-party notices included
- [ ] migration and rollback instructions published
- [ ] backup restore tested
- [ ] PWA install/offline test matrix completed
- [ ] wrapper signing/notarization completed if wrappers are introduced
