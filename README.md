<p align="center">
  <img src="packaging/icons/turboffmpeg.png" alt="TurboFFMPEG logo" width="110" height="110">
</p>

<h1 align="center">TurboFFMPEG</h1>

<p align="center">
  A simple desktop application for FFmpeg: convert, trim, extract audio and manage subtitles without writing commands.
</p>

<p align="center">
  <a href="#english"><img src="src/main/resources/flags/en.png" alt="UK flag" width="20" height="15"> English</a> ·
  <a href="#français"><img src="src/main/resources/flags/fr.png" alt="Drapeau français" width="20" height="15"> Français</a> ·
  <a href="#türkçe"><img src="src/main/resources/flags/tr.png" alt="Türk bayrağı" width="20" height="15"> Türkçe</a>
</p>

<p align="center">
  <b>Available in 19 languages · Disponible en 19 langues · 19 dilde kullanılabilir</b><br>
  <img src="src/main/resources/flags/fr.png" alt="Français" width="18" height="13"> Français ·
  <img src="src/main/resources/flags/en.png" alt="English" width="18" height="13"> English ·
  <img src="src/main/resources/flags/pt.png" alt="Português" width="18" height="13"> Português ·
  <img src="src/main/resources/flags/es.png" alt="Español" width="18" height="13"> Español ·
  <img src="src/main/resources/flags/it.png" alt="Italiano" width="18" height="13"> Italiano ·
  <img src="src/main/resources/flags/ar.png" alt="العربية" width="18" height="13"> العربية ·
  <img src="src/main/resources/flags/tr.png" alt="Türkçe" width="18" height="13"> Türkçe ·
  <img src="src/main/resources/flags/az.png" alt="Azərbaycan dili" width="18" height="13"> Azərbaycan dili ·
  <img src="src/main/resources/flags/kk.png" alt="Қазақша" width="18" height="13"> Қазақша ·
  <img src="src/main/resources/flags/uz.png" alt="Oʻzbekcha" width="18" height="13"> Oʻzbekcha ·
  <img src="src/main/resources/flags/tk.png" alt="Türkmençe" width="18" height="13"> Türkmençe ·
  <img src="src/main/resources/flags/ky.png" alt="Кыргызча" width="18" height="13"> Кыргызча ·
  <img src="src/main/resources/flags/tt.png" alt="Татарча" width="18" height="13"> Татарча ·
  <img src="src/main/resources/flags/ba.png" alt="Башҡортса" width="18" height="13"> Башҡортса ·
  <img src="src/main/resources/flags/ug.png" alt="ئۇيغۇرچە" width="18" height="13"> ئۇيغۇرچە ·
  <img src="src/main/resources/flags/crh.png" alt="Qırımtatarca" width="18" height="13"> Qırımtatarca ·
  <img src="src/main/resources/flags/kaa.png" alt="Qaraqalpaqsha" width="18" height="13"> Qaraqalpaqsha ·
  <img src="src/main/resources/flags/cv.png" alt="Чӑвашла" width="18" height="13"> Чӑвашла ·
  <img src="src/main/resources/flags/sah.png" alt="Саха тыла" width="18" height="13"> Саха тыла
</p>

<p align="center">
  <b>Android (test version):</b> download the APK in the <a href="https://github.com/davidharputoglu/TurboFFMPEG/releases/download/v0.2.3/TurboFFMPEG-0.2.3-android.apk">v0.2.3 release</a> — code in <a href="android/">android/</a>, plan: <a href="docs/ANDROID.md">docs/ANDROID.md</a><br>
  <b>Android (version de test) :</b> téléchargez l’APK dans la <a href="https://github.com/davidharputoglu/TurboFFMPEG/releases/download/v0.2.3/TurboFFMPEG-0.2.3-android.apk">release v0.2.3</a> — code dans <a href="android/">android/</a>, plan : <a href="docs/ANDROID.md">docs/ANDROID.md</a><br>
  <b>Android (test sürümü):</b> APK’yı <a href="https://github.com/davidharputoglu/TurboFFMPEG/releases/download/v0.2.3/TurboFFMPEG-0.2.3-android.apk">v0.2.3 sürümünden</a> indirin — kod: <a href="android/">android/</a>, plan: <a href="docs/ANDROID.md">docs/ANDROID.md</a>
</p>

---

<a id="english" name="english"></a>

## <img src="src/main/resources/flags/en.png" alt="UK flag" width="28" height="21"> English

> **Development version.** TurboFFMPEG is still in development. Some features may change. Current version: **0.2.3**.

### Features

- **Convert**: change container, video codec, audio codec, quality (CRF), resolution, frame rate, audio bitrate and subtitle copy. The codec menus adapt to the selected container.
- **Trim**: cut a clip by start time and duration. Fast cut without re-encoding, or precise cut with re-encoding.
- **Audio**: extract audio, normalize volume with `loudnorm`, replace the audio track of a video.
- **Subtitles**: add an embedded track, burn subtitles into the image, extract a track to `.srt`, remove subtitles.
- **Batch processing**: convert many files in a row with the same settings.
- **Presets**: save your favourite settings and apply them in one click.
- **Target size compression**: enter a maximum size in MB; the video bitrate is calculated from the file duration.
- **Enhancement filters**: rotation, crop, sharpening, noise reduction and stabilization.
- **Hardware encoding**: NVIDIA, Intel, AMD and Apple detection, with automatic fallback to the CPU if the hardware encoder fails.
- **Media details**: format, size, bitrate, audio and subtitle tracks, plus a video thumbnail.
- **Pause, resume and cancel** the current job.
- **Subtle sounds** for start, done, error, pause, resume and cancel. They can be turned off in Settings.
- **Drag and drop**: drop files onto the window to fill the current page (several files for batch or subtitle mode).
- **Task queue**: while a task runs, click **Add to queue** to line up more tasks (convert, trim, audio, subtitles). They run one after another. **Cancel** stops the current task and clears the queue.
- **Output folder**: outputs are saved in the same folder as the source file by default. In Settings, you can choose a default output folder instead.
- **Themes**: the main theme is turquoise; other built-in themes and custom themes are available.
- **19 languages**: English, French, Portuguese, Spanish, Italian, Arabic, Turkish, Azerbaijani, Kazakh, Uzbek, Turkmen, Kyrgyz, Tatar, Bashkir, Uyghur, Crimean Tatar, Karakalpak, Chuvash and Sakha. Arabic and Uyghur are right-to-left.
- **Web server mode**: use the application from a browser (Docker and Raspberry Pi) with `--web` or `WEB=1` in Docker.
- **Silent automatic updates**: the application checks for a newer release at startup. On AppImage, `.sh` and portable Linux installs, the update is downloaded, verified (SHA256) and installed without any dialog; it is active at the next start. Other packages show the download dialog. This can be turned off in Settings.

