#!/usr/bin/env bash
# Verification command of the AI-DLC Construction checkpoints.
#
# Since 2026-12-12 (founder's decision, intent 261211-canvas-charts) the proof is only the GitHub Actions "ci" run of
# the commit (its smoke and e2e jobs run scripts/verify.sh); scripts/verify.sh no longer runs on the development
# machine, which is short on memory. The run is taken only when:
#   - the working tree has no change outside the AI-DLC records (aidlc/ and the stray apps/web/aidlc/);
#   - the commit is on a remote branch;
#   - the "ci" run of the commit ended with success (it is awaited when still running).
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"

sha="$(git rev-parse HEAD)"

echo "[verify-checkpoint] using the GitHub Actions \"ci\" run of ${sha}"

changed="$(git status --porcelain --untracked-files=all | grep -v -E '^.. (aidlc/|apps/web/aidlc/)' || true)"
if [[ -n "$changed" ]]; then
  echo "[verify-checkpoint] the working tree differs from ${sha} outside the AI-DLC records; commit and push first:" >&2
  echo "$changed" >&2
  exit 1
fi

if [[ -z "$(git branch -r --contains "$sha")" ]]; then
  echo "[verify-checkpoint] ${sha} is not on a remote branch; push it first" >&2
  exit 1
fi

run_id="$(gh run list --workflow ci --commit "$sha" --limit 1 --json databaseId --jq '.[0].databaseId // empty')"
if [[ -z "$run_id" ]]; then
  echo "[verify-checkpoint] no \"ci\" run of ${sha} on GitHub" >&2
  exit 1
fi

echo "[verify-checkpoint] waiting for the \"ci\" run ${run_id}"
if ! gh run watch "$run_id" --exit-status --interval 30 > /dev/null; then
  echo "[verify-checkpoint] the \"ci\" run ${run_id} of ${sha} did not succeed" >&2
  gh run view "$run_id" --json jobs --jq '.jobs[] | "\(.name): \(.conclusion)"' >&2 || true
  exit 1
fi

gh run view "$run_id" --json jobs --jq '.jobs[] | "\(.name): \(.conclusion)"'
smoke="$(gh run view "$run_id" --json jobs --jq '.jobs[] | select(.name == "smoke") | .conclusion')"
if [[ "$smoke" != "success" ]]; then
  echo "[verify-checkpoint] the smoke job (scripts/verify.sh) of run ${run_id} is \"${smoke}\"" >&2
  exit 1
fi

echo "[verify-checkpoint] ${sha} verified by the GitHub Actions run ${run_id}"