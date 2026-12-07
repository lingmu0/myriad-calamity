"""Paint 3 dedicated 128x128 Minecraft pixel-art atlases for Celestial Champion P1, P2, and P3,
faithfully matching the color palettes and texture patterns of the 3 uploaded reference sheets
without altering any 3D model geometry or UV coordinates.
"""
from pathlib import Path
from PIL import Image

OUT_DIR = Path(r'C:\Users\123\.gemini\antigravity\brain\92500da1-522c-46fc-9a58-7dfee75f92c8\scratch\refined_preview')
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
    # Row 3 (y=48..63): Architectural & Energy Vein Tiles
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


def clamp(v, lo, hi):
    return lo if v < lo else (hi if v > hi else v)


def hash2(x, y, seed=0):
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFFFFFF) / 4294967296.0


def stone_grain(x, y, seed):
    bx, by = x >> 1, y >> 1
    h1 = hash2(bx, by, seed)
    h2 = hash2(x, y, seed + 29)
    d = 0
    if h1 > 0.72:
        d += 1
    elif h1 < 0.25:
        d -= 1
    if h2 > 0.87:
        d += 1
    elif h2 < 0.13:
        d -= 1
    return clamp(d, -1, 1)


def rgba(rgb, a=255):
    return (int(rgb[0]), int(rgb[1]), int(rgb[2]), int(a))


def fill_tile(px, key, fn):
    x0, y0, x1, y1 = TILE_RECTS[key]
    w, h = x1 - x0, y1 - y0
    for y in range(h):
        for x in range(w):
            col = fn(x, y, w, h)
            if col is not None:
                px[x0 + x, y0 + y] = col


