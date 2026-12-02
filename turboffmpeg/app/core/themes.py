#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Bibliothèque de thèmes TurboFFMPEG — 10+ thèmes intégrés + personnalisables.

Chaque thème est une palette de couleurs utilisée pour générer le QSS (stylesheet)
ainsi que les couleurs d'aperçu dans l'éditeur de thèmes.
"""

PALETTE_KEYS = [
    "bg",          # fond principal
    "bg_alt",      # fond secondaire (panneaux, sidebar)
    "surface",     # cartes / champs
    "fg",          # texte principal
    "fg_muted",    # texte secondaire
    "accent",      # couleur d'accent (boutons principaux, surlignage)
    "accent_hover",
    "accent_text", # texte sur accent
    "border",
    "success",
    "warning",
    "error",
    "input_bg",
    "selection",
]

BUILTIN_THEMES = {
    "Turquoise (défaut)": {
        "bg": "#eef7f6", "bg_alt": "#dceeea", "surface": "#ffffff",
        "fg": "#123a37", "fg_muted": "#4f7a76", "accent": "#14b8a6",
        "accent_hover": "#0d9488", "accent_text": "#ffffff", "border": "#b9ddd8",
        "success": "#16a34a", "warning": "#d97706", "error": "#dc2626",
        "input_bg": "#ffffff", "selection": "#99f6e4",
    },
    "Sombre": {
        "bg": "#1e2529", "bg_alt": "#171d21", "surface": "#273136",
        "fg": "#e6eef0", "fg_muted": "#93a4ab", "accent": "#2dd4bf",
        "accent_hover": "#14b8a6", "accent_text": "#0b1416", "border": "#3a474e",
        "success": "#4ade80", "warning": "#fbbf24", "error": "#f87171",
        "input_bg": "#171d21", "selection": "#0f766e",
    },
    "Noir pur (OLED)": {
        "bg": "#000000", "bg_alt": "#0a0a0a", "surface": "#121212",
        "fg": "#f5f5f5", "fg_muted": "#8a8a8a", "accent": "#2dd4bf",
        "accent_hover": "#5eead4", "accent_text": "#000000", "border": "#262626",
        "success": "#22c55e", "warning": "#f59e0b", "error": "#ef4444",
        "input_bg": "#0a0a0a", "selection": "#115e59",
    },
    "Bleu nuit": {
        "bg": "#0f172a", "bg_alt": "#0b1120", "surface": "#1e293b",
        "fg": "#e2e8f0", "fg_muted": "#94a3b8", "accent": "#38bdf8",
        "accent_hover": "#0ea5e9", "accent_text": "#04121f", "border": "#334155",
        "success": "#34d399", "warning": "#fcd34d", "error": "#fb7185",
        "input_bg": "#0b1120", "selection": "#075985",
    },
    "Violet impérial": {
        "bg": "#1a1326", "bg_alt": "#140e1e", "surface": "#251a35",
        "fg": "#ede9fe", "fg_muted": "#a78bfa", "accent": "#a78bfa",
        "accent_hover": "#8b5cf6", "accent_text": "#1a1326", "border": "#3b2a55",
        "success": "#34d399", "warning": "#fbbf24", "error": "#f472b6",
        "input_bg": "#140e1e", "selection": "#6d28d9",
    },
    "Forêt": {
        "bg": "#f0f7f1", "bg_alt": "#dfeede", "surface": "#ffffff",
        "fg": "#14301c", "fg_muted": "#4b6b52", "accent": "#15803d",
        "accent_hover": "#166534", "accent_text": "#ffffff", "border": "#bcd8c0",
        "success": "#16a34a", "warning": "#ca8a04", "error": "#b91c1c",
        "input_bg": "#ffffff", "selection": "#bbf7d0",
    },
    "Rouge rubis": {
        "bg": "#1f1013", "bg_alt": "#180c0f", "surface": "#2c171c",
        "fg": "#ffe4e6", "fg_muted": "#b08a90", "accent": "#f43f5e",
        "accent_hover": "#e11d48", "accent_text": "#fff1f2", "border": "#46222a",
        "success": "#4ade80", "warning": "#fbbf24", "error": "#ef4444",
        "input_bg": "#180c0f", "selection": "#9f1239",
    },
    "Ambre doré": {
        "bg": "#fdf8ef", "bg_alt": "#f6ecd9", "surface": "#ffffff",
        "fg": "#3b2f13", "fg_muted": "#8a744a", "accent": "#d97706",
        "accent_hover": "#b45309", "accent_text": "#fffbeb", "border": "#e6d4ae",
        "success": "#15803d", "warning": "#d97706", "error": "#b91c1c",
        "input_bg": "#ffffff", "selection": "#fde68a",
    },
    "Gris ardoise": {
        "bg": "#f1f5f9", "bg_alt": "#e2e8f0", "surface": "#ffffff",
        "fg": "#1e293b", "fg_muted": "#64748b", "accent": "#475569",
        "accent_hover": "#334155", "accent_text": "#ffffff", "border": "#cbd5e1",
        "success": "#16a34a", "warning": "#d97706", "error": "#dc2626",
        "input_bg": "#ffffff", "selection": "#bfdbfe",
    },
    "Néon cyber": {
        "bg": "#0a0f14", "bg_alt": "#060a0e", "surface": "#101820",
        "fg": "#d1faf5", "fg_muted": "#5eead4", "accent": "#22d3ee",
        "accent_hover": "#06b6d4", "accent_text": "#04121a", "border": "#164e63",
        "success": "#4ade80", "warning": "#facc15", "error": "#fb7185",
        "input_bg": "#060a0e", "selection": "#0e7490",
    },
    "Rose poudré": {
        "bg": "#fdf2f5", "bg_alt": "#f8e1e8", "surface": "#ffffff",
        "fg": "#4a1d2b", "fg_muted": "#9c5c70", "accent": "#ec4899",
        "accent_hover": "#db2777", "accent_text": "#ffffff", "border": "#f2c4d4",
        "success": "#16a34a", "warning": "#d97706", "error": "#dc2626",
        "input_bg": "#ffffff", "selection": "#fbcfe8",
    },
}

DEFAULT_THEME_NAME = "Turquoise (défaut)"


def all_theme_names(settings=None) -> list:
    names = list(BUILTIN_THEMES.keys())
    if settings is not None:
        names += list(settings.load_custom_themes().keys())
    return names


def get_palette(name: str, settings=None) -> dict:
    if name in BUILTIN_THEMES:
        return BUILTIN_THEMES[name]
    if settings is not None:
        custom = settings.load_custom_themes()
        if name in custom:
            pal = dict(BUILTIN_THEMES[DEFAULT_THEME_NAME])
            pal.update(custom[name])
            return pal
    return BUILTIN_THEMES[DEFAULT_THEME_NAME]


def build_qss(palette: dict) -> str:
    """Génère un stylesheet Qt complet à partir d'une palette."""
    p = palette
    return f"""
* {{ font-family: 'Segoe UI', 'Ubuntu', 'Noto Sans', sans-serif; font-size: 10pt; }}
QMainWindow, QWidget {{ background-color: {p['bg']}; color: {p['fg']}; }}
QLabel#title {{ font-size: 16pt; font-weight: bold; color: {p['accent']}; }}
QLabel#subtitle {{ color: {p['fg_muted']}; }}

/* Sidebar */
QFrame#sidebar {{ background-color: {p['bg_alt']}; border-right: 1px solid {p['border']}; }}
QPushButton.nav {{ background: transparent; border: none; text-align: left;
    padding: 10px 14px; border-radius: 8px; color: {p['fg']}; font-size: 11pt; }}
QPushButton.nav:hover {{ background-color: {p['selection']}; }}
QPushButton.nav:checked {{ background-color: {p['accent']}; color: {p['accent_text']};
    font-weight: bold; }}

/* Panneaux & cartes */
QGroupBox {{ background-color: {p['surface']}; border: 1px solid {p['border']};
    border-radius: 10px; margin-top: 14px; padding: 10px; font-weight: bold; }}
QGroupBox::title {{ subcontrol-origin: margin; left: 12px; padding: 0 6px;
    color: {p['accent']}; }}
QFrame#card {{ background-color: {p['surface']}; border: 1px solid {p['border']};
    border-radius: 12px; }}

/* Boutons */
QPushButton {{ background-color: {p['surface']}; color: {p['fg']};
    border: 1px solid {p['border']}; border-radius: 8px; padding: 7px 16px; }}
QPushButton:hover {{ border-color: {p['accent']}; }}
QPushButton:pressed {{ background-color: {p['selection']}; }}
QPushButton:disabled {{ color: {p['fg_muted']}; }}
QPushButton#primary {{ background-color: {p['accent']}; color: {p['accent_text']};
    border: none; font-weight: bold; padding: 9px 20px; }}
QPushButton#primary:hover {{ background-color: {p['accent_hover']}; }}
QPushButton#danger {{ background-color: {p['error']}; color: white; border: none;
    font-weight: bold; }}

/* Champs */
QLineEdit, QComboBox, QSpinBox, QDoubleSpinBox, QPlainTextEdit, QTextEdit {{
    background-color: {p['input_bg']}; color: {p['fg']};
    border: 1px solid {p['border']}; border-radius: 7px; padding: 6px 8px;
    selection-background-color: {p['selection']}; }}
QLineEdit:focus, QComboBox:focus {{ border: 1px solid {p['accent']}; }}
QComboBox::drop-down {{ border: none; width: 22px; }}
QCheckBox, QRadioButton {{ spacing: 8px; }}
QCheckBox::indicator, QRadioButton::indicator {{ width: 16px; height: 16px;
    border: 2px solid {p['border']}; border-radius: 4px; background: {p['input_bg']}; }}
QRadioButton::indicator {{ border-radius: 9px; }}
QCheckBox::indicator:checked, QRadioButton::indicator:checked {{
    background-color: {p['accent']}; border-color: {p['accent']}; }}

/* Listes / tables */
QListWidget, QTreeWidget, QTableView {{ background-color: {p['surface']};
    border: 1px solid {p['border']}; border-radius: 8px;
    selection-background-color: {p['selection']}; selection-color: {p['fg']}; }}
QHeaderView::section {{ background-color: {p['bg_alt']}; color: {p['fg']};
    border: none; padding: 6px; font-weight: bold; }}

/* Onglets */
QTabBar::tab {{ background: {p['bg_alt']}; color: {p['fg_muted']};
    padding: 8px 18px; border: 1px solid {p['border']}; border-bottom: none;
    border-top-left-radius: 8px; border-top-right-radius: 8px; }}
QTabBar::tab:selected {{ background: {p['surface']}; color: {p['accent']};
    font-weight: bold; }}

/* Barre de progression */
QProgressBar {{ background-color: {p['bg_alt']}; border: 1px solid {p['border']};
    border-radius: 8px; text-align: center; color: {p['fg']}; height: 18px; }}
QProgressBar::chunk {{ background-color: {p['accent']}; border-radius: 7px; }}

/* Sliders */
QSlider::groove:horizontal {{ background: {p['bg_alt']}; height: 6px; border-radius: 3px; }}
QSlider::handle:horizontal {{ background: {p['accent']}; width: 16px; margin: -6px 0;
    border-radius: 8px; }}
QSlider::sub-page:horizontal {{ background: {p['accent']}; border-radius: 3px; }}

/* Menus, tooltips, scrollbars */
QMenuBar {{ background-color: {p['bg_alt']}; border-bottom: 1px solid {p['border']}; }}
QMenu {{ background-color: {p['surface']}; border: 1px solid {p['border']}; }}
QMenu::item:selected {{ background-color: {p['accent']}; color: {p['accent_text']}; }}
QToolTip {{ background-color: {p['surface']}; color: {p['fg']};
    border: 1px solid {p['accent']}; padding: 4px; }}
QScrollBar:vertical {{ background: {p['bg']}; width: 10px; margin: 0; }}
QScrollBar::handle:vertical {{ background: {p['border']}; min-height: 24px;
    border-radius: 5px; }}
QScrollBar::handle:vertical:hover {{ background: {p['accent']}; }}
QScrollBar::add-line, QScrollBar::sub-line {{ height: 0; width: 0; }}
QStatusBar {{ background-color: {p['bg_alt']}; color: {p['fg_muted']};
    border-top: 1px solid {p['border']}; }}
"""
