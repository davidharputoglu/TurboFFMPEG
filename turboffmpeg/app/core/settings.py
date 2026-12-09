#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Paramètres persistants de TurboFFMPEG (JSON dans le dossier de config utilisateur).

Chemins conformes aux conventions :
- Windows : %APPDATA%/TurboFFMPEG
- Linux/RPi : ~/.config/TurboFFMPEG
- macOS : ~/Library/Application Support/TurboFFMPEG
"""
import json
import os
import sys
from pathlib import Path

APP_DIR_NAME = "TurboFFMPEG"


def config_dir() -> Path:
    if sys.platform.startswith("win"):
        base = Path(os.environ.get("APPDATA", Path.home() / "AppData" / "Roaming"))
    elif sys.platform == "darwin":
        base = Path.home() / "Library" / "Application Support"
    else:
        base = Path(os.environ.get("XDG_CONFIG_HOME", Path.home() / ".config"))
    d = base / APP_DIR_NAME
    d.mkdir(parents=True, exist_ok=True)
    return d


DEFAULTS = {
    "theme": "turquoise",
    "custom_themes": {},          # nom -> palette dict
    "disclaimer_accepted": False,
    "first_run": True,
    "language": "fr",
    "output_dir": "",             # vide = à côté du fichier source
    "overwrite_mode": "ask",      # ask | always | never
    "hardware_accel": "auto",     # auto | none | nvenc | qsv | vaapi | videotoolbox
    "threads": 0,                 # 0 = auto
    "priority": "normal",         # idle | low | normal | high
    "encode_preset": "medium",    # ultrafast..veryslow
    "crf": 23,
    "audio_bitrate": "192k",
    "container_default": "mp4",
    "concurrent_jobs": 1,
    "confirm_destructive": True,
    "log_level": "info",
    "window_geometry": "",
    "last_input_dir": "",
}


class Settings:
    def __init__(self):
        self.path = config_dir() / "settings.json"
        self.data = dict(DEFAULTS)
        self.load()

    def load(self):
        try:
            if self.path.exists():
                with open(self.path, "r", encoding="utf-8") as f:
                    saved = json.load(f)
                self.data.update(saved)
        except Exception:
            pass

    def save(self):
        tmp = self.path.with_suffix(".json.tmp")
        with open(tmp, "w", encoding="utf-8") as f:
            json.dump(self.data, f, indent=2, ensure_ascii=False)
        tmp.replace(self.path)

    def get(self, key, default=None):
        return self.data.get(key, DEFAULTS.get(key, default))

    def set(self, key, value):
        self.data[key] = value
        self.save()

    # -- thèmes personnalisés -------------------------------------------------
    @property
    def themes_dir(self) -> Path:
        d = config_dir() / "themes"
        d.mkdir(exist_ok=True)
        return d

    def save_custom_theme(self, name: str, palette: dict):
        f = self.themes_dir / f"{name.lower().replace(' ', '_')}.json"
        with open(f, "w", encoding="utf-8") as out:
            json.dump({"name": name, "palette": palette}, out, indent=2, ensure_ascii=False)

    def load_custom_themes(self) -> dict:
        result = {}
        for f in self.themes_dir.glob("*.json"):
            try:
                with open(f, "r", encoding="utf-8") as inp:
                    obj = json.load(inp)
                result[obj["name"]] = obj["palette"]
            except Exception:
                continue
        return result

    def delete_custom_theme(self, name: str):
        f = self.themes_dir / f"{name.lower().replace(' ', '_')}.json"
        if f.exists():
            f.unlink()
