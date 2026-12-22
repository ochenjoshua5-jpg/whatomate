#!/usr/bin/env bash
set -Eeuo pipefail

usage() {
  cat >&2 <<'EOF'
Usage: scripts/verify-hosted-deployment.sh https://your-service.code.run

Checks the trusted HTTPS origin, liveness, database/Redis readiness, first-run API,
frontend, security headers, and WebSocket route. The script sends no credentials.
EOF
  exit 2
}

[[ $# -eq 1 ]] || usage
origin="${1%/}"

if [[ ! "$origin" =~ ^https://[A-Za-z0-9.-]+(:[0-9]+)?$ ]]; then
  echo "ERROR: provide a bare trusted HTTPS origin with no path, query, fragment, or credentials." >&2
  exit 2
fi

workdir="$(mktemp -d)"
trap 'rm -rf "$workdir"' EXIT

curl_json() {
  local path="$1" output="$2"
  curl --fail --silent --show-error \
    --connect-timeout 15 --max-time 45 \
    --retry 6 --retry-delay 10 --retry-all-errors \
    --header 'Accept: application/json' \
    "$origin$path" > "$output"
}

assert_json() {
  local file="$1" expression="$2" description="$3"
  python3 - "$file" "$expression" "$description" <<'PY'
import json, sys
path, expression, description = sys.argv[1:]
with open(path, encoding="utf-8") as handle:
    data = json.load(handle)
allowed = {
    "health": data.get("status") == "success" and data.get("data", {}).get("status") == "ok",
    "ready": data.get("status") == "success" and data.get("data", {}).get("status") == "ready",
    "setup": data.get("status") == "success" and isinstance(data.get("data", {}).get("setup_required"), bool),
}
if not allowed.get(expression, False):
    raise SystemExit(f"ERROR: {description}: unexpected response shape")
PY
}

echo "1/7 TLS and frontend"
curl --fail --silent --show-error --connect-timeout 15 --max-time 45 \
  --retry 6 --retry-delay 10 --retry-all-errors \
  --dump-header "$workdir/frontend.headers" --output "$workdir/frontend.html" "$origin/"
grep -Eqi '<!doctype html|<html' "$workdir/frontend.html" || {
  echo "ERROR: root did not return the embedded frontend" >&2
  exit 1
}

echo "2/7 liveness"
curl_json /health "$workdir/health.json"
assert_json "$workdir/health.json" health "liveness check"

echo "3/7 PostgreSQL and Redis readiness"
curl_json /ready "$workdir/ready.json"
assert_json "$workdir/ready.json" ready "readiness check"

echo "4/7 Android first-run contract"
curl_json /api/setup/status "$workdir/setup.json"
assert_json "$workdir/setup.json" setup "setup status"

echo "5/7 HTTPS redirect and certificate enforcement"
http_url="http://${origin#https://}"
redirect_headers="$workdir/redirect.headers"
curl --silent --show-error --output /dev/null --dump-header "$redirect_headers" \
  --connect-timeout 15 --max-time 45 "$http_url/"
redirect_target="$(awk 'BEGIN{IGNORECASE=1} /^location:/{gsub("\r", "", $2); print $2; exit}' "$redirect_headers")"
[[ "$redirect_target" == "$origin"* ]] || {
  echo "ERROR: HTTP did not directly redirect to the configured HTTPS origin" >&2
  exit 1
}

echo "6/7 browser security headers"
for header in x-content-type-options x-frame-options referrer-policy permissions-policy; do
  grep -Eqi "^${header}:" "$workdir/frontend.headers" || {
    echo "ERROR: missing $header response header" >&2
    exit 1
  }
done

echo "7/7 WebSocket route"
# An unauthenticated upgrade may be rejected, but it must reach the app rather
# than return a provider-level 404/502. curl 8+ performs the HTTP/1.1 upgrade.
ws_status="$(curl --silent --show-error --output "$workdir/ws.body" --write-out '%{http_code}' \
  --http1.1 --connect-timeout 15 --max-time 20 \
  --header 'Connection: Upgrade' --header 'Upgrade: websocket' \
  --header "Origin: $origin" \
  --header 'Sec-WebSocket-Version: 13' --header 'Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==' \
  "$origin/ws" || true)"
case "$ws_status" in
  101|401|403) ;;
  *) echo "ERROR: WebSocket route returned HTTP $ws_status" >&2; exit 1 ;;
esac

printf '\nPASS: %s is ready for owner setup and Android verification.\n' "$origin"
