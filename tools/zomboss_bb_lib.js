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

  function setupGeckoProject(name, identifier, texSize) {
    Project.name = name;
    Project.model_identifier = identifier;
    Project.geckolib_modid = 'myriad_calamity';
    Project.geckolib_model_type = 'ENTITY';
    Project.box_uv = false;
    Project.texture_width = texSize;
    Project.texture_height = texSize;
    clearProject();
  }

  function createBuilder(palette, texSize = 512, density = 2.0) {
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
        name,
        bone,
        from,
        to,
        material,
        rotation,
        origin: origin ? [...origin] : [...center],
        inflate: opts.inflate || 0,
        shade: opts.shade !== undefined ? opts.shade : true,
        faceMats: opts.faceMats || null
      });
    }

    function boxBounds(name, bone, from, to, material, rotation = [0, 0, 0], origin = null, opts = {}) {
      const center = [(from[0] + to[0]) / 2, (from[1] + to[1]) / 2, (from[2] + to[2]) / 2];
      const size = [to[0] - from[0], to[1] - from[1], to[2] - from[2]];
      box(name, bone, center, size, material, rotation, origin, opts);
    }

    function bar(name, bone, a, b, width, depth, material, opts = {}) {
      const dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
      const len = Math.hypot(dx, dy, dz);
      if (len < 1e-4) return;
      const dir = new THREE.Vector3(dx, dy, dz).normalize();
      const q = new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, 1, 0), dir);
      const e = new THREE.Euler().setFromQuaternion(q, 'ZYX');
      const mid = [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2];
      box(name, bone, mid, [width, len, depth], material, [
        e.x * 180 / Math.PI,
        e.y * 180 / Math.PI,
        e.z * 180 / Math.PI
      ], mid, opts);
    }

    function ring(prefix, bone, center, radius, segments, thickness, depth, material, axis = 'y') {
      const segLen = 2 * radius * Math.tan(Math.PI / segments) + thickness * 0.35;
      for (let i = 0; i < segments; i++) {
        const angle = (i / segments) * Math.PI * 2;
        const deg = angle * 180 / Math.PI;
        const c = Math.cos(angle), s = Math.sin(angle);
        if (axis === 'y') {
          box(prefix + '_' + i, bone, [center[0] + c * radius, center[1], center[2] + s * radius],
            [thickness, depth, segLen], material, [0, -deg, 0]);
        } else if (axis === 'z') {
          box(prefix + '_' + i, bone, [center[0] + c * radius, center[1] + s * radius, center[2]],
            [thickness, segLen, depth], material, [0, 0, deg]);
        } else {
          box(prefix + '_' + i, bone, [center[0], center[1] + c * radius, center[2] + s * radius],
            [depth, thickness, segLen], material, [deg, 0, 0]);
        }
      }
    }

    function clampByte(v) {
      return Math.max(0, Math.min(255, Math.round(v)));
    }

    function rgb(c) {
      return `rgb(${clampByte(c[0])},${clampByte(c[1])},${clampByte(c[2])})`;
    }

    function buildAndTexture(texName) {
      const cache = new Map();
      const tiles = [];
      const pad = 2;
      let px = pad, py = pad, rowH = 0, tileCounter = 0;

      function allocate(wUnits, hUnits, key, face) {
        const w = Math.max(3, Math.min(44, Math.ceil(wUnits * density)));
        const h = Math.max(3, Math.min(44, Math.ceil(hUnits * density)));
        const variant = tileCounter++ % 3;
        const id = `${w}_${h}_${key}_${face}_${variant}`;
        if (cache.has(id)) return cache.get(id);
        if (px + w + pad > texSize) {
          px = pad;
          py += rowH + pad;
          rowH = 0;
        }
        if (py + h + pad > texSize) {
          throw new Error(`Atlas overflow for ${texName} at y=${py}, need larger texSize or lower density`);
        }
        const uv = [px, py, px + w, py + h];
        tiles.push({ u: px, v: py, w, h, key, face, seed: (13371 + tiles.length * 7919) >>> 0 });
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
      ctx.fillStyle = '#181c22';
      ctx.fillRect(0, 0, texSize, texSize);

      const dirShade = { north: 1.05, south: 0.89, east: 0.96, west: 0.92, up: 1.11, down: 0.74 };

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
        const shade = m.kind === 'glow' ? 1.0 : dirShade[t.face];

        for (let yy = 0; yy < t.h; yy++) {
          for (let xx = 0; xx < t.w; xx++) {
            const n = (rand() - 0.5) * (m.noise || 4) * 1.8;
            const patch = patches[Math.floor(yy / 3)][Math.floor(xx / 3)];
            const edgeDist = Math.min(xx, yy, t.w - 1 - xx, t.h - 1 - yy);
            let r = m.color[0], g = m.color[1], b = m.color[2];

            if (m.kind === 'glass') {
              const diag = (xx + yy * 1.3) % 11;
              const streak = (diag >= 1 && diag <= 2.3);
              const border = edgeDist === 0;
              if (border) {
                ctx.fillStyle = rgb([m.color[0] - 42, m.color[1] - 32, m.color[2] - 24]);
                ctx.fillRect(t.u + xx, t.v + yy, 1, 1);
              } else if (streak) {
                ctx.fillStyle = rgb([m.color[0] + 68, m.color[1] + 54, m.color[2] + 46]);
                ctx.fillRect(t.u + xx, t.v + yy, 1, 1);
              } else {
                // Transparent center pixel so cutout renderers see the brain clearly inside!
                ctx.clearRect(t.u + xx, t.v + yy, 1, 1);
              }
              continue;
            } else if (m.kind === 'glow') {
              const cx = (xx + 0.5) / t.w - 0.5;
              const cy = (yy + 0.5) / t.h - 0.5;
              const dist = Math.min(1, Math.hypot(cx * 2, cy * 2));
              const boost = (1 - dist) * 44;
              const dimEdge = dist > 0.78 ? -26 * ((dist - 0.78) / 0.22) : 0;
              r += boost + dimEdge + n * 0.5;
              g += boost + dimEdge + n * 0.5;
              b += boost + dimEdge + n * 0.5;
            } else if (m.kind === 'hazard') {
              const stripe = ((xx + yy) % 8) < 4;
              const base = stripe ? m.color : (m.alt || [34, 38, 44]);
              r = base[0] + n + patch * 8;
              g = base[1] + n + patch * 8;
              b = base[2] + n + patch * 8;
              if (edgeDist === 0 && t.w >= 5 && t.h >= 5) {
                r -= 20; g -= 20; b -= 20;
              }
            } else if (m.kind === 'brain') {
              const wave = Math.sin((xx * 0.85 + patch * 3.2)) * Math.cos((yy * 0.75 - patch * 2.6));
              const fold = wave * 28;
              const gloss = wave > 0.65 ? 32 : 0;
              r += fold + gloss + n;
              g += fold * 0.72 + gloss + n;
              b += fold * 0.82 + gloss + n;
            } else if (m.kind === 'glass') {
              const diag = (xx + yy * 1.3) % 11;
              const streak = (diag >= 1 && diag <= 2.3) ? 46 : 0;
              const border = edgeDist === 0 ? -36 : 0;
              r += streak + border + patch * 10 + n * 0.5;
              g += streak + border + patch * 12 + n * 0.5;
              b += streak + border + patch * 14 + n * 0.5;
            } else if (m.kind === 'zombieMetal' || m.kind === 'metal' || m.kind === 'steel' || m.kind === 'brass') {
              const streak = Math.sin(yy * 0.55 + patch * 2) * (m.kind === 'brass' ? 10 : 6);
              const grime = (yy / Math.max(1, t.h) - 0.45) * (m.kind === 'zombieMetal' ? -18 : -10);
              let bevel = 0;
              if (t.w >= 5 && t.h >= 5) {
                if (edgeDist === 0) bevel = (xx === 0 || yy === 0) ? (m.edge || 16) * 0.7 : -(m.edge || 16) * 0.95;
                else if (edgeDist === 1 && (xx === 1 || yy === 1)) bevel = (m.edge || 16) * 0.35;
              }
              let rivet = 0;
              if (t.w >= 10 && t.h >= 10) {
                const rx = (xx === 2 || xx === t.w - 3);
                const ry = (yy === 2 || yy === t.h - 3);
                if (rx && ry) rivet = 26;
              }
              let chip = 0;
              if (m.kind === 'zombieMetal' && edgeDist <= 1 && patch > 0.28) chip = 22;
              r += n + patch * 14 + streak + grime + bevel + rivet + chip;
              g += n + patch * 14 + streak + grime + bevel + rivet + chip * 0.9;
              b += n + patch * 14 + streak + grime + bevel + rivet + chip * 0.8;
            } else if (m.kind === 'rv') {
              const rib = (yy % 4 === 0 && t.h >= 8) ? -10 : (yy % 4 === 1 && t.h >= 8 ? 5 : 0);
              const rust = (patch > 0.36 && yy > t.h * 0.62) ? 1 : 0;
              if (rust) {
                r = 128 + n; g = 66 + n; b = 42 + n;
              } else {
                r += n + patch * 10 + rib;
                g += n + patch * 10 + rib;
                b += n + patch * 10 + rib;
              }
              if (edgeDist === 0 && t.w >= 5 && t.h >= 5) { r -= 14; g -= 14; b -= 14; }
            } else if (m.kind === 'stone' || m.kind === 'obsidian') {
              const crack = Math.abs(Math.sin(xx * 0.48 + yy * 0.29 + patch * 4.5)) < 0.08 && t.w >= 7 ? -26 : 0;
              const moss = (m.moss && patch > 0.26 && yy > t.h * 0.45) ? 1 : 0;
              let bevel = 0;
              if (t.w >= 5 && t.h >= 5 && edgeDist === 0) {
                bevel = (xx === 0 || yy === 0) ? 14 : -18;
              }
              if (moss) {
                r = 68 + n; g = 104 + n; b = 62 + n;
              } else {
                r += n + patch * 18 + crack + bevel;
                g += n + patch * 18 + crack + bevel;
                b += n + patch * 18 + crack + bevel;
              }
            } else if (m.kind === 'tire') {
              const tread = ((xx + yy * 2) % 4 === 0) ? -14 : 6;
              r += tread + n; g += tread + n; b += tread + n;
            } else {
              r += n + patch * 12;
              g += n + patch * 12;
              b += n + patch * 12;
            }

            if (m.kind !== 'glow') {
              r *= shade; g *= shade; b *= shade;
            }
            ctx.fillStyle = rgb([r, g, b]);
            ctx.fillRect(t.u + xx, t.v + yy, 1, 1);
          }
        }
        // 1px edge bleed to prevent seam bleeding under mipmaps (skip transparent glass)
        if (m.kind !== 'glass') {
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
          name: p.name,
          from: p.from,
          to: p.to,
          origin: p.origin,
          rotation: p.rotation,
          inflate: p.inflate,
          shade: p.shade,
          box_uv: false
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
        name,
        length,
        loop: loop ? 'loop' : 'once',
        snapping: 20
      }).add(false);

      for (const [boneName, channels] of Object.entries(boneTracks)) {
        const g = bones[boneName];
        if (!g) throw new Error('Animation ' + name + ' references missing bone: ' + boneName);
        const animator = anim.getBoneAnimator(g);
        for (const [channel, keys] of Object.entries(channels)) {
          for (const k of keys) {
            const kf = animator.addKeyframe({
              channel,
              time: k.t,
              interpolation: k.interp || 'linear',
              data_points: [{ x: k.v[0], y: k.v[1], z: k.v[2] }]
            });
            if (k.easing) {
              kf.easing = k.easing;
              if (k.easingArgs) kf.easingArgs = k.easingArgs;
              else if (k.easing.includes('Back') || k.easing.includes('Elastic')) kf.easingArgs = [1];
              else if (k.easing.includes('Bounce')) kf.easingArgs = [0.5];
              else if (k.easing === 'step') kf.easingArgs = [5];
            }
          }
        }
      }
      return anim;
    }

    return { bones, parts, group, box, boxBounds, bar, ring, buildAndTexture, addAnimation };
  }

  function saveProjectFiles(baseName, dataUrl, geoContent, animContent) {
    ensureDir(MODELING);
    ensureDir(path.join(ASSETS, 'geo/entity'));
    ensureDir(path.join(ASSETS, 'animations/entity'));
    ensureDir(path.join(ASSETS, 'textures/entity'));

    const bbContent = Codecs.project.compile();
    fs.writeFileSync(path.join(MODELING, baseName + '.bbmodel'), bbContent, 'utf8');

    const pngBase64 = dataUrl.split(',')[1];
    fs.writeFileSync(path.join(ASSETS, 'textures/entity', baseName + '.png'), Buffer.from(pngBase64, 'base64'));

    if (geoContent) {
      fs.writeFileSync(path.join(ASSETS, 'geo/entity', baseName + '.geo.json'), geoContent, 'utf8');
    }
    if (animContent) {
      fs.writeFileSync(path.join(ASSETS, 'animations/entity', baseName + '.animation.json'), animContent, 'utf8');
    }
  }

  function frameCamera(pos, target, zoom = 0.25, ortho = false) {
    unselectAll();
    const p = Preview.selected;
    if (!p) return;
    p.setProjectionMode(ortho);
    p.camera.position.set(pos[0], pos[1], pos[2]);
    p.controls.target.set(target[0], target[1], target[2]);
    if (ortho && p.camOrtho) {
      p.camOrtho.zoom = zoom;
      p.camOrtho.updateProjectionMatrix();
    }
    p.camera.lookAt(p.controls.target);
    p.controls.update();
  }

  globalThis.ZombossBB = {
    ROOT,
    MODELING,
    ASSETS,
    setupGeckoProject,
    createBuilder,
    saveProjectFiles,
    frameCamera
  };
})();
