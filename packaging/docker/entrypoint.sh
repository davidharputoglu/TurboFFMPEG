#!/bin/sh
# Point d'entree Docker :
#   - WEB=1 : serveur web (port 8080 par defaut) sans ecran ni VNC ;
#   - sinon : ecran virtuel Xvfb + serveur VNC (x11vnc) + TurboFFMPEG.
set -e

HAS_WEB=0
for arg in "$@"; do
  if [ "$arg" = "--web" ]; then
    HAS_WEB=1
  fi
done

if [ "${WEB:-0}" = "1" ] || [ "$HAS_WEB" = "1" ]; then
  PORT="${WEB_PORT:-8080}"
  if [ "$HAS_WEB" = "1" ]; then
    echo "TurboFFMPEG : serveur web (options : $*)."
    exec java -Dfile.encoding=UTF-8 -jar /opt/turboffmpeg/turboffmpeg.jar "$@"
  fi
  echo "TurboFFMPEG : serveur web sur le port ${PORT} (http://localhost:${PORT})."
  exec java -Dfile.encoding=UTF-8 -jar /opt/turboffmpeg/turboffmpeg.jar --web --port "${PORT}" "$@"
fi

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
