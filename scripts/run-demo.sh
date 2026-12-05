#!/bin/sh
# Run the team application with downloads kept inside this checkout.
set -eu
cd "$(dirname "$0")/.."
export MAVEN_USER_HOME="$PWD/.build/maven"
exec sh mvnw "-Dmaven.repo.local=$PWD/.build/repository" spring-boot:run \
  "-Dspring-boot.run.arguments=--server.address=127.0.0.1 --server.port=${PORT:-8081}"
