"""Build the original Mutant Skeleton assets for both loaders and render their pose sheet.

Run with Python 3.9+, NumPy and Pillow. All coordinates are in Blockbench units,
with +Y up, -Z forward and the creature's right on -X. One block is 16 units.
"""

import json
import math
import random
import re
from io import BytesIO
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
REPOS = (ROOT, ROOT.with_name(f"{ROOT.name}-1201"))
ASSETS = Path("src/main/resources/assets/myriad_calamity")
PREVIEW = ROOT / "modeling/previews/mutant_skeleton_v2_preview.png"
ZERO = (0, 0, 0)
ONE = (1, 1, 1)
UP = (0, 1, 0)
MODEL_X = (1, 0, 0)

# GeckoLib per-face UV order, top-left through bottom-left. Its east and west
# labels follow the baked, X-reflected model.
FACES = {
    "north": (2, 3, 1, 0),
    "east": (6, 2, 0, 4),
    "south": (7, 6, 4, 5),
    "west": (3, 7, 5, 1),
    "up": (6, 7, 3, 2),
    "down": (0, 1, 5, 4),
}
NORMALS = (
    (0, 0, -1), (-1, 0, 0), (0, 0, 1), (1, 0, 0), UP, (0, -1, 0),
)
CORNER_OFFSETS = np.array([(x, y, z) for z in (0, 1) for y in (0, 1) for x in (0, 1)])

PALETTES = {
    "bone": ("#EAECEE", "#C8CBCE", "#9BA0A6", "#6C7178", "#3E4248"),
    "chalk": ("#F3F4F5", "#DBDDE0", "#B3B7BC", "#848A90", "#51555B"),
    "aged": ("#DCE0E3", "#AEB3B8", "#878D94", "#626970", "#3E4248"),
    "joint": ("#A7ABB0", "#7D838A", "#686D75", "#50555C", "#363A41"),
    "socket": ("#36393E", "#282A2E", "#23252A", "#1B1D21", "#1A1C20"),
    "wood": ("#906B4D", "#664830", "#573B29", "#4C3422", "#32251D"),
    "wrap": ("#8A7E70", "#625951", "#504942", "#423C38", "#332F2B"),
    "hemp": ("#ECEBE1", "#D4D4CE", "#B6B6AF", "#969791", "#777971"),
}
PALETTES = {
    name: tuple(tuple(bytes.fromhex(color[1:])) for color in colors)
    for name, colors in PALETTES.items()
}


def vector(values):
    return [round(float(value), 5) for value in values]


def unit(values):
    return np.asarray(values) / np.linalg.norm(values)


def rotation(angles):
    """GeckoLib ZYX rotation in the model coordinate system before X reflection."""
    x, y, z = np.radians(np.asarray(angles) * (-1, 1, -1))
    cx, cy, cz = np.cos((x, y, z))
    sx, sy, sz = np.sin((x, y, z))
    return np.array([
        [cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx],
        [sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx],
        [-sy, cy * sx, cy * cx],
    ])


def angles(matrix):
    y = math.asin(float(np.clip(-matrix[2, 0], -1, 1)))
    if abs(math.cos(y)) < 1e-7:
        x, z = 0, math.atan2(-matrix[0, 1], matrix[1, 1])
    else:
        x = math.atan2(matrix[2, 1], matrix[2, 2])
        z = math.atan2(matrix[1, 0], matrix[0, 0])
    return np.degrees((-x, y, -z))


def axis_frame(direction, crosswise=MODEL_X):
    along = unit(direction)
    across = np.asarray(crosswise) - along * np.dot(along, crosswise)
    if np.linalg.norm(across) < 1e-6:
        across = np.cross(along, (0, 0, 1))
    across = unit(across)
    return np.column_stack((across, along, np.cross(across, along)))


