import argparse
import json
import os
import shutil
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
REPOS = [ROOT, ROOT.with_name(f"{ROOT.name}-1201")]
ASSETS = Path("src/main/resources/assets/myriad_calamity")
PREVIEW_OUT = ROOT / "modeling/previews/mutant_items_sheet.png"

def draw_grid(rows, palette):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != "." and ch in palette:
                px[x, y] = palette[ch]
    return img

# 1. Hulk Hammer (Bio-Crusher Heavy Maul: forged iron head, glowing mutagenic green core, leather-bound shaft)
HULK_HAMMER_PAL = {
    "K": (28, 32, 38, 255),     # dark iron outline
    "I": (62, 70, 82, 255),     # dark steel
    "S": (108, 120, 136, 255),  # bright steel bevel
    "H": (154, 168, 184, 255),  # specular highlight
    "G": (68, 166, 56, 255),    # mutagen green dark
    "L": (132, 244, 72, 255),   # mutagen glow bright
    "W": (94, 58, 38, 255),     # wood/leather dark
    "B": (138, 88, 54, 255),    # leather wrap mid
    "R": (176, 124, 78, 255),   # leather highlight
}
HULK_HAMMER = [
    "........KKKKK...",
    ".......KSHHSK...",
    "......KSSIIISK..",
    ".....KSGLLGIISK.",
    "....KSGLGGLIISK.",
    "....KIIIGGIIIKK.",
    ".....KIIIIKKK...",
    "......KIIK......",
    "......KBRK......",
    ".....KWBK.......",
    "....KBRK........",
    "...KWBK.........",
    "..KBRK..........",
    ".KISK...........",
    ".KKK............",
    "................",
]

# 2. Mutant Skeleton Limb (Heavy Chalk-Gray Femur with Black-Iron Band)
BONE_PAL = {
    "O": (44, 47, 52, 255),     # cool charcoal outline
    "D": (124, 128, 134, 255),  # bone shadow
    "M": (176, 180, 184, 255),  # bone mid
    "B": (218, 221, 224, 255),  # chalk-white bone
    "W": (240, 242, 244, 255),  # chalk highlight
    "K": (34, 38, 46, 255),     # iron dark
    "I": (82, 92, 106, 255),    # iron mid
    "V": (27, 29, 33, 255),    # deep skull cavities
}

LIMB = [
    "...........OO...",
    "..........OBWO..",
    ".........OBBWOO.",
    "........OOBBBO..",
    "........OBBMOO..",
    ".......OBBDO....",
    "......OKIKO.....",
    ".....OKIKO......",
    "....OBBDO.......",
    "...OBBMO........",
    "..OBBDO.........",
    ".OOBMO..........",
    "OBBBOO..........",
    "OWBMO...........",
    ".OOO............",
    "................",
]

# 3. Mutant Skeleton Pelvis (Chalk-bone hip plates with open arches)
PELVIS = [
    "................",
    "..OOO......OOO..",
    ".OWWBO....OBBWO.",
    "OWBBMOOOOOOMBBBO",
    "OBBBMDOBBODMMBBO",
    "OBBMDODBBDODMBDO",
    ".OBDO.ODDO.ODBO.",
    ".OBDO..OO..ODBO.",
    "..OBDO....ODBMO.",
    "...OBDO..ODBOO..",
    "...OBBMBBMBBO...",
    "....ODDMMDDO....",
    ".....OO..OO.....",
    "................",
    "................",
    "................",
]

# 4. Mutant Skeleton Rib (Curved Bone Blade)
RIB = [
    "................",
    ".......OOOO.....",
    ".....OOWWBBO....",
    "....OWBBMMBBO...",
    "...OBBMDOOOBO...",
    "..OBBDO....OO...",
    "..OBMO..........",
    ".OBBD...........",
    ".OBBO...........",
    ".OBMO...........",
    "..OBDO..........",
    "..OOBMO.........",
    "...OBBBO........",
    "....OOBBO.......",
    "......OOO.......",
    "................",
]

# 5. Mutant Skeleton Shoulder Pad (Raked layers of exposed bone)
SHOULDER_PAD = [
    "................",
    "............OO..",
    "...........OWBO.",
    "......OO..OWBMO.",
    ".....OWBOOBBMDO.",
    "....OWBBOWBMDO..",
    "...OWBBBWBMDO...",
    "..OWBBBMMDMO....",
    ".OWBBBMMDBBO....",
    ".OBMMMDOBBMDO...",
    "..ODDDOBBMDO....",
    "...OOOBMMDO.....",
    "......ODDO......",
    ".......OO.......",
    "................",
    "................",
]

