"""Exact Textured Multi-View Renderer for Bedrock/GeckoLib Mutant Skeleton (.geo.json + .png)."""
from __future__ import annotations

import argparse
import json
import math
from pathlib import Path
from typing import Any

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
BG_COLOR = (28, 34, 44)

# Exact GeckoLib per-face UV corner order (matching build_mutant_skeleton_v2.py)
FACES = {
    "north": (2, 3, 1, 0),
    "east": (6, 2, 0, 4),
    "south": (7, 6, 4, 5),
    "west": (3, 7, 5, 1),
    "up": (6, 7, 3, 2),
    "down": (0, 1, 5, 4),
}
CORNER_OFFSETS = np.array(
    [(x, y, z) for z in (0, 1) for y in (0, 1) for x in (0, 1)], dtype=np.float64
)


def bb_rotation(angles: list[float] | tuple[float, float, float]) -> np.ndarray:
    """Bedrock/GeckoLib ZYX rotation matrix in model space (+Y up, -Z front)."""
    rx, ry, rz = np.radians(np.asarray(angles, dtype=np.float64) * (-1.0, 1.0, -1.0))
    cx, cy, cz = math.cos(rx), math.cos(ry), math.cos(rz)
    sx, sy, sz = math.sin(rx), math.sin(ry), math.sin(rz)
    return np.array([
        [cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx],
        [sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx],
        [-sy, cy * sx, cy * cx],
    ], dtype=np.float64)


def extract_geo_triangles(geo_json: dict[str, Any]) -> tuple[np.ndarray, np.ndarray, np.ndarray]:
    geom = geo_json["minecraft:geometry"][0]
    tw = float(geom["description"]["texture_width"])
    th = float(geom["description"]["texture_height"])

    bones_by_name = {b["name"]: b for b in geom["bones"]}
    world_mats: dict[str, np.ndarray] = {}

    def get_bone_mat(name: str) -> np.ndarray:
        if name in world_mats:
            return world_mats[name]
        b = bones_by_name[name]
        parent = b.get("parent")
        pmat = get_bone_mat(parent) if parent else np.eye(4, dtype=np.float64)
        rot = b.get("rotation")
        if rot and any(abs(v) > 1e-9 for v in rot):
            piv = np.asarray(b.get("pivot", [0, 0, 0]), dtype=np.float64)
            rm = np.eye(4, dtype=np.float64)
            rm[:3, :3] = bb_rotation(rot)
            t1 = np.eye(4, dtype=np.float64)
            t1[:3, 3] = piv
            t2 = np.eye(4, dtype=np.float64)
            t2[:3, 3] = -piv
            mat = pmat @ t1 @ rm @ t2
        else:
            mat = pmat
        world_mats[name] = mat
        return mat

    pos_list: list[np.ndarray] = []
    uv_list: list[np.ndarray] = []
    nrm_list: list[np.ndarray] = []

    for b in geom["bones"]:
        bmat = get_bone_mat(b["name"])
        for cube in b.get("cubes", []):
            origin = np.asarray(cube["origin"], dtype=np.float64)
            size = np.asarray(cube["size"], dtype=np.float64)
            inflate = float(cube.get("inflate", 0.0))
            if inflate != 0.0:
                origin = origin - inflate
                size = size + 2.0 * inflate
            corners = origin + CORNER_OFFSETS * size  # (8, 3)

            crot = cube.get("rotation")
            if crot and any(abs(v) > 1e-9 for v in crot):
                cpiv = np.asarray(cube.get("pivot", b.get("pivot", [0, 0, 0])), dtype=np.float64)
                rm = bb_rotation(crot)
                corners = (corners - cpiv) @ rm.T + cpiv

            # Apply bone world transform
            hom = np.hstack([corners, np.ones((8, 1), dtype=np.float64)])
            wcorners = (hom @ bmat.T)[:, :3]

            uv_dict = cube.get("uv", {})
            if not isinstance(uv_dict, dict):
                continue
            for face_name, idxs in FACES.items():
                fuv = uv_dict.get(face_name)
                if not fuv:
                    continue
                u0, v0 = fuv["uv"]
                du, dv = fuv["uv_size"]
                if du == 0 or dv == 0:
                    continue
                # Clamp tiny inset inside texel edge so nearest sampling stays crisp inside patch
                u_a, u_b = u0 / tw, (u0 + du) / tw
                v_a, v_b = v0 / th, (v0 + dv) / th
                # Corners: top-left, top-right, bottom-right, bottom-left
                fuvs = np.array([
                    [u_a, v_a],
                    [u_b, v_a],
                    [u_b, v_b],
                    [u_a, v_b],
                ], dtype=np.float64)
                fpts = wcorners[list(idxs)]
                for i0, i1, i2 in ((0, 1, 2), (0, 2, 3)):
                    tp = fpts[[i0, i1, i2]]
                    n = np.cross(tp[1] - tp[0], tp[2] - tp[0])
                    nl = float(np.linalg.norm(n))
                    if nl < 1e-9:
                        continue
                    pos_list.append(tp)
                    uv_list.append(fuvs[[i0, i1, i2]])
                    nrm_list.append(n / nl)

    return (
        np.asarray(pos_list, dtype=np.float64),
        np.asarray(uv_list, dtype=np.float64),
        np.asarray(nrm_list, dtype=np.float64),
    )


