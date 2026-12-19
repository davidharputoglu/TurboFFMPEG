#!/bin/sh
# TurboFFMPEG - installation en une commande (Linux x86_64 et ARM64)
#
# Utilisation :
#   curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh
#
# Options (apres le pipe) :
#   curl ... | sh -s -- [option]
#   --deb             installer le paquet .deb (Debian, Ubuntu, Mint...)
#   --rpm             installer le paquet .rpm (Fedora, RHEL...)
#   --appimage [DIR]  telecharger l'AppImage dans DIR (defaut : ~/.local/bin)
#   --portable [DIR]  version portable dans DIR (defaut : ./TurboFFMPEG-<version>-portable)
#   --dir DIR         dossier d'installation du paquet autonome
#                     (defaut : ~/.local/share/TurboFFMPEG)
#   --no-shortcuts    ne pas creer le lanceur ni l'entree de menu
#   --run             lancer l'application apres l'installation
#   --version X.Y.Z   installer une version precise (defaut : derniere version)
#   --help            afficher cette aide
#
# Auteur : David HARPUTOGLU - kasparof57@gmail.com
# Developpe avec l'aide d'une intelligence artificielle (IA). Licence AGPL-3.0.

set -eu

REPO="davidharputoglu/TurboFFMPEG"
RAW="https://raw.githubusercontent.com/${REPO}/main"
RELEASES="https://github.com/${REPO}/releases/download"

MODE="sh"
VERSION="${TURBOFFMPEG_VERSION:-}"
DEST=""
DEST_SET="no"
PORTABLE="no"
NO_SHORTCUTS="no"
DO_RUN="no"

say() {
  printf '%s\n' "$*"
}

die() {
  printf 'Erreur : %s\n' "$*" >&2
  exit 1
}

usage() {
  cat <<'EOF'
TurboFFMPEG - installation en une commande (Linux x86_64 et ARM64)
  --deb             installer le paquet .deb (Debian, Ubuntu, Mint...)
  --rpm             installer le paquet .rpm (Fedora, RHEL...)
  --appimage [DIR]  telecharger l'AppImage dans DIR (defaut : ~/.local/bin)
  --portable [DIR]  version portable dans DIR (defaut : ./TurboFFMPEG-<version>-portable)
  --dir DIR         dossier d'installation du paquet autonome
                    (defaut : ~/.local/share/TurboFFMPEG)
  --no-shortcuts    ne pas creer le lanceur ni l'entree de menu
  --run             lancer l'application apres l'installation
  --version X.Y.Z   installer une version precise (defaut : derniere version)
  --help            afficher cette aide

Exemple : curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --deb
EOF
}

while [ $# -gt 0 ]; do
  case "$1" in
    --deb)
      MODE="deb"
      ;;
    --rpm)
      MODE="rpm"
      ;;
    --appimage)
      MODE="appimage"
      if [ $# -gt 1 ] && [ "${2#--}" = "$2" ]; then
        DEST="$2"
        DEST_SET="yes"
        shift
      fi
      ;;
    --portable)
      MODE="sh"
      PORTABLE="yes"
      if [ $# -gt 1 ] && [ "${2#--}" = "$2" ]; then
        DEST="$2"
        DEST_SET="yes"
        shift
      fi
      ;;
    --dir)
      shift
      [ $# -gt 0 ] || die "Option --dir : dossier manquant."
      DEST="$1"
      DEST_SET="yes"
      ;;
    --dir=*)
      DEST="${1#--dir=}"
      DEST_SET="yes"
      ;;
    --no-shortcuts)
      NO_SHORTCUTS="yes"
      ;;
    --run)
      DO_RUN="yes"
      ;;
    --version)
      shift
      [ $# -gt 0 ] || die "Option --version : numero de version manquant."
      VERSION="$1"
      ;;
    --version=*)
      VERSION="${1#--version=}"
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      die "Option inconnue : $1 (essayez --help)."
      ;;
  esac
  shift
done

need() {
  command -v "$1" >/dev/null 2>&1
}

fetch() {
  if need curl; then
    curl -fsSL --retry 3 "$1"
  elif need wget; then
    wget -qO- "$1"
  else
    die "curl ou wget est requis pour telecharger TurboFFMPEG."
  fi
}

download() {
  if need curl; then
    curl -fL --retry 3 --progress-bar -o "$2" "$1"
  else
    wget -q --show-progress -O "$2" "$1"
  fi
}

OS=$(uname -s 2>/dev/null || echo unknown)
if [ "$OS" != "Linux" ]; then
  die "Ce script installe TurboFFMPEG sous Linux. Sur Windows, utilisez install.ps1 ou le fichier setup.exe. Sur macOS, aucune archive n'est fournie pour le moment."
fi

MACHINE=$(uname -m 2>/dev/null || echo unknown)
case "$MACHINE" in
  x86_64|amd64)
    ARCH="x86_64"
    DEBARCH="amd64"
    RPMARCH="x86_64"
    ;;
  aarch64|arm64)
    ARCH="aarch64"
    DEBARCH="arm64"
    RPMARCH="aarch64"
    ;;
  *)
    die "Architecture non prise en charge : $MACHINE (seules x86_64 et ARM64 sont fournies)."
    ;;
