#!/usr/bin/env bash
# Installs a pinned Maestro CLI (open source, Apache-2.0) from its GitHub release into
# ~/.maestro, after checking the release's published SHA-256. No account, no Maestro Cloud.
# Usage: tools/e2e/install-maestro.sh [version]   (default below)
set -euo pipefail
VERSION="${1:-2.14.0}"
BASE="https://github.com/mobile-dev-inc/Maestro/releases/download/cli-${VERSION}"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
curl -fsSL -o "$WORK/maestro.zip" "$BASE/maestro.zip"
curl -fsSL -o "$WORK/checksums.txt" "$BASE/checksums_sha256.txt"
EXPECTED="$(grep ' maestro.zip$' "$WORK/checksums.txt" | awk '{print $1}')"
ACTUAL="$(sha256sum "$WORK/maestro.zip" | awk '{print $1}')"
if [ -z "$EXPECTED" ] || [ "$EXPECTED" != "$ACTUAL" ]; then
  echo "Checksum mismatch for maestro.zip (expected '$EXPECTED', got '$ACTUAL')" >&2
  exit 1
fi
unzip -q "$WORK/maestro.zip" -d "$WORK"
mkdir -p "$HOME/.maestro"
cp -R "$WORK/maestro/." "$HOME/.maestro/"
chmod +x "$HOME/.maestro/bin/maestro"
"$HOME/.maestro/bin/maestro" --version
