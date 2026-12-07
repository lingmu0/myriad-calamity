"""Export all 8 v7 Cartoon-MC Celestial Champion .bbmodel projects into myriad_calamity 1.21.1 runtime assets.

Outputs per model:
  - src/main/resources/assets/myriad_calamity/mesh/<id>.json          (cuboid + mesh geometry, glow & translucent flags)
  - src/main/resources/assets/myriad_calamity/animations/entity/<id>.animation.json  (GeckoLib 1.8.0 animation tracks)
  - src/main/resources/assets/myriad_calamity/textures/entity/<id>.png               (128x128 cartoon-MC atlas)
"""
from pathlib import Path
from io import BytesIO
import base64
import json
import math
from PIL import Image
from animation_baker import bake

ROOT = Path(__file__).resolve().parents[1]
MODELING = ROOT / 'modeling'
ASSETS = ROOT / 'src/main/resources/assets/myriad_calamity'

MODELS = [
    'celestial_champion_p1',
    'celestial_champion_p2',
    'celestial_champion_p3',
    'celestial_spike',
    'celestial_trap',
    'celestial_gestalt',
    'celestial_gestalt_guard',
    'enlightened_crown',
]


def convert_vector(v):
    return [round(float(v[0]), 6), round(-float(v[1]), 6), round(float(v[2]), 6)]


def sub(a, b):
    return [a[i] - b[i] for i in range(3)]


def rotate(v, rotation):
    x, y, z = float(v[0]), float(v[1]), float(v[2])
    for axis, angle in enumerate(rotation):
        if not angle:
            continue
        a = math.radians(float(angle))
        c, s = math.cos(a), math.sin(a)
        if axis == 0:
            y, z = y * c - z * s, y * s + z * c
        elif axis == 1:
            x, z = x * c + z * s, -x * s + z * c
        else:
            x, y = x * c - y * s, x * s + y * c
    return [x, y, z]


def element_faces(element):
    etype = element['type']
    rot = element.get('rotation', [0, 0, 0])
    origin = element.get('origin', [0, 0, 0])
    if etype == 'mesh':
        verts = element['vertices']
        for face in element['faces'].values():
            vkeys = face['vertices']
            if len(vkeys) < 3:
                continue
            points = []
            for key in vkeys:
                v = rotate(verts[key], rot)
                points.append(([v[i] + origin[i] for i in range(3)], face['uv'][key]))
            yield points
    elif etype == 'cube':
        x0, y0, z0 = element['from']
        x1, y1, z1 = element['to']
        sides = {
            'north': [[x1, y0, z0], [x0, y0, z0], [x0, y1, z0], [x1, y1, z0]],
            'south': [[x0, y0, z1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1]],
            'west':  [[x0, y0, z0], [x0, y0, z1], [x0, y1, z1], [x0, y1, z0]],
            'east':  [[x1, y0, z1], [x1, y0, z0], [x1, y1, z0], [x1, y1, z1]],
            'up':    [[x0, y1, z1], [x1, y1, z1], [x1, y1, z0], [x0, y1, z0]],
            'down':  [[x0, y0, z0], [x1, y0, z0], [x1, y0, z1], [x0, y0, z1]],
        }
        for name, positions in sides.items():
            face = element['faces'][name]
            if face.get('texture') is None:
                continue
            u0, v0, u1, v1 = face['uv']
            uvs = [[u0, v1], [u1, v1], [u1, v0], [u0, v0]]
            shift = int(face.get('rotation', 0) / 90) % 4
            uvs = uvs[shift:] + uvs[:shift]
            points = []
            for pos, uv in zip(positions, uvs):
                v = rotate(sub(pos, origin), rot)
                points.append(([v[i] + origin[i] for i in range(3)], uv))
            yield points
    else:
        raise ValueError(f'Unsupported element type: {etype}')


def sample_uv_alpha(img, points, tex_w, tex_h):
    """Returns minimum alpha (0..255) sampled inside the face's UV region."""
    us = [p[1][0] for p in points]
    vs = [p[1][1] for p in points]
    cx = sum(us) / len(us)
    cy = sum(vs) / len(vs)
    px = max(0, min(img.width - 1, int(cx * img.width / tex_w)))
    py = max(0, min(img.height - 1, int(cy * img.height / tex_h)))
    return img.getpixel((px, py))[3]


def is_glow_face(element, points, tex_w, tex_h, is_translucent):
    if element.get('shade') is False:
        return True
    if is_translucent:
        return True
    # In our 128x128 Cartoon-MC atlas, Row 1 (y=16..32) is ALL crystal-clear moonglass & luminous cores,
    # and Row 2 has moonglassRidge [0..16], runeGlow [48..64], and coreHullCyan [96..112].
    if int(tex_w) == 128 and int(tex_h) == 128:
        cx = sum(p[1][0] for p in points) / len(points)
        cy = sum(p[1][1] for p in points) / len(points)
        if 16.0 <= cy < 32.0:
            return True
        if 32.0 <= cy < 48.0 and (cx < 16.0 or (48.0 <= cx < 64.0) or (96.0 <= cx < 112.0)):
            return True
    return False


