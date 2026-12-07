(() => {
  const path = require('path');
  const { openOrCreateFreeTab, createMcBuilder } = globalThis.CelestialMcRefined;
  if (!openOrCreateFreeTab) throw new Error('Load celestial_mc_refined_lib.js first!');

  const OUT_DIR = globalThis.CelestialRefinedOutDir || 'C:/Users/123/.gemini/antigravity/brain/92500da1-522c-46fc-9a58-7dfee75f92c8/scratch/refined_preview';
  const WRITE_MOD_TEX = !!globalThis.CelestialRefinedWriteModTex;
  const summary = {};

  // =========================================================================
  // PHASE 1 — REFINED TECTONIC LUNAR BOULDER + 3 MONUMENTAL KITE-SHIELD LEGS
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial P1 (Refined)', 'celestial_champion_p1_refined', 128);
    const b = createMcBuilder('celestial_champion_p1');

    b.group('root', [0, 0, 0]);
    b.group('body_pivot', [0, 29.0, 0], 'root');
    b.group('sphere_core', [0, 29.0, 0], 'body_pivot');

    const SC = [0, 29.0, 0];

    // 1. Recessed Glowing-Fissure Tectonic Core safely inside outer rock plates (max corner < 11.4, ZERO poking!)
    b.box('boulder_core_a', 'sphere_core', SC, [14.8, 14.8, 14.8], 'lunarDark');
    b.box('boulder_core_b', 'sphere_core', SC, [11.4, 15.8, 11.4], 'coreVeinRock', [0, 45, 0], SC, { shade: false });
    b.box('boulder_core_c', 'sphere_core', SC, [15.8, 11.4, 11.4], 'coreVeinRock', [45, 0, 0], SC, { shade: false });
    b.box('boulder_core_d', 'sphere_core', SC, [11.4, 11.4, 15.8], 'coreVeinRock', [0, 0, 45], SC, { shade: false });

    // 2. Sculpted Multi-Tier Cracked Meteorite Tectonic Plates (centered at Y=29.0, outer R~14.4 — zero roll wobble!)
    // Crown summit plates with iconic DST stepped jagged fracture split across the top
    b.tangentSlab('plate_crown_l',  'sphere_core', SC, 12.2, -138, 19, 11.4, 10.8, 3.8, 'moonRockLight',   { rollDeg: -8 });
    b.tangentSlab('plate_crown_r',  'sphere_core', SC, 12.4,   28, 20, 12.0, 11.4, 4.0, 'moonRockBoulder', { rollDeg:  6 });
    b.tangentSlab('plate_crown_b',  'sphere_core', SC, 12.1,  112, 24, 10.2,  9.6, 3.6, 'moonRockCracked', { rollDeg:  4 });
    // Crown stepped mineral ridge cap ledges for crisp rocky meteorite silhouette
    b.tangentSlab('ridge_crown_fl', 'sphere_core', SC, 13.5, -130, 26,  6.2,  5.2, 2.0, 'moonRockLight',   { rollDeg: -14 });
    b.tangentSlab('ridge_crown_fr', 'sphere_core', SC, 13.7,   18, 24,  6.8,  5.6, 2.2, 'moonRockCracked', { rollDeg:  11 });

    // Upper-mid tectonic belt (6 varied organic overlapping moonstone slabs)
    b.tangentSlab('plate_up_fl', 'sphere_core', SC, 12.2, -142, 54, 11.4, 10.8, 4.0, 'moonRockBoulder', { rollDeg:  5 });
    b.tangentSlab('plate_up_f',  'sphere_core', SC, 12.4,  -84, 52, 10.6, 10.2, 3.8, 'moonRockCracked', { rollDeg: -7 });
    b.tangentSlab('plate_up_fr', 'sphere_core', SC, 12.5,  -30, 54, 11.8, 10.8, 4.0, 'moonRockLight',   { rollDeg: -4 });
    b.tangentSlab('plate_up_r',  'sphere_core', SC, 12.2,   32, 56, 11.2, 10.6, 3.8, 'moonRock',        { rollDeg:  4 });
    b.tangentSlab('plate_up_br', 'sphere_core', SC, 12.3,   94, 54, 11.6, 10.8, 4.0, 'moonRockBoulder', { rollDeg: -5 });
    b.tangentSlab('plate_up_bl', 'sphere_core', SC, 12.2,  156, 56, 11.4, 10.6, 3.8, 'moonRockCracked', { rollDeg:  6 });

    // Equatorial heavy protruding fracture armor slabs (layered bevel relief!)
    b.tangentSlab('plate_eq_f',  'sphere_core', SC, 12.0,  -78, 88, 10.8,  9.4, 3.8, 'moonRock',        { rollDeg: -6 });
    b.tangentSlab('plate_eq_fr', 'sphere_core', SC, 12.1,  -16, 86, 10.6,  9.6, 3.8, 'moonRockCracked', { rollDeg:  5 });
    b.tangentSlab('plate_eq_br', 'sphere_core', SC, 12.0,   54, 88, 11.0,  9.4, 3.8, 'moonRock',        { rollDeg: -4 });
    b.tangentSlab('plate_eq_b',  'sphere_core', SC, 12.1,  122, 86, 11.2,  9.6, 3.8, 'moonRockBoulder', { rollDeg:  6 });
    b.tangentSlab('plate_eq_fl', 'sphere_core', SC, 12.0, -148, 88, 10.8,  9.4, 3.8, 'moonRockCracked', { rollDeg: -5 });

    // Stepped bevel stone brow chips perched cleanly on equatorial slabs
    b.tangentSlab('chip_eq_1', 'sphere_core', SC, 13.7,  -46, 62, 5.4, 4.8, 1.8, 'moonRockLight', { rollDeg: 18 });
    b.tangentSlab('chip_eq_2', 'sphere_core', SC, 13.6,   72, 66, 5.6, 4.6, 1.8, 'moonRock',      { rollDeg: -14 });
    b.tangentSlab('chip_eq_3', 'sphere_core', SC, 13.6, -166, 64, 5.2, 4.8, 1.8, 'moonRockLight', { rollDeg: 12 });

    // Lower cradle plates + sculpted bottom keystone
    b.tangentSlab('plate_lo_fl', 'sphere_core', SC, 12.0, -146, 114, 11.0, 10.2, 3.8, 'moonRockDark', { rollDeg: -4 });
    b.tangentSlab('plate_lo_fr', 'sphere_core', SC, 12.0,  -22, 112, 11.2, 10.2, 3.8, 'moonRock',     { rollDeg:  4 });
    b.tangentSlab('plate_lo_r',  'sphere_core', SC, 11.9,   46, 116, 11.0, 10.0, 3.8, 'moonRockDark', { rollDeg: -3 });
    b.tangentSlab('plate_lo_b',  'sphere_core', SC, 11.9,  112, 114, 11.4, 10.0, 3.8, 'moonRockDark', { rollDeg:  3 });
    b.tangentSlab('plate_lo_l',  'sphere_core', SC, 11.9,  176, 116, 11.0, 10.0, 3.8, 'moonRockDark', { rollDeg: -3 });
    b.box('plate_bottom_a', 'sphere_core', [0, 17.2, 0], [12.4, 3.6, 12.4], 'moonRockDark', [0, 45, 0]);
    b.box('plate_bottom_b', 'sphere_core', [0, 15.8, 0], [ 7.6, 2.4,  7.6], 'armorCarvedBand', [0, 0, 0]);

    // 3. THREE MONUMENTAL SCULPTED KITE-SHIELD LEGS (0°, +120°, -120°, exact DST Reference 1 proportions!)
    function buildRefinedKiteLeg(idx, angleDeg) {
      const anchorName = 'leg_anchor_' + idx;
      const legName = 'leg_' + idx;
      b.group(anchorName, [0, 29.0, 0], 'body_pivot', [0, angleDeg, 0]);
      const P = [0, 22.8, -17.8];
      b.group(legName, P, anchorName);

      // A. Armored Ball-Socket Hip Joint Strut & Collar Cuff bridging cleanly from boulder to shield
      b.box('hip_collar_' + idx, legName, [0, 24.8, -11.4], [8.8, 8.4, 4.4], 'stoneJointCore', [14, 0, 0]);
      b.box('hip_strut_'  + idx, legName, [0, 24.2, -14.6], [6.8, 6.8, 6.2], 'armorRiveted',   [12, 0, 0]);
      b.box('hip_brace_'  + idx, legName, [0, 21.0, -15.6], [5.4, 5.2, 5.4], 'moonRockDark',   [22, 0, 0]);

      // B. Smoothly Tapered 6-Tier Monumental Kite-Shield Core Blade (ONE seamless continuous vertical rune blade!)
      b.box('shield_t1_' + idx, legName, [0, 24.2, -19.2], [23.8, 5.8, 5.6], 'shieldTop',  [8, 0, 0]);
      b.box('shield_t2_' + idx, legName, [0, 19.4, -20.0], [21.0, 5.8, 5.4], 'shieldTrim', [8, 0, 0], null, {
        faceUVs: { north: [0.25, 64.25, 31.75, 80.0], south: [0.25, 64.25, 31.75, 80.0] }
      });
      b.box('shield_t3_' + idx, legName, [0, 14.6, -20.8], [16.2, 5.8, 5.2], 'shieldTrim', [8, 0, 0], null, {
        faceUVs: { north: [2.5, 80.0, 29.5, 96.0], south: [2.5, 80.0, 29.5, 96.0] }
      });
      b.box('shield_t4_' + idx, legName, [0,  9.8, -21.6], [11.4, 5.8, 4.8], 'shieldTrim', [8, 0, 0], null, {
        faceUVs: { north: [5.0, 96.0, 27.0, 112.0], south: [5.0, 96.0, 27.0, 112.0] }
      });
      b.box('shield_t5_' + idx, legName, [0,  5.2, -22.3], [ 7.0, 5.4, 4.4], 'shieldTrim', [8, 0, 0], null, {
        faceUVs: { north: [7.5, 112.0, 24.5, 127.75], south: [7.5, 112.0, 24.5, 127.75] }
      });
      b.box('shield_t6_' + idx, legName, [0,  1.8, -22.9], [ 3.6, 3.8, 3.6], 'armorRiveted', [8, 0, 0]);

      // C. Sculpted Raised Outer Bevel Armor Flanks + Deeply Fluted Side Cheek Plates (Front/Side depth!)
      for (const s of [-1, 1]) {
        const sd = s < 0 ? 'l' : 'r';
        b.box('shield_wing_hi_' + idx + '_' + sd, legName, [s * 11.7, 22.8, -19.6], [3.5, 7.2, 5.0], 'shieldBevelWing', [8, s * 14, s * -16]);
        b.box('shield_wing_md_' + idx + '_' + sd, legName, [s *  8.8, 16.6, -20.6], [3.1, 8.4, 4.6], 'shieldFlute',     [8, s * 12, s * -22]);
        b.box('shield_wing_lo_' + idx + '_' + sd, legName, [s *  4.3,  9.8, -21.8], [2.4, 7.6, 3.8], 'armorPlateLong',  [8, s * 10, s * -19]);
        b.box('shield_face_rib_' + idx + '_' + sd, legName, [s * 4.4, 13.4, -22.6], [1.6, 9.6, 1.0], 'shieldTrim',     [8, 0, s * -16]);
      }

      // D. Rear Sculpted Fluted Stone Spine Keel (makes back view look just as badass as front!)
      b.box('shield_keel_hi_' + idx, legName, [0, 19.6, -16.8], [13.2, 11.4, 4.2], 'shieldFlute',    [8, 0, 0]);
      b.box('shield_keel_md_' + idx, legName, [0, 11.4, -18.4], [ 8.2, 10.2, 4.0], 'armorPlateLong', [8, 0, 0]);
      b.box('shield_keel_lo_' + idx, legName, [0,  4.8, -20.0], [ 4.4,  7.2, 3.4], 'moonRockDark',   [8, 0, 0]);

      // E. Crowned Stepped Notched Shoulder Crest Armor (iconic DST stepped shield crest!)
      b.box('shield_cap_mid_'  + idx, legName, [0, 28.2, -18.2], [ 9.4, 3.2, 4.8], 'armorCarvedBand', [12, 0, 0]);
      b.box('shield_cap_peak_' + idx, legName, [0, 30.0, -18.4], [ 4.8, 2.2, 3.6], 'moonRockLight',   [12, 0, 0]);
      for (const s of [-1, 1]) {
        const sd = s < 0 ? 'l' : 'r';
        b.box('shield_cap_w1_' + idx + '_' + sd, legName, [s * 8.2, 26.8, -19.0], [7.6, 2.8, 4.2], 'shieldTop',  [10, s * 10, s * -16]);
        b.box('shield_cap_w2_' + idx + '_' + sd, legName, [s * 12.2, 25.0, -18.8], [3.6, 2.6, 3.6], 'shieldTrim', [10, s * 18, s * -32]);
      }

      // F. Proud Sculpted Double-Bevel Diamond Medallion + Sleek Vertical Frosted-Crystal Slit Core!
      b.box('diam_back_'   + idx, legName, [0, 22.8, -22.2], [8.4, 8.4, 1.8], 'clampArmor', [8, 0, 45]);
      b.box('diam_bezel_'  + idx, legName, [0, 22.8, -22.9], [6.4, 6.4, 1.5], 'diamondBoss', [8, 0, 45]);
      b.box('diam_recess_' + idx, legName, [0, 22.8, -23.5], [2.4, 5.2, 1.0], 'lunarDark',   [8, 0,  0]);
      b.box('diam_heart_'  + idx, legName, [0, 22.8, -23.9], [1.4, 4.0, 1.0], 'moonglassBright', [8, 0, 0], null, { shade: false });

      // Crisp sculpted flush radiating bevel wedges fanning cleanly from diamond into upper shield shoulders
      const hub = [0, 22.8, -22.2];
      const ribs = [
        { end: [ 0.0, 28.0, -19.8], w: 2.0, d: 1.2, mat: 'moonRockLight' },
        { end: [ -9.6, 24.2, -21.2], w: 1.8, d: 1.2, mat: 'shieldTrim' },
        { end: [  9.6, 24.2, -21.2], w: 1.8, d: 1.2, mat: 'shieldTrim' },
        { end: [ -7.6, 19.8, -21.9], w: 1.6, d: 1.0, mat: 'shieldBevelWing' },
        { end: [  7.6, 19.8, -21.9], w: 1.6, d: 1.0, mat: 'shieldBevelWing' }
      ];
      ribs.forEach((rb, ri) => {
        b.bar('shield_rib_' + idx + '_' + ri, legName, hub, rb.end, rb.w, rb.d, rb.mat);
      });
    }

    buildRefinedKiteLeg(0, 0);
    buildRefinedKiteLeg(1, 120);
    buildRefinedKiteLeg(2, -120);

    // 4. Phase 1 Canonical Animations (100% preserved including fixed forward roll spin!)
    b.addAnimation('idle', 2.4, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, -1.0, 0] }, { t: 2.4, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 6, 0] }, { t: 2.4, v: [0, 0, 0] }]
      },
      sphere_core: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [4, 10, -3] }, { t: 2.4, v: [0, 0, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] }
    });
    b.addAnimation('walk', 1.2, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [0, 2.0, 0] }, { t: 0.6, v: [0, 0, 0] }, { t: 0.9, v: [0, 2.0, 0] }, { t: 1.2, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 12, 0] }, { t: 1.2, v: [0, 0, 0] }]
      },
      leg_0: { rotation: [{ t: 0, v: [-12, 0, 0] }, { t: 0.4, v: [16, 0, 0] }, { t: 0.8, v: [-4, 0, 0] }, { t: 1.2, v: [-12, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [12, 0, 0] }, { t: 0.4, v: [-12, 0, 0] }, { t: 0.8, v: [16, 0, 0] }, { t: 1.2, v: [12, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [4, 0, 0] }, { t: 0.4, v: [14, 0, 0] }, { t: 0.8, v: [-14, 0, 0] }, { t: 1.2, v: [4, 0, 0] }] }
    });
    b.addAnimation('roll_windup', 0.9, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.9, v: [0, -13, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.9, v: [-48, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.9, v: [-48, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.9, v: [-48, 0, 0] }] }
    });
    b.addAnimation('roll', 0.8, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, -13, 0] }, { t: 0.8, v: [0, -13, 0] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.2, v: [-90, 0, 0] }, { t: 0.4, v: [-180, 0, 0] }, { t: 0.6, v: [-270, 0, 0] }, { t: 0.8, v: [-360, 0, 0] }]
      },
      leg_0: { rotation: [{ t: 0, v: [-48, 0, 0] }, { t: 0.8, v: [-48, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-48, 0, 0] }, { t: 0.8, v: [-48, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-48, 0, 0] }, { t: 0.8, v: [-48, 0, 0] }] }
    });
    b.addAnimation('roll_slam', 0.8, false, {
      body_pivot: { position: [{ t: 0, v: [0, 8, 0] }, { t: 0.25, v: [0, -4, 0] }, { t: 0.8, v: [0, 0, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-36, 0, 0] }, { t: 0.25, v: [22, 0, 0] }, { t: 0.8, v: [0, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-36, 0, 0] }, { t: 0.25, v: [22, 0, 0] }, { t: 0.8, v: [0, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-36, 0, 0] }, { t: 0.25, v: [22, 0, 0] }, { t: 0.8, v: [0, 0, 0] }] }
    });
    b.addAnimation('tantrum', 1.8, true, {
      body_pivot: {
        position: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.3, v: [0, 10, 0] }, { t: 0.6, v: [0, -2.5, 0] }, { t: 0.9, v: [0, 10, 0] }, { t: 1.2, v: [0, -2.5, 0] }, { t: 1.5, v: [0, 10, 0] }, { t: 1.8, v: [0, 0, 0] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.6, v: [0, 120, 0] }, { t: 1.2, v: [0, 240, 0] }, { t: 1.8, v: [0, 360, 0] }]
      },
      leg_0: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.3, v: [24, 0, 0] }, { t: 0.6, v: [-10, 0, 0] }, { t: 0.9, v: [24, 0, 0] }, { t: 1.2, v: [-10, 0, 0] }, { t: 1.5, v: [24, 0, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      leg_1: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.3, v: [24, 0, 0] }, { t: 0.6, v: [-10, 0, 0] }, { t: 0.9, v: [24, 0, 0] }, { t: 1.2, v: [-10, 0, 0] }, { t: 1.5, v: [24, 0, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      leg_2: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.3, v: [24, 0, 0] }, { t: 0.6, v: [-10, 0, 0] }, { t: 0.9, v: [24, 0, 0] }, { t: 1.2, v: [-10, 0, 0] }, { t: 1.5, v: [24, 0, 0] }, { t: 1.8, v: [0, 0, 0] }] }
    });
    b.addAnimation('shield', 1.6, true, {
      body_pivot: { position: [{ t: 0, v: [0, -8, 0] }, { t: 0.8, v: [0, -9.5, 0] }, { t: 1.6, v: [0, -8, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-36, 0, 0] }, { t: 0.8, v: [-40, 0, 0] }, { t: 1.6, v: [-36, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-36, 0, 0] }, { t: 0.8, v: [-40, 0, 0] }, { t: 1.6, v: [-36, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-36, 0, 0] }, { t: 0.8, v: [-40, 0, 0] }, { t: 1.6, v: [-36, 0, 0] }] }
    });
    b.addAnimation('spawn', 1.8, false, {
      body_pivot: { position: [{ t: 0, v: [0, -40, 0] }, { t: 1.1, v: [0, 5, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-55, 0, 0] }, { t: 1.1, v: [18, 0, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-55, 0, 0] }, { t: 1.1, v: [18, 0, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-55, 0, 0] }, { t: 1.1, v: [18, 0, 0] }, { t: 1.8, v: [0, 0, 0] }] }
    });
    b.addAnimation('phase_break', 1.8, false, {
      body_pivot: {
        position: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.4, v: [0, -2, 0] }, { t: 0.9, v: [0, 6, 0] }, { t: 1.4, v: [0, 10, 0] }, { t: 1.8, v: [0, 11, 0] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.35, v: [6, 14, -6] }, { t: 0.70, v: [-8, -18, 8] }, { t: 1.05, v: [10, 22, -10] }, { t: 1.40, v: [-9, -16, 9] }, { t: 1.80, v: [0, 0, 0] }],
        scale: [{ t: 0.0, v: [1, 1, 1] }, { t: 1.3, v: [1.06, 1.06, 1.06] }, { t: 1.8, v: [1.14, 1.14, 1.14] }]
      },
      leg_0: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.5, v: [-18, 0, 0] }, { t: 1.3, v: [28, 0, 0] }, { t: 1.8, v: [48, 0, 0] }] },
      leg_1: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.5, v: [-18, 0, 0] }, { t: 1.3, v: [28, 0, 0] }, { t: 1.8, v: [48, 0, 0] }] },
      leg_2: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.5, v: [-18, 0, 0] }, { t: 1.3, v: [28, 0, 0] }, { t: 1.8, v: [48, 0, 0] }] }
    });

    summary.p1 = b.saveBb(OUT_DIR, 'celestial_champion_p1', WRITE_MOD_TEX);
  }

  // =========================================================================
  // PHASE 2 — REFINED SHATTERED CARAPACE + LUMINOUS CORE + SCULPTED KEYHOLE CROWN + 3 BLADE LEGS
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial P2 (Refined)', 'celestial_champion_p2_refined', 128);
    const b = createMcBuilder('celestial_champion_p2');

    b.group('root', [0, 0, 0]);
    b.group('body_pivot', [0, 38, 0], 'root');
    b.group('core_orb', [0, 38.5, 0], 'body_pivot');
    b.group('shell_cage', [0, 38.5, 0], 'body_pivot');
    b.group('head_collar', [0, 55.5, 0], 'body_pivot');

    const CC = [0, 38.5, 0];

    // 1. Multi-Faceted Incandescent Celestial Core (safely inside outer shell radius — ZERO corner poke!)
    b.box('core_heart_a', 'core_orb', CC, [16.8, 18.2, 16.8], 'lunarCoreWhite', [0,  0,  0], CC, { shade: false });
    b.box('core_heart_b', 'core_orb', CC, [14.6, 15.8, 14.6], 'lunarCoreWhite', [0, 45,  0], CC, { shade: false });
    b.box('core_heart_c', 'core_orb', CC, [12.6, 21.4, 12.6], 'lunarCoreWhite', [0, 45,  0], CC, { shade: false });
    b.box('core_heart_d', 'core_orb', CC, [17.4, 11.6, 11.6], 'lunarCoreWhite', [45, 0,  0], CC, { shade: false });
    b.box('core_aura_a',  'core_orb', CC, [20.2, 21.8, 20.2], 'lunarCoreCyan',  [0,  0,  0], CC, { shade: false });
    b.box('core_aura_b',  'core_orb', CC, [18.2, 19.2, 18.2], 'coreHullCyan',   [0, 45,  0], CC, { shade: false });

    // 2. Thick Dramatic Shattered Moon-Rock Carapace Cage with Glowing Inner Fracture Edges!
    // 3 Asymmetric Broken Arch Pillars (-154°, -26°, +90°) framing a WIDE blazing front belly core window!
    // Pillar A (Front-Left)
    b.tangentSlab('cage_pA_top',   'shell_cage', CC, 16.0, -144,  42, 13.0, 11.0, 4.6, 'moonRockCracked', { rollDeg:  14 });
    b.tangentSlab('cage_pA_top_r', 'shell_cage', CC, 17.8, -148,  45,  7.2,  6.0, 2.2, 'moonRockLight',   { rollDeg:  16 });
    b.tangentSlab('cage_pA_mid',   'shell_cage', CC, 16.4, -160,  80, 12.4, 13.2, 4.8, 'moonRockBoulder', { rollDeg:   8 });
    b.tangentSlab('cage_pA_vein',  'shell_cage', CC, 14.9, -146,  82,  6.4, 10.2, 2.4, 'coreVeinRock',    { rollDeg:  12, shade: false });
    b.tangentSlab('cage_pA_low',   'shell_cage', CC, 16.1, -140, 120, 12.2, 11.0, 4.6, 'armorRiveted',    { rollDeg: -14 });

    // Pillar B (Front-Right, subtly distinct fracture line & layered outer armor ridge!)
    b.tangentSlab('cage_pB_top',   'shell_cage', CC, 16.1,  -34,  46, 12.4, 11.4, 4.6, 'moonRockBoulder', { rollDeg: -16 });
    b.tangentSlab('cage_pB_top_r', 'shell_cage', CC, 17.9,  -30,  48,  6.8,  6.2, 2.2, 'moonRockLight',   { rollDeg: -12 });
    b.tangentSlab('cage_pB_mid',   'shell_cage', CC, 16.5,  -18,  86, 12.8, 12.2, 4.8, 'moonRockCracked', { rollDeg:  -6 });
    b.tangentSlab('cage_pB_vein',  'shell_cage', CC, 15.0,  -32,  86,  6.2, 10.0, 2.4, 'coreVeinRock',    { rollDeg: -10, shade: false });
    b.tangentSlab('cage_pB_low',   'shell_cage', CC, 16.2,  -42, 124, 11.8, 10.6, 4.6, 'armorRiveted',    { rollDeg:  18 });

    // Pillar C (Rear, armored split spine leaking subtle core glow out the back too!)
    b.tangentSlab('cage_pC_top',   'shell_cage', CC, 16.0,   84,  40, 13.4, 10.8, 4.6, 'moonRockCracked', { rollDeg:   9 });
    b.tangentSlab('cage_pC_top_r', 'shell_cage', CC, 17.8,   90,  44,  7.6,  6.0, 2.2, 'armorCarvedBand', { rollDeg:   4 });
    b.tangentSlab('cage_pC_mid',   'shell_cage', CC, 16.4,  100,  82, 12.2, 12.6, 4.8, 'moonRock',        { rollDeg: -11 });
    b.tangentSlab('cage_pC_vein',  'shell_cage', CC, 14.8,   88,  84,  6.8, 10.4, 2.4, 'coreVeinRock',    { rollDeg:   8, shade: false });
    b.tangentSlab('cage_pC_low',   'shell_cage', CC, 15.9,   78, 122, 12.6, 11.0, 4.6, 'moonRockDark',    { rollDeg:  12 });

    // Sculpted Lower Basin Cradle + Prominent Front Broken Chin Tooth (exact DST P2 Reference 2!)
    b.tangentSlab('cage_bot_f',  'shell_cage', CC, 15.8,  -90, 146, 13.4, 10.6, 4.6, 'moonRockCracked', { rollDeg:   3 });
    b.tangentSlab('cage_bot_br', 'shell_cage', CC, 15.6,   28, 150, 12.0,  9.8, 4.4, 'moonRockDark',    { rollDeg:  -8 });
    b.tangentSlab('cage_bot_bl', 'shell_cage', CC, 15.6,  150, 148, 12.4, 10.0, 4.4, 'moonRockDark',    { rollDeg:  10 });
    // Iconic upward jagged front broken rock prow jutting into bottom of front core window!
    b.box('cage_front_prow_a', 'shell_cage', [0.0, 27.6, -15.4], [6.6, 7.6, 3.8], 'moonRockBoulder', [16, 0, 45]);
    b.box('cage_front_prow_b', 'shell_cage', [0.0, 31.8, -16.0], [3.6, 4.8, 2.8], 'moonRockLight',   [12, 0, 45]);

    // Organic jagged overhanging fracture teeth encroaching into the 3 glowing openings
    b.box('cage_tooth_fl_a', 'shell_cage', [ -7.4, 48.6, -14.4], [4.6, 6.8, 3.2], 'moonRockCracked', [-20, -16, -24]);
    b.box('cage_tooth_fl_b', 'shell_cage', [ -5.8, 45.2, -15.4], [2.8, 4.2, 2.4], 'moonRockLight',   [-16, -12, -18]);
    b.box('cage_tooth_fr_a', 'shell_cage', [  6.8, 49.4, -14.2], [4.2, 5.8, 3.0], 'moonRockBoulder', [-18,  14,  20]);
    b.box('cage_tooth_fr_b', 'shell_cage', [  5.4, 46.2, -15.2], [2.6, 3.8, 2.2], 'moonRockLight',   [-14,  10,  16]);
    b.box('cage_tooth_br',   'shell_cage', [ 13.4, 48.0,   7.4], [4.4, 6.2, 3.0], 'moonRock',        [ 16, -55, -20]);
    b.box('cage_tooth_bl',   'shell_cage', [-13.0, 49.2,   8.2], [4.2, 5.8, 3.0], 'moonRockCracked', [ 18,  52,  22]);

    // Sculpted Twin V-Wing Crystalline Shoulder Crests rising cleanly from dark stone sockets!
    for (const s of [-1, 1]) {
      const sd = s < 0 ? 'l' : 'r';
      b.box('crest_socket_' + sd, 'shell_cage', [s *  9.8, 52.8, -1.6], [6.8, 4.8, 5.4], 'crystalRoot',     [0, 0, s * -16]);
      b.bar('crest_c1_'     + sd, 'shell_cage', [s * 10.6, 53.6, -1.6], [s * 15.6, 56.4, -0.8], 4.8, 4.6, 'moonglassDark',   { shade: false });
      b.bar('crest_c2_'     + sd, 'shell_cage', [s * 14.4, 55.6, -1.0], [s * 18.8, 59.4, -0.2], 3.8, 3.6, 'hornFacetStrip',  { shade: false });
      b.bar('crest_c3_'     + sd, 'shell_cage', [s * 17.8, 58.6, -0.3], [s * 21.4, 62.6,  0.2], 2.4, 2.4, 'moonglassBright', { shade: false });
      // Inner secondary upward crystal shard flanking the neck
      b.bar('crest_sub_'    + sd, 'shell_cage', [s * 11.4, 54.4, -2.0], [s * 13.2, 59.6, -1.6], 2.6, 2.6, 'moonglassRidge',  { shade: false });
    }

    // 3. ICONIC SCULPTED KEYHOLE HEAD FINIAL (Hourglass Bell Monument + Hollow 45° Diamond Aperture + 4 Crystal Studs!)
    b.box('kh_collar_rim',  'head_collar', [0, 55.4, 0], [16.6, 3.6, 11.4], 'armorCarvedBand');
    b.box('kh_ped_base',    'head_collar', [0, 58.2, 0], [13.8, 3.8,  9.6], 'keyholeStone');
    b.box('kh_ped_neck',    'head_collar', [0, 61.6, 0], [ 9.4, 4.0,  7.8], 'armorRiveted');
    // Proud carved front prow diamond shielding the throat
    b.box('kh_front_beak_a', 'head_collar', [0, 55.0, -5.8], [6.4, 6.4, 2.6], 'diamondBoss',   [12, 0, 45]);
    b.box('kh_front_beak_b', 'head_collar', [0, 55.0, -6.7], [3.2, 3.2, 1.4], 'moonRockLight', [12, 0, 45]);
    // Sculpted rear pedestal buttress rib (stays strictly below keyhole eye opening!)
    b.box('kh_rear_spine',   'head_collar', [0, 58.6,  4.8], [5.2, 5.8, 2.4], 'shieldFlute');

    // Hollow 45-degree Diamond Keyhole Halo Arch (centered at cy = 69.2, clean open eye front & back!)
    const cy = 69.2;
    b.box('kh_bar_ul', 'head_collar', [-4.3, cy + 4.1, 0], [9.8, 4.4, 7.00], 'keyholeArch',  [0, 0,  42]);
    b.box('kh_bar_ur', 'head_collar', [ 4.3, cy + 4.1, 0], [9.8, 4.4, 6.84], 'keyholeArch',  [0, 0, -42]);
    b.box('kh_bar_ll', 'head_collar', [-4.3, cy - 4.1, 0], [9.8, 4.4, 6.68], 'keyholeStone', [0, 0, -42]);
    b.box('kh_bar_lr', 'head_collar', [ 4.3, cy - 4.1, 0], [9.8, 4.4, 6.52], 'keyholeStone', [0, 0,  42]);
    // Outer raised beveled face rims framing the hollow diamond aperture cleanly with zero inner-corner overlap!
    b.box('kh_rim_ul', 'head_collar', [-4.3, cy + 4.1, 0], [7.2, 2.0, 7.64], 'moonRockLight', [0, 0,  42]);
    b.box('kh_rim_ur', 'head_collar', [ 4.3, cy + 4.1, 0], [7.2, 2.0, 7.48], 'moonRockLight', [0, 0, -42]);
    b.box('kh_rim_ll', 'head_collar', [-4.3, cy - 4.1, 0], [7.2, 2.0, 7.32], 'shieldTrim',    [0, 0, -42]);
    b.box('kh_rim_lr', 'head_collar', [ 4.3, cy - 4.1, 0], [7.2, 2.0, 7.16], 'shieldTrim',    [0, 0,  42]);

    for (const s of [-1, 1]) {
      const sd = s < 0 ? 'l' : 'r';
      b.box('kh_cheek_' + sd, 'head_collar', [s * 6.4, cy, 0], [3.8, 6.8, 6.20], 'armorRiveted');
      b.box('kh_waist_' + sd, 'head_collar', [s * 4.2, 62.8, 0], [3.8, 4.6, 6.32], 'moonRockCracked', [0, 0, s * -14]);

      // Lateral 3-tier crystal crown prism with dark stone socket collar
      b.box('kh_sock_side_' + sd, 'head_collar', [s * 8.2, cy + 0.2, 0], [2.4, 4.2, 4.2], 'stoneJointCore');
      b.bar('kh_cr_side_a_' + sd, 'head_collar', [s * 8.6, cy + 0.2, 0], [s * 12.2, cy + 0.2, 0], 3.6, 3.6, 'moonglass',        { shade: false });
      b.bar('kh_cr_side_b_' + sd, 'head_collar', [s * 11.4, cy + 0.2, 0], [s * 14.8, cy + 0.2, 0], 2.5, 2.5, 'moonglassBright',  { shade: false });
      b.bar('kh_cr_side_c_' + sd, 'head_collar', [s * 14.0, cy + 0.2, 0], [s * 16.4, cy + 0.2, 0], 1.5, 1.5, 'moonglassDiamond', { shade: false });

      // Upper-angled 3-tier crystal crown prism with dark stone socket collar
      b.box('kh_sock_top_' + sd, 'head_collar', [s * 4.4, cy + 6.4, 0], [3.8, 2.4, 4.0], 'stoneJointCore', [0, 0, s * -28]);
      b.bar('kh_cr_top_a_' + sd, 'head_collar', [s * 4.4, cy + 6.4, 0], [s * 6.8, cy + 10.6, 0], 3.4, 3.4, 'moonglass',        { shade: false });
      b.bar('kh_cr_top_b_' + sd, 'head_collar', [s * 6.2, cy + 9.6, 0], [s * 8.2, cy + 13.4, 0], 2.4, 2.4, 'moonglassBright',  { shade: false });
      b.bar('kh_cr_top_c_' + sd, 'head_collar', [s * 7.8, cy + 12.4, 0], [s * 9.2, cy + 15.2, 0], 1.4, 1.4, 'moonglassDiamond', { shade: false });
    }
    // Top seamless keystone capstone sealing the arch joint + luminous crest gem!
    b.box('kh_top_tooth', 'head_collar', [0, cy + 7.4, 0], [4.6, 4.6, 7.72], 'moonRockLight', [0, 0, 45]);
    b.box('kh_top_gem',   'head_collar', [0, cy + 7.4, -3.7], [2.0, 2.0, 1.2], 'runeGlow', [0, 0, 45], null, { shade: false });

    // 4. THREE IDENTICAL 120° RADIAL ARMORED-PAULDRON + LAYERED GLACIAL CRYSTAL-BLADE LEGS
    function buildRefinedP2BladeLeg(anchorName, boneName, angleDeg) {
      b.group(anchorName, [0, 30, 0], 'body_pivot', [0, angleDeg, 0]);
      const FO = [0, 26.5, -21.2];
      b.group(boneName, FO, anchorName);

      // A. Sculpted Heavy Curved Armored Elbow Pauldron & Swept-Up Obsidian Spur (DST P2 Reference!)
      b.box('p2_hip_link_'  + boneName, boneName, [0, 26.2, -16.8], [6.6, 6.4, 5.4], 'stoneJointCore', [-8, 0, 0]);
      b.box('p2_pauld_lo_'  + boneName, boneName, [0, 25.0, -20.6], [10.4, 8.8, 9.6], 'armorRiveted',  [-14, 0, 0]);
      b.box('p2_pauld_rim_' + boneName, boneName, [0, 21.8, -21.2], [11.2, 2.8, 10.2], 'armorCarvedBand', [-14, 0, 0]);
      b.box('p2_pauld_hi_'  + boneName, boneName, [0, 31.2, -22.2], [ 8.2, 7.2,  7.4], 'moonRockCracked', [-10, 0, 0]);
      // Raised outer double-bevel diamond shield plate + sleek vertical frosted-crystal slit core!
      b.box('p2_pauld_cap_'    + boneName, boneName, [0, 26.0, -25.6], [ 6.8, 6.8,  2.0], 'diamondBoss',     [-14, 0, 45]);
      b.box('p2_pauld_recess_' + boneName, boneName, [0, 26.0, -26.3], [ 2.2, 4.4,  1.0], 'lunarDark',       [-14, 0,  0]);
      b.box('p2_pauld_gem_'    + boneName, boneName, [0, 26.0, -26.7], [ 1.3, 3.4,  1.0], 'moonglassBright', [-14, 0,  0], null, { shade: false });
      // Sculpted compact curved obsidian shoulder spur (keeps glowing belly core window wide open!)
      b.box('p2_spur_a_' + boneName, boneName, [0, 34.8, -23.0], [5.2, 4.6, 4.8], 'shieldTrim',    [-12, 0, 0]);
      b.box('p2_spur_b_' + boneName, boneName, [0, 38.2, -23.6], [3.0, 3.6, 3.0], 'moonRockLight', [-10, 0, 0]);

      // B. Thick 5-Tier Layered Glacial Moonglass Crystal Blade-Pillar descending cleanly to Y=0!
      b.bar('p2_blade_1_' + boneName, boneName, [0, 23.8, -20.8], [0, 17.4, -21.4], 8.8, 8.4, 'moonglassDark',    { shade: false });
      b.bar('p2_blade_2_' + boneName, boneName, [0, 18.8, -21.4], [0, 12.2, -20.8], 7.4, 7.2, 'hornFacetStrip',   { shade: false });
      b.bar('p2_blade_3_' + boneName, boneName, [0, 13.6, -21.0], [0,  7.6, -19.8], 5.8, 5.6, 'moonglass',        { shade: false });
      b.bar('p2_blade_4_' + boneName, boneName, [0,  8.8, -20.0], [0,  3.6, -18.8], 4.2, 4.0, 'moonglassRidge',   { shade: false });
      b.bar('p2_blade_5_' + boneName, boneName, [0,  4.6, -19.0], [0,  0.2, -17.6], 2.5, 2.5, 'moonglassBright',  { shade: false });

      // C. Sculpted Front Cutting Crystal Ridge, Rear Spine Buttress & Twin Flanking Prism Facets
      b.bar('p2_edge_out_' + boneName, boneName, [0, 21.4, -23.8], [0,  9.6, -23.2], 4.2, 3.4, 'moonglassBright',  { shade: false });
      b.bar('p2_edge_in_'  + boneName, boneName, [0, 19.2, -18.0], [0,  8.0, -17.2], 4.0, 3.2, 'moonglassRidge',   { shade: false });
      for (const s of [-1, 1]) {
        const sd = s < 0 ? 'l' : 'r';
        b.bar('p2_flank_' + boneName + '_' + sd, boneName,
          [s * 4.4, 21.0, -21.0], [s * 2.6, 11.4, -20.4],
          2.6, 3.8, 'hornFacetStrip', { shade: false });
      }
    }

    buildRefinedP2BladeLeg('blade_anchor_0', 'blade_center',    0);
    buildRefinedP2BladeLeg('blade_anchor_1', 'blade_left',    120);
    buildRefinedP2BladeLeg('blade_anchor_2', 'blade_right',  -120);

    // 5. Phase 2 Canonical Animations (all 9 clips preserved identically!)
    b.addAnimation('idle', 2.4, true, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 3.2, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      core_orb: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.6, v: [0, 90, 0] }, { t: 1.2, v: [0, 180, 0] }, { t: 1.8, v: [0, 270, 0] }, { t: 2.4, v: [0, 360, 0] }] },
      head_collar: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 1.4, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      blade_center: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [5, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [5, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [5, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] }
    });
    b.addAnimation('walk', 1.4, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, 1.5, 0] }, { t: 0.7, v: [0, 4.5, 0] }, { t: 1.4, v: [0, 1.5, 0] }],
        rotation: [{ t: 0, v: [8, 0, 0] }, { t: 0.7, v: [12, 0, 0] }, { t: 1.4, v: [8, 0, 0] }]
      },
      blade_center: { rotation: [{ t: 0, v: [-6, 0, 0] }, { t: 0.7, v: [8, 0, 0] }, { t: 1.4, v: [-6, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0, v: [8, 0, 0] },  { t: 0.7, v: [-8, 0, 0] }, { t: 1.4, v: [8, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0, v: [8, 0, 0] },  { t: 0.7, v: [-8, 0, 0] }, { t: 1.4, v: [8, 0, 0] }] }
    });
    b.addAnimation('chop', 1.0, false, {
      body_pivot: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [-16, 0, 0] }, { t: 0.55, v: [26, 0, 0] }, { t: 1.0, v: [0, 0, 0] }] },
      blade_center: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [24, 0, 0] }, { t: 0.55, v: [-18, 0, 0] }, { t: 1.0, v: [0, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [32, 0, 0] }, { t: 0.55, v: [-20, 0, 0] }, { t: 1.0, v: [0, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [32, 0, 0] }, { t: 0.55, v: [-20, 0, 0] }, { t: 1.0, v: [0, 0, 0] }] }
    });
    b.addAnimation('spike_stab', 1.1, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [0, 14, 0] }, { t: 0.55, v: [0, -7, 0] }, { t: 1.1, v: [0, 0, 0] }] },
      blade_center: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [24, 0, 0] }, { t: 0.55, v: [-12, 0, 0] }, { t: 1.1, v: [0, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [28, 0, 0] }, { t: 0.55, v: [-12, 0, 0] }, { t: 1.1, v: [0, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [28, 0, 0] }, { t: 0.55, v: [-12, 0, 0] }, { t: 1.1, v: [0, 0, 0] }] }
    });
    b.addAnimation('spin_windup', 0.8, false, {
      body_pivot: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, -20, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, -45, 0] }]
      },
      blade_center: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [84, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [84, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [84, 0, 0] }] }
    });
    b.addAnimation('spin', 0.6, true, {
      body_pivot: {
        position: [{ t: 0.0, v: [0, -20, 0] }, { t: 0.6, v: [0, -20, 0] }],
        rotation: [{ t: 0.00, v: [0, 0, 0] }, { t: 0.15, v: [0, 90, 0] }, { t: 0.30, v: [0, 180, 0] }, { t: 0.45, v: [0, 270, 0] }, { t: 0.60, v: [0, 360, 0] }]
      },
      blade_center: { rotation: [{ t: 0, v: [88, 0, 0] }, { t: 0.6, v: [88, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0, v: [88, 0, 0] }, { t: 0.6, v: [88, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0, v: [88, 0, 0] }, { t: 0.6, v: [88, 0, 0] }] }
    });
    b.addAnimation('summon_slam', 1.3, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 16, 0] }, { t: 0.78, v: [0, -8, 0] }, { t: 1.3, v: [0, 0, 0] }] },
      head_collar: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [-14, 0, 0] }, { t: 1.3, v: [0, 0, 0] }] }
    });
    b.addAnimation('spawn', 2.2, false, {
      body_pivot: {
        position: [{ t: 0.0, v: [0, 11, 0] }, { t: 0.6, v: [0, 14, 0] }, { t: 1.4, v: [0, 5, 0] }, { t: 2.2, v: [0, 0, 0] }],
        scale: [{ t: 0.0, v: [0.84, 0.84, 0.84] }, { t: 0.45, v: [1.08, 1.08, 1.08] }, { t: 1.1, v: [1.02, 1.02, 1.02] }, { t: 2.2, v: [1, 1, 1] }]
      },
      head_collar: { position: [{ t: 0.0, v: [0, -8, 0] }, { t: 0.8, v: [0, 2.5, 0] }, { t: 2.2, v: [0, 0, 0] }] },
      core_orb: {
        scale: [{ t: 0.0, v: [1.35, 1.35, 1.35] }, { t: 0.8, v: [1.10, 1.10, 1.10] }, { t: 2.2, v: [1, 1, 1] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.55, v: [0, 90, 0] }, { t: 1.1, v: [0, 180, 0] }, { t: 1.65, v: [0, 270, 0] }, { t: 2.2, v: [0, 360, 0] }]
      },
      blade_center: { rotation: [{ t: 0.0, v: [-34, 0, 0] }, { t: 0.7, v: [16, 0, 0] }, { t: 1.5, v: [-4, 0, 0] }, { t: 2.2, v: [0, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0.0, v: [-34, 0, 0] }, { t: 0.7, v: [16, 0, 0] }, { t: 1.5, v: [-4, 0, 0] }, { t: 2.2, v: [0, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0.0, v: [-34, 0, 0] }, { t: 0.7, v: [16, 0, 0] }, { t: 1.5, v: [-4, 0, 0] }, { t: 2.2, v: [0, 0, 0] }] }
    });
    b.addAnimation('phase_break', 2.1, false, {
      body_pivot: {
        position: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.6, v: [0, 5, 0] }, { t: 1.4, v: [0, 13, 0] }, { t: 2.1, v: [0, 16, 0] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.45, v: [4, 30, 8] }, { t: 0.90, v: [-5, -36, -9] }, { t: 1.35, v: [6, 42, 10] }, { t: 1.75, v: [-4, -22, -6] }, { t: 2.10, v: [0, 0, 0] }]
      },
      shell_cage: { scale: [{ t: 0.0, v: [1, 1, 1] }, { t: 1.3, v: [1.14, 1.14, 1.14] }, { t: 2.1, v: [1.26, 1.26, 1.26] }] },
      core_orb: { scale: [{ t: 0.0, v: [1, 1, 1] }, { t: 1.6, v: [1.28, 1.28, 1.28] }, { t: 2.1, v: [1.45, 1.45, 1.45] }] },
      head_collar: { position: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.5, v: [0, 4, 0] }, { t: 2.1, v: [0, 8, 0] }] },
      blade_center: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.1, v: [34, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.1, v: [34, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.1, v: [34, 0, 0] }] }
    });

    summary.p2 = b.saveBb(OUT_DIR, 'celestial_champion_p2', WRITE_MOD_TEX);
  }

  // =========================================================================
  // PHASE 3 — REFINED ARCHITECTURAL CHALICE + SOARING 8-TIER CRESCENT HORNS + JEWEL CROWN
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial P3 (Refined)', 'celestial_champion_p3_refined', 128);
    const b = createMcBuilder('celestial_champion_p3');

    b.group('root', [0, 0, 0]);
    b.group('body_pivot', [0, 34, 0], 'root');
    b.group('lower_spire', [0, 28, 0], 'body_pivot');
    b.group('head_anchor', [0, 47, 0], 'body_pivot');
    b.group('shader_head_preview', [0, 47, 0], 'head_anchor');
    b.group('crown_halo', [0, 72, 0], 'body_pivot');

    // 1. Sleek 6-Tier Double-Beveled Inverted Moonglass Crystal Stalactite Pedestal
    b.box('ped_col_1', 'lower_spire', [0, 20.8, 0], [11.2, 6.2, 11.2], 'moonglassDark',   [0,  0, 0], null, { shade: false });
    b.box('ped_col_2', 'lower_spire', [0, 16.4, 0], [ 9.0, 5.8,  9.0], 'moonglass',       [0, 45, 0], null, { shade: false });
    b.box('ped_col_3', 'lower_spire', [0, 12.2, 0], [ 6.8, 5.6,  6.8], 'moonglass',       [0,  0, 0], null, { shade: false });
    b.box('ped_col_4', 'lower_spire', [0,  8.4, 0], [ 4.8, 5.2,  4.8], 'moonglassBright', [0, 45, 0], null, { shade: false });
    b.box('ped_col_5', 'lower_spire', [0,  4.8, 0], [ 3.4, 4.8,  3.4], 'moonglassBright', [0,  0, 0], null, { shade: false });
    b.box('ped_col_6', 'lower_spire', [0,  1.8, 0], [ 2.2, 3.4,  2.2], 'moonglassBright', [0, 45, 0], null, { shade: false });

    // Three 120°-radial staggered descending double-bevel crystal cluster ribs hugging the lower stalactite
    for (let i = 0; i < 3; i++) {
      const ang = (i * 120 + 60) * Math.PI / 180;
      const dx = -Math.sin(ang), dz = -Math.cos(ang);
      b.bar('ped_rib_hi_' + i, 'lower_spire', [dx * 5.6, 20.6, dz * 5.6], [dx * 4.0, 12.2, dz * 4.0], 3.8, 3.8, 'hornFacetStrip',  { shade: false });
      b.bar('ped_rib_md_' + i, 'lower_spire', [dx * 4.2, 13.8, dz * 4.2], [dx * 2.5,  7.4, dz * 2.5], 2.7, 2.7, 'moonglass',       { shade: false });
      b.bar('ped_rib_lo_' + i, 'lower_spire', [dx * 2.7,  8.6, dz * 2.7], [dx * 1.4,  3.6, dz * 1.4], 1.8, 1.8, 'moonglassBright', { shade: false });
    }

    // Architectural Layered Octagonal Obsidian Chalice Vessel (clean double-bevel monolith!)
    b.box('chalice_core_a', 'lower_spire', [0, 24.4, 0], [15.0, 10.6, 15.0], 'clampArmor');
    b.box('chalice_core_b', 'lower_spire', [0, 24.8, 0], [12.4, 10.2, 12.4], 'armorRiveted', [0, 45, 0]);
    b.box('chalice_collar', 'lower_spire', [0, 29.6, 0], [15.6,  2.4, 15.6], 'shieldTrim');

    // 3 Interleaved Clean Double-Bevel Diamond V-Skirt Lobes + Signature Vertical Frosted-Crystal Slit!
    for (let i = 0; i < 3; i++) {
      const ang = i * 120;
      const lobeGroup = 'chalice_lobe_' + i;
      b.group(lobeGroup, [0, 24, 0], 'lower_spire', [0, ang, 0]);

      // Bold nested-frame diamond chest plate + sleek vertical luminous crystal bar (exact reference match!)
      b.box('lobe_skirt_back_'   + i, lobeGroup, [0, 21.0, -7.2], [11.2, 11.2, 2.6], 'clampArmor',      [12, 0, 45]);
      b.box('lobe_skirt_face_'   + i, lobeGroup, [0, 21.2, -8.3], [ 8.0,  8.0, 1.5], 'diamondBoss',     [12, 0, 45]);
      b.box('lobe_skirt_recess_' + i, lobeGroup, [0, 21.2, -8.9], [ 2.2,  4.8, 0.9], 'lunarDark',       [12, 0,  0]);
      b.box('lobe_skirt_gem_'    + i, lobeGroup, [0, 21.2, -9.2], [ 1.3,  3.8, 0.9], 'moonglassBright', [12, 0,  0], null, { shade: false });
      b.box('lobe_skirt_tip_'    + i, lobeGroup, [0, 15.4, -6.6], [ 4.8,  4.8, 2.2], 'moonRockLight',   [12, 0, 45]);
      // Clean beveled upper chalice rim lip (zero clutter!)
      b.box('lobe_lip_main_'     + i, lobeGroup, [0, 29.2, -7.2], [11.2,  2.6, 2.8], 'clampArmor',     [-18, 0, 0]);
      // Emerging faceted crystal ridge columns tucking under the skirt into the lower pedestal
      b.bar('lobe_cr_hi_' + i, lobeGroup, [0, 21.8, -5.8], [0, 14.8, -4.6], 3.8, 3.4, 'hornFacetStrip',  { shade: false });
      b.bar('lobe_cr_md_' + i, lobeGroup, [0, 16.0, -4.8], [0, 10.2, -3.6], 2.7, 2.5, 'moonglass',       { shade: false });
      b.bar('lobe_cr_lo_' + i, lobeGroup, [0, 11.4, -3.8], [0,  6.2, -2.4], 1.8, 1.8, 'moonglassBright', { shade: false });
    }

    // 2. THREE 120° RADIAL SOARING 8-TIER CRESCENT CRYSTAL HORNS + CLEAN MONOLITH C-CLAMP COLLARS!
    function buildRefinedP3Horn(anchorName, boneName, angleDeg) {
      b.group(anchorName, [0, 31, 0], 'body_pivot', [0, angleDeg, 0]);
      const HO = [0, 31, -9.5];
      b.group(boneName, HO, anchorName);

      // A. Clean Bold Double-Bevel Monolith C-Clamp Collar (matching reference twin-diamond framing!)
      b.bar('clamp_s1_'     + boneName, boneName, [0, 30.0,  -2.4], [0, 37.2,  -7.6], 7.0, 5.4, 'clampArmor');
      b.bar('clamp_s2_'     + boneName, boneName, [0, 36.8,  -7.0], [0, 33.8, -13.2], 6.6, 5.2, 'diamondBoss');
      b.bar('clamp_s3_'     + boneName, boneName, [0, 34.2, -12.6], [0, 26.8, -12.8], 6.0, 4.8, 'clampArmor');
      b.bar('clamp_s4_'     + boneName, boneName, [0, 27.4, -12.8], [0, 25.0,  -6.6], 5.2, 4.2, 'armorRiveted');
      // Crisp beveled collar cheek plate facing forward cleanly
      b.box('clamp_face_'   + boneName, boneName, [0, 34.4, -11.8], [6.6, 6.6, 2.2], 'diamondBoss', [-28, 0, 45]);

      // B. Graceful 8-Tier Sweeping Crescent Crystal Arch (crisp double-beveled rectangular glass panels!)
      b.bar('horn_c1_' + boneName, boneName, [0, 29.8,  -6.6], [0, 28.4, -14.8], 7.2, 7.4, 'moonglassDark',   { shade: false });
      b.bar('horn_c2_' + boneName, boneName, [0, 28.2, -13.4], [0, 31.8, -20.8], 8.2, 8.4, 'hornFacetStrip',  { shade: false });
      b.bar('horn_c3_' + boneName, boneName, [0, 30.8, -19.6], [0, 37.6, -25.6], 7.2, 7.4, 'hornFacetStrip',  { shade: false });
      b.bar('horn_c4_' + boneName, boneName, [0, 36.2, -24.6], [0, 44.2, -28.0], 6.0, 6.2, 'hornFacetStrip',  { shade: false });
      b.bar('horn_c5_' + boneName, boneName, [0, 42.8, -27.4], [0, 50.6, -28.8], 4.8, 5.0, 'hornFacetStrip',  { shade: false });
      b.bar('horn_c6_' + boneName, boneName, [0, 49.2, -28.6], [0, 56.0, -28.2], 3.6, 3.8, 'moonglassBright', { shade: false });
      b.bar('horn_c7_' + boneName, boneName, [0, 54.6, -28.2], [0, 59.8, -27.2], 2.6, 2.8, 'moonglassBright', { shade: false });
      b.bar('horn_c8_' + boneName, boneName, [0, 58.6, -27.4], [0, 62.6, -26.4], 1.8, 2.0, 'moonglassBright', { shade: false });

      // Clean architectural outer/inner stepped crystal flank columns
      b.bar('horn_outer_1_' + boneName, boneName, [0, 27.2, -15.4], [0, 33.4, -23.8], 4.8, 4.8, 'hornFacetStrip',  { shade: false });
      b.bar('horn_outer_2_' + boneName, boneName, [0, 32.6, -22.8], [0, 42.2, -28.2], 3.6, 3.8, 'hornFacetStrip',  { shade: false });
      b.bar('horn_inner_1_' + boneName, boneName, [0, 31.8, -17.6], [0, 41.8, -24.6], 4.0, 4.0, 'moonglass',       { shade: false });
      b.bar('horn_inner_2_' + boneName, boneName, [0, 40.6, -23.8], [0, 49.4, -26.2], 2.8, 2.8, 'moonglassBright', { shade: false });

      // C. Sculpted 3-Tier Basal Inner Upward Crystal Tooth right outside the C-clamp
      b.bar('horn_spur_1_' + boneName, boneName, [0, 30.6, -12.6], [0, 36.2, -14.8], 4.0, 4.2, 'moonglass',       { shade: false });
      b.bar('horn_spur_2_' + boneName, boneName, [0, 35.0, -14.4], [0, 39.8, -16.0], 2.8, 3.0, 'moonglassBright', { shade: false });
      b.bar('horn_spur_3_' + boneName, boneName, [0, 38.8, -15.6], [0, 42.4, -16.8], 1.8, 1.9, 'moonglassBright', { shade: false });

      // D. Chunky 3-Tier Lower Crystal Counter-Buttress beneath horn elbow
      b.bar('horn_butt_1_' + boneName, boneName, [0, 26.8, -11.4], [0, 22.4, -16.8], 4.6, 4.8, 'moonglass',       { shade: false });
      b.bar('horn_butt_2_' + boneName, boneName, [0, 23.2, -15.8], [0, 19.6, -20.2], 3.2, 3.4, 'moonglassBright', { shade: false });
      b.bar('horn_butt_3_' + boneName, boneName, [0, 20.4, -19.2], [0, 17.6, -22.6], 2.0, 2.1, 'moonglassBright', { shade: false });
    }

    buildRefinedP3Horn('horn_anchor_l', 'horn_left',   60);
    buildRefinedP3Horn('horn_anchor_r', 'horn_right', -60);
    buildRefinedP3Horn('horn_anchor_b', 'horn_back',  180);

    // 3. Layered Translucent Cloud-Flame Head Preview (hidden in-game by GPU volumetric flame shader!)
    b.box('preview_cloud_core', 'shader_head_preview', [ 0.0, 47.4, 0], [17.4, 16.0, 17.4], 'shaderCloud', [0,  0,   0], [ 0.0, 47.4, 0], { shade: false });
    b.box('preview_cloud_top',  'shader_head_preview', [ 0.0, 54.4, 0], [11.8,  8.8, 11.8], 'shaderCloud', [0, 45,   0], [ 0.0, 54.4, 0], { shade: false });
    b.box('preview_cloud_l',    'shader_head_preview', [-6.8, 46.0, 0], [ 9.2, 10.2, 10.2], 'shaderCloud', [0,  0,  12], [-6.8, 46.0, 0], { shade: false });
    b.box('preview_cloud_r',    'shader_head_preview', [ 6.8, 46.0, 0], [ 9.2, 10.2, 10.2], 'shaderCloud', [0,  0, -12], [ 6.8, 46.0, 0], { shade: false });
    b.box('preview_flame_base', 'shader_head_preview', [ 0.0, 44.6, 0], [ 5.8,  6.4,  5.8], 'shaderCore',  [0, 45,   0], [ 0.0, 44.6, 0], { shade: false });
    b.box('preview_flame_tip',  'shader_head_preview', [ 0.0, 49.4, 0], [ 3.4,  4.4,  3.4], 'shaderCore',  [0,  0,   0], [ 0.0, 49.4, 0], { shade: false });

    // 4. Five Sleek Reference-Matched Monolithic Crown Crystals (3-Tier Double-Bevel Panel + White U-Bracket Caps!)
    function buildRefinedCrownGem(prefix, center, w, h, d, rotYDeg) {
      const [cx, cy, cz] = center;
      b.box(prefix + '_mid',  'crown_halo', [cx, cy, cz],             [w,        h * 0.56, d       ], 'hornFacetStrip',  [0, rotYDeg, 0], null, { shade: false });
      b.box(prefix + '_top',  'crown_halo', [cx, cy + h * 0.38, cz],  [w * 0.66, h * 0.24, d * 0.72], 'moonglassBright', [0, rotYDeg, 0], null, { shade: false });
      b.box(prefix + '_bot',  'crown_halo', [cx, cy - h * 0.38, cz],  [w * 0.66, h * 0.24, d * 0.72], 'moonglassBright', [0, rotYDeg, 0], null, { shade: false });
    }
    buildRefinedCrownGem('crown_gem_center', [  0.0, 66.4, -9.2], 5.0, 11.4, 4.0,    0);
    buildRefinedCrownGem('crown_gem_in_l',   [ -8.4, 74.6, -3.4], 4.4, 10.2, 3.6,   24);
    buildRefinedCrownGem('crown_gem_in_r',   [  8.4, 74.6, -3.4], 4.4, 10.2, 3.6,  -24);
    buildRefinedCrownGem('crown_gem_out_l',  [-12.4, 70.6,  6.2], 4.2,  9.6, 3.4,   54);
    buildRefinedCrownGem('crown_gem_out_r',  [ 12.4, 70.6,  6.2], 4.2,  9.6, 3.4,  -54);

    // 5. Phase 3 Canonical Animations (all 10 clips preserved identically!)
    b.addAnimation('idle', 2.6, true, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.3, v: [0, 3.8, 0] }, { t: 2.6, v: [0, 0, 0] }] },
      horn_left:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.3, v: [5, 0, 0] }, { t: 2.6, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.3, v: [5, 0, 0] }, { t: 2.6, v: [0, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.3, v: [5, 0, 0] }, { t: 2.6, v: [0, 0, 0] }] },
      head_anchor: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.3, v: [0, 1.8, 0] }, { t: 2.6, v: [0, 0, 0] }] },
      crown_halo: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 1.3, v: [0, 2.4, 0] }, { t: 2.6, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.3, v: [0, 8, 0] }, { t: 2.6, v: [0, 0, 0] }]
      }
    });
    b.addAnimation('move', 1.4, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, 2, 0] }, { t: 0.7, v: [0, 5.2, 0] }, { t: 1.4, v: [0, 2, 0] }],
        rotation: [{ t: 0, v: [12, 0, 0] }, { t: 0.7, v: [16, 0, 0] }, { t: 1.4, v: [12, 0, 0] }]
      },
      crown_halo: { rotation: [{ t: 0, v: [-10, 0, 0] }, { t: 1.4, v: [-10, 0, 0] }] }
    });
    b.addAnimation('stab', 1.1, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [0, 16, 0] }, { t: 0.58, v: [0, -10, 0] }, { t: 1.1, v: [0, 0, 0] }] },
      horn_left:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [22, 0, 0] }, { t: 0.58, v: [-12, 0, 0] }, { t: 1.1, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [22, 0, 0] }, { t: 0.58, v: [-12, 0, 0] }, { t: 1.1, v: [0, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [22, 0, 0] }, { t: 0.58, v: [-12, 0, 0] }, { t: 1.1, v: [0, 0, 0] }] }
    });
    b.addAnimation('beam_charge', 1.2, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 8, 0] }] },
      horn_left:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [24, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [24, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [24, 0, 0] }] },
      crown_halo: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 5, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 180, 0] }] }
    });
    b.addAnimation('beam_fire', 0.8, true, {
      body_pivot: { rotation: [{ t: 0, v: [12, 0, 0] }, { t: 0.4, v: [15, 0, 0] }, { t: 0.8, v: [12, 0, 0] }] },
      horn_left:  { rotation: [{ t: 0, v: [26, 0, 0] }, { t: 0.4, v: [30, 0, 0] }, { t: 0.8, v: [26, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [26, 0, 0] }, { t: 0.4, v: [30, 0, 0] }, { t: 0.8, v: [26, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0, v: [26, 0, 0] }, { t: 0.4, v: [30, 0, 0] }, { t: 0.8, v: [26, 0, 0] }] },
      crown_halo: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.2, v: [0, 90, 0] }, { t: 0.4, v: [0, 180, 0] }, { t: 0.6, v: [0, 270, 0] }, { t: 0.8, v: [0, 360, 0] }] }
    });
    b.addAnimation('sweep_fire', 1.6, false, {
      body_pivot: { rotation: [{ t: 0, v: [8, -42, 0] }, { t: 0.8, v: [12, 42, 0] }, { t: 1.6, v: [0, 0, 0] }] },
      horn_left:  { rotation: [{ t: 0, v: [26, 0, 0] }, { t: 1.6, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [26, 0, 0] }, { t: 1.6, v: [0, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0, v: [26, 0, 0] }, { t: 1.6, v: [0, 0, 0] }] },
      crown_halo: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.4, v: [0, 90, 0] }, { t: 0.8, v: [0, 180, 0] }, { t: 1.2, v: [0, 270, 0] }, { t: 1.6, v: [0, 360, 0] }] }
    });
    b.addAnimation('skybeam', 1.4, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 14, 0] }, { t: 1.4, v: [0, 0, 0] }] },
      horn_left:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [32, 0, 0] }, { t: 1.4, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [32, 0, 0] }, { t: 1.4, v: [0, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [32, 0, 0] }, { t: 1.4, v: [0, 0, 0] }] },
      crown_halo: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 9, 0] }, { t: 1.4, v: [0, 0, 0] }] }
    });
    b.addAnimation('summon_ritual', 1.6, true, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 10, 0] }, { t: 1.6, v: [0, 0, 0] }] },
      horn_left:  { rotation: [{ t: 0, v: [10, 0, 0] }, { t: 0.8, v: [22, 0, 0] }, { t: 1.6, v: [10, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [10, 0, 0] }, { t: 0.8, v: [22, 0, 0] }, { t: 1.6, v: [10, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0, v: [10, 0, 0] }, { t: 0.8, v: [22, 0, 0] }, { t: 1.6, v: [10, 0, 0] }] },
      crown_halo: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.4, v: [0, 90, 0] }, { t: 0.8, v: [0, 180, 0] }, { t: 1.2, v: [0, 270, 0] }, { t: 1.6, v: [0, 360, 0] }] }
    });
    b.addAnimation('spawn', 2.4, false, {
      body_pivot: {
        position: [{ t: 0.0, v: [0, 16, 0] }, { t: 0.7, v: [0, 18, 0] }, { t: 1.6, v: [0, 6, 0] }, { t: 2.4, v: [0, 0, 0] }],
        scale:    [{ t: 0.0, v: [0.76, 0.76, 0.76] }, { t: 0.6, v: [1.06, 1.06, 1.06] }, { t: 1.4, v: [1.02, 1.02, 1.02] }, { t: 2.4, v: [1, 1, 1] }]
      },
      horn_left:  { rotation: [{ t: 0.0, v: [-36, 0, 0] }, { t: 0.8, v: [16, 0, 0] }, { t: 1.6, v: [-4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0.0, v: [-36, 0, 0] }, { t: 0.8, v: [16, 0, 0] }, { t: 1.6, v: [-4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0.0, v: [-36, 0, 0] }, { t: 0.8, v: [16, 0, 0] }, { t: 1.6, v: [-4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      crown_halo: {
        position: [{ t: 0.0, v: [0, 32, 0] }, { t: 1.4, v: [0, 4, 0] }, { t: 2.4, v: [0, 0, 0] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.6, v: [0, 90, 0] }, { t: 1.2, v: [0, 180, 0] }, { t: 1.8, v: [0, 270, 0] }, { t: 2.4, v: [0, 360, 0] }],
        scale:    [{ t: 0.0, v: [0.35, 0.35, 0.35] }, { t: 1.2, v: [1.12, 1.12, 1.12] }, { t: 2.4, v: [1, 1, 1] }]
      }
    });
    b.addAnimation('death', 3.5, false, {
      body_pivot: {
        position: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.4, v: [0, 18, 0] }, { t: 2.6, v: [0, 10, 0] }, { t: 3.5, v: [0, -14, 0] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.7, v: [0, 90, 0] }, { t: 1.4, v: [4, 180, 0] }, { t: 2.1, v: [10, 270, 0] }, { t: 2.8, v: [16, 360, 0] }, { t: 3.5, v: [22, 450, 0] }],
        scale:    [{ t: 0.0, v: [1, 1, 1] }, { t: 2.2, v: [1.05, 1.05, 1.05] }, { t: 3.1, v: [0.55, 0.55, 0.55] }, { t: 3.5, v: [0.16, 0.16, 0.16] }]
      },
      horn_left:  { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.0, v: [42, 0, 0] }, { t: 3.5, v: [68, 0, 0] }] },
      horn_right: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.0, v: [42, 0, 0] }, { t: 3.5, v: [68, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.0, v: [42, 0, 0] }, { t: 3.5, v: [68, 0, 0] }] },
      crown_halo: {
        position: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.5, v: [0, 12, 0] }, { t: 3.5, v: [0, -18, 0] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.875, v: [0, -90, 0] }, { t: 1.75, v: [0, -180, 0] }, { t: 2.625, v: [0, -270, 0] }, { t: 3.5, v: [0, -360, 0] }]
      }
    });

    summary.p3 = b.saveBb(OUT_DIR, 'celestial_champion_p3', WRITE_MOD_TEX);
  }

  globalThis.CelestialV5RefinedSummary = summary;
})();
