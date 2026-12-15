#!/bin/sh
# Starts the Java API (http://127.0.0.1:8080) and the Vite dev server (http://localhost:5173).
# Open http://localhost:5173 in a browser. Ctrl+C stops both.
cd "$(dirname "$0")" || exit 1
[ -f backend/vector-api.jar ] || (cd backend && ./build.sh) || exit 1
[ -d frontend/node_modules ] || (cd frontend && npm install) || exit 1
(cd backend && java -jar vector-api.jar) &
API=$!
trap 'kill $API 2>/dev/null' EXIT INT TERM
cd frontend && npx vite
