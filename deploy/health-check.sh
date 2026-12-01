#!/bin/bash
# Manual health check for Occupi deployment
#
# Usage:
#   ./health-check.sh
#   ./health-check.sh http://127.0.0.1:8080
#   ./health-check.sh http://127.0.0.1:8080 http://localhost

set -u

BACKEND_BASE_URL="${1:-${BACKEND_BASE_URL:-http://127.0.0.1:8080}}"
PUBLIC_BASE_URL="${2:-${PUBLIC_BASE_URL:-}}"
SERVICE_NAME="${SERVICE_NAME:-occupi}"
TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-10}"
RETRY_ATTEMPTS="${RETRY_ATTEMPTS:-12}"
RETRY_DELAY_SECONDS="${RETRY_DELAY_SECONDS:-5}"
LIVENESS_PATH="${LIVENESS_PATH:-/api/health}"
READINESS_PATH="${READINESS_PATH:-/api/health/ready}"
CHECK_NGINX_SERVICE="${CHECK_NGINX_SERVICE:-false}"
NGINX_SERVICE_NAME="${NGINX_SERVICE_NAME:-nginx}"
CHECK_RUNNER_SERVICE="${CHECK_RUNNER_SERVICE:-false}"
RUNNER_SERVICE_NAME="${RUNNER_SERVICE_NAME:-github-actions-runner}"
CHECK_FRONTEND_ENTRYPOINT="${CHECK_FRONTEND_ENTRYPOINT:-true}"
FRONTEND_ENTRYPOINT_PATH="${FRONTEND_ENTRYPOINT_PATH:-/}"
# Set HEALTH_CHECK_QUIET=true to omit banners and successful lines (for periodic monitors / journal noise).
HEALTH_CHECK_QUIET="${HEALTH_CHECK_QUIET:-false}"
FAILURES=0
LAST_HTTP_CODE="000"
LAST_HTTP_BODY=""
LAST_VALIDATION_ERROR=""

print_ok() {
    if is_enabled "$HEALTH_CHECK_QUIET"; then
        return 0
    fi
    echo "[OK]   $1"
}

print_fail() {
    echo "[FAIL] $1"
    FAILURES=$((FAILURES + 1))
}

print_skip() {
    if is_enabled "$HEALTH_CHECK_QUIET"; then
        return 0
    fi
    echo "[SKIP] $1"
}

is_enabled() {
    case "${1,,}" in
        1|true|yes|on) return 0 ;;
        *) return 1 ;;
    esac
}

check_service() {
    local service_name="$1"
    local description="$2"

    if systemctl is-active --quiet "$service_name"; then
        print_ok "$description ('$service_name') is active"
    else
        print_fail "$description ('$service_name') is NOT active"
    fi
}

check_optional_service() {
    local enabled="$1"
    local service_name="$2"
    local description="$3"

    # Infra service names can vary per host, so they stay opt-in.
    if is_enabled "$enabled"; then
        check_service "$service_name" "$description"
    else
        print_skip "$description check disabled"
    fi
}

fetch_url() {
    local url="$1"
    local response

    LAST_VALIDATION_ERROR=""
    response=$(curl -sS --max-time "$TIMEOUT_SECONDS" -w $'\n%{http_code}' "$url" 2>/dev/null || true)

    if [[ "$response" == *$'\n'* ]]; then
        LAST_HTTP_CODE="${response##*$'\n'}"
        LAST_HTTP_BODY="${response%$'\n'*}"
    else
        LAST_HTTP_CODE="000"
        LAST_HTTP_BODY=""
    fi
}

check_http_status() {
    local base_url="$1"
    local path="$2"
    local description="$3"
    local expected_code="${4:-200}"
    local url="${base_url}${path}"
    local attempt=1
    local code="000"

    while [[ "$attempt" -le "$RETRY_ATTEMPTS" ]]; do
        fetch_url "$url"
        code="$LAST_HTTP_CODE"
        if [[ "$code" == "$expected_code" ]]; then
            break
        fi

        if [[ "$attempt" -lt "$RETRY_ATTEMPTS" ]]; then
            sleep "$RETRY_DELAY_SECONDS"
        fi
        attempt=$((attempt + 1))
    done

    if [[ "$code" == "$expected_code" ]]; then
        print_ok "$description -> $url returned HTTP $code"
    else
        print_fail "$description -> $url returned HTTP $code (expected $expected_code)"
    fi
}