### Requirements

- **FFmpeg and ffprobe** must be installed on the machine, or placed in the application `ffmpeg` folder.
- **Java 21** is required only for the `.jar` files. All other packages include their own Java runtime.
- Linux packages and the Windows installer need a normal desktop and the standard graphical libraries.

The application looks for FFmpeg in this order:

1. The path chosen in **FFmpeg settings**.
2. The `TURBOFFMPEG_FFMPEG` environment variable.
3. The `ffmpeg` folder of the application (`ffmpeg` or `ffmpeg.exe`).
4. The folders in `PATH`.

### Quick install (one command)

**Linux (x86_64, ARM64 and Raspberry Pi)**

```sh
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh
```

The script detects the Linux distribution and the architecture, and asks what to install:

| Distribution | Choices |
| --- | --- |
| Debian and derivatives (Ubuntu, Mint, Raspberry Pi OS...) | `.deb` (recommended), AppImage, source code |
| Red Hat and derivatives (Fedora, Rocky, AlmaLinux...) | `.rpm` (recommended), AppImage, source code |
| Other distributions | AppImage (recommended), source code |
| ARM 32 bits (Raspberry Pi 2/3 with a 32-bit system) | source code only |

On ARM64 (Raspberry Pi 3, 4, 5 with a 64-bit system, ARM64 servers), the script picks the `arm64` / `aarch64` files automatically. On 32-bit ARM, it offers the source code and explains the 64-bit solutions.

Then it downloads the file from GitHub Releases and checks its SHA256 sum:

- **.deb / .rpm**: installed with the system package manager (administrator password asked).
- **AppImage**: saved in `~/.local/bin/TurboFFMPEG.AppImage`, no administrator rights.
- **Source code**: extracted in the current folder, with the build instructions.
- **`.sh` package** (option `--sh`): installed in `~/.local/share/TurboFFMPEG`, command `turboffmpeg` in `~/.local/bin`, no administrator rights.

If there is no interactive terminal, the recommended choice is used. An option forces a choice:

```sh
# Debian, Ubuntu, Mint: install the .deb package
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --deb

# Fedora, RHEL: install the .rpm package
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --rpm

# Download the AppImage in ~/.local/bin
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --appimage

# Extract the source code in a folder
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --source /path/to/folder

# Standalone .sh package, no question and no administrator rights
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --sh

# Portable version in a folder
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --portable /path/to/folder

# Other options
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --help
```

**Windows (x64), PowerShell**

```powershell
irm https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.ps1 | iex
```

This downloads `TurboFFMPEG-0.2.3-windows-x64-setup.exe` from the latest release and starts the setup wizard. For the portable version without installation:

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.ps1))) -Portable
```

All files are available on the [Releases](https://github.com/davidharputoglu/TurboFFMPEG/releases/latest) page. Each file has its SHA256 sum in `SHA256SUMS`.

### Installation by file

| System | File | Installation |
| --- | --- | --- |
| Debian, Ubuntu, Mint (x64) | `turboffmpeg_0.2.3_amd64.deb` | `sudo apt install ./turboffmpeg_0.2.3_amd64.deb` then `turboffmpeg` |
| Debian, Ubuntu, Raspberry Pi OS 64-bit (ARM64) | `turboffmpeg_0.2.3_arm64.deb` | `sudo apt install ./turboffmpeg_0.2.3_arm64.deb` then `turboffmpeg` |
| Fedora, RHEL (x64) | `turboffmpeg-0.2.3-1.x86_64.rpm` | `sudo dnf install ./turboffmpeg-0.2.3-1.x86_64.rpm` then `turboffmpeg` |
| Fedora, RHEL (ARM64) | `turboffmpeg-0.2.3-1.aarch64.rpm` | `sudo dnf install ./turboffmpeg-0.2.3-1.aarch64.rpm` then `turboffmpeg` |
| Any Linux (x86_64) | `TurboFFMPEG-0.2.3-linux-x86_64.AppImage` | `chmod +x TurboFFMPEG-0.2.3-linux-x86_64.AppImage` then run it |
| Any Linux (ARM64) | `TurboFFMPEG-0.2.3-linux-aarch64.AppImage` | `chmod +x TurboFFMPEG-0.2.3-linux-aarch64.AppImage` then run it |
| Any Linux (x86_64) | `turboffmpeg-0.2.3-linux-x86_64.sh` | `./turboffmpeg-0.2.3-linux-x86_64.sh` |
| Any Linux (ARM64) | `turboffmpeg-0.2.3-linux-aarch64.sh` | `./turboffmpeg-0.2.3-linux-aarch64.sh` |
| Any Linux (x86_64) | `turboffmpeg-0.2.3-linux-x86_64.tar.gz` | Extract, then run `bin/TurboFFMPEG` |
| Any Linux (ARM64) | `turboffmpeg-0.2.3-linux-aarch64.tar.gz` | Extract, then run `bin/TurboFFMPEG` |
| All systems | `turboffmpeg-0.2.3.jar` | `java -jar turboffmpeg-0.2.3.jar` (Java 21) |
| Windows x64 | `TurboFFMPEG-0.2.3-windows-x64-setup.exe` | Run the setup wizard |
| Windows x64 | `TurboFFMPEG-0.2.3-windows-x64-portable.zip` | Extract, then run `TurboFFMPEG.exe` |
| Windows x64 | `turboffmpeg-0.2.3-windows-x64.jar` | `java -jar turboffmpeg-0.2.3-windows-x64.jar` (Java 21) |
| Docker | `ghcr.io/davidharputoglu/turboffmpeg:0.2.3` | See Docker below |
| Source | `turboffmpeg-0.2.3-source.tar.gz` / `.zip` | See Build from source below |

#### Debian / Ubuntu

```sh
curl -fLO https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/turboffmpeg_0.2.3_amd64.deb
sudo apt install ./turboffmpeg_0.2.3_amd64.deb
turboffmpeg
```

The package installs the application in `/opt/turboffmpeg`, the `turboffmpeg` command, the menu entry and the icon. It recommends `ffmpeg`.

#### Fedora / RHEL

```sh
sudo dnf install https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/turboffmpeg-0.2.3-1.x86_64.rpm
turboffmpeg
```

#### AppImage

```sh
curl -fLO https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/TurboFFMPEG-0.2.3-linux-x86_64.AppImage
chmod +x TurboFFMPEG-0.2.3-linux-x86_64.AppImage
./TurboFFMPEG-0.2.3-linux-x86_64.AppImage
```

#### Standalone `.sh` package

No administrator rights are needed. The application is installed in `~/.local/share/TurboFFMPEG` and the launcher in `~/.local/bin/turboffmpeg`.

```sh
curl -fLO https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/turboffmpeg-0.2.3-linux-x86_64.sh
chmod +x turboffmpeg-0.2.3-linux-x86_64.sh
./turboffmpeg-0.2.3-linux-x86_64.sh

