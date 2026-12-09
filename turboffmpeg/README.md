# TurboFFMPEG

**TurboFFMPEG** est une application graphique moderne basée sur FFmpeg, offrant un accès complet aux fonctionnalités de FFmpeg : conversion audio/vidéo, ajout de sous-titres, découpage, fusion, compression, extraction, filtres vidéo/audio, normalisation, GIF animés, et bien plus.

Développée par **David HARPUTOGLU** (avec l'aide de l'IA) — contact : kasparof57@gmail.com

## Fonctionnalités principales
- Conversion universelle (MP4, MKV, AVI, MOV, WebM, MP3, FLAC, AAC, OGG, WAV…)
- Ajout / incrustation de sous-titres (internes ou brûlés)
- Découpage, fusion, extraction audio, changement de débit
- Filtres : redimensionnement, recadrage, rotation, luminosité/contraste, débruitage
- Compression avec presets (qualité/taille cible)
- Création de GIF, diaporamas, normalisation EBU R128
- Traitement par lots (file d'attente multi-fichiers)
- Interface moderne, ergonomique et professionnelle

## Thèmes
Plusieurs thèmes intégrés :
- **Turquoise** (thème principal par défaut)
- Sombre (Dark)
- Noir pur (OLED / Black)
- Bleu nuit, Violet, Forêt, Rouge rubis, Ambre, Gris ardoise
- **Personnalisable** : éditeur de palette intégré, thèmes enregistrables au format JSON (`~/.config/TurboFFMPEG/themes/`)

## Plateformes supportées
- **Windows** (installateur .exe via PyInstaller / Inno Setup)
- **Linux** : paquets **.deb**, **.rpm**, **AppImage**, script **.sh**, et code source
- **Raspberry Pi 3 minimum** (ARMv7 et ARM64)
- **Docker** : image conteneurisée + stack Portainer / Portmaster-compatible (voir `docker/`)

## Installation (depuis le code source)
```bash
git clone <repo> && cd TurboFFMPEG
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
sudo apt install ffmpeg   # requis
python main.py
```

## Licence
GPL-3.0-only. Voir `LICENSE`. Un disclaimer légal est affiché au premier lancement
et dans `docs/DISCLAIMER.md`. FFmpeg est un projet tiers sous LGPL/GPL, distribué séparément.

## Structure
```
TurboFFMPEG/
├── main.py               # point d'entrée
├── app/
│   ├── core/             # moteur ffmpeg, profils, file d'attente
│   ├── ui/               # interface PyQt6, pages, dialogues
│   └── resources/themes/ # thèmes QSS/JSON
├── packaging/            # scripts deb/rpm/appimage/sh/exe
├── docker/               # Dockerfile, compose, stack Portainer
└── docs/                 # documentation, disclaimer, licence
```

## Avertissement
Ce logiciel ne modifie pas les fichiers sources par défaut ; faites des sauvegardes.
L'auteur ne peut être tenu responsable des pertes de données (voir disclaimer).

## Documentation d'installation
- [Windows](docs/INSTALL_WINDOWS.md) · [Linux](docs/INSTALL_LINUX.md) · [Raspberry Pi](docs/INSTALL_RASPBERRY_PI.md) · [Docker / Portainer](docs/INSTALL_DOCKER.md)
- [Disclaimer](docs/DISCLAIMER.md) · [Contribuer](CONTRIBUTING.md) · [Changelog](CHANGELOG.md)

## Publication GitHub — étapes
1. Créez un dépôt public sur GitHub (le nom définitif du projet sera celui du dépôt).
2. `git init && git add -A && git commit -m "Premier commit" && git remote add origin https://github.com/VOTRE_COMPTE/NOM.git && git push -u origin main`
3. Créez un tag : `git tag v0.1.0 && git push --tags` → les **GitHub Actions** buildent automatiquement et publient dans la page Releases : installeur Windows, .deb, .rpm, AppImage, wheel RPi, code source, image Docker multi-arch (amd64/arm64/arm-v7).
4. Dans Portainer : Stacks → collez `docker/docker-compose.yml`.

> ⚠️ Nom provisoire « TurboFFMPEG » — à renommer partout (setup.py, scripts de build, workflows) dès votre choix définitif. Le script `tools/rename.sh` devra être exécuté après décision.
