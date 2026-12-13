#!/usr/bin/env bash
set -euo pipefail

# Self-hosted runners often keep a stale JAVA_HOME after a JDK upgrade.
if [[ -n "${JAVA_HOME:-}" && ! -x "$JAVA_HOME/bin/java" ]]; then
  echo "Ignoring invalid JAVA_HOME=$JAVA_HOME"
  unset JAVA_HOME
fi

if ! command -v java >/dev/null 2>&1; then
  for candidate in /usr/lib/jvm/*/bin/java /opt/java/*/bin/java "$HOME/.sdkman/candidates/java/current/bin/java"; do
    if [[ -x "$candidate" ]]; then
      export JAVA_HOME="${candidate%/bin/java}"
      export PATH="$JAVA_HOME/bin:$PATH"
      break
    fi
  done
fi

if ! command -v java >/dev/null 2>&1; then
  echo "Java is not installed or not on PATH" >&2
  exit 1
fi

java -version
exec ./mvnw -B test