# Portable version in a folder
./turboffmpeg-0.2.3-linux-x86_64.sh --portable /path/to/usb/TurboFFMPEG

# Other options
./turboffmpeg-0.2.3-linux-x86_64.sh --help
./turboffmpeg-0.2.3-linux-x86_64.sh --uninstall
```

#### Portable `.tar.gz` archive

```sh
tar -xzf turboffmpeg-0.2.3-linux-x86_64.tar.gz
./turboffmpeg-0.2.3-linux-x86_64/bin/TurboFFMPEG
```

Settings stay in the `lib/app/data` folder of the archive.

#### Java `.jar`

```sh
java -jar turboffmpeg-0.2.3.jar
```

The single jar contains the application and the installer (custom or portable installation, 19 languages). Java 21 is required.

#### Windows

- **Installer**: run `TurboFFMPEG-0.2.3-windows-x64-setup.exe` and follow the wizard (install folder, desktop shortcut, Start menu).
- **Portable**: extract `TurboFFMPEG-0.2.3-windows-x64-portable.zip` and run `TurboFFMPEG.exe`. Settings stay in the folder.
- **Java jar**: `java -jar turboffmpeg-0.2.3-windows-x64.jar` opens the installer (Java 21 required).

#### Raspberry Pi and ARM64

The `install.sh` script detects Raspberry Pi OS (Debian family) and the architecture. On 64-bit systems it offers the `.deb` arm64, the AppImage arm64 or the source code; on 32-bit systems it offers the source code and explains the solutions.

- **64-bit system** (Raspberry Pi 3, 4, 5 with Raspberry Pi OS 64-bit, or an ARM64 server): use `turboffmpeg_0.2.3_arm64.deb`, the ARM64 `.sh` package, the ARM64 AppImage, or the one-command install (it selects the `arm64` / `aarch64` files automatically).
- **32-bit system** (Raspberry Pi 2, or Raspberry Pi 3 with Raspberry Pi OS 32-bit): JavaFX has no official desktop package for 32-bit ARM. Install Raspberry Pi OS 64-bit (compatible with the Raspberry Pi 3), or run the Docker image (web mode) on another machine. The script offers the source code for these systems.

#### Docker (VNC or web mode)

```sh
docker run -d --name turboffmpeg -p 5900:5900 \
  -v turboffmpeg-config:/home/turbo/.turboffmpeg \
  -v "$PWD/media:/media" ghcr.io/davidharputoglu/turboffmpeg:0.2.3
```

The image starts a virtual screen (Xvfb), a VNC server on port 5900 and the application. Connect a VNC client to `localhost:5900`. Options: `VNC_PASSWORD`, `SCREEN`, `VNC=0` with a host X11 socket.

Web mode (browser only, no VNC):

```sh
docker run -d --name turboffmpeg -p 8080:8080 -e WEB=1 \
  -v turboffmpeg-config:/home/turbo/.turboffmpeg \
  -v "$PWD/media:/media" ghcr.io/davidharputoglu/turboffmpeg:0.2.3
```

Then open `http://localhost:8080`. Change the port with `-e WEB_PORT=9000` (and adapt `-p`). From the command line: `java -jar turboffmpeg-0.2.3.jar --web --port 8080`. A `docker-compose.yml` file is provided in `packaging/docker/` for Portainer.

### Build from source

```sh
mvn test
./build.sh        # Linux / macOS: application + Java installer
build.bat         # Windows
```

Requirements: JDK 21 and Maven 3.9+. The Linux packages are built with `packaging/linux/build-linux.sh`. Details are in [packaging/README.md](packaging/README.md).

### Security

Commands are built as argument lists. No text is split or passed through a shell. Time values are validated before a job starts.

### Credits

- **Author**: David HARPUTOGLU
- **Contact**: kasparof57@gmail.com
- **Development**: with the help of artificial intelligence (AI).

### License

GNU Affero General Public License v3 (AGPL-3.0). See `LICENSE` and `NOTICE`.

Copyright (C) 2026 David HARPUTOGLU — kasparof57@gmail.com

---

<a id="français" name="français"></a>

## <img src="src/main/resources/flags/fr.png" alt="Drapeau français" width="28" height="21"> Français

> **Version de développement.** TurboFFMPEG est encore en développement. Certaines fonctions peuvent changer. Version actuelle : **0.2.3**.

### Fonctions

- **Convertir** : changer le conteneur, le codec vidéo, le codec audio, la qualité (CRF), la résolution, les images par seconde, le débit audio et la copie des sous-titres. Les menus de codecs s’adaptent au conteneur choisi.
- **Couper** : coupe par début et durée. Coupe rapide sans réencodage, ou coupe précise avec réencodage.
- **Audio** : extraire l’audio, normaliser le volume avec `loudnorm`, remplacer la bande son d’une vidéo.
- **Sous-titres** : ajouter une piste intégrée, brûler les sous-titres dans l’image, extraire une piste vers un fichier `.srt`, retirer les sous-titres.
- **Traitement par lots** : convertir plusieurs fichiers à la suite avec les mêmes réglages.
- **Préréglages** : enregistrer ses réglages préférés et les réappliquer en un clic.
- **Compression par taille cible** : entrer une taille maximale en Mo ; le débit vidéo est calculé d’après la durée du fichier.
- **Filtres d’amélioration** : rotation, rognage, netteté, réduction du bruit et stabilisation.
- **Encodage matériel** : détection de NVIDIA, Intel, AMD et Apple, avec retour automatique au processeur si l’encodeur matériel échoue.
- **Fiche média enrichie** : format, taille, débit, pistes audio et sous-titres, avec une miniature de la vidéo.
- **Pause, reprise et annulation** de la tâche en cours.
- **Glisser-déposer** : déposer des fichiers sur la fenêtre pour remplir la page en cours (plusieurs fichiers pour les lots ou les sous-titres).
- **File d’attente de tâches** : pendant qu’une tâche tourne, le bouton devient **Ajouter à la file** pour enchaîner d’autres tâches (convertir, couper, audio, sous-titres). **Annuler** arrête la tâche en cours et vide la file.
- **Dossier de sortie** : les sorties sont enregistrées dans le dossier du fichier source par défaut. Dans les réglages, vous pouvez choisir un dossier de sortie par défaut.
- **Sons discrets** au démarrage, à la fin, en cas d’erreur, de pause, de reprise ou d’annulation. Ils se coupent dans les réglages.
- **Thèmes** : le thème principal est turquoise ; autres thèmes fournis et thèmes personnalisés.
- **19 langues** : français, anglais, portugais, espagnol, italien, arabe, turc, azéri, kazakh, ouzbek, turkmène, kirghize, tatar, bachkir, ouïghour, tatar de Crimée, karakalpak, tchouvache et sakha. L’arabe et l’ouïghour s’affichent de droite à gauche.
- **Mode serveur web** : utiliser l’application depuis un navigateur (Docker et Raspberry Pi) avec `--web` ou `WEB=1` dans Docker.
- **Mises à jour automatiques silencieuses** : l’application vérifie la dernière version au démarrage. Pour les AppImage, les installations `.sh` et les versions portables Linux, la mise à jour est téléchargée, vérifiée (SHA256) et installée sans dialogue ; elle est active au démarrage suivant. Les autres paquets affichent le dialogue de téléchargement. Ce choix se coupe dans les réglages.

