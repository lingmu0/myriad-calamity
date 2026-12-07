(() => {
  const fs = require('fs');
  const path = require('path');

  const ROOT = 'E:/大学/javacode/mc/myriad_calamity';
  const MODELING = path.join(ROOT, 'modeling');
  const ASSETS = path.join(ROOT, 'src/main/resources/assets/myriad_calamity');

  function ensureDir(dir) { fs.mkdirSync(dir, { recursive: true }); }

  function clearProject() {
    [...Animation.all].forEach(a => a.remove());
    [...Texture.all].forEach(t => t.remove());
    [...Outliner.elements].forEach(e => e.remove());
    [...Group.all].forEach(g => g.remove());
  }

  function openOrCreateFreeTab(name, identifier, texSize = 128) {
    const stale = ModelProject.all.find(p => p.model_identifier === identifier);
    if (stale) {
      stale.select();
      if (Format.id === 'free') {
        clearProject();
      } else {
        stale.close(true);
        newProject(Formats.free);
      }
    } else {
      newProject(Formats.free);
    }
    Project.name = name;
    Project.model_identifier = identifier;
    Project.box_uv = false;
    Project.texture_width = texSize;
    Project.texture_height = texSize;
  }

  function sub(a, b) { return [a[0] - b[0], a[1] - b[1], a[2] - b[2]]; }
  function add(a, b) { return [a[0] + b[0], a[1] + b[1], a[2] + b[2]]; }
  function mul(a, s) { return [a[0] * s, a[1] * s, a[2] * s]; }
  function dot(a, b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
  function cross(a, b) {
    return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
  }
  function norm(a) {
    const l = Math.hypot(a[0], a[1], a[2]) || 1;
    return [a[0] / l, a[1] / l, a[2] / l];
  }

  /**
   * True Vanilla Minecraft 128x128 Pixel-Art Atlas (Jappa 1.14+ Style: 16x16 tiles = ~1px per model unit!).
   * - Clean chunky readable pixel blocks (NO realistic micro-noise, NO realistic hairline scratches, NO fine pinstripes!).
   * - Hand-authored Minecraft pixel patterns inspired by Deepslate, Cracked Stone Bricks, Basalt Pillar, Amethyst & Sea Lantern.
   * - 16,384 px total (93.75% lighter than v3's 512x512 atlas, 75% lighter than v4's 256x256!).
   */
  const TILE_RECTS = {
    // Row 0 (y=0..15): 8x true 16x16 Stone & Armor Tiles
    moonRock:         [  0,   0,  16,  16],
    moonRockCracked:  [ 16,   0,  32,  16],
    moonRockLight:    [ 32,   0,  48,  16],
    moonRockDark:     [ 48,   0,  64,  16],
    lunarDark:        [ 64,   0,  80,  16],
    shieldTop:        [ 80,   0,  96,  16],
    shieldTrim:       [ 96,   0, 112,  16],
    keyholeStone:     [112,   0, 128,  16],

    // Row 1 (y=16..31): 8x true 16x16 Moonglass Crystal & Core Tiles
    moonglass:        [  0,  16,  16,  32],
    moonglassBright:  [ 16,  16,  32,  32],
    moonglassDark:    [ 32,  16,  48,  32],
    moonglassDiamond: [ 48,  16,  64,  32],
    lunarCoreWhite:   [ 64,  16,  80,  32],
    lunarCoreCyan:    [ 80,  16,  96,  32],
    shaderCloud:      [ 96,  16, 112,  32],
    shaderCore:       [112,  16, 128,  32],

    // Row 2 (y=32..47): Extra crisp 16x16 Armor & Accent Tiles
    moonglassRidge:   [  0,  32,  16,  48],
    chalicePlate:     [ 16,  32,  32,  48],
    clampArmor:       [ 32,  32,  48,  48],
    runeGlow:         [ 48,  32,  64,  48],
    moonRockBoulder:  [ 64,  32,  80,  48],
    diamondBoss:      [ 80,  32,  96,  48],
    coreHullCyan:     [ 96,  32, 112,  48],

    // Rows 4..7 (y=64..127): Chunky True-MC Feature Sprites (16x32 & 32x64 at crisp 1:1 MC pixel density!)
    shieldRune:       [  0,  64,  32, 128], // 16x32 hand-authored pixel art scaled 2x -> chunky bold MC rune blade!
    shieldFlute:      [ 32,  64,  64, 128]  // Chunky basalt-pillar style wide vertical stone flutes (4 clean ribs, NOT thin pinstripes!)
  };

  function generateMcLunarAtlas(texName) {
    const SIZE = 128;
    const canvas = document.createElement('canvas');
    canvas.width = SIZE;
    canvas.height = SIZE;
    const ctx = canvas.getContext('2d');
    ctx.imageSmoothingEnabled = false;
    ctx.clearRect(0, 0, SIZE, SIZE);

    // Approved C2 Minimalist Palette: Sleek Obsidian-Indigo Slate + Frosted Glacial Lunar Porcelain!
    const S = [
      [25, 30, 42],   // 0: deep obsidian groove
      [40, 47, 65],   // 1: dark lunar slate
      [59, 69, 92],   // 2: sleek obsidian-blue stone
      [86, 100, 128], // 3: crisp moonlight bevel
      [122, 138, 166] // 4: pale silver stone edge
    ];
    const C = [
      [78, 116, 136], // 0: cool ice shadow edge
      [114, 156, 176],// 1: lower ice-blue facet
      [156, 196, 212],// 2: clean frosted lunar porcelain
      [198, 227, 238],// 3: upper pale frost plane
      [236, 248, 252] // 4: clean snow-crystal edge
    ];
    const A = [
      [102, 156, 188],// 0: cool silver-cyan carved rune groove
      [166, 214, 236],// 1: bright luminous ice-blue rune glow
      [226, 246, 254] // 2: crisp pale rune heart
    ];
    const K = [
      [164, 218, 242],// 0: glacial cyan halo
      [204, 236, 250],// 1: luminous mist
      [234, 248, 254],// 2: bright white-cyan core
      [250, 254, 255] // 3: pure white heart
    ];

    function put(x, y, rgb, alpha = 1) {
      ctx.fillStyle = alpha < 1
        ? 'rgba(' + rgb[0] + ',' + rgb[1] + ',' + rgb[2] + ',' + alpha.toFixed(3) + ')'
        : 'rgb(' + rgb[0] + ',' + rgb[1] + ',' + rgb[2] + ')';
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

    // 1. Minimalist Sleek Obsidian-Slate Stone (ZERO noisy speckles or clutter!)
    function paintCleanStone(key, baseIdx, opts = {}) {
      const { crack = false, trim = false, groove = false } = opts;
      tile(key, (x, y) => {
        let idx = baseIdx;
        if (x + y <= 7) idx = Math.min(4, baseIdx + 1);
        else if (x + y >= 24) idx = Math.max(0, baseIdx - 1);

        if (y === 10 && x >= 3 && x <= 12 && !trim) idx = Math.max(0, baseIdx - 1);

        if (x === 0 || y === 0) idx = Math.min(4, baseIdx + 1);
        if (x === 15 || y === 15) idx = Math.max(0, baseIdx - 1);
        if ((x === 0 && y === 15) || (x === 15 && y === 0)) idx = baseIdx;

        if (trim) {
          const insetTopLeft = ((x === 2 && y >= 2 && y <= 13) || (y === 2 && x >= 2 && x <= 13));
          const insetBotRight = ((x === 13 && y >= 2 && y <= 13) || (y === 13 && x >= 2 && x <= 13));
          if (insetTopLeft) idx = Math.max(0, baseIdx - 1);
          else if (insetBotRight) idx = Math.min(4, baseIdx + 1);
          if (groove && x === 7 && y >= 5 && y <= 10) return { rgb: A[0] };
          if (groove && x === 8 && y >= 5 && y <= 10) return { rgb: A[1] };
        }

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
    paintCleanStone('chalicePlate',    2, { trim: true, groove: true });
    paintCleanStone('clampArmor',      1, { trim: true });
    paintCleanStone('diamondBoss',     3, { trim: true, groove: true });

    // 2. Minimalist Frosted Glacial Porcelain Crystal (C2: sleek two-plane facet + single crisp ice hairline!)
    function paintCleanCrystal(key, shift) {
      tile(key, (x, y) => {
        let idx = (x + y < 14) ? (3 + shift) : (2 + shift);
        if (x + y > 23) idx = 1 + shift;
        if ((x === 5 && y === 9) || (x === 6 && y === 8) || (x === 7 && y === 7) || (x === 8 && y === 6)) {
          idx = Math.min(4, idx + 1);
        }
        if (x === 0 || y === 0) idx = Math.min(4, Math.max(idx, 2 + shift));
        if (x === 15 || y === 15) idx = Math.max(0, Math.min(idx, 1 + shift));
        if ((x === 2 && y === 2) || (x === 3 && y === 2 && shift >= 1)) idx = 4;
        idx = Math.max(0, Math.min(4, idx));
        return { rgb: C[idx] };
      });
    }

    paintCleanCrystal('moonglassDark',   -1);
    paintCleanCrystal('moonglass',        0);
    paintCleanCrystal('moonglassRidge',   0);
    paintCleanCrystal('moonglassBright',  1);

    // 3. Minimalist Faceted Glacial Crown Gem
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

    // 4. Core & Translucent Shader Tiles
    tile('lunarCoreWhite', (x, y) => {
      const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
      return { rgb: d <= 5.5 ? K[3] : K[2] };
    });
    tile('lunarCoreCyan', () => ({ rgb: K[1], a: 0.36 }));
    tile('coreHullCyan',  () => ({ rgb: K[0], a: 0.36 }));
    tile('shaderCloud',   (x, y) => ({ rgb: y < 5 ? K[2] : K[1], a: 0.42 }));
    tile('shaderCore',    () => ({ rgb: K[3], a: 0.94 }));
    tile('runeGlow',      (x, y) => {
      const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
      return { rgb: d <= 4 ? A[2] : A[1] };
    });

    // 5. Minimalist C2 Obsidian-Slate Shield Blade with Clean Carved Ice-Blue Lunar Rune (32x64, 2px chunky!)
    tile('shieldRune', (x, y) => {
      const gx = x >> 1, gy = y >> 1;
      let rgb = S[2];
      if (gx === 0 || gy === 0) rgb = S[3];
      else if (gx === 15 || gy === 31) rgb = S[1];
      else if (gx + gy <= 10) rgb = S[3];
      else if (gx + gy >= 38) rgb = S[1];
      const isSpine = (gx === 7 || gx === 8) && gy >= 4 && gy <= 27;
      const isChev1 = (gy === 6 && (gx === 5 || gx === 10)) || (gy === 7 && (gx === 6 || gx === 9));
      const isChev2 = (gy === 14 && (gx === 5 || gx === 10)) || (gy === 15 && (gx === 6 || gx === 9));
      const isGem   = (gy === 10 || gy === 11) && (gx >= 6 && gx <= 9);
      if (isGem) rgb = (gx === 7 || gx === 8) ? A[2] : A[1];
      else if (isSpine) rgb = (gy % 4 === 0) ? A[2] : A[1];
      else if (isChev1 || isChev2) rgb = A[0];
      return { rgb };
    });

    // 6. Clean Minimalist Carved Obsidian Stone Flutes (32x64)
    tile('shieldFlute', (x, y) => {
      const gx = x >> 1, gy = y >> 1;
      let idx = 1;
      if (gy === 0) idx = 2;
      else if (gy >= 30) idx = 0;
      else if (gx === 0 || gx === 8) idx = 2;
      else if (gx === 7 || gx === 15) idx = 0;
      return { rgb: S[idx] };
    });

    const dataUrl = canvas.toDataURL('image/png');
    const texture = new Texture({ name: texName + '.png', mode: 'bitmap' }).fromDataURL(dataUrl).add(false);
    texture.uv_width = SIZE;
    texture.uv_height = SIZE;
    return { texture, dataUrl };
  }

  function tileUV(matKey, pad = 0.25) {
    const r = TILE_RECTS[matKey];
    if (!r) throw new Error('Unknown material: ' + matKey);
    return [r[0] + pad, r[1] + pad, r[2] - pad, r[3] - pad];
  }

  function createMcBuilder(texName) {
    const { texture, dataUrl } = generateMcLunarAtlas(texName);
    const bones = {};
    let cubeCount = 0;
    let meshCount = 0;
    let faceCount = 0;

    function group(name, origin, parent = null, rotation = [0, 0, 0]) {
      if (bones[name]) throw new Error('Duplicate bone: ' + name);
      const target = parent ? (typeof parent === 'string' ? bones[parent] : parent) : 'root';
      if (parent && !target) throw new Error('Unknown parent: ' + parent);
      const g = new Group({ name, origin, rotation }).addTo(target).init();
      bones[name] = g;
      return g;
    }

    function box(name, bone, center, size, matKey, rotation = [0, 0, 0], origin = null, opts = {}) {
      const hx = size[0] / 2, hy = size[1] / 2, hz = size[2] / 2;
      const from = [center[0] - hx, center[1] - hy, center[2] - hz];
      const to = [center[0] + hx, center[1] + hy, center[2] + hz];

      const c = new Cube({
        name, from, to,
        origin: origin ? [...origin] : [...center],
        rotation: [...rotation],
        shade: opts.shade !== undefined ? opts.shade : true,
        box_uv: false,
        autouv: 0
      }).addTo(bones[bone]).init();

      const skip = new Set(opts.skipFaces || []);
      for (const f of ['north', 'south', 'east', 'west', 'up', 'down']) {
        if (skip.has(f)) {
          c.faces[f].texture = null;
          continue;
        }
        const mk = (opts.faceMats && opts.faceMats[f]) || matKey;
        const uv = (opts.faceUVs && opts.faceUVs[f]) || tileUV(mk, 0.25);
        c.faces[f].uv = uv;
        c.faces[f].texture = texture.uuid;
        faceCount++;
      }
      cubeCount++;
      return c;
    }

    function buildMesh(name, bone, origin, vertList, faceSpecs, opts = {}) {
      const vObj = {};
      for (let i = 0; i < vertList.length; i++) {
        vObj['v' + i] = [
          Number(vertList[i][0].toFixed(4)),
          Number(vertList[i][1].toFixed(4)),
          Number(vertList[i][2].toFixed(4))
        ];
      }
      const mesh = new Mesh({
        name,
        origin: [...origin],
        rotation: opts.rotation ? [...opts.rotation] : [0, 0, 0],
        shade: opts.shade !== undefined ? opts.shade : true,
        vertices: vObj
      });

      const facesOut = {};
      for (let fi = 0; fi < faceSpecs.length; fi++) {
        const spec = faceSpecs[fi];
        let idxs = [...spec.verts];
        const p0 = vertList[idxs[0]], p1 = vertList[idxs[1]], p2 = vertList[idxs[2]];
        const n = cross(sub(p1, p0), sub(p2, p0));
        if (Math.hypot(n[0], n[1], n[2]) < 1e-5) continue;
        let flipped = false;
        if (spec.outward && dot(n, spec.outward) < 0) {
          idxs.reverse();
          flipped = true;
        }
        const [u0, v0, u1, v1] = tileUV(spec.mat, 0.25);
        const uvMap = {};
        if (spec.uvs) {
          const orderedUvs = flipped ? [...spec.uvs].reverse() : spec.uvs;
          for (let k = 0; k < idxs.length; k++) {
            uvMap['v' + idxs[k]] = [
              u0 + orderedUvs[k][0] * (u1 - u0),
              v0 + orderedUvs[k][1] * (v1 - v0)
            ];
          }
        } else if (idxs.length === 4) {
          const def = [[0, 1], [1, 1], [1, 0], [0, 0]];
          for (let k = 0; k < 4; k++) {
            uvMap['v' + idxs[k]] = [u0 + def[k][0] * (u1 - u0), v0 + def[k][1] * (v1 - v0)];
          }
        } else {
          const def = [[0, 1], [1, 1], [0.5, 0]];
          for (let k = 0; k < 3; k++) {
            uvMap['v' + idxs[k]] = [u0 + def[k][0] * (u1 - u0), v0 + def[k][1] * (v1 - v0)];
          }
        }
        facesOut['f' + fi] = new MeshFace(mesh, {
          vertices: idxs.map(k => 'v' + k),
          uv: uvMap,
          texture: texture.uuid
        });
        faceCount++;
      }
      mesh.addFaces(...Object.values(facesOut));
      mesh.addTo(bones[bone]).init();
      meshCount++;
      return mesh;
    }

    function mcCrystalSpire(name, bone, origin, spine, matMain = 'moonglass', matTip = 'moonglassBright', opts = {}) {
      const sides = opts.sides || 4;
      const angleOffsetRad = opts.angleOffsetRad !== undefined ? opts.angleOffsetRad : Math.PI / 4;
      const verts = [];
      const faces = [];
      const rings = [];
      const nPts = spine.length;
      let prevRight = null;

      for (let i = 0; i < nPts; i++) {
        const pt = spine[i];
        const rel = sub(pt.p, origin);
        if (pt.rx <= 0.05 && pt.rz <= 0.05) {
          verts.push(rel);
          rings.push([verts.length - 1]);
          continue;
        }
        const tang = i === 0 ? norm(sub(spine[1].p, pt.p))
          : (i === nPts - 1 ? norm(sub(pt.p, spine[i - 1].p))
            : norm(sub(spine[i + 1].p, spine[i - 1].p)));
        let right = null;
        if (prevRight) {
          const proj = sub(prevRight, mul(tang, dot(prevRight, tang)));
          if (Math.hypot(proj[0], proj[1], proj[2]) > 1e-4) right = norm(proj);
        }
        if (!right) {
          const refAxis = opts.refAxis || (Math.abs(tang[2]) < 0.9 ? [0, 0, 1] : [1, 0, 0]);
          right = norm(cross(tang, refAxis));
        }
        const fwd = norm(cross(right, tang));
        prevRight = right;

        const ring = [];
        for (let s = 0; s < sides; s++) {
          const ang = (s / sides) * Math.PI * 2 + angleOffsetRad;
          const v = add(rel, add(mul(right, Math.cos(ang) * pt.rx), mul(fwd, Math.sin(ang) * pt.rz)));
          ring.push(verts.length);
          verts.push(v);
        }
        rings.push(ring);
      }

      for (let i = 0; i < nPts - 1; i++) {
        const r0 = rings[i], r1 = rings[i + 1];
        const c0 = sub(spine[i].p, origin), c1 = sub(spine[i + 1].p, origin);
        const cMid = mul(add(c0, c1), 0.5);
        const mat = spine[i].mat || ((i >= nPts - 2) ? matTip : matMain);

        if (r0.length === 1 && r1.length > 1) {
          for (let s = 0; s < r1.length; s++) {
            const a = r1[s], b = r1[(s + 1) % r1.length];
            const fMid = mul(add(add(verts[r0[0]], verts[a]), verts[b]), 1 / 3);
            faces.push({ verts: [r0[0], a, b], outward: sub(fMid, c1), mat });
          }
        } else if (r1.length === 1 && r0.length > 1) {
          for (let s = 0; s < r0.length; s++) {
            const a = r0[s], b = r0[(s + 1) % r0.length];
            const fMid = mul(add(add(verts[r1[0]], verts[a]), verts[b]), 1 / 3);
            faces.push({ verts: [a, b, r1[0]], outward: sub(fMid, c0), mat: matTip,
              uvs: [[0, 1], [1, 1], [0.5, 0]] });
          }
        } else {
          for (let s = 0; s < r0.length; s++) {
            const ns = (s + 1) % r0.length;
            const a = r0[s], b = r0[ns], c = r1[ns], d = r1[s];
            const fMid = mul(add(add(verts[a], verts[b]), add(verts[c], verts[d])), 0.25);
            faces.push({ verts: [a, b, c, d], outward: sub(fMid, cMid), mat });
          }
        }
      }

      if (!opts.openBase && rings[0].length > 1) {
        const r0 = rings[0];
        const outDir = norm(sub(spine[0].p, spine[1].p));
        if (r0.length === 4) {
          faces.push({ verts: [r0[0], r0[3], r0[2], r0[1]], outward: outDir, mat: opts.matBase || matMain });
        } else {
          const ci = verts.length;
          verts.push(sub(spine[0].p, origin));
          for (let s = 0; s < r0.length; s++) {
            faces.push({ verts: [ci, r0[(s + 1) % r0.length], r0[s]], outward: outDir, mat: opts.matBase || matMain });
          }
        }
      }
      if (!opts.openEnd && rings[nPts - 1].length > 1) {
        const rL = rings[nPts - 1];
        const outDir = norm(sub(spine[nPts - 1].p, spine[nPts - 2].p));
        if (rL.length === 4) {
          faces.push({ verts: [rL[0], rL[1], rL[2], rL[3]], outward: outDir, mat: opts.matEnd || matTip });
        } else {
          const ci = verts.length;
          verts.push(sub(spine[nPts - 1].p, origin));
          for (let s = 0; s < rL.length; s++) {
            faces.push({ verts: [ci, rL[s], rL[(s + 1) % rL.length]], outward: outDir, mat: opts.matEnd || matTip });
          }
        }
      }
      return buildMesh(name, bone, origin, verts, faces, opts);
    }

    function mcDiamond(name, bone, center, rx, ry, rz, rotYDeg = 0, matTop = 'moonglassDiamond', matBot = 'moonglass', opts = {}) {
      const verts = [
        [0,  ry, 0],
        [rx, 0,  0],
        [0,  0, -rz],
        [-rx,0,  0],
        [0,  0,  rz],
        [0, -ry, 0]
      ];
      const faces = [];
      const eq = [1, 2, 3, 4];
      for (let i = 0; i < 4; i++) {
        const a = eq[i], b = eq[(i + 1) % 4];
        const midT = mul(add(add(verts[0], verts[a]), verts[b]), 1 / 3);
        faces.push({ verts: [0, a, b], outward: midT, mat: matTop, uvs: [[0.5, 0.04], [0.06, 0.54], [0.94, 0.54]] });
        const midB = mul(add(add(verts[5], verts[a]), verts[b]), 1 / 3);
        faces.push({ verts: [a, 5, b], outward: midB, mat: matBot, uvs: [[0.06, 0.54], [0.5, 0.96], [0.94, 0.54]] });
      }
      return buildMesh(name, bone, center, verts, faces, { rotation: [0, rotYDeg, 0], shade: opts.shade });
    }

    function bar(name, bone, a, b, width, depth, matKey, opts = {}) {
      const dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
      const len = Math.hypot(dx, dy, dz);
      if (len < 1e-4) return null;
      const dir = new THREE.Vector3(dx, dy, dz).normalize();
      const q = new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, 1, 0), dir);
      const e = new THREE.Euler().setFromQuaternion(q, 'ZYX');
      const mid = [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2];
      return box(name, bone, mid, [width, len, depth], matKey, [
        e.x * 180 / Math.PI,
        e.y * 180 / Math.PI,
        e.z * 180 / Math.PI
      ], mid, opts);
    }

    function tangentSlab(name, bone, sphereCenter, radius, lonDeg, latDeg, w, h, thick, matKey, opts = {}) {
      const lon = lonDeg * Math.PI / 180;
      const lat = latDeg * Math.PI / 180;
      const nx = Math.cos(lon) * Math.sin(lat);
      const ny = Math.cos(lat);
      const nz = Math.sin(lon) * Math.sin(lat);
      const center = [
        sphereCenter[0] + nx * radius,
        sphereCenter[1] + ny * radius,
        sphereCenter[2] + nz * radius
      ];
      const yawRad = Math.atan2(nx, nz);
      const horiz = Math.hypot(nx, nz);
      const pitchRad = -Math.atan2(ny, horiz);
      const rot = [pitchRad * 180 / Math.PI, yawRad * 180 / Math.PI, opts.rollDeg || 0];
      return box(name, bone, center, [w, h, thick], matKey, rot, center, opts);
    }

    function addAnimation(name, length, loop, boneTracks) {
      const anim = new Animation({
        name, length, loop: loop ? 'loop' : 'once', snapping: 20
      }).add(false);
      for (const [boneName, channels] of Object.entries(boneTracks)) {
        const g = bones[boneName];
        if (!g) throw new Error('Animation ' + name + ' missing bone: ' + boneName);
        const animator = anim.getBoneAnimator(g);
        for (const [channel, keys] of Object.entries(channels)) {
          for (const k of keys) {
            const kf = animator.addKeyframe({
              channel, time: k.t, interpolation: k.interp || 'linear',
              data_points: [{ x: k.v[0], y: k.v[1], z: k.v[2] }]
            });
            if (k.easing) kf.easing = k.easing;
          }
        }
      }
      return anim;
    }

    function saveBbAndTexture(baseName) {
      ensureDir(MODELING);
      ensureDir(path.join(ASSETS, 'textures/entity'));
      Canvas.updateAll();
      const bbContent = Codecs.project.compile();
      fs.writeFileSync(path.join(MODELING, baseName + '.bbmodel'), bbContent, 'utf8');
      const pngBase64 = dataUrl.split(',')[1];
      fs.writeFileSync(path.join(ASSETS, 'textures/entity', baseName + '.png'), Buffer.from(pngBase64, 'base64'));
      return {
        bbmodel: baseName + '.bbmodel',
        cubes: cubeCount,
        meshes: meshCount,
        elements: cubeCount + meshCount,
        faces: faceCount,
        bones: Object.keys(bones).length,
        textureSize: [128, 128],
        texturePixels: 128 * 128
      };
    }

    return {
      bones, group, box, buildMesh, mcCrystalSpire, mcDiamond,
      bar, tangentSlab, addAnimation, saveBbAndTexture
    };
  }

  function frameCamera(pos, target, ortho = false) {
    unselectAll();
    const p = Preview.selected;
    if (!p) return;
    p.setProjectionMode(ortho);
    p.camera.position.set(pos[0], pos[1], pos[2]);
    p.controls.target.set(target[0], target[1], target[2]);
    p.camera.lookAt(p.controls.target);
    p.controls.update();
    p.render();
  }

  globalThis.CelestialMcBB = {
    openOrCreateFreeTab,
    createMcBuilder,
    frameCamera
  };
})();
