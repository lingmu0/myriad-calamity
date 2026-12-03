"""Author the Divine Dragon's two fall clips, bake anchors, and render a mesh audit."""

import argparse
import json
import re
import subprocess
from pathlib import Path

import numpy as np
from scipy.interpolate import CubicSpline
from scipy.spatial.transform import Rotation


ROOT = Path(__file__).resolve().parents[1]
RESOURCES = Path("src/main/resources")
ASSETS = RESOURCES / "assets/myriad_calamity"
ANIMATION = ASSETS / "boss_animations/divine_dragon.json"
HITBOXES = RESOURCES / "data/myriad_calamity/divine_dragon_hitboxes.json"
MESH = ASSETS / "mesh/divine_dragon.json"
MODEL_SCALE = 2.25
ARENA_FLOOR = -21.0
CLEARANCE_LIMIT = -20.95
# LivingEntityRenderer flips X/Y, scales, and translates by -1.501.
# At body yaw zero its preceding 180-degree yaw therefore flips Y/Z in world space.
WORLD_AXES = np.diag([1.0, -1.0, -1.0])
PIXEL = MODEL_SCALE / 16
MODEL_ORIGIN = np.array([0.0, (1.501 - 1.5) * MODEL_SCALE, 0.0])
CHANNELS = ("position", "rotation", "scale")
FPS = 60
NECK = tuple(f"neck_{i}" for i in range(1, 37))
REST_TIMES = {"stagger_collapse": 1.30, "death_dissolve": 3.60}
ANCHORS = (
    ("head", (0, 0, -28.8)),
    ("neck_15", (0, 0, 0)),
    ("body_21", (0, 0, 0)),
    ("body_11", (0, 0, 0)),
    ("body_4", (0, 0, 0)),
    ("seven_branched_sword", (0, -120, 0)),
    ("head", (0, 9.6, -73.6)),
)


def interpolate(clip, bone, channel, times):
    keys = clip["bones"].get(bone, {}).get(channel)
    if not keys:
        return np.full((len(times), 3), float(channel == "scale"))
    keys = np.asarray(keys)
    return np.stack([np.interp(times, keys[:, 0], keys[:, i]) for i in (1, 2, 3)], axis=-1)


class Rig:
    def __init__(self, mesh):
        self.bones = {}
        self.parents = {}

        def visit(bone, parent):
            self.bones[bone["name"]] = bone
            self.parents[bone["name"]] = parent
            for child in bone["children"]:
                visit(child, bone["name"])

        for root in mesh["bones"]:
            visit(root, None)
        self.names = list(self.bones)
        self.indices = {name: i for i, name in enumerate(self.names)}
        self.parent_indices = [self.indices.get(self.parents[name], -1) for name in self.names]
        self.pivots = np.array([b["pivot"] for b in self.bones.values()])
        self.base_rotations = np.array([b["rotation"] for b in self.bones.values()])
        self.vertices = {}
        for name, bone in self.bones.items():
            if bone["faces"]:
                vertices = [v[:3] for face in bone["faces"] for v in face["v"]]
                self.vertices[name] = np.unique(vertices, axis=0)

    def sample(self, clip, times):
        return np.array([[interpolate(clip, name, channel, times) for name in self.names]
                         for channel in CHANNELS]).transpose(0, 2, 1, 3)

    def fk(self, pose):
        # BossGeoMesh and GeckoLib cancel the X translation negation. GeoBone has
        # a zero internal pivot, so local = T(pivot + position) Rz Ry Rx S.
        position, rotation, scale = pose
        shape = rotation.shape[:-1]
        matrices = Rotation.from_euler(
            "xyz", (self.base_rotations + rotation).reshape(-1, 3), degrees=True
        ).as_matrix().reshape(*shape, 3, 3) * scale[..., None, :]
        origins = (self.pivots + position) * PIXEL
        for i, parent in enumerate(self.parent_indices):
            if parent == -1:
                continue
            origins[..., i, :] = (matrices[..., parent, :, :] @ origins[..., i, :, None])[..., 0]
            origins[..., i, :] += origins[..., parent, :]
            matrices[..., i, :, :] = matrices[..., parent, :, :] @ matrices[..., i, :, :]
        return origins @ WORLD_AXES + MODEL_ORIGIN, WORLD_AXES @ matrices

    def point(self, fk, name, point):
        i = self.indices[name]
        origins, matrices = fk
        return origins[..., i, :] + (matrices[..., i, :, :] @ (np.asarray(point) * PIXEL))

    def lowest(self, fk):
        origins, matrices = fk
        result = {}
        for name, verts in self.vertices.items():
            i = self.indices[name]
            heights = origins[..., i, 1, None] + matrices[..., i, 1, :] @ (verts.T * PIXEL)
            result[name] = heights.min(axis=-1)
        return result

    def anchors(self, fk):
        return np.stack([self.point(fk, name, point) for name, point in ANCHORS], axis=-2)