### Prérequis

- **FFmpeg et ffprobe** doivent être installés sur la machine, ou placés dans le dossier `ffmpeg` de l’application.
- **Java 21** est nécessaire seulement pour les fichiers `.jar`. Tous les autres paquets incluent leur propre runtime Java.
- Les paquets Linux et l’installateur Windows demandent un bureau normal et les bibliothèques graphiques standard.

L’application cherche FFmpeg dans cet ordre :

1. Le chemin choisi dans **Réglages FFmpeg**.
2. La variable d’environnement `TURBOFFMPEG_FFMPEG`.
3. Le dossier `ffmpeg` de l’application (`ffmpeg` ou `ffmpeg.exe`).
4. Les dossiers du `PATH`.

### Installation rapide (une commande)

**Linux (x86_64, ARM64 et Raspberry Pi)**

```sh
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh
```

Le script détecte la distribution Linux et l’architecture, puis demande ce qu’il faut installer :

| Distribution | Choix proposés |
| --- | --- |
| Debian et dérivés (Ubuntu, Mint, Raspberry Pi OS...) | `.deb` (recommandé), AppImage, code source |
| Red Hat et dérivés (Fedora, Rocky, AlmaLinux...) | `.rpm` (recommandé), AppImage, code source |
| Autres distributions | AppImage (recommandé), code source |
| ARM 32 bits (Raspberry Pi 2/3 en 32 bits) | code source uniquement |

Sur ARM64 (Raspberry Pi 3, 4, 5 en 64 bits, serveurs ARM64), le script choisit automatiquement les fichiers `arm64` / `aarch64`. Sur ARM 32 bits, il propose le code source et explique les solutions en 64 bits.

Ensuite, il télécharge le fichier depuis les Releases GitHub et vérifie sa somme SHA256 :

- **.deb / .rpm** : installé avec le gestionnaire de paquets du système (mot de passe administrateur demandé).
- **AppImage** : enregistré dans `~/.local/bin/TurboFFMPEG.AppImage`, sans droit administrateur.
- **Code source** : extrait dans le dossier courant, avec les instructions de compilation.
- **Paquet `.sh`** (option `--sh`) : installé dans `~/.local/share/TurboFFMPEG`, commande `turboffmpeg` dans `~/.local/bin`, sans droit administrateur.

Sans terminal interactif, le choix recommandé est utilisé. Une option force un choix :

```sh
# Debian, Ubuntu, Mint : installer le paquet .deb
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --deb

# Fedora, RHEL : installer le paquet .rpm
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --rpm

# Télécharger l’AppImage dans ~/.local/bin
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --appimage

# Extraire le code source dans un dossier
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --source /chemin/dossier

# Paquet .sh autonome, sans question et sans droit administrateur
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --sh

# Version portable dans un dossier
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --portable /chemin/dossier

# Autres options
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --help
```

**Windows (x64), PowerShell**

```powershell
irm https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.ps1 | iex
```

Cette commande télécharge `TurboFFMPEG-0.2.3-windows-x64-setup.exe` depuis la dernière release et lance l’assistant d’installation. Pour la version portable sans installation :

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.ps1))) -Portable
```

Tous les fichiers sont disponibles sur la page [Releases](https://github.com/davidharputoglu/TurboFFMPEG/releases/latest). Chaque fichier a sa somme SHA256 dans `SHA256SUMS`.

### Installation par fichier

| Système | Fichier | Installation |
| --- | --- | --- |
| Debian, Ubuntu, Mint (x64) | `turboffmpeg_0.2.3_amd64.deb` | `sudo apt install ./turboffmpeg_0.2.3_amd64.deb` puis `turboffmpeg` |
| Debian, Ubuntu, Raspberry Pi OS 64 bits (ARM64) | `turboffmpeg_0.2.3_arm64.deb` | `sudo apt install ./turboffmpeg_0.2.3_arm64.deb` puis `turboffmpeg` |
| Fedora, RHEL (x64) | `turboffmpeg-0.2.3-1.x86_64.rpm` | `sudo dnf install ./turboffmpeg-0.2.3-1.x86_64.rpm` puis `turboffmpeg` |
| Fedora, RHEL (ARM64) | `turboffmpeg-0.2.3-1.aarch64.rpm` | `sudo dnf install ./turboffmpeg-0.2.3-1.aarch64.rpm` puis `turboffmpeg` |
| Tout Linux (x86_64) | `TurboFFMPEG-0.2.3-linux-x86_64.AppImage` | `chmod +x TurboFFMPEG-0.2.3-linux-x86_64.AppImage` puis le lancer |
| Tout Linux (ARM64) | `TurboFFMPEG-0.2.3-linux-aarch64.AppImage` | `chmod +x TurboFFMPEG-0.2.3-linux-aarch64.AppImage` puis le lancer |
| Tout Linux (x86_64) | `turboffmpeg-0.2.3-linux-x86_64.sh` | `./turboffmpeg-0.2.3-linux-x86_64.sh` |
| Tout Linux (ARM64) | `turboffmpeg-0.2.3-linux-aarch64.sh` | `./turboffmpeg-0.2.3-linux-aarch64.sh` |
| Tout Linux (x86_64) | `turboffmpeg-0.2.3-linux-x86_64.tar.gz` | Décompresser, puis lancer `bin/TurboFFMPEG` |
| Tout Linux (ARM64) | `turboffmpeg-0.2.3-linux-aarch64.tar.gz` | Décompresser, puis lancer `bin/TurboFFMPEG` |
| Tous systèmes | `turboffmpeg-0.2.3.jar` | `java -jar turboffmpeg-0.2.3.jar` (Java 21) |
| Windows x64 | `TurboFFMPEG-0.2.3-windows-x64-setup.exe` | Lancer l’assistant d’installation |
| Windows x64 | `TurboFFMPEG-0.2.3-windows-x64-portable.zip` | Décompresser, puis lancer `TurboFFMPEG.exe` |
| Windows x64 | `turboffmpeg-0.2.3-windows-x64.jar` | `java -jar turboffmpeg-0.2.3-windows-x64.jar` (Java 21) |
| Docker | `ghcr.io/davidharputoglu/turboffmpeg:0.2.3` | Voir Docker ci-dessous |
| Source | `turboffmpeg-0.2.3-source.tar.gz` / `.zip` | Voir Construire ci-dessous |

#### Debian / Ubuntu

```sh
curl -fLO https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/turboffmpeg_0.2.3_amd64.deb
sudo apt install ./turboffmpeg_0.2.3_amd64.deb
turboffmpeg
```

Le paquet installe l’application dans `/opt/turboffmpeg`, la commande `turboffmpeg`, l’entrée de menu et l’icône. Il recommande `ffmpeg`.

#### Fedora / RHEL

```sh
sudo dnf install https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/turboffmpeg-0.2.3-1.x86_64.rpm
turboffmpeg
```

#### AppImage

```sh
curl -fLO https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/TurboFFMPEG-0.2.3-linux-x86_64.AppImage
chmod +x TurboFFMPEG-0.2.3-linux-x86_64.AppImage
./TurboFFMPEG-0.2.3-linux-x86_64.AppImage
```

#### Paquet autonome `.sh`

Aucun droit administrateur n’est nécessaire. L’application est installée dans `~/.local/share/TurboFFMPEG` et le lanceur dans `~/.local/bin/turboffmpeg`.

```sh
curl -fLO https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/turboffmpeg-0.2.3-linux-x86_64.sh
chmod +x turboffmpeg-0.2.3-linux-x86_64.sh
./turboffmpeg-0.2.3-linux-x86_64.sh