# =============================================================================
# PHASE 1 ATLAS — Weathered Charcoal Deepslate + Chalky Frost Patches
#                 + Carved Steel-Blue Boulder Veins + Diagonal Striped Legs
#                 + Luminous Sky-Ice-Blue Core Cracks & Horizontal Light Bars
# =============================================================================
def build_p1_atlas():
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    px = img.load()

    # Sampled directly from P1 reference (media_1796577537959_21766e75.jpg)
    S = [
        (22, 22, 28),    # 0: deep fissure charcoal
        (32, 32, 39),    # 1: dark charcoal-basalt
        (46, 46, 54),    # 2: shadow deepslate
        (60, 60, 69),    # 3: main weathered deepslate
        (76, 76, 86),    # 4: mid-lit stone
        (96, 97, 107),   # 5: beveled stone highlight
        (124, 125, 133), # 6: pale weathered stone rim
        (164, 165, 172), # 7: chalky mineral frost patch (signature P1 ref!)
    ]
    # Cool steel-blue armor stripe & tribal vein ramp
    B = [
        (42, 52, 66),    # 0: dark steel-blue shade
        (58, 72, 92),    # 1: carved boulder vein steel-blue
        (76, 94, 118),   # 2: diagonal leg stripe steel-blue
        (102, 124, 152), # 3: lit steel-blue bevel
    ]
    # Dormant sky-ice-blue glowing core & horizontal chest bars
    G = [
        (64, 124, 180),  # 0: outer blue glow bleed
        (98, 168, 228),  # 1: bright sky-blue energy
        (146, 208, 250), # 2: luminous ice-blue bar
        (216, 242, 255), # 3: glowing white-blue center
    ]

    # 1. Weathered Boulder Deepslate with chalky frost corner patches & carved steel-blue swirl veins
    def paint_p1_boulder(key, base, seed, crack=0, glow_crack=False, blue_vein=False, frost=False):
        crack1 = {(10,1),(10,2),(9,3),(9,4),(8,5),(7,6),(7,7),(6,8),(5,9),(5,10),(4,11),(4,12),(3,13)}
        crack2 = {(8,5),(9,6),(10,7),(11,7),(6,8),(5,8),(4,7),(3,7)}
        vein_pts = {(2,4),(3,4),(4,5),(5,6),(6,6),(7,7),(8,8),(9,8),(10,9),(11,10),(12,11),(13,11),(9,7),(10,6),(11,5)}
        frost_pts = {(2,2),(3,2),(2,3),(4,2),(3,3),(12,12),(13,12),(12,13)}

        def fn(x, y, w, h):
            idx = base + stone_grain(x, y, seed)
            if x + y <= 7:
                idx += 1
            elif x + y >= 23:
                idx -= 1
            # Block masonry ledge
            if y == 6 and 2 <= x <= 13:
                idx -= 1
            elif y == 7 and 2 <= x <= 13 and x % 3 != 0:
                idx += 1
            if x == 0 or y == 0:
                idx = max(idx, base + 2)
            elif x == 15 or y == 15:
                idx = min(idx, base - 2)
            elif x == 1 and y == 1:
                idx = min(6, base + 3)

            # Chalky weathered frost patches like top-left & corners of P1 reference!
            if frost and (x, y) in frost_pts:
                h_f = hash2(x, y, seed + 5)
                return rgba(S[7] if h_f > 0.4 else S[6])

            # Subtle steel-blue carved tribal swirl vein across boulder face
            if blue_vein and (x, y) in vein_pts:
                return rgba(B[2] if (x + y) % 2 == 0 else B[1])

            # Deep tectonic crack (or glowing sky-blue crevice!)
            on_c = (crack >= 1 and (x, y) in crack1) or (crack >= 2 and (x, y) in crack2)
            if on_c:
                if glow_crack:
                    heart = (5 <= x <= 9 and 5 <= y <= 10)
                    return rgba(G[3] if heart and (x + y) % 2 == 0 else G[2])
                return rgba(S[0])
            adj_c = (crack >= 1 and (x + 1, y) in crack1) or (crack >= 2 and (x + 1, y) in crack2)
            if adj_c:
                if glow_crack:
                    return rgba(G[0])
                idx = min(6, base + 2)
            return rgba(S[clamp(idx, 0, 6)])

        fill_tile(px, key, fn)

    paint_p1_boulder('moonRock',        3, 11, blue_vein=True, frost=True)
    paint_p1_boulder('moonRockCracked', 3, 23, crack=1, blue_vein=True, frost=True)
    paint_p1_boulder('moonRockLight',   4, 37, blue_vein=False, frost=True)
    paint_p1_boulder('moonRockDark',    2, 41, blue_vein=True)
    paint_p1_boulder('lunarDark',       1, 53)
    paint_p1_boulder('moonRockBoulder', 3, 67, crack=2, glow_crack=False, blue_vein=True, frost=True)
    paint_p1_boulder('coreVeinRock',    2, 79, crack=2, glow_crack=True)

    # 2. P1 Armored Plates with weathered charcoal & steel-blue beveled trim
    def paint_p1_armor(key, base, stripe=False, bars=False, trim_blue=False):
        def fn(x, y, w, h):
            idx = base + stone_grain(x, y, base * 17 + 3)
            if x + y <= 9:
                idx += 1
            elif x + y >= 22:
                idx -= 1

            # Bold chunky diagonal steel-blue & dark charcoal stripes (exact P1 leg pattern!)
            if stripe:
                band = (x + y) % 10
                if band in (0, 1, 2):
                    bidx = 3 if band == 0 else (2 if band == 1 else 1)
                    if x == 15 or y == 15:
                        bidx = 0
                    return rgba(B[bidx])
                elif band == 3:
                    return rgba(S[0])

            if x == 0 or y == 0:
                idx = base + 2
            elif x == 15 or y == 15:
                idx = base - 2
            elif x == 2 or x == 13 or y == 2 or y == 13:
                if trim_blue:
                    return rgba(B[2] if (x == 2 or y == 2) else B[1])
                idx = (base - 2) if (x == 2 or y == 2) else (base + 1)

            # 3 horizontal glowing sky-blue light bars (signature P1 front chest core!)
            if bars and 4 <= x <= 11:
                if y in (4, 5, 8, 9, 12, 13):
                    if y in (4, 8, 12):
                        return rgba(G[3] if 6 <= x <= 9 else G[2])
                    return rgba(G[1])
                if y in (3, 6, 7, 10, 11, 14):
                    return rgba(S[0])
            if bars and x in (3, 12) and 3 <= y <= 14:
                return rgba(S[0])

            return rgba(S[clamp(idx, 0, 6)])

        fill_tile(px, key, fn)

    paint_p1_armor('shieldTop',        4, trim_blue=True)
    paint_p1_armor('shieldTrim',       3, stripe=True)
    paint_p1_armor('clampArmor',       3, trim_blue=True)
    paint_p1_armor('armorRiveted',     2, trim_blue=True)
    paint_p1_armor('armorCarvedBand',  3, trim_blue=True)
    paint_p1_armor('keyholeStone',     3, trim_blue=True)
    paint_p1_armor('chalicePlate',     3, trim_blue=True)
    paint_p1_armor('diamondBoss',      4, trim_blue=True)
    paint_p1_armor('chaliceMedallion', 3, trim_blue=True)
    paint_p1_armor('keyholeArch',      3, trim_blue=True)
    paint_p1_armor('shieldBevelWing',  3, stripe=True)
    paint_p1_armor('crystalRoot',      3, stripe=True)
    paint_p1_armor('stoneJointCore',   2, trim_blue=True)

    # 3. Sky-Blue Glowing Energy Core Tiles (used on P1 diamond chest core slit!)
    def paint_p1_glow(key, shift=0):
        def fn(x, y, w, h):
            # 3 stacked horizontal glowing sky-blue bars on a crisp dark socket, or bright blue prism
            if key == 'moonglassBright':
                if x == 0 or x == 15 or y == 0 or y == 15:
                    return rgba(S[1])
                if y in (4, 5, 10, 11):
                    return rgba(S[0])
                if 2 <= x <= 13:
                    return rgba(G[3] if (5 <= x <= 10 and y in (2, 7, 13)) else G[2])
                return rgba(G[1])
            d = max(abs(x - 7.5), abs(y - 7.5))
            idx = 3 if d <= 3.0 else (2 if d <= 5.5 else (1 if d <= 7.0 else 0))
            return rgba(G[clamp(idx + shift, 0, 3)])
        fill_tile(px, key, fn)

    for k, sh in [('moonglassDark', -1), ('moonglass', 0), ('moonglassRidge', 0),
                  ('moonglassBright', 1), ('moonglassDiamond', 1), ('crystalCrownBand', 1), ('runeGlow', 1)]:
        paint_p1_glow(k, sh)

    fill_tile(px, 'lunarCoreWhite', lambda x, y, w, h: rgba(G[3]))
    fill_tile(px, 'lunarCoreCyan',  lambda x, y, w, h: rgba(G[2], 96))
    fill_tile(px, 'coreHullCyan',   lambda x, y, w, h: rgba(G[1], 92))
    fill_tile(px, 'shaderCloud',    lambda x, y, w, h: rgba(G[2], 110))
    fill_tile(px, 'shaderCore',     lambda x, y, w, h: rgba(G[3], 240))

    # 4. Tall 32x64 P1 Feature Strips
    # A. Kite-Shield Face: chunky diagonal steel-blue & dark charcoal armor plating + clean central stone ridge!
    #    (Keeps the 3 glowing sky-blue horizontal bars strictly as the iconic focal centerpiece inside the diamond medallion!)
    def fn_p1_shield(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        # Chunky bold diagonal steel-blue & charcoal bands across shield flanks (matching P1 ref legs!)
        sym_x = gx if gx < 8 else (15 - gx)
        band = (sym_x + gy) % 10
        if gx <= 5 or gx >= 10:
            if band in (0, 1, 2):
                c = B[3] if band == 0 else (B[2] if band == 1 else B[1])
                if gx == 0 or gx == 15:
                    c = B[3] if gx == 0 else B[0]
                return rgba(c)
            if band == 3:
                return rgba(S[0])
            idx = 2 + stone_grain(gx, gy, 191)
            return rgba(S[clamp(idx, 1, 4)])

        # Central sculpted dark-basalt spine channel with subtle recessed blue glint (clean, uncluttered!)
        if gx in (6, 9):
            return rgba(S[0])
        if gy in (11, 12, 21, 22) and gx in (7, 8):
            return rgba(B[3] if gy in (11, 21) else B[2])
        idx = 3 + stone_grain(gx, gy, 193)
        if gx == 7:
            idx += 1
        if gy == 0:
            idx = 5
        elif gy == 31:
            idx = 1
        return rgba(S[clamp(idx, 0, 6)])

    fill_tile(px, 'shieldRune', fn_p1_shield)

    # B. Chunky Diagonal Steel-Blue & Charcoal Banded Leg Armor (exact bold stripe width of P1 ref!)
    def fn_p1_striped_leg(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        band = (gx + gy) % 10
        if band in (0, 1, 2):
            bidx = 3 if (band == 0 and gx < 9) else (2 if band <= 1 else 1)
            if gx == 0:
                bidx = 3
            elif gx == 15:
                bidx = 0
            return rgba(B[bidx])
        if band == 3:
            return rgba(S[0])
        idx = 2 + stone_grain(gx, gy, 211)
        if gx == 0 or gy == 0:
            idx = 5
        elif gx == 15 or gy == 31:
            idx = 0
        return rgba(S[clamp(idx, 0, 6)])

    fill_tile(px, 'shieldFlute', fn_p1_striped_leg)
    fill_tile(px, 'armorPlateLong', fn_p1_striped_leg)
    fill_tile(px, 'hornFacetStrip', fn_p1_striped_leg)

    out = OUT_DIR / 'ref_tex_p1.png'
    img.save(out)
    return out


# =============================================================================
# PHASE 2 ATLAS — Weathered Charcoal-Taupe Basalt + Mint-Jade Glowing Seams
#                 + Blazing Aqua-Cyan Square Core + Lush Mint-Emerald Crystal Blades
# =============================================================================
def build_p2_atlas():
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    px = img.load()

    # Sampled directly from P2 reference (media_1796577552348_9b9158bd.jpg)
    S = [
        (24, 23, 29),    # 0: deep crevice obsidian
        (36, 35, 42),    # 1: dark weathered basalt
        (51, 50, 58),    # 2: shadow charcoal-taupe
        (68, 66, 75),    # 3: main weathered warm basalt
        (90, 87, 96),    # 4: lit stone body
        (118, 114, 122), # 5: weathered silver-taupe bevel
        (150, 144, 148), # 6: pale chalky stone top edge (signature P2 ref!)
    ]
    # Lush Mint-Jade Crystal & Glowing Vein Ramp
    J = [
        (24, 86, 62),    # 0: deep emerald shadow rim
        (42, 126, 92),   # 1: shaded jade facet
        (66, 174, 130),  # 2: rich mint-emerald body
        (96, 216, 172),  # 3: bright mint crystal
        (134, 240, 204), # 4: luminous seafoam-mint ridge
        (182, 252, 232), # 5: radiant pale-mint bevel
        (228, 255, 246), # 6: pure white-mint highlight
    ]
    # Blazing Electric Aqua-Cyan Core Ramp
    K = [
        (76, 230, 232),  # 0: outer aqua aura
        (132, 248, 250), # 1: bright aqua glow
        (196, 254, 255), # 2: pale ice-aqua inner ring
        (252, 255, 255), # 3: pure blazing white core
    ]

    # 1. Weathered Warm-Charcoal Basalt with Organic Jagged Glowing Mint-Jade Energy Seams
    def paint_p2_basalt(key, base, seed, mint_vein=0, trim=False, slit=False):
        v1 = {(2,11),(3,11),(4,10),(5,10),(5,9),(6,8),(7,8),(8,7),(8,6),(9,5),(10,5),(11,4),(12,4),(12,3)}
        v2 = {(6,8),(6,9),(7,10),(7,11),(8,12),(9,5),(10,6),(11,7)}

        def fn(x, y, w, h):
            idx = base + stone_grain(x, y, seed)
            if x + y <= 8:
                idx += 1
            elif x + y >= 23:
                idx -= 1
            # Subtle weathered stone brick seams
            if y == 5 and 2 <= x <= 13:
                idx -= 1
            elif y == 6 and 2 <= x <= 13:
                idx += 1
            if x == 0 or y == 0:
                idx = min(6, base + 2)
            elif x == 15 or y == 15:
                idx = max(0, base - 2)
            elif x == 1 and y == 1:
                idx = min(6, base + 3)

            if trim:
                if (x == 2 and 2 <= y <= 13) or (y == 2 and 2 <= x <= 13):
                    idx = max(0, base - 2)
                elif (x == 13 and 2 <= y <= 13) or (y == 13 and 2 <= x <= 13):
                    idx = min(6, base + 2)

            # Glowing Mint-Jade Energy Veins tracing through the dark shell!
            if mint_vein >= 1:
                on_v = (x, y) in v1 or (mint_vein >= 2 and (x, y) in v2)
                if on_v and 2 <= x <= 13 and 2 <= y <= 13:
                    return rgba(J[5] if (5 <= x <= 10 and 5 <= y <= 10) else J[3])
                adj_v = (x - 1, y) in v1 or (mint_vein >= 2 and (x - 1, y) in v2)
                if adj_v and 2 <= x <= 13 and 2 <= y <= 13:
                    return rgba(J[1])

            if slit:
                if x in (7, 8) and 4 <= y <= 11:
                    return rgba(J[6] if (x == 7 and 5 <= y <= 9) else J[4])
                if x in (6, 9) and 4 <= y <= 11:
                    return rgba(S[0])

            return rgba(S[clamp(idx, 0, 6)])

        fill_tile(px, key, fn)

    paint_p2_basalt('moonRock',        3, 13, mint_vein=0)
    paint_p2_basalt('moonRockCracked', 3, 29, mint_vein=1)
    paint_p2_basalt('moonRockLight',   4, 43, mint_vein=0)
    paint_p2_basalt('moonRockDark',    2, 57, mint_vein=0)
    paint_p2_basalt('lunarDark',       1, 71, mint_vein=0)
    paint_p2_basalt('moonRockBoulder', 3, 83, mint_vein=2)
    paint_p2_basalt('coreVeinRock',    2, 97, mint_vein=2)

    paint_p2_basalt('shieldTop',        4, 101, trim=True)
    paint_p2_basalt('shieldTrim',       3, 109, trim=True, mint_vein=1)
    paint_p2_basalt('clampArmor',       3, 113, trim=True, mint_vein=1)
    paint_p2_basalt('armorRiveted',     3, 127, trim=True)
    paint_p2_basalt('keyholeStone',     3, 131, trim=True, slit=True)
    paint_p2_basalt('chalicePlate',     3, 137, trim=True, slit=True)
    paint_p2_basalt('diamondBoss',      4, 149, trim=True, mint_vein=1)
    paint_p2_basalt('chaliceMedallion', 3, 151, trim=True, slit=True)
    paint_p2_basalt('stoneJointCore',   2, 163, trim=True)

    # Carved P2 Armor Band with glowing mint horizontal circuit channel (like P2 ref waist/pauldron!)
    def fn_p2_band(x, y, w, h):
        idx = 3 + stone_grain(x, y, 173)
        if y in (0, 1):
            idx = 5
        elif y == 2:
            idx = 0
        elif y in (14, 15):
            idx = 1
        elif y == 13:
            idx = 5
        elif y in (7, 8) and 2 <= x <= 13:
            if x in (4, 5, 6, 9, 10, 11):
                return rgba(J[5] if y == 7 else J[3])
            return rgba(S[0])
        return rgba(S[clamp(idx, 0, 6)])

    fill_tile(px, 'armorCarvedBand', fn_p2_band)

    # P2 Keyhole Arch with crisp pale-taupe stone border + glowing mint inner trim
    def fn_p2_arch(x, y, w, h):
        idx = 3 + stone_grain(x, y, 181)
        if x == 0 or y == 0:
            idx = 6
        elif x == 15 or y == 15:
            idx = 0
        elif x in (7, 8) and 3 <= y <= 12:
            return rgba(J[4] if x == 7 else J[2])
        elif x in (6, 9) and 3 <= y <= 12:
            idx = 0
        elif x == 2 or x == 13:
            idx = 5
        return rgba(S[clamp(idx, 0, 6)])

    fill_tile(px, 'keyholeArch', fn_p2_arch)
    fill_tile(px, 'shieldBevelWing', fn_p2_arch)

    # Hybrid Weathered Basalt-to-Mint Crystal Root Socket
    def fn_p2_root(x, y, w, h):
        split = 9 if (x % 4 in (1, 2)) else 8
        if y >= split:
            idx = 3 + stone_grain(x, y, 197)
            if y == split:
                return rgba(S[0])
            if x == 0:
                idx = 5
            elif x == 15 or y == 15:
                idx = 1
            return rgba(S[clamp(idx, 0, 6)])
        cidx = 4 if x + y < 9 else 2
        if y == split - 1:
            cidx = 1
        if x == 0 or y == 0:
            cidx = 6
        elif x == 15:
            cidx = 0
        return rgba(J[clamp(cidx, 0, 6)])

    fill_tile(px, 'crystalRoot', fn_p2_root)

    # 2. Vibrant Faceted Mint-Emerald Crystal Tiles (matching P2 ref blades & crown crystals!)
    def paint_p2_crystal(key, base, ridge=False):
        def fn(x, y, w, h):
            idx = base
            if ridge:
                if x in (6, 7, 8):
                    idx = base + 2
                elif x in (4, 5, 9, 10):
                    idx = base + 1
                elif x <= 2 or x >= 13:
                    idx = base - 1
            else:
                if x + y <= 10:
                    idx = base + 1
                elif x + y >= 21:
                    idx = base - 1
                # Stepped emerald vertical facet highlight
                if 5 <= x <= 8 and 3 <= y <= 12:
                    idx += 1
                if x == 4 and 4 <= y <= 11:
                    idx -= 1

            # Crisp Minecraft crystal bevel rim
            if x == 0 or y == 0:
                idx = min(6, base + 2)
            elif x == 15 or y == 15:
                idx = max(0, base - 2)
            elif x == 1 and y == 1:
                idx = 6
            elif x == 2 and 2 <= y <= 5:
                idx = min(6, base + 2)
            return rgba(J[clamp(idx, 0, 6)])

        fill_tile(px, key, fn)

    paint_p2_crystal('moonglassDark',    2)
    paint_p2_crystal('moonglass',        3)
    paint_p2_crystal('moonglassRidge',   4, ridge=True)
    paint_p2_crystal('moonglassBright',  4, ridge=True)
    paint_p2_crystal('moonglassDiamond', 4, ridge=True)
    paint_p2_crystal('crystalCrownBand', 4, ridge=True)

    # Blazing Electric Aqua-Cyan Core (exact match to P2 ref glowing square center!)
    def fn_p2_core_white(x, y, w, h):
        d = max(abs(x - 7.5), abs(y - 7.5))
        if d <= 4.2:
            return rgba(K[3])
        if d <= 6.2:
            return rgba(K[2])
        return rgba(K[1])

    fill_tile(px, 'lunarCoreWhite', fn_p2_core_white)
    fill_tile(px, 'lunarCoreCyan',  lambda x, y, w, h: rgba(K[0], 118))
    fill_tile(px, 'coreHullCyan',   lambda x, y, w, h: rgba(K[1], 102))
    fill_tile(px, 'shaderCloud',    lambda x, y, w, h: rgba(K[1], 110))
    fill_tile(px, 'shaderCore',     lambda x, y, w, h: rgba(K[3], 240))
    fill_tile(px, 'runeGlow',       lambda x, y, w, h: rgba(J[6] if max(abs(x-7.5), abs(y-7.5)) <= 3 else (J[4] if max(abs(x-7.5), abs(y-7.5)) <= 5.5 else J[2])))

    # 3. Tall 32x64 P2 Faceted Emerald-Mint Crystal Blade Strip (like P2 ref hanging leg blades!)
    def fn_p2_blade_strip(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        # Longitudinal faceted mint blade: dark emerald outer edge -> bright mint-white center spine -> radiant tip!
        tip = 1 if gy >= 20 else 0
        if gx in (0, 15):
            idx = 0 if gx == 15 else 3 + tip
        elif gx in (1, 2):
            idx = 2 + tip
        elif gx in (3, 4):
            idx = 3 + tip
        elif gx in (5, 6, 7, 8):
            idx = 5 + tip if (gx in (6, 7)) else 4 + tip
        elif gx in (9, 10, 11):
            idx = 3 + tip
        elif gx in (12, 13):
            idx = 2 + tip
        else:
            idx = 1 + tip

        # Crisp stepped crystal growth strata along blade length
        if gy in (8, 17, 24) and 2 <= gx <= 13:
            idx -= 1
        elif gy in (9, 18, 25) and 3 <= gx <= 12:
            idx += 1
        if gy == 0:
            idx = max(0, idx - 2)
        elif gy == 31:
            idx = 6
        return rgba(J[clamp(idx, 0, 6)])

    fill_tile(px, 'hornFacetStrip', fn_p2_blade_strip)

    # Tall P2 Basalt Flutes & Armor Strip with subtle mint glow seam
    def fn_p2_flute(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        pat = [5, 4, 3, 2, 0, 5, 4, 3, 3, 2, 0, 5, 4, 3, 2, 0]
        idx = pat[gx]
        if gx in (7, 8) and 6 <= gy <= 25 and gy % 3 != 0:
            return rgba(J[4] if gx == 7 else J[2])
        if gy == 0:
            idx = 6
        elif gy == 31:
            idx = 0
        return rgba(S[clamp(idx, 0, 6)])

    fill_tile(px, 'shieldFlute', fn_p2_flute)
    fill_tile(px, 'shieldRune', fn_p2_flute)
    fill_tile(px, 'armorPlateLong', fn_p2_flute)

    out = OUT_DIR / 'ref_tex_p2.png'
    img.save(out)
    return out


# =============================================================================
# PHASE 3 ATLAS — Chiseled Indigo-Charcoal Temple Basalt
#                 + Electric Turquoise-Cyan Inlaid Circuit Runes
#                 + Vibrant Mint-Jade Moonglass Horns with Carved Spiral Meander (回字纹)!
#                 + Faceted Emerald-Mint Cut Crown Diamonds
# =============================================================================
def build_p3_atlas():
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    px = img.load()

    # Sampled directly from P3 reference (media_1796577546230_4e575f72.jpg)
    S = [
        (22, 26, 36),    # 0: deep temple groove
        (32, 38, 52),    # 1: dark indigo-charcoal basalt
        (46, 54, 70),    # 2: shadow temple stone
        (64, 72, 90),    # 3: main chiseled temple basalt
        (84, 92, 112),   # 4: lit basalt masonry
        (108, 116, 134), # 5: crisp beveled stone rim
        (138, 146, 162), # 6: moonlit edge highlight
    ]
    # Electric Turquoise-Cyan Inlaid Circuit / Rune Glow (signature P3 chalice!)
    T = [
        (22, 116, 130),  # 0: recessed turquoise shadow
        (40, 188, 206),  # 1: vivid electric cyan-turquoise
        (114, 246, 252), # 2: blazing cyan circuit line
        (216, 255, 255), # 3: pure white-cyan highlight
    ]
    # Vibrant Carved Mint-Jade Moonglass Ramp (signature P3 horns & crown gems!)
    J = [
        (20, 96, 68),    # 0: deep emerald spiral groove / edge
        (34, 142, 104),  # 1: shaded jade relief
        (58, 190, 146),  # 2: vibrant mint-jade body
        (92, 224, 182),  # 3: bright jade face
        (132, 246, 214), # 4: luminous seafoam-mint bevel
        (182, 254, 238), # 5: glowing white-mint highlight rim
        (232, 255, 248), # 6: pure starlight mint specular
    ]

    # 1. Chiseled Indigo-Charcoal Chalice Basalt with Electric Turquoise-Cyan Geometric Circuit Inlays!
    def paint_p3_temple(key, base, seed, circuit='none'):
        def fn(x, y, w, h):
            idx = base + stone_grain(x, y, seed)
            if x + y <= 8:
                idx += 1
            elif x + y >= 23:
                idx -= 1

            # Clean chiseled MC stone block bevel
            if x == 0 or y == 0:
                idx = min(6, base + 2)
            elif x == 15 or y == 15:
                idx = max(0, base - 2)
            elif x == 1 or y == 1:
                idx = min(5, base + 1)
            elif x == 14 or y == 14:
                idx = max(0, base - 1)

            # Recessed panel seam
            if (x == 2 and 2 <= y <= 13) or (y == 2 and 2 <= x <= 13):
                idx = max(0, base - 2)
            elif (x == 13 and 2 <= y <= 13) or (y == 13 and 2 <= x <= 13):
                idx = min(6, base + 1)

            # Signature P3 Reference Electric Turquoise-Cyan Circuit Runes!
            if circuit == 'bar':
                # Horizontal stepped glowing turquoise bar + vertical drop conduits (exact P3 chalice!)
                on_glow = (y == 6 and 3 <= x <= 12) or (x in (3, 12) and 6 <= y <= 10) or (x in (7, 8) and 8 <= y <= 12)
                if on_glow:
                    bright = (y == 6 and 5 <= x <= 10) or (x in (7, 8) and y in (9, 10))
                    return rgba(T[3] if bright else T[2])
                adj = (y == 5 and 3 <= x <= 12) or (y == 7 and 4 <= x <= 11)
                if adj:
                    return rgba(S[0])
            elif circuit == 'corner':
                # L-shaped geometric turquoise rune traces along armor plate borders
                on_glow = (
                    (y == 4 and 3 <= x <= 12)
                    or (x == 4 and 4 <= y <= 11)
                    or (x == 11 and 4 <= y <= 11)
                    or (y == 11 and (x in (5, 10)))
                )
                if on_glow:
                    return rgba(T[2] if (y == 4 or y == 11) else T[1])
                if (y == 3 and 3 <= x <= 12) or (x in (3, 12) and 4 <= y <= 11):
                    return rgba(S[0])
            elif circuit == 'diamond':
                # Nested beveled basalt diamond + blazing electric turquoise inner circuit frame!
                if x in (3, 12) and 3 <= y <= 12:
                    return rgba(T[2] if y in (5, 6, 7, 8, 9, 10) else T[1])
                if y in (3, 12) and 3 <= x <= 12:
                    return rgba(T[2] if x in (5, 6, 7, 8, 9, 10) else T[1])
                if x in (4, 11) and 4 <= y <= 11 or y in (4, 11) and 4 <= x <= 11:
                    return rgba(S[0])
                if x in (7, 8) and 6 <= y <= 9:
                    return rgba(T[3] if y in (7, 8) else T[2])

            return rgba(S[clamp(idx, 0, 6)])

        fill_tile(px, key, fn)

    paint_p3_temple('moonRock',        3, 11, circuit='none')
    paint_p3_temple('moonRockCracked', 3, 23, circuit='corner')
    paint_p3_temple('moonRockLight',   4, 37, circuit='none')
    paint_p3_temple('moonRockDark',    2, 41, circuit='none')
    paint_p3_temple('lunarDark',       1, 53, circuit='none')
    paint_p3_temple('moonRockBoulder', 3, 67, circuit='corner')
    paint_p3_temple('coreVeinRock',    2, 79, circuit='bar')

    paint_p3_temple('shieldTop',        4, 83, circuit='corner')
    paint_p3_temple('shieldTrim',       3, 89, circuit='bar')
    paint_p3_temple('clampArmor',       3, 97, circuit='corner')
    paint_p3_temple('armorRiveted',     3, 101, circuit='corner')
    paint_p3_temple('armorCarvedBand',  4, 107, circuit='bar')
    paint_p3_temple('keyholeStone',     3, 113, circuit='bar')
    paint_p3_temple('chalicePlate',     3, 127, circuit='diamond')
    paint_p3_temple('diamondBoss',      3, 131, circuit='diamond')
    paint_p3_temple('chaliceMedallion', 3, 137, circuit='diamond')
    paint_p3_temple('keyholeArch',      3, 149, circuit='corner')
    paint_p3_temple('shieldBevelWing',  3, 151, circuit='corner')
    paint_p3_temple('stoneJointCore',   2, 163, circuit='none')

    # Hybrid Temple Basalt -> Mint-Jade Root
    def fn_p3_root(x, y, w, h):
        if y >= 9:
            if y == 9:
                return rgba(T[2] if 3 <= x <= 12 else T[1])
            return rgba(S[clamp(3 + stone_grain(x, y, 167), 1, 5)])
        idx = 3 if x + y < 10 else 2
        if x == 0 or y == 0:
            idx = 5
        elif x == 15:
            idx = 0
        return rgba(J[clamp(idx, 0, 6)])

    fill_tile(px, 'crystalRoot', fn_p3_root)

    # 2. Signature P3 Carved Mint-Jade Moonglass with Ancient Spiral Meander (回字纹) Relief!
    # 16x16 authentic geometric Greek-key / cloud-thunder meander (回字纹) carved into luminous mint-jade!
    SPIRAL_16 = {
        # Outer spiral arm entering from bottom-left -> up -> right -> down -> inward curl!
        (3,12),(3,11),(3,10),(3,9),(3,8),(3,7),(3,6),(3,5),(3,4),(3,3),
        (4,3),(5,3),(6,3),(7,3),(8,3),(9,3),(10,3),(11,3),(12,3),
        (12,4),(12,5),(12,6),(12,7),(12,8),(12,9),(12,10),(12,11),(12,12),
        (11,12),(10,12),(9,12),(8,12),(7,12),(6,12),
        (6,11),(6,10),(6,9),(6,8),(6,7),(6,6),
        (7,6),(8,6),(9,6),
        (9,7),(9,8),(9,9),
        (8,9)
    }

    def paint_p3_jade(key, base, spiral=False, facet_gem=False):
        def fn(x, y, w, h):
            idx = base
            if facet_gem:
                # Cut emerald-mint floating crown diamond (matching the 3 floating jewels in P3 ref!)
                dx, dy = abs(x - 7.5), abs(y - 7.5)
                if x == 0 or y == 0:
                    idx = 5
                elif x == 15 or y == 15:
                    idx = 0
                elif dx <= 2.2 and dy <= 5.5:
                    idx = 5 if (x <= 7 and y <= 7) else 4
                elif dx <= 4.6:
                    idx = 3 if x <= 7 else 2
                else:
                    idx = 2 if x <= 7 else 1
                if x in (6, 7) and y in (3, 4, 5):
                    idx = 6
                return rgba(J[clamp(idx, 0, 6)])

            if x + y <= 10:
                idx = base + 1
            elif x + y >= 22:
                idx = base - 1

            # Outer crisp luminous mint-white rim & deep emerald shadow rim
            if x == 0 or y == 0:
                idx = min(6, base + 2)
            elif x == 15 or y == 15:
                idx = max(0, base - 2)
            elif x == 1 and y == 1:
                idx = 6

            if spiral:
                # Refined low-contrast carved jade meander (subtle emerald groove + soft luminous mint lip!)
                if (x, y) in SPIRAL_16:
                    return rgba(J[max(1, base - 1)])
                if (x - 1, y) in SPIRAL_16 or (x, y - 1) in SPIRAL_16:
                    if 2 <= x <= 14 and 2 <= y <= 14:
                        idx = min(5, base + 1)

            return rgba(J[clamp(idx, 0, 6)])

        fill_tile(px, key, fn)

    paint_p3_jade('moonglassDark',    2, spiral=True)
    paint_p3_jade('moonglass',        3, spiral=True)
    paint_p3_jade('moonglassRidge',   4, spiral=False)
    paint_p3_jade('moonglassBright',  4, facet_gem=True)
    paint_p3_jade('moonglassDiamond', 4, facet_gem=True)
    paint_p3_jade('crystalCrownBand', 4, facet_gem=True)

    # Turquoise-Cyan Flame Preview & Blazing Vertical Core Bar
    fill_tile(px, 'lunarCoreWhite', lambda x, y, w, h: rgba(T[3] if max(abs(x-7.5), abs(y-7.5)) <= 4.5 else T[2]))
    fill_tile(px, 'lunarCoreCyan',  lambda x, y, w, h: rgba(T[1], 112))
    fill_tile(px, 'coreHullCyan',   lambda x, y, w, h: rgba(T[1], 102))
    fill_tile(px, 'shaderCloud',    lambda x, y, w, h: rgba(T[2] if y < 6 else T[1], 132))
    fill_tile(px, 'shaderCore',     lambda x, y, w, h: rgba(T[3], 245))
    fill_tile(px, 'runeGlow',       lambda x, y, w, h: rgba(T[3] if max(abs(x-7.5), abs(y-7.5)) <= 3 else (T[2] if max(abs(x-7.5), abs(y-7.5)) <= 5.5 else T[1])))

    # 3. Tall 32x64 P3 Horn & Crown Facet Strip — Luminous Faceted Emerald-Mint Jade with Subtle Carved Scroll!
    # Clean, radiant mint-jade prism glow (NOT heavy dark repetitive stamps!) with delicate jade meander carving on lower panel!
    MEANDER_SUBTLE = {
        (4,26),(4,25),(4,24),(4,23),(4,22),(4,21),(4,20),(4,19),
        (5,19),(6,19),(7,19),(8,19),(9,19),(10,19),(11,19),
        (11,20),(11,21),(11,22),(11,23),(11,24),(11,25),
        (10,25),(9,25),(8,25),(7,25),
        (7,24),(7,23),(7,22),
        (8,22),(9,22)
    }

    def fn_p3_horn_meander(x, y, w, h):
        gx, gy = x >> 1, y >> 1  # 16 x 32 crisp 2px MC pixels
        # Luminous faceted emerald-mint prism: radiant pale mint center-left spine -> rich jade outer edge
        tip_boost = 1 if gy < 12 else 0
        if gx <= 2:
            idx = 4 + tip_boost
        elif gx <= 5:
            idx = 4 + tip_boost
        elif gx <= 9:
            idx = 5 + tip_boost if gy < 16 else 4
        elif gx <= 12:
            idx = 3 + tip_boost
        else:
            idx = 2 + tip_boost

        # Crisp snow-mint outer bevel rim & emerald shadow edge
        if gx == 0 or gy == 0:
            idx = 6 if (gx == 0 and gy < 20) else 5
        elif gx == 15 or gy == 31:
            idx = 1
        elif gx == 1 or gy == 1:
            idx = 5
        elif gx == 14 or gy == 30:
            idx = 2
        else:
            # Subtle, refined single carved jade meander (回字纹) on lower half — gentle J[2] groove + J[5] catch-light!
            if (gx, gy) in MEANDER_SUBTLE:
                return rgba(J[1])
            if (gx - 1, gy) in MEANDER_SUBTLE or (gx, gy - 1) in MEANDER_SUBTLE:
                idx = min(6, idx + 1)
            # Clean faceted gem highlight band on upper half (makes floating crown diamonds & upper horn blades gleam!)
            if 4 <= gy <= 14 and gx in (5, 6, 7):
                idx = 6 if (gx == 6 and 5 <= gy <= 11) else 5
            elif 4 <= gy <= 14 and gx in (3, 11):
                idx = max(2, idx - 1)

        return rgba(J[clamp(idx, 0, 6)])

    fill_tile(px, 'hornFacetStrip', fn_p3_horn_meander)

    # Tall P3 Temple Basalt Strips with Electric Turquoise Circuit Conduits
    def fn_p3_armor_long(x, y, w, h):
        gx, gy = x >> 1, y >> 1
        idx = 3 + stone_grain(gx, gy, 229)
        if gx == 0 or gy == 0:
            idx = 5
        elif gx == 15 or gy == 31:
            idx = 0
        elif gx in (7, 8) and 4 <= gy <= 27:
            return rgba(T[3] if gy % 6 == 0 else T[2])
        elif gx in (6, 9) and 4 <= gy <= 27:
            return rgba(S[0])
        elif gy in (7, 16, 24) and 3 <= gx <= 12:
            return rgba(T[1])
        return rgba(S[clamp(idx, 0, 6)])

    fill_tile(px, 'shieldRune', fn_p3_armor_long)
    fill_tile(px, 'shieldFlute', fn_p3_armor_long)
    fill_tile(px, 'armorPlateLong', fn_p3_armor_long)

    out = OUT_DIR / 'ref_tex_p3.png'
    img.save(out)
    return out


if __name__ == '__main__':
    print('Generated:', build_p1_atlas())
    print('Generated:', build_p2_atlas())
    print('Generated:', build_p3_atlas())
