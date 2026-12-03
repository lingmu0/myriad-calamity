"""Measure and preview the Mutant Zombie floor contact, or sync it with --apply.

Requires NumPy and Pillow. Node.js reads the two clips from the Blockbench
builder without launching Blockbench or exporting any other assets.
"""

import argparse
import json
from itertools import product
from math import cos, sin
from pathlib import Path
import subprocess

import numpy as np
from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
ASSETS = Path("src/main/resources/assets/myriad_calamity")
ANIMATION = ASSETS / "animations/entity/mutant_zombie.animation.json"
PREVIEW = ROOT / "modeling/previews/mutant_zombie_knockdown_preview.png"
CLIPS = ("knockdown", "revive")
SIDES = ("left", "right")
ZERO = (0, 0, 0)
ONE = (1, 1, 1)
MIRROR_X = np.array([-1, 1, 1])
BAKE_ROTATION = np.array([-1, -1, 1])
CORNERS = np.array(list(product((0, 1), repeat=3)))
# GeckoLib VertexSet and GeoQuad order for this per-face, non-mirrored model.
FACES = {
    "west": [7, 6, 4, 5], "east": [2, 3, 1, 0],
    "north": [6, 2, 0, 4], "south": [3, 7, 5, 1],
    "up": [7, 3, 2, 6], "down": [4, 0, 1, 5],
}
REPORT = (
    "chest", "head", "pelvis", "waist",
    "arm_left", "forearm_left", "fist_knuckles_left",
    "arm_right", "forearm_right", "fist_knuckles_right",
    "leg_left", "shin_left", "leg_right", "shin_right",
)

# Original exported t=1.0 pose, retained so the comparison can be regenerated.
BEFORE_ROTATIONS = {
    "root": (-84, 0, 0), "chest": (-4, 0, 0),
    "head": (10, -10, 6), "jaw": (26, 0, 0),
    "arm_left": (-14, -6, 44), "arm_right": (-14, 6, -44),
    "forearm_left": (-16, 0, 0), "forearm_right": (-16, 0, 0),
    "leg_left": (-12, 0, 12), "leg_right": (-8, 0, -12),
    "shin_left": (18, 0, 0), "shin_right": (14, 0, 0),
}


def rotate_zyx(angles):
    """PoseStack post-multiplies Rz, Ry, Rx (column vectors)."""
    x, y, z = np.radians(angles)
    rx = np.array([[1, 0, 0], [0, cos(x), -sin(x)], [0, sin(x), cos(x)]])
    ry = np.array([[cos(y), 0, sin(y)], [0, 1, 0], [-sin(y), 0, cos(y)]])
    rz = np.array([[cos(z), -sin(z), 0], [sin(z), cos(z), 0], [0, 0, 1]])
    return rz @ ry @ rx


def around_pivot(pivot, rotation, offset=ZERO, scale=ONE):
    matrix = np.eye(4)
    matrix[:3, :3] = rotation * scale
    matrix[:3, 3] = offset + pivot - matrix[:3, :3] @ pivot
    return matrix


def transform(matrix, points):
    return points @ matrix[:3, :3].T + matrix[:3, 3]


def ease(name, t):
    if name == "linear":
        return t
    if name == "easeInQuad":
        return t * t
    if name == "easeOutQuad":
        return 1 - (1 - t) ** 2
    raise ValueError(f"Unsupported easing in the Mutant Zombie clips: {name}")


def sample(track, time, default):
    if not track:
        return np.array(default)
    keys = sorted((float(t), frame) for t, frame in track.items())
    previous_time, previous = keys[0]
    for end_time, end in keys[1:]:
        if time <= previous_time:
            return np.array(previous["vector"])
        if time < end_time:
            fraction = (time - previous_time) / (end_time - previous_time)
            start = np.array(previous["vector"])
            return start + (np.array(end["vector"]) - start) * ease(end.get("easing", "linear"), fraction)
        previous_time, previous = end_time, end
    return np.array(previous["vector"])


