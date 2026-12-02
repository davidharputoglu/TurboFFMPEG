#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Page Sous-titres : incrustation (burn-in) ou piste interne muxée."""
from pathlib import Path

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QPushButton, QLabel, QFileDialog,
    QLineEdit, QGroupBox, QFormLayout, QRadioButton, QButtonGroup, QComboBox,
    QMessageBox,
)

from app.core.ffmpeg_engine import JobSpec


LANGS = {"français": "fre", "anglais": "eng", "espagnol": "spa", "allemand": "ger",
         "italien": "ita", "arabe": "ara", "portugais": "por", "russe": "rus"}


class SubtitlesPage(QWidget):
    def __init__(self, settings):
        super().__init__()
        self.settings = settings
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 20, 24, 20)
        layout.setSpacing(14)

        t = QLabel("💬 Ajouter des sous-titres")
        t.setObjectName("title")
        layout.addWidget(t)
        s = QLabel("Incrustez un fichier .srt/.ass/.vtt dans une vidéo, en piste interne (MKV/WebM/MP4) ou brûlé dans l'image (tous formats).")
        s.setObjectName("subtitle")
        layout.addWidget(s)

        box = QGroupBox("Fichiers")
        form = QFormLayout(box)
        vid_row = QHBoxLayout()
        self.video_edit = QLineEdit()
        self.video_edit.setPlaceholderText("Vidéo source…")
        b1 = QPushButton("Parcourir…")
        b1.clicked.connect(self.pick_video)
        vid_row.addWidget(self.video_edit, stretch=1)
        vid_row.addWidget(b1)
        form.addRow("Vidéo :", vid_row)

        sub_row = QHBoxLayout()
        self.sub_edit = QLineEdit()
        self.sub_edit.setPlaceholderText("Fichier de sous-titres (.srt, .ass, .vtt)…")
        b2 = QPushButton("Parcourir…")
        b2.clicked.connect(self.pick_sub)
        sub_row.addWidget(self.sub_edit, stretch=1)
        sub_row.addWidget(b2)
        form.addRow("Sous-titres :", sub_row)
        layout.addWidget(box)

        mode_box = QGroupBox("Mode d'ajout")
        mb = QVBoxLayout(mode_box)
        self.radio_mux = QRadioButton("Piste interne (recommandé — modifiable/désactivable, MKV/MP4/WebM)")
        self.radio_burn = QRadioButton("Brûlés dans l'image (visible en permanence, tous lecteurs)")
        self.radio_mux.setChecked(True)
        grp = QButtonGroup(self)
        grp.addButton(self.radio_mux)
        grp.addButton(self.radio_burn)
        mb.addWidget(self.radio_mux)
        mb.addWidget(self.radio_burn)

        style_row = QHBoxLayout()
        style_row.addWidget(QLabel("Taille police (burn-in) :"))
        self.font_size = QComboBox()
        self.font_size.addItems(["16", "20", "22", "26", "32", "40"])
        self.font_size.setCurrentText("22")
        style_row.addWidget(self.font_size)
        style_row.addStretch()
        mb.addLayout(style_row)

        lang_row = QHBoxLayout()
        lang_row.addWidget(QLabel("Langue (piste interne) :"))
        self.lang = QComboBox()
        self.lang.addItems(LANGS.keys())
        lang_row.addWidget(self.lang)
        lang_row.addStretch()
        mb.addLayout(lang_row)
        layout.addWidget(mode_box)

        out_row = QHBoxLayout()
        self.out_edit = QLineEdit()
        self.out_edit.setPlaceholderText("Fichier de sortie (vide = auto)…")
        b3 = QPushButton("Choisir…")
        b3.clicked.connect(self.pick_out)
        out_row.addWidget(QLabel("Sortie :"))
        out_row.addWidget(self.out_edit, stretch=1)
        out_row.addWidget(b3)
        layout.addLayout(out_row)

        run_row = QHBoxLayout()
        run_row.addStretch()
        btn = QPushButton("▶ Ajouter les sous-titres")
        btn.setObjectName("primary")
        btn.setMinimumHeight(44)
        btn.clicked.connect(self.run_job)
        run_row.addWidget(btn)
        layout.addLayout(run_row)
        layout.addStretch()

    def pick_video(self):
        f, _ = QFileDialog.getOpenFileName(self, "Vidéo", "", "Vidéos (*.mp4 *.mkv *.avi *.mov *.webm *.ts);;Tous (*)")
        if f:
            self.video_edit.setText(f)

    def pick_sub(self):
        f, _ = QFileDialog.getOpenFileName(self, "Sous-titres", "", "Sous-titres (*.srt *.ass *.ssa *.vtt)")
        if f:
            self.sub_edit.setText(f)

    def pick_out(self):
        f, _ = QFileDialog.getSaveFileName(self, "Fichier de sortie", "", "MKV (*.mkv);;MP4 (*.mp4);;WebM (*.webm);;AVI (*.avi)")
        if f:
            self.out_edit.setText(f)

    def run_job(self):
        vid, sub = self.video_edit.text().strip(), self.sub_edit.text().strip()
        if not vid or not sub:
            QMessageBox.warning(self, "TurboFFMPEG", "Choisissez la vidéo et le fichier de sous-titres.")
            return
        burn = self.radio_burn.isChecked()
        src = Path(vid)
        if burn:
            out = self.out_edit.text().strip() or str(src.parent / (src.stem + "_subbed.mkv"))
            opts = {"subtitles_burn": True, "subtitle_file": sub,
                    "subtitle_style": f"FontSize={self.font_size.currentText()}"}
            kind = "convert"
        else:
            out = self.out_edit.text().strip() or str(src.parent / (src.stem + "_subs.mkv"))
            if Path(out).suffix.lower() not in (".mkv", ".webm", ".mp4"):
                out += ".mkv"
            opts = {"lang": LANGS.get(self.lang.currentText(), "fre"), "video_codec": "copy"}
            kind = "subtitles"
        spec = JobSpec(kind, [vid, sub], out, opts)
        win = self.window()
        queue = getattr(win, "pages", {}).get("queue")
        if queue:
            queue.add_job(f"SOUS-TITRES {src.name}", spec)
            win.goto("queue")
            queue.start_all()