# Version portable dans un dossier
./turboffmpeg-0.2.3-linux-x86_64.sh --portable /chemin/clé-usb/TurboFFMPEG

# Autres options
./turboffmpeg-0.2.3-linux-x86_64.sh --help
./turboffmpeg-0.2.3-linux-x86_64.sh --uninstall
```

#### Archive portable `.tar.gz`

```sh
tar -xzf turboffmpeg-0.2.3-linux-x86_64.tar.gz
./turboffmpeg-0.2.3-linux-x86_64/bin/TurboFFMPEG
```

Les réglages restent dans le dossier `lib/app/data` de l’archive.

#### Java `.jar`

```sh
java -jar turboffmpeg-0.2.3.jar
```

Le jar unique contient l’application et l’installateur (installation personnalisée ou portable, 19 langues). Java 21 est requis.

#### Windows

- **Installateur** : lancer `TurboFFMPEG-0.2.3-windows-x64-setup.exe` et suivre l’assistant (dossier d’installation, raccourci bureau, menu Démarrer).
- **Portable** : décompresser `TurboFFMPEG-0.2.3-windows-x64-portable.zip` et lancer `TurboFFMPEG.exe`. Les réglages restent dans le dossier.
- **Jar Java** : `java -jar turboffmpeg-0.2.3-windows-x64.jar` ouvre l’installateur (Java 21 requis).

#### Raspberry Pi et ARM64

Le script `install.sh` détecte Raspberry Pi OS (famille Debian) et l’architecture. En 64 bits, il propose le `.deb` arm64, l’AppImage arm64 ou le code source ; en 32 bits, il propose le code source et explique les solutions.

- **Système 64 bits** (Raspberry Pi 3, 4, 5 avec Raspberry Pi OS 64 bits, ou un serveur ARM64) : utiliser `turboffmpeg_0.2.3_arm64.deb`, le paquet `.sh` ARM64, l’AppImage ARM64, ou l’installation en une commande (elle choisit automatiquement les fichiers `arm64` / `aarch64`).
- **Système 32 bits** (Raspberry Pi 2, ou Raspberry Pi 3 avec Raspberry Pi OS 32 bits) : JavaFX n’a pas de paquet officiel pour le bureau ARM 32 bits. Installez Raspberry Pi OS 64 bits (compatible avec le Raspberry Pi 3), ou utilisez l’image Docker (mode web) sur une autre machine. Le script propose le code source pour ces systèmes.

#### Docker (mode VNC ou web)

```sh
docker run -d --name turboffmpeg -p 5900:5900 \
  -v turboffmpeg-config:/home/turbo/.turboffmpeg \
  -v "$PWD/media:/media" ghcr.io/davidharputoglu/turboffmpeg:0.2.3
```

L’image démarre un écran virtuel (Xvfb), un serveur VNC sur le port 5900 et l’application. Connectez un client VNC sur `localhost:5900`. Options : `VNC_PASSWORD`, `SCREEN`, `VNC=0` avec une socket X11 de l’hôte.

Mode web (navigateur seulement, sans VNC) :

```sh
docker run -d --name turboffmpeg -p 8080:8080 -e WEB=1 \
  -v turboffmpeg-config:/home/turbo/.turboffmpeg \
  -v "$PWD/media:/media" ghcr.io/davidharputoglu/turboffmpeg:0.2.3
```

Ouvrez ensuite `http://localhost:8080`. Changez le port avec `-e WEB_PORT=9000` (et adaptez `-p`). En ligne de commande : `java -jar turboffmpeg-0.2.3.jar --web --port 8080`. Un fichier `docker-compose.yml` est fourni dans `packaging/docker/` pour Portainer.

### Construire depuis les sources

```sh
mvn test
./build.sh        # Linux / macOS : application + installateur Java
build.bat         # Windows
```

Prérequis : JDK 21 et Maven 3.9+. Les paquets Linux se construisent avec `packaging/linux/build-linux.sh`. Les détails sont dans [packaging/README.md](packaging/README.md).

### Sécurité

Les commandes sont construites sous forme de liste d’arguments. Aucun texte n’est découpé ni passé par un shell. Les temps sont validés avant le lancement.

### Crédits

- **Auteur** : David HARPUTOGLU
- **Contact** : kasparof57@gmail.com
- **Développement** : avec l’aide d’une intelligence artificielle (IA).

### Licence

GNU Affero General Public License v3 (AGPL-3.0). Voir `LICENSE` et `NOTICE`.

Copyright (C) 2026 David HARPUTOGLU — kasparof57@gmail.com

---

<a id="türkçe" name="türkçe"></a>

## <img src="src/main/resources/flags/tr.png" alt="Türk bayrağı" width="28" height="21"> Türkçe

> **Geliştirme sürümü.** TurboFFMPEG hâlâ geliştirme aşamasındadır. Bazı özellikler değişebilir. Güncel sürüm: **0.2.3**.

### Özellikler

