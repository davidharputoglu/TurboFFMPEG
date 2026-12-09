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

        t = QLabel("💬 Sous-titres : ajouter, supprimer ou extraire")
        t.setObjectName("title")
        layout.addWidget(t)
        s = QLabel("Ajoutez un fichier .srt/.ass/.vtt (piste interne MKV/MP4/WebM ou brûlé dans l'image), "
                   "supprimez les pistes embarquées, ou extrayez-les en fichier externe.")
        s.setObjectName("subtitle")
        layout.addWidget(s)

        op_box = QGroupBox("Opération")
        op_lay = QVBoxLayout(op_box)
        self.radio_add = QRadioButton("Ajouter des sous-titres (fichier externe)")
        self.radio_remove = QRadioButton("Supprimer toutes les pistes de sous-titres (rapide, sans ré-encodage)")
        self.radio_extract = QRadioButton("Extraire une piste embarquée vers un fichier .srt (sans ré-encodage)")
        self.radio_add.setChecked(True)
        grp_op = QButtonGroup(self)
        for r in (self.radio_add, self.radio_remove, self.radio_extract):
            grp_op.addButton(r)
            op_lay.addWidget(r)
        layout.addWidget(op_box)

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
        self.sub_row_widget = sub_row.parentWidget() or self.sub_edit
        layout.addWidget(box)

        # Sélection de piste pour l'extraction
        ext_row = QHBoxLayout()
        ext_row.addWidget(QLabel("Piste à extraire :"))
        self.track_combo = QComboBox()
        self.btn_detect = QPushButton("Détecter les pistes")
        self.btn_detect.clicked.connect(self.detect_tracks)
        ext_row.addWidget(self.track_combo, stretch=1)
        ext_row.addWidget(self.btn_detect)
        self.ext_row_widget = QWidget()
        el = QHBoxLayout(self.ext_row_widget)
        el.setContentsMargins(0, 0, 0, 0)
        el.addLayout(ext_row)
        layout.addWidget(self.ext_row_widget)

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
        self.mode_box = mode_box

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
        self.btn_run = QPushButton("▶ Lancer l'opération")
        self.btn_run.setObjectName("primary")
        self.btn_run.setMinimumHeight(44)
        self.btn_run.clicked.connect(self.run_job)
        run_row.addWidget(self.btn_run)
        layout.addLayout(run_row)
        layout.addStretch()

        # Connexions changement d'opération
        for r in (self.radio_add, self.radio_remove, self.radio_extract):
            r.toggled.connect(self._update_ui)
        self._update_ui()

    def _update_ui(self):
        add = self.radio_add.isChecked()
        rem = self.radio_remove.isChecked()
        ext = self.radio_extract.isChecked()
        self.sub_edit.setEnabled(add)
        self.mode_box.setVisible(add)
        self.ext_row_widget.setVisible(ext)
        if add:
            self.btn_run.setText("▶ Ajouter les sous-titres")
        elif rem:
            self.btn_run.setText("▶ Supprimer les sous-titres")
        else:
            self.btn_run.setText("▶ Extraire la piste")

    def detect_tracks(self):
        vid = self.video_edit.text().strip()
        if not vid or not Path(vid).exists():
            QMessageBox.warning(self, "TurboFFMPEG", "Choisissez d'abord une vidéo existante.")
            return
        from app.core.ffmpeg_engine import probe
        info = probe(vid)
        self.track_combo.clear()
        i = 0
        for st in info.get("streams", []):
            if st.get("codec_type") == "subtitle":
                tags = st.get("tags", {})
                lang = tags.get("language") or tags.get("LANGUAGES") or "?"
                codec = st.get("codec_name", "?")
                title = tags.get("title", "")
                self.track_combo.addItem(f"Piste {i} — {lang} ({codec}) {title}".strip())
                self.track_combo.setItemData(i, i)
                i += 1
        if i == 0:
            QMessageBox.information(self, "TurboFFMPEG", "Aucune piste de sous-titres embarquée trouvée.")
        else:
            self.radio_extract.setChecked(True)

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
        vid = self.video_edit.text().strip()
        src = Path(vid) if vid else None
        if not vid or not src.exists():
            QMessageBox.warning(self, "TurboFFMPEG", "Choisissez une vidéo existante.")
            return

        # --- Suppression des pistes de sous-titres --------------------------
        if self.radio_remove.isChecked():
            out = self.out_edit.text().strip() or str(src.parent / (src.stem + "_nosubs" + src.suffix))
            spec = JobSpec("subtitles", [vid], out, {"mode": "remove"})
            self._enqueue(f"SUPPR. SOUS-TITRES {src.name}", spec)
            return

        # --- Extraction d'une piste -----------------------------------------
        if self.radio_extract.isChecked():
            if self.track_combo.count() == 0:
                self.detect_tracks()
                if self.track_combo.count() == 0:
                    return
            idx = self.track_combo.currentData() or 0
            out = self.out_edit.text().strip() or str(src.parent / f"{src.stem}_track{idx}.srt")
            if Path(out).suffix.lower() not in (".srt", ".ass", ".ssa", ".vtt"):
                out += ".srt"
            codec_out = {"srt": "text", "ass": "ass", "ssa": "ass", "vtt": "webvtt"}.get(
                Path(out).suffix.lstrip(".").lower(), "text")
            spec = JobSpec("subtitles", [vid], out,
                           {"mode": "extract", "subtitle_index": idx, "extract_codec": codec_out})
            self._enqueue(f"EXTRACTION SOUS-TITRES {src.name}", spec)
            return

        # --- Ajout (mux ou burn-in) ------------------------------------------
        sub = self.sub_edit.text().strip()
        if not sub:
            QMessageBox.warning(self, "TurboFFMPEG", "Choisissez le fichier de sous-titres.")
            return
        burn = self.radio_burn.isChecked()
        if burn:
            out = self.out_edit.text().strip() or str(src.parent / (src.stem + "_subbed.mkv"))
            opts = {"subtitles_burn": True, "subtitle_file": sub,
                    "subtitle_style": f"FontSize={self.font_size.currentText()}"}
            kind = "convert"
        else:
            out = self.out_edit.text().strip() or str(src.parent / (src.stem + "_subs.mkv"))
            if Path(out).suffix.lower() not in (".mkv", ".webm", ".mp4"):
                out += ".mkv"
            # Mux : on produit un MKV propre (vidéo/audio copiés + piste de sous-titres)
            opts = {"mode": "add", "lang": LANGS.get(self.lang.currentText(), "fre"),
                    "video_codec": "copy"}
            kind = "subtitles"
        spec = JobSpec(kind, [vid, sub], out, opts)
        self._enqueue(f"AJOUT SOUS-TITRES {src.name}", spec)

    def _enqueue(self, label, spec):
        win = self.window()
        queue = getattr(win, "pages", {}).get("queue")
        if queue:
            queue.add_job(label, spec)
            win.goto("queue")
            queue.start_all()
