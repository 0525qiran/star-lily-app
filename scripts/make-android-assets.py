"""从网站 icon-512.png 生成安卓图标与启动页（暗色主题）。

用法（在 app 目录下）：
  .venv\\Scripts\\python.exe scripts\\make-android-assets.py
生成物直接写进 android/app/src/main/res/。
"""
from pathlib import Path

from PIL import Image, ImageDraw

APP = Path(__file__).resolve().parent.parent
RES = APP / "android" / "app" / "src" / "main" / "res"
ICON = APP.parent / "web" / "card2-starfield" / "icon-512.png"

# 安卓各密度的旧式图标边长 / 自适应图标前景画布边长（108dp）
LEGACY = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
ADAPTIVE = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}


def main():
    src = Image.open(ICON).convert("RGBA")
    bg = src.getpixel((0, 0))[:3]
    print("icon source", src.size, "background", bg)

    # 1) 旧式方形 / 圆形图标
    for dens, size in LEGACY.items():
        folder = RES / ("mipmap-" + dens)
        square = src.resize((size, size), Image.LANCZOS)
        square.save(folder / "ic_launcher.png")
        # 圆形：4 倍超采样做抗锯齿蒙版
        big = size * 4
        mask = Image.new("L", (big, big), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, big - 1, big - 1), fill=255)
        mask = mask.resize((size, size), Image.LANCZOS)
        rnd = square.copy()
        rnd.putalpha(mask)
        rnd.save(folder / "ic_launcher_round.png")

    # 2) 自适应图标前景：整张图缩到 108dp 画布的 2/3（落在 66dp 安全区内），
    #    画布其余部分透明，由背景色（同图底色）补齐，看不出方边。
    for dens, canvas_px in ADAPTIVE.items():
        folder = RES / ("mipmap-" + dens)
        canvas = Image.new("RGBA", (canvas_px, canvas_px), (0, 0, 0, 0))
        inner = int(round(canvas_px * 72 / 108))
        art = src.resize((inner, inner), Image.LANCZOS)
        off = (canvas_px - inner) // 2
        canvas.paste(art, (off, off))
        canvas.save(folder / "ic_launcher_foreground.png")

    # 3) 自适应图标背景色
    (RES / "values" / "ic_launcher_background.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<resources>\n"
        '    <color name="ic_launcher_background">#%02X%02X%02X</color>\n'
        "</resources>\n" % bg,
        encoding="utf-8",
    )

    # 4) 启动页：深色底 + 居中的星河图标（沿用原文件尺寸）
    for p in sorted(RES.rglob("splash.png")):
        w, h = Image.open(p).size
        base = Image.new("RGB", (w, h), bg)
        side = int(min(w, h) * 0.32)
        art = src.resize((side, side), Image.LANCZOS)
        # 用圆形蒙版，和深色底之间没有方边
        mask = Image.new("L", (side * 4, side * 4), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, side * 4 - 1, side * 4 - 1), fill=255)
        mask = mask.resize((side, side), Image.LANCZOS)
        base.paste(art, ((w - side) // 2, (h - side) // 2), mask)
        base.save(p)
    print("generated icons +", len(list(RES.rglob("splash.png"))), "splash images")


if __name__ == "__main__":
    main()
