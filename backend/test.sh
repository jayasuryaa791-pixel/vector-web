#!/bin/sh
# Builds the API, then runs the domain, JSON and HTTP API test suites.
cd "$(dirname "$0")" || exit 1
./build.sh || exit 1
rm -rf out/test && mkdir -p out/test
javac --release 17 -encoding UTF-8 -cp out/classes -d out/test test/*.java || exit 1
status=0
for suite in DomainTests JsonTests ApiTests; do
  echo
  echo "== $suite =="
  java -cp out/classes:out/test "$suite" test-data/opportunities-template.csv || status=1
done
exit $status
