#!/usr/bin/env python3
"""Génère les icônes de l'application (favicon, logo PNG, app.ico Windows).
Usage : python tools/make_icons.py  (nécessite Pillow, sinon utilise rsvg-convert/inkscape)
Le dessin est fait en pur Python/Pillow : losange turquoise + barres 'FF'.
Remplacez assets/source.svg par votre futur logo si vous en créez un.
"""
import os, sys

OUT = os.path.join(os.path.dirname(__file__), "..", "assets")
os.makedirs(OUT, exist_ok=True)

def draw(size):
    try:
        from PIL import Image, ImageDraw
    except ImportError:
        print("Pillow requis : pip install Pillow"); sys.exit(1)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    s = size
    # Losange arrondi turquoise
    cx, cy = s // 2, s // 2
    r = int(s * 0.46)
    pts = [(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)]
    d.polygon(pts, fill=(0, 191, 165, 255))          # turquoise principal
    d.polygon(pts, outline=(0, 128, 110, 255), width=max(1, s // 40))
    # Barres stylisées "F F" blanches
    bw = max(2, s // 14); bh = s // 10; x0 = cx - s // 4; y0 = cy - s // 6
    for gx in (x0, x0 + s // 4):
        d.rectangle([gx, y0, gx + bw, y0 + int(s * 0.36)], fill=(255, 255, 255, 255))
        d.rectangle([gx, y0, gx + int(s * 0.22), y0 + bw], fill=(255, 255, 255, 255))
        d.rectangle([gx, y0 + int(s * 0.16), gx + int(s * 0.17), y0 + int(s * 0.16) + bw],
                    fill=(255, 255, 255, 255))
    return img

def main():
    for sz in (16, 24, 32, 48, 64, 128, 256, 512):
        draw(sz).save(os.path.join(OUT, f"icon_{sz}.png"))
    # favicon
    draw(64).save(os.path.join(OUT, "favicon.png"))
    draw(512).save(os.path.join(OUT, "logo.png"))
    # .ico Windows multi-résolutions
    sizes = [16, 24, 32, 48, 64, 128, 256]
    imgs = [draw(s) for s in sizes]
    ico_path = os.path.join(OUT, "..", "packaging", "windows", "app.ico")
    imgs[0].save(ico_path, format="ICO", sizes=[(s, s) for s in sizes], append_images=imgs[1:])
    print("Icônes générées dans assets/ et packaging/windows/app.ico")

if __name__ == "__main__":
    main()
