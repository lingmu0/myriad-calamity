"""Enhance the existing restored 20-bone Mutant Skeleton model with sculpted anatomical & weapon details.

Strictly preserves:
- Exact 20 bone names, parent hierarchy, and pivots (100% animation compatibility)
- Existing vanilla-skeleton chalk-white bone + crimson + forged-iron + soul-cyan palette
- All existing baseline cubes and their exact UV mappings (plus tasteful surface refinement on skull/tabards)
- Clean, low-noise pixel art packed into unused y >= 96 space of the 1024x1024 atlas
"""
from __future__ import annotations

import copy
import json
import math
import random
import shutil
from pathlib import Path
from typing import Any

from PIL import Image, ImageDraw, ImageFont

from render_mutant_skeleton_views import render_views

ROOT = Path(__file__).resolve().parents[1]
REPOS = (ROOT, ROOT.with_name(f"{ROOT.name}-1201"))
ASSETS = Path("src/main/resources/assets/myriad_calamity")
WORK = ROOT / "modeling/work/mutant_skeleton_detail"
BASELINE_GEO = WORK / "baseline/mutant_skeleton.geo.json"
BASELINE_TEX = WORK / "baseline/mutant_skeleton.png"
CANDIDATE_GEO = WORK / "candidate/mutant_skeleton.geo.json"
CANDIDATE_TEX = WORK / "candidate/mutant_skeleton.png"
AUDIT_SHEET = ROOT / "modeling/previews/mutant_skeleton_detail_audit.png"

# Exact color palettes sampled directly from baseline mutant_skeleton.png for 100% unity
PALETTES = {
    "bone_bright": ((248, 249, 251), (235, 236, 238), (213, 214, 217), (180, 182, 186), (138, 140, 146)),
    "bone_mid":    ((224, 225, 228), (201, 202, 205), (179, 180, 183), (146, 148, 152), (112, 114, 118)),
    "horn_dark":   ((126, 128, 132), (105, 106, 110), (88, 90, 94),    (68, 70, 75),    (48, 50, 55)),
    "iron_dark":   ((82, 88, 100),   (60, 65, 76),    (49, 53, 63),    (38, 42, 51),    (26, 29, 36)),
    "iron_trim":   ((156, 163, 174), (118, 125, 136), (82, 88, 99),    (54, 59, 69),    (35, 39, 47)),
    "crimson":     ((148, 49, 56),   (129, 36, 43),   (108, 22, 29),   (84, 15, 21),    (58, 10, 14)),
    "wood_dark":   ((106, 70, 47),   (88, 55, 36),    (74, 43, 24),    (58, 33, 18),    (42, 23, 12)),
    "soul_cyan":   ((168, 255, 255), (108, 246, 255), (72, 218, 234),  (42, 174, 198),  (22, 122, 148)),
}