def verify_idle(rig, idle, track):
    baked = np.array(track["frames"])
    times = np.minimum(np.arange(len(baked)) / track["hz"], track["length"])
    calculated = rig.anchors(rig.fk(rig.sample(idle, times)))
    error = np.linalg.norm(calculated - baked, axis=-1).max()
    if error >= 0.2:
        raise ValueError(f"Idle anchor error {error:.3f} blocks exceeds 0.2")
    print(f"Idle FK maximum anchor error: {error:.3f} blocks across {len(times)} frames")


def unit(vector):
    return vector / np.linalg.norm(vector)


def aim(rotation, local_axis, direction):
    """Swing a joint's existing frame so its next bone follows the chosen direction."""
    current = rotation @ unit(local_axis)
    target = unit(direction)
    cross = np.cross(current, target)
    angle = np.arctan2(np.linalg.norm(cross), np.dot(current, target))
    return Rotation.from_rotvec(cross * (angle / max(np.linalg.norm(cross), 1e-10))).as_matrix() @ rotation


def frame(forward, dorsal):
    """Construct a right-handed frame with column 1 along the joint and 2 along its back."""
    forward = unit(forward)
    right = unit(np.cross(forward, dorsal))
    return np.stack((right, forward, np.cross(right, forward)), axis=1)


def rest_pose(rig, idle_pose, dying):
    pose = idle_pose.copy()
    index = rig.indices

    # The tail stays rooted. Spread the bow and lateral roll across the body
    # so the chest lowers without hinging sharply into the pedestal.
    for i in range(5, 22):
        name = "chest" if i == 18 else f"body_{i}"
        u = (i - 4) / 17
        pose[1, index[name]] += (
            2.85 * np.sin(np.pi * u) - 1.3 * u,
            -0.55 * np.sin(np.pi * u),
            (1.20 if dying else 0.90) * np.sin(np.pi * u),
        )

    def world():
        return rig.fk(pose)

    def orient(name, basis):
        i = index[name]
        parent = rig.parent_indices[i]
        local = world()[1][parent].T @ basis
        angles = Rotation.from_matrix(local).as_euler("xyz", degrees=True) - rig.base_rotations[i]
        pose[1, i] = idle_pose[1, i] + (angles - idle_pose[1, i] + 180) % 360 - 180

    def translate(name, location):
        i = index[name]
        parent = rig.parent_indices[i]
        origins, matrices = world()
        pose[0, i] = matrices[parent].T @ (location - origins[parent]) / PIXEL - rig.pivots[i]

    # Guide the neck along a continuous serpentine curve down onto the cloud floor (Y = -21.0)
    # so the jaw, lower neck, and blade rest solidly ON TOP of the arena surface without floating or sinking.
    origins, matrices = world()
    start = origins[index["neck_1"]]
    start_direction = unit(matrices[index["body_21"]] @ rig.pivots[index["neck_1"]])
    head_forward = unit([0.10, -0.05, 1.0] if dying else [0.16, -0.04, 1.0])
    if dying:
        points = [start, (10, 13, 30), (21, 7, 36), (25, -4, 41),
                  (19, -13.8, 46), (10, -17.0, 51), (5, -17.25, 58)]
    else:
        points = [start, (10, 14, 28), (20, 9, 34), (24, -2, 39),
                  (18, -13.0, 43), (9, -17.45, 46.5), (5, -17.80, 52)]
    parameters = np.r_[0, np.cumsum(np.linalg.norm(np.diff(points, axis=0), axis=1))]
    curve = CubicSpline(parameters, points, bc_type=((1, start_direction), (1, head_forward)))
    dense = np.linspace(0, parameters[-1], 501)
    arclength = np.r_[0, np.cumsum(np.linalg.norm(np.diff(curve(dense), axis=0), axis=1))]
    chain = (*NECK, "head")
    lengths = np.linalg.norm(rig.pivots[[index[name] for name in chain[1:]]], axis=1)
    arc_samples = np.r_[0, np.cumsum(lengths)]
    samples = np.interp(arc_samples * arclength[-1] / arc_samples[-1], arclength, dense)
    positions = curve(samples)
    for i, name in enumerate(NECK):
        next_pivot = rig.pivots[index[chain[i + 1]]]
        forward = positions[i + 1] - positions[i]
        roll = np.deg2rad((12 if dying else 7) * np.sin(np.pi * i / len(NECK)))
        dorsal = Rotation.from_rotvec(unit(forward) * roll).apply([0, 1, 0])
        orient(name, frame(forward, dorsal) @ frame(next_pivot, [0, 0, -1]).T)
        translate(chain[i + 1], positions[i + 1])

    # Model -Z points down the snout. Rest the chin nearly level right onto the cloud floor
    # with a gentle sideways slump on death so the jaw settles flat and natural.
    head_down = Rotation.from_rotvec(head_forward * np.deg2rad(18 if dying else 6)).apply([0, -1, 0])
    orient("head", frame(-head_forward, head_down)[:, [0, 2, 1]] * np.array([-1, 1, 1]))
    pose[1, index["jaw"], 0] += 11 if dying else 9
    for name in rig.names:
        if name.startswith(("mane_cheek_", "mane_jaw_")):
            pose[1, index[name], 0] += 66 if dying else 62
        elif name.startswith(("mane_temple_", "mane_crown_")):
            pose[1, index[name], 0] += 36
        elif name.startswith("neck_ribbon_"):
            pose[1, index[name], 0] -= 14

    # Lower the intact Seven-Branched Sword with the arm so the jade blade rests diagonally
    # right on top of the cloud floor (Y ≈ -20.85..-20.45) instead of hovering mid-air.
    for name, child, direction in (
        ("right_collarbone", "right_arm", (-0.95, -0.45, 0.35)),
        ("right_arm", "right_forearm", (-0.50, -0.98, 0.32)),
        ("right_forearm", "right_hand", (-0.36, -1.00, 0.45) if dying else (-0.32, -0.98, 0.62)),
    ):
        orient(name, aim(world()[1][index[name]], rig.pivots[index[child]], direction))
    blade = unit([-0.92, -0.164, 0.32] if dying else [-0.86, -0.184, 0.48])
    blade_normal = Rotation.from_rotvec(blade * np.deg2rad(-14 if dying else -18)).apply([0, 1, 0])
    sword_base = Rotation.from_euler("xyz", rig.base_rotations[index["seven_branched_sword"]], degrees=True)
    orient("right_hand", frame(-blade, blade_normal) @ sword_base.as_matrix().T)
    return pose


