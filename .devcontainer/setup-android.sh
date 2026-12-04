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

echo "==> Installing platform + build-tools (compileSdk 37)"
# If AGP ever asks for a different build-tools version, the first build error
# will name it — install exactly that version and re-run this script.
"$SDKMANAGER" "platform-tools" "platforms;android-37" "build-tools;37.0.0"

echo "==> Toolchain ready:"
java -version
echo "==> Installed SDK packages (relevant):"
"$SDKMANAGER" --list 2>/dev/null | grep -E "platforms;android-37|build-tools;37" || true