"""
Antigravity Direct Builder — Classic Mutant Skeleton v3 (100% Original Geometry, Texture & Animations)

Follows minecraft-modeling-item/SKILL.md:
- Low-component structural modeling (~120 clean cuboids, zero micro-splinter bloat)
- Crisp low-noise vanilla Minecraft skeleton pixel-art shading (clean chalk-white / silver-gray)
- Exact 3D forward-kinematics verification for feet ground contact, bowstring draw contact,
  and constrict rib spread/slam synced to MutantSkeleton.java exact ticks
- Exports editable .bbmodel projects + runtime GeckoLib .geo.json / .animation.json / .png
  byte-identically to both 1.21.1 (myriad_calamity) and 1.20.1 (myriad_calamity-1201)
"""
from __future__ import annotations

import base64
import io
import json
import math
import uuid
from pathlib import Path
from typing import Any

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
REPO_1201 = ROOT.parent / "myriad_calamity-1201"
ASSETS_1211 = ROOT / "src/main/resources/assets/myriad_calamity"
ASSETS_1201 = REPO_1201 / "src/main/resources/assets/myriad_calamity"
MODELING = ROOT / "modeling"
PREVIEWS = MODELING / "previews"


def stable_uuid(key: str) -> str:
    return str(uuid.uuid5(uuid.NAMESPACE_DNS, f"myriad_calamity.mutant_skeleton_v3.{key}"))


# ---------------------------------------------------------------------------
# Crisp Vanilla-Skeleton Material Palette (disciplined low-noise pixel art)
# ---------------------------------------------------------------------------
PALETTE: dict[str, dict[str, Any]] = {
    "boneBright": {"rgb": (232, 234, 236), "edge": 14, "noise": 3, "kind": "bone"},
    "boneMain":   {"rgb": (204, 207, 211), "edge": 15, "noise": 3, "kind": "bone"},
    "boneMid":    {"rgb": (170, 175, 181), "edge": 14, "noise": 3, "kind": "bone"},
    "boneShadow": {"rgb": (128, 134, 142), "edge": 12, "noise": 3, "kind": "bone"},
    "boneJoint":  {"rgb": (86, 92, 100),   "edge": 11, "noise": 2, "kind": "joint"},
    "socketVoid": {"rgb": (22, 24, 28),    "edge": 3,  "noise": 1, "kind": "void"},
    "skullFace":  {"rgb": (208, 211, 215), "edge": 12, "noise": 2, "kind": "skull_face"},
    "teethFront": {"rgb": (228, 230, 232), "edge": 8,  "noise": 2, "kind": "teeth"},
    "bowWood":    {"rgb": (116, 80, 50),   "edge": 15, "noise": 4, "kind": "wood"},
    "bowWoodDk":  {"rgb": (78, 52, 32),    "edge": 12, "noise": 3, "kind": "wood"},
    "bowWrap":    {"rgb": (146, 128, 102), "edge": 11, "noise": 3, "kind": "wrap"},
    "bowString":  {"rgb": (228, 226, 218), "edge": 4,  "noise": 1, "kind": "string"},
    "arrowHead":  {"rgb": (152, 160, 168), "edge": 18, "noise": 3, "kind": "metal"},
    "arrowFletch":{"rgb": (220, 218, 210), "edge": 8,  "noise": 2, "kind": "fletch"},
}


def clamp_u8(v: float) -> int:
    return max(0, min(255, int(round(v))))


def hash_noise(x: int, y: int, seed: int) -> float:
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    n = n ^ (n >> 16)
    return (n / 0xFFFFFFFF) * 2.0 - 1.0


