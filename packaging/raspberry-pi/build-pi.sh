#!/usr/bin/env bash
# Construit les paquets pour Raspberry Pi / ARM.
# - ARM 64 bits (aarch64) : Raspberry Pi 3 avec Raspberry Pi OS 64 bits, Pi 4, Pi 5, serveurs ARM.
#   Construit .deb arm64, .tar.gz portable, .sh autonome, .jar.
# - ARM 32 bits (armv7l / armv6l) : JavaFX n'a pas de paquet officiel armhf.
#   Utilisez un systeme 64 bits sur le Raspberry Pi 3 (compatible) ou l'image Docker.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ARCH="$(uname -m)"

case "$ARCH" in
  aarch64|arm64)
    echo "Architecture ARM 64 bits detectee : construction des paquets..."
    exec "$ROOT/packaging/linux/build-linux.sh"
    ;;
  armv7l|armv6l|arm)
    echo "Architecture 32 bits detectee ($ARCH)."
    echo "JavaFX ne fournit pas de paquet officiel armhf pour le bureau."
    echo "Solutions :"
    echo "  1. Installer un Raspberry Pi OS 64 bits (compatible Raspberry Pi 3) puis relancer ce script."
    echo "  2. Construire un .deb arm64 sur une machine arm64 (ou via Docker) et l'installer avec :"
    echo "       sudo apt install ./turboffmpeg_0.1.13_arm64.deb"
    echo "  3. Utiliser l'image Docker (packaging/docker) sur une machine plus puissante."
    exit 1
    ;;
  *)
    echo "Architecture non prise en charge : $ARCH"
    exit 1
    ;;
esac
