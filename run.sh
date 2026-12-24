#!/usr/bin/env bash
# Compile and run the COMSATS Lost and Found Management System (Java).
set -e
cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
  echo "JDK 17 or newer is required. Install it, then run this script again."
  exit 1
fi

mkdir -p out
find src/main -name "*.java" > /tmp/comsats-lost-and-found-sources.txt
javac -d out @/tmp/comsats-lost-and-found-sources.txt
java -cp "out:src/main/resources" com.comsats.lostandfound.Main "$@"
