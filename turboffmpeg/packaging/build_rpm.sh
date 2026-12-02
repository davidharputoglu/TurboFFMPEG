#!/usr/bin/env bash
# =============================================================================
# TurboFFMPEG — construit le paquet .rpm (x86_64, aarch64)
# Copyright (C) 2026 David HARPUTOGLU <kasparof57@gmail.com> — GPL-3.0
# Dépendances hôte : rpm-build (dnf install rpm-build)
# =============================================================================
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(dirname "$HERE")"
VERSION="1.0.0"
RPMBUILD="$HOME/rpmbuild"
mkdir -p "$RPMBUILD"/{SOURCES,BUILD,RPMS,SPECS,SRPMS}

cd "$ROOT/.." && tar czf "$RPMBUILD/SOURCES/turboffmpeg-$VERSION.tar.gz" \
    "$(basename "$ROOT")" --exclude build --exclude dist

cat > "$RPMBUILD/SPECS/turboffmpeg.spec" <<EOF
Name:           turboffmpeg
Version:        $VERSION
Release:        1%{?dist}
Summary:        Interface graphique moderne pour FFmpeg
License:        GPLv3
URL:            https://github.com/kasparof57/turboffmpeg
Source0:        %{name}-%{version}.tar.gz
BuildArch:      noarch
Requires:       python3, ffmpeg, python3-qt5

%description
Suite graphique complète pour FFmpeg : conversion audio/vidéo, sous-titres,
découpage, fusion, filtres, GIF, normalisation EBU R128, thèmes personnalisables.
Auteur : David HARPUTOGLU <kasparof57@gmail.com> (avec l'aide de l'IA).

%prep
%setup -q -n $(basename "$ROOT")

%install
mkdir -p %{buildroot}/usr/share/turboffmpeg %{buildroot}/usr/bin \
         %{buildroot}/usr/share/applications
cp -r app main.py LICENSE docs requirements.txt %{buildroot}/usr/share/turboffmpeg/
cat > %{buildroot}/usr/bin/turboffmpeg <<'INNER'
#!/usr/bin/env bash
exec python3 /usr/share/turboffmpeg/main.py "\$@"
INNER
chmod +x %{buildroot}/usr/bin/turboffmpeg
cat > %{buildroot}/usr/share/applications/com.turboffmpeg.app.desktop <<'D'
[Desktop Entry]
Name=TurboFFMPEG
Exec=turboffmpeg
Icon=turboffmpeg
Type=Application
Categories=AudioVideo;Qt;
D

%files
/usr/share/turboffmpeg
/usr/bin/turboffmpeg
/usr/share/applications/com.turboffmpeg.app.desktop

%changelog
* Tue Dec 02 2026 David HARPUTOGLU <kasparof57@gmail.com> - $VERSION-1
- Première version publique (GPL-3.0)
EOF

rpmbuild -bb "$RPMBUILD/SPECS/turboffmpeg.spec"
mkdir -p "$ROOT/dist"
find "$RPMBUILD/RPMS" -name "turboffmpeg-*.rpm" -exec cp {} "$ROOT/dist/" \;
echo "✔ RPM dans dist/"
