#!/usr/bin/env bash
# Manual local test environment (docs/teste-local.md). Starts the same stack as scripts/verify.sh (test profile, simulated
# market, local Solana validator, simulated KMS) but KEEPS IT RUNNING so a person can use the apps in the browser with
# their own Phantom or Solflare TEST accounts. Never use a wallet that holds real funds.
#
#   bash scripts/local-test.sh up <user-wallet> <admin-wallet> [--paper]   start (addresses are remembered afterwards)
#   bash scripts/local-test.sh up                                         start again with the remembered addresses
#   bash scripts/local-test.sh status                                     health of every service
#   bash scripts/local-test.sh airdrop <address> [sol]                    local-validator SOL for a test wallet
#   bash scripts/local-test.sh logs [service]                             follow the logs (api, worker, web, admin...)
#   bash scripts/local-test.sh down [--wipe]                              stop; --wipe also deletes the database
#
# Secrets are generated once into $HOME/.memetrade-local/secrets.env (outside the repository, never committed) so the
# database volume keeps working between runs. A local .env, when present, overrides them.
set -euo pipefail

if [ ! -f docker-compose.yml ] || [ ! -f infra/docker-compose.test.yml ]; then
  printf '[local-test] run it from the repository root: bash scripts/local-test.sh ...\n' >&2
  exit 1
fi

STATE_DIR="${MEMETRADE_LOCAL_DIR:-$HOME/.memetrade-local}"
SECRETS_FILE="$STATE_DIR/secrets.env"
MODE_FILE="$STATE_DIR/mode"
HEALTH_TIMEOUT_S="${HEALTH_TIMEOUT_S:-300}"

log() { printf '[local-test] %s\n' "$*" >&2; }
die() { log "$*"; exit 1; }

random_secret() { head -c 48 /dev/urandom | base64 | tr -d '\n/+=' | head -c 40; }

# Base64 of exactly 32 random bytes, the size the encryption of the CPF accepts.
random_key() { head -c 32 /dev/urandom | base64 | tr -d '\n'; }
REGISTRATION_KEYS="MEMETRADE_REQUEST_DIGEST_HMAC_KEY MEMETRADE_REGISTRATION_CPF_KEY MEMETRADE_REGISTRATION_CPF_HMAC_KEY"

compose_files() {
  COMPOSE=(docker compose --env-file "$SECRETS_FILE")
  if [ -f .env ]; then
    COMPOSE+=(--env-file .env)
  fi
  COMPOSE+=(-f docker-compose.yml -f infra/docker-compose.test.yml)
  if [ "${1:-real}" = real ]; then
    COMPOSE+=(-f infra/docker-compose.real.yml)
  fi
}

current_mode() { if [ -f "$MODE_FILE" ]; then cat "$MODE_FILE"; else echo real; fi; }

valid_address() { printf '%s' "$1" | grep -Eq '^[1-9A-HJ-NP-Za-km-z]{32,44}$'; }

# Value of KEY in the secrets file (last occurrence), without loading the file into the shell.
secret_value() { sed -n "s/^$1=//p" "$SECRETS_FILE" | tail -n 1; }
service_health() {
  local id
  id="$("${COMPOSE[@]}" ps -q "$1" 2>/dev/null)"
  [ -n "$id" ] || { echo missing; return; }
  docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$id"
}

services_of() {
  if [ "$1" = real ]; then
    echo postgres api worker web admin txsigner solana-validator jupiter-stub
  else
    echo postgres api worker web admin
  fi
}

short() { printf '%s...%s' "${1:0:4}" "${1: -4}"; }
remember_wallets() {
  local kept
  kept="$(grep -v -e '^SMOKE_BETA_WALLET_ADDRESS=' -e '^ADMIN_WALLET_ADDRESSES=' "$SECRETS_FILE")"
  printf '%s\nSMOKE_BETA_WALLET_ADDRESS=%s\nADMIN_WALLET_ADDRESSES=%s\n' "$kept" "$1" "$2" >"$SECRETS_FILE"
}
ensure_secrets() {
  mkdir -p "$STATE_DIR"
  chmod 700 "$STATE_DIR" 2>/dev/null || true
  if [ ! -f "$SECRETS_FILE" ]; then
    log "generating local secrets in $SECRETS_FILE (outside the repository)"
    umask 077
    cat >"$SECRETS_FILE" <<EOF
POSTGRES_USER=memetrade_admin
POSTGRES_DB=memetrade
DB_USER=memetrade_app
DB_OWNER_USER=memetrade_owner
DB_RETENTION_USER=memetrade_retention
EOF
    # Every *_PASSWORD and *_KEY of .env.example, plus the TxSigner ones of the REAL overlay, gets an 80-character
    # random alphanumeric value (also valid base64, about 60 bytes, enough for the 32-byte keys). The keys of the
    # registration have a size of their own and are added below.
    local name
    for name in $(sed -n 's/^\([A-Z0-9_]*_\(PASSWORD\|KEY\)\)=.*/\1/p' .env.example) \
      TXSIGNER_DB_OWNER_PASSWORD TXSIGNER_DB_PASSWORD TXSIGNER_SERVICE_TOKEN; do
      case " $REGISTRATION_KEYS " in *" $name "*) continue ;; esac
      printf '%s=%s%s\n' "$name" "$(random_secret)" "$(random_secret)" >>"$SECRETS_FILE"
    done
  fi
  # 261229-cadastro-usuario U1: also completes a file created before the registration. A key that exists never changes,
  # because the CPFs stored with it could not be read any more.
  local key
  for key in $REGISTRATION_KEYS; do
    if [ -z "$(secret_value "$key")" ]; then
      printf '%s=%s\n' "$key" "$(random_key)" >>"$SECRETS_FILE"
    fi
  done
}
usage() {
  cat <<'EOF'
Usage (from the repository root, in Git Bash):
  bash scripts/local-test.sh up <user-wallet> <admin-wallet> [--paper]
  bash scripts/local-test.sh up
  bash scripts/local-test.sh status
  bash scripts/local-test.sh airdrop <address> [sol]
  bash scripts/local-test.sh logs [service]
  bash scripts/local-test.sh down [--wipe]
Step-by-step guide: docs/teste-local.md
EOF
}

