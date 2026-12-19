# TurboFFMPEG 0.1.11 - image Docker (interface JavaFX via VNC, socket X11 ou serveur web)
# Construction : packaging/docker/build-image.sh
FROM eclipse-temurin:21-jre-noble

LABEL org.opencontainers.image.title="TurboFFMPEG" \
      org.opencontainers.image.version="0.1.11" \
      org.opencontainers.image.authors="David HARPUTOGLU <kasparof57@gmail.com>" \
      org.opencontainers.image.licenses="AGPL-3.0-or-later" \
      org.opencontainers.image.description="Interface graphique moderne pour FFmpeg (developpee avec l'aide d'une IA)"

RUN apt-get update && apt-get install -y --no-install-recommends \
        ffmpeg \
        xvfb \
        x11vnc \
        fluxbox \
        xauth \
        procps \
        libgtk-3-0t64 \
        libasound2t64 \
        libx11-6 \
        libxxf86vm1 \
        libxtst6 \
        libxi6 \
        libxrender1 \
        libgl1 \
    && rm -rf /var/lib/apt/lists/*

RUN useradd -m turbo

WORKDIR /opt/turboffmpeg
COPY target/turboffmpeg-0.1.11-app.jar /opt/turboffmpeg/turboffmpeg.jar
COPY NOTICE LICENSE /opt/turboffmpeg/
COPY packaging/docker/entrypoint.sh /usr/local/bin/entrypoint.sh
RUN chmod +x /usr/local/bin/entrypoint.sh && chown -R turbo:turbo /opt/turboffmpeg

USER turbo
ENV HOME=/home/turbo \
    DISPLAY=:99 \
    VNC=1 \
    VNC_PORT=5900 \
    SCREEN=1280x800x24

EXPOSE 5900 8080
ENTRYPOINT ["/usr/local/bin/entrypoint.sh"]
