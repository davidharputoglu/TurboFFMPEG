#!/bin/sh
# TurboFFMPEG - installation en une commande (Linux x86_64 et ARM64)
#
# Utilisation :
#   curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh
#
# Le script detecte la distribution et l'architecture, puis propose un choix :
#   - Debian et derives (Ubuntu, Mint, Raspberry Pi OS, ...) : .deb, AppImage ou code source
#   - Red Hat et derives (Fedora, Rocky, ...) : .rpm, AppImage ou code source
#   - Autres distributions : AppImage ou code source
#   - ARM 32 bits (Raspberry Pi 2/3 en 32 bits) : code source uniquement
# x86_64 et ARM64 (Raspberry Pi 3/4/5 en 64 bits, serveurs ARM64) sont pris en charge.
# Sans terminal interactif, le choix recommande est utilise.
#
# Options (apres le pipe) :
#   curl ... | sh -s -- [option]
#   --deb             installer le paquet .deb (Debian, Ubuntu, Mint...)
#   --rpm             installer le paquet .rpm (Fedora, RHEL...)
#   --appimage [DIR]  telecharger l'AppImage dans DIR (defaut : ~/.local/bin)
#   --source [DIR]    extraire le code source dans DIR (defaut : dossier courant)
#   --portable [DIR]  version portable dans DIR (defaut : ./TurboFFMPEG-<version>-portable)
#   --sh              paquet autonome .sh, sans question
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

MODE=""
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
Le script detecte la distribution et l'architecture, puis propose un choix :
  Debian/Ubuntu/Mint/Raspberry Pi OS : .deb, AppImage ou code source
  Fedora/RHEL                        : .rpm, AppImage ou code source
  Autres                             : AppImage ou code source
  ARM 32 bits (Raspberry Pi 2/3)     : code source uniquement

Options :
  --deb             installer le paquet .deb
  --rpm             installer le paquet .rpm
  --appimage [DIR]  telecharger l'AppImage dans DIR (defaut : ~/.local/bin)
  --source [DIR]    extraire le code source dans DIR (defaut : dossier courant)
  --portable [DIR]  version portable dans DIR
  --sh              paquet autonome .sh, sans question
  --dir DIR         dossier d'installation du paquet autonome
  --no-shortcuts    ne pas creer le lanceur ni l'entree de menu
  --run             lancer l'application apres l'installation
  --version X.Y.Z   installer une version precise
  --help            afficher cette aide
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
    --source)
      MODE="source"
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
    --sh)
      MODE="sh"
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

MACHINE="${TURBOFFMPEG_ARCH:-$(uname -m 2>/dev/null || echo unknown)}"
ARM32="no"
case "$MACHINE" in
  x86_64|amd64)
    ARCH="x86_64"
    DEBARCH="amd64"
    RPMARCH="x86_64"
    ARCH_LABEL="x86_64 (64 bits)"
    ;;
  aarch64|arm64)
    ARCH="aarch64"
    DEBARCH="arm64"
    RPMARCH="aarch64"
    ARCH_LABEL="ARM64 (aarch64, 64 bits)"
    ;;
  armv7l|armv8l|armhf|arm)
    ARCH="armhf"
    DEBARCH="armhf"
    RPMARCH="armv7hl"
    ARCH_LABEL="ARM 32 bits (armv7l)"
    ARM32="yes"
    ;;
  *)
    die "Architecture non prise en charge : $MACHINE (seules x86_64, ARM64 et ARM 32 bits sont reconnues)."
    ;;
esac

# Modele de Raspberry Pi, si disponible.
PI_MODEL=""
for model_file in /proc/device-tree/model /sys/firmware/devicetree/base/model; do
  if [ -r "$model_file" ]; then
    PI_MODEL=$(tr -d '\000' < "$model_file" 2>/dev/null || true)
    [ -n "$PI_MODEL" ] && break
  fi
done

# ------------------------------------------------------------------
# Detection de la distribution
# ------------------------------------------------------------------

os_field() {
  sed -n "s/^$1=//p" /etc/os-release 2>/dev/null | head -n 1 | tr -d '"' | tr -d "'"
}

