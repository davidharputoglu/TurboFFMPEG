#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
TurboFFMPEG CLI — version « headless » (sans interface graphique) de TurboFFMPEG,
pour serveurs, conteneurs Docker, Raspberry Pi en SSH, pipelines automatisés.

Copyright (C) 2026 David HARPUTOGLU <kasparof57@gmail.com>
Avec l'aide de l'IA.

Ce programme est un logiciel libre : vous pouvez le redistribuer et/ou le modifier
selon les termes de la Licence Publique Générale GNU publiée par la Free Software
Foundation (version 3 ou toute version ultérieure). Voir LICENSE et docs/DISCLAIMER.md.

Exemples :
    # Conversion
    python3 cli.py convert input.avi -o output.mp4 --crf 20 --preset fast

    # Incruster (burn-in) des sous-titres dans l'image
    python3 cli.py burn subs.srt video.mkv -o video_hardsub.mkv --fontsize 24

    # Ajouter une piste de sous-titres (mux, sans ré-encodage, MKV)
    python3 cli mux subs.srt video.mkv -o video_subs.mkv --lang fre

    # Supprimer toutes les pistes de sous-titres
    python3 cli.py remove video.mkv -o clean.mkv

    # Extraire une piste de sous-titres vers un fichier .srt
    python3 cli.py extract video.mkv -o sous.srt --index 0

    # Extraire l'audio
    python3 cli.py audio song.mp4 -o song.mp3 --bitrate 192k

    # Commande FFmpeg personnalisée (passes tous les arguments tels quels)
    python3 cli.py custom -i in.mp4 -vf "scale=1280:-2" out.mp4
