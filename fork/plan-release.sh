#!/usr/bin/env bash
# Decides if the newest commit of main needs a release, and prepares it for .github/workflows/fork-release.yml:
# 1. It writes the newest language plugins into fork/bundled-plugins.tsv and pushes that commit to main.
# 2. It compares the commit with the last release. Without a change in the IDE, there is no release.
# 3. It finds the version. The IDE takes the version of the plugins when it is higher than the last IDE version. If not,
#    it takes the highest published version of the two repositories plus one.
# 4. It creates the tag. GitHub refuses a tag of the workflow token on a commit whose workflow files are different from
#    main (the v0.2.30 release), so the tag must exist before main gets a new commit. A tag without a release comes from
#    a run that failed, and the script moves it.
#
# Output on stdout: "tag=restudio/v<version>" and "sha=<commit>", or nothing without a release. The rest goes to stderr.
#
# Usage: fork/plan-release.sh [--dry-run]   (a dry run pushes nothing and creates no tag)
# The script runs only in GitHub Actions. It checks out main of origin, and its shallow fetch cuts the history of the clone.
# For a test in a temporary clone, set GITHUB_ACTIONS=true.
# Environment: GH_TOKEN. GITHUB_REPOSITORY is onuragtas/ReStudio by default.
# PLAN_BRANCH: an other branch than main, for a test.
set -euo pipefail

repository="${GITHUB_REPOSITORY:-onuragtas/ReStudio}"
branch="${PLAN_BRANCH:-main}"
dry_run=false
[ "${1:-}" != --dry-run ] || dry_run=true
root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"

# A change in these files does not change the IDE.
not_in_ide=(':(exclude)docs' ':(exclude).github' ':(exclude).claude' ':(exclude).agents' ':(exclude).ai'
  ':(exclude,glob)**/*.md' ':(exclude,glob)fork/*.sh' ':(exclude,glob)fork/*.py' ':(exclude,glob)fork/*.kts' ':(exclude)fork/mac-bin')

log() { echo "$*" >&2; }

[ "${GITHUB_ACTIONS:-}" = true ] || { log "Do not run this script in a local clone. See the comment at its top."; exit 1; }

# The versions of the published releases. A draft does not count.
versions() {
  gh api --paginate "repos/$1/releases?per_page=100" --jq '.[] | select(.draft | not) | .tag_name' \
    | sed -nE "s#^$2v([0-9]+\.[0-9]+\.[0-9]+)\$#\1#p" | sort -V
}

ide="$(versions "$repository" restudio/ | tail -n 1)"
plugins="$(versions onuragtas/ReStudio-langs '' | tail -n 1)"
[ -n "$ide" ] && [ -n "$plugins" ] || { log "The script found no published version."; exit 1; }
log "Published: IDE $ide, plugins $plugins"
git fetch --quiet --depth 1 origin "refs/tags/restudio/v$ide"
released="$(git rev-parse FETCH_HEAD)"

for attempt in 1 2 3 4 5; do
  git fetch --quiet --depth 1 origin "refs/heads/$branch"
  git checkout --quiet --detach FETCH_HEAD
  fork/update-bundled-plugins.sh >&2
  changed="$(git diff --name-only --no-renames "$released" -- . "${not_in_ide[@]}")"
  if [ -z "$changed" ]; then
    log "The IDE has no change after $ide. There is no release."
    exit 0
  fi
  log "Changed files after $ide: $(wc -l <<< "$changed")"
  sed -n 1,20p <<< "$changed" >&2
  bundled="$(awk -F '\t' '$1 == "dev.restudio.core" { print $3 }' fork/bundled-plugins.tsv)"
  if [ "$(printf '%s\n' "$ide" "$bundled" | sort -V | tail -n 1)" != "$ide" ]; then
    version="$bundled"
  else
    highest="$(printf '%s\n' "$ide" "$plugins" | sort -V | tail -n 1)"
    version="${highest%.*}.$((${highest##*.} + 1))"
  fi
  log "The next version: $version"
  if git diff --quiet -- fork/bundled-plugins.tsv; then break; fi
  git -c user.name='github-actions[bot]' -c user.email='41898282+github-actions[bot]@users.noreply.github.com' \
    commit --quiet --message "fork: bundle the language plugins $bundled" -- fork/bundled-plugins.tsv
  if [ "$dry_run" = true ]; then break; fi
  # main can get a new commit in the meantime. Then start again from that commit.
  if git push --quiet origin "HEAD:refs/heads/$branch"; then break; fi
  [ "$attempt" -lt 5 ] || { log "The push to main failed."; exit 1; }
  sleep 5
done

sha="$(git rev-parse HEAD)"
tag="restudio/v$version"
if [ "$dry_run" = false ]; then
  if gh api "repos/$repository/git/ref/tags/$tag" > /dev/null 2>&1; then
    log "The tag $tag has no release. The script moves it to $sha."
    gh api --method PATCH "repos/$repository/git/refs/tags/$tag" -f sha="$sha" -F force=true > /dev/null
  else
    gh api "repos/$repository/git/refs" -f ref="refs/tags/$tag" -f sha="$sha" > /dev/null
  fi
fi
echo "tag=$tag"
echo "sha=$sha"
