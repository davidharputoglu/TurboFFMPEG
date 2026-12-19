# Packaging TurboFFMPEG 0.1.10

Ce dossier contient les recettes de construction pour chaque cible.
Prérequis communs : JDK 21 (avec `jpackage` et `jlink`), Maven 3.9+, et pour le `.rpm` ou le `.exe`, l'outil système décrit plus bas.
La version reste 0.1.10 (fichier `VERSION` à la racine).

## Linux (`packaging/linux/build-linux.sh`)

Construit dans `dist/` :

- `turboffmpeg-0.1.10.jar` : jar unique (application + installateur, personnalisé ou portable, 19 langues, Java 21 requis).
- `turboffmpeg-0.1.10-linux-<arch>.tar.gz` : version portable avec runtime Java inclus (pas besoin de Java).
- `turboffmpeg_0.1.10_<arch>.deb` : paquet Debian/Ubuntu (amd64 ou arm64).
- `TurboFFMPEG-0.1.10-linux-<arch>.AppImage` : image unique pour toutes les distributions (télécharge `appimagetool` si absent).
- `turboffmpeg-0.1.10-linux-<arch>.sh` : paquet autonome (installe dans `~/.local/share/TurboFFMPEG` ou en portable avec `--portable`).
- `turboffmpeg-0.1.10-source.tar.gz` et `.zip` : code source.
- `SHA256SUMS` : sommes de tous les fichiers de `dist/`.

Le script nettoie et reconstruit le dossier temporaire `.packaging-staging/`.

### Paquet .rpm

`build-linux.sh` appelle `packaging/linux/build-rpm.sh` si `rpmbuild` est présent. Sinon, sur Fedora/RHEL :

```bash
sudo dnf install rpm-build
packaging/linux/build-linux.sh
```

Le spec utilisé est `packaging/linux/rpm/turboffmpeg.spec` (installe dans `/opt/turboffmpeg`, `/usr/bin/turboffmpeg`, menu et icône).

## Windows (`packaging/windows/build-windows.bat`)

À lancer sur Windows (PowerShell 5+, JDK 21, Maven). Produit dans `dist\` :

- `turboffmpeg-0.1.10-windows-x64.jar` : jar unique (application + installateur, personnalisé ou portable, 19 langues, Java 21 requis).
- `TurboFFMPEG-0.1.10-windows-x64-portable.zip` : application avec runtime Java inclus, sans installation. Le fichier `app\portable.txt` garde les réglages dans le dossier.
- `TurboFFMPEG-0.1.10-windows-x64-setup.exe` : installateur classique (choix du dossier, raccourci bureau, menu Démarrer), avec runtime Java inclus. Demande le **WiX Toolset v3** (`candle.exe` et `light.exe` dans le PATH) : https://github.com/wixtoolset/wix3/releases ou `winget install WiXToolset.WiXToolset`. Sans WiX, le `.exe` est sauté avec un message.
- `turboffmpeg-0.1.10-source.zip` et `SHA256SUMS`.

L'archive `.jar` Windows peut aussi être construite depuis Linux : `mvn -DskipTests -Djavafx.platform=win package`. Un exemplaire est fourni dans `dist/turboffmpeg-0.1.10-windows-x64.jar`.

## Docker (`packaging/docker/`)

```bash
packaging/docker/build-image.sh        # construit turboffmpeg:0.1.10
```

ou avec Docker Compose (compatible Portainer) :

```bash
cd packaging/docker
docker compose up -d --build
```

L'image démarre `Xvfb`, `fluxbox`, `x11vnc` et l'application. Voir `Dockerfile` et `entrypoint.sh`.

- `VNC=1` (défaut) : VNC sur le port 5900, sans mot de passe sauf si `VNC_PASSWORD` est défini.
- `VNC=0` : pas de VNC ; fournir le socket X11 (`-v /tmp/.X11-unix:/tmp/.X11-unix -e DISPLAY=$DISPLAY`).
- `WEB=1` : mode serveur web, sans écran ni VNC. Le port 8080 est exposé (`WEB_PORT` pour le changer) :

```bash
docker run -d --name turboffmpeg -p 8080:8080 -e WEB=1 \
  -v turboffmpeg-config:/home/turbo/.turboffmpeg -v "$PWD/media:/media" turboffmpeg:0.1.10
```

  Ouvrir ensuite `http://localhost:8080` dans un navigateur. Le mode web se lance aussi avec `--web` (et `--port N`) en ligne de commande.
- Volume `/home/turbo/.turboffmpeg` : réglages et thèmes.
- Volume `/media` : dossier de travail (vidéos).
- ffmpeg est installé dans l'image.

## Raspberry Pi / ARM (`packaging/raspberry-pi/build-pi.sh`)

- Sur **Raspberry Pi OS 64 bits** (Pi 3, Pi 4, Pi 5) ou un serveur ARM64 : le script lance `packaging/linux/build-linux.sh` et produit un `.deb arm64`, un `.tar.gz` et un `.sh` portables. Installer avec `sudo apt install ./dist/turboffmpeg_0.1.10_arm64.deb`, ou décompresser l'archive.
- Sur un système **32 bits** (`armv7l`) : JavaFX ne fournit pas de paquet armhf pour le bureau. Le script s'arrête avec les solutions (système 64 bits sur le Pi 3, `.deb` arm64, ou Docker sur une autre machine).
- Le paquet ARM64 demande les bibliothèques système indiquées dans `DEBIAN/control` (GTK 3, X11, ALSA) et recommande `ffmpeg`.

## Construction automatique par GitHub Actions

Le fichier `.github/workflows/build.yml` construit tout sur les machines GitHub :

- `linux-x64` (ubuntu-24.04) : `packaging/linux/build-linux.sh` avec `rpm` installé → `.deb`, `.rpm`, `.AppImage`, `.sh`, `.tar.gz`, jar unique, sources.
- `linux-arm64` (ubuntu-24.04-arm) : `packaging/raspberry-pi/build-pi.sh` → paquets ARM64.
- `windows-x64` (windows-latest) : WiX installé si besoin, puis `packaging/windows/build-windows.ps1` → `.exe`, `.zip` portable, `.jar`.
- `docker` : construit l'image et la pousse sur `ghcr.io/<proprietaire>/turboffmpeg:0.1.10` et `:latest`.
- `release` : sur un tag `v*` (ex. `v0.1.10`), télécharge tous les artefacts, ajoute `SHA256SUMS` et crée une Release GitHub avec tous les fichiers.

Les artefacts de chaque exécution se téléchargent dans l'onglet **Actions** du dépôt. Pour créer une Release :

```bash
git tag v0.1.10
git push origin v0.1.10
```

En local, `TURBOFFMPEG_SKIP_SOURCE=1` évite de recréer les archives sources (les jobs ARM et Windows l'utilisent).

## Variables pratiques

- `JAVA_HOME` : JDK 21 utilisé par Maven et `jpackage`.
- `APPIMAGETOOL` : chemin vers `appimagetool` si vous l'avez déjà téléchargé.
- `MVN` : commande Maven personnalisée.
- `TURBOFFMPEG_SKIP_SOURCE=1` : ne pas créer les archives sources.
