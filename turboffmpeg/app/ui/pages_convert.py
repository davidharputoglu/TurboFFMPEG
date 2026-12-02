#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Page Conversion : choix de fichiers, format cible, qualité, presets."""
from pathlib import Path

from PyQt6.QtCore import Qt
from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QPushButton, QLabel, QFileDialog,
    QListWidget, QComboBox, QSlider, QLineEdit, QGroupBox, QFormLayout,
    QCheckBox, QMessageBox,
)

from app.core.ffmpeg_engine import (VIDEO_CONTAINERS, AUDIO_CONTAINERS, probe,
                                    human_duration, JobSpec)


PRESETS = {
    "Personnalisé": {},
    "YouTube 1080p": {"format": "mp4", "crf": 20, "preset": "slow", "audio_bitrate": "192k"},
    "YouTube 720p": {"format": "mp4", "crf": 23, "preset": "medium", "audio_bitrate": "160k"},
    "Archive qualité max": {"format": "mkv", "crf": 16, "preset": "slow", "audio_bitrate": "320k"},
    "Compression forte": {"format": "mp4", "crf": 30, "preset": "fast", "audio_bitrate": "128k"},
    "Web léger (VP9)": {"format": "webm", "crf": 32, "preset": "good", "audio_bitrate": "128k"},
    "Audio MP3 320k": {"format": "mp3", "audio_bitrate": "320k"},
    "Audio FLAC sans perte": {"format": "flac"},
}