def ease(start, end, times):
    u = np.clip((times - start) / (end - start), 0, 1)
    return u ** 3 * (10 + u * (-15 + u * 6))


def closest_euler(matrices, initial):
    result = Rotation.from_matrix(matrices).as_euler("xyz", degrees=True)
    previous = initial
    for i, principal in enumerate(result):
        alternate = [principal[0] + 180, 180 - principal[1], principal[2] + 180]
        candidates = previous + (np.array([principal, alternate]) - previous + 180) % 360 - 180
        previous = candidates[np.argmin(np.linalg.norm(candidates - previous, axis=-1))]
        result[i] = previous
    return result


def turn(start, end, weight):
    first, last = Rotation.from_matrix(start), Rotation.from_matrix(end)
    delta = (first.inv() * last).as_rotvec()
    return (first * Rotation.from_rotvec(weight[..., None] * delta)).as_matrix()


def guide_head(rig, pose, idle_pose, target, weight, bow, recoil):
    """Keep the unfurl from overshooting the grounded weakpoint or tucking into the crown."""
    initial = rig.fk(idle_pose)
    final = rig.fk(target)
    origins, orientations = rig.fk(pose)
    neck = [rig.indices[name] for name in (*NECK, "head")]
    head = neck[-1]
    travel = bow[:, None] * (final[0][head] - initial[0][head])
    travel += (np.sin(np.pi * bow) ** 2)[:, None] * np.array([3, 2, 5])
    travel += recoil[:, None] * np.array([-3, 10, -12])
    correction = initial[0][head] + travel - origins[:, head]
    progress = np.linspace(0, 1, len(neck))
    # Spread the correction along the serpentine body and ease out near the skull.
    distribute = progress + 0.7 * progress * (1 - progress) * (2 * progress - 1)
    positions = origins[:, neck] + correction[:, None] * distribute[None, :, None]
    for j, i in enumerate(neck):
        parent = rig.parent_indices[i]
        if j:
            displacement = positions[:, j] - positions[:, j - 1]
            parent_matrix = orientations[:, parent].transpose(0, 2, 1)
            pose[0, :, i] = (parent_matrix @ displacement[..., None])[..., 0] / PIXEL - rig.pivots[i]
        if i == head:
            orientations[:, i] = turn(initial[1][i], final[1][i], weight)
        else:
            before = origins[:, neck[j + 1]] - origins[:, i]
            after = positions[:, j + 1] - positions[:, j]
            cross = np.cross(before, after)
            magnitude = np.linalg.norm(cross, axis=1)
            angle = np.arctan2(magnitude, np.sum(before * after, axis=1))
            swing = Rotation.from_rotvec(cross * (angle / np.maximum(magnitude, 1e-10))[:, None])
            orientations[:, i] = swing.as_matrix() @ orientations[:, i]
        local = orientations[:, parent].transpose(0, 2, 1) @ orientations[:, i]
        pose[1, :, i] = closest_euler(local, rig.base_rotations[i] + idle_pose[1, i]) - rig.base_rotations[i]