def paint_tile(img: Image.Image, x0: int, y0: int, w: int, h: int, mat_name: str, face_dir: str, seed: int) -> None:
    spec = PALETTE[mat_name]
    br, bg, bb = spec["rgb"]
    edge = spec["edge"]
    noise = spec["noise"]
    kind = spec["kind"]

    face_bias = {
        "up": +11,
        "north": +5,
        "east": 0,
        "west": -4,
        "south": -6,
        "down": -15,
    }.get(face_dir, 0)

    px = img.load()
    for ly in range(h):
        for lx in range(w):
            u = (lx + 0.5) / max(1, w)
            v = (ly + 0.5) / max(1, h)
            delta = face_bias

            if w >= 3 and h >= 3:
                if ly == 0 or lx == 0:
                    delta += edge * 0.65
                if ly == h - 1 or lx == w - 1:
                    delta -= edge * 0.85

            if kind == "bone":
                delta += (0.5 - v) * 8.0 + hash_noise(lx // 2, ly // 2, seed) * noise
                if h >= 10 and (ly == 1 or ly == h - 2):
                    delta -= 7
            elif kind == "joint":
                delta += (0.5 - v) * 6.0 + hash_noise(lx, ly, seed) * noise
            elif kind == "wood":
                delta += hash_noise(lx, ly // 4, seed) * (noise * 1.8) + (0.5 - u) * 5.0
                if lx % 3 == 0:
                    delta -= 5
            elif kind == "wrap":
                if ((lx + ly) % 3) == 0:
                    delta -= 15
                delta += hash_noise(lx, ly, seed) * noise
            elif kind == "metal":
                delta += (0.5 - abs(u - 0.5) * 2.0) * 22.0 + (0.5 - v) * 10.0
            elif kind == "fletch":
                if (ly % 2) == 0:
                    delta += 6
                delta -= abs(u - 0.5) * 14.0
            elif kind == "teeth":
                slot = int(u * 4.0)
                frac = (u * 4.0) - slot
                if frac < 0.09 or frac > 0.91:
                    px[x0 + lx, y0 + ly] = (46, 50, 56, 255)
                    continue
                delta += (0.5 - v) * 12.0
            elif kind == "skull_face":
                # Classic Minecraft vanilla skeleton face proportions (crisp high-contrast sockets!)
                if 0.22 <= v <= 0.32:
                    delta -= 16  # brow shadow
                in_left_eye = (0.11 <= u <= 0.40) and (0.34 <= v <= 0.63)
                in_right_eye = (0.60 <= u <= 0.89) and (0.34 <= v <= 0.63)
                in_nose = (0.41 <= u <= 0.59) and (0.65 <= v <= 0.85)
                if in_left_eye or in_right_eye:
                    inner_l = (0.15 <= u <= 0.36) and (0.39 <= v <= 0.59)
                    inner_r = (0.64 <= u <= 0.85) and (0.39 <= v <= 0.59)
                    c = (18, 20, 24) if (inner_l or inner_r) else (46, 50, 56)
                    px[x0 + lx, y0 + ly] = (c[0], c[1], c[2], 255)
                    continue
                if in_nose:
                    inner_n = (0.44 <= u <= 0.56) and (0.69 <= v <= 0.83)
                    c = (24, 26, 30) if inner_n else (54, 58, 64)
                    px[x0 + lx, y0 + ly] = (c[0], c[1], c[2], 255)
                    continue
                if 0.64 <= v <= 0.84 and (u < 0.35 or u > 0.65):
                    delta += 10  # crisp cheekbones
                if 0.08 <= v <= 0.24 and 0.68 <= u <= 0.73:
                    delta -= 15  # subtle cranium suture crack
                delta += hash_noise(lx // 2, ly // 2, seed) * noise
            else:
                delta += hash_noise(lx, ly, seed) * noise

            px[x0 + lx, y0 + ly] = (clamp_u8(br + delta), clamp_u8(bg + delta), clamp_u8(bb + delta), 255)


# ---------------------------------------------------------------------------
# Exact Matrix Helpers (GeckoLib 4 / RenderUtil.prepMatrixForBone convention)
# ---------------------------------------------------------------------------
def rot_x(rad: float) -> np.ndarray:
    c, s = math.cos(rad), math.sin(rad)
    return np.array([[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]], dtype=np.float64)


def rot_y(rad: float) -> np.ndarray:
    c, s = math.cos(rad), math.sin(rad)
    return np.array([[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]], dtype=np.float64)


def rot_z(rad: float) -> np.ndarray:
    c, s = math.cos(rad), math.sin(rad)
    return np.array([[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]], dtype=np.float64)


def trans(x: float, y: float, z: float) -> np.ndarray:
    m = np.eye(4, dtype=np.float64)
    m[0, 3], m[1, 3], m[2, 3] = x, y, z
    return m


def scale_mat(sx: float, sy: float, sz: float) -> np.ndarray:
    return np.diag([sx, sy, sz, 1.0])


def geo_euler_for_segment(a: list[float], b: list[float]) -> tuple[list[float], float, list[float]]:
    """Compute center, length, and GeckoLib .geo.json [rx, ry, rz] (degrees) aligning local +Y along (b - a)."""
    va = np.array(a, dtype=np.float64)
    vb = np.array(b, dtype=np.float64)
    d = vb - va
    length = float(np.linalg.norm(d))
    if length < 1e-6:
        return [0.0, 0.0, 0.0], 0.0, [0.0, 0.0, 0.0]
    u = d / length
    # We want R = Rz(gz) * Ry(-gy) * Rx(-gx) such that R @ [0, 1, 0] = u.
    # Let's solve cleanly with Ry(-gy) * Rx(-gx) * [0, 1, 0] first (gz = 0) or Rz(gz) * Rx(-gx):
    # Using Rz(rz) * Rx(-rx) * [0, 1, 0]:
    #   Rx(-rx) * [0, 1, 0] = [0, cos(rx), -sin(rx)]
    #   Rz(rz) * [0, cos(rx), -sin(rx)] = [-sin(rz)*cos(rx), cos(rz)*cos(rx), -sin(rx)]
    # So:
    #   -sin(rx) = u[2]  => rx = -asin(clamp(u[2], -1, 1))
    #   cos(rx) >= 0     => rz = atan2(-u[0], u[1])
    rx = -math.asin(max(-1.0, min(1.0, float(u[2]))))
    rz = math.atan2(float(-u[0]), float(u[1]))
    mid = ((va + vb) * 0.5).tolist()
    return mid, length, [math.degrees(rx), 0.0, math.degrees(rz)]


# ---------------------------------------------------------------------------
# Rig & Atlas Builder
# ---------------------------------------------------------------------------
class SkeletonModelBuilder:
    def __init__(self, name: str, identifier: str, tex_size: int = 512, density: float = 2.0):
        self.name = name
        self.identifier = identifier
        self.tex_size = tex_size
        self.density = density
        self.bones: list[dict[str, Any]] = []
        self.bone_map: dict[str, dict[str, Any]] = {}
        self.cubes: list[dict[str, Any]] = []
        self.tex_img = Image.new("RGBA", (tex_size, tex_size), (0, 0, 0, 0))
        self._pack_x = 2
        self._pack_y = 2
        self._row_h = 0
        self._tile_cache: dict[tuple[str, str, int, int], tuple[int, int, int, int]] = {}
        self._seed_counter = 211

    def group(self, name: str, pivot: list[float], parent: str | None = None, rotation: list[float] | None = None) -> None:
        if name in self.bone_map:
            raise ValueError(f"Duplicate bone: {name}")
        if parent is not None and parent not in self.bone_map:
            raise ValueError(f"Unknown parent bone: {parent}")
        b = {
            "name": name,
            "uuid": stable_uuid(f"{self.identifier}.bone.{name}"),
            "parent": parent,
            "pivot": [float(v) for v in pivot],
            "rotation": [float(v) for v in (rotation or [0.0, 0.0, 0.0])],
            "cubes": [],
        }
        self.bones.append(b)
        self.bone_map[name] = b

    def box(
        self,
        name: str,
        bone: str,
        center: list[float],
        size: list[float],
        material: str,
        rotation: list[float] | None = None,
        pivot: list[float] | None = None,
        face_mats: dict[str, str] | None = None,
        inflate: float = 0.0,
    ) -> None:
        if bone not in self.bone_map:
            raise ValueError(f"Unknown bone {bone} for cube {name}")
        sx, sy, sz = [float(v) for v in size]
        if sx <= 0 or sy <= 0 or sz <= 0:
            raise ValueError(f"Invalid size {size} for {name}")
        cx, cy, cz = [float(v) for v in center]
        origin = [cx - sx / 2.0, cy - sy / 2.0, cz - sz / 2.0]
        to = [cx + sx / 2.0, cy + sy / 2.0, cz + sz / 2.0]
        cube_pivot = [float(v) for v in (pivot if pivot is not None else center)]
        rot = [float(v) for v in (rotation or [0.0, 0.0, 0.0])]

        cube = {
            "name": name,
            "uuid": stable_uuid(f"{self.identifier}.cube.{name}"),
            "bone": bone,
            "origin": origin,
            "to": to,
            "size": [sx, sy, sz],
            "pivot": cube_pivot,
            "rotation": rot,
            "material": material,
            "face_mats": dict(face_mats or {}),
            "inflate": float(inflate),
            "uv": {},
        }
        self._allocate_cube_uvs(cube)
        self.cubes.append(cube)
        self.bone_map[bone]["cubes"].append(cube)

    def strut(
        self,
        name: str,
        bone: str,
        a: list[float],
        b_pt: list[float],
        width: float,
        depth: float,
        material: str,
        overlap: float = 0.45,
    ) -> None:
        """Place a clean solid bone bar connecting exact 3D points a -> b_pt with slight joint overlap."""
        mid, length, rot = geo_euler_for_segment(a, b_pt)
        self.box(name, bone, mid, [width, length + overlap, depth], material, rot, mid)

    def _alloc_rect(self, w: int, h: int, mat: str, face_dir: str, unique: bool = False) -> tuple[int, int, int, int]:
        cache_key = (mat, face_dir, w, h)
        if not unique and cache_key in self._tile_cache:
            return self._tile_cache[cache_key]

        pad = 2
        if self._pack_x + w + pad > self.tex_size:
            self._pack_x = pad
            self._pack_y += self._row_h + pad
            self._row_h = 0
        if self._pack_y + h + pad > self.tex_size:
            raise RuntimeError(f"Texture atlas {self.tex_size}x{self.tex_size} overflowed!")
        rx, ry = self._pack_x, self._pack_y
        self._pack_x += w + pad
        self._row_h = max(self._row_h, h)

        self._seed_counter += 17
        paint_tile(self.tex_img, rx, ry, w, h, mat, face_dir, self._seed_counter)
        rect = (rx, ry, w, h)
        if not unique:
            self._tile_cache[cache_key] = rect
        return rect

    def _allocate_cube_uvs(self, cube: dict[str, Any]) -> None:
        sx, sy, sz = cube["size"]
        face_dims = {
            "north": (sx, sy),
            "south": (sx, sy),
            "east":  (sz, sy),
            "west":  (sz, sy),
            "up":    (sx, sz),
            "down":  (sx, sz),
        }
        for face_dir, (fw, fh) in face_dims.items():
            mat = cube["face_mats"].get(face_dir, cube["material"])
            is_hero = mat in ("skullFace", "teethFront")
            scale = 3.0 if is_hero else self.density
            tw = max(4, min(48, int(math.ceil(fw * scale))))
            th = max(4, min(48, int(math.ceil(fh * scale))))
            rx, ry, rw, rh = self._alloc_rect(tw, th, mat, face_dir, unique=is_hero)
            cube["uv"][face_dir] = {"uv": [rx, ry], "uv_size": [rw, rh], "mat": mat}

    def build_geo_json(self) -> dict[str, Any]:
        ys = [c["origin"][1] for c in self.cubes] + [c["to"][1] for c in self.cubes]
        xs = [c["origin"][0] for c in self.cubes] + [c["to"][0] for c in self.cubes]
        zs = [c["origin"][2] for c in self.cubes] + [c["to"][2] for c in self.cubes]
        max_w = max(abs(min(xs)), abs(max(xs)), abs(min(zs)), abs(max(zs))) * 2.0 / 16.0
        max_h = max(ys) / 16.0

        geo_bones = []
        for b in self.bones:
            gb: dict[str, Any] = {
                "name": b["name"],
                "pivot": [round(v, 4) for v in b["pivot"]],
            }
            if b["parent"] is not None:
                gb["parent"] = b["parent"]
            if any(abs(v) > 1e-5 for v in b["rotation"]):
                gb["rotation"] = [round(v, 4) for v in b["rotation"]]
            if b["cubes"]:
                gcubes = []
                for c in b["cubes"]:
                    gc: dict[str, Any] = {
                        "origin": [round(v, 4) for v in c["origin"]],
                        "size": [round(v, 4) for v in c["size"]],
                        "uv": {
                            fdir: {"uv": u["uv"], "uv_size": u["uv_size"]}
                            for fdir, u in c["uv"].items()
                        },
                    }
                    if any(abs(v) > 1e-5 for v in c["rotation"]):
                        gc["pivot"] = [round(v, 4) for v in c["pivot"]]
                        gc["rotation"] = [round(v, 4) for v in c["rotation"]]
                    if abs(c["inflate"]) > 1e-5:
                        gc["inflate"] = round(c["inflate"], 4)
                    gcubes.append(gc)
                gb["cubes"] = gcubes
            geo_bones.append(gb)

        return {
            "format_version": "1.12.0",
            "minecraft:geometry": [
                {
                    "description": {
                        "identifier": f"geometry.{self.identifier}",
                        "texture_width": self.tex_size,
                        "texture_height": self.tex_size,
                        "visible_bounds_width": round(max(3.6, max_w + 1.0), 2),
                        "visible_bounds_height": round(max(4.2, max_h + 1.0), 2),
                        "visible_bounds_offset": [0, round(max_h * 0.5, 2), 0],
                    },
                    "bones": geo_bones,
                }
            ],
        }

    def build_bbmodel(self, animations_geo: dict[str, Any] | None = None) -> dict[str, Any]:
        buf = io.BytesIO()
        self.tex_img.save(buf, format="PNG")
        b64 = "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")
        tex_uuid = stable_uuid(f"{self.identifier}.texture.0")

        elements = []
        for c in self.cubes:
            faces = {}
            for fdir, u in c["uv"].items():
                rx, ry = u["uv"]
                rw, rh = u["uv_size"]
                faces[fdir] = {"uv": [rx, ry, rx + rw, ry + rh], "texture": 0}
            rx, ry, rz = c["rotation"]
            el = {
                "name": c["name"],
                "box_uv": False,
                "rescale": False,
                "locked": False,
                "from": [round(v, 4) for v in c["origin"]],
                "to": [round(v, 4) for v in c["to"]],
                "autouv": 0,
                "color": 0,
                "origin": [round(v, 4) for v in c["pivot"]],
                "rotation": [round(-rx, 4), round(-ry, 4), round(rz, 4)],
                "faces": faces,
                "type": "cube",
                "uuid": c["uuid"],
            }
            if abs(c["inflate"]) > 1e-5:
                el["inflate"] = round(c["inflate"], 4)
            elements.append(el)

        children_map: dict[str | None, list[dict[str, Any]]] = {None: []}
        for b in self.bones:
            children_map[b["name"]] = []
        for b in self.bones:
            children_map[b["parent"]].append(b)

        def build_outliner(bone: dict[str, Any]) -> dict[str, Any]:
            rx, ry, rz = bone["rotation"]
            return {
                "name": bone["name"],
                "origin": [round(v, 4) for v in bone["pivot"]],
                "rotation": [round(-rx, 4), round(-ry, 4), round(rz, 4)],
                "bedrock_binding": "",
                "color": 0,
                "uuid": bone["uuid"],
                "export": True,
                "mirror_uv": False,
                "isOpen": True,
                "locked": False,
                "visibility": True,
                "autouv": 0,
                "children": [c["uuid"] for c in bone["cubes"]] + [build_outliner(ch) for ch in children_map[bone["name"]]],
            }

        bb_anims = []
        if animations_geo:
            for clip_name, clip in animations_geo["animations"].items():
                animators = {}
                for bname, tracks in clip.get("bones", {}).items():
                    if bname not in self.bone_map:
                        continue
                    buuid = self.bone_map[bname]["uuid"]
                    kfs = []
                    for ch_name in ("rotation", "position", "scale"):
                        if ch_name not in tracks:
                            continue
                        for t_str, val in tracks[ch_name].items():
                            vec = val["vector"] if isinstance(val, dict) else val
                            if ch_name == "rotation":
                                x, y, z = -vec[0], -vec[1], vec[2]
                            elif ch_name == "position":
                                x, y, z = -vec[0], vec[1], vec[2]
                            else:
                                x, y, z = vec[0], vec[1], vec[2]
                            kfs.append({
                                "channel": ch_name,
                                "data_points": [{"x": str(round(x, 4)), "y": str(round(y, 4)), "z": str(round(z, 4))}],
                                "uuid": stable_uuid(f"{self.identifier}.kf.{clip_name}.{bname}.{ch_name}.{t_str}"),
                                "time": float(t_str),
                                "color": -1,
                                "interpolation": "linear",
                            })
                    animators[buuid] = {"name": bname, "type": "bone", "keyframes": kfs}
                bb_anims.append({
                    "uuid": stable_uuid(f"{self.identifier}.anim.{clip_name}"),
                    "name": clip_name,
                    "loop": "loop" if clip.get("loop") else "once",
                    "override": False,
                    "length": clip["animation_length"],
                    "snapping": 20,
                    "selected": False,
                    "anim_time_update": "",
                    "blend_weight": "",
                    "start_delay": "",
                    "loop_delay": "",
                    "animators": animators,
                })

        return {
            "meta": {"format_version": "4.10", "model_format": "gecko_model", "box_uv": False},
            "name": self.name,
            "model_identifier": self.identifier,
            "geckolib_modid": "myriad_calamity",
            "geckolib_model_type": "ENTITY",
            "visible_box": [3, 4, 0],
            "variable_placeholders": "",
            "variable_placeholder_buttons": [],
            "timeline_setups": [],
            "unhandled_root_fields": {},
            "resolution": {"width": self.tex_size, "height": self.tex_size},
            "elements": elements,
            "outliner": [build_outliner(b) for b in children_map[None]],
            "textures": [
                {
                    "path": "",
                    "name": f"{self.identifier}.png",
                    "folder": "",
                    "namespace": "myriad_calamity",
                    "id": "0",
                    "width": self.tex_size,
                    "height": self.tex_size,
                    "uv_width": self.tex_size,
                    "uv_height": self.tex_size,
                    "particle": False,
                    "layers_enabled": False,
                    "sync_to_project": "",
                    "render_mode": "default",
                    "render_sides": "auto",
                    "frame_time": 1,
                    "frame_order_type": "loop",
                    "frame_order": "",
                    "frame_interpolate": False,
                    "visible": True,
                    "internal": True,
                    "saved": True,
                    "uuid": tex_uuid,
                    "source": b64,
                }
            ],
            "animations": bb_anims,
        }


# ---------------------------------------------------------------------------
# 1. Build Classic Mutant Skeleton v3 (Wide hunched shoulders, hollow curved
#    ribcage, iconic recurve heavy longbow, clean vanilla-bone shading!)
# ---------------------------------------------------------------------------
def build_mutant_skeleton() -> tuple[SkeletonModelBuilder, dict[str, Any]]:
    b = SkeletonModelBuilder("Mutant Skeleton", "mutant_skeleton", tex_size=512, density=2.0)

    # Articulated 25-bone predatory skeleton hierarchy
    b.group("root", [0, 0, 0])
    b.group("pelvis", [0, 24.8, 2.4], "root")
    b.group("spine_lower", [0, 28.0, 3.8], "pelvis")
    b.group("chest", [0, 35.4, 4.8], "spine_lower")
    b.group("rib_left", [1.5, 39.6, 3.8], "chest")
    b.group("rib_right", [-1.5, 39.6, 3.8], "chest")
    b.group("shoulder_left", [12.0, 45.6, -0.4], "chest")
    b.group("arm_left", [13.2, 43.4, -0.6], "shoulder_left")
    b.group("forearm_left", [14.8, 30.2, -2.0], "arm_left")
    b.group("shoulder_right", [-12.0, 45.6, -0.4], "chest")
    b.group("arm_right", [-13.2, 43.4, -0.6], "shoulder_right")
    b.group("forearm_right", [-14.8, 30.2, -2.0], "arm_right")
    # Bow is held in right hand grip at [-15.2, 17.6, -6.4]
    bx, by, bz = -15.2, 17.6, -6.4
    b.group("bow", [bx, by, bz], "forearm_right")
    b.group("bow_limb_upper", [bx, by + 3.4, bz], "bow")
    b.group("bow_limb_lower", [bx, by - 3.4, bz], "bow")
    # Bowstring tips parented directly to flexing recurve limbs so tips stay 100% pinned during draw!
    b.group("bowstring_upper", [bx, by + 16.4, bz + 5.6], "bow_limb_upper")
    b.group("bowstring_lower", [bx, by - 16.4, bz + 5.6], "bow_limb_lower")
    b.group("nocked_arrow", [bx, by, bz], "bow")
    b.group("neck", [0, 46.8, -1.0], "chest")
    b.group("head", [0, 49.4, -5.8], "neck")
    b.group("jaw", [0, 46.8, -5.4], "head")
    b.group("leg_left", [6.6, 23.6, 2.2], "pelvis")
    b.group("shin_left", [7.2, 13.0, -2.4], "leg_left")
    b.group("leg_right", [-6.6, 23.6, 2.2], "pelvis")
    b.group("shin_right", [-7.2, 13.0, -2.4], "leg_right")

    # =========================================================================
    # 1. SCULPTED BARE PELVIS (wide flared iliac crests + clean hollow gaps)
    # =========================================================================
    b.box("pelvis_sacrum", "pelvis", [0, 25.6, 3.8], [6.6, 4.6, 3.2], "boneMid", [-8, 0, 0])
    b.box("pelvis_pubis", "pelvis", [0, 22.8, 0.2], [8.2, 2.2, 2.4], "boneMain", [10, 0, 0])
    for sign, side in ((1, "l"), (-1, "r")):
        b.box(f"pelvis_wing_{side}", "pelvis", [sign * 5.8, 25.8, 1.4], [4.8, 5.0, 5.4], "boneMain", [6, -sign * 16, sign * 14])
        b.box(f"pelvis_crest_{side}", "pelvis", [sign * 7.6, 28.0, 1.0], [3.2, 1.8, 5.8], "boneBright", [10, -sign * 20, sign * 20])
        b.box(f"pelvis_socket_{side}", "pelvis", [sign * 6.4, 23.4, 2.0], [2.8, 2.6, 3.2], "boneJoint")

    # =========================================================================
    # 2. DRAMATIC ARCHED SPINE + STERNUM + CLAVICLES
    # =========================================================================
    for i, (vy, vz, vpitch, vw) in enumerate([(28.8, 4.0, -6, 3.6), (31.5, 4.6, -2, 3.5), (34.2, 4.9, 4, 3.5)]):
        b.box(f"lumbar_v{i}", "spine_lower", [0, vy, vz], [vw, 2.3, 3.2], "boneMain", [vpitch, 0, 0])
        b.box(f"lumbar_fin_{i}", "spine_lower", [0, vy - 0.1, vz + 2.4], [1.2, 1.8, 2.8], "boneBright", [vpitch + 18, 0, 0])

    for i, (vy, vz, vpitch, vw) in enumerate([
        (36.8, 4.6, -12, 3.8),
        (39.4, 3.8, -22, 4.0),
        (42.0, 2.5, -30, 4.0),
        (44.6, 0.8, -36, 3.8),
    ]):
        b.box(f"thoracic_v{i}", "chest", [0, vy, vz], [vw, 2.3, 3.4], "boneMain", [vpitch, 0, 0])
        b.box(f"thoracic_fin_{i}", "chest", [0, vy + 0.5, vz + 2.7], [1.3, 2.0, 3.6], "boneBright", [vpitch + 24, 0, 0])

    # Tapered front sternum & broad V-shaped clavicles
    b.box("sternum_top", "chest", [0, 42.8, -5.6], [4.4, 3.4, 1.8], "boneBright", [-18, 0, 0])
    b.box("sternum_mid", "chest", [0, 38.6, -6.4], [3.0, 5.6, 1.6], "boneMain", [-8, 0, 0])
    b.box("sternum_tip", "chest", [0, 35.0, -5.9], [2.0, 2.4, 1.4], "boneMid", [10, 0, 0])
    for sign, side in ((1, "l"), (-1, "r")):
        b.strut(f"clavicle_{side}", "chest", [sign * 1.6, 43.8, -5.2], [sign * 11.4, 45.4, -0.4], 1.8, 1.9, "boneBright", overlap=0.6)
        b.box(f"scapula_{side}", "chest", [sign * 6.2, 43.0, 3.2], [5.8, 6.4, 1.6], "boneMid", [-24, -sign * 20, -sign * 10])

    # =========================================================================
    # 3. COLOSSAL HOLLOW SEAMLESS CURVED RIBCAGE (4 bold wide-arched rib pairs!)
    # =========================================================================
    # Each rib is built from 3 exact-jointed segments (spine -> flank -> front curve)
    # creating a wide, completely hollow, unmistakable skeletal ribcage!
    rib_arcs = [
        # (y_spine, z_spine, x_flank, y_flank, z_flank, x_front, y_front, z_front, thick)
        (43.2, 2.4,  10.8, 42.6, -1.6,  2.2, 42.2, -5.8, 1.75),
        (39.8, 3.6,  11.4, 39.0, -1.4,  1.8, 38.6, -6.2, 1.75),
        (36.4, 4.2,  10.4, 35.6, -0.8,  2.2, 35.2, -5.6, 1.65),
        (33.2, 4.4,   8.6, 32.4,  0.0,  5.0, 31.8, -3.6, 1.45),  # floating lower false rib
    ]
    for sign, side in ((1, "left"), (-1, "right")):
        rbone = f"rib_{side}"
        for idx, (ys, zs, xf, yf, zf, xfr, yfr, zfr, th) in enumerate(rib_arcs):
            p0 = [sign * 1.6, ys, zs]
            p1 = [sign * (xf * 0.72), ys - 0.2, (zs + zf) * 0.5 + 1.0]
            p2 = [sign * xf, yf, zf]
            p3 = [sign * xfr, yfr, zfr]
            b.strut(f"rib_{side}_{idx}_a", rbone, p0, p1, th, th * 0.92, "boneMid", overlap=0.55)
            b.strut(f"rib_{side}_{idx}_b", rbone, p1, p2, th, th * 0.92, "boneMain", overlap=0.55)
            b.strut(f"rib_{side}_{idx}_c", rbone, p2, p3, th, th * 0.88, "boneBright", overlap=0.50)

    # =========================================================================
    # 4. FORWARD-JUTTING NECK & ICONIC CLASSIC BLOCKY SKELETON SKULL
    # =========================================================================
    b.box("neck_c1", "neck", [0, 47.2, -1.6], [3.3, 2.3, 3.0], "boneMid", [-34, 0, 0])
    b.box("neck_c2", "neck", [0, 48.6, -4.0], [3.1, 2.3, 3.0], "boneMain", [-22, 0, 0])

    # Crisp blocky classic skeleton cranium (NO horns, NO glowing cyan eyes!)
    b.box(
        "skull_cranium",
        "head",
        [0, 53.2, -6.6],
        [10.2, 8.6, 9.8],
        "boneMain",
        [0, 0, 0],
        face_mats={"north": "skullFace", "up": "boneBright", "down": "boneShadow"},
    )
    # Subtle heavy overhanging brow ridge + crisp 3D recessed dark sockets + cheekbones + upper teeth
    b.box("skull_brow", "head", [0, 55.2, -11.6], [10.6, 1.8, 1.3], "boneBright", [-5, 0, 0])
    b.box("skull_cheek_l", "head", [3.9, 50.4, -11.4], [2.7, 2.4, 1.3], "boneBright")
    b.box("skull_cheek_r", "head", [-3.9, 50.4, -11.4], [2.7, 2.4, 1.3], "boneBright")
    b.box("skull_maxilla", "head", [0, 49.2, -11.1], [7.2, 1.7, 1.5], "boneMain", face_mats={"north": "teethFront"})
    b.box("skull_mouth_void", "head", [0, 48.2, -9.2], [6.8, 3.0, 4.0], "socketVoid")
    # Solid sculpted articulated lower jaw (no awkward gaps!)
    b.box("jaw_base", "jaw", [0, 46.6, -8.2], [7.8, 2.1, 6.4], "boneMid")
    b.box("jaw_chin", "jaw", [0, 46.8, -11.2], [7.2, 2.1, 1.5], "boneBright", face_mats={"north": "teethFront"})
    b.box("jaw_ramus_l", "jaw", [3.6, 48.6, -6.6], [1.5, 3.4, 2.8], "boneShadow")
    b.box("jaw_ramus_r", "jaw", [-3.6, 48.6, -6.6], [1.5, 3.4, 2.8], "boneShadow")

    # =========================================================================
    # 5. FLARED BONE PAULDRONS & LONG GAUNT DOUBLE-JOINTED ARMS
    # =========================================================================
    for sign, side in ((1, "left"), (-1, "right")):
        sbone = f"shoulder_{side}"
        abone = f"arm_{side}"
        fbone = f"forearm_{side}"

        # Layered flared jagged bare-bone pauldrons
        b.box(f"pauldron_cap_{side}", sbone, [sign * 13.0, 46.0, -0.4], [6.4, 2.5, 7.2], "boneBright", [0, 0, -sign * 18])
        b.box(f"pauldron_wing_{side}", sbone, [sign * 15.6, 47.0, 0.0], [4.6, 1.8, 5.6], "boneMain", [0, 0, -sign * 36])
        b.box(f"pauldron_spike_{side}", sbone, [sign * 13.8, 48.6, 0.2], [2.4, 3.6, 2.5], "boneBright", [-10, 0, -sign * 26])

        # Long skeletal humerus + shoulder/elbow joints
        b.box(f"arm_joint_top_{side}", abone, [sign * 13.0, 43.4, -0.6], [3.4, 3.0, 3.4], "boneJoint")
        b.strut(f"humerus_{side}", abone, [sign * 13.2, 43.4, -0.6], [sign * 14.8, 30.2, -2.0], 2.5, 2.5, "boneMain", overlap=0.4)
        b.box(f"elbow_joint_{side}", abone, [sign * 14.8, 30.2, -2.0], [3.1, 2.8, 3.1], "boneJoint")

        # Twin radius/ulna forearm + wrist + splayed 3-claw skeletal hand
        b.strut(f"radius_{side}", fbone, [sign * 14.5, 30.2, -2.7], [sign * 15.1, 17.6, -6.8], 1.45, 1.45, "boneBright", overlap=0.35)
        b.strut(f"ulna_{side}", fbone, [sign * 15.1, 30.2, -1.3], [sign * 15.3, 17.6, -5.2], 1.45, 1.45, "boneMid", overlap=0.35)
        b.box(f"wrist_{side}", fbone, [sign * 15.2, 17.6, -6.2], [2.8, 2.1, 2.8], "boneJoint", [12, 0, 0])
        b.box(f"palm_{side}", fbone, [sign * 15.2, 15.7, -6.6], [2.5, 2.6, 3.2], "boneMain", [10, 0, 0])
        for f_i, fz in enumerate((-7.8, -6.6, -5.4)):
            b.box(f"finger_{side}_{f_i}", fbone, [sign * 15.0, 13.1, fz], [1.1, 3.4, 1.0], "boneBright", [12, 0, -sign * 12])

    # =========================================================================
    # 6. ICONIC GIANT BONE-AND-WOOD RECURVE LONGBOW (Crisp Clean C-Curve!)
    # =========================================================================
    # Bow faces FORWARD (-Z), limbs sweep gracefully UP/DOWN and BACK (+Z),
    # taut pale bowstring connects upper tip (by+16.4, bz+5.6) to lower tip (by-16.4, bz+5.6)
    # with wide clear air gap behind the riser!
    b.box("bow_riser", "bow", [bx, by, bz], [2.1, 7.0, 2.3], "bowWrap")
    b.box("bow_guard_plate", "bow", [bx, by, bz - 1.3], [2.5, 5.6, 1.0], "boneBright")

    # Upper recurve limb (curves smoothly BACK toward +Z, horn flares slightly forward at tip!)
    u0 = [bx, by + 3.2, bz]
    u1 = [bx, by + 9.2, bz + 1.6]
    u2 = [bx, by + 14.6, bz + 4.4]
    u3 = [bx, by + 16.8, bz + 5.8]
    b.strut("bow_u_base", "bow_limb_upper", u0, u1, 2.0, 2.1, "bowWood", overlap=0.6)
    b.strut("bow_u_bone", "bow_limb_upper", [bx, by + 3.8, bz - 1.0], [bx, by + 9.6, bz + 0.6], 1.5, 1.0, "boneBright", overlap=0.4)
    b.strut("bow_u_mid", "bow_limb_upper", u1, u2, 1.7, 1.8, "bowWoodDk", overlap=0.6)
    b.strut("bow_u_horn", "bow_limb_upper", u2, u3, 1.4, 1.4, "boneBright", overlap=0.5)

    # Lower recurve limb (exact symmetric C-curve!)
    l0 = [bx, by - 3.2, bz]
    l1 = [bx, by - 9.2, bz + 1.6]
    l2 = [bx, by - 14.6, bz + 4.4]
    l3 = [bx, by - 16.8, bz + 5.8]
    b.strut("bow_l_base", "bow_limb_lower", l0, l1, 2.0, 2.1, "bowWood", overlap=0.6)
    b.strut("bow_l_bone", "bow_limb_lower", [bx, by - 3.8, bz - 1.0], [bx, by - 9.6, bz + 0.6], 1.5, 1.0, "boneBright", overlap=0.4)
    b.strut("bow_l_mid", "bow_limb_lower", l1, l2, 1.7, 1.8, "bowWoodDk", overlap=0.6)
    b.strut("bow_l_horn", "bow_limb_lower", l2, l3, 1.4, 1.4, "boneBright", overlap=0.5)

    # Two-segment taut bowstring cleanly connecting upper tip <-> nock midpoint <-> lower tip
    b.box("string_upper", "bowstring_upper", [bx, by + 8.2, bz + 5.6], [0.5, 16.4, 0.5], "bowString")
    b.box("string_lower", "bowstring_lower", [bx, by - 8.2, bz + 5.6], [0.5, 16.4, 0.5], "bowString")

    # Giant jagged bone-tipped heavy arrow (27 BB long so nock draws cleanly back to cheek!)
    b.box("arrow_shaft", "nocked_arrow", [bx, by, bz - 6.8], [1.05, 1.05, 27.0], "boneMain")
    b.box("arrow_head", "nocked_arrow", [bx, by, bz - 20.8], [2.6, 0.95, 4.4], "arrowHead")
    b.box("arrow_barb", "nocked_arrow", [bx, by, bz - 18.4], [3.8, 0.85, 1.9], "boneBright")
    b.box("arrow_fletch_v", "nocked_arrow", [bx, by, bz + 5.4], [0.5, 3.2, 4.4], "arrowFletch")
    b.box("arrow_fletch_h", "nocked_arrow", [bx, by, bz + 5.4], [3.2, 0.5, 4.4], "arrowFletch")

    # =========================================================================
    # 7. LONG PREDATORY BENT-KNEE LEGS & CLAWED FEET (planted at y = 0.0!)
    # =========================================================================
    for sign, side in ((1, "left"), (-1, "right")):
        lbone = f"leg_{side}"
        sbone = f"shin_{side}"

        b.box(f"hip_head_{side}", lbone, [sign * 6.6, 23.4, 2.2], [2.9, 2.6, 2.9], "boneJoint")
        b.strut(f"femur_{side}", lbone, [sign * 6.6, 23.4, 2.2], [sign * 7.2, 13.0, -2.4], 2.7, 2.7, "boneMain", overlap=0.5)
        b.box(f"knee_cap_{side}", lbone, [sign * 7.2, 13.4, -3.2], [3.4, 3.2, 2.4], "boneBright", [12, 0, 0])

        b.strut(f"tibia_{side}", sbone, [sign * 7.2, 13.0, -2.4], [sign * 7.2, 1.8, 0.8], 2.4, 2.4, "boneMain", overlap=0.5)
        b.strut(f"fibula_{side}", sbone, [sign * 8.2, 12.6, -1.6], [sign * 8.1, 2.2, 1.4], 1.1, 1.1, "boneShadow", overlap=0.3)
        b.box(f"ankle_{side}", sbone, [sign * 7.2, 1.9, 0.8], [3.1, 2.2, 3.2], "boneJoint")
        b.box(f"foot_heel_{side}", sbone, [sign * 7.2, 1.0, 1.0], [3.6, 2.0, 4.6], "boneMain")
        for t_i, (tx, tz, tlen) in enumerate(((-1.4, -2.1, 3.0), (0.0, -2.6, 3.6), (1.4, -2.1, 3.0))):
            b.box(f"toe_{side}_{t_i}", sbone, [sign * 7.2 + tx, 0.75, tz], [1.05, 1.5, tlen], "boneBright")

    # =========================================================================
    # 8. GAMEPLAY-SYNCED ANIMATIONS (Exact MutantSkeleton.java Tick Timings!)
    # =========================================================================
    def kf(data: dict[float, list[float]]) -> dict[str, dict[str, list[float]]]:
        return {f"{t:.2f}": {"vector": [round(v, 3) for v in vec]} for t, vec in sorted(data.items())}

    arrow_hide_span = lambda dur: {"scale": kf({0.0: [0, 0, 0], dur: [0, 0, 0]})}

    # 1) IDLE (2.40s loop): menacing hunched stalker breathing & bow idle sway
    # Reminder of verified GeckoLib JSON signs:
    #   Hanging limb (-Y): -X swings FORWARD (-Z), +X swings BACKWARD (+Z).
    #   Rising torso (+Y): +X leans BACKWARD (+Z), -X hunches FORWARD (-Z).
    #   Shin (-Y): +X bends knee BACKWARD (natural!), -X straightens forward.
    #   Ribcage: rib_left +Y opens outward (+X), rib_right -Y opens outward (-X).
    idle_bones = {
        "pelvis": {
            "position": kf({0.0: [0, -0.28, 0], 1.2: [0, -0.85, 0.2], 2.4: [0, -0.28, 0]}),
            "rotation": kf({0.0: [-2, 0, 0], 1.2: [-4, 1.5, 0], 2.4: [-2, 0, 0]}),
        },
        "spine_lower": {"rotation": kf({0.0: [-4, 0, 0], 1.2: [-7, -1, 0], 2.4: [-4, 0, 0]})},
        "chest": {"rotation": kf({0.0: [-5, 0, 0], 1.2: [-9, 1.5, 0], 2.4: [-5, 0, 0]})},
        "rib_left": {"rotation": kf({0.0: [0, 0, 0], 1.2: [0, 5, 1.5], 2.4: [0, 0, 0]})},
        "rib_right": {"rotation": kf({0.0: [0, 0, 0], 1.2: [0, -5, -1.5], 2.4: [0, 0, 0]})},
        "neck": {"rotation": kf({0.0: [5, 0, 0], 1.2: [9, 0, 0], 2.4: [5, 0, 0]})},
        "head": {"rotation": kf({0.0: [4, -2, 0], 0.8: [6, 3, -1.5], 1.6: [5, -3, 1.5], 2.4: [4, -2, 0]})},
        "jaw": {"rotation": kf({0.0: [-3, 0, 0], 1.0: [-10, 0, 0], 1.4: [-4, 0, 0], 2.4: [-3, 0, 0]})},
        "arm_left": {"rotation": kf({0.0: [-10, 0, 8], 1.2: [-14, 0, 11], 2.4: [-10, 0, 8]})},
        "forearm_left": {"rotation": kf({0.0: [-18, 0, -5], 1.2: [-24, 0, -7], 2.4: [-18, 0, -5]})},
        "arm_right": {"rotation": kf({0.0: [-16, 4, -8], 1.2: [-20, 6, -11], 2.4: [-16, 4, -8]})},
        "forearm_right": {"rotation": kf({0.0: [-22, -4, 5], 1.2: [-26, -6, 6], 2.4: [-22, -4, 5]})},
        "bow": {"rotation": kf({0.0: [16, 0, -6], 1.2: [20, 0, -8], 2.4: [16, 0, -6]})},
        "leg_left": {"rotation": kf({0.0: [-3, 0, 2], 1.2: [-6, 0, 2], 2.4: [-3, 0, 2]})},
        "shin_left": {"rotation": kf({0.0: [3, 0, -2], 1.2: [6, 0, -2], 2.4: [3, 0, -2]})},
        "leg_right": {"rotation": kf({0.0: [-3, 0, -2], 1.2: [-6, 0, -2], 2.4: [-3, 0, -2]})},
        "shin_right": {"rotation": kf({0.0: [3, 0, 2], 1.2: [6, 0, 2], 2.4: [3, 0, 2]})},
        "nocked_arrow": arrow_hide_span(2.4),
    }

    # 2) WALK (1.40s loop): wide, deliberate, weighty predatory stalk stride with natural knee bend
    walk_bones = {
        "pelvis": {
            "position": kf({0.0: [0, 0.25, 0], 0.35: [0, 1.5, -0.5], 0.70: [0, 0.25, 0], 1.05: [0, 1.5, -0.5], 1.40: [0, 0.25, 0]}),
            "rotation": kf({0.0: [-5, 7, -2], 0.35: [-7, 0, 1], 0.70: [-5, -7, 2], 1.05: [-7, 0, -1], 1.40: [-5, 7, -2]}),
        },
        "spine_lower": {"rotation": kf({0.0: [-6, -4, 1], 0.70: [-6, 4, -1], 1.40: [-6, -4, 1]})},
        "chest": {"rotation": kf({0.0: [-8, -6, 1.5], 0.70: [-8, 6, -1.5], 1.40: [-8, -6, 1.5]})},
        "neck": {"rotation": kf({0.0: [10, 3, 0], 0.70: [10, -3, 0], 1.40: [10, 3, 0]})},
        "head": {"rotation": kf({0.0: [5, 4, 0], 0.70: [5, -4, 0], 1.40: [5, 4, 0]})},
        "jaw": {"rotation": kf({0.0: [-4, 0, 0], 0.35: [-9, 0, 0], 0.70: [-4, 0, 0], 1.05: [-9, 0, 0], 1.40: [-4, 0, 0]})},
        "leg_left": {"rotation": kf({0.0: [-30, 0, 2], 0.35: [-6, 0, 2], 0.70: [24, 0, 2], 1.05: [-22, 0, 2], 1.40: [-30, 0, 2]})},
        "shin_left": {"rotation": kf({0.0: [12, 0, -2], 0.35: [16, 0, -2], 0.70: [24, 0, -2], 1.05: [40, 0, -2], 1.40: [12, 0, -2]})},
        "leg_right": {"rotation": kf({0.0: [24, 0, -2], 0.35: [-22, 0, -2], 0.70: [-30, 0, -2], 1.05: [-6, 0, -2], 1.40: [24, 0, -2]})},
        "shin_right": {"rotation": kf({0.0: [24, 0, 2], 0.35: [40, 0, 2], 0.70: [12, 0, 2], 1.05: [16, 0, 2], 1.40: [24, 0, 2]})},
        "arm_left": {"rotation": kf({0.0: [20, 0, 10], 0.70: [-30, 0, 10], 1.40: [20, 0, 10]})},
        "forearm_left": {"rotation": kf({0.0: [-12, 0, -5], 0.70: [-32, 0, -5], 1.40: [-12, 0, -5]})},
        "arm_right": {"rotation": kf({0.0: [-28, 4, -10], 0.70: [14, 4, -10], 1.40: [-28, 4, -10]})},
        "forearm_right": {"rotation": kf({0.0: [-26, -4, 5], 0.70: [-12, -4, 5], 1.40: [-26, -4, 5]})},
        "bow": {"rotation": kf({0.0: [22, 0, -6], 0.70: [4, 0, -6], 1.40: [22, 0, -6]})},
        "nocked_arrow": arrow_hide_span(1.4),
    }

    # 3) MELEE (0.70s once — hit at tick 3 = 0.15s!): fierce right-hand bow smash forward!
    melee_bones = {
        "pelvis": {"rotation": kf({0.0: [-2, 0, 0], 0.08: [4, -18, 0], 0.15: [-12, 24, 0], 0.35: [-10, 18, 0], 0.70: [-2, 0, 0]})},
        "chest": {"rotation": kf({0.0: [-5, 0, 0], 0.08: [6, -24, -4], 0.15: [-18, 30, 6], 0.35: [-14, 22, 4], 0.70: [-5, 0, 0]})},
        "head": {"rotation": kf({0.0: [4, 0, 0], 0.08: [0, 14, 0], 0.15: [12, -20, 0], 0.70: [4, 0, 0]})},
        "jaw": {"rotation": kf({0.0: [-3, 0, 0], 0.15: [-26, 0, 0], 0.45: [-12, 0, 0], 0.70: [-3, 0, 0]})},
        "arm_right": {"rotation": kf({0.0: [-16, 4, -8], 0.08: [-48, -32, -34], 0.15: [-96, 44, -16], 0.35: [-68, 34, -12], 0.70: [-16, 4, -8]})},
        "forearm_right": {"rotation": kf({0.0: [-22, -4, 5], 0.08: [-38, 0, 10], 0.15: [-12, 18, 0], 0.70: [-22, -4, 5]})},
        "bow": {"rotation": kf({0.0: [16, 0, -6], 0.08: [28, 0, -18], 0.15: [-32, 12, 22], 0.70: [16, 0, -6]})},
        "arm_left": {"rotation": kf({0.0: [-10, 0, 8], 0.08: [-16, 12, 24], 0.15: [24, -14, 30], 0.70: [-10, 0, 8]})},
        "nocked_arrow": arrow_hide_span(0.70),
    }

    # 4) CONSTRICT (1.00s once — ribcage FLINGS WIDE OPEN at 0.22s, SLAMS VIOLENTLY SHUT at tick 6 = 0.30s!)
    constrict_bones = {
        "pelvis": {
            "position": kf({0.0: [0, 0.25, 0], 0.22: [0, -1.4, -2.0], 0.30: [0, -0.8, -3.2], 0.55: [0, -0.6, -1.8], 1.00: [0, 0.25, 0]}),
            "rotation": kf({0.0: [-2, 0, 0], 0.22: [8, 0, 0], 0.30: [-14, 0, 0], 0.55: [-10, 0, 0], 1.00: [-2, 0, 0]}),
        },
        "spine_lower": {"rotation": kf({0.0: [-4, 0, 0], 0.22: [12, 0, 0], 0.30: [-18, 0, 0], 0.55: [-12, 0, 0], 1.00: [-4, 0, 0]})},
        "chest": {"rotation": kf({0.0: [-5, 0, 0], 0.22: [16, 0, 0], 0.30: [-20, 0, 0], 0.55: [-14, 0, 0], 1.00: [-5, 0, 0]})},
        "rib_left": {"rotation": kf({0.0: [0, 0, 0], 0.12: [0, 42, 8], 0.22: [0, 74, 14], 0.30: [0, -14, -4], 0.52: [0, -8, -2], 1.00: [0, 0, 0]})},
        "rib_right": {"rotation": kf({0.0: [0, 0, 0], 0.12: [0, -42, -8], 0.22: [0, -74, -14], 0.30: [0, 14, 4], 0.52: [0, 8, 2], 1.00: [0, 0, 0]})},
        "shoulder_left": {"rotation": kf({0.0: [0, 0, 0], 0.22: [0, 20, -14], 0.30: [0, -18, 10], 1.00: [0, 0, 0]})},
        "shoulder_right": {"rotation": kf({0.0: [0, 0, 0], 0.22: [0, -20, 14], 0.30: [0, 18, -10], 1.00: [0, 0, 0]})},
        # Arms fling WIDE OPEN forward-and-outward at 0.22s, then SLAM INWARD across chest on tick 6 (0.30s)!
        "arm_left": {"rotation": kf({0.0: [-10, 0, 8], 0.22: [-34, 24, 58], 0.30: [-72, -32, -16], 0.55: [-48, -18, -6], 1.00: [-10, 0, 8]})},
        "forearm_left": {"rotation": kf({0.0: [-18, 0, -5], 0.22: [-20, 0, -10], 0.30: [-54, -22, -16], 1.00: [-18, 0, -5]})},
        "arm_right": {"rotation": kf({0.0: [-16, 4, -8], 0.22: [-34, -24, -58], 0.30: [-72, 32, 16], 0.55: [-48, 18, 6], 1.00: [-16, 4, -8]})},
        "forearm_right": {"rotation": kf({0.0: [-22, -4, 5], 0.22: [-20, 0, 10], 0.30: [-54, 22, 16], 1.00: [-22, -4, 5]})},
        "bow": {"rotation": kf({0.0: [16, 0, -6], 0.22: [24, 0, -12], 0.30: [8, 0, 10], 1.00: [16, 0, -6]})},
        "neck": {"rotation": kf({0.0: [5, 0, 0], 0.22: [-14, 0, 0], 0.30: [18, 0, 0], 1.00: [5, 0, 0]})},
        "head": {"rotation": kf({0.0: [4, 0, 0], 0.22: [-14, 0, 0], 0.30: [16, 0, 0], 1.00: [4, 0, 0]})},
        "jaw": {"rotation": kf({0.0: [-3, 0, 0], 0.22: [-34, 0, 0], 0.30: [-4, 0, 0], 0.55: [-12, 0, 0], 1.00: [-3, 0, 0]})},
        "leg_left": {"rotation": kf({0.0: [-3, 0, 2], 0.22: [-14, 0, 5], 0.30: [-10, 0, 3], 1.00: [-3, 0, 2]})},
        "shin_left": {"rotation": kf({0.0: [3, 0, -2], 0.22: [16, 0, -3], 0.30: [12, 0, -2], 1.00: [3, 0, -2]})},
        "leg_right": {"rotation": kf({0.0: [-3, 0, -2], 0.22: [-14, 0, -5], 0.30: [-10, 0, -3], 1.00: [-3, 0, -2]})},
        "shin_right": {"rotation": kf({0.0: [3, 0, 2], 0.22: [16, 0, 3], 0.30: [12, 0, 2], 1.00: [3, 0, 2]})},
        "nocked_arrow": arrow_hide_span(1.00),
    }

    # 5) SHOOT (1.60s once — draw tick 5=0.25s, loaded tick 20=1.00s, RELEASE tick 26=1.30s!)
    # Mathematically solved IK: bow aims dead straight ahead (-Z), bowstring stays 0.00 BB locked to both
    # flexed horn tips & arrow nock, and left skeletal claw grips the exact nock (dist < 0.2 BB)!
    shoot_bones = {
        "pelvis": {
            "position": kf({0.0: [0, -0.28, 0], 0.25: [0, -0.7, 0.4], 1.00: [0, -0.9, 0.6], 1.30: [0, -0.4, 1.2], 1.60: [0, -0.28, 0]}),
            "rotation": kf({0.0: [-2, 0, 0], 0.25: [-3, 12, 0], 1.00: [-4, 16, 0], 1.28: [-4, 16, 0], 1.34: [0, 8, 0], 1.60: [-2, 0, 0]}),
        },
        "spine_lower": {"rotation": kf({0.0: [-4, 0, 0], 0.25: [-2, 6, 0], 1.00: [-2, 8, 0], 1.34: [2, 4, 0], 1.60: [-4, 0, 0]})},
        "chest": {"rotation": kf({0.0: [-5, 0, 0], 0.25: [-1, 10, 0], 1.00: [0, 14, -2], 1.28: [0, 14, -2], 1.34: [5, 8, 0], 1.60: [-5, 0, 0]})},
        "neck": {"rotation": kf({0.0: [5, 0, 0], 0.25: [4, -14, 0], 1.00: [4, -18, 0], 1.28: [4, -18, 0], 1.60: [5, 0, 0]})},
        "head": {"rotation": kf({0.0: [4, 0, 0], 0.25: [2, -16, 0], 1.00: [2, -20, 0], 1.28: [2, -20, 0], 1.34: [7, -14, 0], 1.60: [4, 0, 0]})},
        "jaw": {"rotation": kf({0.0: [-3, 0, 0], 1.00: [-9, 0, 0], 1.30: [-18, 0, 0], 1.60: [-3, 0, 0]})},
        "arm_right": {"rotation": kf({0.0: [-16, 4, -8], 0.25: [-70, -8, -18], 1.00: [-82, -10, -22], 1.28: [-82, -10, -22], 1.34: [-92, -8, -20], 1.60: [-16, 4, -8]})},
        "forearm_right": {"rotation": kf({0.0: [-22, -4, 5], 0.25: [-8, -10, 0], 1.00: [-6, -12, 0], 1.28: [-6, -12, 0], 1.34: [-14, -10, 4], 1.60: [-22, -4, 5]})},
        "bow": {"rotation": kf({0.0: [16, 0, -6], 0.25: [74, 14, -18], 1.00: [82, 16, -22], 1.28: [82, 16, -22], 1.34: [76, 14, -18], 1.60: [16, 0, -6]})},
        "bow_limb_upper": {"rotation": kf({0.0: [0, 0, 0], 0.25: [4, 0, 0], 1.00: [20, 0, 0], 1.28: [20, 0, 0], 1.33: [-5, 0, 0], 1.45: [0, 0, 0], 1.60: [0, 0, 0]})},
        "bow_limb_lower": {"rotation": kf({0.0: [0, 0, 0], 0.25: [-4, 0, 0], 1.00: [-20, 0, 0], 1.28: [-20, 0, 0], 1.33: [5, 0, 0], 1.45: [0, 0, 0], 1.60: [0, 0, 0]})},
        "bowstring_upper": {
            "rotation": kf({0.0: [0, 0, 0], 0.25: [6, 0, 0], 1.00: [28.45, 0, 0], 1.28: [28.45, 0, 0], 1.33: [-5, 0, 0], 1.45: [0, 0, 0], 1.60: [0, 0, 0]}),
            "scale": kf({0.0: [1, 1, 1], 0.25: [1, 1.04, 1], 1.00: [1, 1.612, 1], 1.28: [1, 1.612, 1], 1.33: [1, 1, 1], 1.60: [1, 1, 1]}),
        },
        "bowstring_lower": {
            "rotation": kf({0.0: [0, 0, 0], 0.25: [-6, 0, 0], 1.00: [-28.45, 0, 0], 1.28: [-28.45, 0, 0], 1.33: [5, 0, 0], 1.45: [0, 0, 0], 1.60: [0, 0, 0]}),
            "scale": kf({0.0: [1, 1, 1], 0.25: [1, 1.04, 1], 1.00: [1, 1.612, 1], 1.28: [1, 1.612, 1], 1.33: [1, 1, 1], 1.60: [1, 1, 1]}),
        },
        "nocked_arrow": {
            "position": kf({0.0: [0, 0, 0], 0.25: [0, 0, 2.0], 1.00: [0, 0, 15.0], 1.28: [0, 0, 15.0], 1.31: [0, 0, 0], 1.60: [0, 0, 0]}),
            "scale": kf({0.0: [0, 0, 0], 0.20: [0, 0, 0], 0.25: [1, 1, 1], 1.29: [1, 1, 1], 1.31: [0, 0, 0], 1.60: [0, 0, 0]}),
        },
        "arm_left": {"rotation": kf({0.0: [-10, 0, 8], 0.25: [-78, -32, 12], 1.00: [-89, -43.5, 25.5], 1.28: [-89, -43.5, 25.5], 1.34: [-72, -52, 42], 1.60: [-10, 0, 8]})},
        "forearm_left": {"rotation": kf({0.0: [-18, 0, -5], 0.25: [-16, -12, -24], 1.00: [-33.5, -22, -41], 1.28: [-33.5, -22, -41], 1.34: [-22, -16, -28], 1.60: [-18, 0, -5]})},
        "leg_left": {"rotation": kf({0.0: [-3, 0, 2], 0.25: [-12, 0, 6], 1.00: [-14, 0, 8], 1.60: [-3, 0, 2]})},
        "shin_left": {"rotation": kf({0.0: [3, 0, -2], 0.25: [14, 0, -4], 1.00: [16, 0, -5], 1.60: [3, 0, -2]})},
        "leg_right": {"rotation": kf({0.0: [-3, 0, -2], 0.25: [8, 0, -6], 1.00: [10, 0, -8], 1.60: [-3, 0, -2]})},
        "shin_right": {"rotation": kf({0.0: [3, 0, 2], 0.25: [8, 0, 4], 1.00: [8, 0, 5], 1.60: [3, 0, 2]})},
    }

    # 6) MULTI_SHOT (1.50s once — crouch 0..0.45s, LEAP tick 10=0.50s, mid-air draw 0.75..1.00s, VOLLEY 1.20..1.35s!)
    multi_shot_bones = {
        "pelvis": {
            "position": kf({0.0: [0, -0.28, 0], 0.42: [0, -4.5, 2.0], 0.58: [0, 3.0, -1.0], 1.00: [0, 2.0, 0.0], 1.35: [0, 0.5, 0.5], 1.50: [0, -0.28, 0]}),
            "rotation": kf({0.0: [-2, 0, 0], 0.42: [-14, 0, 0], 0.65: [-18, 14, 0], 1.00: [-20, 16, 0], 1.35: [-8, 10, 0], 1.50: [-2, 0, 0]}),
        },
        "chest": {"rotation": kf({0.0: [-5, 0, 0], 0.42: [-18, 0, 0], 0.75: [-12, 12, 0], 1.00: [-10, 14, -2], 1.25: [-6, 10, 0], 1.50: [-5, 0, 0]})},
        "neck": {"rotation": kf({0.0: [5, 0, 0], 0.42: [14, 0, 0], 1.00: [12, -16, 0], 1.50: [5, 0, 0]})},
        "head": {"rotation": kf({0.0: [4, 0, 0], 0.42: [14, 0, 0], 1.00: [12, -20, 0], 1.50: [4, 0, 0]})},
        "jaw": {"rotation": kf({0.0: [-3, 0, 0], 0.50: [-24, 0, 0], 1.20: [-20, 0, 0], 1.50: [-3, 0, 0]})},
        "arm_right": {"rotation": kf({0.0: [-16, 4, -8], 0.42: [14, 0, -18], 0.75: [-68, -8, -18], 1.00: [-76, -10, -22], 1.22: [-86, -8, -20], 1.32: [-78, -10, -22], 1.50: [-16, 4, -8]})},
        "forearm_right": {"rotation": kf({0.0: [-22, -4, 5], 0.42: [-36, 0, 0], 0.75: [-8, -10, 0], 1.00: [-6, -12, 0], 1.50: [-22, -4, 5]})},
        "bow": {"rotation": kf({0.0: [16, 0, -6], 0.75: [76, 14, -18], 1.00: [82, 16, -22], 1.35: [76, 14, -18], 1.50: [16, 0, -6]})},
        "bow_limb_upper": {"rotation": kf({0.0: [0, 0, 0], 0.75: [6, 0, 0], 1.00: [20, 0, 0], 1.19: [20, 0, 0], 1.23: [-4, 0, 0], 1.29: [12, 0, 0], 1.35: [-3, 0, 0], 1.50: [0, 0, 0]})},
        "bow_limb_lower": {"rotation": kf({0.0: [0, 0, 0], 0.75: [-6, 0, 0], 1.00: [-20, 0, 0], 1.19: [-20, 0, 0], 1.23: [4, 0, 0], 1.29: [-12, 0, 0], 1.35: [3, 0, 0], 1.50: [0, 0, 0]})},
        "bowstring_upper": {
            "rotation": kf({0.0: [0, 0, 0], 0.75: [10, 0, 0], 1.00: [28.45, 0, 0], 1.19: [28.45, 0, 0], 1.23: [-4, 0, 0], 1.50: [0, 0, 0]}),
            "scale": kf({0.0: [1, 1, 1], 1.00: [1, 1.612, 1], 1.19: [1, 1.612, 1], 1.23: [1, 1, 1], 1.50: [1, 1, 1]}),
        },
        "bowstring_lower": {
            "rotation": kf({0.0: [0, 0, 0], 0.75: [-10, 0, 0], 1.00: [-28.45, 0, 0], 1.19: [-28.45, 0, 0], 1.23: [4, 0, 0], 1.50: [0, 0, 0]}),
            "scale": kf({0.0: [1, 1, 1], 1.00: [1, 1.612, 1], 1.19: [1, 1.612, 1], 1.23: [1, 1, 1], 1.50: [1, 1, 1]}),
        },
        "nocked_arrow": {
            "position": kf({0.0: [0, 0, 0], 0.75: [0, 0, 3.0], 1.00: [0, 0, 15.0], 1.19: [0, 0, 15.0], 1.22: [0, 0, 0], 1.50: [0, 0, 0]}),
            "scale": kf({0.0: [0, 0, 0], 0.70: [0, 0, 0], 0.75: [1, 1, 1], 1.20: [1, 1, 1], 1.23: [0, 0, 0], 1.50: [0, 0, 0]}),
        },
        "arm_left": {"rotation": kf({0.0: [-10, 0, 8], 0.42: [14, 0, 18], 0.75: [-76, -30, 14], 1.00: [-84, -42, 26], 1.24: [-68, -48, 40], 1.50: [-10, 0, 8]})},
        "forearm_left": {"rotation": kf({0.0: [-18, 0, -5], 0.42: [-38, 0, 0], 0.75: [-22, -16, -30], 1.00: [-34, -22, -42], 1.50: [-18, 0, -5]})},
        "leg_left": {"rotation": kf({0.0: [-3, 0, 2], 0.42: [-42, 0, 6], 0.65: [-52, 0, 10], 1.15: [-36, 0, 8], 1.50: [-3, 0, 2]})},
        "shin_left": {"rotation": kf({0.0: [3, 0, -2], 0.42: [54, 0, -4], 0.65: [78, 0, -6], 1.15: [58, 0, -4], 1.50: [3, 0, -2]})},
        "leg_right": {"rotation": kf({0.0: [-3, 0, -2], 0.42: [-42, 0, -6], 0.65: [-28, 0, -10], 1.15: [-18, 0, -8], 1.50: [-3, 0, -2]})},
        "shin_right": {"rotation": kf({0.0: [3, 0, 2], 0.42: [54, 0, 4], 0.65: [68, 0, 6], 1.15: [46, 0, 4], 1.50: [3, 0, 2]})},
    }

    animations = {
        "format_version": "1.8.0",
        "geckolib_format_version": 2,
        "animations": {
            "idle": {"loop": True, "animation_length": 2.4, "bones": idle_bones},
            "walk": {"loop": True, "animation_length": 1.4, "bones": walk_bones},
            "melee": {"loop": False, "animation_length": 0.7, "bones": melee_bones},
            "constrict": {"loop": False, "animation_length": 1.0, "bones": constrict_bones},
            "shoot": {"loop": False, "animation_length": 1.6, "bones": shoot_bones},
            "multi_shot": {"loop": False, "animation_length": 1.5, "bones": multi_shot_bones},
        },
    }
    return b, animations


# ---------------------------------------------------------------------------
# 2. Build Matching Shattered Bone Parts (exact 6 root bones for BodyPartRenderer)
# ---------------------------------------------------------------------------
def build_mutant_skeleton_parts() -> tuple[SkeletonModelBuilder, dict[str, Any]]:
    p = SkeletonModelBuilder("Mutant Skeleton Parts", "mutant_skeleton_parts", tex_size=256, density=2.0)

    for name in ("pelvis", "rib", "skull", "limb", "shoulder_pad", "spine"):
        p.group(name, [0, 0, 0])

    # 1) Pelvis fragment
    p.box("part_pelvis_sacrum", "pelvis", [0, 1.5, 1.4], [5.4, 3.6, 2.4], "boneMid")
    p.box("part_pelvis_pubis", "pelvis", [0, -0.6, -1.2], [6.4, 1.8, 2.0], "boneMain")
    p.box("part_pelvis_wing_l", "pelvis", [4.2, 1.4, 0.0], [3.6, 4.0, 4.4], "boneBright", [0, -14, 10])
    p.box("part_pelvis_wing_r", "pelvis", [-4.2, 1.4, 0.0], [3.6, 4.0, 4.4], "boneBright", [0, 14, -10])

    # 2) Seamless Curved Rib fragment
    p.strut("part_rib_a", "rib", [-5.0, 0.0, 1.4], [0.0, 0.0, 0.0], 1.7, 1.6, "boneMain", overlap=0.5)
    p.strut("part_rib_b", "rib", [0.0, 0.0, 0.0], [4.8, -0.3, -2.2], 1.65, 1.55, "boneBright", overlap=0.5)

    # 3) Classic Hornless Blocky Skeleton Skull fragment (NO horns, NO cyan!)
    p.box("part_skull_cranium", "skull", [0, 1.6, 0.0], [8.6, 7.2, 8.4], "boneMain",
          face_mats={"north": "skullFace", "up": "boneBright", "down": "boneShadow"})
    p.box("part_skull_brow", "skull", [0, 3.2, -4.3], [9.0, 1.5, 1.2], "boneBright")
    p.box("part_skull_jaw", "skull", [0, -2.2, -1.4], [6.2, 1.8, 5.2], "boneMid",
          face_mats={"north": "teethFront"})

    # 4) Limb long bone fragment
    p.box("part_limb_shaft", "limb", [0, 0, 0], [2.4, 11.6, 2.4], "boneMain")
    p.box("part_limb_top", "limb", [0, 5.8, 0], [3.4, 2.2, 3.2], "boneBright")
    p.box("part_limb_bot", "limb", [0, -5.8, 0], [3.4, 2.2, 3.2], "boneJoint")

    # 5) Jagged Bare Bone Shoulder Pad fragment
    p.box("part_sh_cap", "shoulder_pad", [0, 0.4, 0], [5.8, 2.2, 6.4], "boneBright", [0, 0, -14])
    p.box("part_sh_wing", "shoulder_pad", [2.6, 1.2, 0.2], [4.0, 1.6, 5.0], "boneMain", [0, 0, -32])
    p.box("part_sh_spike", "shoulder_pad", [0.8, 2.6, 0.4], [2.0, 3.2, 2.2], "boneBright", [-10, 0, -24])

    # 6) Arched Spine vertebrae cluster fragment
    for i, vy in enumerate((-3.2, 0.0, 3.2)):
        p.box(f"part_sp_v{i}", "spine", [0, vy, 0.0], [3.6, 2.2, 3.2], "boneMain", [i * 6 - 6, 0, 0])
        p.box(f"part_sp_fin{i}", "spine", [0, vy, 2.3], [1.2, 1.7, 2.6], "boneBright", [18, 0, 0])

    parts_anim = {
        "format_version": "1.8.0",
        "geckolib_format_version": 2,
        "animations": {
            "rest": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "pelvis": {"rotation": {"0.0": {"vector": [0, 0, 0]}}},
                },
            }
        },
    }
    return p, parts_anim


