#!/usr/bin/env bash
# Construit l'image Docker turboffmpeg:0.1.11.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
VERSION="$(tr -d '[:space:]' < VERSION)"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker introuvable. Installez Docker (ou Podman avec l'alias docker)."
  exit 2
fi
if [ ! -f "target/turboffmpeg-${VERSION}-app.jar" ]; then
  echo "Construction de l'application..."
  mvn -q -DskipTests package
fi
echo "Construction de l'image turboffmpeg:${VERSION}..."
docker build -t "turboffmpeg:${VERSION}" -t "turboffmpeg:latest" -f packaging/docker/Dockerfile "$ROOT"
echo "Image construite : turboffmpeg:${VERSION}"
echo "Lancement VNC : docker run -d --name turboffmpeg -p 5900:5900 -v turboffmpeg-config:/home/turbo/.turboffmpeg -v \"$PWD/media:/media\" turboffmpeg:${VERSION}"
echo "Lancement web : docker run -d --name turboffmpeg -p 8080:8080 -e WEB=1 -v turboffmpeg-config:/home/turbo/.turboffmpeg -v \"$PWD/media:/media\" turboffmpeg:${VERSION}"