validate_readiness_json() {
    local body="$1"
    local missing=()

    if ! grep -Eq '"status"[[:space:]]*:[[:space:]]*"UP"' <<<"$body"; then
        missing+=('status=UP')
    fi
    if ! grep -Eq '"checkedAt"[[:space:]]*:' <<<"$body"; then
        missing+=('checkedAt')
    fi
    if ! grep -Eq '"checks"[[:space:]]*:' <<<"$body"; then
        missing+=('checks')
    fi

    local check_name
    for check_name in buildingStorage reservationApi sensorApi updateLoop database; do
        if ! grep -Eq "\"${check_name}\"[[:space:]]*:" <<<"$body"; then
            missing+=("$check_name")
        fi
    done

    if [[ "${#missing[@]}" -eq 0 ]]; then
        LAST_VALIDATION_ERROR=""
        return 0
    fi

    LAST_VALIDATION_ERROR="JSON validation failed (${missing[*]})"
    return 1
}

check_readiness_endpoint() {
    local base_url="$1"
    local description="$2"
    local url="${base_url}${READINESS_PATH}"
    local attempt=1
    local success=0

    while [[ "$attempt" -le "$RETRY_ATTEMPTS" ]]; do
        fetch_url "$url"
        if [[ "$LAST_HTTP_CODE" == "200" ]] && validate_readiness_json "$LAST_HTTP_BODY"; then
            success=1
            break
        fi

        if [[ "$attempt" -lt "$RETRY_ATTEMPTS" ]]; then
            sleep "$RETRY_DELAY_SECONDS"
        fi
        attempt=$((attempt + 1))
    done

    if [[ "$success" -eq 1 ]]; then
        print_ok "$description -> $url returned valid readiness JSON"
    else
        local summary="$description -> $url failed"
        summary="${summary} (HTTP ${LAST_HTTP_CODE}"
        if [[ -n "$LAST_VALIDATION_ERROR" ]]; then
            summary="${summary}, ${LAST_VALIDATION_ERROR}"
        fi
        summary="${summary})"
        print_fail "$summary"
        print_readiness_failures "$LAST_HTTP_BODY"
    fi
}

print_readiness_failures() {
    local body="$1"

    if [[ -z "$body" ]]; then
        return 0
    fi

    if ! command -v python3 >/dev/null 2>&1; then
        return 0
    fi

    local details
    details="$(READINESS_BODY="$body" python3 - <<'PY'
import json
import os

body = os.environ.get("READINESS_BODY", "")
try:
    report = json.loads(body)
except json.JSONDecodeError:
    print("Readiness response was not valid JSON.")
    raise SystemExit(0)

print(f"Overall readiness status: {report.get('status', 'unknown')}")
checks = report.get("checks") or {}
if not checks:
    print("No per-check details were returned.")
    raise SystemExit(0)

for name, check in checks.items():
    status = (check or {}).get("status", "unknown")
    message = (check or {}).get("message", "")
    print(f"  - {name}: {status} — {message}")
PY
)"

    if [[ -n "$details" ]]; then
        echo "$details"
    fi
}

if ! is_enabled "$HEALTH_CHECK_QUIET"; then
    echo "=== Occupi Health Check ==="
    echo "Backend URL: $BACKEND_BASE_URL"
    if [[ -n "$PUBLIC_BASE_URL" ]]; then
        echo "Public URL:  $PUBLIC_BASE_URL"
    fi
    echo "Liveness path:  $LIVENESS_PATH"
    echo "Readiness path: $READINESS_PATH"
    echo ""
fi

check_service "$SERVICE_NAME" "Occupi app service"
if is_enabled "$CHECK_FRONTEND_ENTRYPOINT"; then
    check_http_status "$BACKEND_BASE_URL" "$FRONTEND_ENTRYPOINT_PATH" "Backend frontend entrypoint"
fi
check_http_status "$BACKEND_BASE_URL" "$LIVENESS_PATH" "Backend liveness endpoint"
check_readiness_endpoint "$BACKEND_BASE_URL" "Backend readiness endpoint"
if [[ -n "$PUBLIC_BASE_URL" ]]; then
    if is_enabled "$CHECK_FRONTEND_ENTRYPOINT"; then
        check_http_status "$PUBLIC_BASE_URL" "$FRONTEND_ENTRYPOINT_PATH" "Public frontend entrypoint"
    fi
    check_http_status "$PUBLIC_BASE_URL" "$LIVENESS_PATH" "Public liveness endpoint"
    check_readiness_endpoint "$PUBLIC_BASE_URL" "Public readiness endpoint"
fi
check_optional_service "$CHECK_NGINX_SERVICE" "$NGINX_SERVICE_NAME" "nginx service"
check_optional_service "$CHECK_RUNNER_SERVICE" "$RUNNER_SERVICE_NAME" "GitHub Actions Runner service"

if ! is_enabled "$HEALTH_CHECK_QUIET"; then
    echo ""
fi
if [[ "$FAILURES" -eq 0 ]]; then
    echo "Result: HEALTHY (all checks passed)"
    exit 0
else
    echo "Result: UNHEALTHY ($FAILURES check(s) failed)"
    echo "Hint: sudo journalctl -u $SERVICE_NAME -n 100 --no-pager"
    exit 1
fi
