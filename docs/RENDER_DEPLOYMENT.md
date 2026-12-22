# Paid Render deployment

**Verified:** 2026-12-20

This is the optional paid, managed upgrade path. For the current zero-dollar goal, use [Run Whatomate online for $0/month](HOSTED_DEPLOYMENT.md) instead. Never apply this Blueprint without explicit recurring-cost approval.

The Android app needs one public HTTPS Whatomate address. It does not and should not contain the database, worker, or WhatsApp webhook server.

## Render Blueprint

When paid reliability is explicitly approved, the managed [`render.yaml`](../render.yaml) Blueprint provides the simpler upgrade path.

It creates:

- one Docker web service running the API, embedded worker, and embedded frontend;
- one managed PostgreSQL database for business records;
- one private Redis-compatible Key Value service for queues, rate limits, cache, and live updates;
- one persistent disk for uploaded media and generated audio;
- a public `https://*.onrender.com` address, managed TLS, and a `/ready` health check;
- generated JWT, encryption, and webhook verification secrets that are not committed to Git.

This shape matches Whatomate's existing long-running process, WebSocket, queue-worker, PostgreSQL, Redis, local-media, and same-origin cookie design. It avoids splitting the app into a serverless frontend and incompatible short-lived functions.

### Expected starter cost

The Blueprint selects Render's smallest paid production resources: 512 MB web compute, 256 MB PostgreSQL, 256 MB Key Value, a 1 GB database disk, and a 1 GB media disk. Render's published prices checked on 2026-12-20 add up to approximately **US$23.55/month** on a Hobby workspace: $7 web compute + $6 database compute + $0.30 database storage + $10 Key Value + $0.25 media disk. This excludes tax, bandwidth above the included allowance, Meta/WhatsApp charges, custom backup storage, and optional monitoring. Prices can change; the Render approval screen is authoritative.

The Blueprint structure was checked against Render's current [Blueprint reference](https://render.com/docs/blueprint-spec) and official GitHub examples on 2026-12-20, including [Sim on Render](https://github.com/render-examples/sim-on-render), [Flowise](https://github.com/render-examples/flowise-render-template), and [Mattermost](https://github.com/render-examples/mattermost).

## Deploy in one guided flow