"""
import argparse
import json
import sys
import os

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from app.core.settings import Settings
from app.core.ffmpeg_engine import JobSpec, FFRunner, probe, ffmpeg_version, find_ffmpeg


def _run(spec: JobSpec, settings: Settings, inputs_desc: str) -> int:
    cmd = spec.build_command(settings)
    print("$ " + " ".join(cmd), file=sys.stderr)
    total = 0.0
    for inp in spec.inputs:
        meta = probe(inp)
        try:
            total = max(total, float(meta.get("format", {}).get("duration", 0) or 0))
        except Exception:
            pass

    done_flag = {"code": None}

    def on_progress(pct):
        print(f"\r… {pct:5.1f} %", end="", file=sys.stderr, flush=True)

    def on_log(line):
        if settings.get("verbose"):
            print("   " + line, file=sys.stderr)

    def on_done(code, last):
        done_flag["code"] = code
        print(file=sys.stderr)
        if code != 0:
            print(f"ÉCHEC ({inputs_desc}) — code {code}\n{last}", file=sys.stderr)
        else:
            print(f"OK — {spec.output}")

    runner = FFRunner(cmd, total_seconds=total, on_progress=on_progress,
                      on_done=on_done, on_log=on_log)
    runner.run()
    return done_flag["code"] if done_flag["code"] is not None else 1


def main(argv=None) -> int:
    p = argparse.ArgumentParser(
        prog="turboffmpeg-cli",
        description="TurboFFMPEG CLI — FFmpeg sans interface graphique (Docker, serveur, RPi).",
        epilog="GPL-3.0 — David HARPUTOGLU <kasparof57@gmail.com>",
    )
    p.add_argument("--version", action="store_true", help="Affiche la version de FFmpeg détectée")
    p.add_argument("--probe", metavar="MEDIA", help="Métadonnées JSON d'un média (ffprobe)")
    sub = p.add_subparsers(dest="cmd")

    def common(sp):
        sp.add_argument("-o", "--output", required=True, help="Fichier de sortie")
        sp.add_argument("--crf", type=int, default=23)
        sp.add_argument("--preset", default="medium")
        sp.add_argument("--threads", type=int, default=0, help="0 = auto")
        sp.add_argument("--overwrite", action="store_true", help="Écraser la sortie si elle existe")
        sp.add_argument("-v", "--verbose", action="store_true", help="Logs FFmpeg complets")

    sp = sub.add_parser("convert", help="Conversion universelle (format déduit de -o)")
    sp.add_argument("inputs", nargs="+")
    common(sp)

    sp = sub.add_parser("burn", aliases=["hardsub"], help="Incruster des sous-titres dans l'image (ré-encodage)")
    sp.add_argument("subtitle"); sp.add_argument("video")
    sp.add_argument("--fontsize", type=int, default=24)
    sp.add_argument("--color", default="&H00FFFFFF", help="Couleur ASS (ex. &H00FFFFFF)")
    common(sp)

    sp = sub.add_parser("mux", aliases=["add"], help="Ajouter une piste de sous-titres (MKV/WebM/MP4, copier les flux)")
    sp.add_argument("subtitle"); sp.add_argument("video")
    sp.add_argument("--lang", default="fre")
    common(sp)

    sp = sub.add_parser("remove", help="Supprimer les pistes de sous-titres (-sn, copie rapide)")
    sp.add_argument("video")
    common(sp)

    sp = sub.add_parser("extract", help="Extraire une piste de sous-titres embarquée")
    sp.add_argument("video")
    sp.add_argument("--index", type=int, default=0)
    sp.add_argument("--codec", default="srt", choices=["srt", "ass", "webvtt"])
    common(sp)

    sp = sub.add_parser("audio", help="Extraire / convertir l'audio")
    sp.add_argument("inputs", nargs="+")
    sp.add_argument("--bitrate", default="192k")
    common(sp)

    sp = sub.add_parser("custom", help="Ligne de commande FFmpeg personnalisée (arguments bruts)")
    sp.add_argument("args", nargs=argparse.REMAINDER)
    sp.add_argument("-v", "--verbose", action="store_true")

    ns = p.parse_args(argv)
    settings = Settings()

    if ns.version:
        print(ffmpeg_version())
        return 0
    if ns.probe:
        print(json.dumps(probe(ns.probe), indent=2, ensure_ascii=False))
        return 0
    if not find_ffmpeg():
        print("FFmpeg introuvable. Installez-le : apt install ffmpeg / choco install ffmpeg", file=sys.stderr)
        return 2
    if not ns.cmd:
        p.print_help()
        return 1

    if hasattr(ns, "crf"):
        settings.set("crf", ns.crf)
    if hasattr(ns, "preset"):
        settings.set("encode_preset", ns.preset)
    if hasattr(ns, "threads") and ns.threads:
        settings.set("threads", ns.threads)
    if hasattr(ns, "verbose"):
        settings.set("verbose", bool(ns.verbose))
    if hasattr(ns, "overwrite") and ns.overwrite:
        settings.set("overwrite_mode", "always")

    if ns.cmd in ("burn", "hardsub"):
        spec = JobSpec("convert", [ns.video, ns.subtitle], ns.output,
                       {"subtitles_burn": True, "subtitle_file": ns.subtitle,
                        "subtitle_style": f"FontSize={ns.fontsize},PrimaryColour={ns.color}"})
        return _run(spec, settings, "burn-in")
    if ns.cmd in ("mux", "add"):
        spec = JobSpec("subtitles", [ns.video, ns.subtitle], ns.output,
                       {"mode": "add", "lang": ns.lang, "video_codec": "copy"})
        return _run(spec, settings, "mux")
    if ns.cmd == "remove":
        spec = JobSpec("subtitles", [ns.video], ns.output, {"mode": "remove"})
        return _run(spec, settings, "remove")
    if ns.cmd == "extract":
        spec = JobSpec("subtitles", [ns.video], ns.output,
                       {"mode": "extract", "subtitle_index": ns.index, "extract_codec": ns.codec})
        return _run(spec, settings, "extract")
    if ns.cmd == "audio":
        spec = JobSpec("audio", ns.inputs, ns.output,
                       {"format": os.path.splitext(ns.output)[1].lstrip("."),
                        "audio_bitrate": ns.bitrate})
        return _run(spec, settings, "audio")
    if ns.cmd == "convert":
        spec = JobSpec("convert", ns.inputs, ns.output, {})
        return _run(spec, settings, "convert")
    if ns.cmd == "custom":
        # Usage : cli.py custom -- -i in.mp4 -an out.webm  (le -- évite les conflits d'options)
        args = list(ns.args)
        if args and args[0] == "--":
            args = args[1:]
        out = ""
        if args and not args[-1].startswith("-"):
            out = args.pop()
        spec = JobSpec("custom", [], out, {"args": args})
        return _run(spec, settings, "custom")
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
