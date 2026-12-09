#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Fenêtre principale de TurboFFMPEG (PyQt6) — navigation par sidebar, pages, thèmes."""
import sys
from pathlib import Path

from PyQt6.QtCore import Qt
from PyQt6.QtGui import QFont, QIcon
from PyQt6.QtWidgets import (
    QApplication, QMainWindow, QWidget, QHBoxLayout, QVBoxLayout, QPushButton,
    QStackedWidget, QLabel, QFrame, QStatusBar, QMessageBox,
)

from app.core.themes import BUILTIN_THEMES, get_palette, build_qss, all_theme_names
from app.ui.pages_convert import ConvertPage
from app.ui.pages_subtitles import SubtitlesPage
from app.ui.pages_tools import ToolsPage
from app.ui.pages_queue import QueuePage
from app.ui.pages_settings import SettingsPage
from app.ui.pages_about import AboutPage


NAV_ITEMS = [
    ("🎬  Conversion", "convert"),
    ("💬  Sous-titres", "subtitles"),
    ("🛠  Outils", "tools"),
    ("📋  File d'attente", "queue"),
    ("⚙️  Paramètres", "settings"),
    ("ℹ️  À propos", "about"),
]


class MainWindow(QMainWindow):
    def __init__(self, settings):
        super().__init__()
        self.settings = settings
        self.setWindowTitle("TurboFFMPEG — Suite graphique FFmpeg")
        self.resize(1200, 760)
        self.setMinimumSize(940, 600)

        central = QWidget()
        self.setCentralWidget(central)
        root = QHBoxLayout(central)
        root.setContentsMargins(0, 0, 0, 0)
        root.setSpacing(0)

        # --- Sidebar ---------------------------------------------------------
        self.sidebar = QFrame(objectName="sidebar")
        self.sidebar.setFixedWidth(220)
        sb = QVBoxLayout(self.sidebar)
        sb.setContentsMargins(12, 18, 12, 12)

        logo = QLabel("⚡ TurboFFMPEG")
        logo.setObjectName("title")
        sb.addWidget(logo)
        ver = QLabel("v1.0.0 — GPL-3.0")
        ver.setObjectName("subtitle")
        sb.addWidget(ver)
        sb.addSpacing(18)

        self.nav_buttons = []
        for text, key in NAV_ITEMS:
            b = QPushButton(text)
            b.setProperty("class", "nav")
            b.setStyleSheet("")
            b.setCheckable(True)
            b.setCursor(Qt.CursorShape.PointingHandCursor)
            b.clicked.connect(lambda checked=False, k=key: self.goto(k))
            sb.addWidget(b)
            self.nav_buttons.append((b, key))
        sb.addStretch()

        theme_label = QLabel("Thème rapide :")
        theme_label.setObjectName("subtitle")
        sb.addWidget(theme_label)
        from PyQt6.QtWidgets import QComboBox
        self.theme_quick = QComboBox()
        self.theme_quick.addItems(all_theme_names(settings))
        current = settings.get("theme", "Turquoise (défaut)")
        if self.theme_quick.findText(current) >= 0:
            self.theme_quick.setCurrentText(current)
        self.theme_quick.currentTextChanged.connect(self.apply_theme)
        sb.addWidget(self.theme_quick)

        root.addWidget(self.sidebar)

        # --- Pages ------------------------------------------------------------
        self.stack = QStackedWidget()
        self.pages = {
            "convert": ConvertPage(settings),
            "subtitles": SubtitlesPage(settings),
            "tools": ToolsPage(settings),
            "queue": QueuePage(settings),
            "settings": SettingsPage(settings),
            "about": AboutPage(),
        }
        for p in self.pages.values():
            self.stack.addWidget(p)
        root.addWidget(self.stack, stretch=1)

        # --- Status bar --------------------------------------------------------
        self.setStatusBar(QStatusBar())
        from app.core.ffmpeg_engine import ffmpeg_version
        self.statusBar().showMessage(f"Prêt — {ffmpeg_version()}")

        self.apply_theme(settings.get("theme", "Turquoise (défaut)"))
        self.goto("convert")

    def goto(self, key: str):
        self.stack.setCurrentWidget(self.pages[key])
        for b, k in self.nav_buttons:
            b.setChecked(k == key)

    def apply_theme(self, name: str):
        palette = get_palette(name, self.settings)
        qss = build_qss(palette)
        # classes nav
        nav_extra = f"""
QPushButton[class="nav"] {{ background: transparent; border: none; text-align: left;
    padding: 10px 14px; border-radius: 8px; color: {palette['fg']}; font-size: 11pt; }}
QPushButton[class="nav"]:hover {{ background-color: {palette['selection']}; }}
QPushButton[class="nav"]:checked {{ background-color: {palette['accent']};
    color: {palette['accent_text']}; font-weight: bold; }}
"""
        QApplication.instance().setStyleSheet(qss + nav_extra)
        self.settings.set("theme", name)

    def refresh_themes(self):
        cur = self.settings.get("theme")
        self.theme_quick.blockSignals(True)
        self.theme_quick.clear()
        self.theme_quick.addItems(all_theme_names(self.settings))
        if cur:
            self.theme_quick.setCurrentText(cur)
        self.theme_quick.blockSignals(False)


def run(settings) -> int:
    app = QApplication(sys.argv)
    app.setApplicationName("TurboFFMPEG")
    app.setOrganizationName("David HARPUTOGLU")
    font = QFont("Segoe UI", 10)
    app.setFont(font)
    win = MainWindow(settings)
    win.show()
    return app.exec()
