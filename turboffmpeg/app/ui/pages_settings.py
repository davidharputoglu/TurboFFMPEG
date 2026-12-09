#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Page Paramètres : général, encodage, thèmes (bibliothèque + éditeur personnalisable)."""
from PyQt6.QtCore import Qt
from PyQt6.QtGui import QColor, QPixmap, QPainter
from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QPushButton, QLabel, QComboBox,
    QSpinBox, QLineEdit, QFormLayout, QGroupBox, QTabWidget, QListWidget,
    QFileDialog, QMessageBox, QDialog, QDialogButtonBox, QGridLayout,
)

from app.core.themes import BUILTIN_THEMES, PALETTE_KEYS, get_palette, DEFAULT_THEME_NAME


LABELS = {
    "bg": "Fond", "bg_alt": "Fond secondaire", "surface": "Surface",
    "fg": "Texte", "fg_muted": "Texte atténué", "accent": "Accent",
    "accent_hover": "Accent (survol)", "accent_text": "Texte sur accent",
    "border": "Bordures", "success": "Succès", "warning": "Alerte",
    "error": "Erreur", "input_bg": "Fond des champs", "selection": "Sélection",
}


class ThemeEditorDialog(QDialog):
    """Éditeur de palette : modifie chaque couleur et prévisualise le thème."""

    def __init__(self, parent, name, palette):
        super().__init__(parent)
        self.setWindowTitle(f"Éditeur de thème — {name}")
        self.resize(720, 540)
        self.palette = dict(palette)
        layout = QHBoxLayout(self)

        grid = QGridLayout()
        self.swatches = {}
        for i, key in enumerate(PALETTE_KEYS):
            r, c = divmod(i, 2)
            lbl = QLabel(LABELS.get(key, key))
            btn = QPushButton(self.palette.get(key, "#000000"))
            btn.setStyleSheet(f"background:{self.palette.get(key)}; color:white; min-height:28px;")
            btn.clicked.connect(lambda checked=False, k=key: self.pick(k))
            grid.addWidget(lbl, r, c * 2)
            grid.addWidget(btn, r, c * 2 + 1)
            self.swatches[key] = btn
        left = QWidget(); left.setLayout(grid)
        layout.addWidget(left, stretch=1)

        right = QVBoxLayout()
        right.addWidget(QLabel("Aperçu :"))
        self.preview = QLabel()
        self.preview.setMinimumSize(220, 300)
        right.addWidget(self.preview, stretch=1)
        layout.addLayout(right, stretch=1)

        buttons = QDialogButtonBox(QDialogButtonBox.StandardButton.Save |
                                   QDialogButtonBox.StandardButton.Cancel)
        buttons.accepted.connect(self.accept)
        buttons.rejected.connect(self.reject)
        vbox = QVBoxLayout(self)
        # place buttons at bottom of whole dialog
        layout.addWidget(buttons, 0, Qt.AlignmentFlag.AlignBottom)
        self._render_preview()

    def pick(self, key):
        init = QColor(self.palette.get(key, "#888888"))
        c = QColorDialog_getColor(init, self, f"Choisir {LABELS.get(key, key)}")
        if c.isValid():
            self.palette[key] = c.name()
            self.swatches[key].setText(c.name())
            self.swatches[key].setStyleSheet(f"background:{c.name()}; color:white; min-height:28px;")
            self._render_preview()

    def _render_preview(self):
        p = self.palette
        pm = QPixmap(220, 300)
        pm.fill(QColor(p.get("bg", "#ffffff")))
        pr = QPainter(pm)
        pr.setBrush(QColor(p.get("bg_alt", "#eeeeee"))); pr.setPen(Qt.PenStyle.NoPen)
        pr.drawRoundedRect(10, 10, 200, 60, 10, 10)
        pr.setBrush(QColor(p.get("accent", "#14b8a6")))
        pr.drawRoundedRect(10, 90, 90, 36, 8, 8)
        pr.setBrush(QColor(p.get("surface", "#ffffff")))
        pr.drawRoundedRect(110, 90, 100, 36, 8, 8)
        pr.setBrush(QColor(p.get("error", "#dc2626")))
        pr.drawRoundedRect(10, 140, 90, 36, 8, 8)
        pr.setBrush(QColor(p.get("selection", "#99f6e4")))
        pr.drawRoundedRect(110, 140, 100, 36, 8, 8)
        pr.setPen(QColor(p.get("fg", "#000000")))
        pr.drawText(20, 210, "Texte principal")
        pr.setPen(QColor(p.get("fg_muted", "#666666")))
        pr.drawText(20, 235, "Texte secondaire")
        pr.end()
        self.preview.setPixmap(pm)


def QColorDialog_getColor(initial, parent, title):
    from PyQt6.QtWidgets import QColorDialog
    return QColorDialog.getColor(initial, parent, title)


