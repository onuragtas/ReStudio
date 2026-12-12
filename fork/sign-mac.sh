#!/usr/bin/env bash
# Signs, notarizes and staples a macOS .sit archive in place. The release workflow runs this script on its macOS
# runner, because the Linux build has no codesign. The local build signs with ReStudioMacSigning (build/src) instead.
#
# The script staples the app before it packs the .sit again. So the .sit and the .dmg both have the ticket, and
# Gatekeeper accepts the app with no network connection.
#
# Usage: fork/sign-mac.sh <sit> <entitlements>
# Environment:
#   RESTUDIO_MAC_SIGN_IDENTITY  "Developer ID Application: <team name> (<team ID>)". The keychain holds its key.
#   APPLE_ISSUER_ID, APPLE_KEY_ID, APPLE_PRIVATE_KEY_FILE  The App Store Connect API key for notarytool.
set -euo pipefail

sit="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"
entitlements="$(cd "$(dirname "$2")" && pwd)/$(basename "$2")"
: "${RESTUDIO_MAC_SIGN_IDENTITY:?}" "${APPLE_ISSUER_ID:?}" "${APPLE_KEY_ID:?}" "${APPLE_PRIVATE_KEY_FILE:?}"

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
ditto -x -k "$sit" "$work/app"
app="$(echo "$work"/app/*.app)"

python3 -I "$(dirname "$0")/sign-mac-app.py" "$app" "$RESTUDIO_MAC_SIGN_IDENTITY" "$entitlements"

ditto -c -k --norsrc --keepParent "$app" "$work/notarize.zip"
key=(--issuer "$APPLE_ISSUER_ID" --key-id "$APPLE_KEY_ID" --key "$APPLE_PRIVATE_KEY_FILE")
json_field() { python3 -I -c 'import json, sys; print(json.loads(sys.argv[1])[sys.argv[2]])' "$1" "$2"; }

# A network error ends "notarytool submit --wait", but Apple continues with the submission (12 December 2026). So the
# script submits once and waits again after a network error.
for attempt in 1 2 3; do
  if result="$(xcrun notarytool submit "$work/notarize.zip" --output-format json "${key[@]}")"; then
    break
  fi
  [ "$attempt" -lt 3 ] || exit 1
  sleep 60
done
echo "$result"
id="$(json_field "$result" id)"
status="In Progress"
for attempt in 1 2 3 4 5 6; do
  xcrun notarytool wait "$id" --timeout 3h "${key[@]}" || echo "The wait for the notarization stopped. Attempt $attempt." >&2
  if result="$(xcrun notarytool info "$id" --output-format json "${key[@]}")"; then
    echo "$result"
    status="$(json_field "$result" status)"
    [ "$status" = "In Progress" ] || break
  fi
  sleep 60
done
if [ "$status" != Accepted ]; then
  xcrun notarytool log "$id" "${key[@]}"
  echo "The notarization of $(basename "$sit") failed: $status" >&2
  exit 1
fi

xcrun stapler staple "$app"
spctl --assess --type execute --verbose "$app"
rm "$sit"
# No resource forks: --sequesterRsrc adds a __MACOSX directory, and staple.sh of the .dmg build expects one entry.
ditto -c -k --norsrc --keepParent "$app" "$sit"
echo "Signed, notarized and stapled $(basename "$sit")"
