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
- **Personnalisable** : éditeur de palette intégré, thèmes enregistrables au format JSON (`~/.config/turboffmpeg/themes/`)

## Plateformes supportées
- **Windows** (installateur .exe via PyInstaller / Inno Setup)
- **Linux** : paquets **.deb**, **.rpm**, **AppImage**, script **.sh**, et code source
- **Raspberry Pi 3 minimum** (ARMv7 et ARM64)
- **Docker** : image conteneurisée + stack Portainer / Portmaster-compatible (voir `docker/`)

## Installation (depuis le code source)
```bash
git clone <repo> && cd turboffmpeg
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
turboffmpeg/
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
