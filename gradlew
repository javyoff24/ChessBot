#!/bin/sh
# Bootstrap fallback; generate the standard wrapper JAR with 'gradle wrapper' when Gradle is installed.
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
if command -v gradle >/dev/null 2>&1; then exec gradle "$@"; fi
echo "Gradle is not installed. Install Gradle 8.11.1, then run: gradle wrapper" >&2
exit 127
