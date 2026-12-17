#!/usr/bin/env bash
# 261206-frontend-redesign (AC5.2.1, AC5.2.3): screenshot captures of the checkpoint in Chromium, Firefox and WebKit
# (the engine of Safari). NOT part of scripts/verify.sh and not run by the CI on push: the founder runs it in the
# manual GitHub workflow of README.md (captures.yml), or by hand on a machine with enough memory.
#
# 1. Installs the three Playwright browsers (with their system libraries on Linux).
# 2. Runs a temporary copy of scripts/verify.sh (the file itself is never changed) with one step added right after the
#    e2e specs: the capture suite of this folder (projects chromium, firefox and webkit, one after the other), with the
#    same throw-away smoke wallets and URLs. So the environment is brought up exactly as verify.sh does, the e2e specs
#    leave the smoke account with bots, a REAL wallet with orders, a data subject request and a REAL user to show, the
#    captures run, and verify.sh scans the logs, tears everything down and deletes the keys as always.
# 3. A failed capture test (a screen not ready, a page that scrolls sideways at 360 px, a button without focus outline)
#    does NOT stop the copy at once: the PNG files and captures.json are already saved, the log scan and the teardown
#    still run, and only then the script exits with the status of the capture suite. Any other failure exits non-zero
#    as verify.sh does. Where the PNG files land: README.md in this folder.
#
# 261216-web-canvas-fidelity U1 (BR1.9; US1.6): two optional variables reach the capture suite unchanged:
#   CAPTURE_SCREENS      the names of the captures to take, separated by commas (for example W01-entrar,W02-painel);
#                        empty or unset, every screen of both apps. An unknown name fails the suite before any screen.
#   CAPTURES_RECORD_DIR  the record folder of the intent where the screenshots are saved (absolute, or relative to the
#                        root of the repository); unset, the record of 261206-frontend-redesign, as before.
#
# Usage, from the root of the repository (Git Bash on Windows, or Linux):
#   bash apps/web/e2e-captures/run-captures.sh
#   CAPTURE_SCREENS=W02-painel,W03-scanner CAPTURES_RECORD_DIR=<record> bash apps/web/e2e-captures/run-captures.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../../.." && pwd)"
cd "$ROOT"

# The suite runs from apps/web (pnpm --dir apps/web), so a relative record is made absolute from the root here.
CAPTURE_SCREENS="${CAPTURE_SCREENS:-}"
CAPTURES_RECORD_DIR="${CAPTURES_RECORD_DIR:-}"
if [ -n "$CAPTURES_RECORD_DIR" ] && [ "${CAPTURES_RECORD_DIR#/}" = "$CAPTURES_RECORD_DIR" ]; then
  CAPTURES_RECORD_DIR="$ROOT/$CAPTURES_RECORD_DIR"
fi
export CAPTURE_SCREENS CAPTURES_RECORD_DIR
echo "[captures] screens: ${CAPTURE_SCREENS:-all}; record: ${CAPTURES_RECORD_DIR:-the default of the suite}" >&2

grep -q '^ROOT=' scripts/verify.sh || { echo 'scripts/verify.sh has no ROOT= line' >&2; exit 1; }
grep -q '^log "scanning the api' scripts/verify.sh || {
  echo 'scripts/verify.sh has no log "scanning the api ..." step to put the captures before' >&2
  exit 1
}
grep -q '^log "walking skeleton verified"' scripts/verify.sh || {
  echo 'scripts/verify.sh has no log "walking skeleton verified" line to report the captures after' >&2
  exit 1
}

# The same pnpm as scripts/verify.sh: the one on the PATH when it has the version of apps/web/package.json, otherwise
# that version through corepack.
PNPM_VERSION="$(sed -n 's/.*"packageManager": *"pnpm@\([^"]*\)".*/\1/p' apps/web/package.json)"
if command -v pnpm >/dev/null 2>&1 && [ "$(pnpm --version)" = "$PNPM_VERSION" ]; then
  PNPM=(pnpm)
else
  PNPM=(corepack "pnpm@${PNPM_VERSION}")
fi

echo '[captures] installing the Playwright browsers chromium, firefox and webkit' >&2
"${PNPM[@]}" --dir apps/web exec playwright install --with-deps chromium firefox webkit

WORK="$(mktemp -d)"
STEP="$WORK/verify-with-captures.sh"
# The capture suite keeps its exit status in CAPTURES_STATUS instead of stopping the copy (set -e), so the log scan
# and the teardown of verify.sh run after a failed capture too.
CAPTURE='CAPTURES_STATUS=0; SMOKE_WALLET_FILE="$KEY_FILE" SMOKE_ADMIN_WALLET_FILE="$ADMIN_KEY_FILE" ADMIN_BASE_URL="http://localhost:3001" WEB_BASE_URL="http://localhost:3000" "${PNPM[@]}" --dir apps/web exec playwright test -c e2e-captures/playwright.config.ts || CAPTURES_STATUS=$?'
REPORT='if [ "$CAPTURES_STATUS" -ne 0 ]; then log "the capture suite failed (exit $CAPTURES_STATUS); the screenshots taken are saved, see the report"; exit "$CAPTURES_STATUS"; fi; log "capture suite passed in chromium, firefox and webkit"'

awk -v root="$ROOT" -v capture="$CAPTURE" -v report="$REPORT" '
  /^ROOT=/ { print "ROOT=\"" root "\""; next }
  /^log "scanning the api/ { print "log \"running the capture suite (apps/web/e2e-captures: chromium, firefox, webkit)\""; print capture }
  /^log "walking skeleton verified"/ { print; print report; next }
  { print }
' scripts/verify.sh >"$STEP"

grep -q 'CAPTURES_STATUS=\$?' "$STEP" && grep -q 'capture suite passed' "$STEP" || {
  echo 'the capture step was not added to the copy of scripts/verify.sh' >&2
  rm -rf "$WORK"
  exit 1
}

status=0
bash "$STEP" || status=$?
rm -rf "$WORK"
exit "$status"
