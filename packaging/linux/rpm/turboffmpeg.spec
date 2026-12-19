%global appdir /opt/turboffmpeg

Name:           turboffmpeg
Version:        0.1.10
Release:        1
Summary:        Interface graphique moderne pour FFmpeg
License:        AGPL-3.0-or-later
URL:            https://github.com/davidharputoglu/TurboFFMPEG
Source0:        turboffmpeg-%{version}-linux-%{_arch}.tar.gz
BuildArch:      %{_arch}
Requires:       gtk3
Requires:       libX11
Requires:       libXxf86vm
Requires:       libXtst
Requires:       libXi
Requires:       libXrender
Requires:       mesa-libGL
Requires:       alsa-lib
Recommends:     ffmpeg

%description
TurboFFMPEG est une interface graphique pour FFmpeg.
Convertir, couper, traiter l'audio et gerer les sous-titres avec FFmpeg.
Interface en 19 langues, themes multiples, suivi de progression.
Developpe par David HARPUTOGLU <kasparof57@gmail.com> avec l'aide d'une IA.

%prep
%setup -q -c -T
tar -xzf %{SOURCE0}

%build
# Application Java deja construite (archive portable).

%install
mkdir -p %{buildroot}%{appdir} \
         %{buildroot}%{_bindir} \
         %{buildroot}%{_datadir}/applications \
         %{buildroot}%{_datadir}/icons/hicolor/256x256/apps \
         %{buildroot}%{_datadir}/doc/turboffmpeg
cp -a TurboFFMPEG-%{version}-linux-%{_arch}/. %{buildroot}%{appdir}/
rm -f %{buildroot}%{appdir}/lib/app/portable.txt
ln -s %{appdir}/bin/TurboFFMPEG %{buildroot}%{_bindir}/turboffmpeg
cp %{buildroot}%{appdir}/lib/turboffmpeg.png %{buildroot}%{_datadir}/icons/hicolor/256x256/apps/turboffmpeg.png
cp %{buildroot}%{appdir}/README.md %{buildroot}%{appdir}/LICENSE %{buildroot}%{appdir}/NOTICE %{buildroot}%{_datadir}/doc/turboffmpeg/
cat > %{buildroot}%{_datadir}/applications/turboffmpeg.desktop <<'EOF'
[Desktop Entry]
Type=Application
Name=TurboFFMPEG
Comment=Interface graphique pour FFmpeg
Exec=/opt/turboffmpeg/bin/TurboFFMPEG
Icon=turboffmpeg
Terminal=false
Categories=AudioVideo;Video;Audio;
EOF

%files
%{appdir}
%{_bindir}/turboffmpeg
%{_datadir}/applications/turboffmpeg.desktop
%{_datadir}/icons/hicolor/256x256/apps/turboffmpeg.png
%{_datadir}/doc/turboffmpeg

%changelog
* Fri Dec 19 2026 David HARPUTOGLU <kasparof57@gmail.com> - 0.1.10-1
- Version 0.1.10
