#!/usr/bin/env bash
# Waits until a mac job of the current run attempt uploads an artifact. Two mac jobs race for the work in
# .github/workflows/fork-release.yml, and the one without a runner can wait for 15 minutes. So a job that needs the
# result waits for the artifact, and not for the jobs.
#
# Only an artifact of the current attempt counts. An artifact of an earlier attempt has an other signature.
#
# Usage: fork/wait-for-mac-artifact.sh <artifact name>
# Environment: GH_TOKEN, and the GITHUB_ variables of a workflow.
set -euo pipefail

name="$1"
run="repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID"
# The next round of the mac jobs is not in the list for some seconds after the end of the round before it.
idle=0
started="$(gh api "$run/attempts/$GITHUB_RUN_ATTEMPT" --jq .run_started_at)"
while true; do
  # Read the jobs before the artifacts. Then an artifact that comes between the two calls is not lost.
  running="$(gh api "$run/attempts/$GITHUB_RUN_ATTEMPT/jobs?per_page=100" \
    --jq '[.jobs[] | select(.name | test("^mac-[0-9]"))] | if length == 0 then "unknown" else map(select(.status != "completed")) | length end')"
  found="$(gh api "$run/artifacts?name=$name" --jq "[.artifacts[] | select(.created_at >= \"$started\")] | length")"
  if [ "$found" -gt 0 ]; then
    echo "The mac job uploaded $name"
    exit 0
  fi
  if [ "$running" = 0 ]; then idle=$((idle + 1)); else idle=0; fi
  if [ "$idle" -ge 5 ]; then
    echo "The mac jobs ended without $name" >&2
    exit 1
  fi
  sleep 30
done
