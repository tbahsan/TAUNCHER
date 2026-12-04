#!/usr/bin/env bash
#
# One-time Android SDK setup for Codespaces / dev containers (PROJECT.md row 33).
# Idempotent: safe to re-run — it skips anything already installed.
#
# HONEST NOTE: the command-line-tools build number below is pinned because
# Google publishes no stable "latest" download URL. If it ever 404s, grab the
# current one from https://developer.android.com/studio (Command line tools
# only) and update CMDLINE_TOOLS_BUILD.
set -euo pipefail

SDK_ROOT="${ANDROID_HOME:-$HOME/android-sdk}"
CMDLINE_TOOLS_BUILD=11076708 # cmdline-tools 12.0 — fine for accepting licenses and installing newer platforms

echo "==> Installing Android SDK into $SDK_ROOT"
mkdir -p "$SDK_ROOT/cmdline-tools"
SDKMANAGER="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"

if [ ! -x "$SDKMANAGER" ]; then
    # unzip is usually present; install it only if missing (needs sudo, which
    # dev container users have passwordless).
    command -v unzip >/dev/null 2>&1 || {
        sudo apt-get update -qq
        sudo apt-get install -y -qq unzip
    }
    TMP="$(mktemp -d)"
    curl -fsSLo "$TMP/cmdtools.zip" \
        "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS_BUILD}_latest.zip"
    unzip -q "$TMP/cmdtools.zip" -d "$TMP"
    mv "$TMP/cmdline-tools" "$SDK_ROOT/cmdline-tools/latest"
    rm -rf "$TMP"
fi

echo "==> Accepting SDK licenses"
yes | "$SDKMANAGER" --licenses >/dev/null

echo "==> Installing platform + build-tools"
# NOTE: API 37 platforms publish as minor revisions (android-37.0/.1/.2) —
# the bare "platforms;android-37" package does NOT exist. AGP 9 maps
# compileSdk=37 + compileSdkMinor=2 to android-37.2; build-tools 36.0.0 is
# what AGP 9.5.3 selects. AGP auto-installs anything else it needs, given
# accepted licenses and network.
"$SDKMANAGER" "platform-tools" "platforms;android-37.2" "build-tools;36.0.0"

echo "==> Toolchain ready:"
java -version
echo "==> Installed SDK packages (relevant):"
"$SDKMANAGER" --list 2>/dev/null | grep -E "platforms;android-37|build-tools;36" || true