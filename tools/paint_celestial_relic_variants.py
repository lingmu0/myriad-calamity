"""Paint 4 distinct 128x128 Minecraft pixel-art texture variants (A, B, C, D)
inspired by the carved ancient-relic painterly pixel craftsmanship of
media_1796638924015_0ecb2342.png, strictly using the original C2 color palette
(Obsidian-Indigo Slate + Frosted Glacial Lunar Porcelain + Pale Ice-Cyan Glow).
"""
from pathlib import Path
from PIL import Image

OUT_DIR = Path(r'C:\Users\123\.gemini\antigravity\brain\92500da1-522c-46fc-9a58-7dfee75f92c8\scratch\relic_variants')
OUT_DIR.mkdir(parents=True, exist_ok=True)

TILE_RECTS = {
    # Row 0 (y=0..15): Stone & Armor
    'moonRock':         (  0,   0,  16,  16),
    'moonRockCracked':  ( 16,   0,  32,  16),
    'moonRockLight':    ( 32,   0,  48,  16),
    'moonRockDark':     ( 48,   0,  64,  16),
    'lunarDark':        ( 64,   0,  80,  16),
    'shieldTop':        ( 80,   0,  96,  16),
    'shieldTrim':       ( 96,   0, 112,  16),
    'keyholeStone':     (112,   0, 128,  16),
    # Row 1 (y=16..31): Auto-glow Crystals & Core
    'moonglass':        (  0,  16,  16,  32),
    'moonglassBright':  ( 16,  16,  32,  32),
    'moonglassDark':    ( 32,  16,  48,  32),
    'moonglassDiamond': ( 48,  16,  64,  32),
    'lunarCoreWhite':   ( 64,  16,  80,  32),
    'lunarCoreCyan':    ( 80,  16,  96,  32),
    'shaderCloud':      ( 96,  16, 112,  32),
    'shaderCore':       (112,  16, 128,  32),
    # Row 2 (y=32..47): Specialized Armor & Ridges
    'moonglassRidge':   (  0,  32,  16,  48),
    'chalicePlate':     ( 16,  32,  32,  48),
    'clampArmor':       ( 32,  32,  48,  48),
    'runeGlow':         ( 48,  32,  64,  48),
    'moonRockBoulder':  ( 64,  32,  80,  48),
    'diamondBoss':      ( 80,  32,  96,  48),
    'coreHullCyan':     ( 96,  32, 112,  48),
    'chaliceMedallion': (112,  32, 128,  48),
    # Row 3 (y=48..63): Architectural & Vein Tiles
    'coreVeinRock':     (  0,  48,  16,  64),
    'armorRiveted':     ( 16,  48,  32,  64),
    'armorCarvedBand':  ( 32,  48,  48,  64),
    'keyholeArch':      ( 48,  48,  64,  64),
    'crystalRoot':      ( 64,  48,  80,  64),
    'shieldBevelWing':  ( 80,  48,  96,  64),
    'crystalCrownBand': ( 96,  48, 112,  64),
    'stoneJointCore':   (112,  48, 128,  64),
    # Rows 4..7 (y=64..127): 4x Tall 32x64 Feature Strips
    'shieldRune':       (  0,  64,  32, 128),
    'shieldFlute':      ( 32,  64,  64, 128),
    'hornFacetStrip':   ( 64,  64,  96, 128),
    'armorPlateLong':   ( 96,  64, 128, 128),
}

# =============================================================================
# ORIGINAL C2 PALETTE (Obsidian-Indigo Slate + Frosted Glacial Lunar Porcelain)
# =============================================================================
S = [
    ( 18,  22,  32),  # 0: deepest carved ink groove
    ( 25,  30,  42),  # 1: original deep obsidian
    ( 34,  40,  56),  # 2: dark relic slate
    ( 43,  51,  70),  # 3: shadow obsidian-slate
    ( 55,  65,  88),  # 4: original main obsidian-blue stone
    ( 69,  81, 108),  # 5: lit carved slate
    ( 86, 100, 128),  # 6: original moonlight bevel
    (108, 124, 152),  # 7: pale silver-slate highlight
    (136, 154, 180),  # 8: frosted silver stone patina
    (168, 188, 208),  # 9: pale carved lunar ivory-frost (inlay contrast!)
]

C = [
    ( 46,  72,  90),  # 0: deep dark-ice outline (for bold relic contrast!)
    ( 66, 100, 120),  # 1: carved shadow ice groove
    ( 84, 122, 142),  # 2: original cool ice shadow edge
    (108, 148, 168),  # 3: lower ice-blue facet
    (134, 174, 192),  # 4: cool frosted midplane
    (158, 198, 214),  # 5: original main frosted lunar porcelain
    (182, 216, 230),  # 6: bright frosted plane
    (204, 231, 242),  # 7: original upper pale frost plane
    (224, 243, 250),  # 8: snow-crystal ridge
    (239, 250, 254),  # 9: radiant frost highlight
    (251, 254, 255),  # 10: pure lunar white glint
]

A = [
    ( 76, 126, 158),  # 0: deep ice-cyan groove
    (112, 168, 200),  # 1: carved cyan inlay
    (166, 214, 236),  # 2: original bright ice-blue rune glow
    (222, 244, 254),  # 3: luminous pale frost core
    (250, 254, 255),  # 4: blazing core white
]

K = [
    (164, 218, 242),
    (204, 236, 250),
    (234, 248, 254),
    (250, 254, 255),
]


def clamp(v, lo, hi):
    return lo if v < lo else (hi if v > hi else v)


def rgba(rgb, a=255):
    return (int(rgb[0]), int(rgb[1]), int(rgb[2]), int(a))


def hash2(x, y, seed=0):
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFFFFFF) / 4294967296.0


