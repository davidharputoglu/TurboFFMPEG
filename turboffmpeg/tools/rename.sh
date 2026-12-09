#!/usr/bin/env bash
# Usage : bash tools/rename.sh NouveauNom  (remplace TurboFFMPEG/TurboFFMPEG dans tout le projet)
set -euo pipefail
NEW="${1:?Indiquez le nouveau nom, ex : bash tools/rename.sh FFgui}"
NEW_LOWER=$(echo "$NEW" | tr '[:upper:]' '[:lower:]')
cd "$(dirname "$0")/.."
grep -rlI -e 'TurboFFMPEG' -e 'TurboFFMPEG' . --exclude-dir=.git --exclude-dir=__pycache__ \
  | xargs sed -i "s/TurboFFMPEG/${NEW}/g; s/TurboFFMPEG/${NEW_LOWER}/g"
[ -d TurboFFMPEG ] || true
echo "Renommage effectué : $NEW (${NEW_LOWER})"
