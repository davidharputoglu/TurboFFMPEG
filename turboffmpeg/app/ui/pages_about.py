#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Page À propos : crédits, licence, version, environnement."""
from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QLabel, QPushButton, QMessageBox, QScrollArea,
)

from app.core.ffmpeg_engine import ffmpeg_version, find_ffmpeg


ABOUT_HTML = """
<h2 style="color:#14b8a6;">⚡ TurboFFMPEG</h2>
<p><b>Version 1.0.0</b> — Suite graphique complète pour FFmpeg.</p>
<hr>
<p><b>Auteur / Copyright :</b><br>
David HARPUTOGLU<br>
📧 kasparof57@gmail.com<br>
<i>Développé avec l'aide de l'IA.</i></p>
<p><b>Licence :</b> GNU GPL v3 — logiciel 100 % libre.<br>
<b>Confidentialité :</b> aucun envoi de données, fonctionnement hors ligne.</p>
<p><b>Plateformes :</b> Windows · Linux (.deb, .rpm, AppImage, script .sh, source) ·
Raspberry Pi 3+ (ARMv7/ARM64) · Docker (Portainer-ready).</p>
<hr>
<p><b>Fonctionnalités :</b> conversion universelle audio/vidéo, sous-titres (internes ou brûlés),
découpage, fusion, extraction audio, GIF animés, filtres (échelle, recadrage, rotation,
luminosité, débruitage), normalisation EBU R128, accélération matérielle (NVENC/QSV/VAAPI),
file d'attente par lots, commande personnalisée, 11 thèmes + thèmes personnalisables enregistrables.</p>
"""


class AboutPage(QWidget):
    def __init__(self):
        super().__init__()
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 20, 24, 20)
        t = QLabel("ℹ️ À propos")
        t.setObjectName("title")
        layout.addWidget(t)

        area = QScrollArea()
        area.setWidgetResizable(True)
        inner = QLabel(ABOUT_HTML)
        from PyQt6.QtCore import Qt as _Qt
        inner.setTextFormat(_Qt.TextFormat.RichText)
        inner.setWordWrap(True)
        area.setWidget(inner)
        layout.addWidget(area, stretch=1)

        env = ffmpeg_version()
        path = find_ffmpeg() or "non détecté"
        lbl = QLabel(f"<b>Environnement :</b> {env}<br><b>Chemin ffmpeg :</b> {path}")
        lbl.setObjectName("subtitle")
        lbl.setWordWrap(True)
        layout.addWidget(lbl)

        b = QPushButton("Afficher le disclaimer complet")
        b.clicked.connect(self._show_disclaimer)
        layout.addWidget(b)

    def _show_disclaimer(self):
        from pathlib import Path
        p = Path(__file__).resolve().parents[2] / "docs" / "DISCLAIMER.md"
        txt = p.read_text(encoding="utf-8") if p.exists() else "(fichier introuvable)"
        box = QMessageBox(self)
        box.setWindowTitle("TurboFFMPEG — Disclaimer (GPL-3.0)")
        box.setTextFormat(__import__("PyQt6.QtCore", fromlist=["Qt"]).Qt.TextFormat.RichText)
        box.setText("<pre>" + txt.replace("&", "&amp;").replace("<", "&lt;") + "</pre>")
        box.exec()