def clip_pose(clip, time):
    time = min(max(0.0, time), clip["animation_length"])
    return {
        bone: {channel: sample(track, time, ONE if channel == "scale" else ZERO)
               for channel, track in channels.items()}
        for bone, channels in clip["bones"].items()
    }


class Geometry:
    def __init__(self, geo):
        self.bones = {bone["name"]: bone for bone in geo["bones"]}
        self.cubes = {}
        self.pivots = {}
        self.fists = {}
        for name, bone in self.bones.items():
            self.pivots[name] = MIRROR_X * bone["pivot"]
            cubes = bone.get("cubes", [])
            self.cubes[name] = [self.cube_points(cube, bone) for cube in cubes]
            if name.startswith("forearm_"):
                # The named Blockbench knuckle is exported as an unnamed
                # forearm cube. Its pivot and height distinguish it from the wrap.
                fist, = (index for index, cube in enumerate(cubes)
                         if cube.get("pivot", ZERO)[1] == 12.8 and cube["size"][1] == 8.8)
                self.fists[name] = fist

    @staticmethod
    def cube_points(cube, bone):
        origin = np.array(cube["origin"])
        size = np.array(cube["size"])
        inflate = cube.get("inflate", bone.get("inflate", 0))
        corners = (origin - inflate + CORNERS * (size + 2 * inflate)) * MIRROR_X
        pivot = MIRROR_X * cube.get("pivot", ZERO)
        rotation = rotate_zyx(BAKE_ROTATION * cube.get("rotation", ZERO))
        return transform(around_pivot(pivot, rotation), corners)

    def matrices(self, pose):
        # ZombossGeoRenderer applies baked tracks to the initial snapshot.
        # GeckoLib's BakedAnimationsAdapter converts numeric rotations to
        # radians with (-X,-Y,+Z), also used for bind rotations by the model
        # factory. RenderUtil then translates by (-posX,+posY,+posZ) / 16
        # before pivot/rotation/scale. Keep the same matrices in BB units.
        # MutantZombieRenderer adds only a body yaw in these two clips, which
        # preserves world Y, and disables the extra head-look rotation.
        matrices = {}
        for name, bone in self.bones.items():
            parent = bone.get("parent")
            channels = pose.get(name, {})
            angles = BAKE_ROTATION * (np.array(bone.get("rotation", ZERO))
                                       + channels.get("rotation", ZERO))
            local = around_pivot(self.pivots[name], rotate_zyx(angles),
                                 MIRROR_X * channels.get("position", ZERO),
                                 channels.get("scale", ONE))
            matrices[name] = local if parent is None else matrices[parent] @ local
        return matrices

    def mesh(self, pose):
        matrices = self.matrices(pose)
        return {name: [transform(matrices[name], cube) for cube in cubes]
                for name, cubes in self.cubes.items() if cubes}

    def bounds(self, mesh):
        points = {name: np.concatenate(cubes) for name, cubes in mesh.items()}
        for name, index in self.fists.items():
            points[name.replace("forearm_", "fist_knuckles_")] = mesh[name][index]
        return {name: (verts[:, 1].min(), verts[:, 1].max()) for name, verts in points.items()}


def original_pose():
    pose = {bone: {"rotation": angles} for bone, angles in BEFORE_ROTATIONS.items()}
    pose["root"]["position"] = (0, 6.8, -14)
    return pose


def print_bounds(before, after=None):
    print("World Y in BB units at knockdown t=1.0 s")
    print(f"{'Part':24} {'BEFORE min / max / center':>27}"
          + (f" {'AFTER min / max / center':>27}" if after else ""))
    for name in REPORT:
        measures = []
        for bounds in (before, after) if after else (before,):
            low, high = bounds[name]
            measures.append(f"{low:8.3f} {high:8.3f} {(low + high) / 2:8.3f}")
        print(f"{name:24}  " + "  ".join(measures))