esac

if [ -z "$VERSION" ]; then
  VERSION=$(fetch "$RAW/VERSION" 2>/dev/null | tr -d '[:space:]' || true)
fi
case "$VERSION" in
  ''|*[!0-9.]*)
    die "Impossible de determiner la version a installer. Utilisez --version 0.1.1."
    ;;
esac

say "TurboFFMPEG ${VERSION} - installation (${OS} ${ARCH})"

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT INT TERM

# Verifie le fichier telecharge avec SHA256SUMS de la Release GitHub.
verify() {
  file="$1"
  name="$2"
  need sha256sum || return 0
  sums=$(fetch "$RELEASES/v${VERSION}/SHA256SUMS" 2>/dev/null || true)
  [ -n "$sums" ] || return 0
  expected=$(printf '%s\n' "$sums" | awk -v n="$name" '$2 == n || $2 == "*" n {print $1; exit}')
  [ -n "$expected" ] || return 0
  actual=$(sha256sum "$file" | awk '{print $1}')
  [ "$actual" = "$expected" ] || die "Somme SHA256 incorrecte pour ${name}. Telechargement interrompu."
  say "Somme SHA256 verifiee."
}

download_asset() {
  asset="$1"
  url="$RELEASES/v${VERSION}/${asset}"
  say "Telechargement de ${asset}..."
  download "$url" "$TMP/$asset" || die "Telechargement impossible : ${url}"
  verify "$TMP/$asset" "$asset"
}

case "$MODE" in
  sh)
    asset="turboffmpeg-${VERSION}-linux-${ARCH}.sh"
    download_asset "$asset"

    set -- "$TMP/$asset"
    if [ "$PORTABLE" = "yes" ]; then
      set -- "$@" --portable
      if [ "$DEST_SET" = "yes" ]; then
        set -- "$@" "$DEST"
      fi
    elif [ "$DEST_SET" = "yes" ]; then
      set -- "$@" --dir "$DEST"
    fi
    [ "$NO_SHORTCUTS" = "yes" ] && set -- "$@" --no-shortcuts
    [ "$DO_RUN" = "yes" ] && set -- "$@" --run
    sh "$@"
    ;;
  deb)
    asset="turboffmpeg_${VERSION}_${DEBARCH}.deb"
    download_asset "$asset"
    if need apt-get; then
      if [ "$(id -u)" = "0" ]; then
        apt-get install -y "$TMP/$asset"
      elif need sudo; then
        sudo apt-get install -y "$TMP/$asset"
      else
        die "Droits administrateur requis. Relancez avec sudo ou installez le fichier .deb manuellement."
      fi
    elif need dpkg; then
      if [ "$(id -u)" = "0" ]; then
        dpkg -i "$TMP/$asset"
      elif need sudo; then
        sudo dpkg -i "$TMP/$asset"
      else
        die "Droits administrateur requis. Relancez avec sudo ou installez le fichier .deb manuellement."
      fi
    else
      die "apt-get ou dpkg est introuvable. Utilisez l'installation par defaut (sans --deb)."
    fi
    say "TurboFFMPEG ${VERSION} est installe. Lancez : turboffmpeg"
    ;;
  rpm)
    asset="turboffmpeg-${VERSION}-1.${RPMARCH}.rpm"
    download_asset "$asset"
    if need dnf; then
      if [ "$(id -u)" = "0" ]; then
        dnf install -y "$TMP/$asset"
      elif need sudo; then
        sudo dnf install -y "$TMP/$asset"
      else
        die "Droits administrateur requis. Relancez avec sudo ou installez le fichier .rpm manuellement."
      fi
    elif need rpm; then
      if [ "$(id -u)" = "0" ]; then
        rpm -Uvh "$TMP/$asset"
      elif need sudo; then
        sudo rpm -Uvh "$TMP/$asset"
      else
        die "Droits administrateur requis. Relancez avec sudo ou installez le fichier .rpm manuellement."
      fi
    else
      die "dnf ou rpm est introuvable. Utilisez l'installation par defaut (sans --rpm)."
    fi
    say "TurboFFMPEG ${VERSION} est installe. Lancez : turboffmpeg"
    ;;
  appimage)
    asset="TurboFFMPEG-${VERSION}-linux-${ARCH}.AppImage"
    download_asset "$asset"
    target="${DEST:-$HOME/.local/bin}"
    mkdir -p "$target"
    cp "$TMP/$asset" "$target/TurboFFMPEG.AppImage"
    chmod +x "$target/TurboFFMPEG.AppImage"
    say "TurboFFMPEG ${VERSION} est installe : $target/TurboFFMPEG.AppImage"
    say "Lancez : $target/TurboFFMPEG.AppImage"
    ;;
esac

if ! need ffmpeg; then
  say "Remarque : FFmpeg n'est pas detecte dans le PATH. Installez-le (par exemple : sudo apt install ffmpeg) ou indiquez son chemin dans les reglages de l'application."
fi
say "TurboFFMPEG est encore en developpement : certaines fonctions peuvent changer."
