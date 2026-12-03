"""
Exact Runtime Multi-View Textured Renderer for Yang Jian (mesh/yang_jian.json + textures/entity/yang_jian.png)

Used to freeze the baseline renders (before/) and strictly compare optimized candidates (after/)
with minecraft-modeling-item/scripts/compare_renders.py under identical camera, lighting, and background!
"""
from __future__ import annotations

import argparse
import json
import math
from pathlib import Path
from typing import Any

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
BG_COLOR = (32, 39, 49)


def rot_x(deg: float) -> np.ndarray:
    r = math.radians(deg)
    c, s = math.cos(r), math.sin(r)
    return np.array([[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]], dtype=np.float64)


def rot_y(deg: float) -> np.ndarray:
    r = math.radians(deg)
    c, s = math.cos(r), math.sin(r)
    return np.array([[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]], dtype=np.float64)


def rot_z(deg: float) -> np.ndarray:
    r = math.radians(deg)
    c, s = math.cos(r), math.sin(r)
    return np.array([[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]], dtype=np.float64)


def trans(x: float, y: float, z: float) -> np.ndarray:
    m = np.eye(4, dtype=np.float64)
    m[0, 3], m[1, 3], m[2, 3] = x, y, z
    return m


def extract_world_triangles(mesh_json: dict[str, Any]) -> tuple[np.ndarray, np.ndarray, np.ndarray]:
    """
    Reproduce exact BossGeoMesh rest-pose transforms in BB-up coordinates (+Y up, -Z front).
    Returns:
      tri_pos: (N, 3, 3) float64 world positions
      tri_uv:  (N, 3, 2) float64 normalized UVs [0..1]
      tri_nrm: (N, 3)    float64 world unit normals
    """
    pos_list = []
    uv_list = []
    nrm_list = []

    def walk(bone: dict[str, Any], parent_mat: np.ndarray) -> None:
        # In export_yang_jian_assets.py:
        #   pivot = [dx, -dy, dz], rotation = [-rx, ry, -rz], face verts = [x, -y, z]
        # In BossGeoMesh.transform:
        #   bone.pos = (-pivot[0], pivot[1], pivot[2]) -> wait, that's in MC flipped-Y model space.
        # In BB right-handed +Y-up space, convert() flipped Y, so undoing convert() recovers exact BB world coords:
        px, py, pz = bone["pivot"]
        rx, ry, rz = bone["rotation"]
        # Re-invert convert() back to BB +Y-up: pivot_bb = [px, -py, pz], rot_bb = [-rx, ry, -rz]
        # Note: in BossGeoMesh: T(pivot) * Rz(rz) * Ry(ry) * Rx(rx) in runtime space,
        # which under Y-flip S(1,-1,1) corresponds to:
        m_local = trans(px, py, pz) @ rot_z(rz) @ rot_y(ry) @ rot_x(rx)
        m = parent_mat @ m_local

        for face in bone["faces"]:
            vs = face["v"]
            pts = np.array([[v[0], v[1], v[2], 1.0] for v in vs], dtype=np.float64)
            wpts = (pts @ m.T)[:, :3]
            # Convert runtime -Y-up to +Y-up for intuitive camera coordinates
            wpts[:, 1] = -wpts[:, 1]
            uvs = np.array([[v[3], v[4]] for v in vs], dtype=np.float64)

            # Emit 1 triangle if degenerate quad (v[2] == v[3]), else 2 triangles
            is_tri = (vs[2][0] == vs[3][0] and vs[2][1] == vs[3][1] and vs[2][2] == vs[3][2])
            tri_indices = [(0, 1, 2)] if is_tri else [(0, 1, 2), (0, 2, 3)]
            for i0, i1, i2 in tri_indices:
                tp = wpts[[i0, i1, i2]]
                e1 = tp[1] - tp[0]
                e2 = tp[2] - tp[0]
                # Remember Y-flip flips winding, so cross(e2, e1) is outward normal in +Y-up!
                n = np.cross(e2, e1)
                nl = float(np.linalg.norm(n))
                if nl < 1e-9:
                    continue
                pos_list.append(tp)
                uv_list.append(uvs[[i0, i1, i2]])
                nrm_list.append(n / nl)

        for ch in bone["children"]:
            walk(ch, m)

    ident = np.eye(4, dtype=np.float64)
    for root in mesh_json["bones"]:
        walk(root, ident)

    return np.asarray(pos_list, dtype=np.float64), np.asarray(uv_list, dtype=np.float64), np.asarray(nrm_list, dtype=np.float64)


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
    """Exact z-buffered per-pixel nearest-neighbor textured orthographic rasterizer (vectorized numpy)."""
    eye = np.array(cam_pos, dtype=np.float64)
    tgt = np.array(target, dtype=np.float64)
    fwd = tgt - eye
    fwd /= np.linalg.norm(fwd)
    right = np.cross(fwd, np.array([0.0, 1.0, 0.0]))
    right /= np.linalg.norm(right)
    up = np.cross(right, fwd)

    # Light direction fixed in camera-relative studio rig so every side is cleanly illuminated
    light_dir = (-fwd * 0.65 + up * 0.58 - right * 0.38)
    light_dir /= np.linalg.norm(light_dir)

    # Backface cull: keep faces facing the camera (dot(n, fwd) < 0)
    # Note: BossGeoMesh renders entityCutoutNoCull / double-sided? Check backface sign gently:
    # Let's render with exact single-sided outward facing check AND fall back to abs normal lighting
    # Wait: Minecraft YangJian uses entityCutoutNoCull -> renders BOTH sides (double-sided)!
    # So we do NOT backface-cull, matching in-game RenderType.entityCutoutNoCull 100%!

    # Project all triangle vertices at once
    rel = tri_pos - eye  # (N, 3, 3)
    sx = np.einsum("ijk,k->ij", rel, right)
    sy = np.einsum("ijk,k->ij", rel, up)
    sz = np.einsum("ijk,k->ij", rel, fwd)

    scale = (height * 0.46) / ortho_half_h
    cx, cy = width * 0.5, height * 0.5
    px = cx + sx * scale
    py = cy - sy * scale

    # Lighting per triangle (two-sided lambert + hemisphere matching MC flat face shading)
    ndotl = np.abs(np.einsum("ij,j->i", tri_nrm, light_dir))
    hemi = 0.5 + 0.5 * np.clip(tri_nrm[:, 1], -1.0, 1.0)
    shades = np.clip(0.46 + 0.44 * ndotl + 0.14 * hemi, 0.25, 1.05)

    fb = np.empty((height, width, 3), dtype=np.uint8)
    fb[:, :] = BG_COLOR
    zbuf = np.full((height, width), np.inf, dtype=np.float64)
    th, tw, _ = tex_arr.shape

    # Rasterize triangles via vectorized bounding-box barycentric test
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

        z_sub[hit] = z_interp[hit]
        u = w0[hit] * tri_uv[i, 0, 0] + w1[hit] * tri_uv[i, 1, 0] + w2[hit] * tri_uv[i, 2, 0]
        v = w0[hit] * tri_uv[i, 0, 1] + w1[hit] * tri_uv[i, 1, 1] + w2[hit] * tri_uv[i, 2, 1]
        tx = np.clip((u * tw).astype(np.int32), 0, tw - 1)
        ty = np.clip((v * th).astype(np.int32), 0, th - 1)
        cols = np.clip(tex_arr[ty, tx] * shades[i], 0, 255).astype(np.uint8)
        fb_sub = fb[ya:yb + 1, xa:xb + 1]
        fb_sub[hit] = cols

    return Image.fromarray(fb, mode="RGB")


