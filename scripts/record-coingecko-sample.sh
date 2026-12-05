#!/usr/bin/env bash
# 261201-bot-delete-discovery U5, Step 17 (FR3.5; BR5.1, BR5.2; security-design.md SD-6).
#
# Records, ONCE and on the machine of the founder, a sample of the public CoinGecko listing into
#   apps/api/src/test/resources/discovery/coingecko-sample.json
# then puts the test of the sample (CoinGeckoSampleFilterTest, kept in apps/api/src/test/pending/coingecko/ until now)
# next to the other tests and runs it: at least one token of the sample must pass the default filter version 1, and the
# coverage of each field is printed. Commit the sample AND the test together (never one without the other), so the CI
# never runs the test without the sample nor skips it.
#
# The key is read only from the environment or from the .env of the repository root (COINGECKO_API_KEY), goes only in
# the header of each call and is never written, printed nor passed on the command line. The CI never runs this script.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${ROOT}/.env"

if [[ -z "${COINGECKO_API_KEY:-}" && -f "${ENV_FILE}" ]]; then
  COINGECKO_API_KEY="$(grep -E '^COINGECKO_API_KEY=' "${ENV_FILE}" | tail -n 1 | cut -d '=' -f 2- | tr -d '\r')"
  COINGECKO_API_KEY="${COINGECKO_API_KEY%\"}"
  COINGECKO_API_KEY="${COINGECKO_API_KEY#\"}"
  export COINGECKO_API_KEY
fi
if [[ -z "${COINGECKO_API_KEY:-}" ]]; then
  echo "COINGECKO_API_KEY is not set: put it in ${ENV_FILE} (never in the repository)." >&2
  exit 1
fi

API="${ROOT}/apps/api"
PENDING="${API}/src/test/pending/coingecko/CoinGeckoSampleFilterTest.java"
TARGET_DIR="${API}/src/test/java/com/memetrade/marketdata/infra/coingecko"
SAMPLE="${API}/src/test/resources/discovery/coingecko-sample.json"

cd "${API}"
echo "Recording the CoinGecko sample (the key is read from the environment only)..."
./mvnw -q -Dsurefire.failIfNoSpecifiedTests=false -Dcoingecko.sample.record=true \
  -Dtest=CoinGeckoSampleRecorder test

if [[ ! -s "${SAMPLE}" ]]; then
  echo "The sample was not written: ${SAMPLE}" >&2
  exit 1
fi

if [[ -f "${PENDING}" ]]; then
  cp "${PENDING}" "${TARGET_DIR}/CoinGeckoSampleFilterTest.java"
fi

echo "Running the test of the sample (filter version 1, coverage of each field)..."
./mvnw -q -Dsurefire.failIfNoSpecifiedTests=false -Dtest=CoinGeckoSampleFilterTest test

cat <<EOF
Sample recorded and checked:
  ${SAMPLE}
  ${TARGET_DIR}/CoinGeckoSampleFilterTest.java
Read the coverage printed above. If a field has no coverage, decide the adjustment before the invitations.
Commit both files together and remove ${PENDING} in the same commit.
EOF
