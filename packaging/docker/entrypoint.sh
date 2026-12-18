#!/bin/sh
# Point d'entree Docker : ecran virtuel Xvfb + serveur VNC (x11vnc) + TurboFFMPEG.
set -e

export DISPLAY="${DISPLAY:-:99}"
SCREEN="${SCREEN:-1280x800x24}"
VNC="${VNC:-1}"
VNC_PORT="${VNC_PORT:-5900}"
SOCKET="/tmp/.X11-unix/X${DISPLAY#:}"

if [ "$VNC" = "1" ] || [ ! -S "$SOCKET" ]; then
  Xvfb "$DISPLAY" -screen 0 "$SCREEN" -ac >/tmp/xvfb.log 2>&1 &
  i=0
  while [ ! -S "$SOCKET" ] && [ "$i" -lt 50 ]; do
    sleep 0.1
    i=$((i + 1))
  done
fi

if [ "$VNC" = "1" ]; then
  fluxbox >/tmp/fluxbox.log 2>&1 &
  if [ -n "${VNC_PASSWORD:-}" ]; then
    x11vnc -storepasswd "$VNC_PASSWORD" /tmp/vncpass >/dev/null 2>&1
    x11vnc -display "$DISPLAY" -forever -shared -rfbauth /tmp/vncpass -rfbport "$VNC_PORT" >/tmp/x11vnc.log 2>&1 &
  else
    x11vnc -display "$DISPLAY" -forever -shared -nopw -rfbport "$VNC_PORT" >/tmp/x11vnc.log 2>&1 &
  fi
  echo "TurboFFMPEG : ecran virtuel $DISPLAY, VNC sur le port $VNC_PORT (sans mot de passe si VNC_PASSWORD est vide)."
fi

# Options passees au conteneur transmises a l'application (ex. -Dturboffmpeg.portable=true).
exec java -Dfile.encoding=UTF-8 -jar /opt/turboffmpeg/turboffmpeg.jar "$@"
