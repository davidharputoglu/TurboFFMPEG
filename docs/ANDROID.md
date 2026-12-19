# Plan : TurboFFMPEG pour Android (smartphone + tablette)

Statut : première version Android écrite dans `android/` (phases 1 à 3, plus les lots). La version PC reste **0.2.3**.
Date : 19 décembre 2026.

## 1. Objectif et principe

- Même application que sur PC : Convertir, Couper, Audio, Sous-titres, Traitement par lots, avec l’anneau de runes de TAMGA pendant les tâches.
- Une seule application Android, avec une interface qui se réorganise selon la largeur de l’écran.
- Cible principale : Samsung Galaxy A50 (Android 9 à 11, écran 1080 × 2340, 360 × 780 dp, arm64-v8a).
- Cible secondaire : tablettes 7 à 11 pouces.
- Le PC et Android sont deux programmes séparés dans le même dépôt, dans un dossier `android/`. Le code JavaFX n’est pas réutilisé. La version 0.2.3 et ses fichiers ne changent pas.
- Crédits obligatoires dans l’application : David HARPUTOGLU, kasparof57@gmail.com, « aidé par IA », licence AGPL-3.0. Les licences des composants (ffmpeg, polices, Noto Old Turkic) vont dans une page « Licences ».

## 2. Bibliothèque ffmpeg pour Android : ce qui est vraiment utilisable

Vérifié le 19 décembre 2026.

| Solution | État | Publication | Remarque |
| --- | --- | --- | --- |
| `com.arthenica:ffmpeg-kit` (original) | Retiré en avril 2025 | Plus de Maven Central | Ne pas utiliser |
| `arthenica/ffmpeg-kit-next` (suite officielle FFmpegKitNext 9.0.2, octobre 2026) | Actif, source seulement | Pas de paquet Maven Central | Utilisable seulement si on compile soi-même avec le NDK |
| `dev.ffmpegkit-maintained:ffmpeg-kit-*` (fork communautaire, 8.1.9, septembre 2026) | Actif, mises à jour de sécurité, SDK 35, pages 16 Ko | Maven Central, AAR prêts | **Choix recommandé** : même API `com.arthenica.ffmpegkit`, seul le groupe change |

**Choix retenu : `dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:8.1.9`**

- Il contient tout : x264, x265 (encodage H.264/H.265 logiciel), TLS pour la recherche OpenSubtitles, libass, ffprobe, et l’accélération matérielle MediaCodec.
- Licence de l’artefact : GPL-3.0. TurboFFMPEG est déjà en AGPL-3.0, donc c’est compatible : le code de l’application Android reste publié sous AGPL-3.0, avec les sources de la bibliothèque et l’offre de sources.
- Version épinglée (jamais `+` ni « latest »). Architectures : `arm64-v8a` (Galaxy A50) et `x86_64` (émulateur).
- Si le fork s’arrête un jour : passer à `arthenica/ffmpeg-kit-next` compilé nous-mêmes, ou compiler FFmpeg avec le NDK. L’API Kotlin utilisée reste la même, car le code passe par une couche maison `FfmpegEngine`.

**Vérification à faire en phase 0, sur le Galaxy A50 réel :**
- conversion 1080p H.264 et HEVC, durée et chauffe ;
- encodage matériel `h264_mediacodec` ;
- ffprobe sur un fichier du téléphone ;
- taille réelle de l’APK.

## 3. Choix techniques

- **Langage** : Kotlin.
- **Interface** : Jetpack Compose avec Material 3.
- **Adaptation de l’écran** : classes de taille de fenêtre de Google (`compact`, `medium`, `expanded`) selon la largeur en dp, plus l’orientation portrait/paysage.
- **Version Android minimale** : API 26 (Android 8), pour couvrir le Galaxy A50. `targetSdk` : la version exigée par Google Play (35 ou plus).
- **Conversion** : `dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:8.1.9` dans un service Android au premier plan.
- **Réglages** : `DataStore`.
- **Textes** : ressources Android (`strings.xml`) pour les 19 langues du PC. Le français, l’anglais et le turc d’abord ; les 16 autres suivent.
- **Pas de dépendance en plus** sans nécessité : pas de base de données, pas de compte.

## 4. Navigation selon l’écran

### Smartphone (moins de 600 dp de large)
- Barre de navigation en bas avec 5 onglets : Convertir, Couper, Audio, Sous-titres, Lots.
- Une seule colonne qui défile. Les réglages avancés sont repliés derrière « Options avancées ».
- Barre en haut : titre de la page, bouton « Lancer », menu (Réglages, À propos, Aide).
- Pendant une conversion : une carte compacte reste visible en bas (progression, bouton Annuler). Un appui sur la notification ramène à l’application.
- Choix du fichier : gros bouton « Choisir une vidéo » avec le sélecteur Android. En plus : « Ouvrir avec TurboFFMPEG » depuis la galerie ou le gestionnaire de fichiers (filtre `ACTION_VIEW` / `ACTION_SEND` sur `video/*`, `audio/*`).

