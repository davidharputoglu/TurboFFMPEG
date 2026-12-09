#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Moteur FFmpeg : détection, sondage (ffprobe), construction de commandes et exécution."""
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path


def find_ffmpeg() -> str:
    return shutil.which("ffmpeg") or ""


def find_ffprobe() -> str:
    return shutil.which("ffprobe") or ""


def ffmpeg_version() -> str:
    exe = find_ffmpeg()
    if not exe:
        return "FFmpeg introuvable"
    try:
        out = subprocess.run([exe, "-version"], capture_output=True, text=True, timeout=10)
        return out.stdout.splitlines()[0] if out.stdout else "FFmpeg présent"
    except Exception as e:
        return f"Erreur : {e}"


def probe(path: str) -> dict:
    """Retourne les métadonnées d'un média via ffprobe (JSON)."""
    exe = find_ffprobe()
    if not exe:
        return {"error": "ffprobe introuvable"}
    cmd = [exe, "-v", "quiet", "-print_format", "json",
           "-show_format", "-show_streams", path]
    try:
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=60)
        return json.loads(r.stdout or "{}")
    except Exception as e:
        return {"error": str(e)}


def human_duration(seconds: float) -> str:
    try:
        s = int(float(seconds))
    except Exception:
        return "?"
    h, rem = divmod(s, 3600)
    m, sec = divmod(rem, 60)
    return f"{h:02d}:{m:02d}:{sec:02d}"


VIDEO_CONTAINERS = ["mp4", "mkv", "avi", "mov", "webm", "m4v", "ts", "flv", "wmv", "gif"]
AUDIO_CONTAINERS = ["mp3", "aac", "flac", "ogg", "opus", "wav", "m4a", "wma", "ac3", "aiff"]

# Codecs vidéo matériels courants
HW_ENCODERS = {
    "nvenc": {"h264": "h264_nvenc", "hevc": "hevc_nvenc"},
    "qsv":   {"h264": "h264_qsv",   "hevc": "hevc_qsv"},
    "vaapi": {"h264": "h264_vaapi", "hevc": "hevc_vaapi"},
    "videotoolbox": {"h264": "h264_videotoolbox", "hevc": "hevc_videotoolbox"},
}


