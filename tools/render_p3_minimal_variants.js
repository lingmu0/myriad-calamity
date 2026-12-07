(async () => {
  const fs = require('fs');
  const path = require('path');

  const ROOT = 'E:/大学/javacode/mc/myriad_calamity';
  const VDIR = path.join(ROOT, 'modeling/previews/v8_minimal_variants');
  const LDIR = path.join(ROOT, 'modeling/previews/v8_minimal_layers');
  fs.mkdirSync(VDIR, { recursive: true });
  fs.mkdirSync(LDIR, { recursive: true });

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

  // Four ULTRA-CLEAN, MINIMALIST, NON-PLASTIC Minecraft mineral editions (zero speckling, zero noise, zero plastic stripes!)
  const VARIANTS = [
    {
      id: 'A2',
      label: 'A2: Minimal DST Sage Jade + Smooth Slate',
      mode: 'clean_facet',
      stone: [
        [36, 42, 52],   // 0: clean deep bevel shadow
        [52, 60, 74],   // 1: dark polished moonstone
        [72, 83, 99],   // 2: main smooth charcoal-slate
        [96, 110, 126], // 3: soft chiseled top edge
        [124, 138, 154] // 4: subtle pale rim
      ],
      crystal: [
        [66, 98, 90],   // 0: calm sage edge shade
        [96, 136, 122], // 1: lower jade facet
        [132, 174, 158],// 2: clean matte sage moonglass body
        [174, 210, 194],// 3: upper pale jade facet
        [218, 238, 226] // 4: quiet frosted corner highlight
      ],
      accent: [[92, 148, 144], [148, 202, 196]],
      core: [[168, 224, 228], [206, 240, 242], [236, 250, 250], [250, 254, 253]]
    },
    {
      id: 'B2',
      label: 'B2: Minimal MC Prismarine + Polished Deepslate',
      mode: 'clean_block',
      stone: [
        [32, 36, 44],   // 0: polished deepslate groove
        [48, 54, 65],   // 1: dark deepslate
        [68, 76, 89],   // 2: vanilla polished deepslate body
        [92, 102, 116], // 3: clean cut lip
        [120, 132, 146] // 4: soft highlight
      ],
      crystal: [
        [52, 102, 98],  // 0: deep matte prismarine edge
        [80, 142, 134], // 1: sea-jade shadow plane
        [116, 180, 170],// 2: clean frosted prismarine body
        [160, 212, 202],// 3: soft light aqua plane
        [210, 238, 232] // 4: subtle mineral glint
      ],
      accent: [[76, 148, 150], [136, 202, 202]],
      core: [[158, 222, 234], [198, 238, 245], [230, 249, 252], [248, 254, 255]]
    },
    {
      id: 'C2',
      label: 'C2: Minimal Glacial Porcelain + Obsidian Slate',
      mode: 'clean_ice',
      stone: [
        [25, 30, 42],   // 0: deep obsidian groove
        [40, 47, 65],   // 1: dark lunar slate
        [59, 69, 92],   // 2: sleek obsidian-blue stone
        [86, 100, 128], // 3: crisp moonlight bevel
        [122, 138, 166] // 4: pale silver edge
      ],
      crystal: [
        [78, 116, 136], // 0: cool ice shadow edge
        [114, 156, 176],// 1: lower ice-blue facet
        [156, 196, 212],// 2: clean frosted lunar porcelain
        [198, 227, 238],// 3: upper pale frost plane
        [236, 248, 252] // 4: clean snow-crystal edge
      ],
      accent: [[102, 156, 188], [166, 214, 236]],
      core: [[164, 218, 242], [204, 236, 250], [234, 248, 254], [250, 254, 255]]
    },
    {
      id: 'D2',
      label: 'D2: Minimal Prismatic Jade Pillar + Clean Basalt',
      mode: 'clean_pillar',
      stone: [
        [32, 36, 40],   // 0: basalt seam
        [49, 56, 62],   // 1: dark smooth basalt
        [71, 80, 87],   // 2: clean basalt body
        [97, 108, 115], // 3: beveled basalt edge
        [128, 140, 144] // 4: muted rim
      ],
      crystal: [
        [46, 94, 86],   // 0: deep jade column edge
        [72, 132, 118], // 1: shaded vertical band
        [108, 172, 152],// 2: clean emerald-jade pillar face
        [154, 206, 186],// 3: lit vertical ridge plane
        [208, 236, 220] // 4: clean pale mineral crest
      ],
      accent: [[68, 136, 126], [134, 198, 182]],
      core: [[154, 224, 216], [196, 240, 234], [230, 250, 246], [248, 254, 252]]
    }
  ];

  function paintMinimalAtlas(v) {
    const SIZE = 128;
    const canvas = document.createElement('canvas');
    canvas.width = SIZE;
    canvas.height = SIZE;
    const ctx = canvas.getContext('2d');
    ctx.imageSmoothingEnabled = false;
    ctx.clearRect(0, 0, SIZE, SIZE);

    const S = v.stone;
    const C = v.crystal;
    const A = v.accent;
    const K = v.core;

    function put(x, y, rgb, alpha = 1) {
      ctx.fillStyle = alpha < 1
        ? `rgba(${rgb[0]},${rgb[1]},${rgb[2]},${alpha.toFixed(3)})`
        : `rgb(${rgb[0]},${rgb[1]},${rgb[2]})`;
      ctx.fillRect(x, y, 1, 1);
    }

    function tile(key, fn) {
      const [x0, y0, x1, y1] = TILE_RECTS[key];
      const w = x1 - x0, h = y1 - y0;
      for (let y = 0; y < h; y++) {
        for (let x = 0; x < w; x++) {
          const r = fn(x, y, w, h);
          if (r) put(x0 + x, y0 + y, r.rgb, r.a === undefined ? 1 : r.a);
        }
      }
    }

    // ---- ULTRA-CLEAN POLISHED MINECRAFT STONE (Polished Deepslate / Smooth Basalt simplicity!) ----
    function paintCleanStone(key, baseIdx, opts = {}) {
      const { crack = false, trim = false, groove = false } = opts;
      tile(key, (x, y) => {
        let idx = baseIdx;
        // Subtle calm 2-zone stone plane (upper-left softly lit, lower-right softly grounded — ZERO noise dots!)
        if (x + y <= 7) idx = Math.min(4, baseIdx + 1);
        else if (x + y >= 24) idx = Math.max(0, baseIdx - 1);

        // Single clean horizontal stone strata step (very restrained)
        if (y === 10 && x >= 3 && x <= 12 && !trim) idx = Math.max(0, baseIdx - 1);

        // Crisp 1px Minecraft polished-block bevel frame
        if (x === 0 || y === 0) idx = Math.min(4, baseIdx + 1);
        if (x === 15 || y === 15) idx = Math.max(0, baseIdx - 1);
        if ((x === 0 && y === 15) || (x === 15 && y === 0)) idx = baseIdx;

        // Clean architectural inset frame for chalice / clamp armor (ZERO clutter rivets!)
        if (trim) {
          const insetTopLeft = ((x === 2 && y >= 2 && y <= 13) || (y === 2 && x >= 2 && x <= 13));
          const insetBotRight = ((x === 13 && y >= 2 && y <= 13) || (y === 13 && x >= 2 && x <= 13));
          if (insetTopLeft) idx = Math.max(0, baseIdx - 1);
          else if (insetBotRight) idx = Math.min(4, baseIdx + 1);
          if (groove && x === 7 && y >= 5 && y <= 10) return { rgb: A[0] };
          if (groove && x === 8 && y >= 5 && y <= 10) return { rgb: A[1] };
        }

        // Single clean minimal stepped crack (ONLY on cracked stone tile!)
        if (crack) {
          const line = [[10,2],[10,3],[9,4],[9,5],[8,6],[8,7],[7,8],[7,9],[6,10],[6,11],[5,12]];
          for (const [cx, cy] of line) {
            if (x === cx && y === cy) idx = 0;
            else if (x === cx - 1 && y === cy) idx = Math.min(4, baseIdx + 1);
          }
        }

        return { rgb: S[Math.max(0, Math.min(4, idx))] };
      });
    }

    paintCleanStone('moonRock',        2);
    paintCleanStone('moonRockCracked', 2, { crack: true });
    paintCleanStone('moonRockLight',   3);
    paintCleanStone('moonRockDark',    1);
    paintCleanStone('lunarDark',       0);
    paintCleanStone('moonRockBoulder', 2, { crack: true });
    paintCleanStone('shieldTop',       3, { trim: true });
    paintCleanStone('shieldTrim',      2, { trim: true });
    paintCleanStone('keyholeStone',    2, { trim: true, groove: true });
    paintCleanStone('chalicePlate',    2, { trim: true, groove: v.id === 'C2' });
    paintCleanStone('clampArmor',      1, { trim: true });
    paintCleanStone('diamondBoss',     3, { trim: true });

    // ---- ULTRA-CLEAN MINIMALIST MOONGLASS CRYSTAL (ZERO speckles, ZERO plastic stripes!) ----
    function paintCleanCrystal(key, shift) {
      tile(key, (x, y) => {
        let idx = 2 + shift;

        if (v.mode === 'clean_facet') {
          // A2: Just TWO calm interlocking diagonal mineral planes + 1 short subtle cleavage notch!
          if (x * 2 + y * 3 < 28) idx = 3 + shift;
          else if (x * 2 + y * 3 > 46) idx = 1 + shift;
          else idx = 2 + shift;
          // One restrained 4-pixel mineral fracture accent
          if ((x === 10 && y === 5) || (x === 9 && y === 6) || (x === 9 && y === 7) || (x === 8 && y === 8)) {
            idx = Math.max(0, idx - 1);
          }
        } else if (v.mode === 'clean_block') {
          // B2: Clean frosted Minecraft crystal block (quiet matte center + crisp stepped inner facet!)
          const inCore = x >= 2 && x <= 13 && y >= 2 && y <= 13;
          idx = 2 + shift;
          if (inCore && x + y <= 11) idx = 3 + shift;
          else if (inCore && x + y >= 20) idx = 1 + shift;
          // Single minimalist horizontal crystal seam
          if (y === 9 && x >= 3 && x <= 11) idx = Math.max(0, 1 + shift);
          if (y === 8 && x >= 3 && x <= 8)  idx = Math.min(4, 3 + shift);
        } else if (v.mode === 'clean_ice') {
          // C2: Sleek two-plane lunar porcelain crystal with ONE delicate ice-facet line!
          idx = (x + y < 14) ? (3 + shift) : (2 + shift);
          if (x + y > 23) idx = 1 + shift;
          // Single clean diagonal frost hairline (4px)
          if ((x === 5 && y === 9) || (x === 6 && y === 8) || (x === 7 && y === 7) || (x === 8 && y === 6)) {
            idx = Math.min(4, idx + 1);
          }
        } else {
          // D2: Minimalist 3-band vertical prismatic crystal column (dark edge -> jade body -> clean lit spine!)
          if (x <= 2) idx = 1 + shift;
          else if (x >= 3 && x <= 6) idx = 3 + shift;
          else if (x >= 7 && x <= 12) idx = 2 + shift;
          else idx = 1 + shift;
          // One clean horizontal crystal growth joint at y = 8
          if (y === 8 && x >= 2 && x <= 13) idx = Math.max(0, idx - 1);
          if (y === 7 && x >= 3 && x <= 6)  idx = Math.min(4, idx + 1);
        }

        // Clean subtle 1px mineral block bevel (makes stacked columns read crisply without heavy borders!)
        if (x === 0 || y === 0) idx = Math.min(4, Math.max(idx, 2 + shift));
        if (x === 15 || y === 15) idx = Math.max(0, Math.min(idx, 1 + shift));
        // Quiet 2px corner gleam (matte mineral sheen, NEVER a plastic white stripe!)
        if ((x === 2 && y === 2) || (x === 3 && y === 2 && shift >= 1)) idx = 4;

        idx = Math.max(0, Math.min(4, idx));
        return { rgb: C[idx] };
      });
    }

    paintCleanCrystal('moonglassDark',   -1);
    paintCleanCrystal('moonglass',        0);
    paintCleanCrystal('moonglassRidge',   0);
    paintCleanCrystal('moonglassBright',  1);

    // Minimalist Faceted Crown Gem (`moonglassDiamond`)
    tile('moonglassDiamond', (x, y) => {
      const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
      let idx = 2;
      if (d <= 2.5) idx = 4;
      else if (d <= 5.5) idx = (x + y < 15) ? 3 : 2;
      else idx = (x + y < 15) ? 2 : 1;
      if (x === 0 || y === 0) idx = Math.min(4, idx + 1);
      if (x === 15 || y === 15) idx = Math.max(0, idx - 1);
      return { rgb: C[Math.max(0, Math.min(4, idx))] };
    });

    // Core & Translucent Shader Tiles
    tile('lunarCoreWhite', (x, y) => {
      const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
      return { rgb: d <= 5.5 ? K[3] : K[2] };
    });
    tile('lunarCoreCyan', () => ({ rgb: K[1], a: 0.36 }));
    tile('coreHullCyan',  () => ({ rgb: K[0], a: 0.36 }));
    tile('shaderCloud',   (x, y) => ({ rgb: y < 5 ? K[2] : K[1], a: 0.42 }));
    tile('shaderCore',    () => ({ rgb: K[3], a: 0.94 }));
    tile('runeGlow',      () => ({ rgb: A[1] }));
    paintCleanStone('shieldRune',  2, { trim: true, groove: true });
    paintCleanStone('shieldFlute', 1, { trim: true });

    return canvas.toDataURL('image/png');
  }

  const proj = ModelProject.all.find(p => p.model_identifier === 'celestial_champion_p3');
  if (!proj) throw new Error('Celestial Champion P3 tab not found!');
  proj.select();
  Modes.options.edit.select();

  const tex = Texture.all[0];
  const p = Preview.selected;
  p.setProjectionMode(false);
  const renderer = p.renderer;
  const scene = p.scene || Canvas.scene;
  const oldClearColor = new THREE.Color();
  renderer.getClearColor(oldClearColor);
  const oldClearAlpha = renderer.getClearAlpha();
  const prevGrid = p.grid && p.grid.visible;
  const prevHelperVis = [];
  if (scene) {
    for (const obj of scene.children) {
      if (obj.type === 'GridHelper' || obj.type === 'AxesHelper' || obj.type === 'LineSegments' || obj.name === 'grid' || obj.name === 'axis') {
        prevHelperVis.push([obj, obj.visible]);
        obj.visible = false;
      }
    }
  }
  if (p.grid) p.grid.visible = false;

  const byName = {};
  for (const g of Group.all) byName[g.name] = g;
  const setGroupVis = (name, vis) => {
    const g = byName[name];
    if (!g) return;
    g.visibility = vis;
    if (g.mesh) g.mesh.visible = vis;
  };

  async function applyTextureDataUrl(dataUrl) {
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

  function renderTransparent(filePath) {
    const prevBg = scene.background;
    scene.background = null;
    renderer.setClearColor(0x000000, 0);
    renderer.clear(true, true, true);
    renderer.render(scene, p.camera);
    const dataUrl = p.canvas.toDataURL('image/png');
    fs.writeFileSync(filePath, Buffer.from(dataUrl.split(',')[1], 'base64'));
    scene.background = prevBg;
  }

  function projectPoint(pt) {
    p.camera.updateMatrixWorld();
    const v = new THREE.Vector3(pt[0], pt[1], pt[2]).project(p.camera);
    const w = p.canvas.width, h = p.canvas.height;
    return [(v.x * 0.5 + 0.5) * w, (-v.y * 0.5 + 0.5) * h];
  }

  const shots = [
    { key: 'front', pos: [ 0, 44, -104], target: [0, 42, 0] },
    { key: 'hero',  pos: [62, 50,  -84], target: [0, 42, 0] }
  ];

  setGroupVis('shader_head_preview', false);

  const meta = { canvas: [p.canvas.width, p.canvas.height], shots: {} };
  for (const s of shots) {
    p.camera.position.set(s.pos[0], s.pos[1], s.pos[2]);
    p.controls.target.set(s.target[0], s.target[1], s.target[2]);
    p.camera.lookAt(p.controls.target);
    p.controls.update();
    const c = projectPoint([0, 47.0, 0]);
    const top = projectPoint([0, 47.0 + 18.88, 0]);
    meta.shots[s.key] = { center: c, radiusPx: Math.hypot(top[0] - c[0], top[1] - c[1]) };
  }

  for (const v of VARIANTS) {
    const dataUrl = paintMinimalAtlas(v);
    fs.writeFileSync(path.join(VDIR, `atlas_${v.id}.png`), Buffer.from(dataUrl.split(',')[1], 'base64'));
    await applyTextureDataUrl(dataUrl);

    for (const s of shots) {
      p.camera.position.set(s.pos[0], s.pos[1], s.pos[2]);
      p.controls.target.set(s.target[0], s.target[1], s.target[2]);
      p.camera.lookAt(p.controls.target);
      p.controls.update();

      setGroupVis('lower_spire', true);
      setGroupVis('horn_anchor_b', true);
      setGroupVis('horn_anchor_l', false);
      setGroupVis('horn_anchor_r', false);
      setGroupVis('crown_halo', false);
      renderTransparent(path.join(LDIR, `${v.id}_${s.key}_back.png`));

      setGroupVis('lower_spire', false);
      setGroupVis('horn_anchor_b', false);
      setGroupVis('horn_anchor_l', true);
      setGroupVis('horn_anchor_r', true);
      setGroupVis('crown_halo', true);
      renderTransparent(path.join(LDIR, `${v.id}_${s.key}_front.png`));
    }
  }

  // Restore visibility & leave Minimal A2 live in Blockbench!
  for (const name of ['lower_spire', 'horn_anchor_b', 'horn_anchor_l', 'horn_anchor_r', 'crown_halo', 'shader_head_preview']) {
    setGroupVis(name, true);
  }
  const urlA2 = 'data:image/png;base64,' + fs.readFileSync(path.join(VDIR, 'atlas_A2.png')).toString('base64');
  await applyTextureDataUrl(urlA2);
  for (const [obj, vis] of prevHelperVis) obj.visible = vis;
  if (p.grid && prevGrid !== undefined) p.grid.visible = prevGrid;
  renderer.setClearColor(oldClearColor, oldClearAlpha);
  p.camera.position.set(62, 50, -84);
  p.controls.target.set(0, 42, 0);
  p.camera.lookAt(p.controls.target);
  p.controls.update();
  p.render();

  fs.writeFileSync(path.join(LDIR, 'meta.json'), JSON.stringify(meta, null, 2));
  return JSON.stringify(VARIANTS.map(v => v.id));
})();
