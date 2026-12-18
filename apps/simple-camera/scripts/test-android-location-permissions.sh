#!/usr/bin/env bash
set -euo pipefail

BUNDLE_ID="${HARNESS_ANDROID_BUNDLE_ID:-com.margelo.nitro.camera.example.simple}"
permissions=(android.permission.ACCESS_FINE_LOCATION android.permission.ACCESS_COARSE_LOCATION)

clear_location_flags() {
  for permission in "${permissions[@]}"; do
    adb shell pm clear-permission-flags "${BUNDLE_ID}" "${permission}" user-fixed
  done
}
trap clear_location_flags EXIT

# CI may install the app with permissions already granted. Make Android return
# both denials through ReactActivity without showing a dialog.
for permission in "${permissions[@]}"; do
  adb shell pm revoke "${BUNDLE_ID}" "${permission}"
  adb shell pm set-permission-flags "${BUNDLE_ID}" "${permission}" user-fixed
done

HARNESS_ANDROID_DENY_LOCATION=true bun run test:harness:android "$@"
