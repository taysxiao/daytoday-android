"""Generate the unofficial Day to Day Android adaptive icon.

The mark is original to this port: a warm-to-lilac day card with a paper
horizon and a small green "done" sticker. It is not the original iOS app icon.
Requires Pillow. Run from the repository root:

    python assets-src/generate_icons.py
"""

from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"
BASE = 108.0
SS = 4


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def gradient_card(size, box, radius, stops):
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = layer.load()
    for y in range(h):
        t = y / max(1, h - 1)
        for i in range(len(stops) - 1):
            ta, ca = stops[i]
            tb, cb = stops[i + 1]
            if ta <= t <= tb:
                c = lerp(ca, cb, (t - ta) / (tb - ta))
                break
        else:
            c = stops[-1][1]
        for x in range(w):
            px[x, y] = (*c, 255)
    mask = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle((0, 0, w - 1, h - 1), radius=radius, fill=255)
    layer.putalpha(mask)
    return layer


def make_icon():
    canvas_px = int(BASE * SS * 4)
    img = Image.new("RGBA", (canvas_px, canvas_px), (0, 0, 0, 0))
    u = canvas_px / BASE

    def px(v):
        return round(v * u)

    # Soft drop shadow behind the day card.
    shadow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle(
        (px(23), px(25), px(85), px(87)),
        radius=px(19),
        fill=(70, 42, 15, 72),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(px(2.2)))
    img.alpha_composite(shadow)

    # Day card gradient.
    stops = [
        (0.00, (255, 215, 102)),
        (0.24, (255, 178, 115)),
        (0.50, (247, 171, 143)),
        (0.68, (192, 162, 232)),
        (1.00, (139, 184, 235)),
    ]
    card_box = (px(22), px(20), px(86), px(84))
    card = gradient_card(canvas_px, card_box, px(19), stops)
    img.alpha_composite(card, (card_box[0], card_box[1]))

    # Soft glow and small grain-like dots for a printed-paper feel.
    glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((px(27), px(34), px(67), px(74)), fill=(255, 245, 210, 74))
    gd.ellipse((px(48), px(34), px(91), px(76)), fill=(165, 196, 255, 56))
    glow = glow.filter(ImageFilter.GaussianBlur(px(4.5)))
    # Clip glow to the rounded card using the alpha of the card itself.
    card_alpha = Image.new("L", img.size, 0)
    ImageDraw.Draw(card_alpha).rounded_rectangle((px(22), px(20), px(86), px(84)), radius=px(19), fill=255)
    glow.putalpha(Image.composite(glow.getchannel("A"), Image.new("L", img.size, 0), card_alpha))
    img.alpha_composite(glow)

    d = ImageDraw.Draw(img)
    # Ivory paper horizon: a cut across the card, with a tiny shadow under it.
    d.rounded_rectangle(
        (px(27), px(57.8), px(81), px(61.2)),
        radius=px(1.5),
        fill=(90, 51, 40, 45),
    )
    d.rounded_rectangle(
        (px(27), px(56.4), px(81), px(59.6)),
        radius=px(1.5),
        fill=(251, 246, 237, 255),
    )

    # A small "done" sticker tucked in the lower right corner.
    cx, cy, r = px(74.0), px(73.0), px(10.0)
    d.ellipse((cx - r - px(1.4), cy - r - px(0.5), cx + r + px(1.4), cy + r + px(2.3)), fill=(40, 24, 12, 70))
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(255, 255, 255, 246))
    d.ellipse((cx - r + px(1.4), cy - r + px(1.4), cx + r - px(1.4), cy + r - px(1.4)), fill=(109, 228, 155, 255),
              outline=(21, 18, 15, 255), width=px(1.25))
    d.line(
        [(cx - px(4.5), cy + px(0.1)), (cx - px(1.1), cy + px(3.5)), (cx + px(5.1), cy - px(3.6))],
        fill=(21, 18, 15, 255),
        width=px(2.3),
        joint="curve",
    )
    for p in ((cx - px(4.5), cy + px(0.1)), (cx + px(5.1), cy - px(3.6))):
        d.ellipse((p[0] - px(1.15), p[1] - px(1.15), p[0] + px(1.15), p[1] + px(1.15)), fill=(21, 18, 15, 255))

    # A fine warm highlight around the top-left of the card.
    d.arc((px(23.5), px(21.5), px(84.5), px(82.5)), start=190, end=292, fill=(255, 250, 232, 175), width=px(1.05))

    return img


def main():
    master = make_icon()
    densities = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
    for name, px_size in densities.items():
        folder = RES / f"mipmap-{name}"
        folder.mkdir(parents=True, exist_ok=True)
        master.resize((px_size, px_size), Image.LANCZOS).save(folder / "ic_launcher_foreground.png")
    anydpi = RES / "mipmap-anydpi-v26"
    anydpi.mkdir(parents=True, exist_ok=True)
    for name in ("ic_launcher.xml", "ic_launcher_round.xml"):
        (anydpi / name).write_text(
            '<?xml version="1.0" encoding="utf-8"?>\n'
            '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            '    <background android:drawable="@color/ic_launcher_background" />\n'
            '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
            '</adaptive-icon>\n',
            encoding="utf-8",
        )
    preview = master.resize((512, 512), Image.LANCZOS)
    bg = Image.new("RGBA", preview.size, (251, 246, 237, 255))
    bg.alpha_composite(preview)
    preview_path = ROOT / "assets-src" / "icon-preview.png"
    bg.save(preview_path)
    print("wrote adaptive foregrounds and", preview_path)


if __name__ == "__main__":
    main()
