"""Generate launcher assets from the user-provided artwork (requires Pillow)."""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "android/app/src/main/res"
SOURCE = ROOT / "android/branding/restaurant-pro-movil.png"
BACKGROUND = (0, 17, 47, 255)
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}


def generate():
    with Image.open(SOURCE) as original:
        artwork = original.convert("RGBA")
    for density, scale in DENSITIES.items():
        output = RES / f"mipmap-{density}"
        output.mkdir(parents=True, exist_ok=True)
        size = round(48 * scale)
        legacy = artwork.resize((size, size), Image.Resampling.LANCZOS)
        legacy.save(output / "ic_launcher.png", optimize=True)
        mask = Image.new("L", (size, size))
        ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
        rounded = legacy.copy()
        rounded.putalpha(mask)
        rounded.save(output / "ic_launcher_round.png", optimize=True)
        # Adaptive icon: 108dp layer with artwork in the central 66dp safe area.
        canvas_size, logo_size = round(108 * scale), round(66 * scale)
        foreground = Image.new("RGBA", (canvas_size, canvas_size), BACKGROUND)
        logo = artwork.resize((logo_size, logo_size), Image.Resampling.LANCZOS)
        offset = (canvas_size - logo_size) // 2
        foreground.alpha_composite(logo, (offset, offset))
        foreground.save(output / "ic_launcher_foreground.png", optimize=True)


if __name__ == "__main__":
    generate()
