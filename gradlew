#!/bin/sh
# Kira Gradle Wrapper launcher.
# The wrapper JAR is generated in CI with `gradle wrapper` or by running `gradle wrapper` once locally.
set -eu

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$CLASSPATH" ]; then
    echo "Gradle wrapper JAR not found: $CLASSPATH" >&2
    echo "Run 'gradle wrapper --gradle-version 8.9' to generate it, or use the GitHub Actions workflow." >&2
    exit 1
fi

exec java -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