def clear_ribbons(rig, pose):
    """Smoothly drape loose neck ribbons and mane wisps horizontally across the cloud floor
    so they rest gracefully above Y = -20.90 without piercing underground or propping the head up."""
    names = [name for name in rig.names if name.startswith(("neck_ribbon_", "mane_"))]
    floor_guard = ARENA_FLOOR + 0.14  # -20.86 (strictly above ARENA_FLOOR = -21.0)
    for _ in range(4):
        fk = rig.fk(pose)
        origins, matrices = fk
        changed = False
        for name in names:
            if name not in rig.vertices:
                continue
            i = rig.indices[name]
            vertices = rig.vertices[name] * PIXEL
            points = origins[:, i, None] + vertices @ matrices[:, i].transpose(0, 2, 1)
            need = points[..., 1].min(axis=1)
            active = need < floor_guard
            if not np.any(active):
                continue
            changed = True
            # Pivot the lowest protruding tip upward toward the horizontal floor plane
            # around a horizontal axis perpendicular to the ribbon's vector.
            low_idx = np.argmin(points[active, :, 1], axis=1)
            tip_local = vertices[low_idx]  # (N_act, 3)
            tip_world = np.einsum("nij,nj->ni", matrices[active, i], tip_local)
            tip_len = np.maximum(np.linalg.norm(tip_world, axis=1), 0.25)
            axis = np.cross(tip_world, np.array([0.0, 1.0, 0.0]))
            anorm = np.linalg.norm(axis, axis=1)
            degenerate = anorm < 1e-5
            if np.any(degenerate):
                axis[degenerate] = np.array([1.0, 0.0, 0.0])
                anorm[degenerate] = 1.0
            axis /= anorm[:, None]
            deficit = floor_guard - need[active]
            # Exact small-angle arc + slight cushion so the tip drapes cleanly on top of the floor
            amount = np.minimum(1.35, np.arcsin(np.clip(deficit / tip_len, 0.0, 0.96)) + 0.04)
            adjusted = Rotation.from_rotvec(axis * amount[:, None]).as_matrix() @ matrices[active, i]
            parent = matrices[active, rig.parent_indices[i]].transpose(0, 2, 1)
            local = Rotation.from_matrix(parent @ adjusted).as_euler("xyz", degrees=True) - rig.base_rotations[i]
            initial = pose[1, active, i]
            pose[1, active, i] = initial + (local - initial + 180) % 360 - 180
        if not changed:
            break


def clear_pedestal(rig, pose, weight):
    """Curl the tail base back over the pedestal as the upper body bows out."""
    # The stock idle pose has a tail planted inside the pedestal. Ease out of
    # that attachment, keeping the offset local to the first seven joints.
    offsets = [(6.40, -8.3), (4.78, -6.7), (3.74, -5.1), (1.98, -3.4),
               (0.94, -1.8), (1.17, -0.35), (0.52, 0.0), (0.0, 0.0)]
    previous = np.zeros(3)
    _, matrices = rig.fk(pose)
    for i, (up, back) in enumerate(offsets):
        current = np.array([0.0, up, back])
        index = rig.indices[f"body_{i}"]
        parent = rig.parent_indices[index]
        local = matrices[:, parent].transpose(0, 2, 1) @ (current - previous)
        pose[0, :, index] += weight[:, None] * local / PIXEL
        previous = current


def sculpt(rig, idle, name, original):
    dying = name == "death_dissolve"
    length = original["length"]
    times = np.arange(round(length * FPS) + 1) / FPS
    idle_pose = rig.sample(idle, [0.0])[:, 0]
    target = rest_pose(rig, idle_pose, dying)
    if dying:
        bow = ease(0.86, 3.6, times)
        recoil = 0.12 * (ease(0, 0.54, times) - ease(0.54, 1.4, times))
    else:
        bow = ease(0.13, 1.15, times) * (1 - ease(2.30, length, times))
        recoil = 0.07 * (ease(0, 0.16, times) - ease(0.16, 0.42, times))
    weight = bow - recoil
    pose = idle_pose[:, None] + weight[None, :, None, None] * (target - idle_pose)[:, None]
    for i, name in enumerate(rig.names):
        # Match the endpoint matrices with shortest-arc rotation and keep the
        # Euler conversion continuous before serializing the runtime tracks.
        base = rig.base_rotations[i]
        angles = np.array([idle_pose[1, i], target[1, i]]) + base
        first, last = Rotation.from_euler("xyz", angles, degrees=True).as_matrix()
        pose[1, :, i] = closest_euler(turn(first, last, weight), angles[0]) - base
    guide_head(rig, pose, idle_pose, target, weight, bow, recoil)
    clear_pedestal(rig, pose, ease(0, 0.46, times) * (1 - ease(3.85, length, times)) if not dying
                   else ease(0, 0.85, times))
    # Idle-relative tremor, animated panting around the stagger hold, and a
    # single parting exhale during the dissolve (strictly upward-safe so chin never clips floor!).
    if dying:
        breath = ease(3.60, 4.25, times) - ease(4.25, 5.55, times)
        pose[1, :, rig.indices["jaw"], 0] -= 1.6 * breath
        pose[1, :, rig.indices["head"], 0] -= 0.9 * breath
    else:
        breath = np.sin((times - 1.15) * 6.5) * ease(1.05, 1.3, times) * (1 - ease(2.1, 2.3, times))
        # Positive-only chest/head rise on breath so jaw rests on floor at trough and breathes upward!
        up_breath = 0.5 * (1.0 - breath) * ease(1.05, 1.3, times) * (1 - ease(2.1, 2.3, times))
        pose[1, :, rig.indices["jaw"], 0] -= 2.2 * up_breath
        pose[1, :, rig.indices["head"], 0] -= 1.2 * up_breath
    for name, index in rig.indices.items():
        if name.startswith(("neck_ribbon_", "mane_")):
            pose[1, :, index, 2] += 1.3 * breath
    clear_ribbons(rig, pose)
    pose[:, 0] = idle_pose
    if not dying:
        pose[:, -1] = idle_pose

    bones = {}
    for i, name in enumerate(rig.names):
        channels = {}
        for channel, values in zip(CHANNELS, pose[:, :, i]):
            default = 1.0 if channel == "scale" else 0.0
            if np.allclose(values, default):
                continue
            rounded = values.round(4)
            if np.all(rounded == rounded[0]):
                channels[channel] = [[0.0, *rounded[0].tolist()]]
            else:
                channels[channel] = np.column_stack((times.round(4), rounded)).tolist()
        if channels:
            bones[name] = channels
    return {**original, "source_sekiro_clip": idle["source_sekiro_clip"], "bones": bones}