def export_builder_clips():
    # Capture the real builder's animation calls without creating a Blockbench
    # project. The builder is the source of both exports and the shared pose.
    capture = """
const fs = require('fs');
const vm = require('vm');
const clips = {};
const noop = () => {};
const builder = {
  group: noop, box: noop, buildAndTexture: noop,
  addAnimation: (name, length, loop, tracks) => {
    if (name === 'knockdown' || name === 'revive') clips[name] = { length, loop, tracks };
  }
};
vm.runInNewContext(fs.readFileSync(process.argv[1], 'utf8'), {
  ZombossBB: { setupGeckoProject: noop, createBuilder: () => builder, frameCamera: noop },
  Modes: { options: { edit: { select: noop } } }
}, { timeout: 3000 });
process.stdout.write(JSON.stringify(clips));
"""
    raw = subprocess.check_output(
        ["node", "-e", capture, str(ROOT / "tools/build_mutant_zombie.js")], text=True
    )
    builder_clips = json.loads(raw)
    result = {}
    for name in CLIPS:
        clip = builder_clips[name]
        if clip["loop"]:
            raise ValueError(f"{name} must play once")
        bones = {}
        for bone, channels in clip["tracks"].items():
            bones[bone] = {}
            for channel, keys in channels.items():
                track = {}
                for key in keys:
                    x, y, z = key["v"]
                    # GeckoLib Animation Utils exports BB rotation as
                    # (-X,-Y,+Z) and copies position values verbatim.
                    vector = [-x, -y, z] if channel == "rotation" else [x, y, z]
                    time = float(key["t"])
                    if time * 20 != round(time * 20):
                        raise ValueError(f"{name}/{bone}/{channel} has a key off the tick grid: {time}")
                    frame = {"vector": vector}
                    if "easing" in key:
                        frame["easing"] = key["easing"]
                    if "easingArgs" in key:
                        frame["easingArgs"] = key["easingArgs"]
                    track[str(time)] = frame
                bones[bone][channel] = track
        result[name] = {"animation_length": clip["length"], "bones": bones}
    return result


