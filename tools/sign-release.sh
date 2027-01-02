#!/usr/bin/env bash
# Signs an unsigned release APK with the permanent FDX key, and refuses any other key.
#
# Usage: KEYSTORE_BASE64=... KEYSTORE_PASSWORD=... tools/sign-release.sh unsigned.apk signed.apk
set -euo pipefail

unsigned=$1
signed=$2
root=$(cd "$(dirname "$0")/.." && pwd)
# The public fingerprint of the FDX key. Only the CI checks point this somewhere else.
expected_file=${EXPECTED_CERT_FILE:-$root/signing/certificate.sha256}

help="Add it to the 'release' environment on GitHub. See docs/SIGNING.md."
: "${KEYSTORE_BASE64:?is not set (secret FDX_KEYSTORE_BASE64). $help}"
: "${KEYSTORE_PASSWORD:?is not set (secret FDX_KEYSTORE_PASSWORD). $help}"

apksigner=$(ls -d "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -n 1)

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
(umask 077 && printf '%s' "$KEYSTORE_BASE64" | tr -d '[:space:]' | base64 -d > "$work/key.p12")
# Spaces or new lines picked up around the password while copying are not part of it.
KEYSTORE_PASSWORD=${KEYSTORE_PASSWORD#"${KEYSTORE_PASSWORD%%[![:space:]]*}"}
KEYSTORE_PASSWORD=${KEYSTORE_PASSWORD%"${KEYSTORE_PASSWORD##*[![:space:]]}"}
export KEYSTORE_PASSWORD

"$apksigner" sign --ks "$work/key.p12" --ks-type PKCS12 --ks-key-alias fdx \
    --ks-pass env:KEYSTORE_PASSWORD --key-pass env:KEYSTORE_PASSWORD \
    --out "$work/signed.apk" "$unsigned"

report=$("$apksigner" verify --verbose --print-certs "$work/signed.apk")
actual=$(awk '/certificate SHA-256 digest/ && !seen { print $NF; seen = 1 }' <<< "$report")
expected=$(tr -d '[:space:]' < "$expected_file")
if [ "$actual" != "$expected" ]; then
    echo "Refusing to release: this is not the FDX signing key." >&2
    echo "  expected $expected" >&2
    echo "  got      $actual" >&2
    exit 1
fi

# Android 11 and newer require signature scheme v2 or later for apps like this one.
grep '^Verified using' <<< "$report"
if ! grep -qE '^Verified using v(2|3) scheme.*: true' <<< "$report"; then
    echo "Refusing to release: no v2 or v3 signature." >&2
    exit 1
fi

cp "$work/signed.apk" "$signed"
echo "Signed. Certificate SHA-256: $actual"
