#!/usr/bin/env bash
# Tells a mac job of .github/workflows/fork-mac-sign.yml if it has the work. Two runner types race for the work, and each
# one uploads a claim artifact with the same name. GitHub can accept the two claims (run 49680460315), so the oldest
# claim wins. When the run has the .dmg of an earlier attempt, no job has the work: a new signature would not fit the
# update patch.
#
# Output: "done" (the run has the .dmg), "free" (no claim), "mine" or "taken".
#
# Usage: fork/mac-work.sh <claim name> <.dmg artifact name> [<ID of the claim artifact of this job>]
# Environment: GH_TOKEN, GITHUB_REPOSITORY and GITHUB_RUN_ID.
# RESTUDIO_CLAIM_PAUSE: the seconds before the script compares the claims, 20 by default.
set -euo pipefail

claim="$1"
dmg="$2"
own="${3:-}"
artifacts="repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID/artifacts"

if [ "$(gh api "$artifacts?name=$dmg" --jq .total_count)" -gt 0 ]; then
  echo done
  exit 0
fi
# The claim of the other job can come at the same second. After the pause, the two jobs see the same list.
[ -z "$own" ] || sleep "${RESTUDIO_CLAIM_PAUSE:-20}"
first="$(gh api "$artifacts?name=$claim" --jq '[.artifacts[] | {created_at, id}] | sort_by(.created_at, .id) | (.[0].id // "")')"
if [ -z "$first" ]; then
  echo free
elif [ "$first" = "$own" ]; then
  echo mine
else
  echo taken
fi
