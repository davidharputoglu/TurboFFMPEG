# Docker — TurboFFMPEG (moteur headless)

⚠️ L'**interface graphique** ne s'exécute pas dans Docker (limitation des conteneurs classiques).
Le conteneur fournit le **moteur CLI complet** : conversion, sous-titres (soft/hard/removal/extraction), gzip, hash, fusion, etc.

## Images disponibles (multi-arch)
- `ghcr.io/VOTRE_COMPTE/TurboFFMPEG:latest` — amd64, arm64, **arm/v7 (RPi 3)**

## Lancement rapide
```bash
docker run --rm -v "$PWD/media:/media" ghcr.io/VOTRE_COMPTE/TurboFFMPEG:latest \
    convert /media/input.mkv /media/output.mp4 --preset fast
```

## docker-compose.yml (dossier surveillé + API simple)
Voir `docker/docker-compose.yml` dans le dépôt. Montage :
```yaml
volumes:
  - ./inbox:/media/inbox
  - ./outbox:/media/outbox
```

## Portainer / Portmaster
1. Ouvrez Portainer → **Stacks** → Add stack.
2. Collez le contenu de `docker/docker-compose.yml`.
3. Deploy — l'image est tirée automatiquement (compatible amd64 et ARM).
Portman (gestion de registres) : ajoutez simplement le registre `ghcr.io` et votre image `TurboFFMPEG`.

## Construire localement
```bash
docker build -f docker/Dockerfile -t TurboFFMPEG .
docker run --rm TurboFFMPEG --help
```
