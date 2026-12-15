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

if command -v java >/dev/null 2>&1; then
  java -version
  exec ./mvnw -B test
fi

# The self-hosted runner may have Docker but no JDK installed. Build and test
# in the same Maven image that the Dockerfile uses, so CI does not depend on
# the host's Java installation.
if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
  echo "Java is not installed on the runner; running tests in Docker"
  exec docker run --rm \
    --user "$(id -u):$(id -g)" \
    -e HOME=/tmp \
    -v "$PWD":/workspace \
    -w /workspace \
    maven:3.9-eclipse-temurin-21-alpine \
    mvn -B -Dmaven.repo.local=/tmp/maven-repo test
fi

echo "Neither Java nor a working Docker daemon is available" >&2
exit 1
