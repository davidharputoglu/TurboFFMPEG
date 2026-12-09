#!/usr/bin/env bash
# =============================================================================
# TurboFFMPEG — installeur universel Linux / Raspberry Pi (ARMv7 & ARM64)
# Copyright (C) 2026 David HARPUTOGLU <kasparof57@gmail.com> — GPL-3.0
# Usage : ./install.sh          (installation système via pip + dépendances)
#         ./install.sh --user   (installation utilisateur, sans sudo)
# =============================================================================
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
APP="$HERE"
[ -d "$APP/TurboFFMPEG" ] || APP="$APP/.."

PREFIX=""
[ "${1:-}" = "--user" ] && PREFIX="--user"

echo "== TurboFFMPEG — installation =="
if command -v apt-get >/dev/null; then
  sudo apt-get update
  sudo apt-get install -y python3 python3-pip python3-venv ffmpeg \
       libegl1 libgl1 libxkbcommon0 libdbus-1-3 libfontconfig1
elif command -v dnf >/dev/null; then
  sudo dnf install -y python3 python3-pip ffmpeg qt6-qtbase
elif command -v pacman >/dev/null; then
  sudo pacman -Sy --noconfirm python python-pip ffmpeg qt6-base
else
  echo "!! Gestionnaire de paquets non reconnu ; installez python3, pip et ffmpeg manuellement."
fi

python3 -m venv "$HOME/.TurboFFMPEG-venv" 2>/dev/null || true
if [ -d "$HOME/.TurboFFMPEG-venv" ]; then
  "$HOME/.TurboFFMPEG-venv/bin/pip" install --upgrade pip
  "$HOME/.TurboFFMPEG-venv/bin/pip" install PyQt6 || "$HOME/.TurboFFMPEG-venv/bin/pip" install PyQt5
  BIN="$HOME/.TurboFFMPEG-venv/bin/python"
else
  pip install $PREFIX PyQt6 || pip install $PREFIX PyQt5
  BIN="python3"
fi

mkdir -p "$HOME/.local/bin"
cat > "$HOME/.local/bin/TurboFFMPEG" <<EOF
#!/usr/bin/env bash
exec "$BIN" "$APP/main.py" "\$@"
EOF
chmod +x "$HOME/.local/bin/TurboFFMPEG"

# Icône + raccourci bureau freedesktop
mkdir -p "$HOME/.local/share/applications" "$HOME/.local/share/icons"
cp -f "$APP/packaging/TurboFFMPEG.svg" "$HOME/.local/share/icons/" 2>/dev/null || true
cat > "$HOME/.local/share/applications/com.TurboFFMPEG.app.desktop" <<EOF
[Desktop Entry]
Name=TurboFFMPEG
Comment=Suite graphique FFmpeg par David HARPUTOGLU
Exec=$HOME/.local/bin/TurboFFMPEG
Icon=TurboFFMPEG
Type=Application
Categories=AudioVideo;Qt;
EOF

echo "✔ Installation terminée. Lancez avec : TurboFFMPEG"