class Atlas:
    def __init__(self, size, density, seed):
        self.image = Image.new("RGBA", (size, size))
        self.size = size
        self.density = density
        self.rng = random.Random(seed)
        self.x = self.y = 1
        self.row_height = 0

    def tile(self, extent, material, face):
        width, height = (max(2, math.ceil(dim * self.density)) for dim in extent)
        if self.x + width + 1 >= self.size:
            self.x = 1
            self.y += self.row_height + 2
            self.row_height = 0
        if self.y + height + 1 >= self.size:
            raise ValueError(f"Texture atlas exhausted at {face} {extent}")
        x, y = self.x, self.y
        self.x += width + 2
        self.row_height = max(self.row_height, height)

        tile = self.paint(width, height, material, face)
        # Extrude each tile by one texel, including the corners.
        padded = Image.new("RGB", (width + 2, height + 2))
        padded.paste(tile, (1, 1))
        padded.paste(tile.crop((0, 0, width, 1)), (1, 0))
        padded.paste(tile.crop((0, height - 1, width, height)), (1, height + 1))
        padded.paste(padded.crop((1, 0, 2, height + 2)), (0, 0))
        padded.paste(padded.crop((width, 0, width + 1, height + 2)), (width + 1, 0))
        self.image.paste(padded, (x - 1, y - 1))
        if face in ("up", "down"):
            return {"uv": [x + width, y + height], "uv_size": [-width, -height]}
        return {"uv": [x, y], "uv_size": [width, height]}

    def paint(self, width, height, material, face):
        palette = PALETTES["bone" if material == "nose" else material]
        highlight, mid, worn, shadow, crevice = palette
        tile = Image.new("RGB", (width, height), mid)
        ink = ImageDraw.Draw(tile)
        rng = self.rng

        # Small contiguous blocks give porous bone and oak a pixel-art grain.
        for _ in range(width * height // 10):
            x, y = rng.randrange(width), rng.randrange(height)
            run_x = rng.choice((0, 0, 1, 2))
            run_y = rng.choice((1, 2, 4)) if material == "wood" else rng.choice((0, 0, 1))
            color = rng.choice((worn, worn, mid, highlight))
            ink.rectangle((x, y, x + run_x, y + run_y), fill=color)
        if min(width, height) >= 4 and material not in ("socket", "hemp"):
            ink.line((0, 0, width - 1, 0), fill=highlight)
            ink.line((0, 1, 0, height - 2), fill=highlight if face != "down" else worn)
            ink.line((width - 1, 1, width - 1, height - 1), fill=worn)
            ink.line((0, height - 1, width - 1, height - 1), fill=shadow)
        if min(width, height) >= 10 and material in ("bone", "aged", "chalk", "wood"):
            x, y = rng.randrange(2, width - 4), rng.randrange(2, height - 4)
            if material == "wood":
                ink.line((x, y, x, height - 2), fill=crevice)
                ink.line((x + 1, y + 2, x + 1, height - 3), fill=worn)
            elif rng.randrange(3) != 0:
                ink.line([(x, y), (x + 2, y), (x + 2, y + 2), (x + 4, y + 2)], fill=shadow)
                ink.line((x + 2, y + 3, x + 4, y + 3), fill=highlight)
        if material == "nose":
            ink.polygon(
                [(width // 2, 0), (width - 1, height - 2), (0, height - 2)],
                fill=PALETTES["socket"][-2],
            )
        return tile


class Rig:
    def __init__(self, name, size, density, seed, bounds):
        self.atlas = Atlas(size, density, seed)
        self.bones = {}
        self.description = {
            "identifier": f"geometry.{name}",
            "texture_width": size,
            "texture_height": size,
            "visible_bounds_width": bounds[0],
            "visible_bounds_height": bounds[1],
            "visible_bounds_offset": [0, bounds[2], 0],
        }

    def bone(self, name, pivot=ZERO, parent=None):
        data = {"name": name, "pivot": vector(pivot)}
        if parent is not None:
            data["parent"] = parent
        self.bones[name] = data
        return name

    def box(self, bone, center, size, material="bone", orient=ZERO, faces=None):
        cube = {"origin": vector(np.asarray(center) - np.asarray(size) / 2), "size": vector(size)}
        if np.linalg.norm(orient) > 1e-6:
            cube.update(pivot=vector(center), rotation=vector(orient))
        w, h, d = size
        extents = ((w, h), (d, h), (w, h), (d, h), (w, d), (w, d))
        cube["uv"] = {
            face: self.atlas.tile(extent, (faces or {}).get(face, material), face)
            for face, extent in zip(FACES, extents)
        }
        self.bones[bone].setdefault("cubes", []).append(cube)

    def link(self, bone, start, end, width, depth, material="bone", *, across=MODEL_X, overlap=0.12):
        direction = np.subtract(end, start)
        center = (np.asarray(start) + end) / 2
        length = np.linalg.norm(direction) + overlap
        self.box(bone, center, (width, length, depth), material, angles(axis_frame(direction, across)))

    def geometry(self):
        return {
            "format_version": "1.12.0",
            "minecraft:geometry": [{"description": self.description, "bones": list(self.bones.values())}],
        }


def pelvis_shape(rig, bone, origin):
    def p(x, y, z):
        return np.add(origin, (x, y, z))

    rig.box(bone, p(0, 1, 2.4), (4.6, 4.2, 3.8), "aged", (-9, 0, 0))
    rig.link(bone, p(-3.5, -1.7, -2.7), p(3.5, -1.7, -2.7), 1.5, 1.7, across=UP)
    for side in (-1, 1):
        rig.box(bone, p(side * 5.65, 1.8, 0.6), (4.5, 3.7, 6.1), "bone", (1, side * -15, side * -21))
        rig.box(bone, p(side * 6.25, 3.05, 0.75), (3.8, 1.4, 5.9), "chalk", (2, side * -15, side * -20))
        rig.box(bone, p(side * 5.45, -0.43, 0.3), (3.3, 3.45, 3.95), "aged", (8, 0, side * -16))
        rig.link(bone, p(side * 6.4, .4, -2.2), p(side * 3.8, -1.8, -2.7), 1.65, 1.8)
        rig.link(bone, p(side * 5.7, .2, 2.2), p(side * 3.5, -1.9, .5), 1.65, 1.95, "aged")
        rig.link(bone, p(side * 2.3, 1.3, 2.4), p(side * 5.6, 2.6, 1.1), 2.15, 2.45, across=UP)


def skull_shape(rig, head, jaw, origin):
    def p(x, y, z):
        return np.add(origin, (x, y, z))

    # A rear vault, recessed socket floors, and separate facial bones leave real socket depth.
    rig.box(head, p(0, 2.95, 0.15), (10.5, 3.6, 10.15), "chalk", faces={"north": "bone"})
    rig.box(head, p(0, -1.5, 1.0), (10.05, 5.5, 8.35), "bone")
    rig.box(head, p(0, -.67, -3.45), (8.25, 4.4, .76), "aged", faces={"north": "socket"})
    rig.box(head, p(0, -.5, -4.34), (1.28, 3.85, 1.38), "bone")
    rig.box(head, p(0, -2.35, -5.04), (2.15, 1.85, .68), "bone", faces={"north": "nose"})
    for side in (-1, 1):
        rig.box(head, p(side * 2.55, .98, -4.75), (5.08, 1.7, 1.55), "chalk", (0, 0, side * -7))
        rig.box(head, p(side * 4.58, -.81, -3.86), (1.35, 3.9, 2.45), "bone", (0, 0, side * -7))
        rig.box(head, p(side * 3.85, -2.32, -4.38), (2.55, 1.62, 2.55), "chalk", (3, side * 10, side * -20))
        rig.box(head, p(side * 2.0, -3.19, -4.43), (2.9, 1.3, 1.5), "bone", (0, 0, side * -8))
        rig.link(jaw, p(side * 4.31, -3.2, -1.2), p(side * 3.2, -6.27, -4.20), 1.32, 1.5, "aged")
        rig.box(jaw, p(side * 4.35, -3.25, -1.35), (1.9, 1.85, 1.83), "joint")
    rig.box(head, p(0, -3.96, -4.25), (6.75, 1.05, 1.9), "aged")
    rig.box(jaw, p(0, -6.24, -4.14), (7.05, 1.3, 2.35), "bone")
    rig.box(jaw, p(0, -6.65, -4.85), (4.85, .74, 1.24), "chalk")
    for index in range(-2, 3):
        rig.box(head, p(index * 1.16, -4.57 + abs(index) * .09, -5.02),
                (.96, 1.00, .89), "chalk" if index % 2 == 0 else "bone")
    for index in (-1.5, -.5, .5, 1.5):
        rig.box(jaw, p(index * 1.34, -5.46 + abs(index) * .08, -5.0), (1.02, .91, .82), "chalk")


def vertebra(rig, bone, center, width, tilt):
    x, y, z = center
    rig.box(bone, center, (width, 2.28, 3.35), "bone", (tilt, 0, 0))
    rig.box(bone, (x, y - 1.22, z), (width * .64, 1.03, 2.61), "joint", (tilt, 0, 0))
    rig.box(bone, (x, y + .45, z + .64), (width + .72, 1.02, 2.1), "chalk", (tilt, 0, 0))
    rig.link(bone, (x, y + .45, z + 1.05), (x, y + 1.55, z + 3.7), 1.36, 1.13, "aged")
    rig.link(bone, (x, y + .99, z + 2.6), (x, y + 1.84, z + 4.02), .85, .73, "bone")


def ribs(rig, bone, side, rows, offset=ZERO):
    for y, z, width, depth, gauge in rows:
        # Each arc lives on its spinal hinge. Nothing fills the volume between the arcs.
        path = [
            (.42, y + .37, z + .25),
            (width * .56, y + .09, z + .82),
            (width * .93, y - .42, z - depth * .22),
            (width, y - 1.00, z - depth * .66),
            (width * .67, y - 1.45, z - depth),
            (max(.60, 9.8 - width), y - 1.75, z - depth * 1.08),
        ]
        path = [np.add((side * x, height, reach), offset) for x, height, reach in path]
        for index, (start, end) in enumerate(zip(path, path[1:])):
            material = ("aged", "bone", "chalk", "bone", "chalk")[index]
            rig.link(bone, start, end, gauge * (1.0 - index * .056), gauge * (1.28 - index * .098),
                     material, across=UP, overlap=.79)


def shoulder_shape(rig, bone, origin, side):
    def p(x, y, z):
        return np.add(origin, (side * x, y, z))

    rig.box(bone, p(.35, .32, .48), (4.9, 3.05, 5.4), "aged", (-14, side * 10, side * -14))
    rig.link(bone, p(-2.05, 1.08, .5), p(2.6, 2.0, -.6), 2.5, 3.7, "chalk", across=UP)
    rig.link(bone, p(.22, 1.0, -1.57), p(2.92, 1.64, -2.16), 1.56, 2.15, "bone", across=UP)
    rig.link(bone, p(1.63, 1.89, .42), p(3.47, 3.78, .82), 1.76, 1.8, "bone")
    rig.link(bone, p(2.65, 2.95, .61), p(4.39, 4.06, 1.05), .98, 1.22, "chalk", across=UP)
    rig.link(bone, p(-.6, .83, 1.95), p(2.75, 2.45, 2.76), 1.2, 1.5, "bone", across=UP)


def humerus(rig, bone, shoulder, elbow):
    rig.link(bone, shoulder, elbow, 2.44, 2.54, "bone")
    rig.box(bone, shoulder, (3.45, 3.68, 3.73), "joint")
    rig.box(bone, np.add(elbow, (0, .45, 0)), (3.12, 2.75, 3.35), "aged", (12, 0, -9))


def forearm(rig, bone, elbow, wrist):
    for offset, width in ((-.78, 1.36), (.78, 1.11)):
        rig.link(bone, np.add(elbow, (offset * 1.08, 0, 0)),
                 np.add(wrist, (offset * .75, 0, .48)), width, 1.78, "bone" if offset < 0 else "aged")
    rig.box(bone, elbow, (2.76, 2.3, 2.68), "joint")
    rig.box(bone, wrist, (2.54, 2.22, 2.45), "aged", (20, 0, 0))


def claw(rig, bone, pivot, holding):
    def p(x, y, z):
        return np.add(pivot, (x, y, z))

    rig.box(bone, p(0, -.16, .48 if holding else 0), (2.7, 2.45, 1.88), "bone", (12, 0, 0))
    for offset in (-1, 0, 1):
        base = p(offset * .76, -.77, .42 if holding else -.08)
        knuckle = p(offset * (1.03 if holding else 1.23), -1.68, -.62)
        tip = p(offset * (1.04 if holding else 1.47), -1.09 if holding else -2.74, -1.24)
        rig.link(bone, base, knuckle, .69, .95, "chalk")
        rig.link(bone, knuckle, tip, .53, .76, "bone")


BOW_GRIP = np.array((-15.35, 25.75, -5.90))
BOW_READY = np.array((0, -34, -12))
BOW_TIPS = {"upper": np.array((0, 16.9, 5.2)), "lower": np.array((0, -16.9, 5.2))}
BOW_PIVOTS = {side: np.array((0, sign * 2.6, .42)) for side, sign in (("upper", 1), ("lower", -1))}
NOCK = np.array((0, 0, 5.2))


def bow_shape(rig):
    bow = rig.bone("bow", BOW_GRIP, "hand_right")
    rig.box(bow, BOW_GRIP, (1.78, 5.7, 1.73), "wood", (5, 0, 0))
    for y in (-1.55, -.52, .53, 1.58):
        rig.box(bow, BOW_GRIP + (0, y, 0), (1.97, .84, 1.94), "wrap", (5, 0, 0))

    for side, sign in (("upper", 1), ("lower", -1)):
        pivot = BOW_PIVOTS[side]
        limb = rig.bone(f"bow_limb_{side}", BOW_GRIP + pivot, bow)
        points = (pivot, (0, sign * 6.35, 1.92), (0, sign * 11.58, 5.48),
                  (0, sign * 14.4, 6.58), BOW_TIPS[side])
        for index, (a, b) in enumerate(zip(points, points[1:])):
            rig.link(limb, BOW_GRIP + a, BOW_GRIP + b,
                     (1.80, 1.59, 1.21, .74)[index], (1.5, 1.2, .96, .68)[index],
                     "wood", overlap=.58)
        for index in (0, 1, 2):
            a, b = np.asarray(points[index]), np.asarray(points[index + 1])
            start, end = BOW_GRIP + a * .91 + b * .09, BOW_GRIP + a * .13 + b * .87
            rig.link(limb, start + (0, 0, -.61), end + (0, 0, -.61),
                     (1.42, 1.21, .89)[index], .81, "bone")
            wrap = start * .37 + end * .63
            rig.box(limb, wrap + (0, 0, .04), ((1.95, 1.73, 1.41)[index], .72, 1.84),
                    "wrap", angles(axis_frame(b - a)))
        rig.box(limb, BOW_GRIP + BOW_TIPS[side], (.94, 1.04, 1.28), "chalk", (sign * -26, 0, 0))

    string = rig.bone("bowstring", BOW_GRIP + NOCK, bow)
    for side, tip in BOW_TIPS.items():
        tip_world = BOW_GRIP + tip
        segment = rig.bone(f"bowstring_{side}", tip_world, string)
        rig.link(segment, tip_world, BOW_GRIP + NOCK, .23, .23, "hemp", overlap=.08)
    arrow = rig.bone("nocked_arrow", BOW_GRIP + NOCK, bow)
    tip = BOW_GRIP + NOCK + (0, 0, -21)
    tail = BOW_GRIP + NOCK
    rig.link(arrow, tail, tip + (0, 0, 3.24), .49, .49, "wood")
    for offset in (-1, 1):
        rig.link(arrow, tail + (offset * .98, 0, -.65), tail + (0, 0, -4.3), .83, .38, "aged")
        rig.link(arrow, tip + (offset * 1.34, 0, 4.12), tip + (0, 0, .77), .92, .69, "bone")
    rig.link(arrow, tip + (0, 0, 3.9), tip, 1.14, .88, "chalk")


def skeleton():
    rig = Rig("mutant_skeleton", 1024, 2.8, 582140, (6.5, 6, 2.4))
    rig.bone("root")
    pelvis = (0, 26.6, 1.75)
    rig.bone("pelvis", pelvis, "root")
    pelvis_shape(rig, "pelvis", pelvis)
    rig.bone("spine", (0, 29, 3.6), "pelvis")
    rig.bone("chest", (0, 37.3, 3.05), "spine")
    rig.bone("neck", (0, 46.4, .05), "chest")
    rig.bone("head", (0, 50.4, -4.1), "neck")
    rig.bone("jaw", (0, 49.99, -5.75), "head")
    skull_shape(rig, "head", "jaw", (0, 53.25, -6.9))

    for i, (y, z) in enumerate(((30.1, 3.9), (33.25, 4.16), (36.4, 3.8), (39.55, 2.68), (42.7, 1.6))):
        vertebra(rig, "spine" if i < 3 else "chest", (0, y, z), 3.65 + .25 * i, 6 + i * 3)
    rig.box("chest", (0, 45.7, .83), (4.35, 3.4, 4.25), "aged", (17, 0, 0))
    for y, z, width in ((47.4, -.58, 3.27), (48.7, -2.32, 3.12), (49.85, -4.04, 3.43)):
        rig.box("neck", (0, y, z), (width, 2.5, 2.37), "bone", (43, 0, 0))
        rig.box("neck", (0, y + .71, z + .43), (width * .58, 1.17, 1.78), "aged", (37, 0, 0))

    rows = (
        (46.1, 1.25, 9.22, 7.4, 1.91), (42.9, 2.12, 10.6, 8.9, 1.91),
        (39.55, 2.94, 10.33, 9.2, 1.76), (36.18, 3.7, 9.64, 8.5, 1.63),
        (32.9, 4.05, 8.1, 7.55, 1.42),
    )
    for side, sign in (("left", 1), ("right", -1)):
        rib = rig.bone(f"rib_{side}", (sign * .5, 39.9, 3.1), "chest")
        ribs(rig, rib, sign, rows)
        sternum = [(sign * x, y, z) for x, y, z in
                   ((1.11, 44.42, -6.47), (.82, 40.9, -7.35), (.84, 37.45, -6.83), (1.3, 34.9, -5.48))]
        for a, b in zip(sternum, sternum[1:]):
            rig.link(rib, a, b, 1.42, 1.45, "bone", overlap=.84)

        shoulder = np.array((sign * 10.75, 45.2, .65))
        elbow = np.array((sign * 14.65, 34.5, 1.72))
        wrist = np.array((14.45, 23.88, -2.96)) if sign > 0 else BOW_GRIP
        upper = rig.bone(f"arm_{side}", shoulder, "chest")
        lower = rig.bone(f"forearm_{side}", elbow, upper)
        hand = rig.bone(f"hand_{side}", wrist, lower)
        rig.link("chest", (sign * 1.95, 45.65, .84), (sign * 6, 46.95, .22), 2.37, 2.84, "aged", across=UP)
        rig.link("chest", (sign * 5.2, 47.1, .29), shoulder + (0, .56, 0), 2.07, 2.49, "bone", across=UP)
        humerus(rig, upper, shoulder, elbow)
        shoulder_shape(rig, upper, shoulder, sign)
        forearm(rig, lower, elbow, wrist)
        claw(rig, hand, wrist, holding=sign < 0)

        hip = np.array((sign * 4.6, 25.65, 1.88))
        knee = np.array((sign * 6.80, 13.4, -2.92))
        ankle = np.array((sign * 7.35, 2.26, 1.5))
        leg = rig.bone(f"leg_{side}", hip, "pelvis")
        shin = rig.bone(f"shin_{side}", knee, leg)
        foot = rig.bone(f"foot_{side}", ankle, shin)
        rig.link(leg, hip, knee, 2.94, 2.75, "bone")
        rig.box(leg, hip, (3.55, 3.22, 3.62), "joint")
        rig.box(leg, knee + (0, .42, -.26), (3.72, 3.55, 3.52), "bone", (14, 0, sign * -12))
        rig.box(shin, knee + (0, -.27, -.94), (2.35, 2.73, 1.96), "chalk", (-15, 0, 0))
        for offset, width, material in ((-.65, 1.67, "bone"), (.74, 1.2, "aged")):
            rig.link(shin, knee + (offset, 0, .35), ankle + (offset * .66, 0, 0), width, 1.96, material)
        rig.box(foot, ankle, (2.88, 2.67, 2.87), "aged", (17, sign * 10, 0))
        rig.box(foot, (sign * 7.4, .91, -.35), (4.15, 1.82, 5.0), "bone", (0, sign * 7, 0))
        for toe in (-1, 0, 1):
            x = sign * 7.42 + toe * 1.25
            z = -3.88 + abs(toe) * .69
            rig.box(foot, (x, .67, z), (1.26, 1.34, 2.78), "chalk", (0, sign * 7 - toe * 12, 0))
            rig.box(foot, (x + toe * .23, .39, z - 1.12), (.88, .78, .98), "bone")
    bow_shape(rig)
    return rig


def fragments():
    rig = Rig("mutant_skeleton_parts", 256, 1.55, 582141, (2, 3, .5))
    pelvis_shape(rig, rig.bone("pelvis"), ZERO)
    ribs(rig, rig.bone("rib"), 1, [(0, 0, 9.64, 8.5, 1.72)], (-5.1, .6, 3.45))
    skull = rig.bone("skull")
    skull_shape(rig, skull, skull, (0, 1.45, 0))
    limb = rig.bone("limb")
    humerus(rig, limb, (-1.35, 5.5, -.85), (1.43, -5.5, .74))
    shoulder_shape(rig, rig.bone("shoulder_pad"), (-.75, -1.6, -.1), 1)
    spine = rig.bone("spine")
    for i in range(3):
        vertebra(rig, spine, (0, (i - 1) * 3.13, -.68 * i), 3.8 + .34 * i, 13 + i * 6)
    return rig


class Pose:
    def __init__(self, rig):
        self.bones = rig.bones
        self.channels = {}

    def set(self, bone, **values):
        self.channels.setdefault(bone, {}).update(values)

    def transform(self, name):
        if name is None:
            return np.identity(3), np.zeros(3)
        bone = self.bones[name]
        tracks = self.channels.get(name, {})
        pivot = np.array(bone["pivot"])
        local = rotation(tracks.get("rotation", ZERO)) * tracks.get("scale", ONE)
        offset = pivot - local @ pivot + tracks.get("position", ZERO)
        parent, anchor = self.transform(bone.get("parent"))
        return parent @ local, parent @ offset + anchor

    def solve(self, names, target, bend, end_rotation):
        """Pose two rigid links to meet a world-space palm or ankle target."""
        upper, lower, end = names
        shoulder, elbow, wrist = (np.array(self.bones[name]["pivot"]) for name in names)
        parent, anchor = self.transform(self.bones[upper]["parent"])
        upper_rest, lower_rest = elbow - shoulder, wrist - elbow
        a, b = np.linalg.norm(upper_rest), np.linalg.norm(lower_rest)
        toward = parent.T @ (np.asarray(target) - anchor) - shoulder
        distance = np.clip(np.linalg.norm(toward), abs(a - b) + .02, a + b - .035)
        direction = unit(toward)
        bend = parent.T @ np.asarray(bend) - direction * np.dot(parent.T @ bend, direction)
        projection = (a * a - b * b + distance * distance) / (2 * distance)
        upper_dir = direction * projection + unit(bend) * math.sqrt(max(0, a * a - projection * projection))
        lower_dir = direction * distance - upper_dir

        upper_rotation = axis_frame(upper_dir) @ axis_frame(upper_rest).T
        lower_rotation = axis_frame(lower_dir) @ axis_frame(lower_rest).T
        self.set(upper, rotation=angles(upper_rotation))
        self.set(lower, rotation=angles(upper_rotation.T @ lower_rotation))
        self.set(end, rotation=angles((parent @ lower_rotation).T @ end_rotation))


def encode_clip(length, loop, poses, easing=None):
    bones = {}
    for time, pose in poses:
        for bone, channels in pose.channels.items():
            for channel, values in channels.items():
                keys = bones.setdefault(bone, {}).setdefault(channel, {})
                key = {"vector": vector(values)}
                if time and easing:
                    key["easing"] = easing
                keys[f"{time:.4f}".rstrip("0").rstrip(".")] = key
    for channels in bones.values():
        for channel, keys in channels.items():
            frames = list(keys.items())
            if all(frame["vector"] == frames[0][1]["vector"] for _, frame in frames):
                channels[channel] = dict((frames[0], frames[-1]))
    return {"loop": loop, "animation_length": length, "bones": bones}


def calm_pose(rig, breath):
    pose = Pose(rig)
    pose.set("chest", rotation=(breath * 2.4, 0, 0), position=(0, breath * .31, 0))
    pose.set("neck", rotation=(-breath * 1.2, 0, 0))
    pose.set("head", rotation=(-breath * .8, 0, 0))
    pose.set("jaw", rotation=(5 + breath * 3.4, 0, 0))
    pose.set("rib_left", rotation=(0, -breath * 3.6, 0))
    pose.set("rib_right", rotation=(0, breath * 3.6, 0))
    pose.set("arm_left", rotation=(breath * 1.7, 0, -breath * 1.2))
    pose.set("arm_right", rotation=(-breath * 1.9, 0, breath * 1.1))
    pose.set("bow", rotation=BOW_READY + (breath * 2.1, breath * 4, -breath * 2.3))
    pose.set("nocked_arrow", scale=ZERO)
    return pose


def ankle_pose(pose, side, height, stride, pitch, width=0):
    names = (f"leg_{side}", f"shin_{side}", f"foot_{side}")
    sign = 1 if side == "left" else -1
    target = np.array(pose.bones[names[2]]["pivot"]) + (sign * width, height, stride)
    pose.solve(names, target, (sign * .16, 0, -1), rotation((pitch, 0, 0)))


def walk(rig):
    poses = []
    for step in range(9):
        angle = math.tau * (step % 8) / 8
        swing = math.cos(angle)
        cross = math.sin(angle)
        pose = calm_pose(rig, .45 + .25 * cross)
        pose.set("pelvis", position=(cross * .62, -.40 + .63 * abs(cross), -.44),
                 rotation=(1.9, cross * 5.2, cross * -3.0))
        pose.set("chest", rotation=(4.3 + 1.75 * abs(cross), cross * -8.4, cross * 3.5))
        pose.set("neck", rotation=(-2.8, cross * 2.0, 0))
        pose.set("head", rotation=(-2.2, cross * 2.1, cross * -1.6))
        for side, sign in (("left", 1), ("right", -1)):
            lift = max(0, sign * cross)
            ankle_pose(pose, side, 3.25 * lift, 5.45 * sign * swing, sign * swing * 10 * lift)
            pose.set(f"arm_{side}", rotation=(-21 * sign * swing, sign * 2.0, -sign * (2 + 2.9 * abs(cross))))
            pose.set(f"forearm_{side}", rotation=(sign * 7.0 * swing + 4, 0, sign * 1.5))
        pose.set("bow", rotation=BOW_READY + (3 - swing * 4.5, 5.5 * swing, cross * 5.4))
        poses.append((step * .175, pose))
    return encode_clip(1.4, True, poses, "easeInOutSine")


def melee(rig):
    # Anticipate the sweep, hit on the third game tick, then let the bow carry through.
    states = (
        (0, 0, 0, 0, 0, 0, 0),
        (.07, -6, -24, 22, -32, 26, 3),
        (.15, 15, 22, -48, 31, -17, 13),
        (.28, 10, 39, -57, 42, -29, 10),
        (.47, 4, 14, -23, 17, -13, 4),
        (.70, 0, 0, 0, 0, 0, 0),
    )
    poses = []
    for time, lean, turn, arm, reverse, cant, gape in states:
        pose = calm_pose(rig, 0)
        pose.set("pelvis", rotation=(lean * .28, turn * .28, -turn * .09),
                 position=(-turn * .011, -abs(lean) * .041, -max(lean, 0) * .12))
        pose.set("chest", rotation=(lean, turn, -turn * .14))
        pose.set("neck", rotation=(-lean * .56, -turn * .25, 0))
        pose.set("jaw", rotation=(5 + gape, 0, 0))
        pose.set("arm_right", rotation=(arm, reverse, -abs(arm) * .36))
        pose.set("forearm_right", rotation=(-abs(arm) * .44, turn * -.44, cant * .47))
        pose.set("arm_left", rotation=(arm * -.59, reverse * -.58, -abs(arm) * .19))
        pose.set("forearm_left", rotation=(-abs(arm) * .37, turn * .62, 0))
        pose.set("bow", rotation=BOW_READY + (abs(arm) * .24, turn * .37, cant))
        for side in ("left", "right"):
            ankle_pose(pose, side, 0, 0, 0)
        poses.append((time, pose))
    return encode_clip(.70, False, poses, "easeInOutSine")


def constrict(rig):
    # The large spread is held just long enough to read before the inward recoil.
    states = (
        (0, 0, 0, 0, 0, 0, 0),
        (.16, -3, 17, 14, 1.6, 2, 7),
        (.31, -7, 42, 29, 6, 1, 19),
        (.45, -8, 61, 47, 9, 2, 25),
        (.51, -5, 52, 39, 8, 3, 20),
        (.59, 13, -9, -35, 4, 17, 7),
        (.68, 9, -4, -25, 3, 13, 3),
        (.84, 3, 4, -12, 1, 5, 1),
        (1, 0, 0, 0, 0, 0, 0),
    )
    poses = []
    for time, lean, spread, reach, raise_by, forward, gape in states:
        pose = calm_pose(rig, 0)
        pose.set("pelvis", position=(0, -.048 * abs(lean), -max(lean, 0) * .10))
        pose.set("chest", rotation=(lean, 0, 0), position=(0, 0, -.079 * max(lean, 0)))
        pose.set("neck", rotation=(-lean * .35, 0, 0))
        pose.set("jaw", rotation=(5 + gape, 0, 0))
        pose.set("rib_left", rotation=(0, -spread, -spread * .084))
        pose.set("rib_right", rotation=(0, spread, spread * .084))
        for side, sign in (("left", 1), ("right", -1)):
            names = (f"arm_{side}", f"forearm_{side}", f"hand_{side}")
            palm = np.array(rig.bones[names[2]]["pivot"]) + (sign * reach * .248, raise_by, -forward)
            pose.solve(names, palm, (sign * .86, -.26, .84), rotation((-raise_by * 2, sign * reach * .5, 0)))
            ankle_pose(pose, side, 0, 0, 0)
        pose.set("bow", rotation=BOW_READY + (0, -spread * .19, spread * .35))
        poses.append((time, pose))
    return encode_clip(1, False, poses, "easeInOutSine")


def set_bow_draw(pose, draw, flex, visible):
    draw_offset = np.array((max(draw, 0) * .055, 0, draw))
    nock = NOCK + draw_offset
    pose.set("bowstring", position=draw_offset)
    pose.set("nocked_arrow", position=draw_offset, scale=(visible,) * 3)

    for side, tip in BOW_TIPS.items():
        pivot = BOW_PIVOTS[side]
        bend = (-flex if side == "upper" else flex, 0, 0)
        moved = pivot + rotation(bend) @ (tip - pivot)
        initial = NOCK - tip
        pulled = nock - moved
        pose.set(f"bow_limb_{side}", rotation=bend)
        pose.set(f"bowstring_{side}", position=moved - tip - draw_offset,
                 rotation=angles(axis_frame(pulled) @ axis_frame(initial).T),
                 scale=(1, np.linalg.norm(pulled) / np.linalg.norm(initial), 1))
    return nock


# Time, world grip, bow angles, string pull, limb flex, arrow scale, left-hand
# contact weight, body crouch, chest wind-up yaw, and airborne knee tuck.
SHOOT = (
    (0, BOW_GRIP, BOW_READY, 0, 0, 0, 0, 0, 0, 0),
    (.20, (-13.7, 32, -8.9), (8, -20, -21), 0, 0, 0, .28, -.38, -7, 0),
    (.45, (-8.1, 41.9, -13.5), (2, -7, -16), 0, 0, 0, 1, -.75, -5, 0),
    (.49, (-8.1, 42.4, -14), (1, -6, -15), .5, .8, 1, 1, -.78, -5, 0),
    (.74, (-7.9, 44.2, -17.9), (-1, -3, -13), 5.4, 9, 1, 1, -.89, 2, 0),
    (1.05, (-7.45, 45.18, -19.65), (0, 0, -12), 9.7, 17, 1, 1, -.94, 9, 0),
    (1.26, (-7.45, 45.22, -19.65), (0, 0, -12), 9.82, 17.5, 1, 1, -.94, 9, 0),
    (1.30, (-7.46, 45.88, -20.12), (-4, -2, -13), -1.7, -6.0, 0, .68, -.90, 10, 0),
    (1.37, (-8.5, 45.65, -16.7), (-5, -4, -16), .42, 2.6, 0, .18, -.66, 8, 0),
    (1.49, (-11.9, 35.2, -9.6), (3, -17, -17), 0, 0, 0, 0, -.25, 2, 0),
    (1.60, BOW_GRIP, BOW_READY, 0, 0, 0, 0, 0, 0, 0),
)
MULTI_SHOT = (
    (0, BOW_GRIP, BOW_READY, 0, 0, 0, 0, 0, 0, 0),
    (.24, (-13.1, 29.2, -8.1), (8, -27, -32), 0, 0, 0, .07, -.87, -10, 0),
    (.46, (-10.1, 30.4, -9.0), (4, -24, -35), 0, 0, 0, .45, -2.45, -14, 0),
    (.61, (-7.55, 42.5, -12.3), (-14, -16, -25), 0, 0, 0, 1, .3, -12, 3.5),
    (.65, (-8.1, 43.4, -13), (-15, -12, -23), .55, 1, 1, 1, .3, -12, 4.4),
    (.92, (-7.3, 46.6, -15.2), (-21, 4, -17), 7.1, 13, 1, 1, .6, -4, 7.6),
    (1.18, (-7.1, 48.0, -16.6), (-18, -5, -15), 9.1, 16.5, 1, 1, .45, 5, 7),
    (1.22, (-7.8, 48.2, -16.1), (-23, -14, -19), -1.5, -5.8, 0, .6, .34, 12, 6.6),
    (1.26, (-7.5, 47.1, -14.7), (-15, -15, -20), 6.35, 12, 1, 1, -.1, 14, 5.6),
    (1.30, (-7.4, 48.0, -15.4), (-19, -19, -20), -1.3, -5.4, 0, .4, -.21, 17, 4.6),
    (1.34, (-8.1, 45.8, -13.6), (-12, -19, -20), 5.7, 10.9, 1, 1, -.34, 15, 3.5),
    (1.38, (-8.9, 45.9, -14.2), (-16, -24, -19), -1.1, -4.2, 0, .36, -.37, 15, 2.4),
    (1.50, BOW_GRIP, BOW_READY, 0, 0, 0, 0, 0, 0, 0),
)


def aim(rig, states):
    poses = []
    for index, state in enumerate(states):
        if index == 0:
            samples = [state]
        else:
            previous = states[index - 1]
            steps = math.ceil((state[0] - previous[0]) / .072)
            samples = []
            for step in range(1, steps + 1):
                t = step / steps
                weight = .5 - .5 * math.cos(t * math.pi)
                values = [np.asarray(a) * (1 - weight) + np.asarray(b) * weight
                          for a, b in zip(previous[1:], state[1:])]
                samples.append((previous[0] * (1 - t) + state[0] * t, *values))

        for time, grip, orient, draw, flex, visible, reach, crouch, twist, tuck in samples:
            pose = calm_pose(rig, 0)
            weight = np.clip(reach + tuck * .045, 0, 1)
            pose.set("pelvis", position=(0, crouch, 0), rotation=(crouch * -1.8, twist * .34, 0))
            pose.set("chest", rotation=(crouch * -4, twist, twist * -.14))
            pose.set("neck", rotation=(crouch * 2.0, -twist * .65, 0))
            pose.set("head", rotation=(orient[0] * weight * .65 + crouch * 1.8,
                                       orient[1] * weight * .55 - twist * .65, 0))
            pose.set("jaw", rotation=(5 + weight * 3.5 + tuck * .93, 0, 0))

            bow_matrix = rotation(orient)
            # The right palm and bow grip share a pivot. The left palm follows the actual nock.
            hand_orientation = bow_matrix @ rotation(BOW_READY * (1 - weight)).T
            pose.solve(("arm_right", "forearm_right", "hand_right"), grip, (-.9, -.85, .69), hand_orientation)
            pose.set("bow", rotation=angles(hand_orientation.T @ bow_matrix))
            nock = set_bow_draw(pose, draw, flex, visible)
            _, right_offset = pose.transform("hand_right")
            contact = hand_orientation @ BOW_GRIP + right_offset + bow_matrix @ nock
            rest = np.asarray(rig.bones["hand_left"]["pivot"])
            left_target = rest * (1 - reach) + contact * reach
            pose.solve(("arm_left", "forearm_left", "hand_left"), left_target,
                       (.84, -.7, .75), rotation((-24 * reach, -37 * reach, -62 * reach)))

            ankle_pose(pose, "left", tuck * .51, tuck * -.35, tuck * -3)
            ankle_pose(pose, "right", tuck * .89, tuck * .79, tuck * 4.6)
            poses.append((time, pose))
    return encode_clip(states[-1][0], False, poses)


def animations(rig):
    breath = ((0, 0), (.59, .32), (1.24, 1), (1.83, .36), (2.4, 0))
    idle = [(time, calm_pose(rig, expansion)) for time, expansion in breath]
    for (time, pose), jitter in zip(idle, (0, 1.4, 0, -1.55, 0)):
        pose.channels["jaw"]["rotation"] = (pose.channels["jaw"]["rotation"][0] + jitter, 0, 0)
    return {
        "format_version": "1.8.0",
        "geckolib_format_version": 2,
        "animations": {
            "idle": encode_clip(2.4, True, idle, "easeInOutSine"),
            "walk": walk(rig),
            "melee": melee(rig),
            "constrict": constrict(rig),
            "shoot": aim(rig, SHOOT),
            "multi_shot": aim(rig, MULTI_SHOT),
        },
    }


def sample_track(keys, time):
    frames = [(float(t), key) for t, key in keys.items()]
    if time <= frames[0][0]:
        return frames[0][1]["vector"]
    for (start, before), (end, after) in zip(frames, frames[1:]):
        if time <= end:
            weight = (time - start) / (end - start)
            if after.get("easing") == "easeInOutSine":
                weight = .5 - .5 * math.cos(math.pi * weight)
            return np.array(before["vector"]) * (1 - weight) + np.array(after["vector"]) * weight
    return frames[-1][1]["vector"]


def posed_faces(rig, clip, time):
    pose = Pose(rig)
    for bone, channels in clip["bones"].items():
        pose.set(bone, **{channel: sample_track(keys, time) for channel, keys in channels.items()})
    for bone, data in rig.bones.items():
        transform, offset = pose.transform(bone)
        if np.linalg.det(transform) < 1e-9:
            continue
        for cube in data.get("cubes", ()):
            vertices = np.array(cube["origin"]) + CORNER_OFFSETS * cube["size"]
            turn = rotation(cube.get("rotation", ZERO))
            if "pivot" in cube:
                vertices = (vertices - cube["pivot"]) @ turn.T + cube["pivot"]
            vertices = vertices @ transform.T + offset
            normal_transform = np.linalg.inv(transform).T @ turn
            for (face, indices), normal in zip(FACES.items(), NORMALS):
                yield vertices[list(indices)], unit(normal_transform @ normal), cube["uv"][face]


def texture_polygons(points, uv, atlas, brightness):
    """Split long faces for painter depth ordering, preserving every atlas texel."""
    u, v = uv["uv"]
    du, dv = uv["uv_size"]
    width, height = abs(du), abs(dv)
    dx = (points[1] - points[0]) / width
    dy = (points[3] - points[0]) / height
    origin = points[0]
    xs = np.arange(width + 1)[None, :, None] * dx
    ys = np.arange(height + 1)[:, None, None] * dy
    lattice = (origin + xs + ys).tolist()
    u_step, v_step = (1 if du > 0 else -1), (1 if dv > 0 else -1)
    u_start, v_start = u - int(du < 0), v - int(dv < 0)
    for y in range(0, height, 4):
        for x in range(0, width, 4):
            columns, rows = min(x + 4, width), min(y + 4, height)
            midpoint = origin + dx * ((x + columns) / 2) + dy * ((y + rows) / 2)
            texels = []
            for j in range(y, rows):
                for i in range(x, columns):
                    corners = (lattice[j][i], lattice[j][i + 1], lattice[j + 1][i + 1], lattice[j + 1][i])
                    rgba = atlas[u_start + i * u_step, v_start + j * v_step]
                    if rgba[3]:
                        color = tuple(round(channel * brightness) for channel in rgba[:3])
                        texels.append(([(round(p[0]), round(p[1])) for p in corners], color))
            yield midpoint[2], texels


def render_panel(canvas, faces, atlas, yaw, elevation):
    yaw, elevation = math.radians(yaw), math.radians(elevation)
    camera = np.array((math.sin(yaw) * math.cos(elevation), math.sin(elevation),
                       -math.cos(yaw) * math.cos(elevation)))
    right = np.array((math.cos(yaw), 0, math.sin(yaw)))
    up = np.cross(right, camera)
    projection = np.column_stack((right, -up, camera))
    light = unit(camera * .73 - right * .49 + up * .61)
    width, height = canvas.size

    faces = list(faces)
    all_points = np.concatenate([face for face, _, _ in faces]) @ projection
    low, high = all_points.min(axis=0), all_points.max(axis=0)
    scale = min(7.35, (width - 50) / (high[0] - low[0]), (height - 75) / (high[1] - low[1]))
    origin = np.array((width / 2 - (low[0] + high[0]) * scale / 2, height - 29 - high[1] * scale, 0))

    # The foot plane is lightly marked so the pitch and ground contact read in each view.
    ink = ImageDraw.Draw(canvas)
    floor_oval = np.array([(18 * math.cos(i * math.tau / 64), -.04, 9 * math.sin(i * math.tau / 64))
                           for i in range(64)])
    ground = floor_oval @ projection * scale + origin
    ink.polygon([tuple(point[:2]) for point in ground], fill="#24292B")
    ink.line([tuple(point[:2]) for point in np.vstack((ground, ground[0]))], fill="#353D3E", width=1)

    tiles = []
    for points, normal, uv in faces:
        if np.dot(normal, camera) <= 1e-8:
            continue
        brightness = .64 + .36 * max(0.0, float(np.dot(normal, light)))
        tiles.extend(texture_polygons(points @ projection * scale + origin, uv, atlas, brightness))
    # Orthographic depth increases toward the camera, so paint the far tiles first.
    for _, texels in sorted(tiles, key=lambda tile: tile[0]):
        for polygon, color in texels:
            ink.polygon(polygon, fill=color)


def font(size, bold=False):
    for name in (("segoeuib.ttf", "DejaVuSans-Bold.ttf") if bold else ("segoeui.ttf", "DejaVuSans.ttf")):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            pass
    return ImageFont.load_default()


def preview_sheet(rig, document, texture):
    panels = (
        ("Front", "Idle", "idle", .38, 0, 0),
        ("Three-quarter", "Idle", "idle", .38, -36, 11),
        ("Side profile", "Idle", "idle", .38, -90, 0),
        ("Back", "Idle", "idle", .38, 180, 7),
        ("Full draw", "Shoot / 1.05 s", "shoot", 1.05, 57, 6),
        ("Rib spread", "Constrict / 0.45 s", "constrict", .45, -24, 8),
    )
    panel_w, panel_h, margin, gap, header = 512, 512, 26, 14, 90
    sheet = Image.new("RGB", (margin * 2 + panel_w * 3 + gap * 2, header + panel_h * 2 + gap + margin), "#161A1C")
    ink = ImageDraw.Draw(sheet)
    ink.text((margin, 18), "Mutant Skeleton", font=font(37, True), fill="#E9E9E4")
    ink.text((sheet.width - margin, 37), "Myriad Calamity  /  Model & animation", anchor="ra",
             font=font(20), fill="#BCC1BC")
    ink.line((margin, 72, sheet.width - margin, 72), fill="#717A6C", width=1)
    title_font, detail_font = font(21, True), font(16)
    atlas = texture.load()
    for index, (title, detail, clip, time, yaw, elevation) in enumerate(panels):
        panel = Image.new("RGB", (panel_w, panel_h), "#2B3032")
        render_panel(panel, posed_faces(rig, document["animations"][clip], time), atlas, yaw, elevation)
        draw = ImageDraw.Draw(panel)
        draw.rectangle((0, 0, panel_w - 1, panel_h - 1), outline="#3E4647")
        draw.text((17, 15), title, font=title_font, fill="#ECEDE8")
        draw.text((panel_w - 17, 19), detail, anchor="ra", font=detail_font, fill="#BFC8BE")
        draw.line((17, 47, panel_w - 17, 47), fill="#3E4647", width=1)
        x = margin + index % 3 * (panel_w + gap)
        y = header + index // 3 * (panel_h + gap)
        sheet.paste(panel, (x, y))
    return sheet


def validate(rig, parts, clips):
    assert "head" in rig.bones
    assert [bone for bone, data in parts.bones.items() if "parent" not in data] == [
        "pelvis", "rib", "skull", "limb", "shoulder_pad", "spine",
    ]
    for model in (rig, parts):
        for name, data in model.bones.items():
            assert "parent" not in data or data["parent"] in model.bones, name
            for cube in data.get("cubes", ()):
                assert all(size > 0 for size in cube["size"]), name
                for uv in cube["uv"].values():
                    for start, span in zip(uv["uv"], uv["uv_size"]):
                        assert 0 <= start <= model.atlas.size and 0 <= start + span <= model.atlas.size, name
    expected = {"idle": 2.4, "walk": 1.4, "melee": .7, "constrict": 1, "shoot": 1.6, "multi_shot": 1.5}
    assert set(clips["animations"]) == set(expected)
    for name, clip in clips["animations"].items():
        assert clip["animation_length"] == expected[name]
        assert clip["loop"] == (name in ("idle", "walk"))
        assert set(clip["bones"]) <= rig.bones.keys()
        assert "nocked_arrow" in clip["bones"]
        for channels in clip["bones"].values():
            for keys in channels.values():
                times = list(map(float, keys))
                assert times == sorted(set(times)) and times[0] == 0 and times[-1] == expected[name]
                if clip["loop"]:
                    assert next(iter(keys.values()))["vector"] == next(reversed(keys.values()))["vector"]
        arrow = clip["bones"]["nocked_arrow"]["scale"]
        assert arrow["0"]["vector"] == list(ZERO)
        if name in ("shoot", "multi_shot"):
            assert any(key["vector"] == list(ONE) for key in arrow.values())
        else:
            assert all(key["vector"] == list(ZERO) for key in arrow.values())


def json_bytes(document):
    formatted = json.dumps(document, indent=2, allow_nan=False)
    compact_vectors = re.sub(r"\[\s+(-?\d[\d.eE+-]*(?:,\s+-?\d[\d.eE+-]*)*)\s+\]",
                             lambda match: "[" + " ".join(match[1].split()) + "]", formatted)
    compact_fields = re.sub(
        r'\{\n\s+("(?:vector|uv)": \[[^\n]+\](?:,\n\s+"(?:easing|uv_size)": [^\n]+)?)\n\s+\}',
        lambda match: "{" + re.sub(r"\n\s+", " ", match[1]) + "}",
        compact_vectors,
    )
    return (compact_fields + "\n").encode("utf-8")


def png_bytes(image):
    buffer = BytesIO()
    image.save(buffer, format="PNG", optimize=True)
    return buffer.getvalue()


def main():
    rig, parts = skeleton(), fragments()
    motion = animations(rig)
    validate(rig, parts, motion)
    texture = png_bytes(rig.atlas.image)
    with Image.open(BytesIO(texture)) as baked:
        preview = preview_sheet(rig, motion, baked)
    files = {
        "geo/entity/mutant_skeleton.geo.json": json_bytes(rig.geometry()),
        "animations/entity/mutant_skeleton.animation.json": json_bytes(motion),
        "textures/entity/mutant_skeleton.png": texture,
        "geo/entity/mutant_skeleton_parts.geo.json": json_bytes(parts.geometry()),
        "textures/entity/mutant_skeleton_parts.png": png_bytes(parts.atlas.image),
    }
    for repo in REPOS:
        for name, content in files.items():
            (repo / ASSETS / name).write_bytes(content)
    PREVIEW.parent.mkdir(parents=True, exist_ok=True)
    PREVIEW.write_bytes(png_bytes(preview))
    print(f"Generated {len(files)} model and animation assets in both repositories.")
    print(f"Preview saved to {PREVIEW}")


if __name__ == "__main__":
    main()
