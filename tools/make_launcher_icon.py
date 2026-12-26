"""Build the launcher icon foreground from logo/v1.webp (the "A" mark, without the wordmark).

Output: 432x432 px, the 108dp adaptive-icon canvas at xxxhdpi, with the mark
inside the 66dp safe circle so no launcher mask cuts it.

Usage: python3 tools/make_launcher_icon.py   (needs Pillow)
"""

from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "logo" / "v1.webp"
TARGET = ROOT / "app/src/main/res/drawable-xxxhdpi/ic_launcher_foreground.png"

CANVAS = 432
SAFE_RADIUS = 132  # 33dp at xxxhdpi
WORDMARK_TOP = 690  # the "ALTIUS" text starts below this row of the source
INK = (0xF4, 0xF4, 0xF2)


def main() -> None:
    gray = Image.open(SOURCE).convert("L")
    gray = gray.crop((0, 0, gray.width, WORDMARK_TOP))
    # The source is white on near-black: brightness becomes opacity.
    alpha = gray.point(lambda v: max(0, min(255, (v - 24) * 255 // 208)))
    left, top, right, bottom = alpha.getbbox()
    mark = alpha.crop((left, top, right, bottom))

    # Center on the logo's vertical axis and on the ink's center of mass, so the
    # mark looks centered. Then scale until its farthest point meets the safe circle.
    ink = [(x, y, v) for y in range(mark.height) for x in range(mark.width) if (v := mark.getpixel((x, y))) > 32]
    cx = gray.width / 2 - left
    cy = sum(y * v for _, y, v in ink) / sum(v for _, _, v in ink)
    radius = max(((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 for x, y, _ in ink)

    scale = SAFE_RADIUS / radius
    mark = mark.resize((round(mark.width * scale), round(mark.height * scale)), Image.LANCZOS)
    opacity = Image.new("L", (CANVAS, CANVAS), 0)
    opacity.paste(mark, (round(CANVAS / 2 - cx * scale), round(CANVAS / 2 - cy * scale)))
    icon = Image.new("RGBA", (CANVAS, CANVAS), INK + (0,))
    icon.putalpha(opacity)

    TARGET.parent.mkdir(parents=True, exist_ok=True)
    icon.save(TARGET, optimize=True)
    print(f"{TARGET.relative_to(ROOT)}: mark radius {radius * scale:.0f}px")


if __name__ == "__main__":
    main()