def validate_clip(rig, idle, name, clip):
    # Include the actual serialized key times, their midpoints, and quarter-frame
    # interpolation samples. Every exported vertex is checked, including shells.
    all_keys = np.array(sorted({key[0] for channels in clip["bones"].values()
                                for keys in channels.values() for key in keys}))
    dense = np.linspace(0, clip["length"], round(clip["length"] * FPS * 4) + 1)
    times = np.unique(np.r_[dense, all_keys, (all_keys[1:] + all_keys[:-1]) / 2])
    pose = rig.sample(clip, times)
    idle_pose = rig.sample(idle, [0.0])[:, 0]
    if not np.array_equal(pose[:, 0], idle_pose):
        raise ValueError(f"{name} must start at idle")
    if name == "stagger_collapse" and not np.array_equal(pose[:, -1], idle_pose):
        raise ValueError(f"{name} must recover to idle")

    fk = rig.fk(pose)
    lowest = rig.lowest(fk)
    bone = min(lowest, key=lambda key: lowest[key].min())
    frame = lowest[bone].argmin()
    floor = lowest[bone][frame]
    if floor < CLEARANCE_LIMIT:
        raise ValueError(f"{name}: {bone} descends to {floor:.3f} at {times[frame]:.4f}s")

    anchors = rig.anchors(fk)
    pedestal = anchors[:, 2:5, 1].min(axis=0)
    if np.any(pedestal < [6.5, 6.0, 3.5]):
        raise ValueError(f"{name}: chest/mid/lower anchor heights {pedestal} breach the pedestal margin")
    hold = np.argmin(abs(times - REST_TIMES[name]))
    head = anchors[hold, 0]
    jaw_min = float(lowest["jaw"][hold])
    sword_min = float(lowest["seven_branched_sword"][hold])
    radius = np.hypot(head[0], head[2])
    if not -19.0 <= head[1] <= -16.0 or (name == "stagger_collapse" and not 48 <= radius <= 62):
        raise ValueError(f"{name}: the resting head is at Y={head[1]:.3f}, r={radius:.3f}")
    if jaw_min > ARENA_FLOOR + 0.85:
        raise ValueError(f"{name}: resting jaw floats too high at Y={jaw_min:.3f} (floor {ARENA_FLOOR})")
    if sword_min > ARENA_FLOOR + 1.25:
        raise ValueError(f"{name}: resting sword floats too high at Y={sword_min:.3f} (floor {ARENA_FLOOR})")
    settled = (times >= 1.15) & (times <= 2.15) if name == "stagger_collapse" else times >= 3.6
    body = [name for name in rig.names if name.startswith("body_") or name == "chest"]
    if min(lowest[bone][settled].min() for bone in body) < 1.5:
        raise ValueError(f"{name}: the resting body intersects the pedestal margin")
    if name == "death_dissolve":
        neck = fk[0][settled][:, [rig.indices[bone] for bone in (*NECK, "head")]]
        if np.any(np.diff(neck[..., 2], axis=1) <= 0):
            raise ValueError("A segment of the resting neck doubles back")

    print(f"{name}: {len(times)} poses, minimum Y {floor:.3f} ({bone}, {times[frame]:.3f}s), "
          f"floor clearance {floor - ARENA_FLOOR:.3f}; resting jaw minY {jaw_min:.3f}, "
          f"sword minY {sword_min:.3f}, head anchor Y {head[1]:.3f}, r {radius:.3f}")
    print(f"  Minimum chest/mid/lower anchor Y: {', '.join(f'{value:.3f}' for value in pedestal)}")


