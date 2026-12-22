# Production deployment guide

For a zero-dollar hosted pilot, start with [Run Whatomate online for $0/month](HOSTED_DEPLOYMENT.md) and `northflank-template.json`. For an explicitly approved paid managed upgrade, see [Render deployment](RENDER_DEPLOYMENT.md). Continue here for provider-neutral production controls and the self-managed Docker route.

## 1. Choose an address

Use a dedicated HTTPS origin such as `https://chat.example.com`. Whatomate’s `server.public_url` accepts an origin only; put any path prefix in `server.base_path`.

## 2. Generate configuration without editing secrets

From the repository:

```sh
cd docker
./install.sh https://chat.example.com
```

The installer creates mode-600 `.env` and `config.toml` files with random values, then builds and starts PostgreSQL, Redis and Whatomate. Existing files are never overwritten.

For an automated deployment, provide equivalent secrets through a secret manager. Do not commit generated files.

## 3. Put TLS in front

Route the public HTTPS origin to container port 8080 with Caddy, nginx, Traefik or a cloud load balancer. Forward the original `Host`, scheme and client IP. Set `rate_limit.trust_proxy = true` only when direct access to Whatomate is blocked and the proxy is trusted.

Allow WebSocket upgrades for `/ws`. Keep PostgreSQL and Redis private; the Compose ports bind to `127.0.0.1` only for local administration.

## 4. Create the owner

Open the app. If the database has no user, it redirects to the one-time owner setup screen. The setup endpoint:

- requires a valid email and 12+ character password;
- creates one business, admin role, owner membership, chatbot settings and dashboard defaults in a transaction;
- uses a PostgreSQL advisory lock to prevent two concurrent owners;
- closes permanently when any user exists;
- signs the owner in with HttpOnly cookies.

No default credentials exist. Legacy unattended bootstrap works only when both `default_admin.email` and a unique 12+ character password are explicitly configured before the first migration.

## 5. Connect Meta

For the best owner flow, configure a Meta app and Embedded Signup:

- Meta app ID
- Meta app secret
- Embedded Signup configuration ID
- public callback/webhook settings and required permissions

Store secrets in the generated config/secret manager. The app encrypts persisted account secrets with `app.encryption_key`.

Expose `https://chat.example.com/api/webhook` to Meta. Use the generated `whatsapp.webhook_verify_token`. Test connection, webhook subscription, incoming message, approved template send, delivery/read callback and media retrieval before inviting staff.

Current Meta pricing, template, service-window, opt-in and AI-provider terms must be verified from official Meta documentation before launch. Record the verification date. This repository’s research environment could not reach Meta’s official host, so no remembered rate is treated as current.

## 6. Back up and restore

Back up at least:

- PostgreSQL database (consistent dump or volume snapshot);
- `docker/config.toml` / secret-manager values;
- local `uploads` volume, or the S3 bucket and policy;
- release image digest and exact source tag.

Redis contains queues/cache/pub-sub and is not the primary business record, but losing it can drop queued jobs. Quiesce workers or account for in-flight sends during restore.

Quarterly restore drill:

1. restore into an isolated network;
2. start the same application image;
3. verify tenant/user/contact/message counts;
4. verify encrypted account credentials can be decrypted;
5. disable outbound messaging or use a test number;
6. test login, media and one queued job;
7. record recovery time and gaps.

## 7. Monitor

Watch:

- `/health` and `/ready`;
- HTTP 5xx/latency and auth-rate-limit events;
- PostgreSQL connections, storage and slow queries;
- Redis memory and queue depth;
- campaign failed count and stuck processing jobs;
- webhook signature failures;
- WhatsApp number quality/messaging limit;
- disk/S3 media growth and backup age.

Do not log tokens, message bodies, passwords or full customer phone numbers.

## 8. Upgrade

1. back up and test restore;
2. read release and migration notes;
3. pull/build the exact tagged image;
4. run one instance with `-migrate` while workers are controlled;
5. deploy API, then workers;
6. smoke-test setup status, login, Chats, Send messages and webhook callbacks;
7. retain the previous image and documented database rollback path.

The current schema mechanism is additive GORM migration. A versioned forward/rollback migration system remains a production-hardening item.

## Production gates

- [ ] HTTPS and explicit allowed origin
- [ ] durable 32+ character JWT and encryption secrets
- [ ] rate limiting enabled
- [ ] no default admin configured
- [ ] database/Redis not public
- [ ] Meta webhook signature validation tested
- [ ] backup and restore drill passed
- [ ] opt-in/opt-out operating procedure in place
- [ ] privacy, terms, acceptable-use and deletion process published
- [ ] exact AGPL source release linked in app/docs
- [ ] official Meta policy/pricing verification recorded
