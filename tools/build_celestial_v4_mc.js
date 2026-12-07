(() => {
  const { openOrCreateFreeTab, createMcBuilder } = globalThis.CelestialMcBB;
  if (!openOrCreateFreeTab) throw new Error('Load celestial_mc_lib.js first!');

  const summary = {};

  // =========================================================================
  // PHASE 1 — DST-PROPORTIONED CRACKED LUNAR BOULDER + 3 HUGE KITE-SHIELD LEGS
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial Champion P1', 'celestial_champion_p1', 128);
    const b = createMcBuilder('celestial_champion_p1');

    b.group('root', [0, 0, 0]);
    // Align body_pivot and sphere_core to the EXACT SAME geometric center [0, 29.0, 0] so roll/spin NEVER wobbles or jumps!
    b.group('body_pivot', [0, 29.0, 0], 'root');
    b.group('sphere_core', [0, 29.0, 0], 'body_pivot');

    // Chunky cracked lunar boulder centered at Y=29.0 (Y=15.4..42.6) sitting proudly above the shorter, wider kite-shield legs!
    const SC = [0, 29.0, 0];

    // 1. Recessed dark core safely INSIDE r=11.8 outer stone slabs (zero poking corners!)
    b.box('boulder_core_a', 'sphere_core', SC, [14.6, 14.6, 14.6], 'lunarDark');
    b.box('boulder_core_b', 'sphere_core', SC, [11.8, 17.0, 11.8], 'lunarDark', [0, 45, 0]);
    b.box('boulder_core_c', 'sphere_core', SC, [17.0, 11.8, 11.8], 'lunarDark', [45, 0, 0]);
    b.box('boulder_core_d', 'sphere_core', SC, [11.8, 11.8, 17.0], 'lunarDark', [0, 0, 45]);

    // 2. Crisp Cartoon-MC Cracked Moon-Rock Tectonic Plates (r=11.8, thick=3.6 -> outer radius ~13.6!)
    b.tangentSlab('plate_top_l', 'sphere_core', SC, 11.8, -135, 18, 10.6, 10.6, 3.6, 'moonRockLight',   { rollDeg: -6 });
    b.tangentSlab('plate_top_r', 'sphere_core', SC, 12.0,   22, 18, 11.8, 11.2, 3.8, 'moonRockBoulder', { rollDeg:  5 });
    b.tangentSlab('plate_up_fl', 'sphere_core', SC, 11.8, -136, 54, 11.0, 10.4, 3.8, 'moonRockBoulder', { rollDeg:  4 });
    b.tangentSlab('plate_up_fr', 'sphere_core', SC, 12.1,  -42, 52, 11.8, 10.8, 3.8, 'moonRockCracked', { rollDeg: -5 });
    b.tangentSlab('plate_up_r',  'sphere_core', SC, 11.9,   22, 56, 11.0, 10.6, 3.8, 'moonRock',        { rollDeg:  3 });
    b.tangentSlab('plate_up_br', 'sphere_core', SC, 11.9,   86, 54, 11.4, 10.6, 3.8, 'moonRockCracked', { rollDeg: -3 });
    b.tangentSlab('plate_up_bl', 'sphere_core', SC, 11.9,  150, 56, 11.4, 10.6, 3.8, 'moonRockBoulder', { rollDeg:  4 });
    b.tangentSlab('plate_mid_front', 'sphere_core', SC, 11.6, -76, 86, 10.2, 9.2, 3.6, 'moonRock', { rollDeg: -7 });
    b.tangentSlab('plate_lo_fl', 'sphere_core', SC, 11.7, -148, 108, 10.8, 10.2, 3.6, 'moonRock',     { rollDeg: -4 });
    b.tangentSlab('plate_lo_fr', 'sphere_core', SC, 11.7,  -18, 106, 11.2, 10.2, 3.6, 'moonRock',     { rollDeg:  4 });
    b.tangentSlab('plate_lo_r',  'sphere_core', SC, 11.6,   48, 110, 11.0, 10.0, 3.6, 'moonRockDark', { rollDeg: -3 });
    b.tangentSlab('plate_lo_b',  'sphere_core', SC, 11.6,  112, 110, 11.4, 10.0, 3.6, 'moonRockDark', { rollDeg:  3 });
    b.tangentSlab('plate_lo_l',  'sphere_core', SC, 11.6,  176, 110, 11.0, 10.0, 3.6, 'moonRockDark', { rollDeg: -3 });
    b.box('plate_bottom', 'sphere_core', [0, 17.5, 0], [11.6, 3.4, 11.6], 'moonRockDark', [0, 45, 0]);

    // 3. Three SHORTER, WIDER, Wide-Set Heroic Kite-Shield Legs (height ~28.6, width ~25.2 — exact DST Reference 1 proportions!)
    function buildMcKiteLeg(idx, angleDeg) {
      const anchorName = 'leg_anchor_' + idx;
      const legName = 'leg_' + idx;
      b.group(anchorName, [0, 29.0, 0], 'body_pivot', [0, angleDeg, 0]);
      const P = [0, 22.8, -17.8];
      b.group(legName, P, anchorName);

      // Sculpted dark recessed joint strut bridging cleanly from sphere to wide-set kite-shield leg!
      b.box('shield_joint_' + idx, legName, [0, 24.4, -12.6], [7.2, 7.0, 7.6], 'moonRockDark', [14, 0, 0]);

      // A. Pure Stepped Multi-Column Wide Kite-Shield Leg (ZERO pointed triangle meshes! Width ~24.8, Height Y=0..28.8)
      // Stacked & tapered obsidian-slate monolith columns with clean carved C2 ice-blue rune face!
      b.box('shield_tier1_' + idx, legName, [0, 23.6, -19.0], [23.6, 6.4, 5.8], 'shieldTop',   [ 8, 0, 0]);
      b.box('shield_tier2_' + idx, legName, [0, 18.2, -20.2], [19.4, 6.6, 5.6], 'shieldRune',  [ 8, 0, 0]);
      b.box('shield_tier3_' + idx, legName, [0, 12.6, -21.2], [13.8, 6.6, 5.2], 'shieldRune',  [ 8, 0, 0]);
      b.box('shield_tier4_' + idx, legName, [0,  7.0, -22.2], [ 8.6, 6.4, 4.6], 'shieldRune',  [ 8, 0, 0]);
      b.box('shield_tier5_' + idx, legName, [0,  2.4, -23.0], [ 4.2, 5.0, 3.8], 'shieldTrim',  [ 8, 0, 0]);

      // Clean carved stone side bevel columns & stepped backing keel framing the shield silhouette!
      for (const s of [-1, 1]) {
        b.box('shield_flank_hi_' + idx + '_' + (s < 0 ? 'l' : 'r'), legName, [s * 11.4, 21.6, -18.2], [3.6, 8.2, 5.2], 'moonRockDark', [10, s * 10, s * -16]);
        b.box('shield_flank_lo_' + idx + '_' + (s < 0 ? 'l' : 'r'), legName, [s *  7.4, 13.8, -19.8], [3.0, 9.6, 4.6], 'shieldFlute',  [10, s *  8, s * -18]);
      }
      b.box('shield_keel_hi_' + idx, legName, [0, 18.4, -16.6], [10.8, 12.6, 4.8], 'shieldFlute', [8, 0, 0]);
      b.box('shield_keel_lo_' + idx, legName, [0,  8.6, -18.8], [ 5.8, 10.6, 4.4], 'moonRockDark', [8, 0, 0]);

      // B. Bold Wide Stepped Minecraft Cuboid Notched Shoulder Crown Armor!
      b.box('shield_cap_mid_' + idx, legName, [0, 27.6, -17.6], [8.6, 2.8, 4.2], 'shieldTop', [14, 0, 0]);
      for (const s of [-1, 1]) {
        b.box('shield_cap_wing_' + idx + '_' + (s < 0 ? 'l' : 'r'), legName, [s * 7.8, 26.2, -18.6], [7.2, 2.6, 3.6], 'shieldTrim', [12, s * 10, s * -18]);
      }

      // C. Proud 3D Minecraft Layered Diamond Medallion (centered cleanly on the wider chest!)
      b.box('shield_diam_outer_' + idx, legName, [0, 22.6, -22.2], [6.6, 6.6, 2.0], 'diamondBoss', [8, 0, 45]);
      b.box('shield_diam_recess_' + idx, legName, [0, 22.6, -22.8], [4.2, 4.2, 1.5], 'lunarDark', [8, 0, 45]);
      b.box('shield_diam_core_' + idx, legName, [0, 22.6, -23.5], [2.4, 2.4, 1.4], 'runeGlow', [8, 0, 45], null, { shade: false });

      // D. Flush Carved Minecraft Bevel Stone Ribs fanning inside the wide upper shield rim!
      const hub = [0, 22.6, -22.0];
      const ribEnds = [
        [ 0.0, 27.4, -18.2],
        [-9.8, 23.4, -20.6],
        [ 9.8, 23.4, -20.6],
        [-7.8, 18.6, -21.8],
        [ 7.8, 18.6, -21.8]
      ];
      ribEnds.forEach((end, ri) => {
        b.bar('shield_rib_' + idx + '_' + ri, legName, hub, end, 1.5, 1.0, ri === 0 ? 'moonRockLight' : 'shieldTrim');
      });
    }

    buildMcKiteLeg(0, 0);
    buildMcKiteLeg(1, 120);
    buildMcKiteLeg(2, -120);

    // 4. Phase 1 Animations (FIXED seamless 360-degree spin continuity — ZERO sphere jump in roll or tantrum!)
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
    // Explicit 90-degree keyframes (0 -> 90 -> 180 -> 270 -> 360) around true sphere center -> 100% seamless spin!
    b.addAnimation('roll', 0.8, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, -13, 0] }, { t: 0.8, v: [0, -13, 0] }],
        rotation: [
          { t: 0.0, v: [  0, 0, 0] },
          { t: 0.2, v: [ -90, 0, 0] },
          { t: 0.4, v: [-180, 0, 0] },
          { t: 0.6, v: [-270, 0, 0] },
          { t: 0.8, v: [-360, 0, 0] }
        ]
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
    // FIXED: completes a FULL 360-degree turn (0 -> 120 -> 240 -> 360) so the asymmetric cracked boulder NEVER jumps at loop boundary!
    b.addAnimation('tantrum', 1.8, true, {
      body_pivot: {
        position: [
          { t: 0.0, v: [0,  0.0, 0] },
          { t: 0.3, v: [0, 10.0, 0] },
          { t: 0.6, v: [0, -2.5, 0] },
          { t: 0.9, v: [0, 10.0, 0] },
          { t: 1.2, v: [0, -2.5, 0] },
          { t: 1.5, v: [0, 10.0, 0] },
          { t: 1.8, v: [0,  0.0, 0] }
        ],
        rotation: [
          { t: 0.0, v: [0,   0, 0] },
          { t: 0.6, v: [0, 120, 0] },
          { t: 1.2, v: [0, 240, 0] },
          { t: 1.8, v: [0, 360, 0] }
        ]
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
        position: [
          { t: 0.0, v: [0,  0.0, 0] },
          { t: 0.4, v: [0, -2.0, 0] },
          { t: 0.9, v: [0,  6.0, 0] },
          { t: 1.4, v: [0, 10.0, 0] },
          { t: 1.8, v: [0, 11.0, 0] }
        ],
        rotation: [
          { t: 0.0,  v: [  0,   0,   0] },
          { t: 0.35, v: [  6,  14,  -6] },
          { t: 0.70, v: [ -8, -18,   8] },
          { t: 1.05, v: [ 10,  22, -10] },
          { t: 1.40, v: [ -9, -16,   9] },
          { t: 1.80, v: [  0,   0,   0] }
        ],
        scale: [
          { t: 0.0, v: [1.00, 1.00, 1.00] },
          { t: 1.3, v: [1.06, 1.06, 1.06] },
          { t: 1.8, v: [1.14, 1.14, 1.14] }
        ]
      },
      leg_0: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.5, v: [-18, 0, 0] }, { t: 1.3, v: [28, 0, 0] }, { t: 1.8, v: [48, 0, 0] }] },
      leg_1: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.5, v: [-18, 0, 0] }, { t: 1.3, v: [28, 0, 0] }, { t: 1.8, v: [48, 0, 0] }] },
      leg_2: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.5, v: [-18, 0, 0] }, { t: 1.3, v: [28, 0, 0] }, { t: 1.8, v: [48, 0, 0] }] }
    });

    summary.p1 = b.saveBbAndTexture('celestial_champion_p1');
  }

  // =========================================================================
  // PHASE 2 — CRACKED-SHELL LUNAR CORE + KEYHOLE CROWN + 3-WAY 120° RADIAL FEET
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial Champion P2', 'celestial_champion_p2', 128);
    const b = createMcBuilder('celestial_champion_p2');

    b.group('root', [0, 0, 0]);
    b.group('body_pivot', [0, 38, 0], 'root');
    b.group('core_orb', [0, 38.5, 0], 'body_pivot');
    b.group('shell_cage', [0, 38.5, 0], 'body_pivot');
    b.group('head_collar', [0, 55.5, 0], 'body_pivot');

    const CC = [0, 38.5, 0];

    // 1. Radiant Incandescent Minecraft Lunar Core (pure blazing white chamfered MC orb + silky pale-cyan aura!)
    b.box('core_cube_main', 'core_orb', CC, [18.4, 19.2, 18.4], 'lunarCoreWhite', [0, 0, 0], CC, { shade: false });
    b.box('core_cube_diag', 'core_orb', CC, [15.8, 16.6, 15.8], 'lunarCoreWhite', [0, 45, 0], CC, { shade: false });
    b.box('core_cube_tall', 'core_orb', CC, [14.0, 22.8, 14.0], 'lunarCoreWhite', [0, 45, 0], CC, { shade: false });
    b.box('core_aura_main', 'core_orb', CC, [21.2, 22.4, 21.2], 'lunarCoreCyan',  [0, 0, 0], CC, { shade: false });

    // 2. 360-Degree Organic Shattered Hollow Moon-Rock Shell Cage!
    // Three major irregular glowing openings around Front (-90°), Back-Right (+30°), and Back-Left (+150°),
    // framed by 3 varied curved broken rock arch pillars (around -150°, -30°, +90°) — cohesive from ALL directions, yet organically varied (not carbon-copy identical)!
    // Pillar A (Front-Left, ~ -150°)
    b.tangentSlab('cage_pA_top', 'shell_cage', CC, 16.0, -144,  42, 12.6, 10.6, 4.4, 'moonRockCracked', { rollDeg:  14 });
    b.tangentSlab('cage_pA_mid', 'shell_cage', CC, 16.4, -158,  80, 12.2, 12.8, 4.6, 'moonRockBoulder', { rollDeg:   8 });
    b.tangentSlab('cage_pA_low', 'shell_cage', CC, 15.8, -138, 120, 11.8, 10.8, 4.4, 'moonRock',        { rollDeg: -14 });
    // Pillar B (Front-Right, ~ -30°, slightly different shard height & fracture tilt!)
    b.tangentSlab('cage_pB_top', 'shell_cage', CC, 16.1,  -34,  46, 12.0, 11.2, 4.4, 'moonRockBoulder', { rollDeg: -16 });
    b.tangentSlab('cage_pB_mid', 'shell_cage', CC, 16.5,  -20,  86, 12.6, 12.0, 4.6, 'moonRockCracked', { rollDeg:  -6 });
    b.tangentSlab('cage_pB_low', 'shell_cage', CC, 15.9,  -44, 124, 11.4, 10.4, 4.4, 'moonRock',        { rollDeg:  18 });
    // Pillar C (Rear, ~ +90°, split with an asymmetric diagonal fissure so light leaks cleanly out the back too!)
    b.tangentSlab('cage_pC_top', 'shell_cage', CC, 16.0,   84,  40, 13.0, 10.4, 4.4, 'moonRockCracked', { rollDeg:   9 });
    b.tangentSlab('cage_pC_mid', 'shell_cage', CC, 16.3,  102,  82, 11.8, 12.2, 4.6, 'moonRock',        { rollDeg: -11 });
    b.tangentSlab('cage_pC_low', 'shell_cage', CC, 15.8,   78, 122, 12.2, 10.8, 4.4, 'moonRockDark',    { rollDeg:  12 });
    // Lower cracked cradle ring shards + varied overhanging jagged brow teeth framing each opening!
    b.tangentSlab('cage_bot_f',  'shell_cage', CC, 15.6,  -90, 150, 12.4,  9.6, 4.4, 'moonRockDark',    { rollDeg:   4 });
    b.tangentSlab('cage_bot_br', 'shell_cage', CC, 15.6,   28, 152, 11.6,  9.4, 4.2, 'moonRockDark',    { rollDeg:  -8 });
    b.tangentSlab('cage_bot_bl', 'shell_cage', CC, 15.6,  150, 148, 12.0,  9.8, 4.2, 'moonRockDark',    { rollDeg:  10 });
    // Varied hanging broken rock teeth encroaching into the 3 openings (organic asymmetry!)
    b.box('cage_tooth_fl', 'shell_cage', [-7.2, 48.2, -14.2], [4.2, 6.2, 3.0], 'moonRock', [-20, -16, -22]);
    b.box('cage_tooth_fr', 'shell_cage', [ 6.6, 49.4, -14.0], [3.6, 5.2, 2.8], 'moonRockLight', [-18, 14, 18]);
    b.box('cage_tooth_br', 'shell_cage', [13.2, 48.0,   7.4], [4.0, 5.8, 2.8], 'moonRock', [16, -55, -20]);
    b.box('cage_tooth_bl', 'shell_cage', [-12.8, 49.2,  8.2], [3.8, 5.4, 2.8], 'moonRockCracked', [18, 52, 22]);

    // Twin V-shaped stepped multi-column glacial-porcelain shoulder crests flanking the keyhole collar (ZERO spikes!)
    for (const s of [-1, 1]) {
      const side = s < 0 ? 'l' : 'r';
      b.box('crest_base_' + side, 'shell_cage', [s * 10.6, 53.6, -1.8], [6.8, 4.4, 4.6], 'moonglassDark', [0, 0, s * -16], null, { shade: false });
      b.bar('crest_mid_' + side, 'shell_cage', [s * 12.2, 53.8, -1.4], [s * 16.8, 57.4, -0.5], 4.0, 3.8, 'moonglass',       { shade: false });
      b.bar('crest_tip_' + side, 'shell_cage', [s * 15.8, 56.6, -0.7], [s * 19.8, 60.8,  0.0], 2.5, 2.4, 'moonglassBright', { shade: false });
    }

    // 3. Authentic Minecraft Keyhole Head Finial (TRUE HOLLOW 45-DEG DIAMOND WINDOW + STEPPED CRYSTAL PRISMS!)
    b.box('kh_ped_base', 'head_collar', [0, 56.1, 0], [15.0, 4.4, 10.2], 'keyholeStone');
    b.box('kh_ped_neck', 'head_collar', [0, 59.9, 0], [10.4, 4.2,  8.0], 'moonRockCracked');
    b.box('kh_front_beak', 'head_collar', [0, 54.9, -5.4], [5.6, 5.6, 2.8], 'moonRockLight', [12, 0, 45]);

    const cy = 68.7;
    b.box('kh_bar_ul', 'head_collar', [-4.1, cy + 3.8, 0], [9.2, 4.2, 6.80], 'moonRockLight', [0, 0,  42]);
    b.box('kh_bar_ur', 'head_collar', [ 4.1, cy + 3.8, 0], [9.2, 4.2, 6.72], 'moonRockLight', [0, 0, -42]);
    b.box('kh_bar_ll', 'head_collar', [-4.1, cy - 3.8, 0], [9.2, 4.2, 6.64], 'keyholeStone',  [0, 0, -42]);
    b.box('kh_bar_lr', 'head_collar', [ 4.1, cy - 3.8, 0], [9.2, 4.2, 6.56], 'keyholeStone',  [0, 0,  42]);
    for (const s of [-1, 1]) {
      const side = s < 0 ? 'l' : 'r';
      b.box('kh_cheek_' + side, 'head_collar', [s * 5.8, cy, 0], [3.6, 6.4, 6.40], 'moonRock');
      b.box('kh_waist_' + side, 'head_collar', [s * 3.8, 62.5, 0], [3.6, 4.2, 6.48], 'moonRockCracked', [0, 0, s * -12]);
      // Side stepped crystal prism pair
      b.bar('head_col_side_a_' + side, 'head_collar', [s * 6.8, cy + 0.2, 0], [s * 11.4, cy + 0.2, 0], 3.4, 3.4, 'moonglass',       { shade: false });
      b.bar('head_col_side_b_' + side, 'head_collar', [s * 10.6, cy + 0.2, 0], [s * 14.2, cy + 0.2, 0], 2.1, 2.1, 'moonglassBright', { shade: false });
      // Top stepped crystal prism pair
      b.bar('head_col_top_a_' + side, 'head_collar', [s * 3.8, cy + 5.4, 0], [s * 6.4, cy + 10.2, 0], 3.2, 3.2, 'moonglass',       { shade: false });
      b.bar('head_col_top_b_' + side, 'head_collar', [s * 5.8, cy + 9.2, 0], [s * 8.0, cy + 13.4, 0], 2.0, 2.0, 'moonglassBright', { shade: false });
    }
    b.box('kh_top_tooth', 'head_collar', [0, cy + 7.2, 0], [3.4, 3.4, 4.8], 'moonRockLight', [0, 0, 45]);

    // 4. THREE 100% IDENTICAL 120-DEGREE RADIAL MULTI-COLUMN CRYSTAL FEET (0° Front, +120° Back-Left, -120° Back-Right)!
    function buildRadialP2Foot(anchorName, boneName, angleDeg) {
      b.group(anchorName, [0, 30, 0], 'body_pivot', [0, angleDeg, 0]);
      const FO = [0, 26.5, -21.2];
      b.group(boneName, FO, anchorName);

      // Identical hooked obsidian-slate pauldron + stepped upward rock shoulder blocks (ZERO pointed cones!)
      b.box('foot_pauldron_lo_' + boneName, boneName, [0, 25.0, -20.2], [9.6, 8.6, 9.4], 'moonRockCracked', [-14, 0, 0]);
      b.box('foot_pauldron_hi_' + boneName, boneName, [0, 30.8, -22.0], [7.4, 7.0, 7.0], 'moonRock',        [-10, 0, 0]);
      b.box('foot_horn_a_' + boneName,      boneName, [0, 35.0, -22.8], [5.0, 4.6, 4.8], 'moonRockLight',   [ -8, 0, 0]);
      b.box('foot_horn_b_' + boneName,      boneName, [0, 38.6, -23.4], [2.8, 3.8, 3.0], 'moonRockLight',   [ -6, 0, 0]);

      // Identical 4-tier stepped overlapping glacial-porcelain crystal columns descending cleanly to Y=0!
      b.bar('foot_col_1_' + boneName, boneName, [0, 24.4, -20.8], [0, 17.6, -21.4], 8.2, 7.8, 'moonglassDark',   { shade: false });
      b.bar('foot_col_2_' + boneName, boneName, [0, 19.0, -21.4], [0, 11.4, -20.6], 6.8, 6.4, 'moonglass',       { shade: false });
      b.bar('foot_col_3_' + boneName, boneName, [0, 12.8, -20.8], [0,  5.6, -19.2], 4.8, 4.6, 'moonglassRidge',  { shade: false });
      b.bar('foot_col_4_' + boneName, boneName, [0,  7.0, -19.4], [0,  0.2, -17.6], 2.8, 2.8, 'moonglassBright', { shade: false });

      // Crisp flanking stepped crystal pillar ribs for chunky Minecraft column depth
      b.bar('foot_step_out_' + boneName, boneName, [0, 20.6, -23.4], [0, 11.8, -23.6], 3.8, 3.0, 'moonglassRidge',  { shade: false });
      b.bar('foot_step_in_'  + boneName, boneName, [0, 17.8, -18.2], [0,  8.6, -17.4], 3.6, 3.0, 'moonglassBright', { shade: false });
    }

    buildRadialP2Foot('blade_anchor_0', 'blade_center',    0); // 0° Front
    buildRadialP2Foot('blade_anchor_1', 'blade_left',    120); // +120° Back-Left
    buildRadialP2Foot('blade_anchor_2', 'blade_right',  -120); // -120° Back-Right

    // 5. Phase 2 Animations (all 9 canonical clips — explicit 90-degree keys on all 360-degree spins for zero jump!)
    b.addAnimation('idle', 2.4, true, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 3.2, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      core_orb: {
        rotation: [
          { t: 0.0, v: [0,   0, 0] },
          { t: 0.6, v: [0,  90, 0] },
          { t: 1.2, v: [0, 180, 0] },
          { t: 1.8, v: [0, 270, 0] },
          { t: 2.4, v: [0, 360, 0] }
        ]
      },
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
        rotation: [
          { t: 0.00, v: [0,   0, 0] },
          { t: 0.15, v: [0,  90, 0] },
          { t: 0.30, v: [0, 180, 0] },
          { t: 0.45, v: [0, 270, 0] },
          { t: 0.60, v: [0, 360, 0] }
        ]
      },
      blade_center: { rotation: [{ t: 0, v: [88, 0, 0] }, { t: 0.6, v: [88, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0, v: [88, 0, 0] }, { t: 0.6, v: [88, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0, v: [88, 0, 0] }, { t: 0.6, v: [88, 0, 0] }] }
    });
    b.addAnimation('summon_slam', 1.3, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 16, 0] }, { t: 0.78, v: [0, -8, 0] }, { t: 1.3, v: [0, 0, 0] }] },
      head_collar: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [-14, 0, 0] }, { t: 1.3, v: [0, 0, 0] }] }
    });
    // Seamless P1->P2 emergence: hatches at the EXACT elevated height (+11) where P1 shattered, unfurling all 3 identical legs!
    b.addAnimation('spawn', 2.2, false, {
      body_pivot: {
        position: [
          { t: 0.0, v: [0, 11.0, 0] },
          { t: 0.6, v: [0, 14.0, 0] },
          { t: 1.4, v: [0,  5.0, 0] },
          { t: 2.2, v: [0,  0.0, 0] }
        ],
        scale: [
          { t: 0.0, v: [0.84, 0.84, 0.84] },
          { t: 0.45, v: [1.08, 1.08, 1.08] },
          { t: 1.1, v: [1.02, 1.02, 1.02] },
          { t: 2.2, v: [1.00, 1.00, 1.00] }
        ]
      },
      head_collar: {
        position: [{ t: 0.0, v: [0, -8.0, 0] }, { t: 0.8, v: [0, 2.5, 0] }, { t: 2.2, v: [0, 0.0, 0] }]
      },
      core_orb: {
        scale: [{ t: 0.0, v: [1.35, 1.35, 1.35] }, { t: 0.8, v: [1.10, 1.10, 1.10] }, { t: 2.2, v: [1.0, 1.0, 1.0] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.55, v: [0, 90, 0] }, { t: 1.1, v: [0, 180, 0] }, { t: 1.65, v: [0, 270, 0] }, { t: 2.2, v: [0, 360, 0] }]
      },
      blade_center: { rotation: [{ t: 0.0, v: [-34, 0, 0] }, { t: 0.7, v: [16, 0, 0] }, { t: 1.5, v: [-4, 0, 0] }, { t: 2.2, v: [0, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0.0, v: [-34, 0, 0] }, { t: 0.7, v: [16, 0, 0] }, { t: 1.5, v: [-4, 0, 0] }, { t: 2.2, v: [0, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0.0, v: [-34, 0, 0] }, { t: 0.7, v: [16, 0, 0] }, { t: 1.5, v: [-4, 0, 0] }, { t: 2.2, v: [0, 0, 0] }] }
    });
    b.addAnimation('phase_break', 2.1, false, {
      body_pivot: {
        position: [
          { t: 0.0, v: [0,  0.0, 0] },
          { t: 0.6, v: [0,  5.0, 0] },
          { t: 1.4, v: [0, 13.0, 0] },
          { t: 2.1, v: [0, 16.0, 0] }
        ],
        rotation: [
          { t: 0.0,  v: [ 0,   0,   0] },
          { t: 0.45, v: [ 4,  30,   8] },
          { t: 0.90, v: [-5, -36,  -9] },
          { t: 1.35, v: [ 6,  42,  10] },
          { t: 1.75, v: [-4, -22,  -6] },
          { t: 2.10, v: [ 0,   0,   0] }
        ]
      },
      shell_cage: {
        scale: [{ t: 0.0, v: [1.0, 1.0, 1.0] }, { t: 1.3, v: [1.14, 1.14, 1.14] }, { t: 2.1, v: [1.26, 1.26, 1.26] }]
      },
      core_orb: {
        scale: [{ t: 0.0, v: [1.0, 1.0, 1.0] }, { t: 1.6, v: [1.28, 1.28, 1.28] }, { t: 2.1, v: [1.45, 1.45, 1.45] }]
      },
      head_collar: {
        position: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.5, v: [0, 4, 0] }, { t: 2.1, v: [0, 8, 0] }]
      },
      blade_center: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.1, v: [34, 0, 0] }] },
      blade_left:   { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.1, v: [34, 0, 0] }] },
      blade_right:  { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.1, v: [34, 0, 0] }] }
    });

    summary.p2 = b.saveBbAndTexture('celestial_champion_p2');
  }

  // =========================================================================
  // PHASE 3 — 3-WAY 120° RADIAL ASCENDED MOONGLASS CHALICE + SHADER HEAD ANCHOR
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial Champion P3', 'celestial_champion_p3', 128);
    const b = createMcBuilder('celestial_champion_p3');

    b.group('root', [0, 0, 0]);
    b.group('body_pivot', [0, 34, 0], 'root');
    b.group('lower_spire', [0, 28, 0], 'body_pivot');
    b.group('head_anchor', [0, 47, 0], 'body_pivot');
    b.group('shader_head_preview', [0, 47, 0], 'head_anchor');
    b.group('crown_halo', [0, 72, 0], 'body_pivot');

    // 1. Stepped Multi-Column Inverted Moonglass Pedestal + Armored Obsidian-Slate Chalice (ZERO pointed cones!)
    b.box('pedestal_col_1', 'lower_spire', [0, 20.6, 0], [10.4, 7.6, 10.4], 'moonglassDark',   [0,  0, 0], null, { shade: false });
    b.box('pedestal_col_2', 'lower_spire', [0, 14.6, 0], [ 7.8, 7.8,  7.8], 'moonglass',       [0, 45, 0], null, { shade: false });
    b.box('pedestal_col_3', 'lower_spire', [0,  9.0, 0], [ 5.2, 6.8,  5.2], 'moonglassRidge',  [0,  0, 0], null, { shade: false });
    b.box('pedestal_col_4', 'lower_spire', [0,  4.0, 0], [ 2.8, 5.4,  2.8], 'moonglassBright', [0, 45, 0], null, { shade: false });

    for (let i = 0; i < 3; i++) {
      const ang = (i * 120 + 60) * Math.PI / 180;
      const dx = -Math.sin(ang), dz = -Math.cos(ang);
      b.bar('pedestal_flank_hi_' + i, 'lower_spire',
        [dx * 4.8, 19.8, dz * 4.8], [dx * 3.4, 11.4, dz * 3.4],
        3.4, 3.4, 'moonglass', { shade: false });
      b.bar('pedestal_flank_lo_' + i, 'lower_spire',
        [dx * 3.5, 13.0, dz * 3.5], [dx * 1.9,  6.2, dz * 1.9],
        2.2, 2.2, 'moonglassBright', { shade: false });
    }

    b.box('chalice_core_a', 'lower_spire', [0, 24.0, 0], [14.4, 10.6, 14.4], 'chalicePlate');
    b.box('chalice_core_b', 'lower_spire', [0, 24.4, 0], [11.6, 10.0, 11.6], 'moonRockCracked', [0, 45, 0]);

    for (let i = 0; i < 3; i++) {
      const ang = i * 120;
      const lobeGroup = 'chalice_lobe_' + i;
      b.group(lobeGroup, [0, 24, 0], 'lower_spire', [0, ang, 0]);
      b.box('chalice_skirt_v_' + i,   lobeGroup, [0, 20.6, -7.2], [ 9.8, 9.8, 2.8], 'chalicePlate',  [ 12, 0, 45]);
      b.box('chalice_skirt_tip_' + i, lobeGroup, [0, 15.6, -6.2], [ 4.6, 4.6, 2.4], 'moonRockLight', [ 14, 0, 45]);
      b.box('chalice_lip_' + i,       lobeGroup, [0, 28.6, -6.6], [10.6, 2.4, 2.6], 'moonRockLight', [-16, 0,  0]);
      b.bar('lobe_col_hi_' + i, lobeGroup, [0, 21.2, -5.8], [0, 14.4, -4.6], 3.2, 3.0, 'moonglass',       { shade: false });
      b.bar('lobe_col_lo_' + i, lobeGroup, [0, 15.6, -4.8], [0,  9.4, -3.4], 2.1, 2.0, 'moonglassBright', { shade: false });
    }

    // 2. THREE 120-DEGREE RADIAL SWEEPING MULTI-COLUMN CRESCENT HORNS + BOLD STONE C-CLAMPS!
    function buildRadialP3Horn(anchorName, boneName, angleDeg) {
      b.group(anchorName, [0, 31, 0], 'body_pivot', [0, angleDeg, 0]);
      const HO = [0, 31, -9.5];
      b.group(boneName, HO, anchorName);

      b.bar('clamp_s1_' + boneName, boneName, [0, 30.2,  -2.6], [0, 36.8,  -7.8], 6.4, 5.2, 'clampArmor');
      b.bar('clamp_s2_' + boneName, boneName, [0, 36.4,  -7.2], [0, 33.4, -12.8], 6.0, 5.0, 'moonRockLight');
      b.bar('clamp_s3_' + boneName, boneName, [0, 33.8, -12.4], [0, 26.8, -12.4], 5.4, 4.6, 'clampArmor');
      b.bar('clamp_s4_' + boneName, boneName, [0, 27.2, -12.4], [0, 25.4,  -6.8], 4.6, 4.0, 'moonRock');

      b.bar('horn_col1_' + boneName, boneName, [0, 29.8,  -6.8], [0, 28.4, -15.6], 6.8, 7.0, 'moonglassDark',    { shade: false });
      b.bar('horn_col2_' + boneName, boneName, [0, 28.2, -13.8], [0, 33.8, -22.8], 7.8, 8.0, 'moonglass',        { shade: false });
      b.bar('horn_col3_' + boneName, boneName, [0, 32.2, -21.6], [0, 41.8, -27.4], 6.2, 6.6, 'moonglass',        { shade: false });
      b.bar('horn_col4_' + boneName, boneName, [0, 40.0, -26.6], [0, 50.0, -28.6], 4.8, 5.0, 'moonglassRidge',   { shade: false });
      b.bar('horn_col5_' + boneName, boneName, [0, 48.2, -28.4], [0, 56.4, -27.8], 3.4, 3.6, 'moonglassBright',  { shade: false });
      b.bar('horn_col6_' + boneName, boneName, [0, 54.6, -27.9], [0, 60.4, -27.0], 2.1, 2.3, 'moonglassDiamond', { shade: false });

      b.bar('horn_outer_step_' + boneName, boneName, [0, 27.6, -15.6], [0, 35.4, -25.0], 4.4, 4.6, 'moonglassRidge',  { shade: false });
      b.bar('horn_inner_step_' + boneName, boneName, [0, 32.0, -18.4], [0, 43.4, -25.0], 3.6, 3.8, 'moonglassBright', { shade: false });

      b.bar('horn_spur_a_' + boneName, boneName, [0, 30.8, -12.6], [0, 37.0, -14.8], 3.6, 3.8, 'moonglass',       { shade: false });
      b.bar('horn_spur_b_' + boneName, boneName, [0, 35.6, -14.4], [0, 40.6, -16.0], 2.2, 2.4, 'moonglassBright', { shade: false });

      b.bar('horn_buttress_a_' + boneName, boneName, [0, 26.8, -11.4], [0, 21.8, -17.2], 4.2, 4.4, 'moonglass',       { shade: false });
      b.bar('horn_buttress_b_' + boneName, boneName, [0, 22.8, -16.0], [0, 18.8, -20.8], 2.6, 2.8, 'moonglassBright', { shade: false });
    }

    buildRadialP3Horn('horn_anchor_l', 'horn_left',   60);
    buildRadialP3Horn('horn_anchor_r', 'horn_right', -60);
    buildRadialP3Horn('horn_anchor_b', 'horn_back',  180);

    // 3. Translucent Cloud-Flame Head Preview (hidden in-game and replaced by our custom GLSL shader!)
    b.box('preview_cloud_core', 'shader_head_preview', [ 0.0, 47.4, 0], [17.4, 16.0, 17.4], 'shaderCloud', [0,  0,   0], [ 0.0, 47.4, 0], { shade: false });
    b.box('preview_cloud_top',  'shader_head_preview', [ 0.0, 54.4, 0], [11.8,  8.8, 11.8], 'shaderCloud', [0, 45,   0], [ 0.0, 54.4, 0], { shade: false });
    b.box('preview_cloud_l',    'shader_head_preview', [-6.8, 46.0, 0], [ 9.2, 10.2, 10.2], 'shaderCloud', [0,  0,  12], [-6.8, 46.0, 0], { shade: false });
    b.box('preview_cloud_r',    'shader_head_preview', [ 6.8, 46.0, 0], [ 9.2, 10.2, 10.2], 'shaderCloud', [0,  0, -12], [ 6.8, 46.0, 0], { shade: false });
    b.box('preview_flame_base', 'shader_head_preview', [ 0.0, 44.6, 0], [ 5.8,  6.4,  5.8], 'shaderCore',  [0, 45,   0], [ 0.0, 44.6, 0], { shade: false });
    b.box('preview_flame_tip',  'shader_head_preview', [ 0.0, 49.4, 0], [ 3.4,  4.4,  3.4], 'shaderCore',  [0,  0,   0], [ 0.0, 49.4, 0], { shade: false });

    // 4. Five Hovering Stepped Multi-Column Enlightened Crown Crystals (ZERO pointed meshes!)
    function buildBlockyCrownGem(prefix, center, w, h, d, rotYDeg) {
      const [cx, cy, cz] = center;
      b.box(prefix + '_mid',  'crown_halo', [cx, cy, cz],             [w,        h * 0.48, d       ], 'moonglassDiamond', [0, rotYDeg, 0], null, { shade: false });
      b.box(prefix + '_top',  'crown_halo', [cx, cy + h * 0.34, cz],  [w * 0.62, h * 0.30, d * 0.68], 'moonglassBright',  [0, rotYDeg, 0], null, { shade: false });
      b.box(prefix + '_bot',  'crown_halo', [cx, cy - h * 0.34, cz],  [w * 0.62, h * 0.30, d * 0.68], 'moonglass',        [0, rotYDeg, 0], null, { shade: false });
      b.box(prefix + '_core', 'crown_halo', [cx, cy, cz],             [w * 0.36, h * 0.28, d * 1.10], 'lunarCoreWhite',   [0, rotYDeg, 0], null, { shade: false });
    }
    buildBlockyCrownGem('crown_gem_center', [  0.0, 66.2, -9.2], 4.8, 10.6, 3.6,    0);
    buildBlockyCrownGem('crown_gem_in_l',   [ -8.2, 74.4, -3.4], 4.2,  9.4, 3.2,   24);
    buildBlockyCrownGem('crown_gem_in_r',   [  8.2, 74.4, -3.4], 4.2,  9.4, 3.2,  -24);
    buildBlockyCrownGem('crown_gem_out_l',  [-12.2, 70.4,  6.2], 4.0,  9.0, 3.0,   54);
    buildBlockyCrownGem('crown_gem_out_r',  [ 12.2, 70.4,  6.2], 4.0,  9.0, 3.0,  -54);

    // 5. Phase 3 Animations (all 10 canonical clips — all 3 radial horns flare symmetrically around local X!)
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
    // Seamless P2->P3 ascension: blooms open at +16 where P2 shattered, 3 horns flare, 5 crown diamonds descend!
    b.addAnimation('spawn', 2.4, false, {
      body_pivot: {
        position: [
          { t: 0.0, v: [0, 16.0, 0] },
          { t: 0.7, v: [0, 18.0, 0] },
          { t: 1.6, v: [0,  6.0, 0] },
          { t: 2.4, v: [0,  0.0, 0] }
        ],
        scale: [
          { t: 0.0, v: [0.76, 0.76, 0.76] },
          { t: 0.6, v: [1.06, 1.06, 1.06] },
          { t: 1.4, v: [1.02, 1.02, 1.02] },
          { t: 2.4, v: [1.00, 1.00, 1.00] }
        ]
      },
      horn_left:  { rotation: [{ t: 0.0, v: [-36, 0, 0] }, { t: 0.8, v: [16, 0, 0] }, { t: 1.6, v: [-4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0.0, v: [-36, 0, 0] }, { t: 0.8, v: [16, 0, 0] }, { t: 1.6, v: [-4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0.0, v: [-36, 0, 0] }, { t: 0.8, v: [16, 0, 0] }, { t: 1.6, v: [-4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      crown_halo: {
        position: [{ t: 0.0, v: [0, 32.0, 0] }, { t: 1.4, v: [0, 4.0, 0] }, { t: 2.4, v: [0, 0.0, 0] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.6, v: [0, 90, 0] }, { t: 1.2, v: [0, 180, 0] }, { t: 1.8, v: [0, 270, 0] }, { t: 2.4, v: [0, 360, 0] }],
        scale:    [{ t: 0.0, v: [0.35, 0.35, 0.35] }, { t: 1.2, v: [1.12, 1.12, 1.12] }, { t: 2.4, v: [1.0, 1.0, 1.0] }]
      }
    });
    b.addAnimation('death', 3.5, false, {
      body_pivot: {
        position: [
          { t: 0.0, v: [0,  0.0, 0] },
          { t: 1.4, v: [0, 18.0, 0] },
          { t: 2.6, v: [0, 10.0, 0] },
          { t: 3.5, v: [0, -14.0, 0] }
        ],
        rotation: [
          { t: 0.0, v: [ 0,   0, 0] },
          { t: 0.7, v: [ 0,  90, 0] },
          { t: 1.4, v: [ 4, 180, 0] },
          { t: 2.1, v: [10, 270, 0] },
          { t: 2.8, v: [16, 360, 0] },
          { t: 3.5, v: [22, 450, 0] }
        ],
        scale: [
          { t: 0.0, v: [1.00, 1.00, 1.00] },
          { t: 2.2, v: [1.05, 1.05, 1.05] },
          { t: 3.1, v: [0.55, 0.55, 0.55] },
          { t: 3.5, v: [0.16, 0.16, 0.16] }
        ]
      },
      horn_left:  { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.0, v: [42, 0, 0] }, { t: 3.5, v: [68, 0, 0] }] },
      horn_right: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.0, v: [42, 0, 0] }, { t: 3.5, v: [68, 0, 0] }] },
      horn_back:  { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.0, v: [42, 0, 0] }, { t: 3.5, v: [68, 0, 0] }] },
      crown_halo: {
        position: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.5, v: [0, 12, 0] }, { t: 3.5, v: [0, -18, 0] }],
        rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.875, v: [0, -90, 0] }, { t: 1.75, v: [0, -180, 0] }, { t: 2.625, v: [0, -270, 0] }, { t: 3.5, v: [0, -360, 0] }]
      }
    });

    summary.p3 = b.saveBbAndTexture('celestial_champion_p3');
  }

  return summary;
})();