def bake_anchors(rig, clip, original):
    hz = original["hz"]
    times = np.arange(round(clip["length"] * hz) + 1) / hz
    frames = rig.anchors(rig.fk(rig.sample(clip, times))).round(4).tolist()
    return {**original, "length": clip["length"], "loop": clip["loop"], "frames": frames}


def replace_clips(original, clips):
    """Splice two JSON objects without reserializing any of their neighbors."""
    source = original.decode("utf-8")
    decoder = json.JSONDecoder()
    for name, clip in clips.items():
        pattern = re.compile(r'"' + re.escape(name) + r'"\s*:\s*(?=\{)')
        matches = list(pattern.finditer(source))
        if len(matches) != 1:
            raise ValueError(f"Expected a single {name} object in {len(source)} bytes")
        start = matches[0].end()
        _, end = decoder.raw_decode(source, start)
        encoded = json.dumps(clip, separators=(",", ":"), allow_nan=False)
        source = source[:start] + encoded + source[end:]
    result = source.encode("utf-8")
    old, new = json.loads(original), json.loads(result)
    if len(old["clips"]) != 22 or old["clips"].keys() != new["clips"].keys():
        raise ValueError("The resource must retain its 22 clip names")
    if replace_regions_with_null(original, clips) != replace_regions_with_null(result, clips):
        raise ValueError("Bytes outside the two requested clips changed")
    return result


def replace_regions_with_null(raw, clips):
    source = raw.decode("utf-8")
    decoder = json.JSONDecoder()
    for name in clips:
        match = re.search(r'"' + re.escape(name) + r'"\s*:\s*(?=\{)', source)
        _, end = decoder.raw_decode(source, match.end())
        source = source[:match.end()] + "null" + source[end:]
    return source


def mesh_faces(rig, clip, time):
    origins, matrices = rig.fk(rig.sample(clip, [time])[:, 0])
    positions, uvs, normals, glow = [], [], [], []
    for name, bone in rig.bones.items():
        i = rig.indices[name]
        for face in bone["faces"]:
            if face.get("shell"):
                continue
            vertices = np.asarray(face["v"])
            positions.append(origins[i] + (vertices[:, :3] * PIXEL) @ matrices[i].T)
            uvs.append(vertices[:, 3:])
            normals.append(unit(matrices[i] @ face["n"]))
            glow.append(face.get("glow", False))
    return np.array(positions), np.array(uvs), np.array(normals), np.asarray(glow)


def project(points, view):
    return points @ view.T


def fit_view(positions, view, width, height, margin):
    projected = project(positions, view)[..., :2] * [1, -1]
    low = projected.reshape(-1, 2).min(axis=0)
    high = projected.reshape(-1, 2).max(axis=0)
    zoom = min((np.array([width, height]) - 2 * margin) / (high - low))
    center = (np.array([width, height]) - (high + low) * zoom) / 2
    return center, zoom


def paint_mesh(pixels, faces, view, center, zoom, texture, tint=None):
    """Rasterize the actual UV-mapped runtime quads with an orthographic depth buffer."""
    positions, uvs, normals, glow = faces
    screen = project(positions, view)
    screen[..., :2] *= [zoom, -zoom]
    screen[..., :2] += center
    depth = np.full(pixels.shape[:2], -np.inf)
    light = unit(np.array([0.5, 0.8, 0.35]))
    lit = 0.67 + 0.33 * np.clip(normals @ light, 0, 1)
    lit[glow] = 1.15
    height, width = depth.shape
    tex_h, tex_w = texture.shape[:2]
    for screen_quad, uv, brightness in zip(screen, uvs, lit):
        for corners in ([0, 1, 2], [0, 2, 3]):
            a, b, c = screen_quad[corners]
            low = np.maximum(0, np.floor(np.minimum.reduce([a, b, c])[:2]).astype(int))
            high = np.minimum([width, height], np.ceil(np.maximum.reduce([a, b, c])[:2]).astype(int))
            x0, y0 = low
            x1, y1 = high
            if x0 >= x1 or y0 >= y1:
                continue
            ba, ca = b - a, c - a
            det = ba[0] * ca[1] - ba[1] * ca[0]
            if abs(det) < 1e-7:
                continue
            x = np.arange(x0, x1)[None, :] + 0.5 - a[0]
            y = np.arange(y0, y1)[:, None] + 0.5 - a[1]
            w1 = (x * ca[1] - y * ca[0]) / det
            w2 = (y * ba[0] - x * ba[1]) / det
            z = a[2] + w1 * ba[2] + w2 * ca[2]
            frame_depth = depth[y0:y1, x0:x1]
            covered = (w1 >= 0) & (w2 >= 0) & (w1 + w2 <= 1) & (z > frame_depth)
            if not np.any(covered):
                continue
            uv_a, uv_b, uv_c = uv[corners]
            texcoords = uv_a + w1[covered, None] * (uv_b - uv_a) + w2[covered, None] * (uv_c - uv_a)
            atlas_xy = np.clip((texcoords * [tex_w, tex_h]).astype(int), 0, [tex_w - 1, tex_h - 1])
            colors = texture[atlas_xy[:, 1], atlas_xy[:, 0]]
            opaque = colors[:, 3] > 96
            iy, ix = np.nonzero(covered)
            iy, ix = iy[opaque], ix[opaque]
            rgb = colors[opaque, :3] * brightness
            if tint is not None:
                rgb = 0.52 * rgb + 0.48 * tint
            pixels[y0 + iy, x0 + ix] = np.clip(rgb, 0, 255)
            frame_depth[iy, ix] = z[iy, ix]


