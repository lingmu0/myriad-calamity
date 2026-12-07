(async () => {
  const fs = require('fs');
  const path = require('path');

  const ROOT = 'E:/大学/javacode/mc/myriad_calamity';
  const OUT_DIR = path.join(ROOT, 'modeling/previews/v8_tex_variants');
  fs.mkdirSync(OUT_DIR, { recursive: true });

  // Exact TILE_RECTS layout matching celestial_mc_lib.js (128x128)
  const TILE_RECTS = {
    moonRock:         [  0,   0,  16,  16],
    moonRockCracked:  [ 16,   0,  32,  16],
    moonRockLight:    [ 32,   0,  48,  16],
    moonRockDark:     [ 48,   0,  64,  16],
    lunarDark:        [ 64,   0,  80,  16],
    shieldTop:        [ 80,   0,  96,  16],
    shieldTrim:       [ 96,   0, 112,  16],
    keyholeStone:     [112,   0, 128,  16],
    moonglass:        [  0,  16,  16,  32],
    moonglassBright:  [ 16,  16,  32,  32],
    moonglassDark:    [ 32,  16,  48,  32],
    moonglassDiamond: [ 48,  16,  64,  32],
    lunarCoreWhite:   [ 64,  16,  80,  32],
    lunarCoreCyan:    [ 80,  16,  96,  32],
    shaderCloud:      [ 96,  16, 112,  32],
    shaderCore:       [112,  16, 128,  32],
    moonglassRidge:   [  0,  32,  16,  48],
    chalicePlate:     [ 16,  32,  32,  48],
    clampArmor:       [ 32,  32,  48,  48],
    runeGlow:         [ 48,  32,  64,  48],
    moonRockBoulder:  [ 64,  32,  80,  48],
    diamondBoss:      [ 80,  32,  96,  48],
    coreHullCyan:     [ 96,  32, 112,  48],
    shieldRune:       [  0,  64,  32, 128],
    shieldFlute:      [ 32,  64,  64, 128]
  };

  // Four genuinely distinct non-plastic mineral pixel-art editions
  const VARIANTS = [
    {
      id: 'A',
      label: 'A: DST 古玉月石 + 炭青古岩',
      style: 'jade_mineral',
      // Authentic DST muted sage-jade moonglass + cool weathered charcoal moonstone
      stone: [
        [34, 39, 48],   // 0: deep weathered crevice
        [52, 60, 72],   // 1: charcoal slate shadow
        [74, 85, 99],   // 2: main weathered moonrock
        [100, 113, 127],// 3: chiseled stone bevel
        [132, 146, 158] // 4: dry moonlight rim (NOT neon!)
      ],
      crystal: [
        [56, 86, 80],   // 0: deep mineral jade fracture
        [86, 124, 112], // 1: muted sage jade shadow
        [124, 166, 149],// 2: natural pale sage moonglass body
        [167, 204, 186],// 3: soft translucent jade facet
        [214, 236, 222] // 4: understated frosted crystal highlight
      ],
      accent: [
        [68, 108, 108],
        [108, 162, 158],
        [156, 206, 198],
        [212, 238, 230]
      ],
      core: [
        [168, 224, 228],
        [204, 240, 242],
        [232, 248, 248],
        [248, 253, 252]
      ]
    },
    {
      id: 'B',
      label: 'B: MC原版海晶/深板岩矿石风',
      style: 'vanilla_prismarine',
      // Matches Vanilla MC Deepslate/Tuff + Prismarine/Frosted Quartz crystal harmony
      stone: [
        [31, 34, 42],   // 0: deepslate mortar
        [49, 55, 66],   // 1: dark slate
        [71, 80, 93],   // 2: vanilla tuff-slate body
        [96, 107, 120], // 3: rough cut stone highlight
        [126, 138, 150] // 4: worn stone edge
      ],
      crystal: [
        [45, 92, 92],   // 0: deep prismarine cleft
        [72, 134, 128], // 1: sea-prismarine mid-dark
        [111, 174, 165],// 2: matte sea-mineral crystal
        [156, 208, 198],// 3: frosted quartz-aqua facet
        [208, 236, 229] // 4: crisp mineral edge glint
      ],
      accent: [
        [54, 114, 118],
        [94, 164, 166],
        [146, 204, 202],
        [208, 238, 235]
      ],
      core: [
        [156, 220, 232],
        [196, 238, 244],
        [228, 248, 250],
        [246, 253, 254]
      ]
    },
    {
      id: 'C',
      label: 'C: 霜白冰晶 + 曜石星岩',
      style: 'frosted_ice',
      // High-contrast solemn obsidian-indigo stone + frosted glacial blue-white lunar crystal
      stone: [
        [24, 27, 38],   // 0: deep obsidian cleft
        [39, 45, 62],   // 1: midnight basalt
        [58, 67, 89],   // 2: carved lunar obsidian-slate
        [85, 98, 124],  // 3: pale steel-blue bevel
        [124, 140, 168] // 4: faint starlight edge
      ],
      crystal: [
        [70, 106, 126], // 0: deep glacial fracture
        [106, 148, 168],// 1: cool frost-blue depth
        [148, 190, 206],// 2: frosted lunar ice-crystal
        [192, 223, 234],// 3: pale alabaster frost facet
        [232, 246, 250] // 4: crisp snow-crystal glint
      ],
      accent: [
        [82, 126, 152],
        [130, 180, 204],
        [184, 222, 236],
        [232, 248, 252]
      ],
      core: [
        [164, 218, 242],
        [204, 236, 250],
        [234, 248, 254],
        [250, 254, 255]
      ]
    },
    {
      id: 'D',
      label: 'D: 苍翠碧玺纵晶 + 玄武月岩',
      style: 'prismatic_tourmaline',
      // Deep basalt stone + rich vertical prismatic jade-tourmaline crystal columns with warm-cool hue shift
      stone: [
        [30, 34, 38],   // 0: volcanic basalt shadow
        [48, 55, 61],   // 1: dark basalt slab
        [72, 81, 88],   // 2: cool grey basalt
        [98, 110, 116], // 3: pale weathered basalt
        [132, 146, 148] // 4: subtle silvered rim
      ],
      crystal: [
        [38, 86, 82],   // 0: deep teal-emerald fissure (cool shadow)
        [62, 124, 112], // 1: tourmaline pillar shade
        [98, 164, 144], // 2: natural raw emerald-jade column
        [146, 202, 178],// 3: luminous pale celadon facet (warm-shifted light)
        [204, 235, 214] // 4: milky mineral tip highlight
      ],
      accent: [
        [48, 108, 102],
        [88, 156, 140],
        [140, 198, 178],
        [206, 236, 218]
      ],
      core: [
        [152, 222, 214],
        [194, 238, 232],
        [228, 249, 244],
        [247, 253, 250]
      ]
    }
  ];

  // Deterministic integer hash for crisp hand-crafted-feeling pixel patterns (no blurry noise!)
  function hash2(x, y, seed) {
    let n = (x * 374761393 + y * 668265263 + seed * 1442695041) | 0;
    n = ((n ^ (n >> 13)) * 1274126177) | 0;
    return ((n ^ (n >> 16)) >>> 0) / 4294967295;
  }

  function paintAtlas(variant) {
    const SIZE = 128;
    const canvas = document.createElement('canvas');
    canvas.width = SIZE;
    canvas.height = SIZE;
    const ctx = canvas.getContext('2d');
    ctx.imageSmoothingEnabled = false;
    ctx.clearRect(0, 0, SIZE, SIZE);

    const S = variant.stone;
    const C = variant.crystal;
    const A = variant.accent;
    const K = variant.core;

    function fillPixel(x, y, rgb, alpha = 1) {
      ctx.fillStyle = alpha < 1
        ? `rgba(${rgb[0]},${rgb[1]},${rgb[2]},${alpha.toFixed(3)})`
        : `rgb(${rgb[0]},${rgb[1]},${rgb[2]})`;
      ctx.fillRect(x, y, 1, 1);
    }

    function paintTile(key, fn) {
      const [x0, y0, x1, y1] = TILE_RECTS[key];
      const w = x1 - x0, h = y1 - y0;
      for (let y = 0; y < h; y++) {
        for (let x = 0; x < w; x++) {
          const res = fn(x, y, w, h);
          if (!res) continue;
          fillPixel(x0 + x, y0 + y, res.rgb, res.a === undefined ? 1 : res.a);
        }
      }
    }

    // ---- STONE GENERATOR: weathered chiseled Minecraft stone (deepslate/tuff/ancient carved rock) ----
    function makeStoneTile(key, opts) {
      const { baseIdx, crack, carved, seed, accentGroove } = opts;
      paintTile(key, (x, y) => {
        // Subtle 2x2-ish rock strata + mortar/chisel blocks (NO smooth plastic gradient!)
        const bx = (x >> 2), by = (y >> 2);
        const strata = hash2(bx, by + ((x >> 1) & 1), seed);
        const micro = hash2(x, y, seed + 17);
        let idx = baseIdx;

        // Organic layered rock patches (like Jappa Tuff / Deepslate)
        if (strata < 0.24) idx = Math.max(0, baseIdx - 1);
        else if (strata > 0.78) idx = Math.min(4, baseIdx + 1);

        // Occasional 1px mineral grain & chipped pits (restrained, tactile)
        if (micro < 0.11) idx = Math.max(0, idx - 1);
        else if (micro > 0.91) idx = Math.min(4, idx + 1);

        // Horizontal weathered bedding striation (classic MC stone rhythm)
        if ((y === 5 || y === 11) && hash2(x >> 1, y, seed + 5) < 0.55) {
          idx = Math.max(0, idx - 1);
        }

        // Chiseled armor bevel frame (subtle 1px stone edge, NEVER thick black cartoon outline!)
        if (x === 0 || y === 0) {
          idx = Math.min(4, Math.max(idx, baseIdx + 1));
          if (x === 0 && y === 0) idx = Math.min(4, baseIdx + 1);
        } else if (x === 15 || y === 15) {
          idx = Math.max(0, Math.min(idx, baseIdx - 1));
        }

        // Recessed chiseled panel inset for armor/chalice/clamp plates
        if (carved) {
          const onInnerFrame = ((x === 3 || x === 12) && y >= 3 && y <= 12) || ((y === 3 || y === 12) && x >= 3 && x <= 12);
          if (onInnerFrame) {
            if (x === 3 || y === 3) idx = Math.max(0, baseIdx - 1);
            else idx = Math.min(4, baseIdx + 1);
          }
          // Subtle ancient carved groove in center of clamp/chalice
          if (accentGroove && ((x === 7 || x === 8) && y >= 5 && y <= 10)) {
            return { rgb: x === 7 ? A[0] : A[1] };
          }
          // Subtle recessed rivet notches at corners
          if ((x === 2 || x === 13) && (y === 2 || y === 13)) idx = 0;
        }

        // Stepped organic fracture crack (crisp 1px dark crack + 1px pale chipped lip next to it)
        if (crack) {
          const cx = Math.round(11 - y * 0.55 + Math.sin(y * 0.9 + seed) * 1.1);
          if (x === cx && y >= 2 && y <= 13) idx = 0;
          else if (x === cx - 1 && y >= 2 && y <= 13 && hash2(x, y, seed + 9) > 0.35) idx = Math.min(4, baseIdx + 1);
          // Secondary tiny fork crack
          if (y >= 7 && y <= 11 && x === cx + (y - 7)) idx = 0;
        }

        return { rgb: S[idx] };
      });
    }

    makeStoneTile('moonRock',        { baseIdx: 2, crack: false, carved: false, seed: 11 });
    makeStoneTile('moonRockCracked', { baseIdx: 2, crack: true,  carved: false, seed: 23 });
    makeStoneTile('moonRockLight',   { baseIdx: 3, crack: false, carved: false, seed: 37 });
    makeStoneTile('moonRockDark',    { baseIdx: 1, crack: false, carved: false, seed: 53 });
    makeStoneTile('lunarDark',       { baseIdx: 0, crack: false, carved: false, seed: 61 });
    makeStoneTile('moonRockBoulder', { baseIdx: 2, crack: true,  carved: false, seed: 71 });
    makeStoneTile('shieldTop',       { baseIdx: 3, crack: false, carved: true,  seed: 83 });
    makeStoneTile('shieldTrim',      { baseIdx: 2, crack: false, carved: true,  seed: 97 });
    makeStoneTile('keyholeStone',    { baseIdx: 2, crack: false, carved: true,  seed: 109, accentGroove: true });
    makeStoneTile('chalicePlate',    { baseIdx: 2, crack: false, carved: true,  seed: 127, accentGroove: variant.id === 'C' });
    makeStoneTile('clampArmor',      { baseIdx: 1, crack: false, carved: true,  seed: 139, accentGroove: false });
    makeStoneTile('diamondBoss',     { baseIdx: 3, crack: false, carved: true,  seed: 151 });

    // ---- CRYSTAL GENERATOR: authentic non-plastic mineral crystal facets! ----
    // Each variant has a DISTINCT crystal grain pattern (jade fracture / prismarine mosaic / frosted ice facets / vertical prismatic tourmaline)!
    function makeCrystalTile(key, levelShift, seed) {
      paintTile(key, (x, y) => {
        let idx = 2 + levelShift;
        const h = hash2(x, y, seed);

        if (variant.style === 'jade_mineral') {
          // Variant A: Natural carved raw jade mineral — irregular polygonal crystal cleavage planes + internal milky veins!
          // Voronoi-like 5-site mineral facet cells inside 16x16
          const sites = [
            [3, 3, 1], [12, 4, 0], [7, 8, 1], [3, 13, -1], [13, 12, 0]
          ];
          let bestD = 999, secondD = 999, siteVal = 0;
          for (const [sx, sy, sv] of sites) {
            // Manhattan+Euclidean hybrid gives crisp crystalline mineral facets!
            const dx = Math.abs(x - sx), dy = Math.abs(y - sy);
            const d = dx * 0.75 + dy * 0.95 + Math.hypot(dx, dy) * 0.35;
            if (d < bestD) { secondD = bestD; bestD = d; siteVal = sv; }
            else if (d < secondD) { secondD = d; }
          }
          const isFacetEdge = (secondD - bestD) < 0.85;
          idx = 2 + levelShift + siteVal;
          // Crisp mineral cleavage ridge / pale inner vein on facet boundary
          if (isFacetEdge) {
            idx = (x + y < 16) ? Math.min(4, idx + 1) : Math.max(0, idx - 1);
          }
          // Subtle restrained mineral clouding (clean readability, no noisy speckles!)
          if (h < 0.07) idx = Math.max(0, idx - 1);
          else if (h > 0.94) idx = Math.min(4, idx + 1);
        } else if (variant.style === 'vanilla_prismarine') {
          // Variant B: Vanilla Minecraft Amethyst / Rough Prismarine Crystal — bold interlocking mineral chunks (NO brick grid!)
          const gx = (x + (y >> 1)) >> 2;
          const gy = (y - (x >> 2) + 8) >> 2;
          const chunk = hash2(gx, gy, seed + 3);
          const diag = ((x + y) % 9);
          idx = 2 + levelShift + (chunk < 0.30 ? -1 : (chunk > 0.68 ? 1 : 0));
          // Chunky MC Amethyst-style stepped crystal ridge & recessed fracture pocket
          if (diag === 0 && x >= 2 && x <= 13 && y >= 2 && y <= 13) idx = Math.min(4, idx + 1);
          else if (diag === 1 && hash2(x >> 1, y >> 1, seed + 19) < 0.45) idx = Math.max(0, idx - 1);
          if ((x === 6 && y === 4) || (x === 10 && y === 9)) idx = Math.min(4, idx + 1);
          if (h < 0.08) idx = Math.max(0, idx - 1);
        } else if (variant.style === 'frosted_ice') {
          // Variant C: Frosted glacial lunar ice-crystal — sharp crystalline fracture plates + frosted interior mist!
          // Asymmetric angular ice plates
          const v1 = (x * 2 + y) % 13;
          const v2 = (x - y * 2 + 32) % 11;
          const plate = hash2((x + (y >> 1)) >> 2, (y - (x >> 2) + 8) >> 2, seed + 7);
          idx = 2 + levelShift + (plate < 0.30 ? -1 : (plate > 0.68 ? 1 : 0));
          // Delicate translucent ice fracture lines (1px crisp cracks)
          if ((v1 === 0 && y > 1 && y < 14 && x > 1) || (v2 === 0 && x > 2 && x < 13 && y > 3 && y < 12)) {
            idx = Math.max(0, idx - 1);
          } else if (v1 === 1 && y > 2 && y < 11 && h > 0.4) {
            idx = Math.min(4, idx + 1);
          }
          // Frosted powdery edge along top/left
          if ((y <= 1 || x <= 1) && h > 0.35) idx = Math.min(4, idx + 1);
        } else {
          // Variant D: Natural prismatic tourmaline/emerald crystal columns — vertical crystal striations & horizontal cleavage joints!
          // Matches multi-column blocky geometry naturally!
          const colBand = [0, 1, 2, 3, 2, 2, 3, 4, 2, 1, 2, 3, 2, 1, 1, 0][x];
          const colShift = colBand - 2;
          // Shift bands slightly across horizontal mineral cleavage step at y=6 and y=11
          const stepOffset = (y >= 11) ? -1 : (y >= 6 ? 0 : 1);
          idx = 2 + levelShift + Math.round((colShift + stepOffset * 0.7) * 0.75);
          // Natural horizontal crystal growth striation notch
          if ((y === 5 || y === 10) && x >= 1 && x <= 14) {
            idx = (x % 3 === 0) ? Math.min(4, idx + 1) : Math.max(0, idx - 1);
          }
          // Vertical micro-vein
          if (h < 0.12) idx = Math.max(0, idx - 1);
          else if (h > 0.91) idx = Math.min(4, idx + 1);
        }

        // Subtle crisp mineral 1px bevel frame so stacked columns separate cleanly without plastic outlines!
        if (x === 0 || y === 0) idx = Math.min(4, Math.max(idx, 2 + levelShift));
        if (x === 15 || y === 15) idx = Math.max(0, Math.min(idx, 1 + levelShift));

        // Tiny pinpoint crystalline twinkle (max 2 pixels per tile — subtle, never striped!)
        if ((x === 3 && y === 3) || (x === 4 && y === 3 && levelShift >= 1)) idx = 4;

        idx = Math.max(0, Math.min(4, idx));
        return { rgb: C[idx] };
      });
    }

    makeCrystalTile('moonglassDark',   -1, 201);
    makeCrystalTile('moonglass',        0, 211);
    makeCrystalTile('moonglassRidge',   0, 223);
    makeCrystalTile('moonglassBright',  1, 233);

    // Crown Gem Tile (`moonglassDiamond`): crisp faceted mineral gem cut (beveled emerald/diamond pixel art!)
    paintTile('moonglassDiamond', (x, y) => {
      const dx = Math.abs(x - 7.5), dy = Math.abs(y - 7.5);
      const d = Math.max(dx, dy);
      const m = dx + dy;
      let idx = 2;
      if (d <= 2.5) idx = (x <= 7 && y <= 7) ? 4 : 3;
      else if (d <= 5.5) idx = (x + y < 15) ? 3 : 2;
      else idx = (x + y < 15) ? 2 : 1;
      if (x === 0 || y === 0) idx = Math.min(4, idx + 1);
      if (x === 15 || y === 15) idx = Math.max(0, idx - 1);
      if (m <= 3.5 && x === 6 && y === 6) idx = 4;
      if (m >= 12.5) idx = 0;
      return { rgb: C[Math.max(0, Math.min(4, idx))] };
    });

    // Glowing Cores & Translucent Shader Preview Tiles (soft ethereal mist)
    paintTile('lunarCoreWhite', (x, y) => {
      const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
      return { rgb: d <= 5.5 ? K[3] : (d <= 6.5 ? K[2] : K[1]) };
    });
    paintTile('lunarCoreCyan', (x, y) => {
      const edge = x === 0 || y === 0 || x === 15 || y === 15;
      return { rgb: edge ? K[0] : K[1], a: 0.36 };
    });
    paintTile('coreHullCyan', () => ({ rgb: K[0], a: 0.36 }));
    paintTile('shaderCloud', (x, y) => {
      const idx = y < 4 ? 2 : (y < 13 ? 1 : 0);
      return { rgb: K[idx], a: 0.42 };
    });
    paintTile('shaderCore', () => ({ rgb: K[3], a: 0.94 }));
    paintTile('runeGlow', (x, y) => {
      const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
      return { rgb: d <= 4 ? A[3] : A[2] };
    });

    // Keep P1 helper slots cleanly populated too
    makeStoneTile('shieldRune',  { baseIdx: 2, crack: true,  carved: true, seed: 301, accentGroove: true });
    makeStoneTile('shieldFlute', { baseIdx: 1, crack: false, carved: true, seed: 311 });

    return canvas.toDataURL('image/png');
  }

  // Ensure Celestial Champion P3 tab is open & selected
  const proj = ModelProject.all.find(p => p.model_identifier === 'celestial_champion_p3');
  if (!proj) throw new Error('Celestial Champion P3 tab not found!');
  proj.select();
  Modes.options.edit.select();

  const tex = Texture.all[0];
  if (!tex) throw new Error('Texture not found on P3 project!');

  const p = Preview.selected;
  p.setProjectionMode(false);

  async function applyTextureDataUrl(tex, dataUrl) {
    const img = new Image();
    img.src = dataUrl;
    await img.decode();
    tex.img = img;
    tex.source = dataUrl;
    tex.canvas.width = img.width;
    tex.canvas.height = img.height;
    const tctx = tex.canvas.getContext('2d');
    tctx.clearRect(0, 0, img.width, img.height);
    tctx.drawImage(img, 0, 0);
    if (tex.material && tex.material.map) {
      tex.material.map.image = tex.canvas;
      tex.material.map.needsUpdate = true;
    }
    tex.updateMaterial();
    Canvas.updateAll();
  }

  const results = [];
  for (const v of VARIANTS) {
    const dataUrl = paintAtlas(v);
    fs.writeFileSync(path.join(OUT_DIR, `atlas_${v.id}.png`), Buffer.from(dataUrl.split(',')[1], 'base64'));
    await applyTextureDataUrl(tex, dataUrl);

    // Capture Front + 3/4 Hero close-up so mineral texture & color harmony are super readable!
    const shots = [
      { key: 'front', pos: [0, 44, -104], target: [0, 40, 0] },
      { key: 'hero',  pos: [64, 50, -82], target: [0, 40, 0] }
    ];
    for (const s of shots) {
      p.camera.position.set(s.pos[0], s.pos[1], s.pos[2]);
      p.controls.target.set(s.target[0], s.target[1], s.target[2]);
      p.camera.lookAt(p.controls.target);
      p.controls.update();
      p.render();
      p.render();
      const snap = p.canvas.toDataURL('image/png');
      fs.writeFileSync(path.join(OUT_DIR, `p3_${v.id}_${s.key}.png`), Buffer.from(snap.split(',')[1], 'base64'));
    }
    results.push({ id: v.id, label: v.label });
  }

  // Leave Variant A cleanly applied in Blockbench viewport for immediate interactive inspection
  const dataUrlA = 'data:image/png;base64,' + fs.readFileSync(path.join(OUT_DIR, 'atlas_A.png')).toString('base64');
  await applyTextureDataUrl(tex, dataUrlA);
  p.camera.position.set(64, 50, -82);
  p.controls.target.set(0, 40, 0);
  p.camera.lookAt(p.controls.target);
  p.controls.update();
  p.render();

  return JSON.stringify(results);
})();
