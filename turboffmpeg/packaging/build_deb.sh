#!/usr/bin/env bash
# =============================================================================
# TurboFFMPEG — construit le paquet .deb (amd64, armhf/RPi, arm64)
# Copyright (C) 2026 David HARPUTOGLU <kasparof57@gmail.com> — GPL-3.0
# Dépendances hôte : dpkg-dev, fakeroot (apt install dpkg-dev fakeroot)
# Usage : ./build_deb.sh [arch]   ex : ./build_deb.sh armhf
# =============================================================================
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(dirname "$HERE")"
ARCH="${1:-$(dpkg --print-architecture)}"
VERSION="1.0.0"
PKG="TurboFFMPEG_${VERSION}_${ARCH}"
BUILD="$ROOT/build/$PKG"

rm -rf "$BUILD"; mkdir -p "$BUILD/DEBIAN" \
  "$BUILD/usr/bin" "$BUILD/usr/share/applications" \
  "$BUILD/usr/share/icons/hicolor/scalable/apps" \
  "$BUILD/usr/share/TurboFFMPEG"

cp -r "$ROOT/app" "$ROOT/main.py" "$ROOT/LICENSE" "$ROOT/docs" "$ROOT/requirements.txt" \
    "$BUILD/usr/share/TurboFFMPEG/"
[ -f "$ROOT/packaging/TurboFFMPEG.svg" ] && cp "$ROOT/packaging/TurboFFMPEG.svg" \
    "$BUILD/usr/share/icons/hicolor/scalable/apps/"

cat > "$BUILD/usr/bin/TurboFFMPEG" <<'EOF'
#!/usr/bin/env bash
exec python3 /usr/share/TurboFFMPEG/main.py "$@"
EOF
chmod +x "$BUILD/usr/bin/TurboFFMPEG"

cat > "$BUILD/usr/share/applications/com.TurboFFMPEG.app.desktop" <<'EOF'
[Desktop Entry]
Name=TurboFFMPEG
GenericName=FFmpeg GUI
Comment=Suite graphique FFmpeg — conversion, sous-titres, outils
Exec=TurboFFMPEG
Icon=TurboFFMPEG
Type=Application
Categories=AudioVideo;AudioVideoEditing;Qt;
EOF

DEPENDS="python3, python3-pyqt6 | python3-pyqt5, ffmpeg"
if [ "$ARCH" = "armhf" ]; then DEPENDS="python3, python3-pyqt5, ffmpeg"; fi

cat > "$BUILD/DEBIAN/control" <<EOF
Package: TurboFFMPEG
Version: $VERSION
Section: graphics
Priority: optional
Architecture: $ARCH
Depends: $DEPENDS
Maintainer: David HARPUTOGLU <kasparof57@gmail.com>
Homepage: https://github.com/kasparof57/TurboFFMPEG
Description: Interface graphique moderne pour FFmpeg
 Suite graphique complete pour FFmpeg : conversion audio/video, ajout de
 sous-titres, decoupage, fusion, filtres, GIF, normalisation EBU R128,
 file d'attente par lots, themes personnalisables.
 Auteur : David HARPUTOGLU (avec l'aide de l'IA). Licence GPL-3.0.
EOF

cat > "$BUILD/DEBIAN/copyright" <<'EOF'
Format: https://www.debian.org/doc/packaging-manuals/copyright-format/1.0/
Upstream-Name: TurboFFMPEG
Upstream-Contact: David HARPUTOGLU <kasparof57@gmail.com>
Files: *
Copyright: 2026 David HARPUTOGLU <kasparof57@gmail.com>
License: GPL-3.0+
EOF

dpkg-deb --root-owner-group --build "$BUILD" "$ROOT/dist/${PKG}.deb"
echo "✔ Paquet créé : dist/${PKG}.deb"