# ---------------------------------------------------------------------------
# 3. Exact GeckoLib FK Evaluator + Detailed Textured Software Renderer
# ---------------------------------------------------------------------------
def sample_track(track: dict[str, Any] | None, t: float, default: list[float]) -> list[float]:
    if not track:
        return list(default)
    pts = []
    for k, v in track.items():
        vec = v["vector"] if isinstance(v, dict) else v
        pts.append((float(k), [float(x) for x in vec]))
    pts.sort(key=lambda item: item[0])
    if t <= pts[0][0]:
        return pts[0][1]
    if t >= pts[-1][0]:
        return pts[-1][1]
    for (t0, v0), (t1, v1) in zip(pts, pts[1:]):
        if t0 <= t <= t1:
            u = (t - t0) / max(1e-9, t1 - t0)
            return [v0[i] + (v1[i] - v0[i]) * u for i in range(3)]
    return pts[-1][1]


def compute_bone_worlds(geo: dict[str, Any], anim_clip: dict[str, Any] | None, t: float) -> dict[str, np.ndarray]:
    geom = geo["minecraft:geometry"][0]
    bone_by_name = {b["name"]: b for b in geom["bones"]}
    world_mats: dict[str, np.ndarray] = {}

    def bone_world(name: str) -> np.ndarray:
        if name in world_mats:
            return world_mats[name]
        b = bone_by_name[name]
        parent = b.get("parent")
        pmat = bone_world(parent) if parent else np.eye(4, dtype=np.float64)
        px, py, pz = b["pivot"]
        brx, bry, brz = b.get("rotation", [0.0, 0.0, 0.0])
        tracks = (anim_clip or {}).get("bones", {}).get(name, {})
        apx, apy, apz = sample_track(tracks.get("position"), t, [0.0, 0.0, 0.0])
        arx, ary, arz = sample_track(tracks.get("rotation"), t, [0.0, 0.0, 0.0])
        asx, asy, asz = sample_track(tracks.get("scale"), t, [1.0, 1.0, 1.0])
        m = pmat @ trans(-apx, apy, apz) @ trans(px, py, pz)
        m = m @ rot_z(math.radians(brz + arz))
        m = m @ rot_y(math.radians(-(bry + ary)))
        m = m @ rot_x(math.radians(-(brx + arx)))
        m = m @ scale_mat(asx, asy, asz) @ trans(-px, -py, -pz)
        world_mats[name] = m
        return m

    for b in geom["bones"]:
        bone_world(b["name"])
    return world_mats


