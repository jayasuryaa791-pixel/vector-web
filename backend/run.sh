#!/bin/sh
# Starts the Vector API on http://127.0.0.1:8080. Optional: export VECTOR_CURATOR_TOKEN first.
cd "$(dirname "$0")" || exit 1
[ -f vector-api.jar ] || ./build.sh || exit 1
exec java -jar vector-api.jar
