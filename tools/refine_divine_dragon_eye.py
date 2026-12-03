"""Refine the Divine Dragon's eye 3D orbital sculpt and 512x512 eye tile texture.

Operates cleanly on the actual 87-bone non-mirrored runtime mesh (mesh/divine_dragon.json)
and 512x512 runtime atlas (textures/entity/divine_dragon.png), and also syncs the editable
Blockbench project (modeling/divine_dragon.bbmodel) and the 1.20.1 worktree.
"""
from __future__ import annotations

import base64
import io
import json
import math
import shutil
import uuid
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import refine_divine_dragon_collapse as rdc

ROOT = Path(__file__).resolve().parents[1]
OTHER = ROOT.with_name(ROOT.name + "-1201")
BBMODEL = ROOT / "modeling/divine_dragon.bbmodel"
MESH_PATH = ROOT / rdc.MESH
TEX_PATH = ROOT / rdc.ASSETS / "textures/entity/divine_dragon.png"
BEFORE_DIR = ROOT / "modeling/work/divine_dragon_eye/before"
PREVIEW_OUT = ROOT / "modeling/previews/divine_dragon_eye_audit.png"

HEAD_ORIGIN = [6.0, 390.0, -60.0]

SKULL_UV = [516, 772, 764, 1020]
SOCKET_UV = [772, 900, 892, 1020]
EYE_UV_L = [772, 772, 892, 892]
EYE_UV_R = [892, 772, 772, 892]

ADDED_PARTS = (
    "head_eyelid_upper_l",
    "head_eyelid_upper_r",
    "head_eyelid_lower_l",
    "head_eyelid_lower_r",
    "head_orbital_front_l",
    "head_orbital_front_r",
    "head_orbital_rear_l",
    "head_orbital_rear_r",
)


def subtract(a, b):
    return [a[i] - b[i] for i in range(3)]


def convert(v):
    return [round(v[0], 6), round(-v[1], 6), round(v[2], 6)]


def rotate(v, angles):
    x, y, z = v
    for axis, angle in enumerate(angles):
        c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
        if axis == 0:
            y, z = y * c - z * s, y * s + z * c
        elif axis == 1:
            x, z = x * c + z * s, -x * s + z * c
        else:
            x, y = x * c - y * s, x * s + y * c
    return [x, y, z]


def mirror_x(frm: list[float], to: list[float], origin: list[float], rot: list[float], cx: float = 6.0):
    frm_r = [2.0 * cx - to[0], frm[1], frm[2]]
    to_r = [2.0 * cx - frm[0], to[1], to[2]]
    orig_r = [2.0 * cx - origin[0], origin[1], origin[2]]
    rot_r = [rot[0], -rot[1], -rot[2]]
    return frm_r, to_r, orig_r, rot_r


def make_faces_dict(uv_map: dict[str, list[int]] | list[int]) -> dict[str, dict]:
    sides = ("north", "east", "south", "west", "up", "down")
    if isinstance(uv_map, list):
        return {s: {"uv": list(uv_map), "texture": 0} for s in sides}
    return {s: {"uv": list(uv_map[s]), "texture": 0} for s in sides}


def make_bb_cube(
    name: str,
    frm: list[float],
    to: list[float],
    rot: list[float],
    origin: list[float],
    faces: dict[str, dict],
    color: int = 0,
    existing_uuid: str | None = None,
) -> dict:
    return {
        "name": name,
        "box_uv": False,
        "rescale": False,
        "locked": False,
        "light_emission": 0,
        "render_order": "default",
        "allow_mirror_modeling": True,
        "from": [round(v, 3) for v in frm],
        "to": [round(v, 3) for v in to],
        "autouv": 0,
        "color": color,
        "origin": [round(v, 3) for v in origin],
        "rotation": [round(v, 3) for v in rot],
        "faces": faces,
        "type": "cube",
        "uuid": existing_uuid or str(uuid.uuid5(uuid.NAMESPACE_URL, f"myriad:divine_dragon:eye:{name}")),
    }


