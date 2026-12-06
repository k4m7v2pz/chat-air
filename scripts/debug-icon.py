# /// script
# requires-python = ">=3.9"
# dependencies = ["pillow"]
# ///
"""生成 debug 变体的启动器图标：右上角 45° 红带 + 白色 DEBUG。

用法：uv run scripts/debug-icon.py
源图取 lib/telegram-core/src/main/res/mipmap-*/，产物写 apps/afat/src/debug/res/mipmap-*/。
"""
import math, os
from PIL import Image, ImageDraw, ImageFont

SRC = "/Users/user2/Documents/Code.localized/chat-air/lib/telegram-core/src/main/res"
DST = "/Users/user2/Documents/Code.localized/chat-air/apps/afat/src/debug/res"
DENS = ["mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"]
RED = (229, 57, 53, 255)
WHITE = (255, 255, 255, 255)

def font(size):
    for p in ["/System/Library/Fonts/Supplemental/Arial Bold.ttf",
              "/System/Library/Fonts/Helvetica.ttc"]:
        if os.path.exists(p):
            try:
                return ImageFont.truetype(p, size)
            except Exception:
                pass
    return ImageFont.load_default()

def corner_ribbon(img, r_frac, label="DEBUG", d_frac=0.62, t_frac=0.46, fs_frac=0.26):
    S = img.size[0]
    R = S * r_frac
    d = R * d_frac
    t = R * t_frac
    cx = cy = S / 2.0
    ux = uy = 1 / math.sqrt(2)
    nx, ny = 1 / math.sqrt(2), -1 / math.sqrt(2)
    chord = 2 * math.sqrt(max(R * R - d * d, 1))
    L = chord * 1.02
    px, py = cx + nx * d, cy + ny * d
    pts = [(px - nx * t / 2 - ux * L / 2, py - ny * t / 2 - uy * L / 2),
           (px - nx * t / 2 + ux * L / 2, py - ny * t / 2 + uy * L / 2),
           (px + nx * t / 2 + ux * L / 2, py + ny * t / 2 + uy * L / 2),
           (px + nx * t / 2 - ux * L / 2, py + ny * t / 2 - uy * L / 2)]
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).polygon(pts, fill=RED)

    fs = max(5, int(R * fs_frac))
    f = font(fs)
    tw = ImageDraw.Draw(layer).textlength(label, font=f)
    tmp = Image.new("RGBA", (int(tw) + 6, int(t * 1.08)), (0, 0, 0, 0))
    ImageDraw.Draw(tmp).text((3, tmp.size[1] / 2), label, font=f, fill=WHITE, anchor="lm")
    tmp = tmp.rotate(-45, expand=True, resample=Image.BICUBIC)
    layer.alpha_composite(tmp, (int(px - tmp.size[0] / 2), int(py - tmp.size[1] / 2)))

    out = img.convert("RGBA").copy()
    out.alpha_composite(layer)
    return out

for den in DENS:
    sd = os.path.join(SRC, "mipmap-" + den)
    dd = os.path.join(DST, "mipmap-" + den)
    os.makedirs(dd, exist_ok=True)
    for name in ["ic_launcher.png", "ic_launcher_round.png", "ic_launcher_foreground.png"]:
        p = os.path.join(sd, name)
        if not os.path.exists(p):
            continue
        r = 0.335 if "foreground" in name else 0.5
        corner_ribbon(Image.open(p).convert("RGBA"), r).save(os.path.join(dd, name))
print("done")
