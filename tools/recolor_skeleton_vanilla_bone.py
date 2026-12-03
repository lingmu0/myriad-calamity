"""Recolor the shipped Mutant Skeleton atlases and capture a before/after audit sheet."""

from collections import Counter
from pathlib import Path
import subprocess
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
REPOS = (ROOT, ROOT.with_name(f"{ROOT.name}-1201"))
TEXTURES = Path("src/main/resources/assets/myriad_calamity/textures")
PREVIEW = ROOT / "modeling/previews/skeleton_recolor_compare.png"
ATLASES = {
    "mutant_skeleton": "Mutant Skeleton atlas",
    "mutant_skeleton_parts": "Skeleton Parts atlas",
    "mutant_arrow": "Mutant Arrow atlas",
}
ITEMS = {
    "limb": "Limb",
    "pelvis": "Pelvis",
    "rib": "Rib",
    "shoulder_pad": "Shoulder Pad",
    "skull": "Skull",
}
ATLAS_BACKGROUND = (24, 28, 34)
SHEET_BACKGROUND = (15, 19, 25)
ITEM_BACKGROUND = (26, 30, 38)
PANEL_WIDTH = 512


def load_rgba(path):
    with Image.open(path) as image:
        return image.convert("RGBA")


def is_warm_bone(pixel):
    r, g, b, a = pixel
    # The lightest atlas highlights clip R and G together, leaving as few as
    # three levels of yellow cast. The other bone clusters have a wider gap.
    min_cast = 3 if r == g == 255 else 6
    return (
        a > 0 and r >= 35
        and 0 <= r - g <= 18 and g - b >= 3
        and min_cast <= r - b <= 45
    )


def cool_bone(pixel):
    r, g, b, a = pixel
    luma = 0.299 * r + 0.587 * g + 0.114 * b
    # Ease up the highlights and taper the lift as they approach white.
    lift = min(max(luma - 190, 0) * 0.045, (255 - luma) * 0.25)
    shade = round(luma + lift)
    return shade - 1, shade, min(shade + 2, 255), a


def recolor_atlas(before):
    colors = Counter(before.getdata())
    palette = {pixel: cool_bone(pixel) for pixel in colors if is_warm_bone(pixel)}
    changed = {(old, new): colors[old] for old, new in palette.items()}
    if not changed:
        return before, changed

    after = Image.new("RGBA", before.size)
    after.putdata([palette.get(pixel, pixel) for pixel in before.getdata()])
    return after, changed


def print_rgb_stats(label, changed):
    total = sum(changed.values())
    if not total:
        print(f"{label}: 0 pixels changed")
        return

    def summary(index):
        rgb = [pair[index][:3] for pair in changed]
        low = tuple(map(min, zip(*rgb)))
        high = tuple(map(max, zip(*rgb)))
        mean = tuple(round(sum(c * n for c, n in zip(channel, changed.values())) / total, 1)
                     for channel in zip(*rgb))
        return f"{low}..{high} (mean {mean})"

    print(f"{label}: {total:,} pixels, RGB {summary(0)} -> {summary(1)}")


def atlas_panels(before, after):
    rgb = before.convert("RGB")
    bounds = ImageChops.difference(rgb, Image.new("RGB", rgb.size, ATLAS_BACKGROUND)).getbbox()
    left, top, right, bottom = bounds
    strip_width = PANEL_WIDTH // 2
    strips = list(range(left, right, strip_width))
    stride = (bottom - top) * 2 + 6
    panels = []
    for image in (before, after):
        panel = Image.new("RGB", (PANEL_WIDTH, len(strips) * stride - 6), SHEET_BACKGROUND)
        for row, x in enumerate(strips):
            crop = image.crop((x, top, min(x + strip_width, right), bottom))
            crop = crop.resize((crop.width * 2, crop.height * 2), Image.Resampling.NEAREST)
            panel.paste(crop, (0, row * stride))
        panels.append(panel)
    return panels


