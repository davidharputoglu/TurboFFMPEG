#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""File d'attente : jobs séquentiels avec progression, logs et annulation."""
import threading

from PyQt6.QtCore import Qt, pyqtSignal, QObject
from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QPushButton, QLabel, QListWidget,
    QProgressBar, QTextEdit, QAbstractItemView,
)

from app.core.ffmpeg_engine import FFRunner, probe


class _Signals(QObject):
    progress = pyqtSignal(int, float)      # row, pct
    finished = pyqtSignal(int, int, str)   # row, code, message
    log = pyqtSignal(str)


class QueuePage(QWidget):
    def __init__(self, settings):
        super().__init__()
        self.settings = settings
        self.jobs = []          # list of dicts {label, spec, status}
        self.running = False
        self.current_runner = None
        self.sig = _Signals()
        self.sig.progress.connect(self._on_progress)
        self.sig.finished.connect(self._on_finished)
        self.sig.log.connect(lambda t: self.log.append(t))

        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 20, 24, 20)
        t = QLabel("📋 File d'attente")
        t.setObjectName("title")
        layout.addWidget(t)

        self.list = QListWidget()
        self.list.setSelectionMode(QAbstractItemView.SelectionMode.SingleSelection)
        layout.addWidget(self.list, stretch=2)

        self.bar = QProgressBar()
        self.bar.setRange(0, 100)
        layout.addWidget(self.bar)

        row = QHBoxLayout()
        b_start = QPushButton("▶ Démarrer")
        b_start.setObjectName("primary")
        b_start.clicked.connect(self.start_all)
        b_cancel = QPushButton("⏹ Annuler le job en cours")
        b_cancel.setObjectName("danger")
        b_cancel.clicked.connect(self.cancel_current)
        b_clear = QPushButton("🗑 Vider la file")
        b_clear.clicked.connect(self.clear_done)
        row.addWidget(b_start); row.addWidget(b_cancel); row.addWidget(b_clear)
        row.addStretch()
        layout.addLayout(row)

        layout.addWidget(QLabel("Journal (sortie ffmpeg) :"))
        self.log = QTextEdit()
        self.log.setReadOnly(True)
        self.log.setMaximumHeight(160)
        layout.addWidget(self.log)

    # ------------------------------------------------------------------ API
    def add_job(self, label, spec):
        self.jobs.append({"label": label, "spec": spec, "status": "en attente"})
        self.list.addItem(f"⏳ {label}")

    def clear_done(self):
        keep = []
        for i, j in enumerate(self.jobs):
            if j["status"] not in ("terminé",):
                keep.append(j)
        self.jobs = keep
        self._refresh()

    def start_all(self):
        if self.running:
            return
        pending = [i for i, j in enumerate(self.jobs) if j["status"] == "en attente"]
        if not pending:
            return
        self.running = True
        threading.Thread(target=self._worker, args=(pending,), daemon=True).start()

    def cancel_current(self):
        if self.current_runner:
            self.current_runner.cancel()

    # --------------------------------------------------------------- worker
    def _worker(self, pending_rows):
        for row in pending_rows:
            job = self.jobs[row]
            if job["status"] != "en attente":
                continue
            job["status"] = "en cours"
            self.list.item(row).setText(f"🔄 {job['label']}")
            cmd = job["spec"].build_command(self.settings)
            self.sig.log.emit("$ " + " ".join(cmd))
            total = 0.0
            try:
                info = probe(job["spec"].inputs[0]) if job["spec"].inputs else {}
                total = float(info.get("format", {}).get("duration", 0) or 0)
            except Exception:
                pass
            done_ev = threading.Event()
            result = {"code": -1, "msg": ""}

            def on_prog(pct):
                self.sig.progress.emit(row, pct)

            def on_done(code, msg):
                result["code"], result["msg"] = code, msg
                done_ev.set()

            runner = FFRunner(cmd, total, on_prog, on_done, lambda l: self.sig.log.emit(l))
            self.current_runner = runner
            runner.run()
            self.current_runner = None
            self.sig.finished.emit(row, result["code"], result["msg"])
        self.running = False

    def _on_progress(self, row, pct):
        self.bar.setValue(int(pct))

    def _on_finished(self, row, code, msg):
        job = self.jobs[row]
        if code == 0:
            job["status"] = "terminé"
            self.list.item(row).setText(f"✅ {job['label']}")
            self.bar.setValue(100)
        else:
            job["status"] = "erreur"
            self.list.item(row).setText(f"❌ {job['label']}")
            self.sig.log.emit(f"ERREUR ({code}) : {msg}")

    def _refresh(self):
        self.list.clear()
        icons = {"en attente": "⏳", "en cours": "🔄", "terminé": "✅", "erreur": "❌"}
        for j in self.jobs:
            self.list.addItem(f"{icons.get(j['status'], '⏳')} {j['label']}")
