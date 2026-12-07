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
    const stale = ModelProject.all.find(p => p.model_identifier === identifier || p.name === name);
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

  // 128x128 Sleek Architectural Monolith MC Pixel-Art Atlas (Original C2 Palette!)
  // Inspired by clean double-beveled frosted-porcelain panels + crisp dark obsidian-slate framed monoliths.
  const TILE_RECTS = {
    // Row 0 (y=0..15): Stone & Monolith Armor
    moonRock:         [  0,   0,  16,  16],
    moonRockCracked:  [ 16,   0,  32,  16],
    moonRockLight:    [ 32,   0,  48,  16],
    moonRockDark:     [ 48,   0,  64,  16],
    lunarDark:        [ 64,   0,  80,  16],
    shieldTop:        [ 80,   0,  96,  16],
    shieldTrim:       [ 96,   0, 112,  16],
    keyholeStone:     [112,   0, 128,  16],

    // Row 1 (y=16..31): Auto-glow Frosted Porcelain Crystal & Core
    moonglass:        [  0,  16,  16,  32],
    moonglassBright:  [ 16,  16,  32,  32],
    moonglassDark:    [ 32,  16,  48,  32],
    moonglassDiamond: [ 48,  16,  64,  32],
    lunarCoreWhite:   [ 64,  16,  80,  32],
    lunarCoreCyan:    [ 80,  16,  96,  32],
    shaderCloud:      [ 96,  16, 112,  32],
    shaderCore:       [112,  16, 128,  32],

    // Row 2 (y=32..47): Specialized Double-Bevel Armor & Crystal Panels
    moonglassRidge:   [  0,  32,  16,  48],
    chalicePlate:     [ 16,  32,  32,  48],
    clampArmor:       [ 32,  32,  48,  48],
    runeGlow:         [ 48,  32,  64,  48],
    moonRockBoulder:  [ 64,  32,  80,  48],
    diamondBoss:      [ 80,  32,  96,  48],
    coreHullCyan:     [ 96,  32, 112,  48],
    chaliceMedallion: [112,  32, 128,  48],

    // Row 3 (y=48..63): Clean Architectural & Cap Panels
    coreVeinRock:     [  0,  48,  16,  64],
    armorRiveted:     [ 16,  48,  32,  64],
    armorCarvedBand:  [ 32,  48,  48,  64],
    keyholeArch:      [ 48,  48,  64,  64],
    crystalRoot:      [ 64,  48,  80,  64],
    shieldBevelWing:  [ 80,  48,  96,  64],
    crystalCrownBand: [ 96,  48, 112,  64],
    stoneJointCore:   [112,  48, 128,  64],

    // Rows 4..7 (y=64..127): 4x Tall Directional 32x64 Monolith Panel Strips
    shieldRune:       [  0,  64,  32, 128],
    shieldFlute:      [ 32,  64,  64, 128],
    hornFacetStrip:   [ 64,  64,  96, 128],
    armorPlateLong:   [ 96,  64, 128, 128]
  };

  function generateRefinedMcLunarAtlas(texName) {
    const SIZE = 128;
    const canvas = document.createElement('canvas');
    canvas.width = SIZE;
    canvas.height = SIZE;
    const ctx = canvas.getContext('2d');
    ctx.imageSmoothingEnabled = false;
    ctx.clearRect(0, 0, SIZE, SIZE);

    // 100% LOCKED TO ORIGINAL C2 PALETTE (Clean Matte Obsidian-Slate + Frosted Porcelain Ice-Cyan)
    const S = [
      [ 21,  25,  36], // 0: deep carved obsidian groove
      [ 27,  32,  45], // 1: dark recessed border
      [ 35,  41,  57], // 2: deep shadow slate
      [ 44,  52,  71], // 3: dark matte obsidian-slate
      [ 54,  64,  86], // 4: main smooth obsidian-slate body
      [ 65,  76, 102], // 5: upper lit matte slate plane
      [ 79,  92, 120], // 6: soft bevel catch
      [ 96, 111, 140], // 7: crisp silver-slate frame line
      [118, 134, 164], // 8: bright moonlight rim pinstripe
      [144, 162, 190]  // 9: subtle specular corner glint
    ];
    const C = [
      [ 74, 110, 130], // 0: deepest recessed crystal groove
      [ 92, 132, 152], // 1: crisp recessed blue-ice frame line
      [114, 154, 174], // 2: cool shadow bevel border
      [136, 176, 194], // 3: lower frosted porcelain plane
      [158, 196, 212], // 4: main smooth frosted moonglass
      [176, 212, 226], // 5: upper frosted porcelain plane
      [196, 226, 238], // 6: luminous inner bevel lip
      [216, 238, 246], // 7: bright frost rim
      [232, 246, 252], // 8: crisp snow-white outer bevel edge
      [246, 252, 255], // 9: pure specular bracket white
      [252, 254, 255]  // 10: peak starlight white
    ];
    const A = [
      [ 92, 144, 176], // 0: recessed cyan groove
      [136, 190, 218], // 1: cool ice-blue aura
      [178, 222, 242], // 2: luminous ice-blue crystal bar
      [226, 246, 254], // 3: pale frost-white core
      [250, 254, 255]  // 4: blazing white center
    ];
    const K = [
      [164, 218, 242],
      [204, 236, 250],
      [234, 248, 254],
      [250, 254, 255]
    ];

    function clamp(v, lo, hi) { return v < lo ? lo : (v > hi ? hi : v); }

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

    // =========================================================================
    // 1. SLEEK DOUBLE-BEVEL OBSIDIAN-SLATE MONOLITH PANELS (ZERO noisy speckles!)
    // =========================================================================
    function paintObsidianPanel(key, base, opts = {}) {
      const {
        nested = true,       // crisp concentric recessed border like reference chalice/clamps
        slit = false,        // sleek vertical luminous frosted crystal slit bar in center
        cracked = 0,         // clean geometric fracture seam (0=none, 1=single, 2=forked)
        glowSeam = false,    // ice-blue luminous fracture seam
        bands = false        // clean twin architectural trim grooves
      } = opts;

      const seam1 = new Set(['11,2','10,3','10,4','9,5','8,6','8,7','7,8','6,9','6,10','5,11','4,12','4,13']);
      const seam2 = new Set(['8,7','9,7','10,8','11,8','12,9','7,8','6,8','5,7','4,7']);

      tile(key, (x, y) => {
        // Silky smooth 2-plane directional slate sheen (zero grainy speckling!)
        let idx = base;
        if (x + y <= 11) idx = base + 1;
        else if (x + y >= 21) idx = base - 1;

        // Crisp 1px outer bevel rim (subtle clean monolithic chamfer)
        if (x === 0 || y === 0) idx = Math.min(9, base + 3);
        else if (x === 15 || y === 15) idx = Math.max(0, base - 3);
        else if (x === 1 || y === 1) idx = Math.max(0, base - 1);
        else if (x === 14 || y === 14) idx = Math.max(0, base - 1);

        // Signature Reference Razor-Crisp 1px Nested Silver Frame (ONLY on engineered armor/diamond plates!)
        if (nested) {
          const inFrame = (x >= 2 && x <= 13 && y >= 2 && y <= 13);
          const onLine = inFrame && (x === 2 || x === 13 || y === 2 || y === 13);
          const onGroove = (x >= 3 && x <= 12 && y >= 3 && y <= 12) && (x === 3 || y === 3);
          if (onLine) {
            idx = (x === 2 || y === 2) ? Math.min(8, base + 3) : Math.min(7, base + 2);
          } else if (onGroove) {
            idx = Math.max(0, base - 2);
          }
        }

        // Optional clean horizontal architectural bands (for collars/trims — zero busy dots!)
        if (bands && x >= 2 && x <= 13) {
          if (y === 4 || y === 11) idx = Math.max(0, base - 3);
          else if (y === 5 || y === 12) idx = Math.min(8, base + 3);
          else if (y === 7 || y === 8) idx = Math.min(8, base + 1);
        }

        // Clean geometric tectonic cleavage seam (no noisy jagged crumbs!)
        if (cracked >= 1) {
          const k = x + ',' + y;
          const kPrev = (x - 1) + ',' + y;
          const onS = seam1.has(k) || (cracked >= 2 && seam2.has(k));
          const onEdge = seam1.has(kPrev) || (cracked >= 2 && seam2.has(kPrev));
          if (onS && x >= 2 && x <= 13 && y >= 2 && y <= 13) {
            if (glowSeam) return { rgb: (x >= 6 && x <= 10 && y >= 5 && y <= 10) ? A[3] : A[2] };
            return { rgb: S[0] };
          }
          if (onEdge && x >= 2 && x <= 13 && y >= 2 && y <= 13) {
            if (glowSeam) return { rgb: A[0] };
            idx = Math.min(8, base + 2);
          }
        }

        // Signature Sleek Vertical Frosted-Crystal Slit Bar (matching reference chest diamond!)
        if (slit) {
          const inBar = (x === 7 || x === 8) && (y >= 5 && y <= 10);
          const inBezel = (x >= 6 && x <= 9 && y >= 4 && y <= 11) && !inBar;
          if (inBar) {
            if (x === 7 && y === 5) return { rgb: C[10] };
            if (x === 7 && y <= 9) return { rgb: C[8] };
            if (x === 8 && y === 10) return { rgb: C[4] };
            return { rgb: C[6] };
          }
          if (inBezel) {
            return { rgb: (x === 9 || y === 11) ? S[6] : S[0] };
          }
        }

        if (x === 0 && y === 0) idx = Math.min(9, base + 4);
        return { rgb: S[clamp(idx, 0, 9)] };
      });
    }

    // Natural sculptural moon-rock carapace slabs: sleek single-bevel matte obsidian (ZERO repetitive box frames!)
    paintObsidianPanel('moonRock',         4, { nested: false });
    paintObsidianPanel('moonRockCracked',  4, { nested: false, cracked: 1 });
    paintObsidianPanel('moonRockLight',    5, { nested: false });
    paintObsidianPanel('moonRockDark',     3, { nested: false });
    paintObsidianPanel('lunarDark',        1, { nested: false });
    paintObsidianPanel('moonRockBoulder',  4, { nested: false, cracked: 2 });
    paintObsidianPanel('coreVeinRock',     3, { nested: false, cracked: 2, glowSeam: true });

    // Engineered hero armor, chalice clamps & medallions: signature crisp nested silver geometric frame!
    paintObsidianPanel('shieldTop',        5, { nested: true });
    paintObsidianPanel('shieldTrim',       4, { nested: false, bands: true });
    paintObsidianPanel('clampArmor',       4, { nested: true });
    paintObsidianPanel('armorRiveted',     3, { nested: false });
    paintObsidianPanel('armorCarvedBand',  5, { nested: false, bands: true });
    paintObsidianPanel('keyholeStone',     4, { nested: true, slit: true });
    paintObsidianPanel('chalicePlate',     4, { nested: true, slit: true });
    paintObsidianPanel('diamondBoss',      4, { nested: true });

    // Reference Signature Front Chalice Diamond Medallion (double nested crisp frames + sleek vertical crystal bar!)
    tile('chaliceMedallion', (x, y) => {
      let idx = 4;
      if (x + y <= 11) idx = 5;
      else if (x + y >= 21) idx = 3;

      // Outer bevel rim
      if (x === 0 || y === 0) idx = 8;
      else if (x === 15 || y === 15) idx = 1;
      else if (x === 1 || y === 1) idx = 1;
      else if (x === 14 || y === 14) idx = 2;
      // Crisp bright geometric inner square frame at inset=2 (becomes diamond when cube rotated 45 deg!)
      else if (x === 2 || x === 13 || y === 2 || y === 13) idx = 8;
      else if (x === 3 || x === 12 || y === 3 || y === 12) idx = 0;
      // Second fine nested frame at inset=4
      else if (x === 4 || x === 11 || y === 4 || y === 11) idx = 6;

      // Clean centered glowing frosted-crystal prism bar (tilted 45 deg -> becomes vertical when cube rotated 45 deg!)
      // Wait: chalice face is rotated Z=45 deg! So a diagonal bar along (x+y ~ 15) or (x-y ~ 0) becomes vertical in world space!
      // Let's keep a clean symmetrical crystal core bar along x=y (turns perfectly vertical on 45-deg diamond cube!)
      const dAlong = Math.abs((x - 7.5) + (y - 7.5)); // axis 1
      const dCross = Math.abs((x - 7.5) - (y - 7.5)); // axis 2
      if (dCross <= 1.1 && dAlong <= 3.6) {
        return { rgb: (dAlong <= 1.5) ? C[10] : C[7] };
      }
      if (dCross <= 2.1 && dAlong <= 4.6) {
        return { rgb: S[0] };
      }

      return { rgb: S[clamp(idx, 0, 9)] };
    });

    // Clean Keyhole Arch Monolith Tile (crisp longitudinal silver bevel frame)
    tile('keyholeArch', (x, y) => {
      let idx = 4;
      if (x + y <= 12) idx = 5;
      if (x === 0 || y === 0) idx = 8;
      else if (x === 15 || y === 15) idx = 1;
      else if (x === 2 || x === 13) idx = 7;
      else if (x === 3 || x === 12) idx = 0;
      else if (y === 2 || y === 13) idx = 7;
      else if (y === 3 || y === 12) idx = 1;
      return { rgb: S[clamp(idx, 0, 9)] };
    });

    // Clean Diagonal Bevel Wing Panel (for kite-shield flank bevels)
    tile('shieldBevelWing', (x, y) => {
      let idx = 4;
      const d = x - y;
      if (d === 0) idx = 8;
      else if (d === -1) idx = 0;
      else if (d > 0) idx = 5;
      else idx = 3;
      if (x === 0 || y === 0) idx = 8;
      else if (x === 15 || y === 15) idx = 1;
      else if (x === 2 || x === 13 || y === 2 || y === 13) {
        if (Math.abs(d) > 1) idx = (x === 2 || y === 2) ? 7 : 6;
      }
      return { rgb: S[clamp(idx, 0, 9)] };
    });

    // Hybrid Obsidian Socket to Frosted Crystal Panel
    tile('crystalRoot', (x, y) => {
      if (y >= 9) {
        let idx = 4;
        if (y === 9) idx = 8;
        else if (y === 10) idx = 0;
        else if (x === 0 || x === 15) idx = (x === 0) ? 7 : 1;
        else if (y === 15) idx = 1;
        return { rgb: S[clamp(idx, 0, 9)] };
      } else {
        let cidx = 5;
        if (x === 0 || y === 0) cidx = 9;
        else if (x === 15) cidx = 3;
        else if (x === 2 || x === 13 || y === 2) cidx = 2;
        else if (x + y <= 9) cidx = 6;
        return { rgb: C[clamp(cidx, 0, 10)] };
      }
    });

    // Clean Recessed Monolith Joint Socket
    tile('stoneJointCore', (x, y) => {
      const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
      let idx = 3;
      if (x === 0 || y === 0) idx = 7;
      else if (x === 15 || y === 15) idx = 1;
      else if (d >= 5.2 && d <= 6.2) idx = 7;
      else if (d >= 4.2 && d < 5.2) idx = 0;
      else if (d <= 2.0) idx = 1;
      return { rgb: S[clamp(idx, 0, 9)] };
    });

    // =========================================================================
    // 2. SIGNATURE DOUBLE-BEVELED FROSTED PORCELAIN CRYSTAL PANELS!
    //    Matches media_1796574560498_67902286.jpg:
    //    - Crisp snow-white outer rim
    //    - Razor-clean recessed cool ice-blue inner frame border
    //    - Silky-smooth frosted-porcelain recessed panel interior
    //    - Optional crisp white U-bracket corner highlights on tips/caps!
    // =========================================================================
    function paintBevelCrystal(key, base, opts = {}) {
      const { uBracket = false, centerBar = false, brightRim = true } = opts;
      tile(key, (x, y) => {
        // Silky smooth frosted porcelain plane (gentle clean diagonal tone shift, zero noise!)
        let idx = base;
        if (x + y <= 11) idx = base + 1;
        else if (x + y >= 22) idx = base - 1;

        // 1. Outer crisp specular snow-white rim (1px)
        if (x === 0 || y === 0) {
          idx = brightRim ? Math.min(10, base + 4) : Math.min(9, base + 3);
        } else if (x === 15 || y === 15) {
          idx = Math.max(1, base - 2);
        } else if (x === 1 || y === 1) {
          idx = Math.min(9, base + 2);
        } else if (x === 14 || y === 14) {
          idx = Math.max(1, base - 1);
        }

        // 2. Signature Recessed Cool Ice-Blue Geometric Panel Frame (inset = 2px!)
        const onGrooveTL = (x === 2 && y >= 2 && y <= 13) || (y === 2 && x >= 2 && x <= 13);
        const onGrooveBR = (x === 13 && y >= 2 && y <= 13) || (y === 13 && x >= 2 && x <= 13);
        const onInnerLipTL = (x === 3 && y >= 3 && y <= 12) || (y === 3 && x >= 3 && x <= 12);
        const onInnerLipBR = (x === 12 && y >= 3 && y <= 12) || (y === 12 && x >= 3 && x <= 12);

        if (onGrooveTL) idx = Math.max(0, base - 3);
        else if (onGrooveBR) idx = Math.max(1, base - 2);
        else if (onInnerLipTL) idx = Math.min(9, base + 2);
        else if (onInnerLipBR) idx = Math.min(8, base + 1);

        // 3. Optional Subtle Crisp Center Highlight Pane (for crown gems / bright ridge panels)
        if (centerBar && x >= 5 && x <= 10 && y >= 4 && y <= 11) {
          idx = Math.min(9, base + 2);
          if (x === 5 || y === 4) idx = Math.min(10, base + 3);
          if (x === 10 || y === 11) idx = Math.max(2, base - 1);
        }

        // 4. Signature Reference Crisp Snow-White U-Bracket Highlight on Caps/Tips!
        if (uBracket) {
          const topU = (y === 3 && x >= 4 && x <= 11) || ((x === 4 || x === 11) && y >= 3 && y <= 5);
          const botU = (y === 12 && x >= 4 && x <= 11) || ((x === 4 || x === 11) && y >= 10 && y <= 12);
          if (topU || botU) idx = 10;
        }

        // Pure white corner catch
        if (x === 0 && y === 0) idx = 10;
        return { rgb: C[clamp(idx, 0, 10)] };
      });
    }

    paintBevelCrystal('moonglassDark',    3, { brightRim: true });
    paintBevelCrystal('moonglass',        5, { brightRim: true });
    paintBevelCrystal('moonglassRidge',   6, { brightRim: true, centerBar: true });
    paintBevelCrystal('moonglassBright',  7, { brightRim: true, uBracket: true });
    paintBevelCrystal('moonglassDiamond', 6, { brightRim: true, centerBar: true });
    paintBevelCrystal('crystalCrownBand', 7, { brightRim: true, uBracket: true });

    // Core & Translucent Energy Tiles
    tile('lunarCoreWhite', (x, y) => {
      const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
      if (d <= 4.5) return { rgb: K[3] };
      if (d <= 6.5) return { rgb: K[2] };
      return { rgb: K[1] };
    });
    tile('lunarCoreCyan', (x, y) => {
      const edge = (x === 0 || y === 0 || x === 15 || y === 15);
      return { rgb: edge ? K[2] : K[1], a: edge ? 0.44 : 0.34 };
    });
    tile('coreHullCyan', (x, y) => {
      const edge = (x === 0 || y === 0 || x === 15 || y === 15);
      return { rgb: edge ? K[1] : K[0], a: edge ? 0.42 : 0.32 };
    });
    tile('shaderCloud', (x, y) => ({ rgb: y < 6 ? K[2] : K[1], a: 0.42 }));
    tile('shaderCore',  () => ({ rgb: K[3], a: 0.94 }));
    tile('runeGlow', (x, y) => {
      // Sleek frosted crystal prism gem (clean beveled pale-white/cyan core!)
      if (x === 0 || y === 0) return { rgb: C[10] };
      if (x === 15 || y === 15) return { rgb: C[3] };
      if (x === 1 || y === 1 || x === 14 || y === 14) return { rgb: C[5] };
      const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
      if (d <= 3.0) return { rgb: C[10] };
      if (d <= 5.0) return { rgb: C[8] };
      return { rgb: C[6] };
    });

    // =========================================================================
    // 3. TALL 32x64 DIRECTIONAL MONOLITH PANEL STRIPS (Chunky 2px MC pixels)
    // =========================================================================

    // A. Sleek Double-Beveled Kite-Shield Rune Blade (32x64 -> 16x32 true MC pixels)
    tile('shieldRune', (x, y) => {
      const gx = x >> 1, gy = y >> 1;
      let idx = 4;
      if (gx + gy <= 14) idx = 5;
      else if (gx + gy >= 34) idx = 3;

      // Outer crisp silver-slate bevel + nested double frame
      if (gx === 0 || gy === 0) idx = 8;
      else if (gx === 15 || gy === 31) idx = 1;
      else if (gx === 1 || gy === 1) idx = 1;
      else if (gx === 14 || gy === 30) idx = 2;
      else if (gx === 2 || gx === 13 || gy === 2 || gy === 29) idx = 7;
      else if (gx === 3 || gx === 12 || gy === 3 || gy === 28) idx = 0;

      // Sleek recessed central frosted-crystal slit & clean angular chevrons
      const onSpine = (gx === 7 || gx === 8) && gy >= 5 && gy <= 26;
      const onBezel = (gx === 6 || gx === 9) && gy >= 4 && gy <= 27;
      const onChev1 = (gy === 7 && (gx === 5 || gx === 10)) || (gy === 8 && (gx === 6 || gx === 9));
      const onChev2 = (gy === 17 && (gx === 5 || gx === 10)) || (gy === 18 && (gx === 6 || gx === 9));

      if (onSpine) {
        if (gy === 5 || gy === 12 || gy === 13) return { rgb: C[10] };
        return { rgb: (gx === 7) ? C[8] : C[6] };
      }
      if (onChev1 || onChev2) return { rgb: C[5] };
      if (onBezel) return { rgb: (gx === 9) ? S[6] : S[0] };

      return { rgb: S[clamp(idx, 0, 9)] };
    });

    // B. Clean Architectural Beveled Obsidian Flutes (32x64 -> 16x32 MC pixels)
    tile('shieldFlute', (x, y) => {
      const gx = x >> 1, gy = y >> 1;
      const pat = [8, 5, 4, 3, 0, 8, 5, 4, 4, 3, 0, 8, 5, 4, 3, 1];
      let idx = pat[gx];
      if (gy === 0) idx = 8;
      else if (gy === 1) idx = 1;
      else if (gy === 2) idx = 7;
      else if (gy === 30) idx = 0;
      else if (gy === 31) idx = 1;
      return { rgb: S[clamp(idx, 0, 9)] };
    });

    // C. Signature Reference Elongated Double-Beveled Crystal Horn Panel (32x64 — razor-fine 1px inlaid lines!)
    tile('hornFacetStrip', (x, y) => {
      // Silky frosted porcelain sheen from bright top-left to cool bottom-right
      let idx = y < 22 ? 6 : (y < 44 ? 5 : 4);
      if (x <= 12) idx += 1;
      else if (x >= 22) idx -= 1;

      // 1. Crisp 1-2px luminous snow-white outer rim & cool shadow bottom-right edge
      if (x === 0 || y === 0) idx = 10;
      else if (x === 1 || y === 1) idx = 8;
      else if (x === 31 || y === 63) idx = 2;
      else if (x === 30 || y === 62) idx = 3;
      // 2. Razor-crisp 1px Recessed Cool Ice-Blue Geometric Panel Groove (inset = 4px in 32x64 = fine architectural inlay!)
      else if ((x === 4 && y >= 4 && y <= 59) || (y === 4 && x >= 4 && x <= 27)) idx = 1;
      else if ((x === 27 && y >= 4 && y <= 59) || (y === 59 && x >= 4 && x <= 27)) idx = 2;
      // 3. Delicate bright frosted inner bevel catch right inside the groove
      else if ((x === 5 && y >= 5 && y <= 58) || (y === 5 && x >= 5 && x <= 26)) idx = 8;
      else if ((x === 26 && y >= 5 && y <= 58) || (y === 58 && x >= 5 && x <= 26)) idx = 7;

      // Subtle snow-white top/bottom specular U-bracket glints
      if ((y === 7 && x >= 9 && x <= 22) || ((x === 9 || x === 22) && y >= 7 && y <= 9)) idx = 9;
      if ((y === 56 && x >= 9 && x <= 22) || ((x === 9 || x === 22) && y >= 54 && y <= 56)) idx = 9;

      return { rgb: C[clamp(idx, 0, 10)] };
    });

    // D. Tall Double-Beveled Monolithic Obsidian Armor Plate (32x64 -> 16x32 MC pixels)
    tile('armorPlateLong', (x, y) => {
      const gx = x >> 1, gy = y >> 1;
      let idx = 4;
      if (gx + gy <= 14) idx = 5;
      else if (gx + gy >= 34) idx = 3;

      if (gx === 0 || gy === 0) idx = 8;
      else if (gx === 15 || gy === 31) idx = 1;
      else if (gx === 1 || gy === 1) idx = 1;
      else if (gx === 14 || gy === 30) idx = 2;
      else if (gx === 2 || gx === 13 || gy === 2 || gy === 29) idx = 7;
      else if (gx === 3 || gx === 12 || gy === 3 || gy === 28) idx = 0;
      else if (gy === 15) idx = 0;
      else if (gy === 16) idx = 7;

      return { rgb: S[clamp(idx, 0, 9)] };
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
    const { texture, dataUrl } = generateRefinedMcLunarAtlas(texName);
    const bones = {};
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

    function saveBb(outDir, baseName, alsoWriteModTexture = false) {
      ensureDir(outDir);
      Canvas.updateAll();
      const bbContent = Codecs.project.compile();
      const bbPath = path.join(outDir, baseName + '.bbmodel');
      fs.writeFileSync(bbPath, bbContent, 'utf8');
      const pngBase64 = dataUrl.split(',')[1];
      fs.writeFileSync(path.join(outDir, baseName + '.png'), Buffer.from(pngBase64, 'base64'));
      if (alsoWriteModTexture) {
        ensureDir(path.join(ASSETS, 'textures/entity'));
        fs.writeFileSync(path.join(ASSETS, 'textures/entity', baseName + '.png'), Buffer.from(pngBase64, 'base64'));
      }
      return {
        bbmodel: bbPath,
        cubes: cubeCount,
        faces: faceCount,
        bones: Object.keys(bones).length,
        textureSize: [128, 128]
      };
    }

    return {
      bones, group, box, bar, tangentSlab, addAnimation, saveBb
    };
  }

  globalThis.CelestialMcRefined = {
    openOrCreateFreeTab,
    createMcBuilder,
    MODELING,
    ROOT
  };
})();
