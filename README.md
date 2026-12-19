# TurboFFMPEG

<img src="packaging/icons/turboffmpeg.png" alt="Logo TurboFFMPEG" width="96" height="96">

Application graphique de bureau pour FFmpeg. Elle transforme les commandes FFmpeg en formulaires simples, avec suivi de progression et journal.

## Version

Version actuelle : **0.1.1** (voir le fichier `VERSION`).
La version reste sur 0.1.1 jusqu'à nouvel ordre explicite de l'auteur.

## Crédits

- **Auteur** : David HARPUTOGLU
- **Contact** : kasparof57@gmail.com
- **Développement** : avec l'aide d'une intelligence artificielle (IA).

## Fonctions

- **Convertir** : conteneur (mp4, mkv, webm, mov, avi, m4v, ts, flv, 3gp, wmv, mpg, gif, ogg, opus, mp3, wav, flac, m4a, wma, aiff), codec vidéo (copie, H.264, H.265, VP9, AV1, Theora, WMV, MPEG-2), qualité CRF, résolution, images par seconde, codec et débit audio (AAC, MP3, Opus, Vorbis, WMA, MP2, FLAC, PCM), copie des sous-titres. Les menus de codecs s’adaptent au conteneur choisi.
- **Couper** : début et durée, coupe rapide sans réencodage ou coupe précise avec réencodage.
- **Audio** : extraire l'audio (mp3, wav, flac, aac, opus, ogg, wma, aiff), normaliser le volume avec `loudnorm`, remplacer la bande son d'une vidéo.
- **Sous-titres** : ajouter une piste intégrée (mkv, mp4), brûler les sous-titres dans l'image, extraire une piste vers un fichier `.srt`, retirer les sous-titres.
- **Thèmes** : Principal, Turquoise, Aigue-marine, Sombre, Noir, Océan, Forêt, plus création de thèmes personnalisés.
- **Langues (19)** : français, anglais, portugais, espagnol, italien, arabe, turc, azéri, kazakh, ouzbek, turkmène, kirghize, tatar, bachkir, ouïghour, tatar de Crimée, karakalpak, tchouvache, sakha. L'arabe et l'ouïghour s'affichent de droite à gauche. Chaque langue a un drapeau dans le sélecteur de langue.
- **Traitement par lots** : file d’attente de plusieurs fichiers convertis à la suite avec les mêmes réglages.
- **Glisser-déposer** : déposer un fichier sur la fenêtre pour remplir directement le formulaire.
- **Compression par taille cible** : entrer une taille maximale en Mo ; le débit vidéo est calculé d’après la durée du fichier.
- **Préréglages enregistrés** : garder ses réglages préférés (format, codecs, qualité, filtres) et les réappliquer en un clic.
- **Encodage matériel** : détection de NVIDIA, Intel, AMD et Apple, avec retour automatique au processeur si l’encodeur matériel échoue.
- **Fiche média enrichie** : format, taille, débit, pistes audio et sous-titres, avec une miniature de la vidéo.
- **Filtres d’amélioration** : rotation, rognage, netteté, réduction du bruit et stabilisation.
- **File d’attente avec pause, reprise et arrêt** : mettre en pause, reprendre ou arrêter la conversion en cours.
- **Sons discrets** : courts sons au démarrage, à la fin, en cas d’erreur, de pause, de reprise ou d’annulation. Ils se coupent dans les réglages.
- **Mises à jour** : vérification de la dernière version et lien de téléchargement dans l’application.
- **Mode serveur web** : utiliser l’application depuis un navigateur (Docker et Raspberry Pi), avec `--web` en ligne de commande ou `WEB=1` dans Docker.
- **Moteur** : suivi de progression, bouton Annuler, journal des messages FFmpeg, affichage de la commande complète, analyse des fichiers avec `ffprobe`.

## Prérequis

- **Java 21** pour les versions `.jar` (JDK pour compiler).
- **FFmpeg et ffprobe** sur la machine, ou fournis avec l'installateur.
- Pour les paquets Linux et l'installateur `.exe` Windows, un système d'affichage normal (bureau) et les bibliothèques graphiques standard.

L'application cherche FFmpeg dans cet ordre :

1. Chemin choisi dans le bouton « Réglages FFmpeg ».
2. Variable d'environnement `TURBOFFMPEG_FFMPEG`.
3. Dossier `ffmpeg` de l'application (fichiers `ffmpeg` ou `ffmpeg.exe`).
4. Dossiers du `PATH`.

## Paquets et distributions

Le dossier `dist/` contient les fichiers construits pour la version 0.1.1 (Linux x64 et Windows). Le détail des commandes est dans [packaging/README.md](packaging/README.md).