DISTRO_ID=$(os_field ID | tr 'A-Z' 'a-z')
DISTRO_LIKE=$(os_field ID_LIKE | tr 'A-Z' 'a-z')
DISTRO_NAME=$(os_field PRETTY_NAME)
[ -n "$DISTRO_NAME" ] || DISTRO_NAME="${DISTRO_ID:-Linux}"

FAMILY="other"
case " ${DISTRO_ID} ${DISTRO_LIKE} " in
  *" debian "*|*" ubuntu "*|*" linuxmint "*|*" raspbian "*|*" kali "*|*" pop "*|*" elementary "*|*" devuan "*|*" zorin "*|*" mx "*|*" neon "*|*" parrot "*|*" deepin "*|*" trisquel "*|*" bodhi "*)
    FAMILY="debian"
    ;;
  *" rhel "*|*" fedora "*|*" centos "*|*" rocky "*|*" almalinux "*|*" ol "*|*" oracle "*|*" amzn "*|*" scientific "*|*" mageia "*|*" opensuse "*|*" suse "*|*" sles "*|*" nobara "*|*" ultramarine "*|*" circle "*)
    FAMILY="rhel"
    ;;
esac
if [ "$FAMILY" = "other" ]; then
  if need apt-get; then
    FAMILY="debian"
  elif need dnf || need yum; then
    FAMILY="rhel"
  fi
fi

if [ -n "${TURBOFFMPEG_FAMILY:-}" ]; then
  FAMILY="$TURBOFFMPEG_FAMILY"
fi

case "$FAMILY" in
  debian) FAMILY_LABEL="Debian et derives" ;;
  rhel) FAMILY_LABEL="Red Hat et derives" ;;
  *) FAMILY_LABEL="autre distribution" ;;
esac
say "Distribution detectee : ${DISTRO_NAME} (${FAMILY_LABEL})"
say "Architecture detectee : ${ARCH_LABEL}"
case "$PI_MODEL" in
  *[Rr]aspberry*) say "Raspberry Pi detecte : ${PI_MODEL}" ;;
esac

# Paquets disponibles selon l'architecture.
if [ "$ARM32" = "yes" ]; then
  case "$MODE" in
    ""|source)
      ;;
    *)
      die "Aucun paquet de type ${MODE} n'est fourni pour ARM 32 bits (Raspberry Pi 2/3 en 32 bits). Installez un systeme 64 bits (Raspberry Pi OS 64 bits, compatible avec le Pi 3) ou relancez avec --source pour obtenir le code source."
      ;;
  esac
fi

# ------------------------------------------------------------------
# Choix du type d'installation
# ------------------------------------------------------------------

can_ask() {
  [ -t 0 ] && return 0
  (exec 3</dev/tty) 2>/dev/null
}

ask() {
  prompt="$1"
  ANSWER=""
  if [ -t 0 ]; then
    printf '%s' "$prompt"
    IFS= read -r ANSWER || ANSWER=""
  else
    printf '%s' "$prompt" > /dev/tty
    IFS= read -r ANSWER < /dev/tty || ANSWER=""
  fi
}

no_arm32_packages() {
  say "Aucun paquet prebuilt n'est fourni pour ARM 32 bits (Raspberry Pi 2/3 en 32 bits)."
  say "Solutions :"
  say "  - Installer Raspberry Pi OS 64 bits (compatible avec le Raspberry Pi 3), puis relancer cette commande."
  say "  - Utiliser l'image Docker en mode web sur une autre machine."
  say "  - Relancer avec --source pour telecharger le code source."
}

choose_mode() {
  if [ "$ARM32" = "yes" ]; then
    default_mode="source"
    default_label="code source"
    menu_text="1) Code source (recommande)
2) Quitter"
    if ! can_ask; then
      MODE="$default_mode"
      say "Aucun terminal interactif : choix par defaut (${default_label})."
      return 0
    fi
    while :; do
      say "Type d'installation (ARM 32 bits : seul le code source est fourni) :"
      printf '%s\n' "$menu_text"
      ask "Votre choix [1] : "
      answer="$ANSWER"
      [ -n "$answer" ] || answer="1"
      case "$answer" in
        1|source) MODE="source"; return 0 ;;
        2|quitter|q) no_arm32_packages; exit 0 ;;
        *) say "Choix invalide. Repondez par un numero du menu." ;;
      esac
    done
  fi

  if [ "$FAMILY" = "debian" ]; then
    default_mode="deb"
    default_label="paquet .deb"
    menu_text="1) Paquet .deb (recommande)