class AtlasPacker:
    """Packs crisp pixel-art face patches into the unused y >= 100 area of the 1024x1024 atlas."""

    def __init__(self, image: Image.Image, start_y: int = 104, density: float = 1.6, seed: int = 20261203):
        self.image = image.copy()
        self.size = image.width
        self.density = density
        self.rng = random.Random(seed)
        self.x = 2
        self.y = start_y
        self.row_h = 0
        self.cache: dict[tuple[int, int, str, str, str], dict[str, list[int]]] = {}

    def _paint_tile(self, w: int, h: int, material: str, face: str, style: str) -> Image.Image:
        hi, mid, worn, sh, crv = PALETTES[material]
        tile = Image.new("RGBA", (w, h), (*mid, 255))
        draw = ImageDraw.Draw(tile)
        rng = self.rng

        # Subtle directional shading matching MC lighting (bright top/north, deeper down)
        base_fill = mid
        if face == "up":
            base_fill = hi if material != "soul_cyan" else hi
        elif face == "down":
            base_fill = worn
        draw.rectangle((0, 0, w - 1, h - 1), fill=(*base_fill, 255))

        # Subtle structured grain (low noise, clean pixel blocks)
        if w * h >= 12 and material != "soul_cyan":
            count = max(1, (w * h) // 14)
            for _ in range(count):
                px = rng.randrange(w)
                py = rng.randrange(h)
                col = rng.choice((worn, mid, hi if face != "down" else worn))
                rx = 1 if (w >= 6 and rng.random() < 0.35) else 0
                ry = 1 if (h >= 6 and rng.random() < 0.35) else 0
                draw.rectangle((px, py, min(w - 1, px + rx), min(h - 1, py + ry)), fill=(*col, 255))

        # Crisp hard-edge bevel framing on larger tiles
        if w >= 3 and h >= 3:
            if material == "soul_cyan":
                draw.rectangle((0, 0, w - 1, h - 1), outline=(*sh, 255))
                if w >= 4 and h >= 4:
                    draw.rectangle((1, 1, w - 2, h - 2), fill=(*mid, 255))
                if w >= 5 and h >= 5:
                    draw.rectangle((w // 2 - 1, h // 2 - 1, w // 2, h // 2), fill=(*hi, 255))
            else:
                draw.line((0, 0, w - 1, 0), fill=(*hi, 255))
                draw.line((0, 0, 0, h - 1), fill=(*(hi if face != "down" else worn), 255))
                draw.line((w - 1, 1, w - 1, h - 1), fill=(*sh, 255))
                draw.line((1, h - 1, w - 1, h - 1), fill=(*sh, 255))

        # Special style motifs (rivets, tasset trim, fletching stripes, bone sutures)
        if style == "rivets" and w >= 5 and h >= 3:
            rivet = PALETTES["iron_trim"][0]
            draw.point((1, h // 2), fill=(*rivet, 255))
            draw.point((w - 2, h // 2), fill=(*rivet, 255))
            if w >= 9:
                draw.point((w // 2, h // 2), fill=(*rivet, 255))
        elif style == "tasset" and w >= 4 and h >= 6:
            # Dark iron plate with crimson inner panel and pale iron border rivets
            trim = PALETTES["iron_trim"][1]
            crim_mid = PALETTES["crimson"][1]
            crim_sh = PALETTES["crimson"][2]
            draw.rectangle((1, 1, w - 2, h - 2), fill=(*crim_mid, 255))
            draw.line((1, h - 2, w - 2, h - 2), fill=(*crim_sh, 255))
            draw.rectangle((0, 0, w - 1, h - 1), outline=(*crv, 255))
            draw.line((0, 0, w - 1, 0), fill=(*trim, 255))
            draw.line((0, h - 1, w - 1, h - 1), fill=(*trim, 255))
        elif style == "greave" and w >= 3 and h >= 6:
            # Forged iron shin guard with vertical bone-silver central keel
            keel = PALETTES["iron_trim"][0]
            draw.line((w // 2, 1, w // 2, h - 2), fill=(*keel, 255))
            draw.line((0, 1, w - 1, 1), fill=(*PALETTES["iron_trim"][1], 255))
            draw.line((0, h - 2, w - 1, h - 2), fill=(*PALETTES["iron_trim"][1], 255))
        elif style == "fletching" and w >= 3 and h >= 3:
            # Crimson feather vanes with light bone quill highlight
            quill = PALETTES["bone_bright"][1]
            draw.line((0, h // 2, w - 1, h // 2), fill=(*quill, 255))
            for k in range(1, w - 1, 2):
                draw.point((k, 0), fill=(*crv, 255))
                draw.point((k, h - 1), fill=(*crv, 255))
        elif style == "bone_crack" and w >= 6 and h >= 6:
            # Subtle hairline suture without harsh box frame
            mx, my = w // 2, h // 2
            draw.line([(mx - 1, my - 1), (mx, my), (mx + 1, my + 1)], fill=(*sh, 255))
            draw.point((mx + 1, my), fill=(*hi, 255))

        return tile

    def alloc_face(self, extent: tuple[float, float], material: str, face: str, style: str = "plain") -> dict[str, list[int]]:
        w = max(2, min(48, math.ceil(extent[0] * self.density)))
        h = max(2, min(48, math.ceil(extent[1] * self.density)))
        key = (w, h, material, face, style)
        if key in self.cache:
            return copy.deepcopy(self.cache[key])

        if self.x + w + 2 >= self.size:
            self.x = 2
            self.y += self.row_h + 3
            self.row_h = 0
        if self.y + h + 2 >= self.size:
            raise RuntimeError(f"Atlas full at y={self.y}")

        x, y = self.x, self.y
        self.x += w + 3
        self.row_h = max(self.row_h, h)

        tile = self._paint_tile(w, h, material, face, style)
        # 1px gutter extrusion so mipmapping / edge sampling never bleeds background
        padded = Image.new("RGBA", (w + 2, h + 2))
        padded.paste(tile, (1, 1))
        padded.paste(tile.crop((0, 0, w, 1)), (1, 0))
        padded.paste(tile.crop((0, h - 1, w, h)), (1, h + 1))
        padded.paste(padded.crop((1, 0, 2, h + 2)), (0, 0))
        padded.paste(padded.crop((w, 0, w + 1, h + 2)), (w + 1, 0))
        self.image.paste(padded, (x - 1, y - 1))

        if face in ("up", "down"):
            uv = {"uv": [x + w, y + h], "uv_size": [-w, -h]}
        else:
            uv = {"uv": [x, y], "uv_size": [w, h]}
        self.cache[key] = uv
        return copy.deepcopy(uv)

    def make_cube(
        self,
        origin: list[float],
        size: list[float],
        material: str,
        *,
        pivot: list[float] | None = None,
        rotation: list[float] | None = None,
        style: str = "plain",
    ) -> dict[str, Any]:
        sx, sy, sz = size
        extents = {
            "north": (sx, sy),
            "south": (sx, sy),
            "east":  (sz, sy),
            "west":  (sz, sy),
            "up":    (sx, sz),
            "down":  (sx, sz),
        }
        uv = {f: self.alloc_face(extents[f], material, f, style) for f in ("north", "east", "south", "west", "up", "down")}
        cube: dict[str, Any] = {
            "origin": [round(v, 4) for v in origin],
            "size": [round(v, 4) for v in size],
            "uv": uv,
        }
        if pivot is not None:
            cube["pivot"] = [round(v, 4) for v in pivot]
        if rotation is not None:
            cube["rotation"] = [round(v, 4) for v in rotation]
        return cube


def refine_existing_atlas_surfaces(img: Image.Image) -> None:
    """Add crisp, tasteful pixel-art details directly onto existing skull & crimson tabard patches."""
    draw = ImageDraw.Draw(img)
    bone_crv = (*PALETTES["bone_bright"][4], 255)
    bone_sh = (*PALETTES["bone_bright"][3], 255)
    bone_hi = (*PALETTES["bone_bright"][0], 255)
    iron_trim = (*PALETTES["iron_trim"][1], 255)
    iron_dark = (*PALETTES["iron_dark"][3], 255)
    soul_bright = (*PALETTES["soul_cyan"][1], 255)
    soul_mid = (*PALETTES["soul_cyan"][2], 255)

    # 1. Skull north face [198, 25, 15, 12] -> subtle hairline forehead crack & temple shadows
    sx, sy = 198, 25
    # Crisp hairline cranial crack on upper-right forehead (vanilla-bone cool-gray, not harsh black)
    for dx, dy in ((10, 1), (10, 2), (9, 3), (9, 4), (10, 5)):
        draw.point((sx + dx, sy + dy), fill=bone_sh)
    draw.point((sx + 11, sy + 2), fill=bone_hi)
    draw.point((sx + 10, sy + 4), fill=bone_hi)
    # Subtle smaller secondary crack on upper-left brow
    for dx, dy in ((3, 1), (4, 2), (4, 3)):
        draw.point((sx + dx, sy + dy), fill=bone_sh)

    # 2. Skull top face [266..281, 25..40] (up uv=[281,40], uv_size=[-15,-15]) -> cranial coronal suture
    ux, uy = 266, 25
    for k in range(3, 12):
        zig = 0 if k % 2 == 0 else 1
        draw.point((ux + k, uy + 7 + zig), fill=bone_sh)
    for k in range(2, 7):
        draw.point((ux + 7, uy + k), fill=bone_sh)

    # 3. Front crimson tabard north face [312, 2, 9, 21] -> tarnished-iron hem border + soul-cyan runic emblem!
    fx, fy, fw, fh = 312, 2, 9, 21
    # Crisp dark-iron + silver trim framing left/right/bottom hem
    draw.line((fx, fy + fh - 1, fx + fw - 1, fy + fh - 1), fill=iron_dark)
    draw.line((fx, fy + fh - 2, fx + fw - 1, fy + fh - 2), fill=iron_trim)
    draw.line((fx, fy + 2, fx, fy + fh - 2), fill=iron_dark)
    draw.line((fx + fw - 1, fy + 2, fx + fw - 1, fy + fh - 2), fill=iron_dark)
    # Subtle stitched tarnished-silver + soul-cyan center crest motif
    cx = fx + fw // 2
    for dy in range(4, 16):
        draw.point((cx, fy + dy), fill=iron_trim)
    # Small diamond soul-cyan woven sigil at center of tabard
    for dx, dy in ((0, 7), (-1, 8), (1, 8), (0, 9), (0, 12), (-1, 13), (1, 13), (0, 14)):
        draw.point((cx + dx, fy + dy), fill=soul_mid)
    draw.point((cx, fy + 8), fill=soul_bright)
    draw.point((cx, fy + 13), fill=soul_bright)
    # Also paint subtle matching bottom trim on south side of front tabard [323, 2, 9, 21]
    draw.line((323, 2 + 19, 323 + 8, 2 + 19), fill=iron_trim)
    draw.line((323, 2 + 20, 323 + 8, 2 + 20), fill=iron_dark)

    # 4. Back crimson tabard south face [379, 2, 11, 18] (and north [366, 2, 11, 18]) -> matching hem & center trim
    for bx in (366, 379):
        by, bw, bh = 2, 11, 18
        draw.line((bx, by + bh - 1, bx + bw - 1, by + bh - 1), fill=iron_dark)
        draw.line((bx, by + bh - 2, bx + bw - 1, by + bh - 2), fill=iron_trim)
        draw.line((bx, by + 2, bx, by + bh - 2), fill=iron_dark)
        draw.line((bx + bw - 1, by + 2, bx + bw - 1, by + bh - 2), fill=iron_dark)
        bcx = bx + bw // 2
        for dy in range(4, 13):
            draw.point((bcx, by + dy), fill=iron_trim)
        draw.point((bcx, by + 8), fill=soul_mid)

    # 5. Upper-arm crimson drapes [868, 25, 9, 11] & [879, 25, 9, 11] -> bottom iron trim edge
    for ax in (868, 879):
        draw.line((ax, 25 + 9, ax + 8, 25 + 9), fill=iron_trim)
        draw.line((ax, 25 + 10, ax + 8, 25 + 10), fill=iron_dark)


def add_mirror_x(bone_cubes: list[dict[str, Any]], packer: AtlasPacker, origin: list[float], size: list[float],
                 material: str, *, pivot: list[float] | None = None, rotation: list[float] | None = None,
                 style: str = "plain") -> None:
    """Append a cube on the left (-X) and its exact mirror on the right (+X)."""
    ox, oy, oz = origin
    sx, sy, sz = size
    # Left side as given
    bone_cubes.append(packer.make_cube([ox, oy, oz], [sx, sy, sz], material, pivot=pivot, rotation=rotation, style=style))
    # Mirror across X=0
    m_origin = [-(ox + sx), oy, oz]
    m_pivot = [-pivot[0], pivot[1], pivot[2]] if pivot is not None else None
    m_rot = [rotation[0], -rotation[1], -rotation[2]] if rotation is not None else None
    bone_cubes.append(packer.make_cube(m_origin, [sx, sy, sz], material, pivot=m_pivot, rotation=m_rot, style=style))


def build_enhanced() -> None:
    geo = json.loads(BASELINE_GEO.read_text("utf-8"))
    tex = Image.open(BASELINE_TEX).convert("RGBA")
    refine_existing_atlas_surfaces(tex)
    packer = AtlasPacker(tex, start_y=104, density=1.7, seed=20261203)

    bones = {b["name"]: b for b in geo["minecraft:geometry"][0]["bones"]}
    before_cubes = sum(len(b.get("cubes", [])) for b in bones.values())

    # =========================================================================
    # 1. HEAD: cranial crest, occipital plate, iron brow band & keystone,
    #    temple clasps, zygomatic arches, and forged-iron horn collars
    # =========================================================================
    hc = bones["head"]["cubes"]
    # Sculpted sagittal crown ridge on top of cranium
    hc.append(packer.make_cube([-1.3, 56.35, -5.6], [2.6, 0.85, 7.6], "bone_bright"))
    # Rear occipital skull bevel (blends cleanly in vanilla chalk-white bone)
    hc.append(packer.make_cube([-3.5, 50.4, 2.55], [7.0, 4.8, 0.85], "bone_bright", style="bone_crack"))
    # Forged-iron brow crown band & dark-iron brow keystone (keeps iconic dual-eye focus!)
    hc.append(packer.make_cube([-4.95, 55.1, -6.95], [9.9, 0.8, 1.05], "iron_dark",
                               pivot=[0, 55.45, -6.4], rotation=[-8, 0, 0], style="rivets"))
    hc.append(packer.make_cube([-0.85, 54.65, -7.55], [1.7, 1.35, 0.55], "iron_trim",
                               pivot=[0, 55.2, -7.3], rotation=[-8, 0, 0]))
    # Left & Right temple iron clasps + zygomatic bone cheek-arch struts
    add_mirror_x(hc, packer, [-5.15, 52.0, -5.4], [0.65, 2.4, 4.4], "iron_dark", style="rivets")
    add_mirror_x(hc, packer, [-4.95, 49.5, -4.6], [0.7, 1.45, 3.6], "bone_bright")
    # Forged-iron horn base collars & mid-shaft iron bands (centered flush on horn axes)
    add_mirror_x(hc, packer, [-6.2, 54.55, -4.7], [2.8, 1.1, 3.0], "iron_dark",
                 pivot=[-4.8, 56.4, -3.2], rotation=[22, 0, -26], style="rivets")
    add_mirror_x(hc, packer, [-7.15, 58.7, -2.65], [1.9, 0.7, 2.1], "iron_dark",
                 pivot=[-6.2, 59.2, -1.6], rotation=[34, 0, -16])

    # =========================================================================
    # 2. JAW: angled jawbone rami + dark-iron chin clasp
    # =========================================================================
    jc = bones["jaw"]["cubes"]
    add_mirror_x(jc, packer, [-4.0, 46.5, -3.2], [1.0, 3.1, 1.9], "bone_mid",
                 pivot=[-3.5, 48.0, -2.2], rotation=[16, 0, 0])
    jc.append(packer.make_cube([-1.4, 45.45, -7.35], [2.8, 1.35, 0.65], "iron_dark", style="rivets"))

    # =========================================================================
    # 3. CHEST & SPINE: angled clavicles, iron shoulder yoke straps, sternum
    #    soul-cage framing, xiphoid spike, dorsal scapulae & spine collars
    # =========================================================================
    cc = bones["chest"]["cubes"]
    # Angled clavicle collarbones rising from sternum to shoulders
    add_mirror_x(cc, packer, [-8.6, 46.3, -3.1], [6.6, 1.5, 1.9], "bone_bright",
                 pivot=[-5.3, 47.0, -2.15], rotation=[0, 10, -9])
    # Twin forged-iron yoke clamps strapping the collarbone bar
    add_mirror_x(cc, packer, [-7.8, 45.45, -2.6], [1.4, 3.05, 4.2], "iron_dark", style="rivets")
    # Upper sternum iron crest plate + micro soul-cyan stud
    cc.append(packer.make_cube([-2.55, 45.6, -5.95], [5.1, 1.85, 1.1], "iron_dark", style="rivets"))
    cc.append(packer.make_cube([-0.6, 46.05, -6.2], [1.2, 0.95, 0.45], "soul_cyan"))
    # Twin dark-iron sternum ribs cradling the glowing soul core
    add_mirror_x(cc, packer, [-2.95, 39.8, -5.45], [0.85, 4.6, 1.1], "iron_dark",
                 pivot=[-2.5, 42.1, -4.9], rotation=[0, 0, -10])
    # Tapered xiphoid lower sternum bone spike
    cc.append(packer.make_cube([-1.05, 36.65, -5.3], [2.1, 2.2, 1.2], "bone_bright",
                               pivot=[0, 37.75, -4.7], rotation=[16, 0, 0]))
    # Sculpted rear scapula shoulder-blade plates (blended chalk-white bone!)
    add_mirror_x(cc, packer, [-7.4, 40.8, 2.05], [4.6, 5.0, 1.15], "bone_bright",
                 pivot=[-5.1, 43.3, 2.6], rotation=[6, -14, -8])

    sc = bones["spine"]["cubes"]
    # Forged-iron vertebral collars + lateral transverse bone knobs on waist spine
    sc.append(packer.make_cube([-2.0, 31.85, -0.35], [4.0, 0.75, 3.9], "iron_dark", style="rivets"))
    sc.append(packer.make_cube([-2.0, 36.85, -0.75], [4.0, 0.75, 3.9], "iron_dark", style="rivets"))
    sc.append(packer.make_cube([-2.65, 35.15, 0.3], [5.3, 1.1, 1.4], "bone_mid"))

    # =========================================================================
    # 4. RIB_LEFT & RIB_RIGHT: forged-iron rib binding clasps on upper 2 ribs
    # =========================================================================
    rl = bones["rib_left"]["cubes"]
    rr = bones["rib_right"]["cubes"]
    for y_rib, x_off in ((44.55, -7.85), (42.05, -7.4)):
        rl.append(packer.make_cube([x_off, y_rib, -2.7], [2.1, 1.9, 1.4], "iron_dark",
                                   pivot=[x_off + 1.05, y_rib + 0.95, -2.0], rotation=[0, -10, 0], style="rivets"))
        rx = -(x_off + 2.1)
        rr.append(packer.make_cube([rx, y_rib, -2.7], [2.1, 1.9, 1.4], "iron_dark",
                                   pivot=[rx + 1.05, y_rib + 0.95, -2.0], rotation=[0, 10, 0], style="rivets"))

    # =========================================================================
    # 5. ARM_LEFT & ARM_RIGHT: layered pauldron crest, crimson drape iron strap,
    #    and upper-arm humerus iron band
    # =========================================================================
    for side, bname in ((-1, "arm_left"), (1, "arm_right")):
        ac = bones[bname]["cubes"]
        # Layered upper pauldron beveled iron ridge
        px = -14.7 if side < 0 else 9.3
        ac.append(packer.make_cube([px, 48.6, -3.5], [5.4, 1.0, 7.0], "iron_trim",
                                   pivot=[side * 12.0, 49.1, 0], rotation=[0, 0, side * 16], style="rivets"))
        # Iron cinch strap across the crimson upper-arm banner drape
        dx = -14.8 if side < 0 else 12.8
        ac.append(packer.make_cube([dx, 41.6, -2.85], [2.0, 1.15, 6.5], "iron_dark",
                                   pivot=[side * 13.8, 42.2, 0.4], rotation=[0, 0, side * 8], style="rivets"))
        # Mid-humerus forged iron ring
        hx = -12.95 if side < 0 else 9.45
        ac.append(packer.make_cube([hx, 37.0, -1.75], [3.5, 1.2, 3.5], "iron_dark", style="rivets"))

    # =========================================================================
    # 6. FOREARM_LEFT & FOREARM_RIGHT: iron elbow cop + olecranon bone spur,
    #    outer forearm vambrace plate, soul-cyan cuff gem, skeletal thumb
    # =========================================================================
    for side, bname in ((-1, "forearm_left"), (1, "forearm_right")):
        fc = bones[bname]["cubes"]
        # Rear-outer dark-iron elbow guard & pointed olecranon bone spur
        ex = -13.65 if side < 0 else 9.35
        fc.append(packer.make_cube([ex, 32.3, 0.9], [4.3, 3.3, 1.5], "iron_dark", style="rivets"))
        spx = -12.2 if side < 0 else 10.8
        fc.append(packer.make_cube([spx, 33.1, 1.9], [1.4, 1.5, 2.2], "horn_dark",
                                   pivot=[side * 11.5, 33.85, 3.0], rotation=[-24, 0, 0]))
        # Outer forearm vambrace iron plate
        vx = -13.55 if side < 0 else 12.65
        fc.append(packer.make_cube([vx, 25.8, -1.55], [0.9, 4.8, 2.9], "iron_dark", style="rivets"))
        # Glowing soul-cyan micro-rune stud on outer wrist cuff
        gx = -13.65 if side < 0 else 13.1
        fc.append(packer.make_cube([gx, 24.3, -0.55], [0.55, 1.0, 1.1], "soul_cyan"))
        # Inner articulated skeletal thumb & back-of-hand knuckle bar
        tx = -10.3 if side < 0 else 9.1
        fc.append(packer.make_cube([tx, 19.6, -2.5], [1.2, 2.1, 1.3], "bone_bright",
                                   pivot=[tx + 0.6, 20.65, -1.85], rotation=[-12, 0, -side * 22]))
        kx = -13.2 if side < 0 else 9.8
        fc.append(packer.make_cube([kx, 20.7, -2.45], [3.4, 0.85, 0.8], "bone_bright"))

    # =========================================================================
    # 7. PELVIS: crimson-and-iron hip tasset armor plates + belt iron studs
    # =========================================================================
    pc = bones["pelvis"]["cubes"]
    # Angled side-hip armor tassets flanking the front/back tabards
    add_mirror_x(pc, packer, [-7.55, 21.8, -3.0], [1.45, 6.4, 6.0], "iron_dark",
                 pivot=[-6.8, 27.6, 0], rotation=[0, 0, 13], style="tasset")
    # Front belt flanking rivets + rear belt clasp
    add_mirror_x(pc, packer, [-4.9, 28.45, -3.95], [1.9, 2.0, 0.7], "iron_dark", style="rivets")
    pc.append(packer.make_cube([-1.6, 28.3, 3.1], [3.2, 2.3, 0.9], "iron_dark", style="rivets"))

    # =========================================================================
    # 8. LEGS & SHINS: thigh straps, hip trochanter caps, forged-iron shin
    #    greaves, knee side flanges, rear heel spurs, and 3rd skeletal toe
    # =========================================================================
    for side, lname, sname in ((-1, "leg_left", "shin_left"), (1, "leg_right", "shin_right")):
        lc = bones[lname]["cubes"]
        # Mid-thigh iron ring strap + outer trochanter bone flare
        tx = -6.35 if side < 0 else 2.65
        lc.append(packer.make_cube([tx, 18.8, -1.45], [3.7, 1.4, 3.7], "iron_dark",
                                   pivot=[side * 4.5, 20.0, 0.4], rotation=[-5, 0, 0], style="rivets"))
        fx = -7.0 if side < 0 else 5.8
        lc.append(packer.make_cube([fx, 24.4, -1.2], [1.2, 2.4, 2.4], "bone_bright"))

        shc = bones[sname]["cubes"]
        # Beveled knee outer iron flange
        kx = -7.15 if side < 0 else 6.25
        shc.append(packer.make_cube([kx, 11.9, -2.3], [0.9, 3.4, 2.8], "iron_trim", style="rivets"))
        # Sculpted front shin greave armor plate with central keel (sleek, keeps chalk-white tibia visible)
        gx = -5.45 if side < 0 else 3.55
        shc.append(packer.make_cube([gx, 4.5, -1.1], [1.9, 6.8, 1.05], "iron_dark",
                                    pivot=[side * 4.5, 7.2, 1.0], rotation=[4, 0, 0], style="greave"))
        # Rear calcaneus heel spur
        hx = -5.3 if side < 0 else 3.7
        shc.append(packer.make_cube([hx, 0.25, 2.2], [1.6, 1.9, 1.8], "bone_mid",
                                    pivot=[side * 4.5, 1.2, 3.1], rotation=[-14, 0, 0]))
        # Middle third skeletal toe + dark-horn toe tips
        mx = -5.0 if side < 0 else 4.0
        shc.append(packer.make_cube([mx, 0.1, -6.9], [1.0, 1.4, 2.3], "bone_mid"))
        for clx in ((-6.45, -3.65) if side < 0 else (2.55, 5.35)):
            shc.append(packer.make_cube([clx, 0.1, -7.25], [1.1, 1.2, 0.85], "horn_dark"))

    # =========================================================================
    # 9. CROSSBOW, BOW LIMBS & NOCKED ARROW: buttstock cap, rail guides,
    #    trigger guard, front stirrup, limb iron bindings, recurve horn tips,
    #    and crimson cross-vaned arrow fletching
    # =========================================================================
    xc = bones["crossbow"]["cubes"]
    # Forged-iron buttstock heel cap + top cheek-rest rib
    xc.append(packer.make_cube([9.6, 22.35, 5.3], [3.8, 4.1, 1.5], "iron_dark", style="rivets"))
    xc.append(packer.make_cube([10.35, 25.85, 1.4], [2.3, 0.9, 4.1], "wood_dark"))
    # Twin raised iron bolt-rail side guides along upper stock
    xc.append(packer.make_cube([9.45, 26.7, -15.9], [0.55, 0.75, 15.6], "iron_trim"))
    xc.append(packer.make_cube([13.0, 26.7, -15.9], [0.55, 0.75, 15.6], "iron_trim"))
    # Low-profile rear iron sight bridge & soul-cyan aim pip
    xc.append(packer.make_cube([9.7, 26.75, -2.0], [3.6, 0.85, 0.9], "iron_dark", style="rivets"))
    xc.append(packer.make_cube([11.1, 27.25, -2.1], [0.8, 0.65, 0.5], "soul_cyan"))
    # Underside forged-iron trigger guard loop
    xc.append(packer.make_cube([10.9, 20.6, -4.8], [1.2, 0.9, 4.6], "iron_dark"))
    xc.append(packer.make_cube([10.9, 20.6, -1.1], [1.2, 2.3, 0.9], "iron_dark"))
    xc.append(packer.make_cube([10.9, 20.6, -5.2], [1.2, 2.0, 0.9], "iron_dark"))
    # Front forged-iron foot stirrup loop (3 clean bars)
    xc.append(packer.make_cube([9.1, 24.0, -21.1], [0.75, 1.0, 3.0], "iron_trim"))
    xc.append(packer.make_cube([13.15, 24.0, -21.1], [0.75, 1.0, 3.0], "iron_trim"))
    xc.append(packer.make_cube([9.1, 24.0, -21.6], [4.8, 1.0, 0.75], "iron_trim"))

    # Bow limbs: iron clamping collars + flush sculpted dark-horn recurve tips
    # Note: outer limb segment on bow_limb_l is origin [-4.1,23.6,-11.8], size [5.8,1.8,2.0], pivot [-1.2,24.5,-10.8], rot [0,34,0]
    # Its outer end (x=-4.1 in local) rotates around (-1.2,-10.8) by +34° to (-3.60, -9.18).
    bl = bones["bow_limb_l"]["cubes"]
    bl.append(packer.make_cube([5.8, 22.95, -14.65], [1.6, 3.1, 3.3], "iron_dark",
                               pivot=[4.5, 24.5, -13.0], rotation=[0, 14, 0], style="rivets"))
    bl.append(packer.make_cube([-0.6, 23.1, -14.55], [1.3, 2.8, 3.1], "iron_trim",
                               pivot=[4.5, 24.5, -13.0], rotation=[0, 14, 0]))
    bl.append(packer.make_cube([-5.8, 23.75, -10.1], [2.9, 1.5, 1.6], "horn_dark",
                               pivot=[-3.5, 24.5, -9.3], rotation=[0, 50, 0]))
    bl.append(packer.make_cube([-5.5, 23.65, -8.5], [1.1, 1.7, 1.1], "iron_trim",
                               pivot=[-3.5, 24.5, -9.3], rotation=[0, 50, 0]))

    # Mirror on bow_limb_r around X=11.5: outer end is (+26.60, -9.18)
    br = bones["bow_limb_r"]["cubes"]
    br.append(packer.make_cube([15.6, 22.95, -14.65], [1.6, 3.1, 3.3], "iron_dark",
                               pivot=[18.5, 24.5, -13.0], rotation=[0, -14, 0], style="rivets"))
    br.append(packer.make_cube([22.3, 23.1, -14.55], [1.3, 2.8, 3.1], "iron_trim",
                               pivot=[18.5, 24.5, -13.0], rotation=[0, -14, 0]))
    br.append(packer.make_cube([25.9, 23.75, -10.1], [2.9, 1.5, 1.6], "horn_dark",
                               pivot=[26.5, 24.5, -9.3], rotation=[0, -50, 0]))
    br.append(packer.make_cube([27.4, 23.65, -8.5], [1.1, 1.7, 1.1], "iron_trim",
                               pivot=[26.5, 24.5, -9.3], rotation=[0, -50, 0]))

    # Nocked arrow: crimson cross-vaned fletching feathers + glowing soul-cyan collar band
    na = bones["nocked_arrow"]["cubes"]
    na.append(packer.make_cube([9.3, 26.8, -4.1], [4.4, 0.45, 4.0], "crimson", style="fletching"))
    na.append(packer.make_cube([11.25, 25.1, -4.1], [0.5, 3.8, 4.0], "crimson", style="fletching"))
    na.append(packer.make_cube([10.55, 26.05, -15.4], [1.9, 1.9, 1.6], "soul_cyan"))

    after_cubes = sum(len(b.get("cubes", [])) for b in bones.values())
    print(f"Mutant Skeleton detail upgrade: {before_cubes} -> {after_cubes} cubes (+{after_cubes - before_cubes}), atlas packed up to y={packer.y + packer.row_h}")

    CANDIDATE_GEO.parent.mkdir(parents=True, exist_ok=True)
    CANDIDATE_GEO.write_text(json.dumps(geo, indent="\t") + "\n", encoding="utf-8")
    packer.image.save(CANDIDATE_TEX)

    # Render candidate views & assemble side-by-side BEFORE vs AFTER audit sheet
    before_imgs = render_views(BASELINE_GEO, BASELINE_TEX, WORK / "before", WORK / "before_sheet.png", size=420, title="Mutant Skeleton (BEFORE)")
    after_imgs = render_views(CANDIDATE_GEO, CANDIDATE_TEX, WORK / "after", WORK / "after_sheet.png", size=420, title="Mutant Skeleton (AFTER - Sculpted Details)")

    # Build side-by-side comparison sheet (4 key views: 3/4 Front, Head & Ribcage, Crossbow & Arm, Back)
    compare_keys = [
        ("02_3q_front",   "3/4 Front"),
        ("07_head_chest", "Head & Ribcage Closeup"),
        ("08_crossbow",   "Crossbow & Arm Closeup"),
        ("06_3q_back",    "3/4 Back"),
    ]
    tile_sz = 420
    pad, header, row_label = 14, 52, 26
    sheet_w = 4 * tile_sz + 5 * pad
    sheet_h = header + 2 * (tile_sz + row_label + pad) + pad
    sheet = Image.new("RGB", (sheet_w, sheet_h), (14, 18, 25))
    draw = ImageDraw.Draw(sheet)
    try:
        f_title = ImageFont.truetype("segoeuib.ttf", 22)
        f_sub = ImageFont.truetype("segoeuib.ttf", 15)
    except OSError:
        f_title = ImageFont.load_default()
        f_sub = f_title
    draw.text((pad, 12), f"Mutant Skeleton Sculptural Detail Audit  ({before_cubes} -> {after_cubes} cubes, 20 bones preserved)", fill="#f1f5f9", font=f_title)
    for col, (key, label) in enumerate(compare_keys):
        x = pad + col * (tile_sz + pad)
        # Row 0: BEFORE
        y0 = header
        draw.text((x + 4, y0 + 4), f"BEFORE - {label}", fill="#94a3b8", font=f_sub)
        sheet.paste(before_imgs[key], (x, y0 + row_label))
        # Row 1: AFTER
        y1 = header + tile_sz + row_label + pad
        draw.text((x + 4, y1 + 4), f"AFTER - {label}", fill="#7dd3fc", font=f_sub)
        sheet.paste(after_imgs[key], (x, y1 + row_label))

    AUDIT_SHEET.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(AUDIT_SHEET)
    print(f"Saved BEFORE/AFTER audit sheet -> {AUDIT_SHEET}")


if __name__ == "__main__":
    build_enhanced()