| Cible | Fichier | État |
| --- | --- | --- |
| Linux x64 | `turboffmpeg_0.1.1_amd64.deb` | Construit |
| Linux x64 | `TurboFFMPEG-0.1.1-linux-x86_64.AppImage` | Construit |
| Linux x64 | `turboffmpeg-0.1.1-linux-x86_64.sh` (autonome) | Construit |
| Linux x64 | `turboffmpeg-0.1.1-linux-x86_64.tar.gz` (portable) | Construit |
| Linux x64 | `turboffmpeg-0.1.1.jar` (application + installateur, Java 21 requis) | Construit |
| Windows x64 | `turboffmpeg-0.1.1-windows-x64.jar` (application + installateur, Java 21 requis) | Construit |
| Windows x64 | installation `.exe` + portable `.zip` sans Java | Script prêt (`packaging/windows/build-windows.ps1`), à lancer sur Windows avec JDK 21 et WiX |
| Linux ARM64 / Raspberry Pi 3 (64 bits) | `.deb` arm64, `.tar.gz`, `.sh` | Script prêt (`packaging/raspberry-pi/build-pi.sh`), à lancer sur la machine ARM64 |
| Linux RPM | `.rpm` | Spec et script prêts (`packaging/linux/build-rpm.sh`), à lancer sur une machine avec `rpmbuild` |
| Docker | image `turboffmpeg:0.1.1` | `Dockerfile`, `docker-compose.yml`, script prêt (`packaging/docker/build-image.sh`), à construire avec Docker |
| Source | `turboffmpeg-0.1.1-source.tar.gz` et `.zip` | Construits |

Chaque fichier de `dist/` a sa somme SHA256 dans `dist/SHA256SUMS`.

### Construction automatique par GitHub

Le workflow [.github/workflows/build.yml](.github/workflows/build.yml) construit ces fichiers sur les machines GitHub à chaque envoi sur `main` :

- **Linux x64** : `.deb`, `.rpm`, `.AppImage`, `.sh`, `.tar.gz`, jar unique, archives sources.
- **Linux ARM64** (Raspberry Pi 64 bits) : `.deb`, `.AppImage`, `.sh`, `.tar.gz`, jar unique.
- **Windows x64** : `.exe` d'installation, `.zip` portable sans Java, jar unique.
- **Docker** : image poussée sur `ghcr.io/davidharputoglu/turboffmpeg:0.1.1` et `:latest`.

Les fichiers sont téléchargeables dans l'onglet **Actions** (artefacts de l'exécution). Pour créer une **Release GitHub** avec tous les fichiers, envoyer un tag `v0.1.1` :

```bash
./build.sh
git tag v0.1.1
git push origin v0.1.1
```

L'image Docker se lance aussi directement : `docker run -d --name turboffmpeg -p 5900:5900 ghcr.io/davidharputoglu/turboffmpeg:0.1.1`.

### Linux (Debian, Ubuntu, Mint...)

```bash
sudo apt install ./turboffmpeg_0.1.1_amd64.deb
turboffmpeg
```

Le paquet installe l'application dans `/opt/turboffmpeg`, la commande `turboffmpeg`, l'entrée de menu et l'icône. Recommande `ffmpeg`.

### Linux (toutes distributions) : .sh autonome

```bash
# Installation dans ~/.local/share/TurboFFMPEG (lanceur : ~/.local/bin/turboffmpeg)
./turboffmpeg-0.1.1-linux-x86_64.sh

# Version portable dans un dossier
./turboffmpeg-0.1.1-linux-x86_64.sh --portable /chemin/clé-usb/TurboFFMPEG

# Autres options
./turboffmpeg-0.1.1-linux-x86_64.sh --help
./turboffmpeg-0.1.1-linux-x86_64.sh --uninstall
```

### AppImage

```bash
chmod +x TurboFFMPEG-0.1.1-linux-x86_64.AppImage
./TurboFFMPEG-0.1.1-linux-x86_64.AppImage
```

### Archive portable .tar.gz

Décompresser le fichier, puis lancer `bin/TurboFFMPEG`. Les réglages restent dans `lib/app/data`.

### Windows

- Fichier `turboffmpeg-0.1.1-windows-x64.jar` : jar unique (application + installateur, Java 21). Lancé seul, il ouvre l'installateur (installation personnalisée ou version portable, choix de la langue).
- Pour l'installation `.exe` et le `.zip` portable **sans Java**, builder sur Windows : `packaging\windows\build-windows.bat`. Le `.exe` demande le JDK 21 et le WiX Toolset (gratuit). Voir [packaging/README.md](packaging/README.md).

### Docker (Portainer, Compose et dérivés)

```bash
packaging/docker/build-image.sh
docker run -d --name turboffmpeg -p 5900:5900 \
  -v turboffmpeg-config:/home/turbo/.turboffmpeg \
  -v "$PWD/media:/media" turboffmpeg:0.1.1
```

L'image démarre par défaut un écran virtuel (Xvfb), un serveur VNC sur le port 5900 et l'application. Connectez un client VNC sur `localhost:5900`. Options : `VNC_PASSWORD`, `SCREEN`, `VNC=0` avec accès par socket X11 (`-v /tmp/.X11-unix:/tmp/.X11-unix -e DISPLAY=$DISPLAY`).

Mode serveur web (sans VNC, pratique pour Docker et Raspberry Pi) :

```bash
docker run -d --name turboffmpeg -p 8080:8080 -e WEB=1 \
  -v turboffmpeg-config:/home/turbo/.turboffmpeg \
  -v "$PWD/media:/media" ghcr.io/davidharputoglu/turboffmpeg:0.1.1
```

