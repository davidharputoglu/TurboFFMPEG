# Installation — Linux

## Debian / Ubuntu / Mint / Pop!_OS (.deb)
```bash
sudo apt install ./TurboFFMPEG_x.y.z_amd64.deb     # ou armhf/arm64 pour RPi
```

## Fedora / openSUSE / RHEL (.rpm)
```bash
sudo dnf install ./TurboFFMPEG-x.y.z.aarch64.rpm    # ou x86_64
```

## AppImage (toutes distributions)
```bash
chmod +x TurboFFMPEG-x.y.z.AppImage && ./TurboFFMPEG-x.y.z.AppImage
```
Sur certaines distros : `sudo apt install libfuse2`.

## Script d'installation (.sh) — toutes distros
```bash
curl -fsSL https://raw.githubusercontent.com/VOTRE_COMPTE/TurboFFMPEG/main/packaging/install.sh | bash
```
Le script crée un venv Python, installe les dépendances, l'icône et le lanceur .desktop.

## Depuis le code source
```bash
sudo apt install ffmpeg python3-venv        # ou dnf install ffmpeg python3
git clone https://github.com/VOTRE_COMPTE/TurboFFMPEG.git
cd TurboFFMPEG && python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt && python main.py
```

## Flatpak / Snap (prévus plus tard)
Manifestes à générer via `flatpak-builder` ; le paquet étant PyQt6, l'empaquetage est directif.
