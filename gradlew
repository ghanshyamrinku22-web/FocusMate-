#!/bin/sh
# Gradle Wrapper entry script for FocusMate
set -e
APP_HOME=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ ! -f "$CLASSPATH" ]; then
  echo "gradle-wrapper.jar not found; run 'gradle wrapper --gradle-version 8.9' first." >&2
  exit 1
fi
exec java -Xmx64m -Xms64m -Dorg.gradle.appname=gradlew -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