- **Dönüştür** : kapsayıcı, video kodek, ses kodek, kalite (CRF), çözünürlük, saniyedeki kare sayısı, ses bit hızı ve altyazı kopyalama. Kodek menüleri seçilen kapsayıcıya uyum sağlar.
- **Kes** : başlangıç ve süre ile kesme. Yeniden kodlamadan hızlı kesim veya yeniden kodlayarak hassas kesim.
- **Ses** : sesi çıkarma, `loudnorm` ile ses düzeyini normalleştirme, videonun ses parçasını değiştirme.
- **Altyazılar** : gömülü parça ekleme, altyazıları görüntüye gömme, bir parçayı `.srt` dosyasına çıkarma, altyazıları kaldırma.
- **Toplu işleme** : birden çok dosyayı aynı ayarlarla sırayla dönüştürme.
- **Ön ayarlar** : sık kullanılan ayarları kaydetme ve tek tıkla uygulama.
- **Hedef boyut sıkıştırma** : MB cinsinden en büyük boyutu girin; video bit hızı dosya süresine göre hesaplanır.
- **İyileştirme filtreleri** : döndürme, kırpma, netleştirme, gürültü azaltma ve sabitleme.
- **Donanım kodlama** : NVIDIA, Intel, AMD ve Apple algılama; donanım kodlayıcı başarısız olursa otomatik olarak işlemciye dönüş.
- **Ayrıntılı medya bilgisi** : biçim, boyut, bit hızı, ses ve altyazı parçaları ve video küçük resmi.
- **Geçerli görevi duraklatma, sürdürme ve iptal etme**.
- **Sürükle ve bırak** : dosyaları pencereye bırakarak geçerli sayfayı doldurun (toplu işlem veya altyazı modu için birkaç dosya).
- **Görev kuyruğu** : bir görev çalışırken düğme **Kuyruğa ekle** olur; dönüştürme, kesme, ses ve altyazı görevlerini sıraya ekleyebilirsiniz. Görevler art arda çalışır. **İptal** geçerli görevi durdurur ve kuyruğu temizler.
- **Çıktı klasörü** : çıktılar varsayılan olarak kaynak dosyanın klasörüne kaydedilir. Ayarlardan varsayılan bir çıktı klasörü seçebilirsiniz.
- **Hafif sesler** : başlangıç, bitiş, hata, duraklatma, sürdürme ve iptal için. Ayarlardan kapatılabilir.
- **Temalar** : ana tema turkuazdır; diğer hazır temalar ve özel temalar da vardır.
- **19 dil** : İngilizce, Fransızca, Portekizce, İspanyolca, İtalyanca, Arapça, Türkçe, Azerice, Kazakça, Özbekçe, Türkmence, Kırgızca, Tatarca, Başkurtça, Uygurca, Kırım Tatarcası, Karakalpakça, Çuvaşça ve Saha Türkçesi. Arapça ve Uygurca sağdan sola görüntülenir.
- **Web sunucu modu** : uygulamayı tarayıcıdan kullanma (Docker ve Raspberry Pi) için `--web` veya Docker içinde `WEB=1`.
- **Sessiz otomatik güncellemeler** : uygulama başlangıçta en son sürümü denetler. AppImage, `.sh` ve taşınabilir Linux kurulumlarında güncelleme iletişim kutusu olmadan indirilir, doğrulanır (SHA256) ve kurulur; sonraki başlatmada etkin olur. Diğer paketler indirme iletişim kutusunu gösterir. Bu seçenek ayarlardan kapatılabilir.

### Gereksinimler

- **FFmpeg ve ffprobe** bilgisayarda kurulu olmalı veya uygulamanın `ffmpeg` klasörüne konmalıdır.
- **Java 21** yalnızca `.jar` dosyaları için gereklidir. Diğer tüm paketler kendi Java çalışma ortamını içerir.
- Linux paketleri ve Windows kurulum dosyası normal bir masaüstü ve standart grafik kitaplıkları ister.

Uygulama FFmpeg’i şu sırayla arar:

1. **FFmpeg ayarları** bölümünde seçilen yol.
2. `TURBOFFMPEG_FFMPEG` ortam değişkeni.
3. Uygulamanın `ffmpeg` klasörü (`ffmpeg` veya `ffmpeg.exe`).
4. `PATH` içindeki klasörler.

### Hızlı kurulum (tek komut)

**Linux (x86_64, ARM64 ve Raspberry Pi)**

```sh
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh
```

Betik Linux dağıtımını ve mimariyi algılar, ardından ne kurulacağını sorar:

| Dağıtım | Seçenekler |
| --- | --- |
| Debian ve türevleri (Ubuntu, Mint, Raspberry Pi OS...) | `.deb` (önerilen), AppImage, kaynak kodu |
| Red Hat ve türevleri (Fedora, Rocky, AlmaLinux...) | `.rpm` (önerilen), AppImage, kaynak kodu |
| Diğer dağıtımlar | AppImage (önerilen), kaynak kodu |
| ARM 32 bit (32 bit sistemli Raspberry Pi 2/3) | yalnızca kaynak kodu |

ARM64 sistemlerde (64 bit sistemli Raspberry Pi 3, 4, 5, ARM64 sunucular) betik `arm64` / `aarch64` dosyalarını otomatik seçer. ARM 32 bit sistemlerde kaynak kodunu önerir ve 64 bit çözümleri açıklar.

Ardından dosyayı GitHub Releases sayfasından indirir ve SHA256 özetini denetler:

- **.deb / .rpm** : sistem paket yöneticisiyle kurulur (yönetici parolası istenir).
- **AppImage** : `~/.local/bin/TurboFFMPEG.AppImage` konumuna kaydedilir, yönetici izni gerekmez.
- **Kaynak kodu** : geçerli klasöre çıkarılır ve derleme adımları gösterilir.
- **`.sh` paketi** (`--sh` seçeneği) : `~/.local/share/TurboFFMPEG` klasörüne kurulur, `turboffmpeg` komutu `~/.local/bin` klasörüne eklenir, yönetici izni gerekmez.

Etkileşimli terminal yoksa önerilen seçenek kullanılır. Bir seçenek bir seçimi zorlar:

```sh
# Debian, Ubuntu, Mint: .deb paketini kur
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --deb

# Fedora, RHEL: .rpm paketini kur
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --rpm

# AppImage dosyasını ~/.local/bin klasörüne indir
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --appimage

# Kaynak kodunu bir klasöre çıkar
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --source /klasör/yolu

# Bağımsız .sh paketi, soru sorulmaz ve yönetici izni gerekmez
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --sh

# Taşınabilir sürümü bir klasöre kur
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --portable /klasör/yolu

# Diğer seçenekler
curl -fsSL https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.sh | sh -s -- --help
```

**Windows (x64), PowerShell**

```powershell
irm https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.ps1 | iex
```