### Tablette (à partir de 600 dp, barre latérale à partir de 840 dp)
- Barre latérale fixe à gauche, comme sur PC.
- Deux colonnes : à gauche le fichier et les réglages, à droite l’aperçu (miniature, informations du média, journal).
- En paysage, l’aperçu est plus grand.

### Commun
- La rotation ou le redimensionnement ne perd pas le formulaire en cours (état gardé dans un `ViewModel`).
- Thème clair, sombre, ou « suivre le système ». Mêmes couleurs que sur PC.
- Pendant chaque tâche, l’anneau de runes de TAMGA tourne au centre de la zone de travail (même logique que `RuneScript` et `RuneRing`, portée en Kotlin, avec la police Noto Sans Old Turkic OFL).

## 5. Les pages

### 5.1 Convertir
- Choix de la vidéo, puis fiche du fichier : durée, résolution, codecs, pistes, taille (ffprobe).
- Choix de l’appareil (mêmes profils que le PC : Android, iPhone, TV, etc.) et du preset (mêmes noms et mêmes réglages que le PC).
- Options avancées : débit, résolution, codec matériel ou logiciel, dossier de sortie.
- Pendant la tâche : anneau de runes, barre de progression, pourcentage, temps restant, journal repliable.
- À la fin : « Ouvrir le dossier » (ouvre le gestionnaire de fichiers Android) et « Partager ».

### 5.2 Couper
- Début et fin avec deux curseurs sur la barre de temps et deux champs texte (`hh:mm:ss`).
- Aperçu miniature à la position choisie (ffmpeg extrait une image).
- Deux modes : coupe rapide (sans réencodage quand c’est possible) ou réencodage précis.

### 5.3 Audio
- Extraire la piste audio en MP3/AAC/WAV.
- Fusionner une piste audio supplémentaire avec langue et titre (comme `AUDIO_ADD=4` sur PC).
- Choisir la piste quand il y en a plusieurs.

### 5.4 Sous-titres
- Ajouter un ou plusieurs fichiers de sous-titres (SRT, VTT, ASS).
- Décalage en secondes, suppression d’une piste, extraction de tous les sous-titres.
- Recherche en ligne OpenSubtitles, avec filtrage par IMDb. La clé est enregistrée dans les réglages.
- Plus tard : import depuis une archive .zip/.rar/.7z (demande une bibliothèque de décompression en plus).

### 5.5 Traitement par lots
- Liste de plusieurs vidéos avec le même preset.
- File d’attente visible, progression par fichier et progression globale.
- L’état de la file est conservé si l’application est fermée puis relancée, avec accord de l’utilisateur.

### 5.6 Réglages, À propos, Licences
- Langue, thème, dossier de sortie, clé OpenSubtitles.
- À propos : crédits obligatoires.
- Licences : AGPL-3.0, ffmpeg (GPL-3.0 via ffmpeg-kit-full-gpl), police Noto Sans Old Turkic (OFL).
- **Pas de mise à jour automatique dans l’application** : le Play Store l’interdit hors magasin. Mise à jour par le magasin, ou par un APK téléchargé à la main avec une alerte.

## 6. Conversion ffmpeg sur le téléphone

- **Exécution** : la bibliothèque lance ffmpeg dans un processus séparé. L’interface n’est jamais bloquée.
- **Service au premier plan** : notification avec progression et bouton Annuler. Sans cela, Android tue le calcul quand l’écran s’éteint. Type de service `dataSync` (ou `specialUse` si nécessaire pour de longues conversions).
- **Écran éteint** : proposer « continuer à l’écran éteint ». Si l’utilisateur quitte l’application, la conversion continue via le service.
- **Fichiers** : accès par le sélecteur Android (Storage Access Framework). Lecture du fichier source par flux ou copie dans le dossier privé de l’application. Sortie dans `Movies/TurboFFMPEG` ou dans le dossier choisi par l’utilisateur.
- **Permissions** : aucune permission de stockage large n’est nécessaire avec le sélecteur Android. `POST_NOTIFICATIONS` demandée au premier lancement d’une tâche.
- **Espace disque** : vérifier l’espace libre avant de lancer, comme sur PC.
- **Énergie et chaleur** : sur le Galaxy A50, limiter par défaut à 1080p H.264. Prévenir si le téléphone chauffe. Mettre la tâche en pause si l’utilisateur appelle.
- **Appels entrants** : suspendre la conversion pendant l’appel, puis la reprendre.
- **Encodage matériel** : utiliser `h264_mediacodec` / `hevc_mediacodec` pour les vidéos longues (plus rapide, chauffe moins), avec repli sur x264/x265 si le matériel échoue.
- **Erreurs** : même explication des erreurs ffmpeg que sur PC, traduite dans les 19 langues.

