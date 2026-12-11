#!/usr/bin/env bash
set -euo pipefail

repository=${1:-$PWD}
stage=${2:-wallet-reached}

if [[ ! -f "$repository/settings.gradle.kts" ]]; then
  echo "Financial Lab repository not found: $repository" >&2
  exit 2
fi

if [[ "$stage" != "wallet-reached" ]]; then
  echo "Stage not implemented by the runner yet: $stage" >&2
  exit 2
fi

run_id=$(uuidgen | tr '[:upper:]' '[:lower:]')
origin_user=$(uuidgen | tr '[:upper:]' '[:lower:]')
destination_user=$(uuidgen | tr '[:upper:]' '[:lower:]')
idempotency_key=$(uuidgen | tr '[:upper:]' '[:lower:]')
log_dir="${TMPDIR:-/tmp}/financial-lab-e2e-$run_id"
mkdir -p "$log_dir"
started_pids=()

stop_process_tree() {
  local parent_pid=$1
  local child_pid
  for child_pid in $(pgrep -P "$parent_pid" 2>/dev/null || true); do
    stop_process_tree "$child_pid"
  done
  kill "$parent_pid" 2>/dev/null || true
}

cleanup() {
  local pid
  for pid in "${started_pids[@]:-}"; do
    stop_process_tree "$pid"
  done
}
trap cleanup EXIT INT TERM

is_healthy() {
  local port=$1
  curl -fsS --max-time 1 "http://localhost:$port/actuator/health" 2>/dev/null | grep -q '"status":"UP"'
}

wait_for_health() {
  local module=$1
  local port=$2
  local attempt
  for attempt in {1..45}; do
    if is_healthy "$port"; then
      return 0
    fi
    sleep 1
  done
  echo "$module did not become healthy" >&2
  tail -n 100 "$log_dir/$module.log" >&2 || true
  return 1
}

start_service() {
  local module=$1
  local port=$2
  local jar
  if is_healthy "$port"; then
    return
  fi
  jar=$(find "$repository/$module/build/libs" -name "*.jar" ! -name "*-plain.jar" | head -n 1)
  if [[ -z "$jar" ]]; then
    echo "Boot jar not found for $module" >&2
    exit 1
  fi
  java -jar "$jar" >"$log_dir/$module.log" 2>&1 &
  started_pids+=("$!")
  wait_for_health "$module" "$port"
}

"$repository/gradlew" -p "$repository" \
  :account-service:bootJar \
  :wallet-service:bootJar \
  :transfer-service:bootJar \
  --console=plain

start_service account-service 8082
start_service wallet-service 8081
start_service transfer-service 8080

origin_response=$(curl -fsS -X POST http://localhost:8082/v1/accounts \
  -H 'Content-Type: application/json' \
  -d "{\"userId\":\"$origin_user\"}")
destination_response=$(curl -fsS -X POST http://localhost:8082/v1/accounts \
  -H 'Content-Type: application/json' \
  -d "{\"userId\":\"$destination_user\"}")
origin_account=$(printf '%s' "$origin_response" | sed -E 's/.*"id":"([^"]+)".*/\1/')
destination_account=$(printf '%s' "$destination_response" | sed -E 's/.*"id":"([^"]+)".*/\1/')

payload="{\"userId\":\"$origin_user\"}"
payload_b64=$(printf '%s' "$payload" | openssl base64 -A | tr '+/' '-_' | tr -d '=')
token="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.${payload_b64}.c2lnbmF0dXJl"
response_file="$log_dir/transfer-response.json"
http_status=$(curl -sS -o "$response_file" -w '%{http_code}' -X POST http://localhost:8080/v1/transfer \
  -H "Authorization: Bearer $token" \
  -H "Idempotency-Key: $idempotency_key" \
  -H 'Content-Type: application/json' \
  -d "{\"destinationAccount\":{\"destinationAccountId\":\"$destination_account\"},\"amountInCents\":1000}")

postgres_container=$(docker compose -f "$repository/docker-compose.yml" ps -q postgres)
if [[ -z "$postgres_container" ]]; then
  echo "PostgreSQL container is not running" >&2
  exit 1
fi

row=$(docker exec "$postgres_container" psql -U postgres_admin -d transfer_db -At -F '|' -c \
  "SELECT id, status, amount_in_cents FROM transfers WHERE idempotency_key = '$idempotency_key';")
IFS='|' read -r transfer_id transfer_status amount <<<"$row"

[[ -n "$transfer_id" ]] || { echo "Transfer was not persisted" >&2; exit 1; }
[[ "$transfer_status" == "PENDING" ]] || { echo "Expected PENDING, got $transfer_status" >&2; exit 1; }
[[ "$amount" == "1000" ]] || { echo "Expected amount 1000, got $amount" >&2; exit 1; }
[[ "$http_status" == "500" ]] || { echo "Expected HTTP 500, got $http_status" >&2; exit 1; }

if [[ -s "$log_dir/transfer-service.log" ]] && ! grep -q 'Wallet returned empty response' "$log_dir/transfer-service.log"; then
  echo "Expected wallet empty-response evidence was not found" >&2
  exit 1
fi

printf '%s\n' \
  "stage=$stage" \
  "run_id=$run_id" \
  "origin_account_id=$origin_account" \
  "destination_account_id=$destination_account" \
  "idempotency_key=$idempotency_key" \
  "transfer_id=$transfer_id" \
  "transfer_status=$transfer_status" \
  "wallet_reached=true" \
  "http_status=$http_status" \
  "logs=$log_dir"