def export_one(model_id):
    src = MODELING / f'{model_id}.bbmodel'
    if not src.is_file():
        raise FileNotFoundError(f'Missing source bbmodel: {src}')
    model = json.loads(src.read_text('utf8'))
    groups = {g['uuid']: g for g in model.get('groups', [])}
    elements = {e['uuid']: e for e in model.get('elements', [])}
    res = model.get('resolution', {})
    tex_w = float(res.get('width', 128))
    tex_h = float(res.get('height', 128))

    # Decode embedded texture PNG for both saving and exact alpha-translucent classification
    tex_entry = model['textures'][0]
    png_bytes = base64.b64decode(tex_entry['source'].split(',', 1)[1])
    img = Image.open(BytesIO(png_bytes)).convert('RGBA')
    tex_out = ASSETS / 'textures/entity' / f'{model_id}.png'
    tex_out.parent.mkdir(parents=True, exist_ok=True)
    tex_out.write_bytes(png_bytes)

    stats = {'faces': 0, 'glow': 0, 'translucent': 0, 'cubes': 0, 'meshes': 0}

    def build_node(entry, parent_origin):
        g = groups[entry['uuid']]
        origin = g.get('origin', [0, 0, 0])
        rot = g.get('rotation', [0, 0, 0])
        out = {
            'name': g['name'],
            'pivot': convert_vector(sub(origin, parent_origin)),
            'rotation': [round(-float(rot[0]), 6), round(float(rot[1]), 6), round(-float(rot[2]), 6)],
            'faces': [],
            'children': [],
        }
        for child in entry.get('children', []):
            if isinstance(child, dict):
                out['children'].append(build_node(child, origin))
                continue
            element = elements[child]
            if element['type'] == 'cube':
                stats['cubes'] += 1
            elif element['type'] == 'mesh':
                stats['meshes'] += 1
            for points in element_faces(element):
                if len(points) not in (3, 4):
                    raise ValueError(f'{model_id}/{element["name"]}: non-tri/quad polygon with {len(points)} verts')
                vertices = [
                    convert_vector(sub(pos, origin)) + [round(uv[0] / tex_w, 7), round(uv[1] / tex_h, 7)]
                    for pos, uv in reversed(points)
                ]
                a = sub(vertices[1], vertices[0])
                b = sub(vertices[2], vertices[0])
                normal = [
                    a[1] * b[2] - a[2] * b[1],
                    a[2] * b[0] - a[0] * b[2],
                    a[0] * b[1] - a[1] * b[0],
                ]
                length = math.sqrt(sum(v * v for v in normal))
                if length < 1e-7:
                    continue
                normal = [round(v / length, 6) for v in normal]
                if len(vertices) == 3:
                    vertices.append(vertices[-1])
                alpha = sample_uv_alpha(img, points, tex_w, tex_h)
                translucent = alpha < 245
                glow = is_glow_face(element, points, tex_w, tex_h, translucent)
                face_obj = {'v': vertices, 'n': normal}
                if glow:
                    face_obj['glow'] = True
                    stats['glow'] += 1
                if translucent:
                    face_obj['translucent'] = True
                    stats['translucent'] += 1
                out['faces'].append(face_obj)
                stats['faces'] += 1
        return out

    mesh_out = {
        'format': 1,
        'source': f'{model_id}.bbmodel',
        'texture_size': [int(tex_w), int(tex_h)],
        'bones': [build_node(n, [0, 0, 0]) for n in model['outliner']],
    }
    mesh_path = ASSETS / 'mesh' / f'{model_id}.json'
    mesh_path.parent.mkdir(parents=True, exist_ok=True)
    mesh_path.write_text(json.dumps(mesh_out, separators=(',', ':')), 'utf8')

    # Export standard GeckoLib 1.8.0 animation JSON baked to smooth 60 Hz tracks
    # (matching DivineDragon / YangJian / CogworkDancer using animation_baker.py PCHIP curves):
    #   position: [-px, -py,  pz]
    #   rotation: [+rx, -ry, -rz]
    #   scale:    [ sx,  sy,  sz]
    animations_out = {}
    for clip in model.get('animations', []):
        clip_name = clip['name'].removeprefix('animation.')
        is_loop = clip.get('loop') == 'loop'
        clip_len = round(float(clip.get('length', 1.0)), 5)
        bones_out = {}
        for uid, animator in clip.get('animators', {}).items():
            if uid not in groups:
                continue
            bone_name = groups[uid]['name']
            channels = {}
            for kf in animator.get('keyframes', []):
                ch = kf['channel']
                if ch not in ('position', 'rotation', 'scale'):
                    continue
                pt = kf['data_points'][0]
                default = 1.0 if ch == 'scale' else 0.0
                vals = [float(pt.get(axis, default)) for axis in 'xyz']
                if ch == 'position':
                    vals = [-vals[0], -vals[1], vals[2]]
                elif ch == 'rotation':
                    vals = [vals[0], -vals[1], -vals[2]]
                t_val = round(float(kf['time']), 5)
                channels.setdefault(ch, []).append((t_val, vals, kf.get('interpolation', 'linear')))
            bone_tracks = {}
            for ch, frames in channels.items():
                frames.sort(key=lambda item: item[0])
                # Deduplicate identical timestamps (keep last authored value at same timestamp)
                dedup = []
                for t_val, vals, interp in frames:
                    if dedup and abs(t_val - dedup[-1][0]) < 1e-6:
                        dedup[-1] = (t_val, vals, interp)
                    else:
                        dedup.append((t_val, vals, interp))
                baked_samples = bake_channel_60hz(ch, dedup, clip_len, is_loop)
                track_map = {}
                for row in baked_samples:
                    t_key = format_time_key(row[0])
                    track_map[t_key] = [round(row[1], 5), round(row[2], 5), round(row[3], 5)]
                bone_tracks[ch] = track_map
            if bone_tracks:
                bones_out[bone_name] = bone_tracks
        animations_out[clip_name] = {
            'loop': is_loop,
            'animation_length': clip_len,
            'bones': bones_out,
        }

    anim_doc = {
        'format_version': '1.8.0',
        'animations': animations_out,
    }
    anim_path = ASSETS / 'animations/entity' / f'{model_id}.animation.json'
    anim_path.parent.mkdir(parents=True, exist_ok=True)
    # Compact single-line keyframe vectors keep 60 Hz JSON fast for GeckoLib to load & parse
    anim_path.write_text(json.dumps(anim_doc, separators=(',', ':')), 'utf8')

    print(
        f'Exported {model_id:24s}: {stats["cubes"]:2d} cubes, {stats["meshes"]:2d} meshes, '
        f'{stats["faces"]:3d} faces (glow={stats["glow"]:3d}, trans={stats["translucent"]:3d}), '
        f'{len(animations_out):2d} anims'
    )