Ouvrez ensuite `http://localhost:8080`. Le port se change avec `-e WEB_PORT=9000` (adaptez alors `-p`). En ligne de commande, le mode web se lance avec `java -jar turboffmpeg-0.1.1.jar --web --port 8080`. Un `packaging/docker/docker-compose.yml` est fourni pour Portainer (pile Compose), avec les ports 5900 et 8080 ; mettez `WEB: "1"` pour le mode web.

### Raspberry Pi 3 et ARM

- **Raspberry Pi 3 avec Raspberry Pi OS 64 bits** (ou Pi 4, Pi 5, serveur ARM64) : lancer `packaging/raspberry-pi/build-pi.sh` sur la machine. Il construit le `.deb` arm64, l'archive portable et le `.sh`. Puis `sudo apt install ./turboffmpeg_0.1.1_arm64.deb`.
- **Raspberry Pi 3 en 32 bits** : JavaFX n'a pas de paquet officiel armhf pour le bureau. Utilisez un système 64 bits sur le Pi 3 (compatible, mais 1 Go de RAM : l'application est légère) ou l'image Docker sur une autre machine.

## Construire

```bash
./build.sh        # application + installateur Java
build.bat         # Windows
packaging/linux/build-linux.sh   # tous les paquets Linux
```

Produit notamment le jar unique `installer/target/turboffmpeg-installer-0.1.jar` (application + installateur, JavaFX inclus, pour le système courant). `target/turboffmpeg-0.1.1-app.jar` reste l'archive interne de l'application, utilisée pour jpackage et Docker.

L'archive de l'application contient les fichiers JavaFX du système où elle est construite. Pour Windows, construisez sur Windows ou utilisez `-Djavafx.platform=win` pour l'archive `.jar` seule.

## Lancer sans installateur

```bash
mvn javafx:run
```

Ou depuis un IDE, lancez la classe `fr.turboffmpeg.Launcher` (ou `fr.turboffmpeg.App`).

## Compiler et tester

```bash
mvn test
mvn -f installer/pom.xml package
```

Les tests du moteur réel utilisent FFmpeg si vous donnez son chemin :

```bash
mvn test -Dtest.ffmpeg=/chemin/vers/ffmpeg
```

Ils génèrent une petite vidéo de test, puis vérifient : conversion, découpe, extraction et normalisation audio, remplacement audio, ajout, gravure, extraction et retrait de sous-titres, progression et annulation.

Les tests de l'installateur vérifient l'installation personnalisée, la version portable, les lanceurs, les raccourcis, le fichier de langue, le refus d'un dossier non vide et la présence de l'application dans l'installateur.

## Structure du projet

```
pom.xml
build.sh, build.bat, VERSION, NOTICE
src/main/java/fr/turboffmpeg/
  App.java                 point d'entrée JavaFX
  Launcher.java            point d'entrée sans module (et option --web)
  Version.java             version 0.1.1 (ne pas modifier sans ordre)
  config/AppConfig.java    réglages (mode normal ou portable) et langue
  i18n/I18n.java, Flags.java  textes et drapeaux des 19 langues
  engine/                  recherche FFmpeg, ffprobe, commandes, progression, filtres, mises à jour
  web/                     serveur web intégré (option --web)
  theme/                   thèmes fournis et personnalisés
  ui/MainView.java         interface, pages, thèmes, exécution
src/main/resources/app.css, i18n/, flags/
installer/                 installateur Java (Swing) : pom.xml, ffmpeg/, src/
packaging/
  icons/turboffmpeg.png    icône, logo et favicon de l'application
  icons/turboffmpeg.ico    icône Windows multi-tailles (raccourcis et jpackage)
  linux/                   build-linux.sh, build-rpm.sh, rpm/turboffmpeg.spec, self-extract.sh.in
  windows/                 build-windows.bat, build-windows.ps1
  docker/                  Dockerfile, entrypoint.sh, docker-compose.yml, build-image.sh
  raspberry-pi/            build-pi.sh
tools/                     GenerateFlags.java, GenerateIcon.java, GenerateIco.java
dist/                      paquets construits et SHA256SUMS
```

## Sécurité

Les commandes sont construites sous forme de liste d'arguments. Aucun texte n'est découpé ni passé par un shell. Les temps sont validés avant le lancement.

## Feuille de route

- Autres fonctions FFmpeg : filtres d'amélioration (netteté, débruitage, couleurs, stabilisation), traitement par lots, presets enregistrés, métadonnées, GIF et images.
- Mode serveur web pour Docker et Raspberry Pi 32 bits.

## Licence

GNU Affero General Public License v3 (AGPL-3.0). Voir `LICENSE` et `NOTICE`.

La boîte « À propos » et l'écran affiché au premier lancement rappellent le copyright,
l'absence de garantie et la licence, avec un lien vers le texte de la licence et vers le code source.
Les fichiers `LICENSE` et `NOTICE` sont inclus dans chaque paquet et dans l'archive de l'application.

Copyright (C) 2026 David HARPUTOGLU — kasparof57@gmail.com