def painterly_cluster(x, y, seed):
    """Painterly 2-3px Minecraft pixel-art shading clusters (like the reference's carved stonework)."""
    bx, by = x // 2, y // 2
    cx, cy = (x + 1) // 3, (y + 1) // 3
    h1 = hash2(bx, by, seed)
    h2 = hash2(cx, cy, seed + 41)
    v = 0
    if h1 > 0.66:
        v += 1
    elif h1 < 0.28:
        v -= 1
    if h2 > 0.72:
        v += 1
    elif h2 < 0.24:
        v -= 1
    return clamp(v, -2, 2)


def fill_tile(px, key, fn):
    x0, y0, x1, y1 = TILE_RECTS[key]
    w, h = x1 - x0, y1 - y0
    for y in range(h):
        for x in range(w):
            col = fn(x, y, w, h)
            if col is not None:
                px[x0 + x, y0 + y] = col


# Shared hand-authored 16x16 Ancient Relic Relief Masks (inspired directly by media_1796638924015_0ecb2342.png)
# 1) Authentic Interlocking Ancient Maze/Meander Groove (directly echoing the pale relief pods in media_1796638924015_0ecb2342.png!)
LABYRINTH_GROOVE_16 = {
    (4,4),(5,4),(6,4),(7,4),(9,4),(10,4),(11,4),
    (4,5),(4,6),(4,7),(11,5),(11,6),(11,7),(7,5),(7,6),(8,6),
    (6,7),(6,8),(9,7),(9,8),(9,9),
    (4,9),(4,10),(4,11),(11,9),(11,10),(11,11),
    (5,11),(6,11),(7,11),(8,11),(9,11),(10,11),
    (6,9),(7,9),(8,9),
}

# 2) Corner Carved Temple Cross Relief (like the reference's bottom-center altar block!)
ALTAR_CROSS_16 = {
    (7,2),(8,2),(7,3),(8,3),(7,4),(8,4),(7,5),(8,5),
    (7,10),(8,10),(7,11),(8,11),(7,12),(8,12),(7,13),(8,13),
    (2,7),(2,8),(3,7),(3,8),(4,7),(4,8),(5,7),(5,8),
    (10,7),(10,8),(11,7),(11,8),(12,7),(12,8),(13,7),(13,8),
    (6,6),(9,6),(6,9),(9,9),
}


def paint_common_cores(px, eye_slit=False):
    def fn_cw(x, y, w, h):
        d = max(abs(x - 7.5), abs(y - 7.5))
        return rgba(K[3] if d <= 4.5 else (K[2] if d <= 6.5 else K[1]))
    fill_tile(px, 'lunarCoreWhite', fn_cw)
    fill_tile(px, 'lunarCoreCyan',  lambda x, y, w, h: rgba(K[1], 102 if (x in (0,15) or y in (0,15)) else 86))
    fill_tile(px, 'coreHullCyan',   lambda x, y, w, h: rgba(K[0], 98 if (x in (0,15) or y in (0,15)) else 82))
    fill_tile(px, 'shaderCloud',    lambda x, y, w, h: rgba(K[2] if y < 6 else K[1], 108))
    fill_tile(px, 'shaderCore',     lambda x, y, w, h: rgba(K[3], 240))

    # Glowing Rune / Vertical Eye-Slit Core (directly echoing the reference's iconic center vertical-slit eye!)
    def fn_rune(x, y, w, h):
        if eye_slit:
            if x in (0, 15) or y in (0, 15):
                return rgba(S[1])
            if x in (1, 14) or y in (1, 14):
                return rgba(C[2])
            if x in (7, 8) and 4 <= y <= 11:
                return rgba(S[0])  # dramatic dark vertical pupil slit!
            if x in (6, 9) and 3 <= y <= 12:
                return rgba(A[4])  # blazing rim catching the slit!
            d = max(abs(x - 7.5), abs(y - 7.5))
            if d <= 4.0:
                return rgba(A[3])
            if d <= 5.8:
                return rgba(A[2])
            return rgba(C[3])
        if x in (0, 15) or y in (0, 15):
            return rgba(C[1])
        d = max(abs(x - 7.5), abs(y - 7.5))
        return rgba(A[4] if d <= 2.5 else (A[3] if d <= 4.8 else (A[2] if d <= 6.2 else C[3])))
    fill_tile(px, 'runeGlow', fn_rune)


