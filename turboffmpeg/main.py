#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
TurboFFMPEG — Interface graphique moderne pour FFmpeg.

Copyright (C) 2026 David HARPUTOGLU <kasparof57@gmail.com>
Avec l'aide de l'IA.

Ce programme est un logiciel libre : vous pouvez le redistribuer et/ou le modifier
selon les termes de la Licence Publique Générale GNU publiée par la Free Software
Foundation (version 3 ou toute version ultérieure).

See LICENSE (GPL-3.0) and docs/DISCLAIMER.md.
"""
import sys
import os

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from app.core.settings import Settings
from app.core.disclaimer import maybe_show_disclaimer
from app.ui.app import run


def main() -> int:
    settings = Settings()
    if not maybe_show_disclaimer(settings):
        return 0
    return run(settings)


if __name__ == "__main__":
    raise SystemExit(main())
