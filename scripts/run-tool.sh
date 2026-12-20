#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
case "${1:-}" in
  DBTest|AdminBootstrap|DelhiMetroSeed|Main) tool=$1 ;;
  *) echo "Choose DBTest, AdminBootstrap, DelhiMetroSeed or Main" >&2; exit 2 ;;
esac
: "${METROMIND_DB_URL:?Set METROMIND_DB_URL as described in README.md}"
: "${METROMIND_DB_USER:?Set METROMIND_DB_USER as described in README.md}"
: "${METROMIND_DB_PASSWORD?Set METROMIND_DB_PASSWORD as described in README.md}"
mvn -q compile org.apache.maven.plugins:maven-dependency-plugin:3.8.1:build-classpath \
  -DincludeScope=runtime -Dmdep.outputFile=target/runtime-classpath.txt
exec java -Duser.timezone=Asia/Kolkata -cp "target/classes:$(cat target/runtime-classpath.txt)" "com.metromind.$tool"
