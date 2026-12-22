# Run Whatomate online for $0/month

**Researched and verified:** 2026-12-20

The recommended zero-dollar deployment uses a **Northflank Developer Sandbox** and the repository's [`northflank-template.json`](../northflank-template.json). It keeps the real Whatomate architecture instead of replacing it with an incomplete static demo.

## What the free stack includes

- an always-on 512 MB Docker service for the web app, API, WebSockets, startup migrations, and embedded worker;
- a private PostgreSQL 17 addon with 4 GB of persistent storage and daily logical backups;
- a private 256 MB Redis 7 service with append-only persistence on its own disk;
- a separate persistent disk for message media and generated audio;
- a trusted public `https://*.code.run` address with managed TLS;
- generated 384-bit JWT, encryption, and webhook secrets that never enter Git;
- liveness, readiness, startup, and restart controls;
- automatic builds from the selected Git branch.

This preserves same-origin cookies/API behavior, Redis queues and pub/sub, background work, WebSockets, and local media.

## Why it remains free

Northflank's current [Sandbox plan](https://northflank.com/pricing) is $0 and includes **two services, two jobs, one addon, always-on workloads, and up to $20/month of Northflank Cloud resources**. The template uses exactly two services and one addon.

Estimated steady resource value from Northflank's public [compute-plan API](https://api.northflank.com/v1/plans) and pricing page:

| Resource | Template size | Approximate value |
|---|---:|---:|
| Whatomate service | 0.2 vCPU / 512 MB | $5.40/month |
| Redis service | 0.1 vCPU / 256 MB | $2.70/month |
| PostgreSQL addon | 0.2 vCPU / 512 MB | $5.40/month |
| 6 GB total persistent storage | PostgreSQL + media + Redis | $0.70/month |
| **Steady total** | | **about $14.20/month of the included $20 allowance** |

Builds and network use also count toward platform limits, so monitor the Sandbox usage page. Do not increase plans, replicas, or disks beyond the included allowance. Northflank describes Sandbox as development/hobby capacity rather than an SLA-backed production plan.

**Account verification:** Northflank's [billing documentation](https://northflank.com/docs/v1/application/billing/pricing-on-northflank) currently requires a payment method even on Sandbox. Select **Developer Sandbox**, confirm the dashboard still shows **$0**, and do not upgrade to Pay as you go. The Sandbox resource cap is what makes this path zero-dollar; the card is not used by Whatomate or committed anywhere.

## Deploy the complete stack

The repository is currently deployed from the tested PR branch. After this PR merges, change the template argument `GIT_BRANCH` from `arena/da4c7df0-whatomate` to `main` so future main-branch changes deploy automatically.