def render_audit(rig, before, after, destination):
    from PIL import Image, ImageDraw, ImageFont

    def font(size, bold=False):
        name = "segoeuib.ttf" if bold else "segoeui.ttf"
        for candidate in (Path("C:/Windows/Fonts") / name, "DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"):
            try:
                return ImageFont.truetype(str(candidate), size)
            except OSError:
                pass
        return ImageFont.load_default()

    texture = np.array(Image.open(ROOT / ASSETS / "textures/entity/divine_dragon.png").convert("RGBA"))
    canvas = Image.new("RGB", (1920, 1170), "#101818")
    draw = ImageDraw.Draw(canvas)
    ink, quiet, jade, rose = "#eff7ee", "#a9bbb5", "#a8dbc0", "#f0a9b6"
    draw.text((38, 25), "DIVINE DRAGON", font=font(39, True), fill=ink)
    draw.text((39, 75), "Fall pose audit  /  Sakura Arena  /  Heights relative to entity origin",
              font=font(21), fill=quiet)
    side = np.array([[0, 0, 1], [0, 1, 0], [-1, 0, 0]])
    forward = unit(np.array([-0.43, 0.32, 1]))
    right = unit(np.cross([0, 1, 0], forward))
    hero = np.stack((right, np.cross(forward, right), forward))

    for row, name in enumerate(("death_dissolve", "stagger_collapse")):
        time = REST_TIMES[name]
        old_mesh = mesh_faces(rig, before[name], time)
        new_mesh = mesh_faces(rig, after[name], time)
        side_center, side_zoom = fit_view(np.concatenate((old_mesh[0], new_mesh[0])), side, 527, 340, 27)
        side_center[1] += 8
        label = "Death dissolve" if row == 0 else "Stagger collapse"
        top = 116 + row * 510
        for left, width, heading in ((36, 1100, "Side profile"), (1152, 732, "Three-quarter view")):
            draw.rounded_rectangle((left, top, left + width, top + 490), radius=14, fill="#182423", outline="#364643")
            draw.text((left + 20, top + 16), f"{label}  /  {heading}", font=font(27, True), fill=ink)
            phase = "rest" if row == 0 else "grounded hold"
            draw.text((left + 21, top + 53), f"{time:.2f} s {phase}", font=font(17), fill=quiet)
        for column, (faces, clip, color) in enumerate(((old_mesh, before[name], rose), (new_mesh, after[name], jade))):
            x0 = 52 + column * 540
            y0 = top + 97
            image = Image.new("RGB", (527, 370), "#121d1c")
            guide = ImageDraw.Draw(image)
            floor = round(side_center[1] - ARENA_FLOOR * side_zoom)
            tree = round(side_center[1])
            guide.rectangle((0, floor, 527, 370), fill="#272127")
            guide.line((0, floor, 527, floor), fill="#f1a0a9", width=2)
            guide.line((0, tree, 527, tree), fill="#66877b")
            pixels = np.array(image)
            paint_mesh(pixels, faces, side, side_center, side_zoom, texture,
                       None if column else np.array([175, 93, 111]))
            image = Image.fromarray(pixels)
            note = ImageDraw.Draw(image)
            note.text((10, 9), "AFTER" if column else "BEFORE", font=font(18, True), fill=color)
            note.text((10, tree - 21), "Tree top  Y = 0", font=font(15), fill=quiet)
            note.text((10, floor + 7), "Arena floor  Y = -21", font=font(15), fill=rose)
            minimum = min(float(value) for value in rig.lowest(rig.fk(rig.sample(clip, [time])[:, 0])).values())
            jaw_y = float(rig.lowest(rig.fk(rig.sample(clip, [time])[:, 0]))["jaw"])
            note.text((10, 343), f"Lowest Y={minimum:+.2f} | Jaw Y={jaw_y:+.2f}", fill=color, font=font(16, True))
            canvas.paste(image, (x0, y0))
        # Right panel: Player eye-level front-3/4 view (with floor grid at Y = -21 and 1.8-block player scale marker!)
        image = Image.new("RGB", (698, 370), "#101b1b")
        guide = ImageDraw.Draw(image)
        # Low eye-level camera matching a player standing on the cloud floor looking at the collapsed head
        low_fwd = unit(np.array([-0.46, 0.06, 1.0]))
        low_right = unit(np.cross([0, 1, 0], low_fwd))
        low_cam = np.stack((low_right, np.cross(low_fwd, low_right), low_fwd))
        # Frame tightly on the collapsed head, neck, sword, and floor contact zone!
        anc = rig.anchors(rig.fk(rig.sample(after[name], [time])[:, 0]))
        head_pt = anc[0]
        focus = np.array([head_pt[0] - 4.0, ARENA_FLOOR + 7.5, head_pt[2] - 2.0])
        zoom = 13.5
        proj_f = project(focus[None, :], low_cam)[0, :2] * np.array([1.0, -1.0])
        center = np.array([698 * 0.52, 370 * 0.56]) - proj_f * zoom
        for value in range(-50, 81, 8):
            for start, end in (([value, ARENA_FLOOR, -10], [value, ARENA_FLOOR, 85]),
                               ([-55, ARENA_FLOOR, value], [45, ARENA_FLOOR, value])):
                xy = project(np.array([start, end]), low_cam)[:, :2] * [zoom, -zoom] + center
                guide.line([tuple(point) for point in xy], fill="#243835", width=1)
        pixels = np.array(image)
        paint_mesh(pixels, new_mesh, low_cam, center, zoom, texture)
        image = Image.fromarray(pixels)
        note = ImageDraw.Draw(image)
        # Draw 1.8-block player scale stick figure standing on the cloud floor right in front of the snout!
        p_foot = np.array([head_pt[0] + 6.5, ARENA_FLOOR, head_pt[2] + 9.5])
        p_head = p_foot + np.array([0.0, 1.8, 0.0])
        p_xy = project(np.array([p_foot, p_head]), low_cam)[:, :2] * [zoom, -zoom] + center
        note.line([tuple(p_xy[0]), tuple(p_xy[1])], fill="#ffd97d", width=4)
        note.ellipse((p_xy[1][0] - 4, p_xy[1][1] - 4, p_xy[1][0] + 4, p_xy[1][1] + 4), fill="#ffd97d")
        note.text((p_xy[1][0] + 8, p_xy[1][1] - 8), "Player (1.8b)", font=font(13, True), fill="#ffd97d")
        note.text((12, 10), "AFTER - Player Ground-Level View (Eye Y = -19.38)", font=font(17, True), fill=jade)
        note.text((12, 342), "Floor grid Y = -21.0  |  Jaw & blade rest directly on floor", font=font(15), fill=quiet)
        canvas.paste(image, (1169, top + 97))
    draw.text((38, 1136), "Runtime mesh and texture  /  2.25× model scale  /  Orthographic cameras",
              font=font(16), fill=quiet)
    destination.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(destination, optimize=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write", action="store_true", help="write both resources in both repos and render the audit")
    args = parser.parse_args()
    other = ROOT.with_name(ROOT.name + "-1201")
    raw = {path: (ROOT / path).read_bytes() for path in (ANIMATION, HITBOXES, MESH)}
    for path, value in raw.items():
        if value != (other / path).read_bytes():
            raise ValueError(f"The two repos differ before refinement at {path}")
    clips = json.loads(raw[ANIMATION])["clips"]
    tracks = json.loads(raw[HITBOXES])["clips"]
    rig = Rig(json.loads(raw[MESH]))
    if len(rig.names) != 87:
        raise ValueError(f"Expected the 87-bone runtime rig, got {len(rig.names)}")
    idle = clips["idle"]
    verify_idle(rig, idle, tracks["idle"])
    refined = {name: sculpt(rig, idle, name, clips[name]) for name in REST_TIMES}
    for name, clip in refined.items():
        validate_clip(rig, idle, name, clip)
    baked = {name: bake_anchors(rig, clip, tracks[name]) for name, clip in refined.items()}
    outputs = {ANIMATION: replace_clips(raw[ANIMATION], refined), HITBOXES: replace_clips(raw[HITBOXES], baked)}
    if not args.write:
        if any(raw[path] != content for path, content in outputs.items()):
            raise ValueError("The resources differ from the generated clips or baked anchors")
        return

    before = clips
    if any(clips[name]["source_sekiro_clip"] == idle["source_sekiro_clip"] for name in REST_TIMES):
        baseline = subprocess.check_output(["git", "show", f"HEAD:{ANIMATION.as_posix()}"], cwd=ROOT)
        before = json.loads(baseline)["clips"]
    render_audit(rig, before, refined, ROOT / "modeling/previews/divine_dragon_fall_preview.png")
    for path, content in outputs.items():
        (ROOT / path).write_bytes(content)
        (other / path).write_bytes(content)
        if (ROOT / path).read_bytes() != (other / path).read_bytes():
            raise ValueError(f"The refined resources differ at {path}")


if __name__ == "__main__":
    main()