def font(size, bold=False):
    try:
        return ImageFont.truetype("segoeuib.ttf" if bold else "segoeui.ttf", size)
    except OSError:
        return ImageFont.load_default()


def item_panel(images):
    panel = Image.new("RGB", (PANEL_WIDTH, 102), SHEET_BACKGROUND)
    draw = ImageDraw.Draw(panel)
    label_font = font(13)
    for index, (name, image) in enumerate(images.items()):
        x = index * 104
        crop = image.crop(image.getchannel("A").getbbox())
        sprite = crop.resize((crop.width * 5, crop.height * 5), Image.Resampling.NEAREST)
        draw.rectangle((x, 0, x + 95, 81), fill=ITEM_BACKGROUND)
        panel.paste(sprite, (x + (96 - sprite.width) // 2, (82 - sprite.height) // 2), sprite)
        draw.text((x + 48, 87), ITEMS[name], font=label_font, anchor="mt", fill="#b7c2d0")
    return panel


def save_preview(before_atlases, after_atlases, before_items, after_items):
    rows = [
        (title, *atlas_panels(before_atlases[name], after_atlases[name]))
        for name, title in ATLASES.items()
    ]
    rows.append(("Bone item sprites", item_panel(before_items), item_panel(after_items)))
    pad, header_height, row_header, row_gap = 24, 101, 25, 20
    width = 2 * PANEL_WIDTH + 3 * pad
    height = header_height + sum(left.height + row_header + row_gap for _, left, _ in rows)
    sheet = Image.new("RGB", (width, height), SHEET_BACKGROUND)
    draw = ImageDraw.Draw(sheet)
    draw.text((pad, 16), "Mutant Skeleton bone palette", font=font(27, bold=True), fill="#f1f5f9")
    draw.text((pad, 49), "Atlas crops at 2x  /  Item sprites at 5x", font=font(14), fill="#a3b2c2")
    for x, title in ((pad, "BEFORE"), (PANEL_WIDTH + 2 * pad, "AFTER")):
        draw.text((x, 76), title, font=font(15, bold=True), fill="#dce4ee")

    y = header_height
    for title, before, after in rows:
        draw.text((pad, y), title, font=font(14, bold=True), fill="#a3b2c2")
        sheet.paste(before, (pad, y + row_header))
        sheet.paste(after, (PANEL_WIDTH + 2 * pad, y + row_header))
        y += row_header + before.height + row_gap
    sheet.save(PREVIEW)


def main():
    sources = {
        repo: {name: load_rgba(repo / TEXTURES / "entity" / f"{name}.png") for name in ATLASES}
        for repo in REPOS
    }
    item_paths = {name: TEXTURES / "item" / f"mutant_skeleton_{name}.png" for name in ITEMS}
    before_items = {name: load_rgba(ROOT / path) for name, path in item_paths.items()}

    subprocess.run([sys.executable, "tools/generate_mutant_items.py"], cwd=ROOT, check=True)
    after_items = {name: load_rgba(ROOT / path) for name, path in item_paths.items()}
    preview_changed = False
    for name, before in before_items.items():
        changed = Counter((old, new) for old, new in zip(before.getdata(), after_items[name].getdata())
                          if old != new)
        print_rgb_stats(f"mutant_skeleton_{name}.png", changed)
        preview_changed |= bool(changed)

    main_atlases = {}
    for repo, atlases in sources.items():
        for name, before in atlases.items():
            after, changed = recolor_atlas(before)
            if repo == ROOT:
                main_atlases[name] = after
                preview_changed |= bool(changed)
            print_rgb_stats(f"{repo.name}/{name}.png", changed)
            if changed:
                after.save(repo / TEXTURES / "entity" / f"{name}.png")

    if preview_changed or not PREVIEW.exists():
        save_preview(sources[ROOT], main_atlases, before_items, after_items)
        print(f"Comparison sheet saved to {PREVIEW}")
    else:
        print(f"Existing before/after comparison retained at {PREVIEW}")


if __name__ == "__main__":
    main()
