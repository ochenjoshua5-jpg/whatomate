# Whatomate

Whatomate is a shared WhatsApp inbox for a small business. It helps a team:

- reply to customer chats;
- save customer details;
- send approved messages to many opted-in customers;
- turn on simple automatic replies;
- see delivery and read results.

It uses the **official Meta WhatsApp Cloud API**. It does not connect through a QR code or an unofficial WhatsApp Web library.

## Put it online for the Android app — $0/month

The repository's Northflank template creates the real Docker app, PostgreSQL, persistent Redis, HTTPS, generated secrets, health checks, backups, and durable media inside the always-on **Developer Sandbox — Free** allowance.

Start with the [zero-dollar hosted deployment guide](docs/HOSTED_DEPLOYMENT.md) and review `northflank-template.json` before applying it. Keep the exact small resource plans and one replica defined by the template. After verification passes, enter the bare `https://...code.run` origin in Android.

The connected Vercel and Supabase accounts are not changed: splitting Whatomate across request-only functions would break its workers and WebSockets. An optional paid Render upgrade remains documented separately.

## Try it with Docker

You need Docker Desktop (or Docker Engine with Compose).

```sh
git clone https://github.com/ochenjoshua5-jpg/whatomate.git
cd whatomate/docker
./install.sh http://localhost:8080
```

The installer generates unique database, login-token, encryption, and webhook secrets. It does not create a default password or overwrite an existing installation.

When the containers start, open <http://localhost:8080> and follow the setup screen:

1. create the business owner;
2. open **Finish setting up**;
3. connect an official WhatsApp number;
4. add your own phone as a customer;
5. send a test message;
6. activate a starter playbook.

For an internet-facing installation, pass its HTTPS origin instead:

```sh
./install.sh https://chat.example.com
```

Put a TLS reverse proxy in front of port 8080. The address must be an origin with no path. Read [Deployment](docs/DEPLOYMENT.md) before using real customer data.

### Daily navigation

The normal view has five destinations:

- **Chats** — messages that need a reply
- **Customers** — people and conversation context
- **Send messages** — a three-step bulk-send flow
- **Automations** — ready-made welcome, appointment, order, FAQ, and lead replies
- **Results** — simple delivery, read, customer, and automation totals

Select the Whatomate logo to return Home. Technical tools are under **Advanced tools** in the user menu. Advanced mode changes navigation only; server permissions still control access.

## Connect WhatsApp

Whatomate supports Meta Embedded Signup when a Meta app ID and configuration ID are supplied by the operator. An administrator can also open **Advanced tools → Advanced settings → WhatsApp accounts** for manual Cloud API configuration.

You will need a Meta business portfolio, WhatsApp Business Account, phone number, approved permissions, and a public HTTPS webhook. Meta—not Whatomate—approves templates and sets number quality and messaging limits.

Do not send marketing messages without permission. Keep proof that each recipient opted in and honor opt-outs. Current Meta pricing and policy must be verified in Meta’s official documentation before production rollout; do not rely on old rates in blog posts.

## Safety defaults

- No built-in `admin/admin` account
- One-time, transaction-locked owner setup
- Passwords must contain at least 12 characters
- HttpOnly cookie sessions and CSRF protection
- Login and API rate limits required in production
- A 32+ character secret-encryption key required in production
- AES-256-GCM storage for configured service secrets
- Tenant and permission checks remain on the server
- Official Cloud API only

Back up both the PostgreSQL volume and the generated `docker/config.toml`. Test a restore before relying on the service.

## Development

### Requirements

- Go (version in `go.mod` / CI)
- Node.js 22+
- PostgreSQL 17+
- Redis 7+

### Frontend

```sh
cd frontend
npm ci
npm run typecheck
npm run test:unit
npm run build
npm run dev -- --host 0.0.0.0
```

The Vite server proxies `/api` and `/ws` to `http://localhost:8080`.

### Server

Copy `config.example.toml` to `config.toml`, set local database/Redis values, then run:

```sh
go test ./...
go run ./cmd/whatomate server -migrate
```

The public API remains compatible with existing inbox, template, campaign, chatbot, analytics, role, tenancy, calling, and integration clients. New simple screens compose those APIs rather than replacing them.

## Android APK

A minimal HTTPS-only Android wrapper is available in [`mobile/android`](mobile/android). It loads a verified Whatomate deployment directly so cookies, `/api`, and `/ws` stay on the same origin. It has no JavaScript bridge and stores no service secrets.

The **Android APK** GitHub Actions workflow produces a clearly qualified downloadable artifact. Without operator-supplied release-signing secrets it is an installable evaluation debug build, not a production final release. See [App packaging](docs/APP_PACKAGING.md) for security, build, checksum, and signing details.

## Documentation

- [Android owner journey audit](docs/OWNER_JOURNEY_AUDIT.md)
- [Redesign audit](docs/REDESIGN_AUDIT.md)
- [Business audit](docs/BUSINESS_AUDIT.md)
- [Implementation plan](docs/REDESIGN_PLAN.md)
- [Reference repository review](docs/REFERENCE_REPOS.md)
- [License and commercial-use notes](docs/LICENSE_NOTES.md)
- [Packaging options](docs/APP_PACKAGING.md)
- [Zero-dollar hosted deployment](docs/HOSTED_DEPLOYMENT.md)
- [Paid Render upgrade](docs/RENDER_DEPLOYMENT.md)
- [Deployment guide](docs/DEPLOYMENT.md)
- Existing technical docs: [`docs/content`](docs/content)

## License

Whatomate is licensed under the [GNU Affero General Public License v3](LICENSE). Commercial use is allowed, but a hosted modified version carries source-availability and notice obligations. Preserve upstream attribution and review [License notes](docs/LICENSE_NOTES.md) with qualified counsel before selling a hosted or packaged product.