# 6. Mutant Skeleton Skull (Square cranium, hollow sockets and exposed teeth)
SKULL = [
    "................",
    "...OOOOOOOOOO...",
    "..OWWWBBBBBBMO..",
    "..OWBBBMBBBBMO..",
    "..OBBBBBBMMBMO..",
    "..OWWWBBBBWWBO..",
    "..OBVVVBBVVVMO..",
    "..OBVVVBMVVVMO..",
    "..OMWWMVMWWBDO..",
    "...OBBVVVBBMO...",
    "...OMBWBWBMO....",
    "...ODVDVDVDO....",
    "....OBWBWBO.....",
    ".....OOOOO......",
    "................",
    "................",
]

ITEMS = {
    "hulk_hammer": (HULK_HAMMER, HULK_HAMMER_PAL),
    "mutant_skeleton_limb": (LIMB, BONE_PAL),
    "mutant_skeleton_pelvis": (PELVIS, BONE_PAL),
    "mutant_skeleton_rib": (RIB, BONE_PAL),
    "mutant_skeleton_shoulder_pad": (SHOULDER_PAD, BONE_PAL),
    "mutant_skeleton_skull": (SKULL, BONE_PAL),
}

VANILLA_MUTANT_SOUNDS = {
    "entity.mutant_skeleton.ambient": {
        "sounds": [
            {"name": "minecraft:entity.wither_skeleton.ambient", "type": "event", "pitch": 0.72, "volume": 1.1}
        ],
        "subtitle": "subtitles.myriad_calamity.mutant_skeleton.ambient",
    },
    "entity.mutant_skeleton.death": {
        "sounds": [
            {"name": "minecraft:entity.wither_skeleton.death", "type": "event", "pitch": 0.65, "volume": 1.2}
        ],
        "subtitle": "subtitles.myriad_calamity.mutant_skeleton.death",
    },
    "entity.mutant_skeleton.hurt": {
        "sounds": [
            {"name": "minecraft:entity.wither_skeleton.hurt", "type": "event", "pitch": 0.75, "volume": 1.1}
        ],
        "subtitle": "subtitles.myriad_calamity.mutant_skeleton.hurt",
    },
    "entity.mutant_skeleton.step": {
        "sounds": [
            {"name": "minecraft:entity.wither_skeleton.step", "type": "event", "pitch": 0.70, "volume": 1.0}
        ],
        "subtitle": "subtitles.myriad_calamity.mutant_skeleton.step",
    },
    "entity.mutant_zombie.ambient": {
        "sounds": [
            {"name": "minecraft:entity.zombie.ambient", "type": "event", "pitch": 0.58, "volume": 1.2}
        ],
        "subtitle": "subtitles.myriad_calamity.mutant_zombie.ambient",
    },
    "entity.mutant_zombie.attack": {
        "sounds": [
            {"name": "minecraft:entity.iron_golem.attack", "type": "event", "pitch": 0.68, "volume": 1.2}
        ],
        "subtitle": "subtitles.myriad_calamity.mutant_zombie.attack",
    },
    "entity.mutant_zombie.death": {
        "sounds": [
            {"name": "minecraft:entity.ravager.death", "type": "event", "pitch": 0.72, "volume": 1.2}
        ],
        "subtitle": "subtitles.myriad_calamity.mutant_zombie.death",
    },
    "entity.mutant_zombie.grunt": {
        "sounds": [
            {"name": "minecraft:entity.hoglin.angry", "type": "event", "pitch": 0.62, "volume": 1.1}
        ],
        "subtitle": "subtitles.myriad_calamity.mutant_zombie.grunt",
    },
    "entity.mutant_zombie.hurt": {
        "sounds": [
            {"name": "minecraft:entity.ravager.hurt", "type": "event", "pitch": 0.72, "volume": 1.1}
        ],
        "subtitle": "subtitles.myriad_calamity.mutant_zombie.hurt",
    },
    "entity.mutant_zombie.roar": {
        "sounds": [
            {"name": "minecraft:entity.ravager.roar", "type": "event", "pitch": 0.65, "volume": 1.3, "attenuation_distance": 32, "weight": 2},
            {"name": "minecraft:entity.ender_dragon.growl", "type": "event", "pitch": 0.70, "volume": 1.0, "attenuation_distance": 32},
        ],
        "subtitle": "subtitles.myriad_calamity.mutant_zombie.roar",
    },
}

