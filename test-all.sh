#!/bin/sh
# Runs every test: backend (domain, JSON, HTTP API), frontend (typecheck, component tests,
# production build, bundle scan for hardcoded data) and the end-to-end browser test.
cd "$(dirname "$0")" || exit 1
status=0
echo "=== Backend ===";  (cd backend && ./test.sh) || status=1
echo; echo "=== Frontend: typecheck, component tests, build ==="
(cd frontend && npx tsc -b && npx vitest run && npx vite build) || status=1
echo; echo "=== Bundle contains no hardcoded career data ==="
for s in "Backend Engineer" "Summer of Code" "sqlbolt.com" "Programming foundations"; do
  if grep -q "$s" frontend/dist/assets/*.js; then echo "  FAIL  bundle contains '$s'"; status=1; else echo "  PASS  bundle has no '$s'"; fi
done
echo; echo "=== End-to-end in Chrome against the running Java API ==="
python3 e2e/flow_test.py || status=1
exit $status