# =============================================================================
# VERSION A — 迷宫古纹浮雕版 (Ancient Labyrinth Relief — Direct Reference Translation)
# High-contrast carved pale frost-silver labyrinth inlays framed inside dark
# painterly obsidian-slate armor + carved labyrinth frost-porcelain crystals!
# =============================================================================
def build_variant_A():
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    px = img.load()

    # 1. Painterly Ancient Relic Stone with bold dark borders & pale carved labyrinth/cross inlays
    def paint_relic_stone(key, base, seed, inlay='none', crack=0, glow_crack=False):
        crack1 = {(11,1),(10,2),(10,3),(9,4),(8,5),(8,6),(7,7),(6,8),(6,9),(5,10),(4,11),(4,12),(3,13)}
        crack2 = {(8,6),(9,6),(10,7),(11,8),(6,8),(5,7),(4,7)}

        def fn(x, y, w, h):
            # Painterly dark carved casing
            idx = base + painterly_cluster(x, y, seed)
            if x + y <= 8:
                idx += 1
            elif x + y >= 22:
                idx -= 1
            # Interlocking carved masonry bricks
            if y in (5, 11) and 1 <= x <= 14:
                idx -= 1
            if ((y < 5 and x == 8) or (5 <= y < 11 and x == 4) or (y >= 11 and x == 11)):
                idx -= 1

            # Bold reference dark outer border + bright stepped corner bevel
            if x == 0 or y == 0:
                idx = clamp(base + 2, 2, 7)
            elif x == 15 or y == 15:
                idx = 0
            elif x == 1 or y == 1:
                idx = max(0, base - 2)

            # High-contrast pale frost-silver carved labyrinth inlay panel (signature of reference image!)
            if inlay == 'labyrinth' and 2 <= x <= 13 and 2 <= y <= 13:
                if x in (2, 13) or y in (2, 13):
                    return rgba(S[0])  # bold ink border separating dark frame & pale relief panel!
                if (x, y) in LABYRINTH_GROOVE_16:
                    return rgba(S[5])  # carved mid-slate shadow channel inside pale panel
                if (x - 1, y) in LABYRINTH_GROOVE_16 or (x, y - 1) in LABYRINTH_GROOVE_16:
                    return rgba(C[8])  # crisp snow-frost highlight lip beside groove!
                return rgba(S[9] if (x + y < 15) else S[8])

            if inlay == 'cross' and 2 <= x <= 13 and 2 <= y <= 13:
                if x in (2, 13) or y in (2, 13):
                    return rgba(S[0])
                if (x, y) in ALTAR_CROSS_16:
                    return rgba(C[9] if (x in (7, 8) or y in (7, 8)) else S[8])
                if (x - 1, y) in ALTAR_CROSS_16 or (x, y - 1) in ALTAR_CROSS_16:
                    return rgba(S[4])
                return rgba(S[7] if (x + y < 15) else S[6])

            if inlay == 'socket':
                d = max(abs(x - 7.5), abs(y - 7.5))
                if d <= 1.6:
                    return rgba(S[0])
                if d <= 2.6:
                    return rgba(S[6])
                if d <= 3.6:
                    return rgba(S[1])
                if d <= 4.6:
                    return rgba(S[5])
                if d <= 5.6:
                    return rgba(S[0])

            # Cracks / glowing fissures
            on_c = (crack >= 1 and (x, y) in crack1) or (crack >= 2 and (x, y) in crack2)
            if on_c:
                if glow_crack:
                    return rgba(A[3] if (5 <= x <= 10 and 5 <= y <= 10) else A[2])
                return rgba(S[0])
            if crack >= 1 and ((x - 1, y) in crack1 or (crack >= 2 and (x - 1, y) in crack2)):
                return rgba(A[0] if glow_crack else S[min(8, base + 3)])

            return rgba(S[clamp(idx, 0, 8)])

        fill_tile(px, key, fn)

    paint_relic_stone('moonRock',        4, 11)
    paint_relic_stone('moonRockCracked', 4, 23, crack=1)
    paint_relic_stone('moonRockLight',   5, 37)
    paint_relic_stone('moonRockDark',    3, 41)
    paint_relic_stone('lunarDark',       1, 53)
    paint_relic_stone('moonRockBoulder', 4, 67, crack=2)
    paint_relic_stone('coreVeinRock',    3, 79, crack=2, glow_crack=True)

    paint_relic_stone('shieldTop',        4, 83, inlay='labyrinth')
    paint_relic_stone('shieldTrim',       4, 89)
    paint_relic_stone('clampArmor',       3, 97, inlay='labyrinth')
    paint_relic_stone('armorRiveted',     3, 101, inlay='socket')
    paint_relic_stone('armorCarvedBand',  4, 107, inlay='cross')
    paint_relic_stone('keyholeStone',     4, 113, inlay='labyrinth')
    paint_relic_stone('chalicePlate',     4, 127, inlay='labyrinth')
    paint_relic_stone('diamondBoss',      4, 131, inlay='labyrinth')
    paint_relic_stone('chaliceMedallion', 4, 137, inlay='labyrinth')
    paint_relic_stone('keyholeArch',      4, 149, inlay='cross')
    paint_relic_stone('shieldBevelWing',  4, 151)
    paint_relic_stone('stoneJointCore',   3, 163, inlay='socket')

    def fn_root(x, y, w, h):
        if y >= 9:
            if y == 9:
                return rgba(S[0])
            return rgba(S[clamp(3 + painterly_cluster(x, y, 167), 1, 6)])
        if x in (0, 15) or y == 0:
            return rgba(C[1] if x == 15 else C[8])
        return rgba(C[clamp(5 + painterly_cluster(x, y, 169), 3, 8)])
    fill_tile(px, 'crystalRoot', fn_root)

    # 2. Carved Labyrinth Frost-Porcelain Crystals (bold relic dark-ice border + carved maze channels!)
    def paint_relic_crystal(key, base, maze=True):
        def fn(x, y, w, h):
            idx = base + (1 if (x + y <= 11) else (-1 if (x + y >= 21) else 0))
            if x == 0 or y == 0:
                return rgba(C[min(10, base + 3)])
            if x == 15 or y == 15:
                return rgba(C[0])
            if x == 1 or y == 1 or x == 14 or y == 14:
                return rgba(C[1] if (x == 14 or y == 14) else C[2])
            if maze:
                if (x, y) in LABYRINTH_GROOVE_16:
                    return rgba(C[max(1, base - 3)])
                if (x - 1, y) in LABYRINTH_GROOVE_16 or (x, y - 1) in LABYRINTH_GROOVE_16:
                    idx = min(10, base + 3)
            else:
                if (x, y) in ALTAR_CROSS_16:
                    return rgba(C[min(10, base + 3)])
                if (x - 1, y) in ALTAR_CROSS_16 or (x, y - 1) in ALTAR_CROSS_16:
                    return rgba(C[max(1, base - 2)])
            return rgba(C[clamp(idx, 1, 10)])
        fill_tile(px, key, fn)

    paint_relic_crystal('moonglassDark',    4, maze=True)
    paint_relic_crystal('moonglass',        6, maze=True)
    paint_relic_crystal('moonglassRidge',   7, maze=False)
    paint_relic_crystal('moonglassBright',  8, maze=False)
    paint_relic_crystal('moonglassDiamond', 7, maze=False)
    paint_relic_crystal('crystalCrownBand', 7, maze=False)
    paint_common_cores(px, eye_slit=False)

    # 3. Tall 32x64 Strips (A: Carved Labyrinth Frost Panels + Relic Kite-Shield)
    def fn_horn_A(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        base = 7 if gy < 12 else (6 if gy < 22 else 5)
        if gx == 0 or gy == 0:
            return rgba(C[9])
        if gx == 15 or gy == 31:
            return rgba(C[0])
        if gx in (1, 14) or gy in (1, 30):
            return rgba(C[2])
        ly = gy % 16
        if (gx, ly) in LABYRINTH_GROOVE_16:
            return rgba(C[max(1, base - 3)])
        if (gx - 1, ly) in LABYRINTH_GROOVE_16 or (gx, ly - 1) in LABYRINTH_GROOVE_16:
            return rgba(C[min(10, base + 3)])
        idx = base + (1 if gx < 7 else -1)
        return rgba(C[clamp(idx, 2, 9)])
    fill_tile(px, 'hornFacetStrip', fn_horn_A)

    def fn_shield_A(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        if gx == 0 or gy == 0:
            return rgba(S[7])
        if gx == 15 or gy == 31:
            return rgba(S[0])
        if gx in (2, 13) and 2 <= gy <= 29:
            return rgba(S[0])
        if 3 <= gx <= 12 and 3 <= gy <= 28:
            ly = gy % 16
            if gx in (7, 8) and 4 <= gy <= 27:
                return rgba(A[3] if gy % 5 == 0 else A[2])
            if gx in (6, 9) and 4 <= gy <= 27:
                return rgba(S[0])
            if (gx, ly) in LABYRINTH_GROOVE_16:
                return rgba(S[4])
            if (gx - 1, ly) in LABYRINTH_GROOVE_16:
                return rgba(S[9])
            return rgba(S[8] if gx < 8 else S[7])
        return rgba(S[clamp(3 + painterly_cluster(gx, gy, 211), 1, 6)])
    fill_tile(px, 'shieldRune', fn_shield_A)

    def fn_flute_A(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        pat = [0, 7, 5, 4, 2, 0, 7, 5, 4, 2, 0, 7, 5, 4, 2, 0]
        idx = pat[gx] + (1 if painterly_cluster(gx, gy, 223) > 0 else 0)
        if gy in (0, 16):
            idx = 7
        elif gy in (15, 31):
            idx = 0
        return rgba(S[clamp(idx, 0, 8)])
    fill_tile(px, 'shieldFlute', fn_flute_A)
    fill_tile(px, 'armorPlateLong', fn_flute_A)

    out = OUT_DIR / 'relic_vA.png'
    img.save(out)
    return out


# =============================================================================
# VERSION B — 纵棱神柱镶板版 (Fluted Temple Pillar & Clean Bevel Inlay)
# Translates the reference's pale parallel fluted arm/shoulder panels + rich
# painterly beveled obsidian stone framing into clean monumental readability!
# =============================================================================
def build_variant_B():
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    px = img.load()

    def paint_fluted_stone(key, base, seed, fluted=False, horiz=False, socket=False, crack=0, glow=False):
        crack1 = {(10,2),(10,3),(9,4),(8,5),(8,6),(7,7),(6,8),(6,9),(5,10),(4,11),(4,12)}

        def fn(x, y, w, h):
            idx = base + painterly_cluster(x, y, seed)
            if x + y <= 9:
                idx += 1
            elif x + y >= 22:
                idx -= 1

            if x == 0 or y == 0:
                idx = clamp(base + 2, 2, 7)
            elif x == 15 or y == 15:
                idx = 0
            elif x == 1 or y == 1:
                idx = max(0, base - 1)

            # Signature Reference Parallel Fluted Pale Panel framed inside dark carved stone!
            if fluted and 2 <= x <= 13 and 2 <= y <= 13:
                if x in (2, 13) or y in (2, 13):
                    return rgba(S[0])
                coord = y if horiz else x
                m = coord % 3
                if m == 0:
                    return rgba(S[5])   # shadow flute groove
                if m == 1:
                    return rgba(C[8] if (x + y < 16) else S[9])  # bright crisp flute rib!
                return rgba(S[8])

            if socket and 2 <= x <= 13 and 2 <= y <= 13:
                d = max(abs(x - 7.5), abs(y - 7.5))
                if d <= 1.5:
                    return rgba(S[0])
                if d <= 2.6:
                    return rgba(S[7])
                if d <= 3.6:
                    return rgba(S[1])
                if d <= 4.6:
                    return rgba(S[5])
                if d <= 5.6:
                    return rgba(S[0])

            if crack >= 1 and (x, y) in crack1:
                return rgba(A[3] if glow else S[0])
            if crack >= 1 and (x - 1, y) in crack1:
                return rgba(A[1] if glow else S[min(8, base + 3)])

            return rgba(S[clamp(idx, 0, 8)])

        fill_tile(px, key, fn)

    paint_fluted_stone('moonRock',        4, 13)
    paint_fluted_stone('moonRockCracked', 4, 29, crack=1)
    paint_fluted_stone('moonRockLight',   5, 43, fluted=True, horiz=True)
    paint_fluted_stone('moonRockDark',    3, 57)
    paint_fluted_stone('lunarDark',       1, 71)
    paint_fluted_stone('moonRockBoulder', 4, 83, crack=1)
    paint_fluted_stone('coreVeinRock',    3, 97, crack=1, glow=True)

    paint_fluted_stone('shieldTop',        4, 101, fluted=True, horiz=True)
    paint_fluted_stone('shieldTrim',       4, 109, fluted=True, horiz=False)
    paint_fluted_stone('clampArmor',       4, 113, fluted=True, horiz=True)
    paint_fluted_stone('armorRiveted',     3, 127, socket=True)
    paint_fluted_stone('armorCarvedBand',  4, 131, fluted=True, horiz=False)
    paint_fluted_stone('keyholeStone',     4, 137, fluted=True, horiz=True)
    paint_fluted_stone('chalicePlate',     4, 149, fluted=True, horiz=True)
    paint_fluted_stone('diamondBoss',      4, 151, socket=True)
    paint_fluted_stone('chaliceMedallion', 4, 163, socket=True)
    paint_fluted_stone('keyholeArch',      4, 167, fluted=True, horiz=False)
    paint_fluted_stone('shieldBevelWing',  4, 173, fluted=True, horiz=False)
    paint_fluted_stone('stoneJointCore',   3, 179, socket=True)

    fill_tile(px, 'crystalRoot', lambda x, y, w, h: rgba(S[0] if y == 9 else (S[clamp(3 + painterly_cluster(x,y,181), 1, 6)] if y > 9 else C[clamp(6 + (1 if x%3==1 else -1), 3, 9)])))

    # 2. Clean Architectural Fluted Frost-Porcelain Crystals (crisp dark-ice border + parallel crystal ribs!)
    def paint_fluted_crystal(key, base, horiz=False):
        def fn(x, y, w, h):
            if x == 0 or y == 0:
                return rgba(C[min(10, base + 3)])
            if x == 15 or y == 15:
                return rgba(C[0])
            if x in (1, 14) or y in (1, 14):
                return rgba(C[2] if (x == 1 or y == 1) else C[1])
            if x in (2, 13) or y in (2, 13):
                return rgba(C[min(10, base + 2)] if (x == 2 or y == 2) else C[max(1, base - 2)])
            coord = y if horiz else x
            m = coord % 3
            idx = base + (2 if m == 1 else (-1 if m == 0 else 0))
            if x + y <= 11:
                idx += 1
            elif x + y >= 22:
                idx -= 1
            return rgba(C[clamp(idx, 1, 10)])
        fill_tile(px, key, fn)

    paint_fluted_crystal('moonglassDark',    4)
    paint_fluted_crystal('moonglass',        6)
    paint_fluted_crystal('moonglassRidge',   7)
    paint_fluted_crystal('moonglassBright',  8, horiz=True)
    paint_fluted_crystal('moonglassDiamond', 7, horiz=True)
    paint_fluted_crystal('crystalCrownBand', 8, horiz=True)
    paint_common_cores(px, eye_slit=False)

    # 3. Tall 32x64 Fluted Temple Pillar & Crystal Column Strips
    def fn_horn_B(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        base = 7 if gy < 11 else (6 if gy < 22 else 5)
        if gx == 0 or gy == 0:
            return rgba(C[10])
        if gx == 15 or gy == 31:
            return rgba(C[0])
        if gx in (1, 14) or gy in (1, 30):
            return rgba(C[1])
        if gy in (2, 29):
            return rgba(C[min(10, base + 3)])
        # 3 clean bold carved longitudinal crystal flutes inside dark-ice bevel!
        pat = [1, 2, 8, 6, 4, 2, 9, 8, 7, 5, 2, 8, 6, 4, 1, 0]
        idx = clamp(pat[gx] + (1 if gy < 10 else (-1 if gy > 24 else 0)), 1, 10)
        if gy == 15:
            idx = max(1, idx - 3)
        elif gy == 16:
            idx = min(10, idx + 2)
        return rgba(C[idx])
    fill_tile(px, 'hornFacetStrip', fn_horn_B)

    def fn_shield_B(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        if gx == 0 or gy == 0:
            return rgba(S[7])
        if gx == 15 or gy == 31:
            return rgba(S[0])
        if gx in (2, 13) and 2 <= gy <= 29:
            return rgba(S[0])
        if 3 <= gx <= 12 and 3 <= gy <= 28:
            if gx in (7, 8) and 4 <= gy <= 27:
                return rgba(A[4] if gy in (5, 13, 21) else A[2])
            if gx in (6, 9) and 4 <= gy <= 27:
                return rgba(S[0])
            # Clean horizontal carved pale-frost flutes flanking the glowing central spine!
            m = gy % 3
            return rgba(S[9] if m == 1 else (S[5] if m == 0 else S[7]))
        return rgba(S[clamp(3 + painterly_cluster(gx, gy, 231), 1, 5)])
    fill_tile(px, 'shieldRune', fn_shield_B)

    def fn_flute_B(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        if gx in (0, 15) or gy in (0, 31):
            return rgba(S[7] if (gx == 0 or gy == 0) else S[0])
        m = gy % 3
        if 2 <= gx <= 13 and 2 <= gy <= 29:
            if gx in (2, 13) or gy in (2, 29):
                return rgba(S[0])
            return rgba(S[7] if m == 1 else (S[2] if m == 0 else S[5]))
        return rgba(S[3])
    fill_tile(px, 'shieldFlute', fn_flute_B)
    fill_tile(px, 'armorPlateLong', fn_flute_B)

    out = OUT_DIR / 'relic_vB.png'
    img.save(out)
    return out


# =============================================================================
# VERSION C — 霜蚀风化古碑版 (Frost-Weathered Ancient Relic Masonry)
# Translates the reference's rich mossy-green painterly stonework & bright edge
# patina into weathered obsidian-indigo stone kissed by pale frost-silver patina!
# =============================================================================
def build_variant_C():
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    px = img.load()

    def paint_weathered(key, base, seed, patina=True, cross=False, crack=0, glow=False):
        crack1 = {(11,2),(10,3),(9,4),(9,5),(8,6),(7,7),(7,8),(6,9),(5,10),(4,11),(4,12)}
        crack2 = {(8,6),(9,7),(10,7),(11,8),(6,9),(5,9),(4,8)}

        def fn(x, y, w, h):
            # Stepped ancient weathered stone blocks (like the reference's inner carved ribs!)
            brick_row = y // 4
            brick_off = 3 if (brick_row & 1) else 0
            bx = (x + brick_off) % 6
            by = y % 4
            idx = base + painterly_cluster(x, y, seed)
            if by == 0:
                idx += 1
            elif by == 3 or bx == 5:
                idx -= 2
            elif bx == 0:
                idx += 1

            # Pale frost-silver lunar patina creeping along top/left edges (translating reference's moss patina!)
            if patina:
                edge_dist = min(x, y)
                p_noise = hash2(x >> 1, y >> 1, seed + 77)
                if (edge_dist <= 1 and p_noise > 0.32) or (edge_dist <= 3 and p_noise > 0.72):
                    return rgba(S[8] if p_noise > 0.58 else S[7])

            if x == 0 or y == 0:
                idx = max(idx, base + 2)
            elif x == 15 or y == 15:
                idx = 0

            if cross and 2 <= x <= 13 and 2 <= y <= 13:
                if x in (2, 13) or y in (2, 13):
                    return rgba(S[0])
                if (x, y) in ALTAR_CROSS_16:
                    return rgba(S[9] if (x + y < 16) else S[8])
                if (x - 1, y) in ALTAR_CROSS_16 or (x, y - 1) in ALTAR_CROSS_16:
                    return rgba(S[1])

            on_c = (crack >= 1 and (x, y) in crack1) or (crack >= 2 and (x, y) in crack2)
            if on_c:
                return rgba(A[3] if glow else S[0])
            if crack >= 1 and ((x - 1, y) in crack1 or (crack >= 2 and (x - 1, y) in crack2)):
                return rgba(A[1] if glow else S[8])

            return rgba(S[clamp(idx, 0, 8)])

        fill_tile(px, key, fn)

    paint_weathered('moonRock',        4, 17, patina=True)
    paint_weathered('moonRockCracked', 4, 31, patina=True, crack=1)
    paint_weathered('moonRockLight',   5, 47, patina=True)
    paint_weathered('moonRockDark',    3, 59, patina=False)
    paint_weathered('lunarDark',       1, 73, patina=False)
    paint_weathered('moonRockBoulder', 4, 89, patina=True, crack=2)
    paint_weathered('coreVeinRock',    3, 103, patina=True, crack=2, glow=True)

    paint_weathered('shieldTop',        4, 107, patina=True, cross=True)
    paint_weathered('shieldTrim',       4, 113, patina=True)
    paint_weathered('clampArmor',       4, 127, patina=True, cross=True)
    paint_weathered('armorRiveted',     3, 131, patina=True)
    paint_weathered('armorCarvedBand',  5, 139, patina=True, cross=True)
    paint_weathered('keyholeStone',     4, 149, patina=True, cross=True)
    paint_weathered('chalicePlate',     4, 157, patina=True, cross=True)
    paint_weathered('diamondBoss',      4, 163, patina=True, cross=True)
    paint_weathered('chaliceMedallion', 4, 173, patina=True, cross=True)
    paint_weathered('keyholeArch',      4, 179, patina=True)
    paint_weathered('shieldBevelWing',  4, 181, patina=True)
    paint_weathered('stoneJointCore',   3, 191, patina=False)

    fill_tile(px, 'crystalRoot', lambda x, y, w, h: rgba(S[0] if y == 9 else (S[clamp(3 + painterly_cluster(x,y,193), 1, 7)] if y > 9 else C[clamp(5 + painterly_cluster(x,y,197), 2, 9)])))

    # 2. Craggy Ancient Carved Glacier Crystal (layered mineral strata + painterly patina shadows!)
    def paint_weathered_crystal(key, base, seed):
        def fn(x, y, w, h):
            idx = base + painterly_cluster(x, y, seed)
            # Layered stepped glacial strata
            if (x + y) in (7, 8, 17, 18):
                idx += 2
            elif (x + y) in (9, 19):
                idx -= 2
            if x == 0 or y == 0:
                idx = min(10, base + 3)
            elif x == 15 or y == 15:
                idx = 0
            elif x == 1 or y == 1:
                idx = min(10, base + 2)
            elif x == 14 or y == 14:
                idx = 1
            return rgba(C[clamp(idx, 0, 10)])
        fill_tile(px, key, fn)

    paint_weathered_crystal('moonglassDark',    3, 211)
    paint_weathered_crystal('moonglass',        5, 223)
    paint_weathered_crystal('moonglassRidge',   6, 227)
    paint_weathered_crystal('moonglassBright',  8, 229)
    paint_weathered_crystal('moonglassDiamond', 7, 233)
    paint_weathered_crystal('crystalCrownBand', 7, 239)
    paint_common_cores(px, eye_slit=False)

    # 3. Tall 32x64 Weathered Relic & Glacier Strips (with crisp dark-ice outer framing!)
    def fn_horn_C(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        base = 7 if gy < 10 else (6 if gy < 22 else 4)
        idx = base + painterly_cluster(gx, gy, 241)
        if gx in (0, 15) or gy in (0, 31):
            return rgba(C[0] if (gx == 15 or gy == 31) else C[1])
        if gx == 1 or gy == 1:
            return rgba(C[10])
        if gx == 14 or gy == 30:
            return rgba(C[1])
        # Diagonal carved glacial fractures & bright stepped edges
        d = (gx + gy) % 10
        if d == 3:
            idx -= 2
        elif d == 2:
            idx += 2
        if gx in (6, 7):
            idx += 1
        return rgba(C[clamp(idx, 1, 10)])
    fill_tile(px, 'hornFacetStrip', fn_horn_C)

    def fn_shield_C(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        if gx == 0 or gy == 0:
            return rgba(S[8])
        if gx == 15 or gy == 31:
            return rgba(S[0])
        if gx in (7, 8) and 4 <= gy <= 27:
            return rgba(A[4] if gy % 6 == 0 else A[2])
        if gx in (6, 9) and 4 <= gy <= 27:
            return rgba(S[0])
        brick_off = 3 if ((gy // 4) & 1) else 0
        idx = 4 + painterly_cluster(gx, gy, 251)
        if gy % 4 == 3 or (gx + brick_off) % 6 == 5:
            idx -= 2
        elif gy % 4 == 0:
            idx += 1
        if gx <= 2 or gx >= 13:
            if hash2(gx, gy, 257) > 0.55:
                idx = 8
        return rgba(S[clamp(idx, 0, 8)])
    fill_tile(px, 'shieldRune', fn_shield_C)
    fill_tile(px, 'shieldFlute', fn_shield_C)
    fill_tile(px, 'armorPlateLong', fn_shield_C)

    out = OUT_DIR / 'relic_vC.png'
    img.save(out)
    return out


# =============================================================================
# VERSION D — 渊瞳秘仪高对比精雕版 (High-Contrast Abyssal Eye & Bold-Outlined Crystal)
# Deep velvety dark obsidian-indigo relief plates + concentric sockets + vertical
# glowing eye-slit cores + bold dark-outlined jewel-cut frosted crystals!
# =============================================================================
def build_variant_D():
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    px = img.load()

    def paint_abyss_stone(key, base, seed, motif='frame', crack=0, glow=False):
        crack1 = {(10,2),(9,3),(9,4),(8,5),(7,6),(7,7),(6,8),(6,9),(5,10),(4,11),(4,12)}

        def fn(x, y, w, h):
            idx = base + (1 if painterly_cluster(x, y, seed) > 0 else (-1 if painterly_cluster(x, y, seed) < 0 else 0))
            if x + y <= 9:
                idx += 1
            elif x + y >= 23:
                idx -= 1

            # Bold dark ink outer rim + crisp silver highlight just inside
            if x in (0, 15) or y in (0, 15):
                return rgba(S[0])
            if x == 1 or y == 1:
                idx = clamp(base + 3, 4, 8)
            elif x == 14 or y == 14:
                idx = 1

            if motif == 'socket':
                d = max(abs(x - 7.5), abs(y - 7.5))
                if d <= 1.5:
                    return rgba(A[2] if glow else S[0])
                if d <= 2.6:
                    return rgba(S[0])
                if d <= 3.7:
                    return rgba(S[7])
                if d <= 4.7:
                    return rgba(S[1])
                if d <= 5.7:
                    return rgba(S[5])
            elif motif == 'eye':
                # Hypnotic glowing vertical-slit eye carved into dark obsidian medallion!
                d = max(abs(x - 7.5), abs(y - 7.5))
                if x in (7, 8) and 4 <= y <= 11:
                    return rgba(S[0])  # dark pupil slit
                if x in (6, 9) and 4 <= y <= 11:
                    return rgba(A[4])  # blazing rim
                if d <= 4.2:
                    return rgba(A[2])
                if d <= 5.2:
                    return rgba(S[0])
                if d <= 6.2:
                    return rgba(S[8])
            elif motif == 'frame':
                if x in (3, 12) and 3 <= y <= 12 or y in (3, 12) and 3 <= x <= 12:
                    return rgba(S[8] if (x == 3 or y == 3) else S[6])
                if x in (4, 11) and 4 <= y <= 11 or y in (4, 11) and 4 <= x <= 11:
                    return rgba(S[0])

            if crack >= 1 and (x, y) in crack1:
                return rgba(A[3] if glow else S[0])
            if crack >= 1 and (x - 1, y) in crack1:
                return rgba(A[1] if glow else S[7])

            return rgba(S[clamp(idx, 0, 8)])

        fill_tile(px, key, fn)

    paint_abyss_stone('moonRock',        3, 19, motif='none')
    paint_abyss_stone('moonRockCracked', 3, 37, motif='none', crack=1)
    paint_abyss_stone('moonRockLight',   4, 53, motif='frame')
    paint_abyss_stone('moonRockDark',    2, 61, motif='none')
    paint_abyss_stone('lunarDark',       1, 79, motif='none')
    paint_abyss_stone('moonRockBoulder', 3, 83, motif='none', crack=1)
    paint_abyss_stone('coreVeinRock',    2, 97, motif='none', crack=1, glow=True)

    paint_abyss_stone('shieldTop',        3, 101, motif='frame')
    paint_abyss_stone('shieldTrim',       3, 109, motif='frame')
    paint_abyss_stone('clampArmor',       3, 113, motif='socket')
    paint_abyss_stone('armorRiveted',     2, 127, motif='socket')
    paint_abyss_stone('armorCarvedBand',  3, 131, motif='frame')
    paint_abyss_stone('keyholeStone',     3, 137, motif='eye')
    paint_abyss_stone('chalicePlate',     3, 149, motif='eye')
    paint_abyss_stone('diamondBoss',      3, 151, motif='socket', glow=True)
    paint_abyss_stone('chaliceMedallion', 3, 163, motif='eye')
    paint_abyss_stone('keyholeArch',      3, 167, motif='frame')
    paint_abyss_stone('shieldBevelWing',  3, 173, motif='frame')
    paint_abyss_stone('stoneJointCore',   2, 179, motif='socket')

    fill_tile(px, 'crystalRoot', lambda x, y, w, h: rgba(S[0] if y in (9, 15) or x in (0, 15) else (S[3] if y > 9 else C[clamp(6 + (2 if y < 4 else 0), 2, 10)])))

    # 2. Bold Dark-Outlined High-Contrast Jewel-Cut Frosted Crystals!
    def paint_high_contrast_crystal(key, base, diamond=False):
        def fn(x, y, w, h):
            # Bold 1px deep dark-ice outline all around (signature high-craft MC mob readability!)
            if x in (0, 15) or y in (0, 15):
                return rgba(C[0])
            if x == 1 or y == 1:
                return rgba(C[min(10, base + 3)])
            if x == 14 or y == 14:
                return rgba(C[1])
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            md = dx + dy
            if diamond:
                if md <= 2.6:
                    return rgba(C[10])
                if md <= 4.6:
                    return rgba(C[8] if (x + y < 15) else C[6])
                if md <= 6.2:
                    return rgba(C[1])  # crisp recessed diamond facet line!
                return rgba(C[base])
            # Cross-faceted jewel crystal with bright bevel lip & crisp inner shadow
            if (x, y) in ALTAR_CROSS_16:
                return rgba(C[min(10, base + 3)])
            if (x - 1, y) in ALTAR_CROSS_16 or (x, y - 1) in ALTAR_CROSS_16:
                return rgba(C[max(1, base - 3)])
            idx = base + (1 if x + y < 14 else -1)
            return rgba(C[clamp(idx, 1, 10)])
        fill_tile(px, key, fn)

    paint_high_contrast_crystal('moonglassDark',    4)
    paint_high_contrast_crystal('moonglass',        6)
    paint_high_contrast_crystal('moonglassRidge',   7, diamond=True)
    paint_high_contrast_crystal('moonglassBright',  8, diamond=True)
    paint_high_contrast_crystal('moonglassDiamond', 7, diamond=True)
    paint_high_contrast_crystal('crystalCrownBand', 8, diamond=True)
    paint_common_cores(px, eye_slit=True)

    # 3. Tall 32x64 Bold-Outlined Crystal & Abyssal Armor Strips
    def fn_horn_D(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        base = 7 if gy < 10 else (6 if gy < 22 else 5)
        if gx in (0, 15) or gy in (0, 31):
            return rgba(C[0])  # bold dark-ice comic/MC relic outline!
        if gx == 1 or gy == 1:
            return rgba(C[10])
        if gx == 14 or gy == 30:
            return rgba(C[1])
        # Stepped recessed geometric diamond-cross prism inside bold dark outline
        ly = gy % 16
        if gx in (7, 8) and 3 <= gy <= 28:
            return rgba(C[10] if gy % 4 != 0 else C[8])
        if gx in (6, 9) and 3 <= gy <= 28:
            return rgba(C[max(1, base - 3)])
        if gy in (7, 8, 23, 24) and 3 <= gx <= 12:
            return rgba(C[min(10, base + 2)])
        if gy in (6, 22) and 3 <= gx <= 12:
            return rgba(C[1])
        return rgba(C[clamp(base + (1 if gx < 8 else -1), 2, 9)])
    fill_tile(px, 'hornFacetStrip', fn_horn_D)

    def fn_shield_D(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        if gx in (0, 15) or gy in (0, 31):
            return rgba(S[0])
        if gx == 1 or gy == 1:
            return rgba(S[8])
        if gx in (3, 12) and 3 <= gy <= 28:
            return rgba(S[7] if gx == 3 else S[5])
        if gx in (4, 11) and 3 <= gy <= 28:
            return rgba(S[0])
        if gx in (7, 8) and 5 <= gy <= 26:
            return rgba(S[0] if (10 <= gy <= 14) else A[3])  # eye slit accent on shield spine!
        if gx in (6, 9) and 5 <= gy <= 26:
            return rgba(A[4] if (10 <= gy <= 14) else S[0])
        return rgba(S[3 if gx < 8 else 2])
    fill_tile(px, 'shieldRune', fn_shield_D)
    fill_tile(px, 'shieldFlute', fn_shield_D)
    fill_tile(px, 'armorPlateLong', fn_shield_D)

    out = OUT_DIR / 'relic_vD.png'
    img.save(out)
    return out


# =============================================================================
# HYBRID D+C — Dark Armor / Stone / Sockets / Eyes from D + Glacial Crystal from C
# =============================================================================
def build_variant_DC():
    img_d = Image.open(OUT_DIR / 'relic_vD.png').convert('RGBA')
    img_c = Image.open(OUT_DIR / 'relic_vC.png').convert('RGBA')

    # Start from full D (all dark obsidian armor, concentric sockets, glowing eye slits, core halos)
    out_img = img_d.copy()

    # Copy all glacial crystal tiles strictly from C
    glacial_tiles = [
        'moonglassDark',
        'moonglass',
        'moonglassRidge',
        'moonglassBright',
        'moonglassDiamond',
        'crystalCrownBand',
        'hornFacetStrip',
    ]
    for key in glacial_tiles:
        rect = TILE_RECTS[key]
        crop = img_c.crop(rect)
        out_img.paste(crop, rect[:2])

    # Hybrid crystalRoot (64,48..80,64): bottom obsidian socket from D (y>=9) + top glacial crystal from C (y<9)
    rx0, ry0, rx1, ry1 = TILE_RECTS['crystalRoot']
    c_top = img_c.crop((rx0, ry0, rx1, ry0 + 9))
    out_img.paste(c_top, (rx0, ry0))

    out = OUT_DIR / 'relic_vDC.png'
    out_img.save(out)
    return out


if __name__ == '__main__':
    print('A:', build_variant_A())
    print('B:', build_variant_B())
    print('C:', build_variant_C())
    print('D:', build_variant_D())
    print('DC:', build_variant_DC())
