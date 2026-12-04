#!/bin/sh
#
# Gradle start up script for POSIX — Tauncher's compact wrapper launcher.
#
# Functionally the same contract as the official `gradlew` Gradle generates:
# locate a JDK, then hand control to GradleWrapperMain inside
# gradle/wrapper/gradle-wrapper.jar, which downloads and runs the Gradle
# distribution named in gradle/wrapper/gradle-wrapper.properties.
#
# HONEST NOTE: this is a compact re-implementation, not Gradle's generated
# script (which carries cygwin/msys path handling and ulimit tuning that CI
# and desktops don't need). When convenient, regenerate the official one:
#     gradle wrapper --gradle-version 9.9.3
# and commit the result — same contract, more flourishes. Windows users:
# gradlew.bat plays the same role.

set -e

# Resolve the directory this script lives in.
APP_HOME=$(cd "$(dirname "$0")" >/dev/null 2>&1 && pwd)
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$CLASSPATH" ]; then
    echo "ERROR: gradle-wrapper.jar not found at:" >&2
    echo "  $CLASSPATH" >&2
    exit 1
fi

# Locate a JDK: JAVA_HOME wins, then PATH.
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
elif command -v java >/dev/null 2>&1; then
    JAVACMD=java
else
    echo "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH." >&2
    echo "Please set the JAVA_HOME variable in your environment to match the" >&2
    echo "location of your Java installation." >&2
    exit 1
fi

exec "$JAVACMD" \
    "-Xmx64m" "-Xms64m" \
    "-Dorg.gradle.appname=gradlew" \
    -classpath "$CLASSPATH" \
    org.gradle.wrapper.GradleWrapperMain \
    "$@"