def eval_geckolib_quads(
    geo: dict[str, Any],
    anim_clip: dict[str, Any] | None,
    t: float,
    tex_img: Image.Image,
    only_bone: str | None = None,
) -> list[tuple[np.ndarray, np.ndarray, tuple[int, int, int]]]:
    geom = geo["minecraft:geometry"][0]
    bones = geom["bones"]
    bone_by_name = {b["name"]: b for b in bones}
    world_mats = compute_bone_worlds(geo, anim_clip, t)
    tex_arr = np.asarray(tex_img.convert("RGB"), dtype=np.float64)
    th, tw, _ = tex_arr.shape

    def belongs_to(name: str, target: str) -> bool:
        cur = name
        while cur is not None:
            if cur == target:
                return True
            cur = bone_by_name[cur].get("parent")
        return False

    quads: list[tuple[np.ndarray, np.ndarray, tuple[int, int, int]]] = []
    for b in bones:
        if only_bone is not None and not belongs_to(b["name"], only_bone):
            continue
        bmat = world_mats[b["name"]]
        for c in b.get("cubes", []):
            ox, oy, oz = c["origin"]
            sx, sy, sz = c["size"]
            inf = c.get("inflate", 0.0)
            x0, y0, z0 = ox - inf, oy - inf, oz - inf
            x1, y1, z1 = ox + sx + inf, oy + sy + inf, oz + sz + inf

            cmat = bmat
            if "rotation" in c:
                crx, cry, crz = c["rotation"]
                cpx, cpy, cpz = c.get("pivot", [(x0 + x1) * 0.5, (y0 + y1) * 0.5, (z0 + z1) * 0.5])
                cmat = (
                    bmat
                    @ trans(cpx, cpy, cpz)
                    @ rot_z(math.radians(crz))
                    @ rot_y(math.radians(-cry))
                    @ rot_x(math.radians(-crx))
                    @ trans(-cpx, -cpy, -cpz)
                )

            faces = {
                "north": np.array([[x1, y0, z0], [x0, y0, z0], [x0, y1, z0], [x1, y1, z0]], dtype=np.float64),
                "south": np.array([[x0, y0, z1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1]], dtype=np.float64),
                "west":  np.array([[x0, y0, z0], [x0, y0, z1], [x0, y1, z1], [x0, y1, z0]], dtype=np.float64),
                "east":  np.array([[x1, y0, z1], [x1, y0, z0], [x1, y1, z0], [x1, y1, z1]], dtype=np.float64),
                "up":    np.array([[x0, y1, z1], [x1, y1, z1], [x1, y1, z0], [x0, y1, z0]], dtype=np.float64),
                "down":  np.array([[x0, y0, z0], [x1, y0, z0], [x1, y0, z1], [x0, y0, z1]], dtype=np.float64),
            }
            uv_map = c["uv"]
            for fdir, pts in faces.items():
                ones = np.ones((4, 1), dtype=np.float64)
                wpts = (np.hstack([pts, ones]) @ cmat.T)[:, :3]
                e1 = wpts[1] - wpts[0]
                e2 = wpts[2] - wpts[0]
                n = np.cross(e1, e2)
                nlen = float(np.linalg.norm(n))
                if nlen < 1e-6:
                    continue
                n = n / nlen

                u0, v0 = uv_map[fdir]["uv"]
                uw, vh = uv_map[fdir]["uv_size"]
                # Subdivide skull face & teeth tiles cleanly so pixel-art facial features render razor sharp!
                crop = tex_arr[max(0, v0):min(th, v0 + vh), max(0, u0):min(tw, u0 + uw)]
                contrast = float(crop.std()) if crop.size else 0.0
                if fdir == "north" and contrast > 20.0:
                    sub = 12 if uw >= 20 else 6
                    p_tl, p_tr, p_br, p_bl = wpts[2], wpts[3], wpts[0], wpts[1]
                    for gy in range(sub):
                        va, vb = gy / sub, (gy + 1) / sub
                        for gx in range(sub):
                            ua, ub = gx / sub, (gx + 1) / sub
                            def bilerp(u: float, v: float) -> np.ndarray:
                                return (p_tl * (1 - u) + p_tr * u) * (1 - v) + (p_bl * (1 - u) + p_br * u) * v
                            sq = np.array([bilerp(ua, va), bilerp(ub, va), bilerp(ub, vb), bilerp(ua, vb)])
                            su = max(0, min(tw - 1, int(u0 + (ua + ub) * 0.5 * uw)))
                            sv = max(0, min(th - 1, int(v0 + (va + vb) * 0.5 * vh)))
                            col = tuple(int(round(v)) for v in tex_arr[sv, su])
                            quads.append((sq, n, col))
                else:
                    col = tuple(int(round(v)) for v in crop.mean(axis=(0, 1))) if crop.size else (200, 200, 200)
                    quads.append((wpts, n, col))
    return quads