## 7. Compilation et publication

### GitHub peut-il générer des fichiers .apk ?
Oui. GitHub Actions compile un APK sur un runner Linux avec le JDK, le SDK Android et Gradle (`./gradlew assembleRelease`). Le workflow peut publier l’APK dans une Release GitHub, comme pour le PC.

Points importants :
- Un APK **release** doit être signé pour être installé proprement. La clé de signature (`keystore`) va dans les secrets GitHub (base64) et les mots de passe aussi. Jamais dans le dépôt.
- Pour une installation par « APK téléchargé à la main », un APK signé debug fonctionne mais affiche un avertissement. Une clé de signature stable dans les secrets est mieux : les mises à jour s’installent par-dessus l’ancienne version sans désinstaller.
- Le runner n’a pas de téléphone : le workflow produit l’APK, mais les tests réels se font sur l’appareil.
- Fichier produit : `TurboFFMPEG-<version>-android.apk`, publié avec les fichiers PC existants.

### Workflow prévu (phase 5)
- `.github/workflows/android.yml` : déclenché sur tag ou à la main (`workflow_dispatch`).
- Étapes : installer le JDK 17/21, accepter les licences SDK, `./gradlew test assembleRelease`, signer, créer la release GitHub.
- Le workflow PC actuel (`.github/workflows/build.yml`) n’est pas modifié.

## 7 bis. État actuel du code Android

Fait dans `android/` :
- Projet Kotlin + Jetpack Compose, `minSdk 26`, `targetSdk 35`, `versionName 0.2.3`.
- Navigation adaptative : barre en bas sous 600 dp, rail + panneau à partir de 600/840 dp.
- Pages : Convertir, Couper, Audio, Sous-titres, Lots, Réglages, À propos.
- Conversion dans un service au premier plan (notification, progression, annulation), export dans `Movies/TurboFFMPEG` ou `Music/TurboFFMPEG`.
- Anneau de runes au centre pendant chaque tâche (police Noto Sans Old Turkic).
- Langues : français, anglais, turc (les 16 autres restent à faire).
- Tests unitaires Kotlin : commandes ffmpeg, sous-titres, runes (12 tests).
- APK debug construit en local (96 Mo environ, ffmpeg embarqué) ; workflow GitHub Actions pour l’APK.
- Non fait encore : recherche OpenSubtitles, import d’archives, clé de signature release, test sur Galaxy A50 réel, 16 langues restantes.

## 8. Étapes de réalisation

- **Phase 0 – Vérifications (1 à 2 jours)** : créer un petit projet vide avec `dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:8.1.9`, le compiler, l’installer sur le Galaxy A50. Tester : conversion 1080p H.264, HEVC, encodage matériel, ffprobe, taille de l’APK, temps de conversion.
- **Phase 1 – Socle (environ 1 semaine)** : projet Android dans `android/`, thème, 19 langues, navigation téléphone/tablette, réglages, service de conversion, anneau de runes.
- **Phase 2 – Convertir (1 à 2 semaines)** : choix du fichier, fiche média, presets, conversion, progression, journal, partage.
- **Phase 3 – Couper, Audio, Sous-titres (environ 2 semaines)** : porter en Kotlin la logique de commande du PC (`CommandBuilder`, `SubtitleTiming`, presets) avec les mêmes tests.
- **Phase 4 – Lots (environ 1 semaine)** : file d’attente, état sauvegardé.
- **Phase 5 – Finitions (environ 1 semaine)** : notifications, erreurs, énergie, workflow GitHub, tests sur émulateur et sur le Galaxy A50 réel, documentation.

**Hors périmètre au départ** : mode serveur web, import d’archives .zip/.rar/.7z, mises à jour automatiques intégrées, publication Play Store (possible plus tard).

## 9. Tests

- Tests unitaires Kotlin pour les commandes ffmpeg, les presets, les sous-titres et le calcul de coupe : mêmes cas que les tests Java du PC.
- Tests sur émulateur : téléphone 360 × 800 dp, tablette 1280 × 800 dp, rotation, appel entrant simulé.
- Tests sur un vrai Galaxy A50 : conversion 1080p, écran éteint, appel entrant, espace disque presque plein, chauffe.
- Vérification visuelle : les captures d’écran seront à valider par l’utilisateur (pas d’écran dans l’environnement de développement).

## 10. Questions à trancher avant la phase 1

1. Distribution : APK à installer à la main, ou Google Play ?
2. On accepte une application de 60 à 80 Mo environ (ffmpeg embarqué) ?
3. Toutes les pages dès le départ, ou commencer par Convertir puis ajouter le reste ?