def verify_motion(geometry, clips, rest, after_mesh):
    def check(condition, message):
        if not condition:
            raise ValueError(message)

    knockdown, revive = (clips[name] for name in CLIPS)
    check(knockdown["animation_length"] == 1 and revive["animation_length"] == 2,
          "Unexpected clip length")
    revive_start = clip_pose(revive, 0)
    check(rest.keys() == revive_start.keys(), "The shared pose has different bones")
    for name, channels in rest.items():
        check(channels.keys() == revive_start[name].keys(), f"{name} has different channels")
        for channel, value in channels.items():
            check(np.array_equal(value, revive_start[name][channel]),
                  f"{name}/{channel} jumps between knockdown and revive")
    for channels in clip_pose(revive, 2).values():
        check(all(np.array_equal(value, ZERO) for value in channels.values()),
              "Revive does not return to the standing bind pose")

    after = geometry.bounds(after_mesh)
    for name in ("chest", "head", "pelvis", "waist"):
        check(0 <= after[name][0] <= 1.5, f"{name} is outside the resting height range")

    matrices = geometry.matrices(rest)
    fist_ranges = {side: [] for side in SIDES}
    hand_centers = {side: [] for side in SIDES}
    for side in SIDES:
        arm, forearm, fist = (f"arm_{side}", f"forearm_{side}", f"fist_knuckles_{side}")
        check(0 <= after[fist][0] <= 1, f"{fist} is outside the floor contact range")
        check(0 <= after[arm][0] <= 1.5 and 0 <= after[forearm][0] <= 1.5,
              f"The {side} arm is outside the resting height range")
        shoulder = transform(matrices[arm], geometry.pivots[arm])
        elbow = transform(matrices[forearm], geometry.pivots[forearm])
        corners = after_mesh[forearm][geometry.fists[forearm]]
        center = corners.mean(axis=0)
        for segment in (elbow - shoulder, center - elbow):
            pitch = np.degrees(np.arcsin(abs(segment[1]) / np.linalg.norm(segment)))
            check(pitch <= 15, f"The {side} arm is pitched {pitch:.2f} degrees")
        # South/north cube face gives the resting surface. Measure directly
        # from the baked vertices, which include the knuckle's own rotation.
        edge1, edge2 = corners[5] - corners[1], corners[3] - corners[1]
        normal = np.cross(edge1, edge2)
        tilt = np.degrees(np.arccos(np.clip(abs(normal[1]) / np.linalg.norm(normal), 0, 1)))
        check(tilt <= 12, f"The {side} fist face is tilted {tilt:.2f} degrees")
        check(abs(center[0]) > abs(elbow[0]) > abs(shoulder[0]), f"The {side} arm is not splayed")
        print(f"{side.capitalize()} fist contact face tilt {tilt:.2f} degrees")

    # Check the full interpolated path at 0.0025 s intervals, including the
    # shins, chest decorations, cuffs, wraps and thumbs.
    for name, clip in clips.items():
        samples = round(clip["animation_length"] * 400)
        lowest = float("inf")
        for step in range(samples + 1):
            time = step / 400
            mesh = geometry.mesh(clip_pose(clip, time))
            bounds = geometry.bounds(mesh)
            low = min(value[0] for value in bounds.values())
            lowest = min(lowest, low)
            check(low >= -0.001, f"{name} crosses y=0 at {time:.4f} s (minY={low:.4f})")
            if name == "revive" and 0.4 <= time <= 1:
                for side in SIDES:
                    fist_ranges[side].append(bounds[f"fist_knuckles_{side}"][0])
                    forearm = f"forearm_{side}"
                    hand_centers[side].append(mesh[forearm][geometry.fists[forearm]].mean(axis=0)[[0, 2]])
        print(f"{name}: {samples + 1} samples, global minY {lowest:.3f} BB")

    for side in SIDES:
        low, high = min(fist_ranges[side]), max(fist_ranges[side])
        centers = np.array(hand_centers[side])
        drift = np.linalg.norm(centers - centers[0], axis=1).max()
        check(0 <= low <= high <= 1, f"The {side} fist loses floor contact during the push")
        check(drift <= 1.5, f"The {side} fist slides {drift:.2f} BB during the push")
        print(f"revive 0.40-1.00 s, {side} fist minY {low:.3f}..{high:.3f} BB, XZ drift {drift:.3f} BB")


def font(size, bold=False):
    windows_font = "segoeuib.ttf" if bold else "segoeui.ttf"
    font_name = "DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"
    for path in (Path("C:/Windows/Fonts") / windows_font, font_name):
        try:
            return ImageFont.truetype(str(path), size)
        except OSError:
            pass
    return ImageFont.load_default()


def paint_quad(pixels, depths, texture, face, projected, light):
    # Orthographic projection keeps every face a parallelogram. Invert its
    # two screen-space edges to determine each pixel's depth and atlas UV.
    a, b, _, d = projected
    ab, ad = b - a, d - a
    basis = np.column_stack((ab[:2], ad[:2]))
    if abs(np.linalg.det(basis)) < 1e-6:
        return
    x0, y0 = np.maximum(0, np.floor(projected[:, :2].min(axis=0)).astype(int))
    x1, y1 = np.minimum(pixels.shape[1::-1], np.ceil(projected[:, :2].max(axis=0)).astype(int))
    xx, yy = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
    uv = (np.stack((xx, yy), axis=-1) - a[:2]) @ np.linalg.inv(basis).T
    u, v = uv[:, :, 0], uv[:, :, 1]
    depth = a[2] + u * ab[2] + v * ad[2]
    depth_window = depths[y0:y1, x0:x1]
    mask = (u >= 0) & (u <= 1) & (v >= 0) & (v <= 1) & (depth > depth_window)
    if not mask.any():
        return
    tx, ty = face["uv"]
    tw, th = face["uv_size"]
    atlas_x = np.clip(np.floor(tx + (1 - u[mask]) * tw).astype(int), 0, texture.shape[1] - 1)
    atlas_y = np.clip(np.floor(ty + v[mask] * th).astype(int), 0, texture.shape[0] - 1)
    texels = texture[atlas_y, atlas_x]
    visible = texels[:, 3] >= 128
    px_y, px_x = np.nonzero(mask)
    px = (px_y[visible], px_x[visible])
    pixels[y0:y1, x0:x1][px] = np.clip(texels[visible, :3] * light, 0, 255).astype(np.uint8)
    depth_window[px] = depth[px]


