(() => {
  const { openOrCreateFreeTab, createMcBuilder } = globalThis.CelestialMcBB;
  if (!openOrCreateFreeTab) throw new Error('Load celestial_mc_lib.js first!');

  const summary = {};

  function buildBlockyGem(b, prefix, bone, center, w, h, d, rotYDeg) {
    const [cx, cy, cz] = center;
    b.box(prefix + '_mid',  bone, [cx, cy, cz],            [w,        h * 0.48, d       ], 'moonglassDiamond', [0, rotYDeg, 0], null, { shade: false });
    b.box(prefix + '_top',  bone, [cx, cy + h * 0.34, cz], [w * 0.62, h * 0.30, d * 0.68], 'moonglassBright',  [0, rotYDeg, 0], null, { shade: false });
    b.box(prefix + '_bot',  bone, [cx, cy - h * 0.34, cz], [w * 0.62, h * 0.30, d * 0.68], 'moonglass',        [0, rotYDeg, 0], null, { shade: false });
    b.box(prefix + '_core', bone, [cx, cy, cz],            [w * 0.36, h * 0.28, d * 1.10], 'lunarCoreWhite',   [0, rotYDeg, 0], null, { shade: false });
  }

  // =========================================================================
  // 1. CELESTIAL MOONGLASS SPIKE — Pure Multi-Column C2 Glacial Porcelain Stalagmite (ZERO pointed meshes!)
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial Moonglass Spike', 'celestial_spike', 128);
    const b = createMcBuilder('celestial_spike');

    b.group('root', [0, 0, 0]);
    b.group('spire', [0, 0, 0], 'root');

    // Cracked obsidian-slate lunar rock socket hugging ground Y=0..6
    b.box('rock_socket_a', 'spire', [0, 2.8, 0], [14.8, 5.6, 14.8], 'moonRockDark', [0, 12, 0]);
    b.box('rock_socket_b', 'spire', [0, 4.4, 0], [11.6, 5.2, 11.6], 'moonRockCracked', [0, 56, 0]);
    for (let i = 0; i < 3; i++) {
      const ang = (i * 120 + 20) * Math.PI / 180;
      const r = 6.2;
      const rotY = -ang * 180 / Math.PI;
      b.box('rock_lip_' + i, 'spire', [Math.cos(ang) * r, 3.6, Math.sin(ang) * r], [5.8, 4.6, 4.4],
        i === 0 ? 'moonRockLight' : 'moonRock', [18, rotY, 0]);
    }
    b.box('fissure_glow', 'spire', [0, 5.2, 0], [8.8, 3.0, 8.8], 'lunarCoreCyan', [0, 45, 0], null, { shade: false });

    // Primary tall 5-tier stepped crystal column stalagmite (Y=2..38.5)
    b.box('main_col_1', 'spire', [0.0,  7.2,  0.0], [10.0, 9.6, 10.0], 'moonglassDark',    [0,  0, 0], null, { shade: false });
    b.box('main_col_2', 'spire', [0.2, 15.2, -0.2], [ 7.8, 9.2,  7.8], 'moonglass',        [0, 45, 0], null, { shade: false });
    b.box('main_col_3', 'spire', [0.4, 23.0, -0.4], [ 5.6, 8.4,  5.6], 'moonglassRidge',   [0,  0, 0], null, { shade: false });
    b.box('main_col_4', 'spire', [0.6, 30.2, -0.6], [ 3.6, 7.6,  3.6], 'moonglassBright',  [0, 45, 0], null, { shade: false });
    b.box('main_col_5', 'spire', [0.8, 36.0, -0.8], [ 2.0, 5.4,  2.0], 'moonglassDiamond', [0,  0, 0], null, { shade: false });

    // Three 120-degree radial stepped 2-column crystal side spurs
    const spurSpecs = [
      { deg:  15, r: 5.0, h: 19.5, w: 3.8, lean: 4.8 },
      { deg: 135, r: 4.8, h: 16.5, w: 3.4, lean: 4.4 },
      { deg: 255, r: 5.2, h: 14.2, w: 3.2, lean: 4.2 }
    ];
    for (let i = 0; i < spurSpecs.length; i++) {
      const s = spurSpecs[i];
      const rad = s.deg * Math.PI / 180;
      const cx = Math.cos(rad), cz = Math.sin(rad);
      const bx = cx * s.r, bz = cz * s.r;
      const mx = bx + cx * (s.lean * 0.56), my = s.h * 0.58, mz = bz + cz * (s.lean * 0.56);
      const tx = bx + cx * s.lean, ty = s.h, tz = bz + cz * s.lean;
      b.bar('side_col_a_' + i, 'spire', [bx, 2.4, bz], [mx, my, mz], s.w, s.w, 'moonglass', { shade: false });
      b.bar('side_col_b_' + i, 'spire', [bx + cx * (s.lean * 0.44), s.h * 0.46, bz + cz * (s.lean * 0.44)], [tx, ty, tz], s.w * 0.62, s.w * 0.62, 'moonglassBright', { shade: false });
    }

    b.addAnimation('emerge', 0.35, false, {
      spire: {
        position: [{ t: 0, v: [0, -36, 0] }, { t: 0.24, v: [0, 2.5, 0] }, { t: 0.35, v: [0, 0, 0] }],
        scale: [{ t: 0, v: [0.65, 0.4, 0.65] }, { t: 0.24, v: [1.06, 1.06, 1.06] }, { t: 0.35, v: [1, 1, 1] }]
      }
    });
    b.addAnimation('idle', 1.2, true, {
      spire: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 0.4, 0] }, { t: 1.2, v: [0, 0, 0] }] }
    });
    b.addAnimation('break', 0.3, false, {
      spire: {
        scale: [{ t: 0, v: [1, 1, 1] }, { t: 0.14, v: [1.14, 0.72, 1.14] }, { t: 0.3, v: [1.26, 0.08, 1.26] }],
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [0, -10, 0] }]
      }
    });

    summary.celestial_spike = b.saveBbAndTexture('celestial_spike');
  }

  // =========================================================================
  // 2. CELESTIAL ENLIGHTENING TRAP / DORMANT ORB CORPSE — Pure Multi-Column C2 Style
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial Enlightening Trap', 'celestial_trap', 128);
    const b = createMcBuilder('celestial_trap');

    b.group('root', [0, 0, 0]);
    b.group('crystal', [0, 14, 0], 'root');
    b.group('pulse_halo', [0, 14, 0], 'root');

    // Radiant white-cyan stepped lunar core cradled at Y=14
    b.box('orb_heart', 'crystal', [0, 14, 0], [8.0, 8.0, 8.0], 'lunarCoreWhite', [0, 45, 0], null, { shade: false });
    buildBlockyGem(b, 'orb_shell', 'crystal', [0, 14, 0], 9.2, 15.6, 9.2, 0);
    b.box('orb_aura', 'crystal', [0, 14, 0], [10.8, 10.8, 10.8], 'lunarCoreCyan', [0, 45, 0], null, { shade: false });

    // Three 120-degree obsidian-slate cradle claws + stepped 2-column crystal wing fins
    for (let i = 0; i < 3; i++) {
      const ang = (i * 120 - 90) * Math.PI / 180;
      const cx = Math.cos(ang), cz = Math.sin(ang);
      const rotY = -ang * 180 / Math.PI + 90;
      b.box('claw_low_' + i, 'crystal', [cx * 6.6, 10.4, cz * 6.6], [5.8, 5.2, 3.2], 'moonRockDark', [24, rotY, 0]);
      b.box('claw_up_' + i,  'crystal', [cx * 7.0, 16.8, cz * 7.0], [5.4, 5.6, 3.0], i === 0 ? 'moonRockCracked' : 'moonRockLight', [-22, rotY, 0]);

      const fang = ((i * 120) - 30) * Math.PI / 180;
      const fx = Math.cos(fang), fz = Math.sin(fang);
      b.bar('trap_fin_a_' + i, 'crystal', [fx * 4.6, 13.0, fz * 4.6], [fx * 7.6, 19.6, fz * 7.6], 3.2, 3.2, 'moonglass',       { shade: false });
      b.bar('trap_fin_b_' + i, 'crystal', [fx * 7.0, 18.4, fz * 7.0], [fx * 9.2, 24.6, fz * 9.2], 2.0, 2.0, 'moonglassBright', { shade: false });
    }

    // Stepped bottom anchor pillar + top blocky crown gem
    b.box('bot_col_a', 'crystal', [0, 5.2, 0], [4.4, 4.2, 4.4], 'moonglassDark',   [0, 45, 0], null, { shade: false });
    b.box('bot_col_b', 'crystal', [0, 2.2, 0], [2.4, 3.4, 2.4], 'moonglassBright', [0,  0, 0], null, { shade: false });
    buildBlockyGem(b, 'top_crown_gem', 'crystal', [0, 26.8, 0], 3.6, 6.4, 3.0, 45);

    // Orbiting 4-crystal blocky rune halo
    for (let i = 0; i < 4; i++) {
      const a = (i * 90) * Math.PI / 180;
      const r = 11.4;
      b.box('halo_gem_mid_' + i, 'pulse_halo', [Math.cos(a) * r, 14.0, Math.sin(a) * r], [2.4, 3.6, 2.4], 'moonglassDiamond', [0, i * 90, 0], null, { shade: false });
      b.box('halo_gem_cap_' + i, 'pulse_halo', [Math.cos(a) * r, 14.0, Math.sin(a) * r], [1.4, 5.2, 1.4], 'moonglassBright',  [0, i * 90, 0], null, { shade: false });
      b.box('halo_arc_' + i, 'pulse_halo', [Math.cos(a + Math.PI / 4) * (r - 0.8), 14.0, Math.sin(a + Math.PI / 4) * (r - 0.8)],
        [5.2, 1.0, 1.0], 'lunarCoreCyan', [0, -(i * 90 + 45), 0], null, { shade: false });
    }

    b.addAnimation('idle', 2.4, true, {
      crystal: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 2.6, 0] }, { t: 2.4, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 90, 0] }, { t: 1.2, v: [0, 180, 0] }, { t: 1.8, v: [0, 270, 0] }, { t: 2.4, v: [0, 360, 0] }]
      },
      pulse_halo: {
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, -90, 0] }, { t: 1.2, v: [0, -180, 0] }, { t: 1.8, v: [0, -270, 0] }, { t: 2.4, v: [0, -360, 0] }],
        scale: [{ t: 0, v: [0.88, 0.88, 0.88] }, { t: 1.2, v: [1.02, 1.02, 1.02] }, { t: 2.4, v: [0.88, 0.88, 0.88] }]
      }
    });
    b.addAnimation('pulse', 1.2, true, {
      crystal: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 3.2, 0] }, { t: 1.2, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [0, 90, 0] }, { t: 0.6, v: [0, 180, 0] }, { t: 0.9, v: [0, 270, 0] }, { t: 1.2, v: [0, 360, 0] }],
        scale: [{ t: 0, v: [1, 1, 1] }, { t: 0.6, v: [1.16, 1.16, 1.16] }, { t: 1.2, v: [1, 1, 1] }]
      },
      pulse_halo: {
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [0, -90, 0] }, { t: 0.6, v: [0, -180, 0] }, { t: 0.9, v: [0, -270, 0] }, { t: 1.2, v: [0, -360, 0] }],
        scale: [{ t: 0, v: [0.92, 1, 0.92] }, { t: 0.6, v: [1.75, 1, 1.75] }, { t: 1.2, v: [0.92, 1, 0.92] }]
      }
    });

    summary.celestial_trap = b.saveBbAndTexture('celestial_trap');
  }

  // =========================================================================
  // 3. CELESTIAL GESTALT (Normal Sleep Lunar Wisp — Pure Stepped Cuboid Wisp)
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial Gestalt', 'celestial_gestalt', 128);
    const b = createMcBuilder('celestial_gestalt');

    b.group('root', [0, 0, 0]);
    b.group('body', [0, 12, 0], 'root');
    b.group('tail', [0, 12, 5.5], 'body');
    b.group('tail_tip', [0, 11.6, 13.5], 'tail');

    b.box('spirit_core',     'body', [0, 12.6, -2.0], [ 8.2,  8.2,  8.6], 'lunarCoreWhite', [0, 0, 0], null, { shade: false });
    b.box('spirit_shroud_a', 'body', [0, 13.0, -1.6], [11.2, 10.6, 11.0], 'shaderCloud',    [0, 0, 0], null, { shade: false });
    b.box('spirit_shroud_b', 'body', [0, 14.2, -0.8], [12.4,  8.4,  9.2], 'lunarCoreCyan',  [0, 0, 0], null, { shade: false });
    b.box('eye_l', 'body', [ 2.5, 13.0, -7.2], [2.0, 3.2, 0.9], 'lunarDark', [0, 0, 0], null, { shade: false });
    b.box('eye_r', 'body', [-2.5, 13.0, -7.2], [2.0, 3.2, 0.9], 'lunarDark', [0, 0, 0], null, { shade: false });

    // Stepped ethereal cheek wisp blocks
    for (const s of [-1, 1]) {
      const side = s < 0 ? 'r' : 'l';
      b.bar('wisp_a_' + side, 'body', [s * 5.2, 13.6, -0.4], [s * 8.2, 15.0, 4.4], 2.6, 2.4, 'shaderCloud',   { shade: false });
      b.bar('wisp_b_' + side, 'body', [s * 7.6, 14.8,  3.6], [s * 9.8, 15.8, 8.2], 1.6, 1.6, 'lunarCoreCyan', { shade: false });
    }

    // Stepped cuboid spirit tail
    b.box('tail_core_a', 'tail',     [0, 12.0,  8.4], [5.8, 5.4, 7.6], 'lunarCoreWhite', [0, 0, 0], null, { shade: false });
    b.box('tail_mist_a', 'tail',     [0, 12.0,  8.6], [8.2, 7.4, 9.2], 'shaderCloud',    [0, 0, 0], null, { shade: false });
    b.box('tail_col_b',  'tail_tip', [0, 11.6, 15.6], [5.4, 4.8, 6.4], 'shaderCloud',    [0, 0, 0], null, { shade: false });
    b.box('tail_col_c',  'tail_tip', [0, 11.2, 21.0], [3.2, 2.8, 5.6], 'lunarCoreCyan',  [0, 0, 0], null, { shade: false });

    b.addAnimation('fly', 0.8, true, {
      body: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.4, v: [0, 2.2, 0] }, { t: 0.8, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, -4] }, { t: 0.4, v: [0, 0, 4] }, { t: 0.8, v: [0, 0, -4] }]
      },
      tail:     { rotation: [{ t: 0, v: [0, -14, 0] }, { t: 0.4, v: [0, 14, 0] }, { t: 0.8, v: [0, -14, 0] }] },
      tail_tip: { rotation: [{ t: 0, v: [0, 18, 0] }, { t: 0.4, v: [0, -18, 0] }, { t: 0.8, v: [0, 18, 0] }] }
    });

    summary.celestial_gestalt = b.saveBbAndTexture('celestial_gestalt');
  }

  // =========================================================================
  // 4. CELESTIAL GREATER GESTALT GUARD — Pure Multi-Column Horned C2 Guard
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial Greater Gestalt Guard', 'celestial_gestalt_guard', 128);
    const b = createMcBuilder('celestial_gestalt_guard');

    b.group('root', [0, 0, 0]);
    b.group('body', [0, 13, 0], 'root');
    b.group('tail', [0, 12.5, 6.5], 'body');
    b.group('tail_tip', [0, 12.0, 15.5], 'tail');

    b.box('guard_core',   'body', [0, 13.6, -2.2], [ 9.8,  9.8, 10.2], 'lunarCoreWhite', [0, 0, 0], null, { shade: false });
    b.box('guard_shroud', 'body', [0, 14.0, -1.8], [13.2, 12.4, 12.6], 'shaderCloud',    [0, 0, 0], null, { shade: false });
    b.box('visor_brow',   'body', [0, 16.6, -7.8], [10.4,  3.2,  3.2], 'clampArmor',     [14, 0, 0]);
    b.box('visor_mask',   'body', [0, 13.6, -7.8], [ 8.8,  4.4,  2.0], 'moonRockDark',   [ 0, 0, 0]);
    b.box('eye_l', 'body', [ 2.7, 13.8, -8.8], [2.4, 3.0, 0.9], 'runeGlow', [0, 0, -12], null, { shade: false });
    b.box('eye_r', 'body', [-2.7, 13.8, -8.8], [2.4, 3.0, 0.9], 'runeGlow', [0, 0,  12], null, { shade: false });
    b.box('collar_l', 'body', [ 6.4, 10.6, -2.0], [3.2, 4.4, 7.6], 'chalicePlate', [0,  10, -18]);
    b.box('collar_r', 'body', [-6.4, 10.6, -2.0], [3.2, 4.4, 7.6], 'chalicePlate', [0, -10,  18]);

    // Central stepped crystal crest column pair
    b.bar('horn_mid_a', 'body', [0, 18.2, -3.4], [0, 24.0, -1.0], 3.8, 3.4, 'moonglass',       { shade: false });
    b.bar('horn_mid_b', 'body', [0, 23.0, -1.4], [0, 28.8,  1.2], 2.3, 2.2, 'moonglassBright', { shade: false });

    // Twin sweeping 3-column glacial-porcelain side horns + stepped jaw blocks
    for (const s of [-1, 1]) {
      const side = s < 0 ? 'r' : 'l';
      b.bar('horn_side_1_' + side, 'body', [s *  5.6, 15.8, -3.0], [s * 10.6, 19.2, -1.4], 3.8, 3.8, 'moonglassDark',   { shade: false });
      b.bar('horn_side_2_' + side, 'body', [s *  9.8, 18.6, -1.6], [s * 13.8, 24.0,  1.0], 2.9, 2.9, 'moonglass',       { shade: false });
      b.bar('horn_side_3_' + side, 'body', [s * 13.2, 23.2,  0.6], [s * 15.6, 28.4,  2.8], 1.9, 1.9, 'moonglassBright', { shade: false });
      b.bar('jaw_col_' + side,     'body', [s *  4.8,  9.6, -5.6], [s *  6.2,  7.8, -9.6], 2.4, 2.4, 'moonglassBright', { shade: false });
    }

    // Undulating stepped tail + 2-column dorsal crystal fin
    b.box('tail_core_a', 'tail', [0, 12.6, 10.0], [7.2, 6.6,  9.2], 'lunarCoreWhite', [0, 0, 0], null, { shade: false });
    b.box('tail_mist_a', 'tail', [0, 12.6, 10.2], [9.8, 8.8, 10.8], 'shaderCloud',    [0, 0, 0], null, { shade: false });
    b.bar('dorsal_col_a', 'tail', [0, 16.6,  9.0], [0, 21.6, 12.4], 2.6, 4.2, 'moonglass',       { shade: false });
    b.bar('dorsal_col_b', 'tail', [0, 20.8, 11.8], [0, 24.8, 15.0], 1.8, 2.6, 'moonglassBright', { shade: false });
    b.box('tail_col_b', 'tail_tip', [0, 12.0, 18.2], [6.4, 5.6, 7.6], 'shaderCloud',   [0, 0, 0], null, { shade: false });
    b.box('tail_col_c', 'tail_tip', [0, 11.4, 24.6], [3.8, 3.4, 6.8], 'lunarCoreCyan', [0, 0, 0], null, { shade: false });

    b.addAnimation('fly', 0.8, true, {
      body: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.4, v: [0, 2.4, 0] }, { t: 0.8, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, -5] }, { t: 0.4, v: [0, 0, 5] }, { t: 0.8, v: [0, 0, -5] }]
      },
      tail:     { rotation: [{ t: 0, v: [0, -16, 0] }, { t: 0.4, v: [0, 16, 0] }, { t: 0.8, v: [0, -16, 0] }] },
      tail_tip: { rotation: [{ t: 0, v: [0, 20, 0] }, { t: 0.4, v: [0, -20, 0] }, { t: 0.8, v: [0, 20, 0] }] }
    });

    summary.celestial_gestalt_guard = b.saveBbAndTexture('celestial_gestalt_guard');
  }

  // =========================================================================
  // 5. ENLIGHTENED CROWN — 5 Stepped Multi-Column C2 Crown Crystals (Matches P3!)
  // =========================================================================
  {
    openOrCreateFreeTab('Enlightened Crown', 'enlightened_crown', 128);
    const b = createMcBuilder('enlightened_crown');

    b.group('root', [0, 0, 0]);
    b.group('crown_ring', [0, 9.0, 0], 'root');

    for (let i = 0; i < 5; i++) {
      const ang = (i / 5) * Math.PI * 2 - Math.PI / 2;
      const r = 6.2;
      const x = Math.cos(ang) * r;
      const z = Math.sin(ang) * r;
      const rotY = -ang * 180 / Math.PI + 90;
      const isCenter = (i === 0);
      const yOff = isCenter ? 1.1 : (i === 1 || i === 4 ? 0.2 : -0.5);
      const w = isCenter ? 3.2 : 2.6;
      const h = isCenter ? 6.8 : 5.6;
      const d = isCenter ? 2.2 : 1.8;
      buildBlockyGem(b, 'crown_gem_' + i, 'crown_ring', [x, 9.0 + yOff, z], w, h, d, rotY);
    }

    b.addAnimation('orbit', 4.0, true, {
      crown_ring: {
        rotation: [
          { t: 0.0, v: [0,   0, 0] },
          { t: 1.0, v: [0,  90, 0] },
          { t: 2.0, v: [0, 180, 0] },
          { t: 3.0, v: [0, 270, 0] },
          { t: 4.0, v: [0, 360, 0] }
        ],
        position: [
          { t: 0.0, v: [0, 0.0, 0] },
          { t: 2.0, v: [0, 1.4, 0] },
          { t: 4.0, v: [0, 0.0, 0] }
        ]
      }
    });

    summary.enlightened_crown = b.saveBbAndTexture('enlightened_crown');
  }

  globalThis.CelestialExtrasV8Summary = summary;
})();
