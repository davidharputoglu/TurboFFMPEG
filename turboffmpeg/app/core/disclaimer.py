#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Affichage du disclaimer au premier lancement (Tkinter, sans dépendance externe)."""
import sys


DISCLAIMER_TEXT = """TURBOFFMPEG — AVERTISSEMENT

TurboFFMPEG est fourni EN L'ÉTAT, sans garantie d'aucune sorte.
L'auteur (David HARPUTOGLU) ne peut être tenu responsable des pertes de
données ou dommages résultant de l'utilisation du logiciel.

• Faites des sauvegardes avant tout traitement.
• N'utilisez ce logiciel que sur des contenus dont vous détenez les droits.
• TurboFFMPEG pilote FFmpeg (logiciel tiers, LGPL/GPL) installé sur votre système.
• TurboFFMPEG est sous licence GNU GPL v3 — code source 100 % libre.
• Aucune donnée n'est envoyée sur Internet (fonctionnement 100 % local).

En cliquant sur « J'accepte », vous reconnaissez avoir lu et accepté
le disclaimer complet (docs/DISCLAIMER.md)."""


def maybe_show_disclaimer(settings) -> bool:
    """Retourne True si l'utilisateur accepte, False s'il refuse / annule."""
    if settings.get("disclaimer_accepted"):
        return True
    try:
        import tkinter as tk
        from tkinter import scrolledtext, messagebox
    except Exception:
        # Pas de Tkinter : on considère le disclaimer accepté en mode headless/test.
        settings.set("disclaimer_accepted", True)
        return True

    accepted = {"value": False}
    root = tk.Tk()
    root.title("TurboFFMPEG — Disclaimer (GPL-3.0)")
    root.geometry("640x480")
    try:
        root.iconify()
        root.deiconify()
    except Exception:
        pass

    tk.Label(root, text="⚠  TurboFFMPEG — Avertissement légal",
             font=("Segoe UI", 14, "bold")).pack(pady=(14, 6))

    st = scrolledtext.ScrolledText(root, wrap="word", height=18, font=("Consolas", 10))
    st.pack(fill="both", expand=True, padx=16)
    st.insert("1.0", DISCLAIMER_TEXT)
    st.configure(state="disabled")

    frame = tk.Frame(root)
    frame.pack(pady=12)

    def accept():
        accepted["value"] = True
        root.destroy()

    def refuse():
        accepted["value"] = False
        root.destroy()

    tk.Button(frame, text="J'accepte", command=accept, width=16).pack(side="left", padx=8)
    tk.Button(frame, text="Refuser et quitter", command=refuse, width=16).pack(side="left", padx=8)

    root.mainloop()
    if accepted["value"]:
        settings.set("disclaimer_accepted", True)
    return accepted["value"]


if __name__ == "__main__":
    sys.exit(0)
