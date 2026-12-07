(() => {
  const { openOrCreateFreeTab, createMcBuilder } = globalThis.CelestialMcBB;
  if (!openOrCreateFreeTab) throw new Error('Load celestial_mc_lib.js first!');

  // =========================================================================
  // PHASE 3 (v8 — PURE MULTI-COLUMN / STEPPED CUBOID PRISM COMBINATIONS, ZERO SHARP SPIKES!)
  // =========================================================================
  openOrCreateFreeTab('Celestial Champion P3', 'celestial_champion_p3', 128);
  const b = createMcBuilder('celestial_champion_p3');

  b.group('root', [0, 0, 0]);
  b.group('body_pivot', [0, 34, 0], 'root');
  b.group('lower_spire', [0, 28, 0], 'body_pivot');
  b.group('head_anchor', [0, 47, 0], 'body_pivot');
  b.group('shader_head_preview', [0, 47, 0], 'head_anchor');
  b.group('crown_halo', [0, 72, 0], 'body_pivot');

  // 1. Stepped Multi-Column Inverted Moonglass Pedestal + Armored Twilight-Slate Chalice (ZERO pointed cones!)
  b.box('pedestal_col_1', 'lower_spire', [0, 20.6, 0], [10.4, 7.6, 10.4], 'moonglassDark',   [0,  0, 0], null, { shade: false });
  b.box('pedestal_col_2', 'lower_spire', [0, 14.6, 0], [ 7.8, 7.8,  7.8], 'moonglass',       [0, 45, 0], null, { shade: false });
  b.box('pedestal_col_3', 'lower_spire', [0,  9.0, 0], [ 5.2, 6.8,  5.2], 'moonglassRidge',  [0,  0, 0], null, { shade: false });
  b.box('pedestal_col_4', 'lower_spire', [0,  4.0, 0], [ 2.8, 5.4,  2.8], 'moonglassBright', [0, 45, 0], null, { shade: false });

  // Three offset stepped vertical crystal cluster columns around the pedestal (120° radial at 60°, -60°, 180°)
  for (let i = 0; i < 3; i++) {
    const ang = (i * 120 + 60) * Math.PI / 180;
    const dx = -Math.sin(ang), dz = -Math.cos(ang);
    const rotY = i * 120 + 60;
    b.bar('pedestal_flank_hi_' + i, 'lower_spire',
      [dx * 4.8, 19.8, dz * 4.8], [dx * 3.4, 11.4, dz * 3.4],
      3.4, 3.4, 'moonglass', { shade: false });
    b.bar('pedestal_flank_lo_' + i, 'lower_spire',
      [dx * 3.5, 13.0, dz * 3.5], [dx * 1.9,  6.2, dz * 1.9],
      2.2, 2.2, 'moonglassBright', { shade: false });
  }

  // Central twilight-slate chalice vessel
  b.box('chalice_core_a', 'lower_spire', [0, 24.0, 0], [14.4, 10.6, 14.4], 'chalicePlate');
  b.box('chalice_core_b', 'lower_spire', [0, 24.4, 0], [11.6, 10.0, 11.6], 'moonRockCracked', [0, 45, 0]);

  // 3 Interleaved Armored V-Skirt Lobes + Stepped Crystal Ridge Columns at 0°, +120°, -120°
  for (let i = 0; i < 3; i++) {
    const ang = i * 120;
    const lobeGroup = 'chalice_lobe_' + i;
    b.group(lobeGroup, [0, 24, 0], 'lower_spire', [0, ang, 0]);
    b.box('chalice_skirt_v_' + i,   lobeGroup, [0, 20.6, -7.2], [ 9.8, 9.8, 2.8], 'chalicePlate',  [ 12, 0, 45]);
    b.box('chalice_skirt_tip_' + i, lobeGroup, [0, 15.6, -6.2], [ 4.6, 4.6, 2.4], 'moonRockLight', [ 14, 0, 45]);
    b.box('chalice_lip_' + i,       lobeGroup, [0, 28.6, -6.6], [10.6, 2.4, 2.6], 'moonRockLight', [-16, 0,  0]);
    // Stepped double crystal prism column replacing the pointed valley ridge
    b.bar('lobe_col_hi_' + i, lobeGroup, [0, 21.2, -5.8], [0, 14.4, -4.6], 3.2, 3.0, 'moonglass',       { shade: false });
    b.bar('lobe_col_lo_' + i, lobeGroup, [0, 15.6, -4.8], [0,  9.4, -3.4], 2.1, 2.0, 'moonglassBright', { shade: false });
  }

  // 2. THREE 120° RADIAL SWEEPING CRESCENT HORNS BUILT PURELY FROM STEPPED CRYSTAL PRISM COLUMNS!
  function buildRadialColumnHorn(anchorName, boneName, angleDeg) {
    b.group(anchorName, [0, 31, 0], 'body_pivot', [0, angleDeg, 0]);
    const HO = [0, 31, -9.5];
    b.group(boneName, HO, anchorName);

    // A. Bold Curved Twilight-Slate Stone Collar C-Clamp wrapping CLEARLY OVER & AROUND the horn root!
    b.bar('clamp_s1_' + boneName, boneName, [0, 30.2,  -2.6], [0, 36.8,  -7.8], 6.4, 5.2, 'clampArmor');
    b.bar('clamp_s2_' + boneName, boneName, [0, 36.4,  -7.2], [0, 33.4, -12.8], 6.0, 5.0, 'moonRockLight');
    b.bar('clamp_s3_' + boneName, boneName, [0, 33.8, -12.4], [0, 26.8, -12.4], 5.4, 4.6, 'clampArmor');
    b.bar('clamp_s4_' + boneName, boneName, [0, 27.2, -12.4], [0, 25.4,  -6.8], 4.6, 4.0, 'moonRock');

    // B. Primary Sweeping Crescent Horn: 6 cleanly stepped, overlapping rectangular crystal columns (ZERO pointed needles!)
    b.bar('horn_col1_' + boneName, boneName, [0, 29.8,  -6.8], [0, 28.4, -15.6], 6.8, 7.0, 'moonglassDark',    { shade: false });
    b.bar('horn_col2_' + boneName, boneName, [0, 28.2, -13.8], [0, 33.8, -22.8], 7.8, 8.0, 'moonglass',        { shade: false });
    b.bar('horn_col3_' + boneName, boneName, [0, 32.2, -21.6], [0, 41.8, -27.4], 6.2, 6.6, 'moonglass',        { shade: false });
    b.bar('horn_col4_' + boneName, boneName, [0, 40.0, -26.6], [0, 50.0, -28.6], 4.8, 5.0, 'moonglassRidge',   { shade: false });
    b.bar('horn_col5_' + boneName, boneName, [0, 48.2, -28.4], [0, 56.4, -27.8], 3.4, 3.6, 'moonglassBright',  { shade: false });
    b.bar('horn_col6_' + boneName, boneName, [0, 54.6, -27.9], [0, 60.4, -27.0], 2.1, 2.3, 'moonglassDiamond', { shade: false });

    // Layered stepped crystal flank columns hugging the outer elbow & inner crescent spine for lush MC block depth
    b.bar('horn_outer_step_' + boneName, boneName, [0, 27.6, -15.6], [0, 35.4, -25.0], 4.4, 4.6, 'moonglassRidge',  { shade: false });
    b.bar('horn_inner_step_' + boneName, boneName, [0, 32.0, -18.4], [0, 43.4, -25.0], 3.6, 3.8, 'moonglassBright', { shade: false });

    // C. Basal Inner Upward Crystal Column Pair right outside the C-clamp (matches DST basal tooth cleanly!)
    b.bar('horn_spur_a_' + boneName, boneName, [0, 30.8, -12.6], [0, 37.0, -14.8], 3.6, 3.8, 'moonglass',       { shade: false });
    b.bar('horn_spur_b_' + boneName, boneName, [0, 35.6, -14.4], [0, 40.6, -16.0], 2.2, 2.4, 'moonglassBright', { shade: false });

    // D. Single Clean Chunky Lower Crystal Buttress Column Pair beneath the horn elbow (clean, zero clutter!)
    b.bar('horn_buttress_a_' + boneName, boneName, [0, 26.8, -11.4], [0, 21.8, -17.2], 4.2, 4.4, 'moonglass',       { shade: false });
    b.bar('horn_buttress_b_' + boneName, boneName, [0, 22.8, -16.0], [0, 18.8, -20.8], 2.6, 2.8, 'moonglassBright', { shade: false });
  }

  buildRadialColumnHorn('horn_anchor_l', 'horn_left',   60);
  buildRadialColumnHorn('horn_anchor_r', 'horn_right', -60);
  buildRadialColumnHorn('horn_anchor_b', 'horn_back',  180);

  // 3. Minecraft-Style Translucent Cloud-Flame Head Preview (`shader_head_preview` inside `head_anchor`)
  // Replaced in-game by our custom GPU volumetric cloud-flame shader!
  b.box('preview_cloud_core', 'shader_head_preview', [ 0.0, 47.4, 0], [17.4, 16.0, 17.4], 'shaderCloud', [0,  0,   0], [ 0.0, 47.4, 0], { shade: false });
  b.box('preview_cloud_top',  'shader_head_preview', [ 0.0, 54.4, 0], [11.8,  8.8, 11.8], 'shaderCloud', [0, 45,   0], [ 0.0, 54.4, 0], { shade: false });
  b.box('preview_cloud_l',    'shader_head_preview', [-6.8, 46.0, 0], [ 9.2, 10.2, 10.2], 'shaderCloud', [0,  0,  12], [-6.8, 46.0, 0], { shade: false });
  b.box('preview_cloud_r',    'shader_head_preview', [ 6.8, 46.0, 0], [ 9.2, 10.2, 10.2], 'shaderCloud', [0,  0, -12], [ 6.8, 46.0, 0], { shade: false });
  b.box('preview_flame_base', 'shader_head_preview', [ 0.0, 44.6, 0], [ 5.8,  6.4,  5.8], 'shaderCore',  [0, 45,   0], [ 0.0, 44.6, 0], { shade: false });
  b.box('preview_flame_tip',  'shader_head_preview', [ 0.0, 49.4, 0], [ 3.4,  4.4,  3.4], 'shaderCore',  [0,  0,   0], [ 0.0, 49.4, 0], { shade: false });

  // 4. Five Hovering Stepped Multi-Column Enlightened Crown Crystals (ZERO pointed octahedral meshes!)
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

  // 5. Phase 3 Animations (all 10 canonical clips preserved identically!)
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
      position: [{ t: 0.0, v: [0, 16.0, 0] }, { t: 0.7, v: [0, 18.0, 0] }, { t: 1.6, v: [0, 6.0, 0] }, { t: 2.4, v: [0, 0.0, 0] }],
      scale:    [{ t: 0.0, v: [0.76, 0.76, 0.76] }, { t: 0.6, v: [1.06, 1.06, 1.06] }, { t: 1.4, v: [1.02, 1.02, 1.02] }, { t: 2.4, v: [1.00, 1.00, 1.00] }]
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
      position: [{ t: 0.0, v: [0, 0.0, 0] }, { t: 1.4, v: [0, 18.0, 0] }, { t: 2.6, v: [0, 10.0, 0] }, { t: 3.5, v: [0, -14.0, 0] }],
      rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.7, v: [0, 90, 0] }, { t: 1.4, v: [4, 180, 0] }, { t: 2.1, v: [10, 270, 0] }, { t: 2.8, v: [16, 360, 0] }, { t: 3.5, v: [22, 450, 0] }],
      scale:    [{ t: 0.0, v: [1.0, 1.0, 1.0] }, { t: 2.2, v: [1.05, 1.05, 1.05] }, { t: 3.1, v: [0.55, 0.55, 0.55] }, { t: 3.5, v: [0.16, 0.16, 0.16] }]
    },
    horn_left:  { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.0, v: [42, 0, 0] }, { t: 3.5, v: [68, 0, 0] }] },
    horn_right: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.0, v: [42, 0, 0] }, { t: 3.5, v: [68, 0, 0] }] },
    horn_back:  { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 2.0, v: [42, 0, 0] }, { t: 3.5, v: [68, 0, 0] }] },
    crown_halo: {
      position: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.5, v: [0, 12, 0] }, { t: 3.5, v: [0, -18, 0] }],
      rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 0.875, v: [0, -90, 0] }, { t: 1.75, v: [0, -180, 0] }, { t: 2.625, v: [0, -270, 0] }, { t: 3.5, v: [0, -360, 0] }]
    }
  });

  globalThis.CelestialP3ColumnsResult = b.saveBbAndTexture('celestial_champion_p3');
})();