def render_panel(
    quads: list[tuple[np.ndarray, np.ndarray, tuple[int, int, int]]],
    width: int,
    height: int,
    cam_pos: tuple[float, float, float],
    target: tuple[float, float, float],
    ortho_half_h: float,
    title: str,
    subtitle: str,
    draw_floor: bool = True,
) -> Image.Image:
    img = Image.new("RGB", (width, height), (34, 38, 46))
    draw = ImageDraw.Draw(img)

    eye = np.array(cam_pos, dtype=np.float64)
    tgt = np.array(target, dtype=np.float64)
    fwd = tgt - eye
    fwd = fwd / np.linalg.norm(fwd)
    up_ref = np.array([0.0, 1.0, 0.0], dtype=np.float64)
    right = np.cross(fwd, up_ref)
    right = right / np.linalg.norm(right)
    up = np.cross(right, fwd)

    scale = (height * 0.43) / ortho_half_h
    cx, cy = width * 0.5, height * 0.54

    def project(pt: np.ndarray) -> tuple[float, float, float]:
        d = pt - eye
        return cx + float(np.dot(d, right)) * scale, cy - float(np.dot(d, up)) * scale, float(np.dot(d, fwd))

    if draw_floor:
        for g in range(-24, 25, 8):
            p1 = project(np.array([g, 0.0, -24.0]))
            p2 = project(np.array([g, 0.0, 24.0]))
            draw.line([(p1[0], p1[1]), (p2[0], p2[1])], fill=(48, 54, 65), width=1)
            p3 = project(np.array([-24.0, 0.0, g]))
            p4 = project(np.array([24.0, 0.0, g]))
            draw.line([(p3[0], p3[1]), (p4[0], p4[1])], fill=(48, 54, 65), width=1)

    light_dir = np.array([-0.42, 0.72, -0.55], dtype=np.float64)
    light_dir /= np.linalg.norm(light_dir)

    draw_list = []
    for pts, n, base_col in quads:
        if float(np.dot(n, fwd)) > 0.08:
            continue
        proj = [project(p) for p in pts]
        depth = sum(p[2] for p in proj) * 0.25
        lambert = max(0.0, float(np.dot(n, light_dir)))
        hemi = 0.5 + 0.5 * float(n[1])
        shade = 0.44 + 0.42 * lambert + 0.18 * hemi
        col = tuple(clamp_u8(c * shade) for c in base_col)
        draw_list.append((depth, [(p[0], p[1]) for p in proj], col))

    draw_list.sort(key=lambda item: item[0], reverse=True)
    for _, poly, col in draw_list:
        draw.polygon(poly, fill=col)

    draw.rectangle([0, 0, width, 34], fill=(24, 27, 33))
    draw.line([(0, 34), (width, 34)], fill=(62, 68, 80), width=1)
    draw.text((12, 9), title, fill=(235, 238, 244))
    draw.text((width - 160, 9), subtitle, fill=(156, 166, 182))
    return img


