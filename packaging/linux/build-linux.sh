#!/usr/bin/env bash
# Construit tous les paquets Linux : jar unique (application + installateur), image applicative,
# .deb, .rpm (si rpmbuild est present), .AppImage, .tar.gz portable, .sh autonome,
# archives sources et sommes SHA256.
# Usage : packaging/linux/build-linux.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"

VERSION="$(tr -d '[:space:]' < VERSION)"
ARCH="$(uname -m)"
case "$ARCH" in
  x86_64|amd64)  DEB_ARCH="amd64" ;;
  aarch64|arm64) DEB_ARCH="arm64" ;;
  *) echo "Architecture non prise en charge : $ARCH"; exit 1 ;;
esac

if ! command -v mvn >/dev/null 2>&1; then
  echo "Maven (mvn) introuvable. Installez Maven 3.9+."
  exit 1
fi
if ! command -v jpackage >/dev/null 2>&1; then
  echo "jpackage introuvable. Utilisez un JDK 21 (JAVA_HOME/bin dans le PATH)."
  exit 1
fi

DIST="$ROOT/dist"
STAGE="$ROOT/.packaging-staging"
mkdir -p "$DIST"
rm -rf "$STAGE" "$ROOT/target/dist-staging"
mkdir -p "$STAGE/jpackage" "$STAGE/jpackage-input"
cp README.md NOTICE LICENSE "$STAGE/jpackage-input/"

# JavaFX 21.0.5 n'a pas de paquets linux-aarch64 sur Maven Central ; 21.0.1 en fournit.
JAVAFX_VERSION=""
if [ "$ARCH" = "aarch64" ] || [ "$ARCH" = "arm64" ]; then
  JAVAFX_VERSION="-Djavafx.version=21.0.1"
fi

echo "[1/8] Construction de l'application"
mvn -q clean package $JAVAFX_VERSION

echo "[2/8] Construction du jar unique (application + installateur)"
mvn -q -f installer/pom.xml clean package

echo "[3/8] Image applicative jpackage"
cp "target/turboffmpeg-${VERSION}-app.jar" "$STAGE/jpackage-input/"
jpackage --type app-image \
  --name TurboFFMPEG \
  --app-version "$VERSION" \
  --input "$STAGE/jpackage-input" \
  --main-jar "turboffmpeg-${VERSION}-app.jar" \
  --main-class fr.turboffmpeg.Launcher \
  --add-modules java.desktop,java.logging,java.xml,java.net.http,jdk.crypto.ec,jdk.charsets,jdk.unsupported,jdk.localedata \
  --java-options "-Dfile.encoding=UTF-8" \
  --icon packaging/icons/turboffmpeg.png \
  --dest "$STAGE/jpackage" >/dev/null
APP="$STAGE/jpackage/TurboFFMPEG"
cp packaging/icons/turboffmpeg.png "$APP/lib/turboffmpeg.png"

# Copie des artefacts simples (suffixe d'architecture pour les machines non x86_64)
JAR_SUFFIX=""
if [ "$ARCH" != "x86_64" ]; then
  JAR_SUFFIX="-linux-${ARCH}"
fi
cp "installer/target/turboffmpeg-installer-${VERSION}.jar" "$DIST/turboffmpeg-${VERSION}${JAR_SUFFIX}.jar"

echo "[4/8] Paquet portable .tar.gz"
PORT_ROOT="$STAGE/portable"
PORT_DIR="$PORT_ROOT/TurboFFMPEG-${VERSION}-linux-${ARCH}"
mkdir -p "$PORT_DIR"
cp -a "$APP"/. "$PORT_DIR"/
mkdir -p "$PORT_DIR/lib/app"
printf 'TurboFFMPEG portable mode\n' > "$PORT_DIR/lib/app/portable.txt"
cat > "$PORT_DIR/LISEZMOI.txt" <<EOF
TurboFFMPEG ${VERSION} (Linux ${ARCH}, portable)
Lancement : ./bin/TurboFFMPEG
Les reglages, themes et le chemin FFmpeg restent dans lib/app/data.
FFmpeg doit etre installe sur le systeme ou place dans lib/app/ffmpeg/.
EOF
cp README.md NOTICE LICENSE "$PORT_DIR"/
tar -C "$PORT_ROOT" -czf "$DIST/turboffmpeg-${VERSION}-linux-${ARCH}.tar.gz" "TurboFFMPEG-${VERSION}-linux-${ARCH}"