2) AppImage
3) Code source"
  elif [ "$FAMILY" = "rhel" ]; then
    default_mode="rpm"
    default_label="paquet .rpm"
    menu_text="1) Paquet .rpm (recommande)
2) AppImage
3) Code source"
  else
    default_mode="appimage"
    default_label="AppImage"
    menu_text="1) AppImage (recommande)
2) Code source"
  fi

  if ! can_ask; then
    MODE="$default_mode"
    say "Aucun terminal interactif : choix par defaut (${default_label}). Utilisez --deb, --rpm, --appimage ou --source pour choisir."
    return 0
  fi

  while :; do
    say "Type d'installation :"
    printf '%s\n' "$menu_text"
    ask "Votre choix [1] : "
    answer="$ANSWER"
    [ -n "$answer" ] || answer="1"
    case "$FAMILY:$answer" in
      debian:1|debian:deb) MODE="deb"; return 0 ;;
      debian:2|debian:appimage) MODE="appimage"; return 0 ;;
      debian:3|debian:source) MODE="source"; return 0 ;;
      rhel:1|rhel:rpm) MODE="rpm"; return 0 ;;
      rhel:2|rhel:appimage) MODE="appimage"; return 0 ;;
      rhel:3|rhel:source) MODE="source"; return 0 ;;
      other:1|other:appimage) MODE="appimage"; return 0 ;;
      other:2|other:source) MODE="source"; return 0 ;;
      *) say "Choix invalide. Repondez par un numero du menu." ;;
    esac
  done
}

if [ -z "$MODE" ]; then
  choose_mode
fi

if [ -z "$VERSION" ]; then
  VERSION=$(fetch "$RAW/VERSION" 2>/dev/null | tr -d '[:space:]' || true)
fi
case "$VERSION" in
  ''|*[!0-9.]*)
    die "Impossible de determiner la version a installer. Utilisez --version 0.1.11."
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
      die "apt-get ou dpkg est introuvable. Utilisez --appimage ou --source."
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
      die "dnf ou rpm est introuvable. Utilisez --appimage ou --source."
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
  source)
    asset="turboffmpeg-${VERSION}-source.tar.gz"
    download_asset "$asset"
    target="${DEST:-$PWD}"
    mkdir -p "$target"
    say "Extraction du code source dans ${target}..."
    tar -xzf "$TMP/$asset" -C "$target" || die "Extraction impossible."
    srcdir="$target/turboffmpeg-${VERSION}-source"
    say "Code source extrait dans : $srcdir"
    if [ "$ARM32" = "yes" ]; then
      say "Remarque : l'application de bureau a besoin d'un systeme 64 bits (JavaFX n'existe pas pour ARM 32 bits)."
      say "Le code source est fourni pour compiler sur une machine 64 bits (x86_64 ou ARM64) ou modifier le projet."
    fi
    say ""
    say "Pour compiler et installer TurboFFMPEG depuis les sources :"
    say "  cd \"$srcdir\""
    say "  mvn test"
    say "  ./build.sh"
    say "Le jar unique est produit dans installer/target/turboffmpeg-installer-0.1.11.jar (adaptez le numero de version)."
    java_ok="no"
    if need java; then
      java_ver=$(java -version 2>&1 | head -n 1 || true)
      say "Java detecte : ${java_ver}"
      case "$java_ver" in
        *\"2[1-9]*|*\"[3-9][0-9]*) java_ok="yes" ;;
      esac
    fi
    if [ "$java_ok" = "no" ]; then
      say "Remarque : JDK 21 est requis pour compiler (paquet openjdk-21-jdk ou equivalent)."
    fi
    if ! need mvn; then
      say "Remarque : Maven 3.9+ est requis pour compiler (paquet maven ou equivalent)."
    fi
    ;;
esac

if ! need ffmpeg; then
  say "Remarque : FFmpeg n'est pas detecte dans le PATH. Installez-le (par exemple : sudo apt install ffmpeg) ou indiquez son chemin dans les reglages de l'application."
fi
say "TurboFFMPEG est encore en developpement : certaines fonctions peuvent changer."
