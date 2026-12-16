#!/usr/bin/env bash
# Writes the newest release of the ReStudio language plugins into fork/bundled-plugins.tsv: the URL, the version and the
# SHA-256 of each zip. GitHub gives the SHA-256. The script does nothing when the file has this release already.
#
# Usage: fork/update-bundled-plugins.sh
# Environment: GH_TOKEN.
set -euo pipefail

repository=onuragtas/ReStudio-langs
file="$(cd "$(dirname "$0")" && pwd)/bundled-plugins.tsv"

release="$(gh api "repos/$repository/releases/latest")"
tag="$(jq -r .tag_name <<< "$release")"
version="${tag#v}"
if ! [[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "The newest plugin release is $tag. That is not v<major>.<minor>.<patch>." >&2
  exit 1
fi
current="$(awk -F '\t' '$1 == "dev.restudio.core" { print $3 }' "$file")"
if [ "$(printf '%s\n' "$version" "$current" | sort -V | tail -n 1)" = "$current" ]; then
  echo "The IDE has the newest plugins: $current"
  exit 0
fi

zips="$(jq -r '.assets[] | select(.name | endswith(".zip")) | [.name, .browser_download_url, .digest] | @tsv' <<< "$release")"
new="$(mktemp)"
used=0
while IFS= read -r line; do
  if [[ "$line" == dev.restudio.* ]]; then
    IFS=$'\t' read -r id _ _ _ license mode <<< "$line"
    name="${id##*.}-$version.zip"
    url="$(awk -F '\t' -v name="$name" '$1 == name { print $2 }' <<< "$zips")"
    digest="$(awk -F '\t' -v name="$name" '$1 == name { print $3 }' <<< "$zips")"
    if [ -z "$url" ] || ! [[ "$digest" =~ ^sha256:[0-9a-f]{64}$ ]]; then
      echo "The release $tag has no $name with a SHA-256." >&2
      exit 1
    fi
    line="$(printf '%s\t%s\t%s\t%s\t%s\t%s' "$id" "$url" "$version" "${digest#sha256:}" "$license" "$mode")"
    used=$((used + 1))
  fi
  printf '%s\n' "$line"
done < "$file" > "$new"
# A new plugin needs a line in the file. Only a person can decide its license and its load mode.
if [ "$used" -ne "$(wc -l <<< "$zips")" ]; then
  echo "The release $tag has an other number of plugins than $file:" >&2
  cut -f 1 <<< "$zips" >&2
  exit 1
fi
cat "$new" > "$file"
rm "$new"
echo "The language plugins are now $version. They were $current."
