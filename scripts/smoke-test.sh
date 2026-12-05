#!/usr/bin/env bash
set -Eeuo pipefail
JAR_INPUT="${1:-target/dat-ve-phim-1.0.0.jar}"
PORT="${SMOKE_PORT:-18080}"
STARTUP_TIMEOUT="${SMOKE_STARTUP_TIMEOUT:-60}"
PROFILES="${SMOKE_PROFILES:-dev}"
TMP_DIR="$(mktemp -d)"
LOG_FILE="$TMP_DIR/application.log"
BODY_FILE="$TMP_DIR/response.json"
BASE_URL="http://127.0.0.1:$PORT"
APP_PID=""
APP_READY=0
fail() { printf '[FAIL] %s\n' "$1" >&2; exit 1; }
command -v java >/dev/null 2>&1 || fail 'Khong tim thay Java trong PATH.'
command -v curl >/dev/null 2>&1 || fail 'Khong tim thay curl trong PATH.'
command -v python3 >/dev/null 2>&1 || fail 'Can Python 3 de xac nhan JSON.'
[[ -f "$JAR_INPUT" ]] || fail "Khong tim thay JAR: $JAR_INPUT"
[[ "$PORT" =~ ^[0-9]+$ ]] && (( PORT >= 1 && PORT <= 65535 )) || fail 'SMOKE_PORT phai nam trong khoang 1-65535.'
[[ "$STARTUP_TIMEOUT" =~ ^[0-9]+$ ]] && (( STARTUP_TIMEOUT > 0 )) || fail 'SMOKE_STARTUP_TIMEOUT phai la so giay duong.'
JAR_PATH="$(cd "$(dirname "$JAR_INPUT")" && pwd)/$(basename "$JAR_INPUT")"
cleanup() {
    local result=$?
    local stopped=0
    trap - EXIT INT TERM
    if [[ -n "$APP_PID" ]]; then
        if kill -0 "$APP_PID" 2>/dev/null; then
            kill -TERM "$APP_PID" 2>/dev/null || true
            for _ in {1..35}; do
                if ! kill -0 "$APP_PID" 2>/dev/null; then stopped=1; break; fi
                sleep 1
            done
        fi
        wait "$APP_PID" 2>/dev/null || true
        if (( APP_READY )); then
            if (( stopped )); then printf '[PASS] Dung tien trinh Java\n'
            else printf '[FAIL] Khong dung duoc tien trinh Java mot cach graceful\n' >&2; result=1; fi
        fi
    fi
    if (( result == 0 )); then printf '\nSMOKE TEST PASSED\n'
    else
        if [[ -s "$LOG_FILE" ]]; then printf '\n--- 40 dong log cuoi (khong chia se log neu co thong tin nhay cam) ---\n' >&2; tail -n 40 "$LOG_FILE" >&2; fi
        printf '\nSMOKE TEST FAILED\n' >&2
    fi
    rm -rf "$TMP_DIR"
    exit "$result"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
printf 'JAR: %s\nPort: %s\nProfile: %s\n' "$JAR_PATH" "$PORT" "$PROFILES"
printf '[INFO] Dang khoi dong ung dung...\n'
java -jar "$JAR_PATH" "--spring.profiles.active=$PROFILES" "--server.port=$PORT" --server.address=127.0.0.1 >"$LOG_FILE" 2>&1 &
APP_PID=$!
deadline=$((SECONDS + STARTUP_TIMEOUT))
while (( SECONDS < deadline )); do
    kill -0 "$APP_PID" 2>/dev/null || fail 'Tien trinh Java ket thuc truoc khi ung dung san sang.'
    status="$(curl -sS -o /dev/null -w '%{http_code}' --connect-timeout 1 --max-time 3 "$BASE_URL/" 2>/dev/null || true)"
    if [[ "$status" == '200' ]]; then APP_READY=1; break; fi
    sleep 1
done
(( APP_READY )) || fail "Ung dung khong san sang trong $STARTUP_TIMEOUT giay."
printf '[PASS] Khoi dong ung dung\n'
check_http() {
    local path="$1" expected="$2" status
    status="$(curl -sS -o "$BODY_FILE" -w '%{http_code}' --connect-timeout 2 --max-time 8 "$BASE_URL$path" 2>/dev/null || true)"
    if [[ "$status" != "$expected" ]]; then fail "GET $path: mong doi HTTP $expected, nhan $status."; fi
    printf '[PASS] GET %s -> HTTP %s\n' "$path" "$status"
}
check_nonempty_json_array() {
    local label="$1"
    python3 - "$BODY_FILE" "$label" <<'PY'
import json, sys
with open(sys.argv[1], encoding="utf-8") as response_file:
    payload = json.load(response_file)
if not isinstance(payload, list) or not payload:
    raise SystemExit(f"{sys.argv[2]} khong phai mang JSON co du lieu.")
PY
    printf '[PASS] Du lieu demo: %s co phan tu\n' "$label"
}
check_http '/' 200
check_http '/pages/movies.html' 200
check_http '/css/global.css' 200
check_http '/js/api/httpClient.js' 200
check_http '/api/movies' 200
check_nonempty_json_array '/api/movies'
check_http '/api/showtimes/available' 200
check_nonempty_json_array '/api/showtimes/available'
check_http '/api/users/me' 401
check_http '/api/bookings/me' 401
kill -0 "$APP_PID" 2>/dev/null || fail 'Ung dung da dung bat thuong truoc khi ket thuc Smoke Test.'
