#!/bin/sh
set -eu

cd "$(dirname "$0")"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker is required. Install Docker Desktop, then run this installer again." >&2
  exit 1
fi
if ! docker compose version >/dev/null 2>&1; then
  echo "Docker Compose is required. Update Docker Desktop, then try again." >&2
  exit 1
fi

PUBLIC_URL=${1:-http://localhost:8080}
case "$PUBLIC_URL" in
  http://*|https://*) ;;
  *) echo "Use a full address such as https://chat.example.com" >&2; exit 1 ;;
esac
# The server accepts an origin only: no path, query, fragment, quotes, or spaces.
case "$PUBLIC_URL" in
  *\?*|*\#*|*\"*|*\'*|*' '*) echo "The address must contain only scheme and host (no path or query)." >&2; exit 1 ;;
esac
REST=${PUBLIC_URL#*://}
case "$REST" in */*) echo "The address must not contain a path." >&2; exit 1 ;; esac

random_hex() {
  od -An -N32 -tx1 /dev/urandom | tr -d ' \n'
}

if [ -f .env ] || [ -f config.toml ]; then
  echo "Existing .env or config.toml found. Nothing was overwritten."
  echo "Run: docker compose up -d --build"
  exit 0
fi

DB_PASSWORD=$(random_hex)
JWT_SECRET=$(random_hex)
ENCRYPTION_KEY=$(random_hex)
VERIFY_TOKEN=$(random_hex)

cat > .env <<EOF
TZ=UTC
POSTGRES_USER=whatomate
POSTGRES_PASSWORD=$DB_PASSWORD
POSTGRES_DB=whatomate
EOF
chmod 600 .env

ENVIRONMENT=development
COOKIE_SECURE=false
case "$PUBLIC_URL" in
  https://*) ENVIRONMENT=production; COOKIE_SECURE=true ;;
esac

cat > config.toml <<EOF
[app]
name = "Whatomate"
environment = "$ENVIRONMENT"
debug = false
encryption_key = "$ENCRYPTION_KEY"

[server]
host = "0.0.0.0"
port = 8080
read_timeout = 30
write_timeout = 30
public_url = "$PUBLIC_URL"
allowed_origins = "$PUBLIC_URL"

[database]
host = "db"
port = 5432
user = "whatomate"
password = "$DB_PASSWORD"
name = "whatomate"
ssl_mode = "disable"
max_open_conns = 25
max_idle_conns = 5
conn_max_lifetime = 300

[redis]
host = "redis"
port = 6379
db = 0
tls = false

[jwt]
secret = "$JWT_SECRET"
access_expiry_mins = 15
refresh_expiry_days = 1

[storage]
type = "local"
local_path = "./uploads"

[whatsapp]
webhook_verify_token = "$VERIFY_TOKEN"
api_version = "v24.0"
base_url = "https://graph.facebook.com"

[cookie]
secure = $COOKIE_SECURE

[rate_limit]
enabled = true
login_max_attempts = 10
register_max_attempts = 5
refresh_max_attempts = 30
sso_max_attempts = 10
window_seconds = 60
trust_proxy = false
api_max_requests = 200
api_window_seconds = 60
EOF
chmod 600 config.toml

mkdir -p uploads

echo "Starting Whatomate. The first build can take several minutes..."
docker compose up -d --build

echo
echo "Whatomate is starting at: $PUBLIC_URL"
echo "Open that address and create the owner account. No default password was created."
echo "Keep the docker directory backed up; its generated files contain installation secrets."
