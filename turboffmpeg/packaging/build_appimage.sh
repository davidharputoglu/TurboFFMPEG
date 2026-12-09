#!/usr/bin/env bash
# =============================================================================
# TurboFFMPEG — construit l'AppImage (x86_64 / aarch64)
# Copyright (C) 2026 David HARPUTOGLU <kasparof57@gmail.com> — GPL-3.0
# Méthode : AppDir + appimage-builder (pip install appimage-builder)
# =============================================================================
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(dirname "$HERE")"
VERSION="1.0.0"
APPDIR="$ROOT/build/TurboFFMPEG.AppDir"

rm -rf "$APPDIR"; mkdir -p "$APPDIR/usr/share/TurboFFMPEG"

cp -r "$ROOT/app" "$ROOT/main.py" "$ROOT/LICENSE" "$ROOT/docs" \
    "$APPDIR/usr/share/TurboFFMPEG/"
[ -f "$HERE/TurboFFMPEG.svg" ] && cp "$HERE/TurboFFMPEG.svg" "$APPDIR/TurboFFMPEG.svg"

cat > "$APPDIR/AppRun" <<'EOF'
#!/usr/bin/env bash
SELF="$(dirname "$(readlink -f "$0")")"
exec python3 "$SELF/usr/share/TurboFFMPEG/main.py" "$@"
EOF
chmod +x "$APPDIR/AppRun"

cat > "$APPDIR/TurboFFMPEG.desktop" <<'EOF'
[Desktop Entry]
Type=Application
Name=TurboFFMPEG
Exec=TurboFFMPEG
Icon=TurboFFMPEG
Categories=AudioVideo;Qt;
EOF

# Génération via appimagetool si présent, sinon archive AppDir
if command -v appimagetool >/dev/null; then
    ARCH=$(uname -m) appimagetool "$APPDIR" "$ROOT/dist/TurboFFMPEG-$VERSION.$(uname -m).AppImage"
    echo "✔ AppImage créé dans dist/"
else
    echo "appimagetool introuvable — téléchargez-le : https://github.com/AppImage/AppImageKit/releases"
    echo "Puis : appimagetool '$APPDIR' TurboFFMPEG-$VERSION.AppImage"
fi