def rasterize_view(
    tri_pos: np.ndarray,
    tri_uv: np.ndarray,
    tri_nrm: np.ndarray,
    tex_arr: np.ndarray,
    width: int,
    height: int,
    cam_pos: tuple[float, float, float],
    target: tuple[float, float, float],
    ortho_half_h: float,
) -> Image.Image:
    eye = np.array(cam_pos, dtype=np.float64)
    tgt = np.array(target, dtype=np.float64)
    fwd = tgt - eye
    fwd /= np.linalg.norm(fwd)
    right = np.cross(fwd, np.array([0.0, 1.0, 0.0]))
    right /= np.linalg.norm(right)
    up = np.cross(right, fwd)

    light_dir = (-fwd * 0.62 + up * 0.56 - right * 0.42)
    light_dir /= np.linalg.norm(light_dir)

    rel = tri_pos - eye
    sx = np.einsum("ijk,k->ij", rel, right)
    sy = np.einsum("ijk,k->ij", rel, up)
    sz = np.einsum("ijk,k->ij", rel, fwd)

    scale = (height * 0.46) / ortho_half_h
    cx, cy = width * 0.5, height * 0.5
    px = cx + sx * scale
    py = cy - sy * scale

    ndotl = np.abs(np.einsum("ij,j->i", tri_nrm, light_dir))
    hemi = 0.5 + 0.5 * np.clip(tri_nrm[:, 1], -1.0, 1.0)
    shades = np.clip(0.45 + 0.45 * ndotl + 0.14 * hemi, 0.25, 1.04)

    fb = np.empty((height, width, 3), dtype=np.uint8)
    fb[:, :] = BG_COLOR
    zbuf = np.full((height, width), np.inf, dtype=np.float64)
    th, tw, _ = tex_arr.shape

    x_min = np.maximum(0, np.floor(px.min(axis=1)).astype(np.int32))
    x_max = np.minimum(width - 1, np.ceil(px.max(axis=1)).astype(np.int32))
    y_min = np.maximum(0, np.floor(py.min(axis=1)).astype(np.int32))
    y_max = np.minimum(height - 1, np.ceil(py.max(axis=1)).astype(np.int32))

    for i in range(len(tri_pos)):
        xa, xb = int(x_min[i]), int(x_max[i])
        ya, yb = int(y_min[i]), int(y_max[i])
        if xa > xb or ya > yb:
            continue
        x0, x1, x2 = px[i, 0], px[i, 1], px[i, 2]
        y0, y1, y2 = py[i, 0], py[i, 1], py[i, 2]
        denom = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
        if abs(denom) < 1e-7:
            continue
        inv_d = 1.0 / denom

        xs = np.arange(xa, xb + 1, dtype=np.float64) + 0.5
        ys = np.arange(ya, yb + 1, dtype=np.float64) + 0.5
        gx, gy = np.meshgrid(xs, ys)

        w0 = ((y1 - y2) * (gx - x2) + (x2 - x1) * (gy - y2)) * inv_d
        w1 = ((y2 - y0) * (gx - x2) + (x0 - x2) * (gy - y2)) * inv_d
        w2 = 1.0 - w0 - w1

        mask = (w0 >= -1e-4) & (w1 >= -1e-4) & (w2 >= -1e-4)
        if not mask.any():
            continue

        z_interp = w0 * sz[i, 0] + w1 * sz[i, 1] + w2 * sz[i, 2]
        z_sub = zbuf[ya:yb + 1, xa:xb + 1]
        hit = mask & (z_interp < z_sub)
        if not hit.any():
            continue

        u = w0[hit] * tri_uv[i, 0, 0] + w1[hit] * tri_uv[i, 1, 0] + w2[hit] * tri_uv[i, 2, 0]
        v = w0[hit] * tri_uv[i, 0, 1] + w1[hit] * tri_uv[i, 1, 1] + w2[hit] * tri_uv[i, 2, 1]
        tx = np.clip(np.floor(u * tw).astype(np.int32), 0, tw - 1)
        ty = np.clip(np.floor(v * th).astype(np.int32), 0, th - 1)
        rgba = tex_arr[ty, tx]
        # Skip transparent pixels
        opaque = rgba[:, 3] > 127
        if not opaque.any():
            continue
        hit_indices = np.argwhere(hit)[opaque]
        ys_o = hit_indices[:, 0]
        xs_o = hit_indices[:, 1]
        z_sub[ys_o, xs_o] = z_interp[hit][opaque]
        cols = np.clip(rgba[opaque, :3] * shades[i], 0, 255).astype(np.uint8)
        fb_sub = fb[ya:yb + 1, xa:xb + 1]
        fb_sub[ys_o, xs_o] = cols

    return Image.fromarray(fb, mode="RGB")


