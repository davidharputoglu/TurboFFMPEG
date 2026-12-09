#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Page Outils : découpage, fusion, extraction audio, GIF, filtres, normalisation, commande personnalisée."""
import tempfile
from pathlib import Path

from PyQt6.QtCore import Qt
from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QPushButton, QLabel, QFileDialog,
    QLineEdit, QGroupBox, QFormLayout, QComboBox, QTabWidget, QListWidget,
    QMessageBox, QSlider, QCheckBox, QPlainTextEdit,
)

from app.core.ffmpeg_engine import JobSpec


class ToolsPage(QWidget):
    def __init__(self, settings):
        super().__init__()
        self.settings = settings
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 20, 24, 20)
        t = QLabel("🛠 Boîte à outils FFmpeg")
        t.setObjectName("title")
        layout.addWidget(t)

        tabs = QTabWidget()
        layout.addWidget(tabs)
        tabs.addTab(self._trim_tab(), "✂️ Découper")
        tabs.addTab(self._merge_tab(), "🔗 Fusionner")
        tabs.addTab(self._audio_tab(), "🎵 Extraire l'audio")
        tabs.addTab(self._gif_tab(), "🖼 GIF animé")
        tabs.addTab(self._filters_tab(), "🎨 Filtres vidéo")
        tabs.addTab(self._normalize_tab(), "🔊 Normaliser (EBU R128)")
        tabs.addTab(self._custom_tab(), "⌨ Commande personnalisée")

    def _pick(self, edit, filt="Tous (*)"):
        f, _ = QFileDialog.getOpenFileName(self, "Choisir un fichier", "", filt)
        if f:
            edit.setText(f)

    def _send(self, label, spec):
        win = self.window()
        queue = getattr(win, "pages", {}).get("queue")
        if queue:
            queue.add_job(label, spec)
            win.goto("queue")
            queue.start_all()

    # ---------------------------------------------------------------- découpe
    def _trim_tab(self):
        w = QWidget(); f = QFormLayout(w)
        self.trim_in = QLineEdit(); b = QPushButton("…")
        b.clicked.connect(lambda: self._pick(self.trim_in, "Vidéos/Audios (*.*)"))
        r = QHBoxLayout(); r.addWidget(self.trim_in, stretch=1); r.addWidget(b)
        f.addRow("Fichier :", r)
        self.trim_start = QLineEdit("00:00:00"); self.trim_end = QLineEdit("00:00:10")
        f.addRow("Début (HH:MM:SS) :", self.trim_start)
        f.addRow("Fin :", self.trim_end)
        self.trim_copy = QCheckBox("Copie sans réencodage (rapide, coupes approximatives)")
        self.trim_copy.setChecked(True)
        f.addRow("", self.trim_copy)
        btn = QPushButton("✂️ Découper")
        btn.setObjectName("primary")
        btn.clicked.connect(self._run_trim)
        f.addRow(btn)
        return w

    def _run_trim(self):
        src = self.trim_in.text().strip()
        if not src:
            QMessageBox.warning(self, "TurboFFMPEG", "Choisissez un fichier.")
            return
        p = Path(src)
        out = str(p.parent / (p.stem + "_trim" + p.suffix))
        opts = {"start": self.trim_start.text(), "end": self.trim_end.text()}
        if self.trim_copy.isChecked():
            opts["video_codec"] = "copy"
            opts["audio_codec"] = "copy"
        self._send(f"DÉCOUPE {p.name}", JobSpec("convert", [src], out, opts))

    # ------------------------------------------------------------------ fusion
    def _merge_tab(self):
        w = QWidget(); v = QVBoxLayout(w)
        self.merge_list = QListWidget()
        v.addWidget(QLabel("Fichiers dans l'ordre (mêmes codecs pour une copie rapide) :"))
        v.addWidget(self.merge_list, stretch=1)
        row = QHBoxLayout()
        ba = QPushButton("➕ Ajouter…"); ba.clicked.connect(self._merge_add)
        br = QPushButton("🗑 Retirer"); br.clicked.connect(lambda: [self.merge_list.takeItem(self.merge_list.row(i)) for i in self.merge_list.selectedItems()])
        bu = QPushButton("⬆ Monter"); bu.clicked.connect(lambda: self._merge_move(-1))
        bd = QPushButton("⬇ Descendre"); bd.clicked.connect(lambda: self._merge_move(1))
        for x in (ba, br, bu, bd):
            row.addWidget(x)
        row.addStretch()
        v.addLayout(row)
        btn = QPushButton("🔗 Fusionner")
        btn.setObjectName("primary")
        btn.clicked.connect(self._run_merge)
        v.addWidget(btn)
        return w

    def _merge_add(self):
        files, _ = QFileDialog.getOpenFileNames(self, "Fichiers à fusionner", "", "Médias (*.*)")
        for f in files:
            self.merge_list.addItem(f)

    def _merge_move(self, delta):
        row = self.merge_list.currentRow()
        if row < 0:
            return
        new = row + delta
        if 0 <= new < self.merge_list.count():
            it = self.merge_list.takeItem(row)
            self.merge_list.insertItem(new, it)
            self.merge_list.setCurrentRow(new)

    def _run_merge(self):
        files = [self.merge_list.item(i).text() for i in range(self.merge_list.count())]
        if len(files) < 2:
            QMessageBox.warning(self, "TurboFFMPEG", "Ajoutez au moins 2 fichiers.")
            return
        lst = Path(tempfile.gettempdir()) / "tff_concat.txt"
        lst.write_text("".join(f"file '{Path(f).as_posix()}'\n" for f in files), encoding="utf-8")
        out = str(Path(files[0]).parent / (Path(files[0]).stem + "_merged.mkv"))
        self._send(f"FUSION {len(files)} fichiers", JobSpec("merge", [], out, {"concat_list": str(lst)}))

    # ------------------------------------------------------------- extraction
    def _audio_tab(self):
        w = QWidget(); f = QFormLayout(w)
        self.au_in = QLineEdit(); b = QPushButton("…")
        b.clicked.connect(lambda: self._pick(self.au_in, "Vidéos/Audios (*.*)"))
        r = QHBoxLayout(); r.addWidget(self.au_in, stretch=1); r.addWidget(b)
        f.addRow("Source :", r)
        self.au_fmt = QComboBox(); self.au_fmt.addItems(["mp3", "flac", "aac", "ogg", "opus", "wav", "m4a"])
        f.addRow("Format :", self.au_fmt)
        self.au_abr = QComboBox(); self.au_abr.addItems(["128k", "192k", "256k", "320k"]); self.au_abr.setCurrentText("192k")
        f.addRow("Débit :", self.au_abr)
        btn = QPushButton("🎵 Extraire")
        btn.setObjectName("primary")
        btn.clicked.connect(self._run_audio)
        f.addRow(btn)
        return w

    def _run_audio(self):
        src = self.au_in.text().strip()
        if not src:
            QMessageBox.warning(self, "TurboFFMPEG", "Choisissez un fichier.")
            return
        p = Path(src)
        fmt = self.au_fmt.currentText()
        out = str(p.parent / (p.stem + "." + fmt))
        self._send(f"AUDIO {p.name} → {fmt}", JobSpec("audio", [src], out, {"audio_bitrate": self.au_abr.currentText()}))

    # -------------------------------------------------------------------- gif
    def _gif_tab(self):
        w = QWidget(); f = QFormLayout(w)
        self.gif_in = QLineEdit(); b = QPushButton("…")
        b.clicked.connect(lambda: self._pick(self.gif_in, "Vidéos (*.*)"))
        r = QHBoxLayout(); r.addWidget(self.gif_in, stretch=1); r.addWidget(b)
        f.addRow("Vidéo :", r)
        self.gif_start = QLineEdit("00:00:00"); self.gif_dur = QLineEdit("5")
        f.addRow("Début :", self.gif_start)
        f.addRow("Durée (s) :", self.gif_dur)
        self.gif_w = QComboBox(); self.gif_w.addItems(["320", "480", "640", "800"]); self.gif_w.setCurrentText("480")
        f.addRow("Largeur px :", self.gif_w)
        btn = QPushButton("🖼 Créer le GIF")
        btn.setObjectName("primary")
        btn.clicked.connect(self._run_gif)
        f.addRow(btn)
        return w

    def _run_gif(self):
        src = self.gif_in.text().strip()
        if not src:
            QMessageBox.warning(self, "TurboFFMPEG", "Choisissez une vidéo.")
            return
        p = Path(src)
        out = str(p.parent / (p.stem + ".gif"))
        try:
            dur = float(self.gif_dur.text())
        except ValueError:
            dur = 5.0
        self._send(f"GIF {p.name}", JobSpec("gif", [src], out, {
            "start": self.gif_start.text(), "end": None, "width": int(self.gif_w.currentText()),
        }))

    # -------------------------------------------------------------- filtres
    def _filters_tab(self):
        w = QWidget(); f = QFormLayout(w)
        self.fi_in = QLineEdit(); b = QPushButton("…")
        b.clicked.connect(lambda: self._pick(self.fi_in, "Vidéos (*.*)"))
        r = QHBoxLayout(); r.addWidget(self.fi_in, stretch=1); r.addWidget(b)
        f.addRow("Vidéo :", r)
        self.fi_scale = QLineEdit(); self.fi_scale.setPlaceholderText("ex : 1920:-2 ou 1280x720")
        f.addRow("Redimensionner :", self.fi_scale)
        self.fi_crop = QLineEdit(); self.fi_crop.setPlaceholderText("largeur:hauteur:x:y")
        f.addRow("Recadrer :", self.fi_crop)
        self.fi_rot = QComboBox(); self.fi_rot.addItems(["aucune", "90", "180", "270"])
        f.addRow("Rotation :", self.fi_rot)
        self.fi_dn = QCheckBox("Débruitage (hqdn3d)")
        f.addRow("", self.fi_dn)
        btn = QPushButton("🎨 Appliquer les filtres")
        btn.setObjectName("primary")
        btn.clicked.connect(self._run_filters)
        f.addRow(btn)
        return w

    def _run_filters(self):
        src = self.fi_in.text().strip()
        if not src:
            QMessageBox.warning(self, "TurboFFMPEG", "Choisissez une vidéo.")
            return
        p = Path(src)
        scale = self.fi_scale.text().replace("x", ":").strip() or None
        opts = {}
        if scale:
            opts["scale"] = scale
        if self.fi_crop.text().strip():
            opts["crop"] = self.fi_crop.text().strip()
        if self.fi_rot.currentText() != "aucune":
            opts["rotate"] = self.fi_rot.currentText()
        if self.fi_dn.isChecked():
            opts["denoise"] = True
        out = str(p.parent / (p.stem + "_filtrees.mp4"))
        self._send(f"FILTRES {p.name}", JobSpec("convert", [src], out, opts))

    # ------------------------------------------------------------ normalisation
    def _normalize_tab(self):
        w = QWidget(); f = QFormLayout(w)
        self.no_in = QLineEdit(); b = QPushButton("…")
        b.clicked.connect(lambda: self._pick(self.no_in, "Vidéos/Audios (*.*)"))
        r = QHBoxLayout(); r.addWidget(self.no_in, stretch=1); r.addWidget(b)
        f.addRow("Fichier :", r)
        self.no_lufs = QComboBox(); self.no_lufs.addItems(["-14", "-16", "-18", "-23"])
        self.no_lufs.setCurrentText("-16")
        f.addRow("Cible LUFS :", self.no_lufs)
        btn = QPushButton("🔊 Normaliser le volume")
        btn.setObjectName("primary")
        btn.clicked.connect(self._run_norm)
        f.addRow(btn)
        return w

    def _run_norm(self):
        src = self.no_in.text().strip()
        if not src:
            QMessageBox.warning(self, "TurboFFMPEG", "Choisissez un fichier.")
            return
        p = Path(src)
        out = str(p.parent / (p.stem + "_norm" + p.suffix))
        self._send(f"NORMALISATION {p.name}", JobSpec("normalize", [src], out,
                                                      {"target_lufs": self.no_lufs.currentText()}))

    # ------------------------------------------------------ commande custom
    def _custom_tab(self):
        w = QWidget(); v = QVBoxLayout(w)
        v.addWidget(QLabel("Arguments ffmpeg (le -i de la source est ajouté automatiquement) :"))
        self.custom_args = QPlainTextEdit()
        self.custom_args.setPlaceholderText("-c:v libx264 -crf 20 -preset slow -c:a aac")
        v.addWidget(self.custom_args)
        r = QHBoxLayout()
        self.custom_in = QLineEdit(); b = QPushButton("Source…")
        b.clicked.connect(lambda: self._pick(self.custom_in))
        r.addWidget(self.custom_in, stretch=1); r.addWidget(b)
        v.addLayout(r)
        self.custom_out = QLineEdit(); bo = QPushButton("Sortie…")
        bo.clicked.connect(self._custom_out)
        r2 = QHBoxLayout(); r2.addWidget(self.custom_out, stretch=1); r2.addWidget(bo)
        v.addLayout(r2)
        btn = QPushButton("⌨ Lancer la commande")
        btn.setObjectName("primary")
        btn.clicked.connect(self._run_custom)
        v.addWidget(btn)
        return w

    def _custom_out(self):
        f, _ = QFileDialog.getSaveFileName(self, "Fichier de sortie")
        if f:
            self.custom_out.setText(f)

    def _run_custom(self):
        src, out = self.custom_in.text().strip(), self.custom_out.text().strip()
        args = self.custom_args.toPlainText().strip()
        if not (src and out and args):
            QMessageBox.warning(self, "TurboFFMPEG", "Renseignez source, arguments et sortie.")
            return
        self._send("COMMANDE PERSONNALISÉE", JobSpec("custom", [src], out, {"args": args.split()}))
