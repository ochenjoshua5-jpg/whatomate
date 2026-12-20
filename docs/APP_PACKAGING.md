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

## Mobile options (documented, not shipped)

### Capacitor — recommended wrapper

Capacitor can wrap the production web app for Android/iOS notifications, share sheets and app-store distribution. The server remains the source of truth.

Requirements:

- use Universal Links/App Links, not broad custom URL handlers;
- keep tokens in HttpOnly cookies; do not copy them into local storage;
- configure platform network-security policies for HTTPS only;
- ask for notification/media permissions only at point of use;
- publish privacy labels and data-deletion instructions;
- test keyboard, safe areas, camera/file pickers and background notification behavior;
- sign release builds and use staged store rollout.

A wrapper does not make WhatsApp Cloud API messaging offline. Do not promise offline send.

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
