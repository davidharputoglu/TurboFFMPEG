# Installation — Raspberry Pi 3 / 4 / 5 (armhf & arm64)

L'application est en Python pur + PyQt6 : elle fonctionne sur **Raspberry Pi OS (Bookworm)** 32 bits et 64 bits.
Configuration minimale : RPi 3 (1 Go RAM) — ça fonctionne, mais privilégiez des résolutions ≤720p et des presets rapides (`ultrafast`) pour le transcodage vidéo. Le RPi 4/5 avec accélération matérielle (`h264_v4l2m2m`) est recommandé pour les gros volumes.

## Méthode 1 : Paquet .deb
```bash
# 32 bits (RPi OS legacy / armhf) :
sudo apt install ./TurboFFMPEG_x.y.z_armhf.deb
# 64 bits (arm64) :
sudo apt install ./TurboFFMPEG_x.y.z_arm64.deb
```

## Méthode 2 : install.sh
```bash
curl -fsSL https://raw.githubusercontent.com/VOTRE_COMPTE/TurboFFMPEG/main/packaging/install.sh | bash
```

## Méthode 3 : manuelle
```bash
sudo apt update && sudo apt install -y ffmpeg python3 python3-venv
git clone https://github.com/VOTRE_COMPTE/TurboFFMPEG.git
cd TurboFFMPEG && python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
python main.py
```
Si PyQt6 n'est pas disponible sur votre arch (vieux RPi OS 32 bits), installez PyQt5 :
l'adaptation se fait via la variable `TURBOFFMPEG_QT=pyqt5` (à tester) ou passez par le CLI :
```bash
python cli.py convert input.mkv output.mp4 --preset fast
```

## Utilisation headless (SSH, sans écran)
Le CLI `cli.py` ne nécessite aucun serveur graphique : parfait pour un NAS RPi.