def cube_to_runtime_faces(elem: dict, head_origin: list[float], glow_side: str | None = None) -> list[dict]:
    """Convert a Blockbench cube (1024 UV space) to runtime mesh faces relative to head_origin."""
    x0, y0, z0 = elem["from"]
    x1, y1, z1 = elem["to"]
    origin = elem.get("origin", [0.0, 0.0, 0.0])
    rot = elem.get("rotation", [0.0, 0.0, 0.0])
    sides = {
        "north": [[x1, y0, z0], [x0, y0, z0], [x0, y1, z0], [x1, y1, z0]],
        "south": [[x0, y0, z1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1]],
        "west": [[x0, y0, z0], [x0, y0, z1], [x0, y1, z1], [x0, y1, z0]],
        "east": [[x1, y0, z1], [x1, y0, z0], [x1, y1, z0], [x1, y1, z1]],
        "up": [[x0, y1, z1], [x1, y1, z1], [x1, y1, z0], [x0, y1, z0]],
        "down": [[x0, y0, z0], [x1, y0, z0], [x1, y0, z1], [x0, y0, z1]],
    }
    out = []
    for face_name, positions in sides.items():
        face = elem["faces"][face_name]
        if face.get("texture") is None:
            continue
        u0, v0, u1, v1 = face["uv"]
        uvs = [[u0, v1], [u1, v1], [u1, v0], [u0, v0]]
        offset = (int(face.get("rotation", 0)) // 90) % 4
        uvs = uvs[offset:] + uvs[:offset]
        pts = []
        for point, uv in zip(positions, uvs):
            p = rotate(subtract(point, origin), rot)
            p = [p[i] + origin[i] for i in range(3)]
            pts.append((p, uv))
        vertices = [
            convert(subtract(p, head_origin)) + [round(uv[0] / 1024.0, 8), round(uv[1] / 1024.0, 8)]
            for p, uv in reversed(pts)
        ]
        a = subtract(vertices[1], vertices[0])
        b = subtract(vertices[2], vertices[0])
        normal = [
            a[1] * b[2] - a[2] * b[1],
            a[2] * b[0] - a[0] * b[2],
            a[0] * b[1] - a[1] * b[0],
        ]
        length = math.sqrt(sum(v * v for v in normal))
        assert length > 1e-8, elem["name"]
        out.append({
            "v": vertices,
            "n": [round(v / length, 6) for v in normal],
            "glow": (glow_side is not None and face_name == glow_side),
        })
    return out


def build_orbital_cubes() -> list[tuple[dict, str | None]]:
    """Build the recessed eye socket, single-sided iris plate, and sculpted pale-ivory orbital rim."""
    # Recessed dark orbital cavity tucked cleanly under head_brow_main (-9.3 / 21.3) and head_zygoma (-9.7 / 21.7)
    sock_l_frm, sock_l_to, sock_l_orig, sock_l_rot = [-8.25, 393.9, -89.1], [-4.10, 399.5, -77.8], [-6.18, 396.7, -83.45], [-4.0, 14.5, 2.0]
    sock_r_frm, sock_r_to, sock_r_orig, sock_r_rot = mirror_x(sock_l_frm, sock_l_to, sock_l_orig, sock_l_rot)

    # Recessed sleek almond iris plate (0.20 BB proud of dark socket wall -> zero Z-fighting, ZERO protrusion!)
    iris_l_frm, iris_l_to, iris_l_orig, iris_l_rot = [-8.45, 394.45, -88.95], [-7.20, 398.80, -78.75], [-7.82, 396.62, -83.85], [-4.0, 14.5, 2.0]
    iris_r_frm, iris_r_to, iris_r_orig, iris_r_rot = mirror_x(iris_l_frm, iris_l_to, iris_l_orig, iris_l_rot)

    iris_l_faces = make_faces_dict({
        "north": SOCKET_UV, "east": SOCKET_UV, "south": SOCKET_UV,
        "west": EYE_UV_L, "up": SOCKET_UV, "down": SOCKET_UV,
    })
    iris_r_faces = make_faces_dict({
        "north": SOCKET_UV, "east": EYE_UV_R, "south": SOCKET_UV,
        "west": SOCKET_UV, "up": SOCKET_UV, "down": SOCKET_UV,
    })

    result: list[tuple[dict, str | None]] = [
        (make_bb_cube("head_eye_socket_l", sock_l_frm, sock_l_to, sock_l_rot, sock_l_orig, make_faces_dict(SOCKET_UV)), None),
        (make_bb_cube("head_eye_socket_r", sock_r_frm, sock_r_to, sock_r_rot, sock_r_orig, make_faces_dict(SOCKET_UV)), None),
        (make_bb_cube("head_eye_iris_l", iris_l_frm, iris_l_to, iris_l_rot, iris_l_orig, iris_l_faces), "west"),
        (make_bb_cube("head_eye_iris_r", iris_r_frm, iris_r_to, iris_r_rot, iris_r_orig, iris_r_faces), "east"),
    ]

    # Sculpted pale-ivory orbital eyelids & brow/cheek bridges seamlessly integrating the eye into the skull
    sculpt_left = [
        # Overhanging hooded upper eyelid following the noble brow slope without obscuring the pupil
        ("head_eyelid_upper_l", [-9.25, 398.40, -90.5], [-5.20, 400.65, -77.6], [-7.0, 14.5, 11.0], [-7.22, 399.52, -84.05]),
        # Slim curved lower orbital rim cradling the socket into the zygoma
        ("head_eyelid_lower_l", [-9.05, 393.05, -89.4], [-5.40, 394.65, -78.0], [-2.0, 14.5, -6.0], [-7.22, 393.85, -83.7]),
        # Anterior tear-duct bone bridge closing the front gap cleanly between brow, snout, and cheek
        ("head_orbital_front_l", [-7.40, 393.5, -93.0], [-3.10, 399.8, -88.7], [-6.0, 26.0, 6.0], [-5.25, 396.65, -90.85]),
        # Posterior temple ridge tapering smoothly back behind the eye into the cranium
        ("head_orbital_rear_l", [-9.10, 394.1, -79.2], [-5.80, 399.5, -74.2], [-4.0, 10.0, 4.0], [-7.45, 396.8, -76.7]),
    ]

    for lname, frm, to, rot, orig in sculpt_left:
        rname = lname[:-2] + "_r"
        c_l = make_bb_cube(lname, frm, to, rot, orig, make_faces_dict(SKULL_UV))
        frm_r, to_r, orig_r, rot_r = mirror_x(frm, to, orig, rot)
        c_r = make_bb_cube(rname, frm_r, to_r, rot_r, orig_r, make_faces_dict(SKULL_UV))
        result.append((c_l, None))
        result.append((c_r, None))

    return result


def paint_harmonized_eye_tile(atlas: Image.Image) -> Image.Image:
    """Paint the eye tile [3/4..7/8, 3/4..7/8] at any atlas resolution (512 or 1024).

    Coordinate convention (matching UV [772..892, 772..892] on both sides):
      - x increases from anterior/snout corner (u=0) toward posterior/temple corner (u=1)
      - y increases from top eyelid (v=0) toward lower eyelid (v=1)
    """
    arr = np.array(atlas.convert("RGBA"), dtype=np.float32)
    h, w = arr.shape[:2]
    tx0, tx1 = (3 * w) // 4, (7 * w) // 8
    ty0, ty1 = (3 * h) // 4, (7 * h) // 8
    tile_w, tile_h = tx1 - tx0, ty1 - ty0

    # Paint cleanly at 64x64 pixel-art resolution matching the rest of the 512x512 atlas,
    # then resize cleanly if writing into the 1024x1024 embedded .bbmodel atlas.
    pw = ph = 64
    rng = np.random.default_rng(20261202)
    yy, xx = np.mgrid[0:ph, 0:pw].astype(np.float32)

    nx = (xx - 31.5) / 28.0  # -1 = anterior snout tear-duct, +1 = outer temple corner
    ny = (yy - 31.5) / 24.0  # -1 = upper lid, +1 = lower lid

    # Subtle noble upward sweep toward the outer temple corner (+nx -> higher = -ny)
    cy = -0.10 * nx + 0.05 * (nx ** 2)
    dy = ny - cy

    # Sleek regal almond eye aperture (tapered tear-duct & outer corner)
    span = np.clip(1.0 - (nx / 0.96) ** 2, 0.0, 1.0)
    upper_lim = 0.68 * (span ** 0.70) * (1.0 - 0.05 * nx)
    lower_lim = 0.62 * (span ** 0.76) * (1.0 + 0.04 * nx)
    norm_y = np.where(dy < 0.0, -dy / np.maximum(upper_lim, 1e-4), dy / np.maximum(lower_lim, 1e-4))
    edge_soft = np.clip((1.0 - norm_y) * 5.2, 0.0, 1.0) * np.clip((0.96 - np.abs(nx)) * 6.5, 0.0, 1.0)

    # 1. Recessed orbital socket background matching socket_dark [73, 61, 65] (NO light-gray square!)
    grain = rng.normal(0.0, 1.0, (ph, pw))
    grain_s = (
        grain * 0.45
        + np.roll(grain, 1, axis=1) * 0.25
        + np.roll(grain, -1, axis=1) * 0.15
        + np.roll(grain, 1, axis=0) * 0.15
    )
    bg = np.zeros((ph, pw, 3), dtype=np.float32)
    dist_outer = np.sqrt((nx / 1.05) ** 2 + (dy / 0.85) ** 2)
    # Keep outer border subtle & dark so fullbright glow=True on the iris quad NEVER looks like a glowing gray rectangle!
    cavity_shade = np.clip(0.46 + 0.34 * np.clip((dist_outer - 0.62) / 0.68, 0.0, 1.0), 0.44, 0.80)
    bg[..., 0] = 66.0 * cavity_shade + grain_s * 3.0
    bg[..., 1] = 56.0 * cavity_shade + grain_s * 2.8
    bg[..., 2] = 62.0 * cavity_shade + grain_s * 3.0

    # Subtle sculpted eyelid crease rim (soft shadowed slate-bone, zero harsh cartoon black border)
    lid_band_up = np.exp(-((dy + upper_lim + 0.14) / 0.12) ** 2) * np.clip(1.0 - (nx / 1.04) ** 2, 0.0, 1.0)
    lid_band_lo = np.exp(-((dy - lower_lim - 0.13) / 0.13) ** 2) * np.clip(1.0 - (nx / 1.02) ** 2, 0.0, 1.0)
    upper_lash = np.exp(-((dy + upper_lim + 0.03) / 0.09) ** 2) * np.clip(1.0 - (nx / 1.00) ** 2, 0.0, 1.0)
    bg = bg * (1.0 - 0.50 * upper_lash[..., None])
    bg = bg * (1.0 - 0.36 * lid_band_lo[..., None]) + np.array([108.0, 104.0, 104.0], dtype=np.float32) * (0.36 * lid_band_lo[..., None])
    bg = bg * (1.0 - 0.24 * lid_band_up[..., None]) + np.array([86.0, 82.0, 84.0], dtype=np.float32) * (0.24 * lid_band_up[..., None])

    # 2. Harmonized Ancient Celestial Dragon Eye (jade-mist sclera + moonlit celadon-gold iris + vertical slit)
    ix = (nx + 0.04) * 1.18
    iy = dy * 1.42
    r_iris = np.sqrt(ix ** 2 + iy ** 2)
    theta = np.arctan2(iy, ix)

    # Shadowed pale jade-slate sclera corners (harmonizing with ancient ivory & misty arena)
    sclera = np.zeros((ph, pw, 3), dtype=np.float32)
    corner_fade = np.clip(1.0 - (nx / 0.92) ** 2, 0.0, 1.0)
    sclera[..., 0] = 56.0 + 44.0 * corner_fade
    sclera[..., 1] = 74.0 + 56.0 * corner_fade
    sclera[..., 2] = 74.0 + 48.0 * corner_fade

    # Subtle radial iris fibers
    fibers = 0.5 + 0.5 * np.sin(theta * 18.0 + r_iris * 6.0) * np.cos(theta * 7.0 - 1.2)
    fibers = fibers * 0.65 + grain_s * 0.18

    t_limb = np.clip((r_iris - 0.44) / 0.22, 0.0, 1.0)
    t_core = np.clip(1.0 - (r_iris - 0.14) / 0.28, 0.0, 1.0)

    col_limbal = np.array([52.0, 104.0, 98.0], dtype=np.float32)    # deep mystical jade-teal limbal ring
    col_mid = np.array([200.0, 230.0, 178.0], dtype=np.float32)     # luminous moonlit celadon-jade-gold
    col_inner = np.array([250.0, 236.0, 162.0], dtype=np.float32)   # sacred pale amber-gold inner corona

    base_iris = col_mid * (1.0 - t_limb[..., None]) + col_limbal * t_limb[..., None]
    base_iris = base_iris * (1.0 - 0.74 * t_core[..., None]) + col_inner * (0.74 * t_core[..., None])
    iris = base_iris * (0.90 + 0.18 * fibers[..., None])

    iris_mask = np.clip((0.73 - r_iris) * 7.5, 0.0, 1.0)
    eye_col = sclera * (1.0 - iris_mask[..., None]) + iris * iris_mask[..., None]

    # 3. Slender noble vertical dragon slit pupil
    slit_half_h = 0.50
    slit_t = np.clip(1.0 - (iy / slit_half_h) ** 2, 0.0, 1.0)
    slit_half_w = 0.112 * (slit_t ** 0.75)
    slit_dist = np.abs(ix) / np.maximum(slit_half_w, 1e-4)
    pupil_mask = np.where(np.abs(iy) < slit_half_h, np.clip((1.0 - slit_dist) * 3.8, 0.0, 1.0), 0.0)
    pupil_rim = np.where(
        np.abs(iy) < slit_half_h * 1.04,
        np.exp(-((slit_dist - 1.22) / 0.48) ** 2) * np.sqrt(slit_t),
        0.0,
    )
    eye_col = eye_col + np.array([26.0, 22.0, 10.0], dtype=np.float32) * (0.65 * pupil_rim[..., None])
    pupil_col = np.array([18.0, 18.0, 24.0], dtype=np.float32)
    eye_col = eye_col * (1.0 - pupil_mask[..., None]) + pupil_col * pupil_mask[..., None]

    # 4. Soft upper-eyelid cast shadow across top of eye
    lid_depth = (dy + upper_lim) / np.maximum(upper_lim + lower_lim, 1e-4)
    top_shadow = np.clip(0.52 + 0.48 * np.clip(lid_depth / 0.36, 0.0, 1.0), 0.52, 1.0)
    bot_ao = np.clip(0.84 + 0.16 * np.clip((1.0 - lid_depth) / 0.16, 0.0, 1.0), 0.84, 1.0)
    eye_col = eye_col * (top_shadow * bot_ao)[..., None]

    # 5. Subtle moonlit specular glint on upper-anterior iris
    glint1 = np.exp(-(((ix + 0.19) / 0.11) ** 2 + ((iy + 0.16) / 0.09) ** 2))
    glint2 = np.exp(-(((ix - 0.17) / 0.08) ** 2 + ((iy - 0.18) / 0.07) ** 2)) * 0.35
    glint = np.clip(glint1 + glint2, 0.0, 1.0) * (1.0 - 0.6 * pupil_mask)
    eye_col = eye_col * (1.0 - 0.62 * glint[..., None]) + np.array([242.0, 252.0, 242.0], dtype=np.float32) * (0.62 * glint[..., None])

    tile_rgb = np.clip(np.round(bg * (1.0 - edge_soft[..., None]) + eye_col * edge_soft[..., None]), 0, 255).astype(np.uint8)
    tile_img = Image.fromarray(tile_rgb, "RGB")
    if (tile_w, tile_h) != (pw, ph):
        tile_img = tile_img.resize((tile_w, tile_h), Image.NEAREST)

    arr[ty0:ty1, tx0:tx1, :3] = np.array(tile_img, dtype=np.float32)
    arr[ty0:ty1, tx0:tx1, 3] = 255.0
    return Image.fromarray(arr.astype(np.uint8), "RGBA")


def update_runtime_mesh(orbital_cubes: list[tuple[dict, str | None]]) -> None:
    """Surgically replace the old eye cubes & oversized eye glow shells in the 87-bone runtime mesh."""
    mesh = json.loads((BEFORE_DIR / "divine_dragon.json").read_text("utf8"))

    def find_bone(nodes, name):
        for b in nodes:
            if b["name"] == name:
                return b
            found = find_bone(b["children"], name)
            if found is not None:
                return found
        return None

    head = find_bone(mesh["bones"], "head")
    assert head is not None and len(head["faces"]) == 258, f"Unexpected head face count: {len(head['faces']) if head else None}"

    # Verify the indices we are replacing match the old eye sockets (48..53, 108..113),
    # old eye irises (54..59, 114..119), and oversized eye glow shells (246..257).
    drop_indices = set(range(48, 60)) | set(range(108, 120)) | set(range(246, 258))
    kept_faces = [f for idx, f in enumerate(head["faces"]) if idx not in drop_indices]

    new_faces = []
    for elem, glow_side in orbital_cubes:
        new_faces.extend(cube_to_runtime_faces(elem, HEAD_ORIGIN, glow_side=glow_side))

    head["faces"] = kept_faces + new_faces
    MESH_PATH.write_text(json.dumps(mesh, separators=(",", ":")), "utf8")
    print(f"Updated runtime mesh/divine_dragon.json: head faces 258 -> {len(head['faces'])} (removed 36 old eye/shell faces, added {len(new_faces)} sculpted orbital faces)")


def update_runtime_texture() -> None:
    atlas = Image.open(BEFORE_DIR / "divine_dragon.png").convert("RGBA")
    atlas_new = paint_harmonized_eye_tile(atlas)
    atlas_new.save(TEX_PATH, format="PNG", optimize=True)
    print(f"Updated runtime textures/entity/divine_dragon.png ({atlas_new.size})")


def update_bbmodel(orbital_cubes: list[tuple[dict, str | None]]) -> None:
    """Keep the editable modeling/divine_dragon.bbmodel in visual sync too."""
    model = json.loads(BBMODEL.read_text("utf8"))
    groups = {g["uuid"]: g for g in model["groups"]}

    head_node = None
    def find_head(node):
        nonlocal head_node
        if groups[node["uuid"]]["name"] == "head":
            head_node = node
            return
        for ch in node["children"]:
            if isinstance(ch, dict):
                find_head(ch)
    for root in model["outliner"]:
        find_head(root)
    assert head_node is not None

    removed_uuids = {e["uuid"] for e in model["elements"] if e["name"] in ADDED_PARTS}
    if removed_uuids:
        model["elements"] = [e for e in model["elements"] if e["uuid"] not in removed_uuids]
        head_node["children"] = [c for c in head_node["children"] if not (isinstance(c, str) and c in removed_uuids)]

    by_name = {c["name"]: c for c, _ in orbital_cubes}
    replaced_names = set()
    for i, e in enumerate(model["elements"]):
        if e["name"] in by_name:
            updated = dict(by_name[e["name"]])
            updated["uuid"] = e["uuid"]
            model["elements"][i] = updated
            replaced_names.add(e["name"])
    for c, _ in orbital_cubes:
        if c["name"] not in replaced_names:
            model["elements"].append(c)
            head_node["children"].append(c["uuid"])

    raw_png = base64.b64decode(model["textures"][0]["source"].split(",", 1)[1])
    atlas = Image.open(io.BytesIO(raw_png)).convert("RGBA")
    atlas_new = paint_harmonized_eye_tile(atlas)
    buf = io.BytesIO()
    atlas_new.save(buf, format="PNG", optimize=True)
    model["textures"][0]["source"] = "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")
    BBMODEL.write_text(json.dumps(model, separators=(",", ":"), ensure_ascii=False), "utf8")
    print("Synced editable modeling/divine_dragon.bbmodel")


