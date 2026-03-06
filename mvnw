#!/usr/bin/env sh
set -e
if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi
if ! command -v java >/dev/null 2>&1; then
  echo "Java not found. Please install a JDK (17+)." >&2
  exit 1
fi
MAVEN_VERSION=3.9.6
MAVEN_DIR=".mvn/apache-maven-${MAVEN_VERSION}"
if [ ! -x "${MAVEN_DIR}/bin/mvn" ]; then
  echo "Downloading Maven ${MAVEN_VERSION}..."
  mkdir -p .mvn
  URL="https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz"
  TMP_TGZ="/tmp/maven-${MAVEN_VERSION}.tar.gz"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL -o "${TMP_TGZ}" "${URL}"
  elif command -v wget >/dev/null 2>&1; then
    wget -q -O "${TMP_TGZ}" "${URL}"
  else
    echo "curl or wget required to download Maven. Install one or provide mvn on PATH." >&2
    exit 1
  fi
  tar -xzf "${TMP_TGZ}" -C .mvn
  rm -f "${TMP_TGZ}"
fi
exec "${MAVEN_DIR}/bin/mvn" "$@"