def mesh_points(mesh):
    return np.concatenate([cube for cubes in mesh.values() for cube in cubes])


def preview_panel(geometry, mesh, framing, texture, direction, title, detail, *, side=False, top=False):
    width, height = 700, 400
    view = np.array(direction, dtype=float)
    view /= np.linalg.norm(view)
    right = np.cross((0, 0, 1) if top else (0, 1, 0), view)
    right /= np.linalg.norm(right)
    up = np.cross(view, right)
    camera = np.array([right, -up, view])
    bounds = framing @ camera[:2].T
    lower, upper = bounds.min(axis=0), bounds.max(axis=0)
    if side:
        upper[1] = 0  # Both side views share the same y=0 baseline and scale.
    scale = min((width - 94) / (upper[0] - lower[0]), (height - 112) / (upper[1] - lower[1]))
    offset = np.array([width / 2, height / 2 + 22]) - (lower + upper) * scale / 2

    def project(points):
        result = np.asarray(points) @ camera.T
        result[..., :2] = result[..., :2] * scale + offset
        return result

    panel = Image.new("RGB", (width, height), "#18232f")
    draw = ImageDraw.Draw(panel)
    if side:
        ground_y = round(offset[1])
        draw.rectangle((0, ground_y, width, height), fill="#121a24")
    else:
        grid_x, grid_z = np.ceil(np.max(np.abs(framing[:, [0, 2]]), axis=0) / 8).astype(int) * 8
        floor = project([[-grid_x, 0, -grid_z], [grid_x, 0, -grid_z],
                         [grid_x, 0, grid_z], [-grid_x, 0, grid_z]])
        draw.polygon([tuple(p[:2]) for p in floor], fill="#202f3a", outline="#52626c")
        for axis, limit in ((0, grid_x), (2, grid_z)):
            for grid in range(-limit + 8, limit, 8):
                a, b = [0, 0, 0], [0, 0, 0]
                a[axis] = b[axis] = grid
                a[2 - axis], b[2 - axis] = (-grid_z, grid_z) if axis == 0 else (-grid_x, grid_x)
                draw.line([tuple(p[:2]) for p in project([a, b])], fill="#364651")

    pixels = np.array(panel)
    depths = np.full((height, width), -np.inf)
    lamp = view * 0.65 + np.array([0.25, 0.82, 0.36])
    lamp /= np.linalg.norm(lamp)
    for name, cubes in mesh.items():
        for cube, corners in zip(geometry.bones[name]["cubes"], cubes):
            screen = project(corners)
            for face_name, uv in cube["uv"].items():
                indices = FACES[face_name]
                face = corners[indices]
                outward = face.mean(axis=0) - corners.mean(axis=0)
                normal = outward / np.linalg.norm(outward)
                if normal @ view <= 0:
                    continue
                light = 0.65 + 0.39 * max(0, normal @ lamp)
                paint_quad(pixels, depths, texture, uv, screen[indices], light)

    panel = Image.fromarray(pixels)
    draw = ImageDraw.Draw(panel)
    if side:
        draw.line((17, ground_y, width - 17, ground_y), fill="#ff424b", width=3)
        draw.text((20, ground_y + 8), "y = 0", fill="#ff747b", font=font(16, True))
    draw.rectangle((0, 0, width, 66), fill="#18232f")
    draw.text((21, 12), title, fill="#f0f5fa", font=font(24, True))
    draw.text((22, 42), detail, fill="#bdcddd", font=font(16))
    return panel