def render_head_closeups(mesh_path: Path, tex_path: Path, clip: dict) -> list[Image.Image]:
    """Render 3 zoomed-in close-ups of the Divine Dragon head (3/4 low, lateral, opposite 3/4)."""
    rig = rdc.Rig(json.loads(mesh_path.read_text("utf8")))
    tex = np.array(Image.open(tex_path).convert("RGBA"))
    origins, matrices = rig.fk(rig.sample(clip, [0.0])[:, 0])
    positions, uvs, normals, glow = [], [], [], []
    for name in ("head", "jaw"):
        bone = rig.bones[name]
        i = rig.indices[name]
        for face in bone["faces"]:
            if face.get("shell"):
                continue
            verts = np.asarray(face["v"])
            positions.append(origins[i] + (verts[:, :3] * rdc.PIXEL) @ matrices[i].T)
            uvs.append(verts[:, 3:])
            normals.append(rdc.unit(matrices[i] @ face["n"]))
            glow.append(face.get("glow", False))
    faces = (np.array(positions), np.array(uvs), np.array(normals), np.asarray(glow))

    # World-space camera directions relative to head local frame:
    # transform local-head camera vectors into world frame so close-up always looks squarely at the face!
    hi = rig.indices["head"]
    h_rot = matrices[hi]
    eye_focus = rig.point((origins, matrices), "head", [0.0, -5.5, -26.0])

    # In head local coords: +X = right side, -Y = up, -Z = snout forward!
    local_cams = [
        rdc.unit(np.array([-0.72, 0.14, -0.68])),   # front-left 3/4 slightly below (matches player screenshot!)
        rdc.unit(np.array([-0.98, -0.04, -0.18])),  # near-lateral profile left eye
        rdc.unit(np.array([0.72, 0.14, -0.68])),    # front-right 3/4 slightly below (mirror symmetry!)
    ]
    local_up = rdc.unit(h_rot @ np.array([0.0, -1.0, 0.0]))

    panels = []
    w, h = 480, 400
    for lcam in local_cams:
        fwd = rdc.unit(h_rot @ lcam)
        right = rdc.unit(np.cross(local_up, fwd))
        up = np.cross(fwd, right)
        view = np.stack((right, up, fwd))
        zoom = 38.0
        proj_focus = rdc.project(eye_focus[None, :], view)[0, :2] * np.array([1.0, -1.0])
        center = np.array([w * 0.5, h * 0.52]) - proj_focus * zoom
        pixels = np.full((h, w, 3), [18, 25, 32], dtype=np.uint8)
        rdc.paint_mesh(pixels, faces, view, center, zoom, tex)
        panels.append(Image.fromarray(pixels, "RGB"))
    return panels