cmd_up() {
  local mode=real user="" admin=""
  for arg in "$@"; do
    case "$arg" in
      --paper) mode=paper ;;
      --real) mode=real ;;
      -*) die "unknown option: $arg" ;;
      *) if [ -z "$user" ]; then user="$arg"; elif [ -z "$admin" ]; then admin="$arg"; else die "too many arguments"; fi ;;
    esac
  done
  command -v docker >/dev/null || die "docker not found: open Docker Desktop first"
  docker info >/dev/null 2>&1 || die "Docker is not running: open Docker Desktop first"
  ensure_secrets
  if [ -n "$user" ] || [ -n "$admin" ]; then
    [ -n "$user" ] && [ -n "$admin" ] || die "give both addresses: up <user-wallet> <admin-wallet>"
    valid_address "$user" || die "not a Solana public address: $user"
    valid_address "$admin" || die "not a Solana public address: $admin"
    [ "$user" != "$admin" ] || die "the user and the admin wallets must be DIFFERENT accounts"
    remember_wallets "$user" "$admin"
  fi
  user="$(secret_value SMOKE_BETA_WALLET_ADDRESS)"
  admin="$(secret_value ADMIN_WALLET_ADDRESSES)"
  [ -n "$user" ] && [ -n "$admin" ] \
    || die "first run: give the PUBLIC addresses of two TEST wallets: up <user-wallet> <admin-wallet>"
  echo "$mode" >"$MODE_FILE"
  compose_files "$mode"

  if [ "$mode" = real ]; then
    log "building the TxSigner image"
    docker build -q -t "memetrade-txsigner:local" apps/txsigner >/dev/null
  fi
  log "starting the stack ($mode mode); the first build takes several minutes"
  "${COMPOSE[@]}" up -d --build

  log "waiting for the services to be healthy (<= ${HEALTH_TIMEOUT_S}s)"
  local deadline=$((SECONDS + HEALTH_TIMEOUT_S)) all svc
  while :; do
    all=yes
    for svc in $(services_of "$mode"); do
      [ "$(service_health "$svc")" = healthy ] || { all=no; break; }
    done
    [ "$all" = yes ] && break
    [ "$SECONDS" -lt "$deadline" ] || { cmd_status; die "timeout: look at the api logs with the logs command"; }
    sleep 3
  done

  log "ready ($mode mode)"
  printf '  %-17s %s\n' \
    "User app" "http://localhost:3000  (USER test wallet $(short "$user"))" \
    "Admin app" "http://localhost:3001  (ADMIN test wallet $(short "$admin"))" \
    "API" "http://localhost:8080" \
    "Health" "http://127.0.0.1:8081/actuator/health" >&2
  if [ "$mode" = real ]; then
    printf '  %-17s %s\n' "Solana validator" "http://127.0.0.1:8899  (local network only; fund a wallet with the airdrop command)" >&2
  fi
  log "next: follow docs/teste-local.md; stop with the down command"
}

cmd_status() {
  ensure_secrets
  local mode
  mode="$(current_mode)"
  compose_files "$mode"
  printf '%-18s %s\n' SERVICE HEALTH
  for svc in $(services_of "$mode"); do
    printf '%-18s %s\n' "$svc" "$(service_health "$svc")"
  done
  if curl -fsS http://127.0.0.1:8081/actuator/health >/dev/null 2>&1; then
    echo "api actuator: UP"
  else
    echo "api actuator: not reachable"
  fi
}

cmd_airdrop() {
  local address="${1:-}" sol="${2:-5}"
  valid_address "$address" || die "usage: airdrop <public-address> [sol]"
  printf '%s' "$sol" | grep -Eq '^[0-9]{1,3}$' || die "sol must be a whole number up to 999"
  local lamports=$((sol * 1000000000))
  curl -fsS http://127.0.0.1:8899 -H 'Content-Type: application/json' \
    -d "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"requestAirdrop\",\"params\":[\"$address\",$lamports]}" >/dev/null \
    || die "the local validator is not reachable (start without --paper)"
  sleep 2
  local balance
  balance="$(curl -fsS http://127.0.0.1:8899 -H 'Content-Type: application/json' \
    -d "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"getBalance\",\"params\":[\"$address\",{\"commitment\":\"confirmed\"}]}" \
    | sed -n 's/.*"value":\([0-9]*\).*/\1/p')"
  log "airdrop of $sol SOL on the LOCAL validator; balance now ${balance:-?} lamports"
}

cmd_logs() {
  ensure_secrets
  compose_files "$(current_mode)"
  "${COMPOSE[@]}" logs -f --tail 100 "$@"
}

cmd_down() {
  ensure_secrets
  compose_files real
  if [ "${1:-}" = --wipe ]; then
    "${COMPOSE[@]}" down -v --remove-orphans
    log "stack stopped and database deleted (the next up starts from zero)"
  else
    "${COMPOSE[@]}" down --remove-orphans
    log "stack stopped; data kept (down --wipe deletes it)"
  fi
}

case "${1:-}" in
  up) shift; cmd_up "$@" ;;
  status) cmd_status ;;
  airdrop) shift; cmd_airdrop "$@" ;;
  logs) shift; cmd_logs "$@" ;;
  down) shift; cmd_down "$@" ;;
  *) usage; exit 1 ;;
esac
