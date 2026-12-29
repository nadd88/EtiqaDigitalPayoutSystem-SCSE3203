#!/bin/sh
# Run regression tests, executable packaging and the documented static bug checks.
set -eu
cd "$(dirname "$0")/.."
export MAVEN_USER_HOME="$PWD/.build/maven"
if command -v node >/dev/null 2>&1; then
    for script in src/main/resources/static/js/*.js src/main/resources/static/vendor/*.js; do node --check "$script"; done
    node src/test/js/receipt-export.cjs
    node src/test/js/browser-record-store.cjs
else
    echo 'JavaScript syntax checks skipped: Node.js is not installed.' >&2
fi
exec sh mvnw "-Dmaven.repo.local=$PWD/.build/repository" -Pquality verify
