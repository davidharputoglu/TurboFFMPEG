# syntax=docker/dockerfile:1
# =============================================================================
# TurboFFMPEG — image headless (CLI) multi-arch : amd64, arm64, arm/v7 (RPi 3+)
# Copyright (C) 2026 David HARPUTOGLU <kasparof57@gmail.com> — GPL-3.0
#
# Build local   : docker build -t TurboFFMPEG -f docker/Dockerfile .
# Build multi-arch :
#   docker buildx create --use
#   docker buildx build --platform linux/amd64,linux/arm64,linux/arm/v7 \
#       -t votre-compte/TurboFFMPEG:latest --push -f docker/Dockerfile .
# =============================================================================
FROM python:3.12-slim

LABEL org.opencontainers.image.title="TurboFFMPEG CLI" \
      org.opencontainers.image.description="Interface en ligne de commande FFmpeg (conversion, sous-titres burn-in/mux/extract/remove)" \
      org.opencontainers.image.authors="David HARPUTOGLU <kasparof57@gmail.com>" \
      org.opencontainers.image.licenses="GPL-3.0-or-later"

ENV DEBIAN_FRONTEND=noninteractive PYTHONUNBUFFERED=1

RUN apt-get update && apt-get install -y --no-install-recommends \
        ffmpeg fonts-dejavu-core ca-certificates \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY cli.py main.py requirements.txt ./
COPY app/ ./app/

# Dossier de travail média (à monter en volume)
VOLUME ["/media"]

# Alias courte : TurboFFMPEG
RUN ln -s /app/cli.py /usr/local/bin/TurboFFMPEG && chmod +x /app/cli.py

ENTRYPOINT ["python3", "/app/cli.py"]
CMD ["--help"]