def render_all_views(mesh_path: Path, tex_path: Path, out_dir: Path, size: int = 512) -> dict[str, Path]:
    mesh_json = json.loads(mesh_path.read_text("utf-8"))
    tex_arr = np.asarray(Image.open(tex_path).convert("RGB"), dtype=np.float64)
    tri_pos, tri_uv, tri_nrm = extract_world_triangles(mesh_json)

    # Center camera around actual model bounding box
    all_pts = tri_pos.reshape(-1, 3)
    y_min, y_max = float(all_pts[:, 1].min()), float(all_pts[:, 1].max())
    y_mid = (y_min + y_max) * 0.5
    half_h = (y_max - y_min) * 0.54
    print(f"Loaded {mesh_path.name}: {len(tri_pos)} triangles, Y=[{y_min:.2f}, {y_max:.2f}]")

    views = [
        ("01_front",              (0, y_mid, -120),      (-3, y_mid, 0),    half_h),
        ("02_three_quarter",      (-82, y_mid + 12, -88), (-2, y_mid, 0),   half_h),
        ("03_right_side",         (-120, y_mid, 0),      (0, y_mid, 0),     half_h),
        ("04_left_side",          (120, y_mid, 0),       (0, y_mid, 0),     half_h),
        ("05_back",               (0, y_mid, 120),       (3, y_mid, 0),     half_h),
        ("06_back_three_quarter", (82, y_mid + 14, 88),  (2, y_mid, 0),     half_h),
        ("07_face_chest_closeup", (-18, 43.0, -75),      (0, 42.5, -1),     15.5),
        ("08_weapon_closeup",     (-15, 42.0, -75),      (-15.0, 42.0, 0),  34.0),
    ]

    out_dir.mkdir(parents=True, exist_ok=True)
    saved = {}
    for name, cam, tgt, hh in views:
        img = rasterize_view(tri_pos, tri_uv, tri_nrm, tex_arr, size, size, cam, tgt, hh)
        p = out_dir / f"{name}.png"
        img.save(p)
        saved[name] = p
    return saved


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--mesh", type=Path, default=ROOT / "src/main/resources/assets/myriad_calamity/mesh/yang_jian.json")
    ap.add_argument("--tex", type=Path, default=ROOT / "src/main/resources/assets/myriad_calamity/textures/entity/yang_jian.png")
    ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--size", type=int, default=512)
    args = ap.parse_args()
    render_all_views(args.mesh, args.tex, args.out, args.size)
    print(f"Saved 8 fixed views to {args.out}")


if __name__ == "__main__":
    main()