def render_preview(geometry, before, after, texture_path):
    with Image.open(texture_path) as atlas:
        texture = np.array(atlas.convert("RGBA"))
    framing = np.concatenate((mesh_points(before), mesh_points(after)))
    after_points = mesh_points(after)

    def contact(mesh):
        b = geometry.bounds(mesh)
        left, right = (b[f"fist_knuckles_{side}"][0] for side in SIDES)
        return f"Fist clearance  L {left:.2f} BB  |  R {right:.2f} BB"

    direction = (1, 0, -0.38)
    panels = [
        preview_panel(geometry, before, framing, texture, direction, "Before / Side", contact(before), side=True),
        preview_panel(geometry, after, framing, texture, direction, "After / Side", contact(after), side=True),
        preview_panel(geometry, after, after_points, texture, (1, 1.25, 0.9),
                      "After / Three-quarter", "Floor grid spacing 8 BB"),
        preview_panel(geometry, after, after_points, texture, (0, 1, 0),
                      "After / Top down", "Arms relaxed outward along the floor", top=True),
    ]
    sheet = Image.new("RGB", (1448, 908), "#101922")
    draw = ImageDraw.Draw(sheet)
    draw.text((20, 13), "Mutant Zombie / Knockdown", fill="#f0f5fa", font=font(30, True))
    draw.text((21, 50), "Resting pose at 1.00 s   |   Shared with revive at 0.00 s",
              fill="#bdcddd", font=font(17))
    for index, panel in enumerate(panels):
        sheet.paste(panel, (18 + index % 2 * 712, 78 + index // 2 * 412))
    sheet.save(PREVIEW)
    with Image.open(PREVIEW) as output:
        output.verify()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apply", action="store_true", help="Update both animation JSON files from the builder")
    args = parser.parse_args()

    geometry_file = ROOT / ASSETS / "geo/entity/mutant_zombie.geo.json"
    geometry = Geometry(json.loads(geometry_file.read_bytes())["minecraft:geometry"][0])
    before_mesh = geometry.mesh(original_pose())
    before = geometry.bounds(before_mesh)
    print_bounds(before)

    clips = export_builder_clips()
    rest = clip_pose(clips["knockdown"], 1)
    after_mesh = geometry.mesh(rest)
    print()
    print_bounds(before, geometry.bounds(after_mesh))
    verify_motion(geometry, clips, rest, after_mesh)

    other = ROOT.with_name(ROOT.name + "-1201")
    paths = [repo / ANIMATION for repo in (ROOT, other)]
    if geometry_file.read_bytes() != (other / ASSETS / "geo/entity/mutant_zombie.geo.json").read_bytes():
        raise ValueError("The two repos have different mutant zombie geometry")
    if args.apply:
        candidates = []
        for path in paths:
            original = path.read_bytes()
            data = json.loads(original)
            data["animations"].update(clips)
            encoded = json.dumps(data, ensure_ascii=False, indent="\t").encode("utf-8")
            if b"\r\n" in original:
                encoded = encoded.replace(b"\n", b"\r\n")
            if original.endswith(b"\n"):
                encoded += b"\r\n" if b"\r\n" in original else b"\n"
            candidates.append(encoded)
        if candidates[0] != candidates[1]:
            raise ValueError("Cannot sync the two clips because the remaining animation data differ")
        for path, candidate in zip(paths, candidates):
            if path.read_bytes() != candidate:
                path.write_bytes(candidate)

    exports = [path.read_bytes() for path in paths]
    if exports[0] != exports[1]:
        raise ValueError("The animation JSON files differ")
    for exported in exports:
        animations = json.loads(exported)["animations"]
        if {name: animations.get(name) for name in CLIPS} != clips:
            raise ValueError("The exported keyframes differ from the builder. Run with --apply.")
    print("Both animation JSON files parse, are byte-identical and match the builder.")
    render_preview(geometry, before_mesh, after_mesh, ROOT / ASSETS / "textures/entity/mutant_zombie.png")
    print(f"Verified {PREVIEW.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
