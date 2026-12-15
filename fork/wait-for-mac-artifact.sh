#!/usr/bin/env bash
# Waits until a mac job of the current run uploads an artifact. Two mac jobs race for the work in
# .github/workflows/fork-mac-sign.yml, and the one without a runner can wait for 15 minutes. So a job that needs the
# result waits for the artifact, and not for the jobs.
#
# Only an artifact of the mac jobs in the list of this attempt counts. When the mac job runs again, the artifact of the
# earlier attempt has an other signature. When only a later job runs again, the list keeps the finished mac job, and its
# artifact counts.
#
# Usage: fork/wait-for-mac-artifact.sh <artifact name>
# Environment: GH_TOKEN, and the GITHUB_ variables of a workflow.
set -euo pipefail

name="$1"
run="repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID"

# One server error of GitHub stopped the v0.2.24 release after a wait of 14 minutes.
api() {
  local attempt result
  for attempt in 1 2 3 4 5 6 7 8 9 10; do
    if result="$(gh api "$@")"; then
      echo "$result"
      return 0
    fi
    echo "GitHub did not answer, attempt $attempt" >&2
    sleep "${RESTUDIO_API_PAUSE:-30}"
  done
  return 1
}

# The next round of the mac jobs is not in the list for some seconds after the end of the round before it.
idle=0
while true; do
  # Read the jobs before the artifacts. Then an artifact that comes between the two calls is not lost.
  # The first line is the number of the mac jobs that did not end. The second line is the start of the first mac job that
  # got a runner. A job without a runner is queued or cancelled.
  jobs="$(api "$run/attempts/$GITHUB_RUN_ATTEMPT/jobs?per_page=100" --jq '[.jobs[] | select(.name | test("^mac-[0-9]"))]
    | (if length == 0 then "unknown" else map(select(.status != "completed")) | length end),
      (map(select((.runner_name // "") != "") | .started_at) | min // "none")')"
  running="$(sed -n 1p <<< "$jobs")"
  started="$(sed -n 2p <<< "$jobs")"
  found=0
  if [ "$started" != none ]; then
    found="$(api "$run/artifacts?name=$name" --jq "[.artifacts[] | select(.created_at >= \"$started\")] | length")"
  fi
  if [ "$found" -gt 0 ]; then
    echo "The mac job uploaded $name"
    exit 0
  fi
  if [ "$running" = 0 ]; then idle=$((idle + 1)); else idle=0; fi
  if [ "$idle" -ge 5 ]; then
    echo "The mac jobs ended without $name" >&2
    exit 1
  fi
  sleep "${RESTUDIO_API_PAUSE:-30}"
done