1. Make sure this change is present on the Git branch you choose.
2. Open [Deploy Whatomate on Render](https://render.com/deploy?repo=https://github.com/ochenjoshua5-jpg/whatomate).
3. Sign in to Render and connect the GitHub repository if asked.
4. Review the web service, PostgreSQL database, Key Value service, persistent disk, region, and current price. Nothing should be approved without reviewing the charge.
5. Apply the Blueprint. The first Docker build can take several minutes.
6. Wait until the `whatomate` service is **Live** and its `/ready` health check is green.
7. Open the service's `https://...onrender.com` address. Create the first owner; there is no default password.
8. On Android, enter that exact HTTPS address and select **Connect securely**.

You can check the server before using the APK:

```text
https://YOUR-SERVICE.onrender.com/ready
https://YOUR-SERVICE.onrender.com/api/setup/status
```

Both must return a successful JSON response. Do not put `/ready`, `/api`, a trailing page path, or credentials into the Android address field.

## Build an APK that opens the server automatically

After the hosted address works:

1. Open GitHub **Actions → Android APK → Run workflow**.
2. Put the exact origin, such as `https://YOUR-SERVICE.onrender.com`, in `server_url`.
3. Keep a semantic version such as `0.2.0`.
4. Download the resulting artifact.

Without the documented release-signing secrets, the result remains an explicitly named evaluation debug APK. Production signing is a separate release gate.

## Connect the official WhatsApp Cloud API

After owner setup:

1. Open **Finish setting up** in Whatomate.
2. Configure Meta Embedded Signup or the advanced WhatsApp account screen.
3. In Meta, use this webhook callback:

```text
https://YOUR-SERVICE.onrender.com/api/webhook
```

4. Copy the generated `WHATOMATE_WHATSAPP__WEBHOOK_VERIFY_TOKEN` from the Render service environment into Meta's webhook verification field. Do not post that value in chat or commit it.
5. Test an incoming message, a reply, an approved template, and delivery/read updates before inviting staff.

Use only the official WhatsApp Cloud API. Current Meta policy and pricing still need verification from Meta's official documentation before production use.

## Custom domain

The generated Render address is enough for the APK. A custom domain can be added later.

After the custom domain has valid TLS, replace the `fromService` values for both keys in `render.yaml` with `value: https://chat.your-domain.example`, commit the change, and redeploy:

- `WHATOMATE_SERVER__PUBLIC_URL`
- `WHATOMATE_SERVER__ALLOWED_ORIGINS`

Changing the Blueprint keeps the values from reverting on its next sync. Then use the same custom origin in the Android app. Do not include a path or trailing page name.

## Day-2 operations

### Monitoring and alerts

Render restarts the process when it exits and uses `/ready` to gate deployment health. Add external HTTPS monitoring for both endpoints:

| Check | Healthy result | Suggested interval |
|---|---|---|
| `/health` | HTTP 200 and `status: ok` | 1 minute |
| `/ready` | HTTP 200 and `status: ready` | 1 minute |
| `/api/setup/status` | HTTP 200 and a Boolean `setup_required` | after deploy |
| WhatsApp test conversation | incoming, live update, reply, delivery status | daily or after deploy |

Send alerts somewhere independent of Whatomate. In Render, alert on failed deploys, sustained CPU or memory pressure, database storage, Key Value memory, and repeated restarts. Application logs go to standard output and are visible in Render. Never log or paste access tokens, database URLs, or environment values.

### Backups and restore drills

PostgreSQL and the media disk are separate backup domains. A useful database backup without its media copy can leave message attachments unavailable.

1. Use PostgreSQL point-in-time recovery for recent incidents. Render currently retains three days on a Hobby workspace and seven days on Pro or higher. Also create and download logical exports for longer, off-provider retention.
2. Render currently snapshots the encrypted media disk every 24 hours and retains snapshots for seven days. Copy `/var/data` to encrypted external storage on the business's recovery schedule as well. Treat it as customer data.
3. Record the source commit and encryption-key version alongside each backup; store the actual encryption key in a password manager, not inside the backup archive.
4. At least quarterly, restore into isolated resources, keep outbound WhatsApp sends disabled, and verify login, messages, attachment reads, and row counts.
5. Document recovery point objective (how much data can be lost) and recovery time objective (how long restoration may take) for the business.

For recovery, stop writes, restore PostgreSQL to a new managed database, restore media to a new disk, attach both to a test service with the original encryption key, run the application migrations, test `/ready` and representative records, and only then move the public hostname. Keep the old resources untouched until acceptance.

### Upgrades and rollback

The Blueprint deploys a Git change only after GitHub checks pass. Startup runs idempotent migrations before accepting traffic.

1. Before an upgrade, confirm fresh database and media backups and record the currently running Git commit.
2. Let CI complete, deploy, and check `/ready`, sign-in, Chats, the WebSocket live update, media, and one queued message.
3. For application-only regressions, use Render's rollback/redeploy for the previous successful commit.
4. Database migrations are forward-moving. If a new migration changes data incompatibly, restore the pre-upgrade database and matching media into new resources rather than assuming an old binary can read the new schema.
5. Keep the same Android release-signing key for every mobile update.

### Secret rotation

- Rotating `WHATOMATE_JWT__SECRET` signs out existing sessions. Do it during a maintenance window.
- Rotate the webhook verification token in Whatomate and Meta together, then re-verify the webhook.
- Rotate Meta/API credentials from the Whatomate settings and revoke the old token after a send/receive test.
- **Do not directly replace `WHATOMATE_APP__ENCRYPTION_KEY`.** It protects stored credentials. Build and test an explicit decrypt/re-encrypt procedure first or existing integrations will become unreadable.
- Do not change the Android signing key after publishing the app.

### Scaling limits

The starter architecture intentionally runs one web instance with one embedded worker and a local persistent disk. This is operationally simple and preserves attachment consistency, but it cannot safely scale horizontally because a Render disk attaches to one instance. It can also have a short interruption while a disk-backed service redeploys.

Scale vertically first. For multiple app/worker instances, migrate media to S3-compatible object storage, run migrations as a single pre-deploy job, split `server -workers 0` from one or more `worker` services, and load-test WebSocket fan-out and queue processing. Phone calling additionally needs production TURN/ICE configuration; local disk is not a substitute for S3 call recordings.

## Why not the currently connected Vercel/Supabase projects?

Vercel is useful for web frontends and request-based functions, and Supabase can provide PostgreSQL. Whatomate also needs a continuously running worker, Redis-backed queues/pub-sub, long-lived WebSockets, durable media, and one same-origin server. The managed Render Blueprint provides all of those pieces together with less custom glue. No unrelated Vercel project or Supabase database is modified by this deployment.

## Alternative: your own server

If you already own a VPS and domain, the Docker Compose route in [Deployment](DEPLOYMENT.md) offers more control and can be cheaper at scale, but you are responsible for TLS, patches, monitoring, database and media backups, restore tests, and uptime.