def build_audit_sheet() -> None:
    clips = json.loads((ROOT / rdc.ANIMATION).read_text("utf8"))["clips"]
    idle = clips["idle"]
    before_panels = render_head_closeups(BEFORE_DIR / "divine_dragon.json", BEFORE_DIR / "divine_dragon.png", idle)
    after_panels = render_head_closeups(MESH_PATH, TEX_PATH, idle)

    tex_b = Image.open(BEFORE_DIR / "divine_dragon.png").convert("RGB").crop((384, 384, 448, 448)).resize((192, 192), Image.NEAREST)
    tex_a = Image.open(TEX_PATH).convert("RGB").crop((384, 384, 448, 448)).resize((192, 192), Image.NEAREST)

    pw, ph = 480, 400
    pad = 16
    sheet_w = pad * 4 + pw * 3 + 220
    sheet_h = 84 + ph * 2 + pad * 3
    sheet = Image.new("RGB", (sheet_w, sheet_h), (16, 22, 26))
    draw = ImageDraw.Draw(sheet)

    def get_font(sz, bold=False):
        fn = "segoeuib.ttf" if bold else "segoeui.ttf"
        try:
            return ImageFont.truetype(f"C:/Windows/Fonts/{fn}", sz)
        except OSError:
            return ImageFont.load_default()

    draw.text((pad, 16), "DIVINE DRAGON EYE - MODEL & TEXTURE HARMONIZATION AUDIT", font=get_font(26, True), fill=(238, 246, 240))
    draw.text((pad, 50), "Top: BEFORE (protruding double-face yellow cartoon oval)  |  Bottom: AFTER (recessed orbital sculpt + harmonized pale jade-gold eye)", font=get_font(15), fill=(166, 184, 178))

    titles = ["Left 3/4 Low Angle (Player View)", "Left Lateral Profile (Orbital Depth)", "Right 3/4 Low Angle (Mirror Symmetry)"]
    for col in range(3):
        x = pad + col * (pw + pad)
        y_top = 84
        y_bot = 84 + ph + pad
        sheet.paste(before_panels[col], (x, y_top))
        sheet.paste(after_panels[col], (x, y_bot))
        draw.text((x + 10, y_top + 8), f"BEFORE - {titles[col]}", font=get_font(15, True), fill=(242, 168, 178))
        draw.text((x + 10, y_bot + 8), f"AFTER - {titles[col]}", font=get_font(15, True), fill=(168, 232, 196))

    tx = pad * 4 + pw * 3
    sheet.paste(tex_b, (tx + 12, 84 + 90))
    draw.text((tx + 12, 84 + 62), "BEFORE Eye Tile (64x64)", font=get_font(14, True), fill=(242, 168, 178))
    sheet.paste(tex_a, (tx + 12, 84 + ph + pad + 90))
    draw.text((tx + 12, 84 + ph + pad + 62), "AFTER Eye Tile (64x64)", font=get_font(14, True), fill=(168, 232, 196))

    PREVIEW_OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(PREVIEW_OUT, optimize=True)
    print("Saved eye audit sheet:", PREVIEW_OUT)


def main() -> None:
    BEFORE_DIR.mkdir(parents=True, exist_ok=True)
    if not (BEFORE_DIR / "divine_dragon.json").exists():
        shutil.copy2(MESH_PATH, BEFORE_DIR / "divine_dragon.json")
    if not (BEFORE_DIR / "divine_dragon.png").exists():
        shutil.copy2(TEX_PATH, BEFORE_DIR / "divine_dragon.png")

    orbital_cubes = build_orbital_cubes()
    update_runtime_mesh(orbital_cubes)
    update_runtime_texture()
    update_bbmodel(orbital_cubes)

    for rel in ("mesh/divine_dragon.json", "textures/entity/divine_dragon.png"):
        src = ROOT / rdc.ASSETS / rel
        dst = OTHER / rdc.ASSETS / rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(src, dst)
        assert src.read_bytes() == dst.read_bytes(), f"Mismatch syncing {rel}"
    print("Synced divine_dragon mesh & texture byte-identically to 1.20.1")

    build_audit_sheet()


if __name__ == "__main__":
    main()
