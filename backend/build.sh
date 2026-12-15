#!/bin/sh
# Compiles the Vector API from source and packages vector-api.jar. Needs JDK 17+.
set -e
cd "$(dirname "$0")"
rm -rf out/classes && mkdir -p out/classes
javac --release 17 -encoding UTF-8 -d out/classes $(find src/main/java -name "*.java")
cp -R src/main/resources/. out/classes/
jar cfe vector-api.jar com.vector.api.ApiServer -C out/classes .
echo "Built vector-api.jar"