Bu komut son sürümden `TurboFFMPEG-0.2.3-windows-x64-setup.exe` dosyasını indirir ve kurulum sihirbazını başlatır. Kurulum yapmadan taşınabilir sürüm için:

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.ps1))) -Portable
```

Tüm dosyalar [Releases](https://github.com/davidharputoglu/TurboFFMPEG/releases/latest) sayfasında bulunur. Her dosyanın SHA256 özeti `SHA256SUMS` içindedir.

### Dosyaya göre kurulum

| Sistem | Dosya | Kurulum |
| --- | --- | --- |
| Debian, Ubuntu, Mint (x64) | `turboffmpeg_0.2.3_amd64.deb` | `sudo apt install ./turboffmpeg_0.2.3_amd64.deb` sonra `turboffmpeg` |
| Debian, Ubuntu, Raspberry Pi OS 64 bit (ARM64) | `turboffmpeg_0.2.3_arm64.deb` | `sudo apt install ./turboffmpeg_0.2.3_arm64.deb` sonra `turboffmpeg` |
| Fedora, RHEL (x64) | `turboffmpeg-0.2.3-1.x86_64.rpm` | `sudo dnf install ./turboffmpeg-0.2.3-1.x86_64.rpm` sonra `turboffmpeg` |
| Fedora, RHEL (ARM64) | `turboffmpeg-0.2.3-1.aarch64.rpm` | `sudo dnf install ./turboffmpeg-0.2.3-1.aarch64.rpm` sonra `turboffmpeg` |
| Tüm Linux (x86_64) | `TurboFFMPEG-0.2.3-linux-x86_64.AppImage` | `chmod +x TurboFFMPEG-0.2.3-linux-x86_64.AppImage` sonra çalıştırın |
| Tüm Linux (ARM64) | `TurboFFMPEG-0.2.3-linux-aarch64.AppImage` | `chmod +x TurboFFMPEG-0.2.3-linux-aarch64.AppImage` sonra çalıştırın |
| Tüm Linux (x86_64) | `turboffmpeg-0.2.3-linux-x86_64.sh` | `./turboffmpeg-0.2.3-linux-x86_64.sh` |
| Tüm Linux (ARM64) | `turboffmpeg-0.2.3-linux-aarch64.sh` | `./turboffmpeg-0.2.3-linux-aarch64.sh` |
| Tüm Linux (x86_64) | `turboffmpeg-0.2.3-linux-x86_64.tar.gz` | Açın, sonra `bin/TurboFFMPEG` dosyasını çalıştırın |
| Tüm Linux (ARM64) | `turboffmpeg-0.2.3-linux-aarch64.tar.gz` | Açın, sonra `bin/TurboFFMPEG` dosyasını çalıştırın |
| Tüm sistemler | `turboffmpeg-0.2.3.jar` | `java -jar turboffmpeg-0.2.3.jar` (Java 21) |
| Windows x64 | `TurboFFMPEG-0.2.3-windows-x64-setup.exe` | Kurulum sihirbazını çalıştırın |
| Windows x64 | `TurboFFMPEG-0.2.3-windows-x64-portable.zip` | Açın, sonra `TurboFFMPEG.exe` dosyasını çalıştırın |
| Windows x64 | `turboffmpeg-0.2.3-windows-x64.jar` | `java -jar turboffmpeg-0.2.3-windows-x64.jar` (Java 21) |
| Docker | `ghcr.io/davidharputoglu/turboffmpeg:0.2.3` | Aşağıdaki Docker bölümüne bakın |
| Kaynak | `turboffmpeg-0.2.3-source.tar.gz` / `.zip` | Aşağıdaki Kaynaktan derleme bölümüne bakın |

#### Debian / Ubuntu

```sh
curl -fLO https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/turboffmpeg_0.2.3_amd64.deb
sudo apt install ./turboffmpeg_0.2.3_amd64.deb
turboffmpeg
```

Paket uygulamayı `/opt/turboffmpeg` klasörüne, `turboffmpeg` komutunu, menü girişini ve simgeyi kurar. `ffmpeg` paketini önerir.

#### Fedora / RHEL

```sh
sudo dnf install https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/turboffmpeg-0.2.3-1.x86_64.rpm
turboffmpeg
```

#### AppImage

```sh
curl -fLO https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/TurboFFMPEG-0.2.3-linux-x86_64.AppImage
chmod +x TurboFFMPEG-0.2.3-linux-x86_64.AppImage
./TurboFFMPEG-0.2.3-linux-x86_64.AppImage
```

#### Bağımsız `.sh` paketi

Yönetici izni gerekmez. Uygulama `~/.local/share/TurboFFMPEG` klasörüne, başlatıcı `~/.local/bin/turboffmpeg` konumuna kurulur.

```sh
curl -fLO https://github.com/davidharputoglu/TurboFFMPEG/releases/latest/download/turboffmpeg-0.2.3-linux-x86_64.sh
chmod +x turboffmpeg-0.2.3-linux-x86_64.sh
./turboffmpeg-0.2.3-linux-x86_64.sh

# Bir klasöre taşınabilir sürüm
./turboffmpeg-0.2.3-linux-x86_64.sh --portable /usb/yolu/TurboFFMPEG

# Diğer seçenekler
./turboffmpeg-0.2.3-linux-x86_64.sh --help
./turboffmpeg-0.2.3-linux-x86_64.sh --uninstall
```

#### Taşınabilir `.tar.gz` arşivi

```sh
tar -xzf turboffmpeg-0.2.3-linux-x86_64.tar.gz
./turboffmpeg-0.2.3-linux-x86_64/bin/TurboFFMPEG
```

Ayarlar arşivin `lib/app/data` klasöründe kalır.

#### Java `.jar`

```sh
java -jar turboffmpeg-0.2.3.jar
```

Tek jar dosyası uygulamayı ve kurulum sihirbazını içerir (özel veya taşınabilir kurulum, 19 dil). Java 21 gerekir.

#### Windows

- **Kurulum dosyası** : `TurboFFMPEG-0.2.3-windows-x64-setup.exe` dosyasını çalıştırın ve sihirbazı izleyin (kurulum klasörü, masaüstü kısayolu, Başlat menüsü).
- **Taşınabilir** : `TurboFFMPEG-0.2.3-windows-x64-portable.zip` dosyasını açın ve `TurboFFMPEG.exe` dosyasını çalıştırın. Ayarlar klasörde kalır.
- **Java jar** : `java -jar turboffmpeg-0.2.3-windows-x64.jar` kurulum sihirbazını açar (Java 21 gerekir).

#### Raspberry Pi ve ARM64

`install.sh` betiği Raspberry Pi OS’yi (Debian ailesi) ve mimariyi algılar. 64 bit sistemlerde `.deb` arm64, AppImage arm64 veya kaynak kodunu önerir; 32 bit sistemlerde kaynak kodunu önerir ve çözümleri açıklar.

- **64 bit sistem** (Raspberry Pi OS 64 bit ile Raspberry Pi 3, 4, 5 veya bir ARM64 sunucu) : `turboffmpeg_0.2.3_arm64.deb`, ARM64 `.sh` paketi, ARM64 AppImage veya tek komutla kurulum (arm64 / aarch64 dosyalarını otomatik seçer).
- **32 bit sistem** (Raspberry Pi 2 veya Raspberry Pi OS 32 bit ile Raspberry Pi 3) : JavaFX’in 32 bit ARM masaüstü için resmî paketi yoktur. Raspberry Pi OS 64 bit kurun (Raspberry Pi 3 ile uyumludur) veya Docker imajını (web modu) başka bir makinede çalıştırın. Betik bu sistemler için kaynak kodunu önerir.

#### Docker (VNC veya web modu)

```sh
docker run -d --name turboffmpeg -p 5900:5900 \
  -v turboffmpeg-config:/home/turbo/.turboffmpeg \
  -v "$PWD/media:/media" ghcr.io/davidharputoglu/turboffmpeg:0.2.3