def format_time_key(t):
    s = f'{round(float(t), 5):.5f}'.rstrip('0').rstrip('.')
    return s if s and s != '-0' else '0'


def bake_channel_60hz(channel, frames, clip_len, is_loop, fps=60):
    """Bakes a sparse Blockbench channel to smooth 60 Hz keyframes:
      - Constant holds stay compact (2 keys) with exact constant pose.
      - Looping 360-deg continuous spins bake at exact constant angular velocity (linear).
      - 2-key windups/transitions bake with smooth cubic Hermite ease-in-out (3u^2 - 2u^3).
      - All 3+ key oscillating/combat tracks bake with shape-preserving PCHIP cubic Hermite curves.
    """
    if len(frames) <= 1:
        return [[frames[0][0], *frames[0][1]]] if frames else []

    v0 = frames[0][1]
    v1 = frames[-1][1]
    is_constant = all(
        all(abs(a - b) <= 1e-6 for a, b in zip(v0, vals))
        for _, vals, _ in frames[1:]
    )
    if is_constant:
        return [[frames[0][0], *v0], [frames[-1][0], *v1]]

    is_full_spin = (channel == 'rotation') and any(abs(b - a) >= 359.0 for a, b in zip(v0, v1))
    endpoints_equal = all(abs(a - b) <= 1e-6 for a, b in zip(v0, v1))

    # 2-keyframe non-spin windups/transitions -> smooth cubic ease-in-out at 60 Hz
    if len(frames) == 2 and not is_full_spin:
        t0, t1 = frames[0][0], frames[1][0]
        span = max(1e-6, t1 - t0)
        times = sorted(set(
            [round(i / fps, 7) for i in range(math.floor(clip_len * fps) + 1)]
            + [clip_len, t0, t1]
        ))
        out = []
        for t in times:
            u = max(0.0, min(1.0, (t - t0) / span))
            s = u * u * (3.0 - 2.0 * u)
            out.append([round(t, 7)] + [v0[i] + (v1[i] - v0[i]) * s for i in range(3)])
        return out

    # Looping 360-deg spin -> exact constant angular velocity (linear) at 60 Hz
    if is_full_spin and is_loop:
        keys = [{'time': t, 'values': list(vals), 'mode': 'linear'} for t, vals, _ in frames]
        return bake(keys, clip_len, loop=False, fps=fps)

    # All other 3+ keyframe clips -> shape-preserving PCHIP cubic Hermite at 60 Hz
    # (note: for non-looping spin+tilt like P3 death, PCHIP preserves exact linear slope on constant-rate spin axis!)
    keys = [
        {'time': t, 'values': list(vals), 'mode': 'step' if interp == 'step' else 'pchip'}
        for t, vals, interp in frames
    ]
    use_loop = is_loop and endpoints_equal
    return bake(keys, clip_len, loop=use_loop, fps=fps)


def main():
    for mid in MODELS:
        export_one(mid)


if __name__ == '__main__':
    main()