def render_views(geo_path: Path, tex_path: Path, out_dir: Path, sheet_path: Path | None = None, size: int = 440, title: str = "Mutant Skeleton") -> dict[str, Image.Image]:
    geo_json = json.loads(geo_path.read_text("utf-8"))
    tex_arr = np.asarray(Image.open(tex_path).convert("RGBA"), dtype=np.float64)
    tri_pos, tri_uv, tri_nrm = extract_geo_triangles(geo_json)

    all_pts = tri_pos.reshape(-1, 3)
    y_min, y_max = float(all_pts[:, 1].min()), float(all_pts[:, 1].max())
    y_mid = (y_min + y_max) * 0.5
    half_h = (y_max - y_min) * 0.56
    cube_count = sum(len(b.get("cubes", [])) for b in geo_json["minecraft:geometry"][0]["bones"])
    print(f"Loaded {geo_path.name}: {len(geo_json['minecraft:geometry'][0]['bones'])} bones, {cube_count} cubes, {len(tri_pos)} tris, Y=[{y_min:.2f}, {y_max:.2f}]")

    views = [
        ("01_front",        "Front",           (0, y_mid, -125),       (1, y_mid, 0),    half_h),
        ("02_3q_front",     "3/4 Front",       (-82, y_mid + 12, -96), (2, y_mid, -2),   half_h),
        ("03_right_side",   "Right (Bow)",     (125, y_mid, -6),       (6, y_mid, -5),   half_h),
        ("04_left_side",    "Left Side",       (-125, y_mid, 0),       (0, y_mid, 0),    half_h),
        ("05_back",         "Back",            (0, y_mid, 125),        (1, y_mid, 0),    half_h),
        ("06_3q_back",      "3/4 Back",        (84, y_mid + 14, 96),   (0, y_mid, 0),    half_h),
        ("07_head_chest",   "Head & Ribcage",  (-32, 47.0, -78),       (0, 46.5, -2),    17.0),
        ("08_crossbow",     "Crossbow & Arm",  (56, 36.0, -64),        (11.5, 25.0, -10), 17.5),
    ]

    out_dir.mkdir(parents=True, exist_ok=True)
    imgs: dict[str, Image.Image] = {}
    for key, label, cam, tgt, hh in views:
        img = rasterize_view(tri_pos, tri_uv, tri_nrm, tex_arr, size, size, cam, tgt, hh)
        img.save(out_dir / f"{key}.png")
        imgs[key] = img

    if sheet_path is not None:
        sheet_path.parent.mkdir(parents=True, exist_ok=True)
        cols, rows = 4, 2
        pad, header, cap_h = 14, 46, 26
        sheet = Image.new("RGB", (cols * size + (cols + 1) * pad, header + rows * (size + cap_h + pad) + pad), (15, 19, 26))
        draw = ImageDraw.Draw(sheet)
        try:
            f_title = ImageFont.truetype("segoeuib.ttf", 22)
            f_cap = ImageFont.truetype("segoeui.ttf", 14)
        except OSError:
            f_title = ImageFont.load_default()
            f_cap = f_title
        draw.text((pad, 10), f"{title}  ({cube_count} cubes, {len(tri_pos)//2} quads)", fill="#eef3fa", font=f_title)
        for idx, (key, label, *_rest) in enumerate(views):
            c = idx % cols
            r = idx // cols
            x = pad + c * (size + pad)
            y = header + r * (size + cap_h + pad)
            draw.text((x + 4, y + 4), label, fill="#cbd5e1", font=f_cap)
            sheet.paste(imgs[key], (x, y + cap_h))
        sheet.save(sheet_path)
        print(f"Saved sheet -> {sheet_path}")
    return imgs


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--geo", type=Path, default=ROOT / "src/main/resources/assets/myriad_calamity/geo/entity/mutant_skeleton.geo.json")
    ap.add_argument("--tex", type=Path, default=ROOT / "src/main/resources/assets/myriad_calamity/textures/entity/mutant_skeleton.png")
    ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--sheet", type=Path, default=None)
    ap.add_argument("--size", type=int, default=420)
    ap.add_argument("--title", type=str, default="Mutant Skeleton")
    args = ap.parse_args()
    render_views(args.geo, args.tex, args.out, args.sheet, args.size, args.title)


if __name__ == "__main__":
    main()
