# Changelog — TurboFFMPEG (nom provisoire)

## [0.1.0] — non publié
### Ajouté
- Moteur FFmpeg complet (conversion audio/vidéo, presets, codecs, bitrate, CRF)
- Gestion des sous-titres : ajout soft (MKV/WebM), incrustation hard (hardsub .srt/.ass/.vtt), suppression (-sn), extraction
- Outils : fusion, GIF, extraire audio, redimensionner, accélérer/rallonger, hash, gzip
- 11 thèmes : Turquoise (défaut), Sombre, Noir, Océan, Forêt, coucher/va de soleil, Rubis, Ambre, Lavande + Personnalisable enregistrable
- File d'attente avec progression réelle (parsing time= de FFmpeg)
- Paramètres réels persistés (QSettings) + disclaimer légal + page À propos (crédits)
- CLI headless multi-arch (Docker, RPi sans écran)
- Packaging : .deb, .rpm, AppImage, install.sh, installeur Windows Inno Setup, GitHub Actions Releases