class SettingsPage(QWidget):
    def __init__(self, settings):
        super().__init__()
        self.settings = settings
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 20, 24, 20)
        t = QLabel("⚙️ Paramètres")
        t.setObjectName("title")
        layout.addWidget(t)

        tabs = QTabWidget()
        layout.addWidget(tabs)
        tabs.addTab(self._general_tab(), "Général")
        tabs.addTab(self._encode_tab(), "Encodage")
        tabs.addTab(self._themes_tab(), "Thèmes 🎨")
        tabs.addTab(self._legal_tab(), "Licence & mentions")

    # ------------------------------------------------------------- général
    def _general_tab(self):
        w = QWidget(); f = QFormLayout(w)
        self.out_dir = QLineEdit(self.settings.get("output_dir", ""))
        b = QPushButton("…")
        b.clicked.connect(self._pick_outdir)
        row = QHBoxLayout(); row.addWidget(self.out_dir, stretch=1); row.addWidget(b)
        f.addRow("Dossier de sortie par défaut :", row)
        self.overwrite = QComboBox()
        self.overwrite.addItems(["ask", "always", "never"])
        self.overwrite.setCurrentText(self.settings.get("overwrite_mode", "ask"))
        f.addRow("Écrasement des fichiers existants :", self.overwrite)
        self.lang = QComboBox(); self.lang.addItems(["fr", "en"]); self.lang.setCurrentText(self.settings.get("language", "fr"))
        f.addRow("Langue (interface à venir) :", self.lang)
        btn = QPushButton("💾 Enregistrer les paramètres")
        btn.setObjectName("primary")
        btn.clicked.connect(self.save_general)
        f.addRow(btn)
        return w

    def _pick_outdir(self):
        d = QFileDialog.getExistingDirectory(self, "Dossier de sortie")
        if d:
            self.out_dir.setText(d)

    def save_general(self):
        self.settings.set("output_dir", self.out_dir.text().strip())
        self.settings.set("overwrite_mode", self.overwrite.currentText())
        self.settings.set("language", self.lang.currentText())
        QMessageBox.information(self, "TurboFFMPEG", "Paramètres enregistrés ✔")

    # ------------------------------------------------------------ encodage
    def _encode_tab(self):
        w = QWidget(); f = QFormLayout(w)
        self.hw = QComboBox()
        self.hw.addItems(["auto", "none", "nvenc", "qsv", "vaapi", "videotoolbox"])
        self.hw.setCurrentText(self.settings.get("hardware_accel", "auto"))
        f.addRow("Accélération matérielle :", self.hw)
        self.preset = QComboBox()
        self.preset.addItems(["ultrafast", "superfast", "veryfast", "faster", "fast",
                              "medium", "slow", "slower", "veryslow"])
        self.preset.setCurrentText(self.settings.get("encode_preset", "medium"))
        f.addRow("Preset x264/x265 :", self.preset)
        self.crf = QSpinBox(); self.crf.setRange(0, 51)
        self.crf.setValue(int(self.settings.get("crf", 23)))
        f.addRow("CRF par défaut :", self.crf)
        self.threads = QSpinBox(); self.threads.setRange(0, 64)
        self.threads.setValue(int(self.settings.get("threads", 0)))
        self.threads.setSpecialValueText("Auto")
        f.addRow("Threads (0 = auto) :", self.threads)
        self.abr = QComboBox(); self.abr.addItems(["96k", "128k", "160k", "192k", "256k", "320k"])
        self.abr.setCurrentText(self.settings.get("audio_bitrate", "192k"))
        f.addRow("Débit audio par défaut :", self.abr)
        btn = QPushButton("💾 Enregistrer")
        btn.setObjectName("primary")
        btn.clicked.connect(self.save_encode)
        f.addRow(btn)
        return w

    def save_encode(self):
        self.settings.set("hardware_accel", self.hw.currentText())
        self.settings.set("encode_preset", self.preset.currentText())
        self.settings.set("crf", self.crf.value())
        self.settings.set("threads", self.threads.value())
        self.settings.set("audio_bitrate", self.abr.currentText())
        QMessageBox.information(self, "TurboFFMPEG", "Paramètres d'encodage enregistrés ✔")

    # -------------------------------------------------------------- thèmes
    def _themes_tab(self):
        w = QWidget(); v = QVBoxLayout(w)
        v.addWidget(QLabel("Bibliothèque de thèmes (thème principal : Turquoise) :"))
        self.theme_list = QListWidget()
        names = list(BUILTIN_THEMES.keys()) + list(self.settings.load_custom_themes().keys())
        self.theme_list.addItems(names)
        cur = self.settings.get("theme", DEFAULT_THEME_NAME)
        self.theme_list.setCurrentRow(names.index(cur) if cur in names else 0)
        v.addWidget(self.theme_list, stretch=1)

        row = QHBoxLayout()
        b_apply = QPushButton("✅ Appliquer le thème sélectionné")
        b_apply.setObjectName("primary")
        b_apply.clicked.connect(self.apply_selected_theme)
        b_edit = QPushButton("✏ Éditer / créer un thème dérivé…")
        b_edit.clicked.connect(self.edit_theme)
        b_del = QPushButton("🗑 Supprimer le thème personnalisé")
        b_del.clicked.connect(self.delete_theme)
        row.addWidget(b_apply); row.addWidget(b_edit); row.addWidget(b_del)
        v.addLayout(row)
        return w

    def apply_selected_theme(self):
        name = self.theme_list.currentItem().text()
        win = self.window()
        if hasattr(win, "apply_theme"):
            win.apply_theme(name)
        self.theme_list.clear()
        names = list(BUILTIN_THEMES.keys()) + list(self.settings.load_custom_themes().keys())
        self.theme_list.addItems(names)
        self.theme_list.setCurrentRow(names.index(name) if name in names else 0)

    def edit_theme(self):
        current = self.theme_list.currentItem()
        base_name = current.text() if current else DEFAULT_THEME_NAME
        dlg = ThemeEditorDialog(self, base_name, get_palette(base_name, self.settings))
        if dlg.exec() == QDialog.DialogCode.Accepted:
            name, ok = QInputDialog_getText(self, "Nouveau thème", "Nom du thème enregistré :",
                                            f"{base_name} (perso)")
            if ok and name.strip():
                self.settings.save_custom_theme(name.strip(), dlg.palette)
                self.theme_list.clear()
                names = list(BUILTIN_THEMES.keys()) + list(self.settings.load_custom_themes().keys())
                self.theme_list.addItems(names)
                if name.strip() in names:
                    self.theme_list.setCurrentRow(names.index(name.strip()))
                QMessageBox.information(self, "TurboFFMPEG",
                                        f"Thème « {name.strip()} » enregistré ✔\n"
                                        "(~/.config/TurboFFMPEG/themes/)")

    def delete_theme(self):
        item = self.theme_list.currentItem()
        if not item or item.text() in BUILTIN_THEMES:
            QMessageBox.warning(self, "TurboFFMPEG", "Les thèmes intégrés ne peuvent pas être supprimés.")
            return
        self.settings.delete_custom_theme(item.text())
        self.theme_list.takeItem(self.theme_list.currentRow())

    # --------------------------------------------------------------- legal
    def _legal_tab(self):
        w = QWidget(); v = QVBoxLayout(w)
        info = QLabel(
            "<b>Licence :</b> GNU GPL version 3.0 — code source libre et redistribuable.<br><br>"
            "<b>Auteur :</b> David HARPUTOGLU — kasparof57@gmail.com<br>"
            "<i>Développé avec l'aide de l'IA.</i><br><br>"
            "<b>FFmpeg</b> est un logiciel tiers (LGPL/GPL v2+) utilisé par cette application ; "
            "il reste sous sa propre licence.<br><br>"
            "<b>Disclaimer :</b> TurboFFMPEG est fourni sans aucune garantie. Sauvegardez vos fichiers. "
            "N'utilisez ce logiciel que sur des contenus dont vous détenez les droits."
        )
        info.setWordWrap(True)
        v.addWidget(info)
        b1 = QPushButton("📄 Ouvrir LICENSE (GPL-3.0)…")
        b1.clicked.connect(lambda: self._open_doc("LICENSE"))
        b2 = QPushButton("⚠ Ouvrir le DISCLAIMER…")
        b2.clicked.connect(lambda: self._open_doc("docs/DISCLAIMER.md"))
        v.addWidget(b1); v.addWidget(b2)
        b3 = QPushButton("Réafficher le disclaimer au prochain démarrage")
        b3.clicked.connect(lambda: (self.settings.set("disclaimer_accepted", False),
                                    QMessageBox.information(self, "TurboFFMPEG", "Le disclaimer sera redemandé au prochain lancement.")))
        v.addWidget(b3)
        v.addStretch()
        return w

    def _open_doc(self, rel):
        from pathlib import Path
        root = Path(__file__).resolve().parents[2]
        p = root / rel
        if p.exists():
            try:
                if Qt.__module__ and hasattr(self, "settings"):
                    pass
                import subprocess, sys, os
                if sys.platform.startswith("win"):
                    os.startfile(str(p))
                elif sys.platform == "darwin":
                    subprocess.run(["open", str(p)])
                else:
                    subprocess.run(["xdg-open", str(p)])
            except Exception as e:
                QMessageBox.warning(self, "TurboFFMPEG", f"Impossible d'ouvrir : {e}")
        else:
            QMessageBox.information(self, "TurboFFMPEG", f"Fichier introuvable : {p}")


def QInputDialog_getText(parent, title, label, text=""):
    from PyQt6.QtWidgets import QInputDialog
    return QInputDialog.getText(parent, title, label, text=text)
