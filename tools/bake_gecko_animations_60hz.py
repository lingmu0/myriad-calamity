"""Bake sparse linear GeckoLib .animation.json clips for Zomboss & Mutant bosses to smooth 60 Hz PCHIP tracks.

Uses tools/animation_baker.py (same shape-preserving cubic Hermite math used by Divine Dragon, Yang Jian,
Cogwork Dancer, and Celestial Champion):
  - Constant holds stay compact (2 keys).
  - Continuous full-turn spins (|delta| >= 359 deg) bake linearly at exact constant angular velocity.
  - 2-key non-spin transitions bake with smooth cubic ease-in-out (3u^2 - 2u^3).
  - 3+ key tracks bake with shape-preserving PCHIP cubic Hermite (zero overshoot, zero V-corner velocity jerk).
"""
from pathlib import Path
import json
import math
from animation_baker import bake

ROOT = Path(__file__).resolve().parents[1]
ANIM_DIR = ROOT / 'src/main/resources/assets/myriad_calamity/animations/entity'

TARGETS = [
    'zomboss_head',
    'zomboss_leg',
    'zomboss_rv',
    'zomboss_tombstone',
    'mutant_zombie',
    'mutant_skeleton',
]


def format_time_key(t):
    s = f'{round(float(t), 5):.5f}'.rstrip('0').rstrip('.')
    return s if s and s != '-0' else '0'


def parse_keyframe(raw):
    if isinstance(raw, dict):
        vec = raw.get('vector', raw.get('post', [0.0, 0.0, 0.0]))
        interp = raw.get('lerp_mode', 'linear')
        return [float(vec[0]), float(vec[1]), float(vec[2])], interp
    return [float(raw[0]), float(raw[1]), float(raw[2])], 'linear'


def bake_channel_60hz(channel, frames, is_loop, fps=60):
    if len(frames) <= 1:
        return [[frames[0][0], *frames[0][1]]] if frames else []

    t0, v0 = frames[0][0], frames[0][1]
    t1, v1 = frames[-1][0], frames[-1][1]
    span = t1 - t0
    if span <= 1e-6:
        return [[t0, *v0]]

    is_constant = all(
        all(abs(a - b) <= 1e-6 for a, b in zip(v0, vals))
        for _, vals, _ in frames[1:]
    )
    if is_constant:
        return [[t0, *v0], [t1, *v1]]

    is_full_spin = (channel == 'rotation') and any(abs(b - a) >= 359.0 for a, b in zip(v0, v1))
    endpoints_equal = all(abs(a - b) <= 1e-6 for a, b in zip(v0, v1))

    # Shift to local [0, span] so partial-span tracks (e.g. 0.5..1.3) keep exact holds outside [t0, t1]
    if len(frames) == 2 and not is_full_spin:
        local_times = sorted(set(
            [round(i / fps, 7) for i in range(math.floor(span * fps) + 1)]
            + [round(span, 7)]
        ))
        out = []
        for lt in local_times:
            u = max(0.0, min(1.0, lt / span))
            s = u * u * (3.0 - 2.0 * u)
            out.append([round(t0 + lt, 7)] + [v0[i] + (v1[i] - v0[i]) * s for i in range(3)])
        return out

    if is_full_spin and is_loop:
        local_keys = [{'time': round(t - t0, 7), 'values': list(vals), 'mode': 'linear'} for t, vals, _ in frames]
        baked = bake(local_keys, span, loop=False, fps=fps)
    else:
        local_keys = [
            {'time': round(t - t0, 7), 'values': list(vals), 'mode': 'step' if interp == 'step' else 'pchip'}
            for t, vals, interp in frames
        ]
        baked = bake(local_keys, span, loop=(is_loop and endpoints_equal), fps=fps)

    return [[round(t0 + row[0], 7), row[1], row[2], row[3]] for row in baked]


def bake_file(model_id):
    path = ANIM_DIR / f'{model_id}.animation.json'
    doc = json.loads(path.read_text('utf8'))
    total_tracks = 0
    for cname, clip in doc.get('animations', {}).items():
        is_loop = clip.get('loop') is True
        bones = clip.get('bones', {})
        for bname, chs in bones.items():
            for ch in ('position', 'rotation', 'scale'):
                if ch not in chs or not isinstance(chs[ch], dict):
                    continue
                frames = []
                for tk, raw in chs[ch].items():
                    vals, interp = parse_keyframe(raw)
                    frames.append((round(float(tk), 5), vals, interp))
                frames.sort(key=lambda item: item[0])
                dedup = []
                for t_val, vals, interp in frames:
                    if dedup and abs(t_val - dedup[-1][0]) < 1e-6:
                        dedup[-1] = (t_val, vals, interp)
                    else:
                        dedup.append((t_val, vals, interp))
                baked = bake_channel_60hz(ch, dedup, is_loop)
                track_map = {}
                for row in baked:
                    track_map[format_time_key(row[0])] = [round(row[1], 5), round(row[2], 5), round(row[3], 5)]
                chs[ch] = track_map
                total_tracks += 1
    path.write_text(json.dumps(doc, separators=(',', ':')), 'utf8')
    print(f'Baked {model_id:20s}: {len(doc["animations"]):2d} clips, {total_tracks:3d} tracks ({path.stat().st_size // 1024} KB)')


def main():
    for mid in TARGETS:
        bake_file(mid)


if __name__ == '__main__':
    main()