class ConvertPage(QWidget):
    def __init__(self, settings):
        super().__init__()
        self.settings = settings
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 20, 24, 20)
        layout.setSpacing(14)

        title = QLabel("🎬 Conversion audio / vidéo")
        title.setObjectName("title")
        layout.addWidget(title)
        sub = QLabel("Sélectionnez des fichiers, choisissez le format cible et la qualité. Le traitement par lots est supporté.")
        sub.setObjectName("subtitle")
        layout.addWidget(sub)

        # Fichiers
        files_box = QGroupBox("Fichiers sources")
        fb = QVBoxLayout(files_box)
        row = QHBoxLayout()
        btn_add = QPushButton("➕ Ajouter des fichiers…")
        btn_add.setObjectName("primary")
        btn_add.clicked.connect(self.add_files)
        btn_rm = QPushButton("🗑 Retirer la sélection")
        btn_rm.clicked.connect(self.remove_selected)
        btn_clear = QPushButton("Vider")
        btn_clear.clicked.connect(lambda: self.file_list.clear())
        row.addWidget(btn_add)
        row.addWidget(btn_rm)
        row.addWidget(btn_clear)
        row.addStretch()
        fb.addLayout(row)
        self.file_list = QListWidget()
        self.file_list.setSelectionMode(QListWidget.SelectionMode.ExtendedSelection)
        self.file_info = QLabel("")
        self.file_info.setObjectName("subtitle")
        fb.addWidget(self.file_list, stretch=1)
        fb.addWidget(self.file_info)
        layout.addWidget(files_box, stretch=1)

        # Options
        opt_box = QGroupBox("Format & qualité")
        form = QFormLayout(opt_box)

        self.preset = QComboBox()
        self.preset.addItems(PRESETS.keys())
        self.preset.currentTextChanged.connect(self._apply_preset)
        form.addRow("Preset :", self.preset)

        fmt_row = QHBoxLayout()
        self.format_combo = QComboBox()
        self.format_combo.addItems(VIDEO_CONTAINERS + AUDIO_CONTAINERS)
        self.format_combo.setCurrentText(settings.get("container_default", "mp4"))
        fmt_row.addWidget(self.format_combo)
        out_row_btn = QPushButton("Dossier de sortie…")
        out_row_btn.clicked.connect(self.pick_output_dir)
        self.out_dir = QLineEdit(settings.get("output_dir", ""))
        self.out_dir.setPlaceholderText("(vide = à côté du fichier source)")
        fmt_row.addWidget(out_row_btn)
        fmt_row.addWidget(self.out_dir, stretch=1)
        form.addRow("Format cible :", fmt_row)

        qrow = QHBoxLayout()
        self.crf = QSlider(Qt.Orientation.Horizontal)
        self.crf.setRange(0, 51)
        self.crf.setValue(int(settings.get("crf", 23)))
        self.crf.valueChanged.connect(lambda v: self.crf_lbl.setText(str(v)))
        self.crf_lbl = QLabel(str(self.crf.value()))
        qrow.addWidget(QLabel("Qualité CRF (bas = meilleure) :"))
        qrow.addWidget(self.crf, stretch=1)
        qrow.addWidget(self.crf_lbl)
        form.addRow(qrow)

        self.abr = QComboBox()
        self.abr.addItems(["96k", "128k", "160k", "192k", "256k", "320k"])
        self.abr.setCurrentText(settings.get("audio_bitrate", "192k"))
        form.addRow("Débit audio :", self.abr)

        self.no_audio = QCheckBox("Supprimer la piste audio")
        form.addRow("", self.no_audio)
        layout.addWidget(opt_box)

        run_row = QHBoxLayout()
        run_row.addStretch()
        btn_run = QPushButton("▶ Lancer la conversion")
        btn_run.setObjectName("primary")
        btn_run.setMinimumHeight(44)
        btn_run.clicked.connect(self.enqueue)
        run_row.addWidget(btn_run)
        layout.addLayout(run_row)

    # ------------------------------------------------------------------ utils
    def add_files(self):
        files, _ = QFileDialog.getOpenFileNames(
            self, "Choisir des fichiers média", "",
            "Médias (*.mp4 *.mkv *.avi *.mov *.webm *.mp3 *.flac *.wav *.ogg *.opus "
            "*.m4a *.ts *.flv *.wmv *.gif *.png *.jpg);;Tous (*)")
        for f in files:
            self.file_list.addItem(f)
        self._update_info()

    def remove_selected(self):
        for item in self.file_list.selectedItems():
            self.file_list.takeItem(self.file_list.row(item))
        self._update_info()

    def pick_output_dir(self):
        d = QFileDialog.getExistingDirectory(self, "Dossier de sortie")
        if d:
            self.out_dir.setText(d)

    def _update_info(self):
        count = self.file_list.count()
        if count == 0:
            self.file_info.setText("Aucun fichier.")
            return
        first = self.file_list.item(0).text()
        info = probe(first)
        dur = "?"
        if "format" in info:
            dur = human_duration(float(info["format"].get("duration", 0)))
        self.file_info.setText(f"{count} fichier(s) — aperçu du 1er : durée {dur}")

    def _apply_preset(self, name):
        p = PRESETS.get(name, {})
        if "format" in p:
            self.format_combo.setCurrentText(p["format"])
        if "crf" in p:
            self.crf.setValue(p["crf"])
        if "audio_bitrate" in p:
            self.abr.setCurrentText(p["audio_bitrate"])

    def enqueue(self):
        files = [self.file_list.item(i).text() for i in range(self.file_list.count())]
        if not files:
            QMessageBox.warning(self, "TurboFFMPEG", "Ajoutez d'abord au moins un fichier.")
            return
        win = self.window()
        fmt = self.format_combo.currentText()
        outdir = self.out_dir.text().strip()
        queue = getattr(win, "pages", {}).get("queue")
        for f in files:
            src = Path(f)
            out = (Path(outdir) if outdir else src.parent) / (src.stem + "_out." + fmt)
            spec = JobSpec("convert", [str(src)], str(out), {
                "format": fmt,
                "crf": self.crf.value(),
                "audio_bitrate": self.abr.currentText(),
                "remove_audio": self.no_audio.isChecked(),
            })
            if queue:
                queue.add_job(f"{src.name} → {fmt.upper()}", spec)
        if queue:
            win.goto("queue")
            queue.start_all()