```

İmaj sanal bir ekran (Xvfb), 5900 portunda bir VNC sunucusu ve uygulamayı başlatır. VNC istemcisini `localhost:5900` adresine bağlayın. Seçenekler: `VNC_PASSWORD`, `SCREEN`, ana makinenin X11 soketiyle `VNC=0`.

Web modu (yalnızca tarayıcı, VNC yok):

```sh
docker run -d --name turboffmpeg -p 8080:8080 -e WEB=1 \
  -v turboffmpeg-config:/home/turbo/.turboffmpeg \
  -v "$PWD/media:/media" ghcr.io/davidharputoglu/turboffmpeg:0.2.3
```

Ardından `http://localhost:8080` adresini açın. Portu `-e WEB_PORT=9000` ile değiştirin (ve `-p` değerini uyarlayın). Komut satırından: `java -jar turboffmpeg-0.2.3.jar --web --port 8080`. Portainer için `packaging/docker/` klasöründe bir `docker-compose.yml` dosyası vardır.

### Kaynaktan derleme

```sh
mvn test
./build.sh        # Linux / macOS: uygulama + Java kurulum sihirbazı
build.bat         # Windows
```

Gereksinimler: JDK 21 ve Maven 3.9+. Linux paketleri `packaging/linux/build-linux.sh` ile derlenir. Ayrıntılar [packaging/README.md](packaging/README.md) dosyasındadır.

### Güvenlik

Komutlar bağımsız değişken listesi olarak oluşturulur. Hiçbir metin bölünmez veya bir kabuktan geçirilmez. Süre değerleri işlem başlamadan önce denetlenir.

### Katkıda bulunanlar

- **Yazar** : David HARPUTOGLU
- **İletişim** : kasparof57@gmail.com
- **Geliştirme** : yapay zekâ (YZ) yardımıyla.

### Lisans

GNU Affero General Public License v3 (AGPL-3.0). Bkz. `LICENSE` ve `NOTICE`.

Copyright (C) 2026 David HARPUTOGLU — kasparof57@gmail.com

---

## Android version (test version)

A native Android version of TurboFFMPEG is in the `android/` folder. The desktop version **0.2.3** is not changed by it.

**Download the APK**: [`TurboFFMPEG-0.2.3-android.apk`](https://github.com/davidharputoglu/TurboFFMPEG/releases/download/v0.2.3/TurboFFMPEG-0.2.3-android.apk) (in the **v0.2.3** release, section Assets). The app is called **TurboFFMPEG** on the phone.

- **Install**: allow install from unknown sources when Android asks. The APK is signed with the debug key for now.
- **Not yet tested on a real phone** (Galaxy A50) or tablet: the code builds and the unit tests pass, but the screens and real conversions still need a test on a device.

- **Phone and tablet**: bottom navigation bar on phones (less than 600 dp wide), navigation rail and an extra panel on tablets.
- **Pages**: Convert, Trim, Audio, Subtitles, Batch, Settings, About. Same ffmpeg commands as the desktop version.
- **ffmpeg on the phone**: `dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:8.1.9` (maintained fork of ffmpeg-kit, GPL-3.0). The plan is in [docs/ANDROID.md](docs/ANDROID.md).
- **Runes**: the TAMGA rune ring spins during every job.
- **Outputs**: files are saved in `Movies/TurboFFMPEG` (or `Music/TurboFFMPEG`), then shared from the result panel.
- **Languages for now**: French, English, Turkish. The other languages of the desktop version come later.

Build the APK locally:

```bash
cd android
./gradlew testDebugUnitTest assembleDebug
# APK: android/app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions builds the APK (`.github/workflows/android.yml`). On a push to `main`, it renames the APK to `TurboFFMPEG-0.2.3-android.apk` and uploads it to the **v0.2.3** release. The APK is signed with the debug key for now; a real signing key will be stored in GitHub secrets later.

---

## Version Android (version de test)

Une version Android native de TurboFFMPEG se trouve dans le dossier `android/`. La version PC **0.2.3** n’est pas modifiée.

**Télécharger l’APK** : [`TurboFFMPEG-0.2.3-android.apk`](https://github.com/davidharputoglu/TurboFFMPEG/releases/download/v0.2.3/TurboFFMPEG-0.2.3-android.apk) (dans la release **v0.2.3**, section Assets). Sur le téléphone, l’application s’appelle **TurboFFMPEG**.

- **Installation** : acceptez l’installation depuis une source inconnue quand Android le demande. L’APK est signé avec la clé de debug pour l’instant.
- **Pas encore testée sur un vrai téléphone** (Galaxy A50) ni sur tablette : le code compile et les tests unitaires passent, mais les écrans et les vraies conversions restent à tester sur un appareil.

- **Téléphone et tablette** : barre de navigation en bas sur téléphone (moins de 600 dp de large), rail latéral et panneau en plus sur tablette.
- **Pages** : Convertir, Couper, Audio, Sous-titres, Lots, Réglages, À propos. Mêmes commandes ffmpeg que sur PC.
- **ffmpeg sur le téléphone** : `dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:8.1.9` (fork maintenu de ffmpeg-kit, GPL-3.0). Le plan est dans [docs/ANDROID.md](docs/ANDROID.md).
- **Runes** : l’anneau de runes de TAMGA tourne pendant chaque tâche.
- **Sorties** : les fichiers sont enregistrés dans `Movies/TurboFFMPEG` (ou `Music/TurboFFMPEG`), puis partagés depuis le panneau de résultat.
- **Langues pour l’instant** : français, anglais, turc. Les autres langues de la version PC viendront plus tard.

Construire l’APK en local :

```bash
cd android
./gradlew testDebugUnitTest assembleDebug
# APK : android/app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions construit l’APK (`.github/workflows/android.yml`). À chaque push sur `main`, il renomme l’APK en `TurboFFMPEG-0.2.3-android.apk` et l’ajoute à la release **v0.2.3**. L’APK est signé avec la clé de debug pour l’instant ; une vraie clé de signature sera mise dans les secrets GitHub plus tard.