echo "[5/8] Paquet .deb"
DEBTREE="$STAGE/deb/turboffmpeg_${VERSION}_${DEB_ARCH}"
mkdir -p "$DEBTREE/DEBIAN" "$DEBTREE/opt/turboffmpeg" "$DEBTREE/usr/bin" \
  "$DEBTREE/usr/share/applications" "$DEBTREE/usr/share/icons/hicolor/256x256/apps" \
  "$DEBTREE/usr/share/doc/turboffmpeg"
cp -a "$APP"/. "$DEBTREE/opt/turboffmpeg/"
rm -f "$DEBTREE/opt/turboffmpeg/lib/app/portable.txt"
ln -s /opt/turboffmpeg/bin/TurboFFMPEG "$DEBTREE/usr/bin/turboffmpeg"
cp packaging/icons/turboffmpeg.png "$DEBTREE/usr/share/icons/hicolor/256x256/apps/turboffmpeg.png"
cat > "$DEBTREE/usr/share/applications/turboffmpeg.desktop" <<'EOF'
[Desktop Entry]
Type=Application
Name=TurboFFMPEG
Comment=Interface graphique pour FFmpeg
Exec=/opt/turboffmpeg/bin/TurboFFMPEG
Icon=turboffmpeg
Terminal=false
Categories=AudioVideo;Video;Audio;
EOF
cp README.md LICENSE NOTICE "$DEBTREE/usr/share/doc/turboffmpeg/"
cat > "$DEBTREE/usr/share/doc/turboffmpeg/copyright" <<EOF
TurboFFMPEG ${VERSION}
Auteur : David HARPUTOGLU <kasparof57@gmail.com>
Developpe avec l'aide d'une intelligence artificielle.
Licence : GNU Affero General Public License v3 (AGPL-3.0), voir /usr/share/doc/turboffmpeg/LICENSE.
EOF
SIZE_KB="$(du -sk "$DEBTREE/opt/turboffmpeg" | cut -f1)"
cat > "$DEBTREE/DEBIAN/control" <<EOF
Package: turboffmpeg
Version: ${VERSION}
Section: video
Priority: optional
Architecture: ${DEB_ARCH}
Maintainer: David HARPUTOGLU <kasparof57@gmail.com>
Installed-Size: ${SIZE_KB}
Recommends: ffmpeg
Depends: libgtk-3-0 | libgtk-3-0t64, libasound2 | libasound2t64, libx11-6, libxxf86vm1, libxtst6, libxi6, libxrender1, libgl1
Homepage: https://github.com/davidharputoglu/TurboFFMPEG
Description: Interface graphique moderne pour FFmpeg
 Convertir, couper, traiter l'audio et gerer les sous-titres avec FFmpeg.
 Interface en 19 langues, themes multiples, suivi de progression.
EOF
(cd "$DEBTREE" && find . -type f ! -path './DEBIAN/*' | sed 's|^\./||' | LC_ALL=C sort | xargs md5sum) \
  > "$DEBTREE/DEBIAN/md5sums"
chmod 0644 "$DEBTREE/DEBIAN/control" "$DEBTREE/DEBIAN/md5sums"
dpkg-deb --build --root-owner-group "$DEBTREE" "$DIST/turboffmpeg_${VERSION}_${DEB_ARCH}.deb" >/dev/null

echo "[6/8] Paquet .rpm"
if command -v rpmbuild >/dev/null 2>&1; then
  packaging/linux/build-rpm.sh
else
  echo "    rpmbuild introuvable : .rpm non construit ici."
  echo "    Le spec est pret : packaging/linux/rpm/turboffmpeg.spec (script : packaging/linux/build-rpm.sh)."
fi

