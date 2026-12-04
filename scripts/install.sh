#!/bin/sh
set -eu

REPO="${SPRING_GEN_REPO:-04Himanshu/spring-gen-cli}"
URL="${SPRING_GEN_URL:-https://github.com/${REPO}/releases/latest/download/spring-gen.jar}"
TMP_JAR="$(mktemp /tmp/spring-gen.XXXXXX.jar)"

trap 'rm -f "$TMP_JAR"' EXIT

echo "Downloading spring-gen.jar from $URL..."
curl -fLo "$TMP_JAR" "$URL"

echo "Installing spring-gen globally..."
java -jar "$TMP_JAR" install
