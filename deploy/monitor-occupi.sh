#!/bin/bash
# Periodic health monitor: runs the same checks as CD (health-check.sh), logs failures,
# optionally emails on state transitions. Intended for systemd timer (see occupi-health-monitor.*).
#
# Requires root (or equivalent) for systemctl checks inside health-check.sh, unless you adapt checks.
#
# Environment (optional; see deploy/.env.monitor.example):
#   BACKEND_BASE_URL, PUBLIC_BASE_URL — same as health-check.sh
#   MONITOR_RETRY_ATTEMPTS, MONITOR_RETRY_DELAY_SECONDS, MONITOR_TIMEOUT_SECONDS
#   OCCUPI_ALERT_EMAIL — if set, mail is sent on first failure after healthy; see OCCUPI_ALERT_ON_RECOVERY
#   OCCUPI_ALERT_ON_RECOVERY — true to email when checks pass again after a failure
#   OCCUPI_ALERT_REPEAT_EVERY_FAILURE — true to email on every failed run (noisy)
#   OCCUPI_MONITOR_STATE_DIR — defaults to /var/lib/occupi-health-monitor

set -u

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HEALTH_CHECK="${SCRIPT_DIR}/health-check.sh"

export HEALTH_CHECK_QUIET="${HEALTH_CHECK_QUIET:-true}"
export BACKEND_BASE_URL="${BACKEND_BASE_URL:-http://127.0.0.1:8080}"
export PUBLIC_BASE_URL="${PUBLIC_BASE_URL:-https://occupi.example.com}"
export RETRY_ATTEMPTS="${MONITOR_RETRY_ATTEMPTS:-${RETRY_ATTEMPTS:-6}}"
export RETRY_DELAY_SECONDS="${MONITOR_RETRY_DELAY_SECONDS:-${RETRY_DELAY_SECONDS:-5}}"
export TIMEOUT_SECONDS="${MONITOR_TIMEOUT_SECONDS:-${TIMEOUT_SECONDS:-10}}"

STATE_DIR="${OCCUPI_MONITOR_STATE_DIR:-/var/lib/occupi-health-monitor}"
LAST_STATUS_FILE="${STATE_DIR}/last_status"

is_enabled() {
    case "${1,,}" in
        1|true|yes|on) return 0 ;;
        *) return 1 ;;
    esac
}

send_mail() {
    local subject="$1"
    local body="$2"
    local recipient="${OCCUPI_ALERT_EMAIL:-}"

    if [[ -z "$recipient" ]]; then
        return 0
    fi

    if command -v mail >/dev/null 2>&1; then
        printf '%s\n' "$body" | mail -s "$subject" "$recipient"
        return 0
    fi
    if command -v sendmail >/dev/null 2>&1; then
        {
            printf 'To: %s\n' "$recipient"
            printf 'Subject: %s\n' "$subject"
            printf 'Content-Type: text/plain; charset=UTF-8\n'
            printf '\n'
            printf '%s\n' "$body"
        } | sendmail -t -i
        return 0
    fi
    logger -t occupi-health-monitor -p user.warning \
        "OCCUPI_ALERT_EMAIL is set but neither mail nor sendmail is available"
    return 1
}

truncate_for_log() {
    local text="$1"
    local max="${2:-4096}"
    local out
    out="$(printf "%.${max}s" "$text")"
    printf '%s' "$out"
    if [[ "${#text}" -gt "$max" ]]; then
        printf '%s' '...(truncated)'
    fi
}

if [[ ! -f "$HEALTH_CHECK" ]]; then
    echo "monitor-occupi.sh: missing health-check.sh next to this script (${HEALTH_CHECK})" >&2
    exit 2
fi

mkdir -p "$STATE_DIR"
OUT="$(mktemp)"
trap 'rm -f "$OUT"' EXIT

set +e
bash "$HEALTH_CHECK" >"$OUT" 2>&1
RC=$?
set -e

BODY="$(cat "$OUT")"
PREV="$(cat "$LAST_STATUS_FILE" 2>/dev/null || echo unknown)"

log_line="$(truncate_for_log "$(printf '%s' "$BODY" | tr '\n' ' ')")"
if [[ "$RC" -eq 0 ]]; then
    printf '%s\n' "$BODY"
    if [[ "$PREV" == "fail" ]] && is_enabled "${OCCUPI_ALERT_ON_RECOVERY:-false}"; then
        send_mail "[Occupi] health monitor: recovered" \
            "All health checks passed again at $(date -Iseconds 2>/dev/null || date).

Last failing output (for reference):
${BODY}"
    fi
    printf '%s\n' ok >"$LAST_STATUS_FILE"
    logger -t occupi-health-monitor -p user.info "check OK"
    exit 0
fi

printf '%s\n' "$BODY"
logger -t occupi-health-monitor -p user.err "$(truncate_for_log "$log_line" 8192)"

printf '%s\n' fail >"$LAST_STATUS_FILE"

if [[ "$PREV" != "fail" ]]; then
    send_mail "[Occupi] health monitor: UNHEALTHY" \
        "One or more checks failed at $(date -Iseconds 2>/dev/null || date).

Configure mail(1) or sendmail on the host, or set OCCUPI_ALERT_EMAIL in /opt/occupi/.env.monitor

Output:
${BODY}"
elif is_enabled "${OCCUPI_ALERT_REPEAT_EVERY_FAILURE:-false}"; then
    send_mail "[Occupi] health monitor: still UNHEALTHY" \
        "Checks still failing at $(date -Iseconds 2>/dev/null || date).

Output:
${BODY}"
fi

exit "$RC"