class JobSpec:
    """Décrit une tâche d'encodage indépendante du rendu UI."""

    def __init__(self, kind: str, inputs: list, output: str, options: dict):
        self.kind = kind            # convert | subtitles | trim | merge | audio | gif | filters | normalize | slideshow | custom
        self.inputs = inputs        # liste de chemins
        self.output = output
        self.options = options      # dict d'options selon le type

    def build_command(self, settings) -> list:
        ff = find_ffmpeg() or "ffmpeg"
        o = self.options
        common = [ff, "-hide_banner", "-nostdin",
                  "-y" if settings.get("overwrite_mode") == "always" else "-n",
                  "-loglevel", "info", "-stats", "-progress", "pipe:1"]
        if settings.get("threads"):
            common += ["-threads", str(settings["threads"])]

        args = list(common)
        for inp in self.inputs:
            args += ["-i", inp]

        kind = self.kind
        opts = o

        if kind == "custom":
            args += opts.get("args", [])
            args.append(self.output)
            return args

        # --- Filtres vidéo communs -----------------------------------------
        vf = []
        if opts.get("scale"):
            vf.append(f"scale={opts['scale']}")
        if opts.get("crop"):
            vf.append(f"crop={opts['crop']}")
        if opts.get("rotate"):
            map_ = {"90": "transpose=1", "180": "transpose=1,transpose=1", "270": "transpose=2"}
            vf.append(map_.get(str(opts["rotate"]), "null"))
        if opts.get("brightness") or opts.get("contrast"):
            b = float(opts.get("brightness", 0))
            c = float(opts.get("contrast", 1.0))
            vf.append(f"eq=brightness={b:.2f}:contrast={c:.2f}")
        if opts.get("denoise"):
            vf.append("hqdn3d=1.5:1.5:6:6")
        if opts.get("subtitles_burn") and opts.get("subtitle_file"):
            sub = str(opts["subtitle_file"]).replace("\\", "/").replace(":", "\\:")
            style = opts.get("subtitle_style", "FontSize=22,PrimaryColour=&H00FFFFFF")
            vf.append(f"subtitles='{sub}':force_style='{style}'")

        start = opts.get("start")
        end = opts.get("end")
        if start:
            args += ["-ss", str(start)]
        if end:
            args += ["-to", str(end)]

        if kind == "merge":
            # concat via file list — l'appelant doit fournir opts["concat_list"] (chemin du fichier)
            args = [ff, "-hide_banner", "-y", "-f", "concat", "-safe", "0",
                    "-i", opts["concat_list"]]
            args += ["-c", "copy", self.output]
            return args

        if kind == "slideshow":
            fps = opts.get("fps", 1)
            dur = opts.get("per_image", "3")
            args += ["-framerate", str(fps)]
            args[-len(self.inputs)-1:-1] = []  # remove per-file -i; use pattern below
            args += ["-i", opts["pattern"], "-pix_fmt", "yuv420p",
                     "-vf", "scale=1280:-2", "-r", "25",
                     "-c:v", "libx264", "-crf", str(opts.get("crf", 23)),
                     self.output]
            return args

        if kind == "audio":
            codec_map = {"mp3": "libmp3lame", "aac": "aac", "flac": "flac",
                         "ogg": "libvorbis", "opus": "libopus", "wav": "pcm_s16le",
                         "m4a": "aac", "wma": "wmav2", "ac3": "ac3"}
            ext = Path(self.output).suffix.lstrip(".").lower() or opts.get("format", "mp3")
            args += ["-vn", "-c:a", codec_map.get(ext, "aac"),
                     "-b:a", opts.get("audio_bitrate", settings.get("audio_bitrate", "192k"))]
            if opts.get("normalize"):
                args += ["-af", "loudnorm=I=-16:TP=-1.5:LRA=11"]
            args.append(self.output)
            return args

        if kind == "normalize":
            args += ["-c:v", "copy", "-af",
                     f"loudnorm=I={opts.get('target_lufs', -16)}:TP=-1.5:LRA=11",
                     self.output]
            return args

        if kind == "gif":
            w = opts.get("width", 640)
            fps = opts.get("fps", 12)
            args += ["-vf", f"fps={fps},scale={w}:-1:flags=lanczos,split[s0][s1];"
                            f"[s0]palettegen[p];[s1][p]paletteuse", "-loop", "0",
                     self.output]
            return args

        if kind == "subtitles":
            mode = opts.get("mode", "add")
            if mode == "remove":
                # Supprime les pistes de sous-titres (rapide, sans ré-encodage)
                args += ["-map", "0:v", "-map", "0:a?", "-sn",
                         "-c", "copy", self.output]
                return args
            if mode == "extract":
                # Extrait la piste choisie en fichier .srt externe (pas de ré-encodage)
                idx = opts.get("subtitle_index", 0)
                codec_out = opts.get("extract_codec", "srt")
                args += ["-map", f"0:s:{idx}", "-c:s", codec_out, self.output]
                return args
            # Ajout : sous-titres internes (mux) pour mkv/webm, sinon brûlés
            ext = Path(self.output).suffix.lower()
            if ext in (".mkv", ".webm", ".mp4"):
                args += ["-map", "0:v", "-map", "0:a?", "-map", "1:s?",
                         "-c:v", opts.get("video_codec", "copy"),
                         "-c:a", "copy",
                         "-c:s", "srt" if ext != ".mp4" else "mov_text",
                         "-metadata:s:s:0", f"language={opts.get('lang', 'fre')}",
                         self.output]
            else:
                args += ["-c:v", "libx264", "-crf", str(settings.get("crf", 23)),
                         "-c:a", "copy", self.output]
            return args

        # --- conversion par défaut ------------------------------------------
        ext = Path(self.output).suffix.lstrip(".").lower() or opts.get("format", "mp4")
        hw = settings.get("hardware_accel", "auto")
        vcodec = opts.get("video_codec")
        if not vcodec:
            if ext in AUDIO_CONTAINERS and ext not in ("mp4", "mkv", "mov", "webm"):
                vcodec = None
            elif hw in HW_ENCODERS and opts.get("codec_family", "h264") in HW_ENCODERS[hw]:
                vcodec = HW_ENCODERS[hw][opts.get("codec_family", "h264")]
            elif ext == "gif":
                vcodec = None
            elif ext == "webm":
                vcodec = "libvpx-vp9"
            elif ext in ("mkv", "mp4", "mov"):
                vcodec = "libx264"
            else:
                vcodec = "libx264"

        if vcodec:
            args += ["-c:v", vcodec]
            if "nvenc" in vcodec or "qsv" in vcodec or "videotoolbox" in vcodec:
                args += ["-preset", settings.get("encode_preset", "medium"),
                         "-rc", "vbr", "-cq", str(settings.get("crf", 23))]
            elif "vaapi" in vcodec:
                args += ["-global_quality", str(settings.get("crf", 23))]
            else:
                args += ["-preset", settings.get("encode_preset", "medium"),
                         "-crf", str(settings.get("crf", 23))]
            args += ["-pix_fmt", "yuv420p"]
        else:
            args += ["-vn"]

        acodec = opts.get("audio_codec")
        if ext in AUDIO_CONTAINERS:
            codec_map = {"mp3": "libmp3lame", "aac": "aac", "flac": "flac",
                         "ogg": "libvorbis", "opus": "libopus", "wav": "pcm_s16le",
                         "m4a": "aac", "ac3": "ac3"}
            args += ["-c:a", codec_map.get(ext, "aac"),
                     "-b:a", settings.get("audio_bitrate", "192k")]
        elif opts.get("remove_audio"):
            args += ["-an"]
        else:
            args += ["-c:a", acodec or "aac", "-b:a", settings.get("audio_bitrate", "192k")]

        if opts.get("rate"):
            args += ["-filter:v", f"setpts={opts['rate']}:PTS"]
        if vf:
            args += ["-vf", ",".join(vf)]
        args.append(self.output)
        return args


