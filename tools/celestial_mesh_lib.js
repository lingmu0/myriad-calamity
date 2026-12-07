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

  function openOrCreateFreeTab(name, identifier, texSize = 512) {
    // Close any stale geckolib tab with the same identifier so we cleanly use `free` format (which supports Meshes + Cubes + Bone Rig + Animations!)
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

  // Vector math helpers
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
   * Build a clean 512x512 Minecraft-painterly lunar material atlas (NO heavy cartoon black borders!
   * Matches the refined painterly style of Cogwork Dancer v2 & Yang Jian!).
   * 4x4 grid of 128x128 seamless painterly material tiles.
   */
  const MAT_INDEX = {
    moonRock:         0,
    moonRockDark:     1,
    moonRockLight:    2,
    moonRockCracked:  3,
    shieldRune:       4,
    shieldFlute:      5,
    moonglass:        6,
    moonglassBright:  7,
    moonglassDark:    8,
    moonglassDiamond: 9,
    lunarCoreWhite:   10,
    lunarCoreCyan:    11,
    shaderCloud:      12,
    shaderCore:       13,
    lunarDark:        14,
    runeGlow:         15
  };

  function generateLunarAtlas(texName) {
    const SIZE = 512;
    const TILE = 128;
    const canvas = document.createElement('canvas');
    canvas.width = SIZE;
    canvas.height = SIZE;
    const ctx = canvas.getContext('2d');
    ctx.clearRect(0, 0, SIZE, SIZE);

    function clampByte(v) { return Math.max(0, Math.min(255, Math.round(v))); }
    function rgba(r, g, b, a = 1) {
      return `rgba(${clampByte(r)},${clampByte(g)},${clampByte(b)},${a.toFixed(3)})`;
    }

    function paintTile(idx, fn) {
      const col = idx % 4, row = Math.floor(idx / 4);
      const ox = col * TILE, oy = row * TILE;
      let seed = (19937 + idx * 7919) >>> 0;
      const rand = () => { seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0; return seed / 4294967296; };
      // Coarse 4px pixel-art noise grid for crisp Minecraft texel look!
      const gw = TILE / 4 + 1, gh = TILE / 4 + 1;
      const grid = Array.from({ length: gh }, () => Array.from({ length: gw }, () => rand() - 0.5));

      for (let py = 0; py < TILE; py += 2) {
        for (let px = 0; px < TILE; px += 2) {
          const u = (px + 1) / TILE;
          const v = (py + 1) / TILE;
          const gVal = grid[Math.floor(py / 4)][Math.floor(px / 4)];
          const fine = (rand() - 0.5);
          const c = fn(u, v, gVal, fine, px, py);
          ctx.fillStyle = rgba(c[0], c[1], c[2], c[3] !== undefined ? c[3] : 1);
          ctx.fillRect(ox + px, oy + py, 2, 2);
        }
      }
    }

    // 0: moonRock — refined cool slate-blue carved lunar stone with soft moonlight sheen & subtle mineral grain
    paintTile(MAT_INDEX.moonRock, (u, v, g, f) => {
      const sheen = Math.exp(-Math.pow((u * 1.1 - v * 0.85 - 0.15) * 4.5, 2)) * 28;
      const band = Math.sin(u * 12 + v * 6 + g * 2) * 5;
      const edge = (u < 0.04 || v < 0.04) ? 10 : ((u > 0.96 || v > 0.96) ? -10 : 0);
      return [76 + sheen + band + g * 12 + f * 5 + edge, 91 + sheen + band + g * 13 + f * 5 + edge, 110 + sheen * 1.15 + band + g * 16 + f * 5 + edge];
    });

    // 1: moonRockDark — deep shadowed moon basalt with cool blue-grey chisel planes
    paintTile(MAT_INDEX.moonRockDark, (u, v, g, f) => {
      const sheen = Math.exp(-Math.pow((u - v * 0.7 - 0.25) * 5.0, 2)) * 18;
      return [48 + sheen + g * 10 + f * 4, 59 + sheen + g * 11 + f * 4, 74 + sheen * 1.1 + g * 14 + f * 4];
    });

    // 2: moonRockLight — polished pale moonlight bevel stone
    paintTile(MAT_INDEX.moonRockLight, (u, v, g, f) => {
      const grad = (1 - v) * 16;
      return [116 + grad + g * 10 + f * 4, 136 + grad + g * 11 + f * 4, 158 + grad + g * 12 + f * 4];
    });

    // 3: moonRockCracked — refined carved lunar slate with sweeping pale silver-cyan moonlight sheen & delicate micro-chisel grain (NO thick black stripes!)
    paintTile(MAT_INDEX.moonRockCracked, (u, v, g, f) => {
      const streak1 = Math.exp(-Math.pow((u * 1.15 - v * 0.80 - 0.12) * 4.8, 2)) * 38;
      const streak2 = Math.exp(-Math.pow((u * 0.90 - v * 0.95 + 0.34) * 6.0, 2)) * 22;
      const chisel = Math.sin(u * 10 + v * 5 + g * 2.2) * 6;
      const microCrack = Math.abs((u * 0.72 + v * 0.68 - 0.82) + Math.sin(v * 9.0) * 0.04) < 0.009 ? -22 : 0;
      return [
        70 + streak1 + streak2 + chisel + microCrack + g * 12 + f * 4,
        86 + streak1 * 1.08 + streak2 * 1.05 + chisel + microCrack + g * 13 + f * 4,
        106 + streak1 * 1.18 + streak2 * 1.12 + chisel + microCrack + g * 15 + f * 4
      ];
    });

    // 4: shieldRune — Phase 1 Kite-Shield carved slate stone with symmetrical luminous pale turquoise-mint swirling runes!
    paintTile(MAT_INDEX.shieldRune, (u, v, g, f) => {
      const sx = Math.abs(u - 0.5) * 2.0; // left-right mirror symmetry!
      // Primary graceful branching lunar rune veins descending toward the tip
      const swirlA = Math.abs(sx - (0.28 + 0.24 * Math.sin(v * 6.4 + 0.35)));
      const swirlB = Math.abs(sx - (0.64 - 0.20 * Math.cos(v * 5.2 + 0.5)));
      const centerFork = Math.abs(sx - (0.14 * (1 - v) + 0.08 * Math.sin(v * 9.0)));
      const arch = Math.abs(Math.hypot(sx * 0.85, (v - 0.22) * 1.35) - 0.34);
      const isRune = (v > 0.08 && v < 0.92) && (swirlA < 0.068 || swirlB < 0.052 || (v > 0.38 && centerFork < 0.048) || arch < 0.046);
      if (isRune) {
        const coreGlow = (swirlA < 0.032 || swirlB < 0.025 || centerFork < 0.024) ? 26 : 0;
        return [154 + coreGlow + f * 4, 214 + coreGlow + f * 4, 214 + coreGlow + f * 4];
      }
      const sheen = Math.exp(-Math.pow((sx - 0.16) * 3.2, 2)) * 18;
      const groove = (swirlA < 0.105 || swirlB < 0.085) ? -14 : 0;
      return [68 + sheen + groove + g * 10 + f * 4, 85 + sheen + groove + g * 11 + f * 4, 105 + sheen + groove + g * 13 + f * 4];
    });

    // 5: shieldFlute — dark sculpted vertical fluted stone underside ribs
    paintTile(MAT_INDEX.shieldFlute, (u, v, g, f) => {
      const rib = Math.sin(u * Math.PI * 14) * 14;
      return [42 + rib + g * 6 + f * 3, 52 + rib + g * 7 + f * 3, 66 + rib + g * 8 + f * 3];
    });

    // 6: moonglass — luminous faceted pale celadon/jade-mint crystal (NO heavy dark border!)
    paintTile(MAT_INDEX.moonglass, (u, v, g, f) => {
      const grad = (1 - v) * 28;
      const facet = Math.sin((u * 2.8 - v * 1.3) * Math.PI) * 14;
      const spec = Math.exp(-Math.pow((u * 1.3 - v * 0.65 - 0.16) * 6.0, 2)) * 42;
      const softRim = (u < 0.04 || u > 0.96) ? -12 : 0;
      return [158 + grad + facet + spec + softRim + g * 7 + f * 3,
              210 + grad * 1.04 + facet * 1.08 + spec + softRim * 0.8 + g * 8 + f * 3,
              186 + grad * 0.96 + facet + spec * 0.9 + softRim * 0.8 + g * 7 + f * 3];
    });

    // 7: moonglassBright — radiant sunlit pale mint-jade crystal tip & highlight planes
    paintTile(MAT_INDEX.moonglassBright, (u, v, g, f) => {
      const grad = (1 - v) * 24;
      const spec = Math.exp(-Math.pow((u - 0.35) * 4.5, 2)) * 26;
      return [198 + grad + spec + g * 5 + f * 3, 238 + grad + spec + g * 6 + f * 3, 220 + grad + spec + g * 5 + f * 3];
    });

    // 8: moonglassDark — sea-jade shadowed crystal underside (luminous, never muddy!)
    paintTile(MAT_INDEX.moonglassDark, (u, v, g, f) => {
      const facet = Math.cos((u * 2.2 + v * 1.6) * Math.PI) * 12;
      return [116 + facet + g * 7 + f * 3, 170 + facet + g * 8 + f * 3, 150 + facet + g * 7 + f * 3];
    });

    // 9: moonglassDiamond — luminous faceted jade-mint gem texture for the 5 Enlightened Crown diamonds
    paintTile(MAT_INDEX.moonglassDiamond, (u, v, g, f) => {
      const dx = Math.abs(u - 0.5) * 2, dy = Math.abs(v - 0.5) * 2;
      const inner = (dx + dy) < 0.52 ? 36 : 0;
      const ridge = Math.abs(dx - dy) < 0.055 ? -16 : 0;
      const top = (1 - v) * 26;
      const edge = (u < 0.04 || u > 0.96 || v < 0.04 || v > 0.96) ? -14 : 0;
      return [170 + top + inner + ridge + edge + f * 3, 222 + top + inner + ridge + edge + f * 3, 198 + top + inner + ridge + edge + f * 3];
    });

    // 10: lunarCoreWhite — incandescent pure pale ice-white energy core
    paintTile(MAT_INDEX.lunarCoreWhite, (u, v) => {
      const d = Math.hypot((u - 0.5) * 2, (v - 0.5) * 2);
      const boost = Math.max(0, 1 - d) * 16;
      return [238 + boost, 253 + boost * 0.12, 255];
    });

    // 11: lunarCoreCyan — soft glowing cyan mist rim
    paintTile(MAT_INDEX.lunarCoreCyan, () => [186, 248, 255, 0.42]);

    // 12: shaderCloud — dreamy translucent cyan-white cloud preview (replaced by GPU shader in-game!)
    paintTile(MAT_INDEX.shaderCloud, (u, v) => {
      const d = Math.min(1, Math.hypot((u - 0.5) * 2, (v - 0.5) * 2));
      return [184 + (1 - d) * 46, 246 + (1 - d) * 9, 255, 0.46];
    });

    // 13: shaderCore — pure bright inner flame heart preview
    paintTile(MAT_INDEX.shaderCore, () => [246, 254, 255, 0.92]);

    // 14: lunarDark — deep stone shadow recess
    paintTile(MAT_INDEX.lunarDark, (u, v, g, f) => [24 + g * 5 + f * 3, 31 + g * 6 + f * 3, 40 + g * 7 + f * 3]);

    // 15: runeGlow — bright cyan lunar inlay
    paintTile(MAT_INDEX.runeGlow, (u, v, g, f) => [162 + f * 4, 224 + f * 4, 224 + f * 4]);

    const dataUrl = canvas.toDataURL('image/png');
    const texture = new Texture({ name: texName + '.png', mode: 'bitmap' }).fromDataURL(dataUrl).add(false);
    texture.uv_width = SIZE;
    texture.uv_height = SIZE;
    return { texture, dataUrl };
  }

  function tileUV(matKey) {
    const idx = MAT_INDEX[matKey];
    if (idx === undefined) throw new Error('Unknown material: ' + matKey);
    const col = idx % 4, row = Math.floor(idx / 4);
    const pad = 4;
    return [col * 128 + pad, row * 128 + pad, (col + 1) * 128 - pad, (row + 1) * 128 - pad];
  }

  function createMeshBuilder(texName) {
    const { texture, dataUrl } = generateLunarAtlas(texName);
    const bones = {};
    let meshCount = 0;
    let cubeCount = 0;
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
      const from = [center[0] - size[0] / 2, center[1] - size[1] / 2, center[2] - size[2] / 2];
      const to = [center[0] + size[0] / 2, center[1] + size[1] / 2, center[2] + size[2] / 2];
      const c = new Cube({
        name, from, to,
        origin: origin ? [...origin] : [...center],
        rotation,
        shade: opts.shade !== undefined ? opts.shade : true,
        box_uv: false
      }).addTo(bones[bone]).init();
      for (const f of ['north', 'south', 'east', 'west', 'up', 'down']) {
        const mk = (opts.faceMats && opts.faceMats[f]) || matKey;
        c.faces[f].uv = tileUV(mk);
        c.faces[f].texture = texture.uuid;
      }
      cubeCount++;
      faceCount += 6;
      return c;
    }

    /** Create a Mesh element with automatically outward-oriented quad/tri faces and clean UVs! */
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
        // Auto-flip winding if normal points opposite to expected outward direction!
        if (spec.outward && dot(n, spec.outward) < 0) {
          idxs.reverse();
        }
        const [u0, v0, u1, v1] = tileUV(spec.mat);
        const uvMap = {};
        if (spec.uvs) {
          const orderedUvs = spec.outward && dot(n, spec.outward) < 0 ? [...spec.uvs].reverse() : spec.uvs;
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

    /** True low-poly faceted 3D sphere mesh (圆 — clean MC low-poly aesthetic!). */
    function sphereMesh(name, bone, center, rx, ry, rz, segsLon, segsLat, matKey, opts = {}) {
      const verts = [];
      const faces = [];
      // North pole = 0, rings 1..segsLat-1, South pole = last
      verts.push([0, ry, 0]);
      for (let lat = 1; lat < segsLat; lat++) {
        const phi = (lat / segsLat) * Math.PI;
        const y = Math.cos(phi) * ry;
        const sinP = Math.sin(phi);
        for (let lon = 0; lon < segsLon; lon++) {
          const theta = (lon / segsLon) * Math.PI * 2;
          let rMod = 1.0;
          if (opts.jagAmp) {
            rMod += Math.sin(theta * 3 + lat * 1.7) * opts.jagAmp;
          }
          verts.push([Math.cos(theta) * sinP * rx * rMod, y, Math.sin(theta) * sinP * rz * rMod]);
        }
      }
      const southIdx = verts.length;
      verts.push([0, -ry, 0]);

      const ringStart = r => 1 + (r - 1) * segsLon;
      // Top cap tris
      for (let lon = 0; lon < segsLon; lon++) {
        const a = ringStart(1) + lon;
        const b = ringStart(1) + ((lon + 1) % segsLon);
        const mid = mul(add(add(verts[0], verts[a]), verts[b]), 1 / 3);
        faces.push({ verts: [0, b, a], outward: mid, mat: matKey });
      }
      // Mid bands quads
      for (let lat = 1; lat < segsLat - 1; lat++) {
        for (let lon = 0; lon < segsLon; lon++) {
          const nLon = (lon + 1) % segsLon;
          const a = ringStart(lat) + lon;
          const b = ringStart(lat) + nLon;
          const c = ringStart(lat + 1) + nLon;
          const d = ringStart(lat + 1) + lon;
          const mid = mul(add(add(verts[a], verts[b]), add(verts[c], verts[d])), 0.25);
          const u0 = lon / segsLon, u1 = (lon + 1) / segsLon;
          const v0 = lat / segsLat, v1 = (lat + 1) / segsLat;
          faces.push({ verts: [a, b, c, d], outward: mid, mat: matKey, uvs: [[u0, v0], [u1, v0], [u1, v1], [u0, v1]] });
        }
      }
      // Bottom cap tris
      const lastR = ringStart(segsLat - 1);
      for (let lon = 0; lon < segsLon; lon++) {
        const a = lastR + lon;
        const b = lastR + ((lon + 1) % segsLon);
        const mid = mul(add(add(verts[southIdx], verts[a]), verts[b]), 1 / 3);
        faces.push({ verts: [southIdx, a, b], outward: mid, mat: matKey });
      }
      return buildMesh(name, bone, center, verts, faces, opts);
    }

    /** True curved spherical-shell thick stone shard (for Phase 1 cracked plates & Phase 2 hollow broken shell!). */
    function shellPatchMesh(name, bone, center, rInner, rOuter, lonStartDeg, lonEndDeg, latStartDeg, latEndDeg, nLon, nLat, matOuter, matInner = 'moonRockDark') {
      const verts = [];
      const faces = [];
      const stride = nLon + 1;
      const ringCount = (nLat + 1) * stride;
      // Outer surface verts [0..ringCount-1], inner surface verts [ringCount..2*ringCount-1]
      for (const rad of [rOuter, rInner]) {
        for (let j = 0; j <= nLat; j++) {
          const lat = (latStartDeg + (latEndDeg - latStartDeg) * (j / nLat)) * Math.PI / 180;
          const y = Math.cos(lat) * rad;
          const sinL = Math.sin(lat);
          for (let i = 0; i <= nLon; i++) {
            const lon = (lonStartDeg + (lonEndDeg - lonStartDeg) * (i / nLon)) * Math.PI / 180;
            // Subtle jagged rock irregularity along borders
            let jitter = 0;
            if (i === 0 || i === nLon || j === 0 || j === nLat) {
              jitter = Math.sin(i * 2.7 + j * 3.1) * 0.55;
            }
            verts.push([Math.cos(lon) * sinL * (rad + jitter), y + jitter * 0.4, Math.sin(lon) * sinL * (rad + jitter)]);
          }
        }
      }
      const idxO = (i, j) => j * stride + i;
      const idxI = (i, j) => ringCount + j * stride + i;
      // Outer & inner faces
      for (let j = 0; j < nLat; j++) {
        for (let i = 0; i < nLon; i++) {
          const oa = idxO(i, j), ob = idxO(i + 1, j), oc = idxO(i + 1, j + 1), od = idxO(i, j + 1);
          const midO = mul(add(add(verts[oa], verts[ob]), add(verts[oc], verts[od])), 0.25);
          faces.push({ verts: [oa, ob, oc, od], outward: midO, mat: matOuter,
            uvs: [[i / nLon, j / nLat], [(i + 1) / nLon, j / nLat], [(i + 1) / nLon, (j + 1) / nLat], [i / nLon, (j + 1) / nLat]] });

          const ia = idxI(i, j), ib = idxI(i + 1, j), ic = idxI(i + 1, j + 1), id = idxI(i, j + 1);
          faces.push({ verts: [ia, id, ic, ib], outward: mul(midO, -1), mat: matInner });
        }
      }
      // Thick beveled fracture edge walls around all 4 boundaries
      const addWall = (o1, o2, i2, i1, outHint) => {
        faces.push({ verts: [o1, o2, i2, i1], outward: outHint, mat: matInner });
      };
      for (let i = 0; i < nLon; i++) {
        const outTop = sub(verts[idxO(i, 0)], verts[idxO(i, 1)]);
        addWall(idxO(i, 0), idxO(i + 1, 0), idxI(i + 1, 0), idxI(i, 0), outTop);
        const outBot = sub(verts[idxO(i, nLat)], verts[idxO(i, nLat - 1)]);
        addWall(idxO(i + 1, nLat), idxO(i, nLat), idxI(i, nLat), idxI(i + 1, nLat), outBot);
      }
      for (let j = 0; j < nLat; j++) {
        const outL = sub(verts[idxO(0, j)], verts[idxO(1, j)]);
        addWall(idxO(0, j + 1), idxO(0, j), idxI(0, j), idxI(0, j + 1), outL);
        const outR = sub(verts[idxO(nLon, j)], verts[idxO(nLon - 1, j)]);
        addWall(idxO(nLon, j), idxO(nLon, j + 1), idxI(nLon, j + 1), idxI(nLon, j), outR);
      }
      return buildMesh(name, bone, center, verts, faces);
    }

    /**
     * Continuous curved tapered polygonal tube / crystal horn / stalactite spire (`尖` + smooth curve, ZERO box seams!).
     * Each point in `spine` has `{ p: [x,y,z], rx, rz }`; first/last point can have rx=0, rz=0 to converge to a RAZOR POINT!
     * Uses parallel-transport framing so even 360-degree closed rings and sweeping crescent horns never twist or flip!
     */
    function loftSpireMesh(name, bone, origin, spine, sides, matMain, matTip = null, opts = {}) {
      const tipMat = matTip || matMain;
      const verts = [];
      const faces = [];
      const rings = [];
      const twistPerStep = (opts.twistDeg || 0) * Math.PI / 180;
      const nPts = spine.length;

      let prevRight = null;
      for (let i = 0; i < nPts; i++) {
        const pt = spine[i];
        const rel = sub(pt.p, origin);
        if (pt.rx <= 0.05 && pt.rz <= 0.05) {
          const tipIdx = verts.length;
          verts.push(rel);
          rings.push([tipIdx]);
          continue;
        }
        let tang;
        if (opts.closedLoop) {
          const prevP = spine[(i - 1 + nPts) % nPts].p;
          const nextP = spine[(i + 1) % nPts].p;
          tang = norm(sub(nextP, prevP));
        } else if (i === 0) {
          tang = norm(sub(spine[1].p, pt.p));
        } else if (i === nPts - 1) {
          tang = norm(sub(pt.p, spine[i - 1].p));
        } else {
          tang = norm(sub(spine[i + 1].p, spine[i - 1].p));
        }

        let right;
        if (prevRight) {
          // Parallel transport: project previous right vector perpendicular to new tangent!
          const proj = sub(prevRight, mul(tang, dot(prevRight, tang)));
          if (Math.hypot(proj[0], proj[1], proj[2]) > 1e-4) {
            right = norm(proj);
          }
        }
        if (!right) {
          const refAxis = opts.refAxis || (Math.abs(tang[2]) < 0.9 ? [0, 0, 1] : [1, 0, 0]);
          right = norm(cross(tang, refAxis));
        }
        const fwd = norm(cross(right, tang));
        prevRight = right;

        const ring = [];
        for (let s = 0; s < sides; s++) {
          const ang = (s / sides) * Math.PI * 2 + (opts.angleOffsetRad || 0) + i * twistPerStep;
          const cx = Math.cos(ang) * pt.rx;
          const cz = Math.sin(ang) * pt.rz;
          const v = add(rel, add(mul(right, cx), mul(fwd, cz)));
          ring.push(verts.length);
          verts.push(v);
        }
        rings.push(ring);
      }

      // Connect consecutive rings (including wrap-around if closedLoop)
      const segCount = opts.closedLoop ? nPts : nPts - 1;
      for (let i = 0; i < segCount; i++) {
        const nextI = (i + 1) % nPts;
        const r0 = rings[i], r1 = rings[nextI];
        const mat = spine[i].mat || ((!opts.closedLoop && i >= nPts - 2) ? tipMat : matMain);
        const v0 = i / segCount, v1 = (i + 1) / segCount;
        const c0 = sub(spine[i].p, origin), c1 = sub(spine[nextI].p, origin);
        const cMid = mul(add(c0, c1), 0.5);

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
            faces.push({ verts: [a, b, r1[0]], outward: sub(fMid, c0), mat: tipMat,
              uvs: [[s / r0.length, 0.7], [(s + 1) / r0.length, 0.7], [0.5, 0.0]] });
          }
        } else if (r0.length > 1 && r1.length > 1) {
          for (let s = 0; s < r0.length; s++) {
            const ns = (s + 1) % r0.length;
            const a = r0[s], b = r0[ns], c = r1[ns], d = r1[s];
            const fMid = mul(add(add(verts[a], verts[b]), add(verts[c], verts[d])), 0.25);
            faces.push({ verts: [a, b, c, d], outward: sub(fMid, cMid), mat,
              uvs: [[s / r0.length, 1 - v0], [(s + 1) / r0.length, 1 - v0], [(s + 1) / r0.length, 1 - v1], [s / r0.length, 1 - v1]] });
          }
        }
      }

      // Close open base cap if not pointed and not closedLoop
      if (!opts.closedLoop && !opts.openBase && rings[0].length > 1) {
        const r0 = rings[0];
        const baseCenterIdx = verts.length;
        const c0 = sub(spine[0].p, origin);
        const outDir = norm(sub(spine[0].p, spine[1].p));
        verts.push(c0);
        for (let s = 0; s < r0.length; s++) {
          faces.push({ verts: [baseCenterIdx, r0[(s + 1) % r0.length], r0[s]], outward: outDir, mat: opts.matBase || matMain });
        }
      }
      // Close open end cap if not pointed and not closedLoop
      if (!opts.closedLoop && !opts.openEnd && rings[nPts - 1].length > 1) {
        const rLast = rings[nPts - 1];
        const endCenterIdx = verts.length;
        const cLast = sub(spine[nPts - 1].p, origin);
        const outDir = norm(sub(spine[nPts - 1].p, spine[nPts - 2].p));
        verts.push(cLast);
        for (let s = 0; s < rLast.length; s++) {
          faces.push({ verts: [endCenterIdx, rLast[s], rLast[(s + 1) % rLast.length]], outward: outDir, mat: opts.matEnd || tipMat });
        }
      }
      return buildMesh(name, bone, origin, verts, faces, opts);
    }

    /** True razor-sharp 3D Octahedral Bipyramid Diamond Crystal (`尖`, exact DST Enlightened Crown crystal!). */
    function diamondMesh(name, bone, center, rx, ry, rz, rotYDeg, matTop = 'moonglassDiamond', matBot = 'moonglassDark') {
      const verts = [
        [0,  ry, 0],   // 0: razor top apex
        [rx, 0,  0],   // 1: right
        [0,  0, -rz],  // 2: front
        [-rx,0,  0],   // 3: left
        [0,  0,  rz],  // 4: back
        [0, -ry, 0]    // 5: razor bottom apex
      ];
      const faces = [];
      const eq = [1, 2, 3, 4];
      for (let i = 0; i < 4; i++) {
        const a = eq[i], b = eq[(i + 1) % 4];
        const midT = mul(add(add(verts[0], verts[a]), verts[b]), 1 / 3);
        faces.push({ verts: [0, a, b], outward: midT, mat: matTop, uvs: [[0.5, 0.05], [0.08, 0.55], [0.92, 0.55]] });
        const midB = mul(add(add(verts[5], verts[a]), verts[b]), 1 / 3);
        faces.push({ verts: [a, 5, b], outward: midB, mat: matBot, uvs: [[0.08, 0.55], [0.5, 0.95], [0.92, 0.55]] });
      }
      return buildMesh(name, bone, center, verts, faces, { rotation: [0, rotYDeg, 0] });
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
      return { bbmodel: baseName + '.bbmodel', meshes: meshCount, cubes: cubeCount, faces: faceCount, bones: Object.keys(bones).length };
    }

    return { bones, group, box, buildMesh, sphereMesh, shellPatchMesh, loftSpireMesh, diamondMesh, addAnimation, saveBbAndTexture };
  }

  function frameCamera(pos, target) {
    unselectAll();
    const p = Preview.selected;
    if (!p) return;
    p.setProjectionMode(false);
    p.camera.position.set(pos[0], pos[1], pos[2]);
    p.controls.target.set(target[0], target[1], target[2]);
    p.camera.lookAt(p.controls.target);
    p.controls.update();
    p.render();
  }

  globalThis.CelestialMeshBB = {
    openOrCreateFreeTab,
    createMeshBuilder,
    frameCamera
  };
})();