1. Create or sign in to a [Northflank account](https://app.northflank.com/signup).
2. Select the **Developer Sandbox — Free** account plan. Review the page carefully and confirm `$0` before continuing.
3. Connect the GitHub account that can read `ochenjoshua5-jpg/whatomate`.
4. Open **Templates → Create template → GitOps**.
5. Use these values:

   | Field | Value |
   |---|---|
   | Repository | `https://github.com/ochenjoshua5-jpg/whatomate` |
   | Branch | `arena/da4c7df0-whatomate` |
   | File | `/northflank-template.json` |

   Alternatively, paste the checked-in JSON into Northflank's template code editor.
6. Review the graph before running it. It must show one project, PostgreSQL, Redis, Whatomate, two volumes, and one restricted secret group.
7. Run the template once. The Docker build downloads the media tools and can take several minutes. Do not repeatedly rerun it: builds consume the included Sandbox allowance.
8. Wait until `database`, `cache`, and `whatomate` are healthy. Do not add replicas or raise resource plans.
9. Open the public URL on the `whatomate` service. It should resemble `https://whatomate--whatomate-....code.run`.

The first service attempt can restart while the template attaches its disk and generated secrets. The final deployment must settle at one healthy instance.

## Verify before calling it live

Run the repository verifier from any machine with Bash, curl, and Python 3:

```bash
./scripts/verify-hosted-deployment.sh https://YOUR-WHATOMATE.code.run
```

Or open GitHub **Actions → Verify Hosted Whatomate → Run workflow** and supply the same bare HTTPS origin.

The verifier checks:

1. trusted HTTPS and the embedded frontend;
2. `/health` liveness;
3. PostgreSQL and Redis through `/ready`;
4. the Android contract at `/api/setup/status`;
5. HTTP-to-HTTPS redirection;
6. browser security headers;
7. the WebSocket route.

Only after all checks pass should you call the service live.

## Create the first owner and connect Android

1. Open the verified HTTPS origin in a browser.
2. Create the first business and owner. There is no default account or password.
3. In Android, enter only the bare origin, for example `https://YOUR-WHATOMATE.code.run`, then select **Connect securely**.
4. To create an APK that opens this server automatically, run **Actions → Android APK**, set `server_url` to the verified origin, and download its artifact.

Without the four documented Android release-signing secrets, the APK is still explicitly an evaluation debug-signed build, not a production-final release.

## Connect the official WhatsApp Cloud API

1. In Whatomate, open **Finish setting up** and configure Meta Embedded Signup or the advanced account screen.
2. In Meta, use this callback:

   ```text
   https://YOUR-WHATOMATE.code.run/api/webhook
   ```

3. In Northflank, open **Secrets → whatomate-secrets** and securely copy `WHATOMATE_WHATSAPP__WEBHOOK_VERIFY_TOKEN` into Meta's verification-token field. Do not paste it into chat or Git.
4. Test an inbound message, a reply, an approved template, live WebSocket updates, and delivery/read status.

Use only Meta's official Cloud API. Meta messaging charges are separate from hosting and are not controlled by this free infrastructure.

## Free-plan operations

### Monitoring

- Northflank uses `/health` and `/ready` for startup, liveness, and readiness probes.
- Check logs for restarts, migration failures, queue errors, or memory pressure.
- Add free external monitoring for `/health` and `/ready` if desired, but do not use synthetic traffic to evade a provider's limits.
- Watch Sandbox resource usage. Keep the service plans, storage, and replica counts exactly as defined.

### Backups

- The PostgreSQL addon requests a daily compressed logical dump with seven-day retention.
- The template requests daily snapshots of both `whatomate-media` and `whatomate-cache-data`, also with seven-day retention. Confirm all three schedules after provisioning.
- Download periodic PostgreSQL and media backups to encrypted storage outside Northflank.
- A database backup does **not** include uploaded message media.
- Test restoration quarterly in an isolated project. Keep outbound WhatsApp sends disabled during restore tests.

### Restore procedure

1. Record the failed deployment's Git commit and stop writes. Keep the old project and volumes untouched.
2. In an isolated Northflank project, restore the selected PostgreSQL backup and each volume snapshot to new resources.
3. Attach the restored media volume at `/var/data` and Redis volume at `/data` to a service running the matching Git commit.
4. Reuse the original encryption key from the operator's password manager; never expose it in Git or logs. Use the normal non-admin database credential.
5. Keep WhatsApp outbound sending disabled while the startup migration runs. Verify `/ready`, owner login, representative chats, attachment reads, Redis queue state, and row counts.
6. Move the public hostname or update Android only after acceptance. Retain the failed resources until the recovery is signed off.

### Upgrades and rollback

1. Record the running Git commit and take database/media backups.
2. Let GitHub checks pass before updating the deployment branch.
3. Verify `/ready`, login, Chats, WebSockets, media, and one queued message.
4. Roll back the service to its previous successful build for application regressions.
5. Migrations move forward. If a migration is incompatible, restore the matching pre-upgrade database and media rather than assuming an old binary can use the new schema.

### Secret rotation

- Rotating the JWT secret signs out all users.
- Rotate the webhook verification token in Northflank and Meta together.
- Never replace the encryption key without an explicit decrypt/re-encrypt migration; stored integration credentials otherwise become unreadable.
- Keep the same Android signing key for every published update.

## Limits and upgrade path

This free topology is deliberately one app instance, one Redis instance, and one PostgreSQL replica. It has no SLA or high availability, and its small memory limits are suitable for evaluation and a small pilot—not heavy calling, large campaigns, or a business that cannot tolerate downtime.

Before exceeding the free allowance:

- move media to S3-compatible object storage before horizontal scaling;
- split the web process (`server -workers 0`) from dedicated workers;
- add PostgreSQL/Redis high availability and tested off-provider backups;
- configure production TURN/ICE and object storage for call recordings;
- move to a paid plan only after the operator explicitly approves a budget.

## Why not Vercel plus Supabase?

The connected Vercel Hobby account and Supabase Free organization were inspected. Vercel is excellent for request/response web functions and static sites, while Supabase provides PostgreSQL, storage, realtime, and edge functions. The existing Whatomate server also requires a continuously running Go process, Redis queues/pub/sub, embedded workers, and WebSocket upgrades. Moving only the frontend or database would break the same-origin and worker model. Rewriting the entire backend as unrelated serverless functions would be a new product, not a safe free deployment.

The Northflank Sandbox runs the existing tested Docker architecture intact. The unrelated Supabase project named `chapchap` is not modified, and no Vercel project is created.

## Paid alternative

If the free limits become operationally unsafe, the previously researched managed Render architecture remains documented in [Render deployment](RENDER_DEPLOYMENT.md). It is optional and must never be started without explicit cost approval.
