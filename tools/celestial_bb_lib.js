(() => {
  const fs = require('fs');
  const path = require('path');

  const ROOT = 'E:/大学/javacode/mc/myriad_calamity';
  const MODELING = path.join(ROOT, 'modeling');
  const ASSETS = path.join(ROOT, 'src/main/resources/assets/myriad_calamity');

  function ensureDir(dir) {
    fs.mkdirSync(dir, { recursive: true });
  }

  function clearProject() {
    [...Animation.all].forEach(a => a.remove());
    [...Texture.all].forEach(t => t.remove());
    [...Outliner.elements].forEach(e => e.remove());
    [...Group.all].forEach(g => g.remove());
  }

  function openOrCreateTab(name, identifier, texSize) {
    let existing = ModelProject.all.find(p => p.model_identifier === identifier);
    if (existing) {
      existing.select();
      clearProject();
    } else {
      newProject(Formats.geckolib_model);
    }
    Project.name = name;
    Project.model_identifier = identifier;
    Project.geckolib_modid = 'myriad_calamity';
    Project.geckolib_model_type = 'ENTITY';
    Project.box_uv = false;
    Project.texture_width = texSize;
    Project.texture_height = texSize;
  }

  function createBuilder(palette, texSize = 1024, density = 1.65) {
    const bones = {};
    const parts = [];

    function group(name, origin, parent = null, rotation = [0, 0, 0]) {
      if (bones[name]) throw new Error('Duplicate bone: ' + name);
      const target = parent ? (typeof parent === 'string' ? bones[parent] : parent) : 'root';
      if (parent && !target) throw new Error('Unknown parent bone: ' + parent);
      const g = new Group({ name, origin, rotation }).addTo(target).init();
      bones[name] = g;
      return g;
    }

    function box(name, bone, center, size, material, rotation = [0, 0, 0], origin = null, opts = {}) {
      if (!bones[bone]) throw new Error('Unknown bone for cube ' + name + ': ' + bone);
      if (size.some(v => !Number.isFinite(v) || v <= 0)) {
        throw new Error('Invalid size for ' + name + ': ' + JSON.stringify(size));
      }
      const from = [center[0] - size[0] / 2, center[1] - size[1] / 2, center[2] - size[2] / 2];
      const to = [center[0] + size[0] / 2, center[1] + size[1] / 2, center[2] + size[2] / 2];
      parts.push({
        name, bone, from, to, material, rotation,
        origin: origin ? [...origin] : [...center],
        inflate: opts.inflate || 0,
        shade: opts.shade !== undefined ? opts.shade : true,
        faceMats: opts.faceMats || null
      });
    }

    /** Multi-tier MC voxel sphere with clean uniform shading (no zebra striping). */
    function voxelSphere(prefix, bone, center, rx, ry, rz, material, opts = {}) {
      const tiers = opts.tiers || 7;
      for (let i = 0; i < tiers; i++) {
        const t = ((i + 0.5) / tiers) * 2 - 1;
        const rScale = Math.sqrt(Math.max(0.10, 1 - t * t));
        const h = (ry * 2) / tiers + 0.45;
        const y = center[1] + t * ry;
        const w = rx * 2 * rScale;
        const d = rz * 2 * rScale;
        const mat = (opts.altMat && i % 2 === 1) ? opts.altMat : material;
        box(`${prefix}_t${i}_a`, bone, [center[0], y, center[2]], [w, h, d * 0.88], mat, [0, 0, 0], null, { shade: opts.shade });
        if (rScale > 0.42) {
          box(`${prefix}_t${i}_b`, bone, [center[0], y, center[2]], [w * 0.88, h * 0.96, d], mat, [0, 0, 0], null, { shade: opts.shade });
        }
      }
    }

    /** Crisp 3D rotated-45-deg diamond crystal (zero pancake seams — exact DST Enlightened Crown silhouette!). */
    function diamondCrystal(prefix, bone, center, size, thickness, rotYDeg, opts = {}) {
      const matMain = opts.matMain || 'moonglassDiamond';
      const matBright = opts.matBright || 'moonglassBright';
      const matDark = opts.matDark || 'moonglassDark';
      const tall = opts.tall || 1.45;
      // Rotate a parent group by rotYDeg, then place crisp 45-deg tilted diamond core + elongated upper/lower tips
      const gName = `${prefix}_g`;
      group(gName, center, bone, [0, rotYDeg, 0]);
      // Main sharp diamond body (rotated 45 deg on Z inside the Y-rotated bone!)
      box(`${prefix}_core`, gName, center, [size, size, thickness], matMain, [0, 0, 45], center);
      // Elongated slender vertical diamond facet overlapping seamlessly to create tall kite-diamond proportion
      box(`${prefix}_tall`, gName, center, [size * 0.62, size * tall, thickness * 1.18], matBright, [0, 0, 0], center);
      box(`${prefix}_inner`, gName, center, [size * 0.58, size * 0.58, thickness * 1.32], matBright, [0, 0, 45], center);
      // Subtle upper/lower faceted tips
      box(`${prefix}_tip_u`, gName, [center[0], center[1] + size * tall * 0.46, center[2]], [size * 0.36, size * 0.36, thickness * 0.82], matBright, [0, 0, 45], [center[0], center[1] + size * tall * 0.46, center[2]]);
      box(`${prefix}_tip_d`, gName, [center[0], center[1] - size * tall * 0.46, center[2]], [size * 0.36, size * 0.36, thickness * 0.82], matDark, [0, 0, 45], [center[0], center[1] - size * tall * 0.46, center[2]]);
    }

    /** Sculpt a smooth overlapping curved tapered voxel horn/blade along a 3D polyline. */
    function curvedSpire(prefix, bone, points, radii, mats, overlap = 2.0) {
      for (let i = 0; i < points.length - 1; i++) {
        const a = points[i], b = points[i + 1];
        const dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        const len = Math.hypot(dx, dy, dz);
        if (len < 0.05) continue;
        const dir = new THREE.Vector3(dx, dy, dz).normalize();
        const q = new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, 1, 0), dir);
        const e = new THREE.Euler().setFromQuaternion(q, 'ZYX');
        const mid = [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2];
        const r0 = radii[i], r1 = radii[i + 1];
        const w = (r0[0] + r1[0]) * 0.5;
        const d = (r0[1] + r1[1]) * 0.5;
        const mat = mats[Math.min(i, mats.length - 1)];
        const segLen = (i === points.length - 2) ? (len + overlap * 0.45) : (len + overlap);
        box(`${prefix}_s${i}`, bone, mid, [w, segLen, d], mat,
          [e.x * 180 / Math.PI, e.y * 180 / Math.PI, e.z * 180 / Math.PI], mid);
      }
    }

    function clampByte(v) { return Math.max(0, Math.min(255, Math.round(v))); }
    function rgb(c, a = 1.0) {
      if (a < 0.999) return `rgba(${clampByte(c[0])},${clampByte(c[1])},${clampByte(c[2])},${a.toFixed(3)})`;
      return `rgb(${clampByte(c[0])},${clampByte(c[1])},${clampByte(c[2])})`;
    }

    function buildAndTexture(texName) {
      const cache = new Map();
      const tiles = [];
      const pad = 2;
      let px = pad, py = pad, rowH = 0, tileCounter = 0;

      function allocate(wUnits, hUnits, key, face) {
        const w = Math.max(4, Math.min(36, Math.ceil(wUnits * density)));
        const h = Math.max(4, Math.min(36, Math.ceil(hUnits * density)));
        const variant = (key === 'shieldRune' || key === 'moonglassDiamond') ? 0 : (tileCounter++ % 3);
        const id = `${w}_${h}_${key}_${face}_${variant}`;
        if (cache.has(id)) return cache.get(id);
        if (px + w + pad > texSize) {
          px = pad; py += rowH + pad; rowH = 0;
        }
        if (py + h + pad > texSize) {
          throw new Error(`Atlas overflow for ${texName} at y=${py}, tiles=${tiles.length}`);
        }
        const uv = [px, py, px + w, py + h];
        tiles.push({ u: px, v: py, w, h, key, face, seed: (31337 + tiles.length * 7919) >>> 0 });
        px += w + pad;
        rowH = Math.max(rowH, h);
        cache.set(id, uv);
        return uv;
      }

      const facesList = ['north', 'south', 'east', 'west', 'up', 'down'];
      for (const p of parts) {
        const d = [p.to[0] - p.from[0], p.to[1] - p.from[1], p.to[2] - p.from[2]];
        p.uv = {};
        for (const face of facesList) {
          const matKey = (p.faceMats && p.faceMats[face]) || p.material;
          const dim = (face === 'north' || face === 'south') ? [d[0], d[1]]
            : (face === 'east' || face === 'west') ? [d[2], d[1]] : [d[0], d[2]];
          p.uv[face] = allocate(dim[0], dim[1], matKey, face);
        }
      }

      const canvas = document.createElement('canvas');
      canvas.width = texSize;
      canvas.height = texSize;
      const ctx = canvas.getContext('2d');
      ctx.clearRect(0, 0, texSize, texSize);

      const dirShade = { north: 1.07, south: 0.87, east: 0.96, west: 0.90, up: 1.13, down: 0.72 };

      for (const t of tiles) {
        const m = palette[t.key];
        if (!m) throw new Error('Unknown material: ' + t.key);
        let s = t.seed >>> 0;
        const rand = () => {
          s = (Math.imul(s, 1664525) + 1013904223) >>> 0;
          return s / 4294967296;
        };
        const pw = Math.ceil(t.w / 3) + 1;
        const ph = Math.ceil(t.h / 3) + 1;
        const patches = Array.from({ length: ph }, () => Array.from({ length: pw }, () => rand() - 0.5));
        const isGlow = (m.kind === 'lunarCore' || m.kind === 'lunarMist' || m.kind === 'shaderCloud');
        const shade = isGlow ? 1.0 : dirShade[t.face];
        const alpha = m.alpha !== undefined ? m.alpha : 1.0;

        for (let yy = 0; yy < t.h; yy++) {
          for (let xx = 0; xx < t.w; xx++) {
            const n = (rand() - 0.5) * (m.noise || 3.5) * 1.6;
            const patch = patches[Math.floor(yy / 3)][Math.floor(xx / 3)];
            const edgeDist = Math.min(xx, yy, t.w - 1 - xx, t.h - 1 - yy);
            const nx = (xx + 0.5) / t.w;
            const ny = (yy + 0.5) / t.h;
            let r = m.color[0], g = m.color[1], b = m.color[2];
            let pxAlpha = alpha;

            if (m.kind === 'moonRock') {
              // Authentic DST slate moon rock with pale curved sheen streaks + deep ink creases
              const diagSheen = Math.abs((nx * 1.15 - ny * 0.85) - 0.22) < 0.095 ? 36 : 0;
              const crack = Math.abs(Math.sin(xx * 0.42 + yy * 0.27 + patch * 3.4)) < 0.065 && t.w >= 7 ? -34 : 0;
              let bevel = 0;
              if (t.w >= 5 && t.h >= 5) {
                if (edgeDist === 0) { r = 24; g = 31; b = 40; }
                else {
                  if (edgeDist === 1) bevel = (xx === 1 || yy === 1) ? 22 : -14;
                  r += n + patch * 14 + diagSheen + crack + bevel;
                  g += n + patch * 15 + diagSheen * 1.05 + crack + bevel;
                  b += n + patch * 18 + diagSheen * 1.15 + crack + bevel;
                }
              } else {
                r += n + patch * 12 + diagSheen; g += n + patch * 13 + diagSheen; b += n + patch * 15 + diagSheen;
              }
            } else if (m.kind === 'moonRockCracked') {
              // Clean hand-painted curved moonlight streaks + subtle dark carved stone fracture line (no noisy dots!)
              const diagStreak = Math.abs((nx * 1.15 - ny * 0.85) - 0.18);
              const crackLine = Math.abs((nx * 0.75 + ny * 0.95) - 0.82 + Math.sin(ny * 4.5) * 0.07);
              if (edgeDist === 0 && t.w >= 5 && t.h >= 5) {
                r = 22; g = 29; b = 38;
              } else if (crackLine < 0.045 && t.w >= 8 && t.h >= 8) {
                r = 20; g = 26; b = 34; // clean dark fracture line
              } else if (diagStreak < 0.085) {
                r = 142 + n * 0.5; g = 176 + n * 0.5; b = 194 + n * 0.5; // curved pale moonlight sheen
              } else {
                const bevel = (edgeDist === 1 && (xx === 1 || yy === 1)) ? 20 : -6;
                r += n + patch * 10 + bevel; g += n + patch * 11 + bevel; b += n + patch * 14 + bevel;
              }
            } else if (m.kind === 'shieldRune') {
              // Symmetrical DST carved turquoise-mint swirling lunar runes on slate stone!
              const sx = Math.abs(nx - 0.5) * 2.0; // mirror left/right symmetry!
              const waveA = Math.sin(sx * 7.5 - ny * 6.5) + Math.cos(ny * 8.0 + sx * 3.0);
              const waveB = Math.abs(sx - (0.35 + 0.28 * Math.sin(ny * 5.2)));
              const isRune = t.w >= 7 && t.h >= 7 && edgeDist >= 2 && (Math.abs(waveA) < 0.30 || waveB < 0.11);
              if (edgeDist === 0 && t.w >= 5 && t.h >= 5) {
                r = 22; g = 29; b = 37;
              } else if (isRune) {
                r = 152 + n * 0.5; g = 212 + n * 0.5; b = 206 + n * 0.5;
              } else {
                const bevel = (edgeDist === 1 && (xx === 1 || yy === 1)) ? 22 : -8;
                r += n + patch * 12 + bevel; g += n + patch * 13 + bevel; b += n + patch * 16 + bevel;
              }
            } else if (m.kind === 'shieldFlute') {
              // Deep vertical carved stone ribs (exact match to dark underside of Phase 1 legs!)
              const rib = (xx % 3 === 0) ? -22 : (xx % 3 === 1 ? 12 : -4);
              r += rib + n + patch * 8; g += rib + n + patch * 9; b += rib + n + patch * 11;
              if (edgeDist === 0) { r = 18; g = 23; b = 30; }
            } else if (m.kind === 'moonglass') {
              // Crisp faceted celadon/jade-mint crystal (#A6D1B8 mid, #D8F3E2 sheen, #1E4239 dark teal ink edge)
              const facet = ((nx * 0.9 + ny * 0.65) < 0.72) ? 22 : -18;
              const ridge = Math.abs(nx - 0.5) < 0.09 && t.w >= 7 ? 24 : 0;
              const glint = Math.abs((nx * 1.4 - ny * 0.9) - 0.18) < 0.08 ? 36 : 0;
              if (edgeDist === 0 && t.w >= 4 && t.h >= 4) {
                r = 30; g = 68; b = 58;
              } else {
                const bevel = (edgeDist === 1 && (xx === 1 || yy === 1)) ? 24 : 0;
                r += n * 0.6 + patch * 10 + facet + ridge + glint + bevel;
                g += n * 0.6 + patch * 13 + facet * 1.08 + ridge + glint + bevel;
                b += n * 0.6 + patch * 11 + facet + ridge * 0.9 + glint * 0.9 + bevel;
              }
            } else if (m.kind === 'moonglassDiamond') {
              // Hand-crafted diamond crystal facet texture for the 5 Enlightened Crown crystals!
              const dx = Math.abs(nx - 0.5) * 2.0;
              const dy = Math.abs(ny - 0.5) * 2.0;
              const manhattan = dx + dy;
              if (edgeDist === 0) {
                r = 28; g = 68; b = 58;
              } else if (manhattan < 0.42) {
                r = 228; g = 248; b = 236; // bright crisp inner diamond star
              } else if (Math.abs(dx - dy) < 0.12) {
                r = 92; g = 136; b = 118;  // carved facet diagonal crease
              } else {
                const topLight = ny < 0.5 ? 18 : -16;
                r += topLight + n * 0.5; g += topLight + n * 0.5; b += topLight + n * 0.5;
              }
            } else if (m.kind === 'lunarCore') {
              const dist = Math.min(1, Math.hypot((nx - 0.5) * 2, (ny - 0.5) * 2));
              const boost = (1 - dist) * 35;
              r = Math.min(255, r + boost); g = Math.min(255, g + boost); b = Math.min(255, b + boost);
            } else if (m.kind === 'shaderCloud') {
              // Translucent luminous cyan-white preview for the Phase 3 shader head placeholder
              const dist = Math.min(1, Math.hypot((nx - 0.5) * 2, (ny - 0.5) * 2));
              r = 232 + (1 - dist) * 23;
              g = 250 + (1 - dist) * 5;
              b = 255;
              pxAlpha = m.alpha !== undefined ? m.alpha : 0.72;
            } else {
              r += n + patch * 10; g += n + patch * 10; b += n + patch * 10;
            }

            if (!isGlow) { r *= shade; g *= shade; b *= shade; }
            ctx.fillStyle = rgb([r, g, b], pxAlpha);
            ctx.fillRect(t.u + xx, t.v + yy, 1, 1);
          }
        }
        if (alpha >= 0.99) {
          ctx.drawImage(canvas, t.u, t.v, t.w, 1, t.u, t.v - 1, t.w, 1);
          ctx.drawImage(canvas, t.u, t.v + t.h - 1, t.w, 1, t.u, t.v + t.h, t.w, 1);
          ctx.drawImage(canvas, t.u, t.v - 1, 1, t.h + 2, t.u - 1, t.v - 1, 1, t.h + 2);
          ctx.drawImage(canvas, t.u + t.w - 1, t.v - 1, 1, t.h + 2, t.u + t.w, t.v - 1, 1, t.h + 2);
        }
      }

      const dataUrl = canvas.toDataURL('image/png');
      const texture = new Texture({ name: texName + '.png', mode: 'bitmap' }).fromDataURL(dataUrl).add(false);
      texture.uv_width = texSize;
      texture.uv_height = texSize;

      for (const p of parts) {
        const cube = new Cube({
          name: p.name, from: p.from, to: p.to, origin: p.origin,
          rotation: p.rotation, inflate: p.inflate, shade: p.shade, box_uv: false
        }).addTo(bones[p.bone]).init();
        for (const face of facesList) {
          cube.faces[face].uv = p.uv[face];
          cube.faces[face].texture = texture.uuid;
        }
      }
      Canvas.updateAll();
      return { texture, dataUrl, cubeCount: parts.length, boneCount: Object.keys(bones).length, tileCount: tiles.length };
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

    return { bones, parts, group, box, voxelSphere, diamondCrystal, curvedSpire, buildAndTexture, addAnimation };
  }

  function exportAll(baseName, dataUrl) {
    ensureDir(MODELING);
    ensureDir(path.join(ASSETS, 'geo/entity'));
    ensureDir(path.join(ASSETS, 'animations/entity'));
    ensureDir(path.join(ASSETS, 'textures/entity'));

    const bbContent = Codecs.project.compile();
    fs.writeFileSync(path.join(MODELING, baseName + '.bbmodel'), bbContent, 'utf8');

    const pngBase64 = dataUrl.split(',')[1];
    fs.writeFileSync(path.join(ASSETS, 'textures/entity', baseName + '.png'), Buffer.from(pngBase64, 'base64'));

    const geoContent = Codecs.bedrock.compile();
    fs.writeFileSync(path.join(ASSETS, 'geo/entity', baseName + '.geo.json'), geoContent, 'utf8');

    const animations = {};
    for (const anim of Animation.all) {
      const bonesOut = {};
      for (const animator of Object.values(anim.animators)) {
        if (!animator || !animator.name) continue;
        const bObj = {};
        for (const ch of ['rotation', 'position', 'scale']) {
          const kfs = animator[ch];
          if (!kfs || kfs.length === 0) continue;
          const sorted = [...kfs].sort((a, b) => a.time - b.time);
          const chObj = {};
          for (const kf of sorted) {
            const dp = kf.data_points[0];
            const vec = [Number(dp.x) || 0, Number(dp.y) || 0, Number(dp.z) || 0];
            const tKey = String(Number(kf.time.toFixed(4)));
            chObj[tKey] = { vector: vec };
          }
          bObj[ch] = chObj;
        }
        if (Object.keys(bObj).length > 0) bonesOut[animator.name] = bObj;
      }
      animations[anim.name] = {
        loop: anim.loop === 'loop',
        animation_length: Number(anim.length.toFixed(4)),
        bones: bonesOut
      };
    }
    const animObj = { format_version: '1.8.0', animations };
    fs.writeFileSync(path.join(ASSETS, 'animations/entity', baseName + '.animation.json'), JSON.stringify(animObj, null, 2), 'utf8');

    return {
      bbmodel: baseName + '.bbmodel',
      geoBytes: geoContent.length,
      animCount: Object.keys(animations).length
    };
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

  const LUNAR_PALETTE = {
    moonRock:         { color: [78, 94, 114],   noise: 4, kind: 'moonRock' },
    moonRockDark:     { color: [48, 59, 74],    noise: 4, kind: 'moonRock' },
    moonRockLight:    { color: [122, 144, 168], noise: 3, kind: 'moonRock' },
    moonRockCracked:  { color: [74, 89, 108],   noise: 4, kind: 'moonRockCracked' },
    shieldRune:       { color: [68, 84, 102],   noise: 3, kind: 'shieldRune' },
    shieldFlute:      { color: [42, 52, 66],    noise: 3, kind: 'shieldFlute' },
    moonglass:        { color: [164, 208, 182], noise: 3, kind: 'moonglass' },
    moonglassBright:  { color: [204, 236, 216], noise: 2, kind: 'moonglass' },
    moonglassDark:    { color: [104, 150, 130], noise: 3, kind: 'moonglass' },
    moonglassDiamond: { color: [168, 212, 188], noise: 2, kind: 'moonglassDiamond' },
    lunarCoreWhite:   { color: [228, 252, 255], noise: 1, kind: 'lunarCore' },
    lunarCoreCyan:    { color: [174, 242, 248], noise: 1, kind: 'lunarCore' },
    shaderCloud:      { color: [218, 249, 255], noise: 1, kind: 'shaderCloud', alpha: 0.62 },
    shaderCore:       { color: [250, 255, 255], noise: 1, kind: 'shaderCloud', alpha: 0.90 },
    lunarDark:        { color: [20, 26, 34],    noise: 2, kind: 'moonRock' }
  };

  globalThis.CelestialBB = {
    openOrCreateTab,
    createBuilder,
    exportAll,
    frameCamera,
    LUNAR_PALETTE
  };
})();