class FFRunner:
    """Exécute une commande ffmpeg dans un thread, avec parsing de progression."""

    def __init__(self, cmd: list, total_seconds: float = 0.0,
                 on_progress=None, on_done=None, on_log=None):
        self.cmd = cmd
        self.total_seconds = total_seconds
        self.on_progress = on_progress
        self.on_done = on_done
        self.on_log = on_log
        self.proc = None
        self.cancelled = False

    def run(self):
        creationflags = 0
        if sys.platform.startswith("win"):
            creationflags = getattr(subprocess, "CREATE_NO_WINDOW", 0)
        try:
            self.proc = subprocess.Popen(
                self.cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                text=True, bufsize=1, creationflags=creationflags)
        except FileNotFoundError:
            if self.on_done:
                self.on_done(-1, "FFmpeg introuvable. Installez-le (apt install ffmpeg / choco install ffmpeg).")
            return
        code = -1
        last = ""
        for line in self.proc.stdout:
            line = line.strip()
            if not line:
                continue
            last = line
            if self.on_log:
                self.on_log(line)
            if line.startswith("out_time_ms=") and self.total_seconds > 0 and self.on_progress:
                try:
                    ms = int(line.split("=")[1])
                    pct = min(99.0, ms / 1_000_000 / self.total_seconds * 100)
                    self.on_progress(pct)
                except Exception:
                    pass
            elif line.startswith("out_time=") and self.total_seconds > 0 and self.on_progress:
                # format HH:MM:SS.microseconds (loglevel info + stats)
                try:
                    ts = line.split("=", 1)[1].split()[0]
                    h, m, s = ts.split(":")
                    secs = int(h) * 3600 + int(m) * 60 + float(s)
                    pct = min(99.0, secs / self.total_seconds * 100)
                    self.on_progress(pct)
                except Exception:
                    pass
        code = self.proc.wait()
        if self.on_done:
            self.on_done(code, last)

    def cancel(self):
        self.cancelled = True
        if self.proc:
            try:
                self.proc.terminate()
            except Exception:
                pass