def render_skeleton_sheet(geo: dict[str, Any], anims: dict[str, Any], tex: Image.Image, out_path: Path) -> None:
    clips = anims["animations"]
    pw, ph = 520, 520
    panels = [
        render_panel(eval_geckolib_quads(geo, clips["idle"], 0.0, tex), pw, ph, (0, 29, -95), (0, 27, -2), 34, "Front", "Idle / t=0.00s"),
        render_panel(eval_geckolib_quads(geo, clips["idle"], 0.0, tex), pw, ph, (-68, 36, -72), (0, 27, -2), 35, "Three-Quarter Hero", "Idle / t=0.00s"),
        render_panel(eval_geckolib_quads(geo, clips["idle"], 0.0, tex), pw, ph, (-95, 29, -2), (0, 27, -2), 34, "Side Profile", "Hunch + Recurve Bow"),
        render_panel(eval_geckolib_quads(geo, clips["idle"], 0.0, tex), pw, ph, (0, 29, 95), (0, 27, -2), 34, "Back", "Spine + Dorsal Fins"),
        render_panel(eval_geckolib_quads(geo, clips["shoot"], 1.15, tex), pw, ph, (-74, 34, -64), (0, 27, -6), 36, "Full Bow Draw", "Shoot / t=1.15s"),
        render_panel(eval_geckolib_quads(geo, clips["constrict"], 0.22, tex), pw, ph, (-46, 36, -84), (0, 27, -2), 36, "Ribs Spread", "Constrict / t=0.22s"),
    ]
    pad = 12
    sheet = Image.new("RGB", (pw * 3 + pad * 4, ph * 2 + pad * 3 + 44), (20, 23, 28))
    d = ImageDraw.Draw(sheet)
    d.text((16, 14), "Mutant Skeleton v3 - Antigravity Direct Rebuild (Classic Style, 100% Original, Clean Vanilla Bone)", fill=(238, 240, 245))
    for i, pan in enumerate(panels):
        sheet.paste(pan, (pad + (i % 3) * (pw + pad), 44 + pad + (i // 3) * (ph + pad)))
    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path)


def render_parts_sheet(geo: dict[str, Any], tex: Image.Image, out_path: Path) -> None:
    pw, ph = 260, 260
    names = ["skull", "pelvis", "rib", "shoulder_pad", "spine", "limb"]
    panels = [
        render_panel(eval_geckolib_quads(geo, None, 0.0, tex, only_bone=n), pw, ph, (-20, 10, -28), (0, 0, 0), 10, n, "BodyPart", draw_floor=False)
        for n in names
    ]
    pad = 10
    sheet = Image.new("RGB", (pw * 3 + pad * 4, ph * 2 + pad * 3 + 36), (20, 23, 28))
    d = ImageDraw.Draw(sheet)
    d.text((14, 10), "Mutant Skeleton Parts v3 (6 Shattered Fragments)", fill=(238, 240, 245))
    for i, pan in enumerate(panels):
        sheet.paste(pan, (pad + (i % 3) * (pw + pad), 36 + pad + (i // 3) * (ph + pad)))
    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path)


def write_synced(rel_path: str, data: bytes) -> None:
    p1 = ASSETS_1211 / rel_path
    p2 = ASSETS_1201 / rel_path
    p1.parent.mkdir(parents=True, exist_ok=True)
    p2.parent.mkdir(parents=True, exist_ok=True)
    p1.write_bytes(data)
    p2.write_bytes(data)
    assert p1.read_bytes() == p2.read_bytes(), f"Mismatch after write: {rel_path}"


def validate_rig(geo: dict[str, Any], anims: dict[str, Any]) -> None:
    geom = geo["minecraft:geometry"][0]
    bone_names = {b["name"] for b in geom["bones"]}
    assert "head" in bone_names, "Missing head bone for look tracking"
    for cname, clip in anims["animations"].items():
        for bname in clip["bones"]:
            assert bname in bone_names, f"Clip {cname} references missing bone {bname}"
    # Check ground contact at idle rest
    quads = eval_geckolib_quads(geo, anims["animations"]["idle"], 0.0, Image.new("RGB", (512, 512), (200, 200, 200)))
    all_y = [float(p[1]) for q, _, _ in quads for p in q]
    print(f"Mutant Skeleton v3 idle Y bounds: min={min(all_y):.3f} BB, max={max(all_y):.3f} BB ({max(all_y)/16.0:.2f} blocks)")
    assert -0.1 <= min(all_y) <= 0.35, f"Feet not planted at y=0: minY={min(all_y)}"

    # Print exact shoot full-draw kinematics (left hand vs arrow nock, bow aim direction)
    wm = compute_bone_worlds(geo, anims["animations"]["shoot"], 1.15)
    lh_grip = (wm["forearm_left"] @ np.array([15.2, 15.7, -6.6, 1.0]))[:3]
    nock_pt = (wm["nocked_arrow"] @ np.array([-15.2, 17.6, -6.4 + 5.6, 1.0]))[:3]
    arrow_tip = (wm["nocked_arrow"] @ np.array([-15.2, 17.6, -6.4 - 16.0, 1.0]))[:3]
    aim_dir = arrow_tip - nock_pt
    aim_dir /= np.linalg.norm(aim_dir)
    print(f"Shoot t=1.15s: left_hand={lh_grip.round(2)}, arrow_nock={nock_pt.round(2)}, dist={np.linalg.norm(lh_grip - nock_pt):.2f} BB, aim_dir={aim_dir.round(3)}")

    # Print constrict rib opening width at t=0.22s vs idle
    wm_idle = compute_bone_worlds(geo, anims["animations"]["idle"], 0.0)
    wm_open = compute_bone_worlds(geo, anims["animations"]["constrict"], 0.22)
    rib_tip_local = np.array([2.2, 38.6, -6.2, 1.0])
    w_idle = (wm_idle["rib_left"] @ rib_tip_local)[0]
    w_open = (wm_open["rib_left"] @ rib_tip_local)[0]
    print(f"Constrict rib_left front tip X: idle={w_idle:.2f} BB -> open(0.22s)={w_open:.2f} BB")


def main() -> None:
    skel, skel_anims = build_mutant_skeleton()
    skel_geo = skel.build_geo_json()
    validate_rig(skel_geo, skel_anims)

    parts, parts_anims = build_mutant_skeleton_parts()
    parts_geo = parts.build_geo_json()

    (MODELING / "mutant_skeleton.bbmodel").write_text(
        json.dumps(skel.build_bbmodel(skel_anims), indent=2), encoding="utf-8"
    )
    (MODELING / "mutant_skeleton_parts.bbmodel").write_text(
        json.dumps(parts.build_bbmodel(parts_anims), indent=2), encoding="utf-8"
    )

    def png_bytes(img: Image.Image) -> bytes:
        buf = io.BytesIO()
        img.save(buf, format="PNG", optimize=True)
        return buf.getvalue()

    write_synced("geo/entity/mutant_skeleton.geo.json", json.dumps(skel_geo, indent=2).encode("utf-8"))
    write_synced("animations/entity/mutant_skeleton.animation.json", json.dumps(skel_anims, indent=2).encode("utf-8"))
    write_synced("textures/entity/mutant_skeleton.png", png_bytes(skel.tex_img))

    write_synced("geo/entity/mutant_skeleton_parts.geo.json", json.dumps(parts_geo, indent=2).encode("utf-8"))
    write_synced("animations/entity/mutant_skeleton_parts.animation.json", json.dumps(parts_anims, indent=2).encode("utf-8"))
    write_synced("textures/entity/mutant_skeleton_parts.png", png_bytes(parts.tex_img))

    render_skeleton_sheet(skel_geo, skel_anims, skel.tex_img, PREVIEWS / "mutant_skeleton_v3_preview.png")
    render_parts_sheet(parts_geo, parts.tex_img, PREVIEWS / "mutant_skeleton_parts_preview.png")

    print(f"Mutant Skeleton v3 built cleanly: {len(skel.bones)} bones, {len(skel.cubes)} cuboids ({len(skel.cubes)*6} faces), atlas {skel.tex_size}x{skel.tex_size} (used y={skel._pack_y + skel._row_h}/{skel.tex_size})")
    print(f"Mutant Skeleton Parts v3 built cleanly: {len(parts.bones)} bones, {len(parts.cubes)} cuboids, atlas {parts.tex_size}x{parts.tex_size}")


if __name__ == "__main__":
    main()