def refresh_legacy_assets():
    # Update item models + delete obsolete ARR textures & OGG files + update sounds.json in both repos
    removed = []
    for repo in REPOS:
        assets = repo / ASSETS

        # Replace hulk_hammer.json with original handheld model
        hh_model = os.path.join(assets, "models", "item", "hulk_hammer.json")
        with open(hh_model, "w", encoding="utf-8") as f:
            json.dump({
                "parent": "minecraft:item/handheld",
                "textures": {"layer0": "myriad_calamity:item/hulk_hammer"}
            }, f, indent=2)
            f.write("\n")

        # Update mutant_skeleton_skull.json to use our original horned dread-skull sprite
        skull_model = os.path.join(assets, "models", "item", "mutant_skeleton_skull.json")
        with open(skull_model, "w", encoding="utf-8") as f:
            json.dump({
                "parent": "minecraft:item/generated",
                "textures": {"layer0": "myriad_calamity:item/mutant_skeleton_skull"}
            }, f, indent=2)
            f.write("\n")

        # Remove obsolete ARR files
        for rel in [
            os.path.join("textures", "item", "hulk_hammer_model0.png"),
            os.path.join("textures", "item", "hulk_hammer_model1.png"),
            os.path.join("textures", "entity", "mutant_crossbow.png"),
        ]:
            fp = os.path.join(assets, rel)
            if os.path.exists(fp):
                os.remove(fp)
                removed.append(fp)

        for sdir in [
            os.path.join("sounds", "entity", "mutant_zombie"),
            os.path.join("sounds", "entity", "mutant_skeleton"),
        ]:
            dp = os.path.join(assets, sdir)
            if os.path.exists(dp):
                for root, _, files in os.walk(dp):
                    for fn in files:
                        removed.append(os.path.join(root, fn))
                shutil.rmtree(dp)

        # Remap sounds.json cleanly to vanilla events
        sj_path = os.path.join(assets, "sounds.json")
        with open(sj_path, "r", encoding="utf-8") as f:
            sdata = json.load(f)
        for k, v in VANILLA_MUTANT_SOUNDS.items():
            sdata[k] = v
        with open(sj_path, "w", encoding="utf-8") as f:
            json.dump(sdata, f, indent=2)
            f.write("\n")
    print(f"Deleted {len(removed)} obsolete ARR texture/audio files.")


def generate_icons(refresh_all):
    rendered = []
    for name, (rows, palette) in ITEMS.items():
        assert len(rows) == 16 and all(len(row) == 16 for row in rows), f"Bad grid for {name}"
        img = draw_grid(rows, palette)
        rendered.append(img)
        if refresh_all or name.startswith("mutant_skeleton_"):
            for repo in REPOS:
                img.save(repo / ASSETS / "textures/item" / f"{name}.png")

    # Build an upscaled sheet of all six 16x16 item sprites.
    scale = 12
    pad = 24
    cell = 16 * scale
    sheet = Image.new("RGBA", (len(rendered) * (cell + pad) + pad, cell + pad * 2), (26, 30, 38, 255))
    for idx, img in enumerate(rendered):
        big = img.resize((cell, cell), Image.Resampling.NEAREST)
        sheet.alpha_composite(big, (pad + idx * (cell + pad), pad))
    sheet.save(PREVIEW_OUT)

    count = len(ITEMS) if refresh_all else sum(name.startswith("mutant_skeleton_") for name in ITEMS)
    print(f"Generated {count} item icons in both repos.")
    print(f"Preview sheet saved to {PREVIEW_OUT}")


def main():
    parser = argparse.ArgumentParser(description="Refresh the Mutant Skeleton icons in both repos and their preview.")
    parser.add_argument(
        "--refresh-all", action="store_true",
        help="Also regenerate the Hulk Hammer icon, update legacy models and sounds, and remove obsolete assets.",
    )
    args = parser.parse_args()
    generate_icons(args.refresh_all)
    if args.refresh_all:
        refresh_legacy_assets()


if __name__ == "__main__":
    main()
