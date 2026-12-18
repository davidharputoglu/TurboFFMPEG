#!/usr/bin/env bash
# Construit le paquet .rpm avec rpmbuild (a lancer apres packaging/linux/build-linux.sh
# ou directement : il construit l'archive portable si elle manque).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
VERSION="$(tr -d '[:space:]' < VERSION)"
ARCH="$(uname -m)"
TARBALL="$ROOT/dist/turboffmpeg-${VERSION}-linux-${ARCH}.tar.gz"

if ! command -v rpmbuild >/dev/null 2>&1; then
  echo "rpmbuild introuvable. Sur Fedora/RHEL : sudo dnf install rpm-build."
  echo "Sur Debian/Ubuntu : sudo apt install rpm."
  exit 2
fi
if [ ! -f "$TARBALL" ]; then
  echo "Archive portable introuvable : $TARBALL"
  echo "Lancez d'abord packaging/linux/build-linux.sh."
  exit 1
fi

TOP="$(mktemp -d)"
trap 'rm -rf "$TOP"' EXIT
mkdir -p "$TOP"/{SOURCES,SPECS,BUILD,RPMS,SRPMS}
cp "$TARBALL" "$TOP/SOURCES/"
rpmbuild -bb packaging/linux/rpm/turboffmpeg.spec \
  --define "_topdir $TOP" \
  --define "version_override $VERSION" \
  --define "arch_override $ARCH" >/dev/null
find "$TOP/RPMS" -name '*.rpm' -exec cp {} "$ROOT/dist/" \;
echo "RPM cree dans dist/ :"
find "$ROOT/dist" -maxdepth 1 -name '*.rpm'