echo "[7/8] .AppImage et .sh autonome"
APPDIR="$STAGE/TurboFFMPEG.AppDir"
mkdir -p "$APPDIR"
cp -a "$APP"/. "$APPDIR/"
cat > "$APPDIR/AppRun" <<'EOF'
#!/bin/sh
HERE="$(dirname "$(readlink -f "$0")")"
exec "$HERE/bin/TurboFFMPEG" "$@"
EOF
chmod +x "$APPDIR/AppRun"
cp packaging/icons/turboffmpeg.png "$APPDIR/turboffmpeg.png"
ln -sf turboffmpeg.png "$APPDIR/.DirIcon"
mkdir -p "$APPDIR/usr/share/icons/hicolor/256x256/apps" "$APPDIR/usr/share/applications"
cp packaging/icons/turboffmpeg.png "$APPDIR/usr/share/icons/hicolor/256x256/apps/turboffmpeg.png"
cat > "$APPDIR/turboffmpeg.desktop" <<'EOF'
[Desktop Entry]
Type=Application
Name=TurboFFMPEG
Comment=Interface graphique pour FFmpeg
Exec=AppRun
Icon=turboffmpeg
Terminal=false
Categories=AudioVideo;Video;Audio;
StartupWMClass=TurboFFMPEG
StartupNotify=true
EOF
cp "$APPDIR/turboffmpeg.desktop" "$APPDIR/usr/share/applications/turboffmpeg.desktop"
cp README.md NOTICE LICENSE "$APPDIR/"
# AppImage
TOOL="${APPIMAGETOOL:-/tmp/appimagetool-${ARCH}.AppImage}"
if [ ! -x "$TOOL" ]; then
  URL="https://github.com/AppImage/appimagetool/releases/download/continuous/appimagetool-${ARCH}.AppImage"
  curl -fsSL -o "$TOOL" "$URL" 2>/dev/null || true
  chmod +x "$TOOL" 2>/dev/null || true
fi
if [ -x "$TOOL" ] && [ -s "$TOOL" ]; then
  if ARCH="$ARCH" APPIMAGE_EXTRACT_AND_RUN=1 "$TOOL" --no-appstream "$APPDIR" \
      "$DIST/TurboFFMPEG-${VERSION}-linux-${ARCH}.AppImage" >/dev/null 2>"$STAGE/appimage.log"; then
    chmod +x "$DIST/TurboFFMPEG-${VERSION}-linux-${ARCH}.AppImage"
    echo "    AppImage OK."
  else
    echo "    appimagetool a echoue (voir $STAGE/appimage.log). AppImage non construit."
  fi
else
  echo "    appimagetool indisponible (reseau ?). AppImage non construit."
fi
# .sh autonome : script + tarball portable
PAYLOAD="$DIST/turboffmpeg-${VERSION}-linux-${ARCH}.tar.gz"
SHOUT="$DIST/turboffmpeg-${VERSION}-linux-${ARCH}.sh"
sed "s/@VERSION@/${VERSION}/g; s/@ARCH@/${ARCH}/g" packaging/linux/self-extract.sh.in > "$SHOUT"
cat "$PAYLOAD" >> "$SHOUT"
chmod +x "$SHOUT"
echo "    .sh autonome OK."

echo "[8/8] Archives sources et sommes de controle"
if [ "${TURBOFFMPEG_SKIP_SOURCE:-0}" != "1" ]; then
  SRC_NAME="turboffmpeg-${VERSION}-source"
  rm -rf "$STAGE/$SRC_NAME"
  mkdir -p "$STAGE/$SRC_NAME"
  tar -cf - \
    --exclude='./target' --exclude='./dist' --exclude='./.git' --exclude='./.packaging-staging' \
    --exclude='./installer/target' --exclude='./.idea' --exclude='./.vscode' \
    . | tar -xf - -C "$STAGE/$SRC_NAME"
  tar -C "$STAGE" -czf "$DIST/${SRC_NAME}.tar.gz" "$SRC_NAME"
  (cd "$STAGE" && zip -qr "$DIST/${SRC_NAME}.zip" "$SRC_NAME")
fi
# Sommes SHA256 de tous les fichiers produits
(cd "$DIST" && rm -f SHA256SUMS && for f in *; do
  [ -f "$f" ] || continue
  case "$f" in SHA256SUMS) continue ;; esac
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$f" >> SHA256SUMS
  else
    shasum -a 256 "$f" >> SHA256SUMS
  fi
done)

echo ""
echo "Termine. Fichiers dans dist/ :"
ls -lh "$DIST"
