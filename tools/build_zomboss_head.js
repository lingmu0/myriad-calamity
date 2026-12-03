(() => {
  const { setupGeckoProject, createBuilder, frameCamera } = globalThis.ZombossBB;

  setupGeckoProject('Zomboss Head', 'zomboss_head', 1024);

  const palette = {
    zombieGreen:   { color: [116, 146, 82],  noise: 6, edge: 16, kind: 'zombieMetal' },
    zombieDark:    { color: [76, 98, 56],    noise: 6, edge: 14, kind: 'zombieMetal' },
    zombieLight:   { color: [148, 174, 102], noise: 5, edge: 16, kind: 'zombieMetal' },
    gunmetal:      { color: [62, 70, 82],    noise: 5, edge: 18, kind: 'metal' },
    gunmetalDark:  { color: [36, 42, 52],    noise: 4, edge: 14, kind: 'steel' },
    steelLight:    { color: [128, 140, 152], noise: 4, edge: 20, kind: 'steel' },
    brass:         { color: [182, 134, 64],  noise: 5, edge: 20, kind: 'brass' },
    copper:        { color: [174, 98, 56],   noise: 5, edge: 16, kind: 'brass' },
    hazard:        { color: [224, 174, 42],  alt: [32, 36, 42], noise: 4, edge: 12, kind: 'hazard' },
    visor:         { color: [18, 22, 26],    noise: 2, edge: 6,  kind: 'steel' },
    opticGlow:     { color: [255, 206, 62],  noise: 2, edge: 0,  kind: 'glow' },
    opticCore:     { color: [255, 250, 212], noise: 1, edge: 0,  kind: 'glow' },
    beaconRed:     { color: [242, 68, 52],   noise: 2, edge: 0,  kind: 'glow' },
    throatGlow:    { color: [255, 134, 42],  noise: 3, edge: 0,  kind: 'glow' },
    brainPink:     { color: [204, 114, 136], noise: 6, edge: 8,  kind: 'brain' },
    brainDeep:     { color: [158, 72, 98],   noise: 6, edge: 8,  kind: 'brain' },
    domeGlass:     { color: [116, 198, 206], noise: 3, edge: 10, kind: 'glass' },
    toothIvory:    { color: [228, 214, 174], noise: 5, edge: 12, kind: 'stone' },
    toothRoot:     { color: [164, 146, 102], noise: 5, edge: 10, kind: 'stone' },
    mouthDark:     { color: [28, 24, 24],    noise: 3, edge: 4,  kind: 'steel' }
  };

  // Coordinates: 16 BB units = 1 unscaled block (runtime multiplies by HEAD_SCALE = 1.2).
  // Front faces -Z (North), mouth opening around (0, 12.8, -36), total width ~76, height ~66, depth ~76.
  const b = createBuilder(palette, 1024, 1.25);

  // Skeleton
  b.group('head_root', [0, 12.8, 0]);
  b.group('cranium', [0, 24, 0], 'head_root');
  b.group('brain_dome', [0, 50, 0], 'cranium');
  b.group('brow_left', [16, 45, -34], 'cranium');
  b.group('brow_right', [-16, 45, -34], 'cranium');
  b.group('optic_left', [15.5, 35.5, -33.5], 'cranium');
  b.group('optic_right', [-15.5, 35.5, -33.5], 'cranium');
  b.group('ear_left', [38, 33, -1], 'cranium');
  b.group('ear_right', [-38, 33, -1], 'cranium');
  b.group('throat_cannon', [0, 15, -14], 'cranium');
  b.group('jaw', [0, 15, 6], 'head_root');
  b.group('jaw_piston_left', [25, 22, -6], 'cranium');
  b.group('jaw_piston_right', [-25, 22, -6], 'cranium');

  // === 1. CRANIUM & ZOMBOT FACEPLATE ===
  // Main upper skull core & inner mouth roof
  b.box('skull_core', 'cranium', [0, 34, 2], [58, 30, 58], 'zombieGreen');
  b.box('skull_upper_brow', 'cranium', [0, 46.5, -6], [62, 9, 54], 'zombieGreen');
  b.box('skull_forehead_plate', 'cranium', [0, 48, -32.5], [50, 8, 5], 'gunmetal');
  b.box('skull_forehead_hazard', 'cranium', [0, 51.2, -34.2], [32, 3, 2.5], 'hazard');
  b.box('skull_mouth_roof', 'cranium', [0, 19.5, -16], [42, 4, 34], 'mouthDark');
  b.box('skull_mouth_back', 'cranium', [0, 15, 10], [44, 22, 16], 'gunmetalDark');

  // Heavy riveted side cranial armor plates & cheek guards
  for (const sign of [-1, 1]) {
    const tag = sign > 0 ? 'l' : 'r';
    b.box('temple_armor_' + tag, 'cranium', [sign * 32.5, 36, 0], [9, 26, 56], 'gunmetal');
    b.box('temple_trim_' + tag, 'cranium', [sign * 37.2, 37, -3], [2.5, 18, 44], 'gunmetalDark');
    b.box('cheekbone_' + tag, 'cranium', [sign * 25.5, 24.5, -24.5], [15, 11, 19], 'zombieDark', [0, -sign * 10, 0]);
    b.box('cheek_flange_' + tag, 'cranium', [sign * 31, 21, -16], [7, 13, 24], 'gunmetal', [0, -sign * 8, sign * 6]);
    b.box('cheek_stripe_' + tag, 'cranium', [sign * 34.8, 22, -17], [1.6, 4.5, 18], 'hazard', [0, -sign * 8, sign * 6]);
    b.box('cheek_rivet_a_' + tag, 'cranium', [sign * 34, 28, -28], [2.2, 2.2, 2.2], 'steelLight');
    b.box('cheek_rivet_b_' + tag, 'cranium', [sign * 34, 19, -25], [2.2, 2.2, 2.2], 'steelLight');
    // Upper maxillary lip ridge
    b.box('upper_lip_side_' + tag, 'cranium', [sign * 19.5, 19.5, -31.5], [15, 6.5, 9], 'zombieGreen', [0, -sign * 6, 0]);
  }
  b.box('upper_lip_center', 'cranium', [0, 20.5, -33.8], [26, 6, 7.5], 'zombieLight');

  // Sculpted zombie nose bridge & sunken nostrils
  b.box('nose_bridge', 'cranium', [0, 32, -33.5], [8, 12, 8.5], 'zombieLight', [-8, 0, 0]);
  b.box('nose_tip', 'cranium', [0, 26.5, -36.2], [9.5, 5.5, 6], 'zombieGreen');
  b.box('nostril_l', 'cranium', [2.6, 25.8, -38.8], [2.4, 2.6, 1.8], 'visor');
  b.box('nostril_r', 'cranium', [-2.6, 25.8, -38.8], [2.4, 2.6, 1.8], 'visor');

  // Deep visor recess behind both eyes
  b.box('visor_cavity', 'cranium', [0, 36, -31.5], [52, 16, 5], 'visor');
  b.box('visor_bridge', 'cranium', [0, 36.5, -33.5], [7, 15, 5], 'gunmetalDark');

  // Jagged upper mechanical-zombie teeth
  const upperTeethX = [-17.5, -11.5, -5.2, 1.2, 7.6, 14.2, 19.2];
  upperTeethX.forEach((tx, i) => {
    const h = (i === 0 || i === 6) ? 6.2 : (i % 2 === 0 ? 5.2 : 4.2);
    const rotZ = (i - 3) * 2.5;
    b.box('tooth_up_' + i, 'cranium', [tx, 16.4 - (h - 4.2) * 0.35, -34.8], [4.2, h, 3.6], i % 3 === 1 ? 'toothRoot' : 'toothIvory', [4, 0, rotZ]);
  });

  // Rear engine block, heat sinks, exhaust stacks & coolant pipes (+Z)
  b.box('occipital_housing', 'cranium', [0, 35, 32.5], [52, 28, 10], 'gunmetal');
  b.box('occipital_vent_core', 'cranium', [0, 34, 37.2], [32, 18, 4], 'gunmetalDark');
  for (let i = 0; i < 4; i++) {
    b.box('occipital_slat_' + i, 'cranium', [0, 27 + i * 4.6, 39], [28, 2.0, 2.2], 'steelLight');
  }
  b.box('occipital_reactor', 'cranium', [0, 44.5, 37.5], [14, 5, 3.2], 'throatGlow', [0, 0, 0], null, { shade: false });
  for (const sign of [-1, 1]) {
    const tag = sign > 0 ? 'l' : 'r';
    b.box('exhaust_stack_' + tag, 'cranium', [sign * 21, 45, 35.5], [6.5, 19, 6.5], 'gunmetalDark', [14, 0, sign * 8]);
    b.box('exhaust_cap_' + tag, 'cranium', [sign * 22.3, 54.5, 37.8], [7.8, 3, 7.8], 'copper', [14, 0, sign * 8]);
    b.bar('coolant_pipe_' + tag, 'cranium', [sign * 15, 22, 34], [sign * 24, 46, 26], 3.2, 3.2, 'copper');
    b.bar('rear_strut_' + tag, 'cranium', [sign * 26, 24, 30], [sign * 28, 48, 14], 3.0, 3.0, 'brass');
  }

  // === 2. EXPOSED CEREBRAL BRAIN-DOME COCKPIT (TOP OF HEAD) ===
  b.box('crown_collar', 'brain_dome', [0, 51, 0], [60, 4.5, 58], 'gunmetal');
  b.box('crown_rim', 'brain_dome', [0, 53.5, 0], [54, 3.5, 52], 'brass');
  // Convoluted biomechanical brain lobes inside the dome
  b.box('brain_lobe_l', 'brain_dome', [10.5, 58.2, 0], [18, 9.5, 34], 'brainPink', [0, 0, -4]);
  b.box('brain_lobe_r', 'brain_dome', [-10.5, 58.2, 0], [18, 9.5, 34], 'brainPink', [0, 0, 4]);
  b.box('brain_ridge_l1', 'brain_dome', [11, 62.2, -9], [14, 3.8, 13], 'brainDeep', [8, 6, -6]);
  b.box('brain_ridge_r1', 'brain_dome', [-11, 62.2, -9], [14, 3.8, 13], 'brainDeep', [8, -6, 6]);
  b.box('brain_ridge_l2', 'brain_dome', [10.5, 62.0, 8], [14, 3.8, 14], 'brainPink', [-8, -6, -6]);
  b.box('brain_ridge_r2', 'brain_dome', [-10.5, 62.0, 8], [14, 3.8, 14], 'brainPink', [-8, 6, 6]);
  b.box('brain_stem_core', 'brain_dome', [0, 57, 0], [7, 8, 30], 'brainDeep');
  // Armored glass ribs & containment dome canopy
  b.box('dome_glass_top', 'brain_dome', [0, 64.5, 0], [34, 2.2, 34], 'domeGlass');
  b.box('dome_glass_front', 'brain_dome', [0, 59.5, -21.5], [38, 9.5, 2.0], 'domeGlass', [-16, 0, 0]);
  b.box('dome_glass_back', 'brain_dome', [0, 59.5, 21.5], [38, 9.5, 2.0], 'domeGlass', [16, 0, 0]);
  b.box('dome_glass_l', 'brain_dome', [22.5, 59.5, 0], [2.0, 9.5, 38], 'domeGlass', [0, 0, 16]);
  b.box('dome_glass_r', 'brain_dome', [-22.5, 59.5, 0], [2.0, 9.5, 38], 'domeGlass', [0, 0, -16]);
  // Steel cross-ribs strapping down the brain dome
  b.box('dome_rib_center_z', 'brain_dome', [0, 65.4, 0], [4.2, 2.6, 45], 'gunmetal');
  b.box('dome_rib_center_x', 'brain_dome', [0, 65.4, 0], [45, 2.6, 4.2], 'gunmetal');
  b.box('dome_beacon_base', 'brain_dome', [0, 67.2, 0], [8, 2.5, 8], 'brass');
  b.box('dome_beacon_core', 'brain_dome', [0, 69.2, 0], [4.6, 3.2, 4.6], 'beaconRed', [0, 0, 0], null, { shade: false });
  for (const sign of [-1, 1]) {
    const tag = sign > 0 ? 'l' : 'r';
    b.bar('dome_electrode_' + tag, 'brain_dome', [sign * 21, 53, -15], [sign * 27, 67, -18], 2.2, 2.2, 'copper');
    b.box('dome_electrode_tip_' + tag, 'brain_dome', [sign * 27.5, 68, -18.3], [3.6, 3.6, 3.6], 'opticGlow', [0, 0, 0], null, { shade: false });
  }

  // === 3. ARTICULATED ANGRY BROWS & GLOWING OPTICS ===
  for (const sign of [-1, 1]) {
    const side = sign > 0 ? 'left' : 'right';
    const bx = sign * 15.5;
    b.box('brow_plate_' + side, 'brow_' + side, [bx, 45.2, -35.8], [22, 4.8, 5.2], 'gunmetal', [0, 0, sign * 11]);
    b.box('brow_trim_' + side, 'brow_' + side, [bx, 47.4, -36.8], [20, 2.0, 2.4], 'hazard', [0, 0, sign * 11]);
    b.box('brow_piston_' + side, 'brow_' + side, [bx + sign * 6, 47.5, -34], [2.8, 5, 2.8], 'steelLight');

    b.box('optic_bezel_' + side, 'optic_' + side, [bx, 35.5, -34.2], [20.5, 13.5, 3.6], 'steelLight');
    b.box('optic_inner_ring_' + side, 'optic_' + side, [bx, 35.5, -35.4], [17.5, 10.6, 2.4], 'gunmetalDark');
    b.box('optic_lens_' + side, 'optic_' + side, [bx, 35.5, -36.3], [15.4, 8.6, 1.8], 'opticGlow', [0, 0, 0], null, { shade: false });
    b.box('optic_pupil_' + side, 'optic_' + side, [bx - sign * 1.2, 35.5, -37.1], [5.8, 5.8, 1.2], 'opticCore', [0, 0, 0], null, { shade: false });
    b.box('optic_shutter_top_' + side, 'optic_' + side, [bx, 39.2, -36.8], [16.2, 2.4, 1.6], 'gunmetal');
  }

  // === 4. TEMPLE TURBINES & TESLA ANTENNAE ===
  for (const sign of [-1, 1]) {
    const side = sign > 0 ? 'left' : 'right';
    b.box('ear_hub_' + side, 'ear_' + side, [sign * 39.5, 33, -1], [6, 15, 15], 'gunmetalDark');
    b.box('ear_cap_' + side, 'ear_' + side, [sign * 42.8, 33, -1], [2.8, 10, 10], 'brass');
    b.box('ear_mast_' + side, 'ear_' + side, [sign * 42, 46, -1], [2.6, 18, 2.6], 'steelLight');
    b.box('ear_coil_a_' + side, 'ear_' + side, [sign * 42, 44, -1], [5.2, 2.2, 5.2], 'copper');
    b.box('ear_coil_b_' + side, 'ear_' + side, [sign * 42, 49, -1], [4.6, 2.2, 4.6], 'copper');
    b.box('ear_beacon_' + side, 'ear_' + side, [sign * 42, 56.5, -1], [4.2, 4.2, 4.2], 'beaconRed', [0, 0, 0], null, { shade: false });
  }

  // === 5. ELEMENTAL THROAT CANNON (INSIDE MOUTH) ===
  b.box('throat_barrel_outer', 'throat_cannon', [0, 14.5, -13], [22, 15, 22], 'gunmetalDark');
  b.box('throat_barrel_ring', 'throat_cannon', [0, 14.5, -24.5], [20, 13, 3.5], 'copper');
  b.box('throat_furnace_core', 'throat_cannon', [0, 14.5, -23.2], [14, 9, 4], 'throatGlow', [0, 0, 0], null, { shade: false });

  // === 6. HEAVY HYDRAULIC HINGED JAW ===
  b.box('jaw_base', 'jaw', [0, 5.2, -13.5], [46, 10.4, 44], 'zombieDark');
  b.box('jaw_chin_guard', 'jaw', [0, 6.2, -35.8], [38, 10.6, 7.5], 'gunmetal');
  b.box('jaw_chin_bumper', 'jaw', [0, 3.0, -38.8], [28, 4.8, 3.5], 'hazard');
  b.box('jaw_inner_floor', 'jaw', [0, 10.5, -16], [36, 2.5, 34], 'mouthDark');
  for (const sign of [-1, 1]) {
    const tag = sign > 0 ? 'l' : 'r';
    b.box('jaw_side_rail_' + tag, 'jaw', [sign * 24.5, 10.5, -12], [6.5, 11, 38], 'gunmetal');
    b.box('jaw_hinge_drum_' + tag, 'jaw', [sign * 27.5, 15, 6], [6, 9, 9], 'brass');
    b.box('jaw_piston_cyl_' + tag, 'jaw_piston_' + (sign > 0 ? 'left' : 'right'), [sign * 26, 20, -6], [4.2, 12, 4.2], 'steelLight', [-18, 0, 0]);
    b.box('jaw_piston_rod_' + tag, 'jaw_piston_' + (sign > 0 ? 'left' : 'right'), [sign * 26, 13.5, -8.2], [2.4, 9, 2.4], 'brass', [-18, 0, 0]);
  }
  const lowerTeethX = [-15.2, -9.2, -3.0, 3.4, 9.8, 15.8];
  lowerTeethX.forEach((tx, i) => {
    const h = (i === 0 || i === 5) ? 5.6 : 4.4;
    b.box('tooth_low_' + i, 'jaw', [tx, 12.2 + (h - 4.4) * 0.35, -34.2], [4.0, h, 3.4], i % 2 === 0 ? 'toothIvory' : 'toothRoot', [-5, 0, (i - 2.5) * 2]);
  });

  const stats = b.buildAndTexture('zomboss_head');

  // === GECKOLIB ANIMATIONS ===
  // Blockbench X rotation: positive pitches -Z UP, negative pitches -Z DOWN (opens jaw down!)
  // 1. Emerge (0.9s = 18 ticks)
  b.addAnimation('emerge', 0.9, false, {
    head_root: {
      position: [
        { t: 0.0, v: [0, -6, 14] },
        { t: 0.55, v: [0, 1.5, -2], easing: 'easeOutCubic' },
        { t: 0.75, v: [0, -0.8, 1.2], easing: 'easeInOutQuad' },
        { t: 0.9, v: [0, 0, 0], easing: 'easeOutSine' }
      ],
      rotation: [
        { t: 0.0, v: [12, 0, 0] },
        { t: 0.55, v: [-4, 0, 0], easing: 'easeOutBack' },
        { t: 0.9, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    jaw: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.45, v: [-10, 0, 0], easing: 'easeOutQuad' },
        { t: 0.9, v: [-3, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    brow_left: {
      rotation: [
        { t: 0.0, v: [0, 0, -8] },
        { t: 0.9, v: [0, 0, 4], easing: 'easeOutCubic' }
      ]
    },
    brow_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 8] },
        { t: 0.9, v: [0, 0, -4], easing: 'easeOutCubic' }
      ]
    },
    ear_left: {
      rotation: [
        { t: 0.0, v: [0, 0, -22] },
        { t: 0.65, v: [0, 0, 8], easing: 'easeOutBack' },
        { t: 0.9, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    ear_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 22] },
        { t: 0.65, v: [0, 0, -8], easing: 'easeOutBack' },
        { t: 0.9, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    }
  });

  // 2. Spit (1.2s, orb launches at t = 0.40s -> synced with Zomboss age 18..42, ORB_RELEASE = 26)
  b.addAnimation('spit', 1.2, false, {
    head_root: {
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.30, v: [0, 2.5, 8], easing: 'easeInQuad' },
        { t: 0.42, v: [0, -1.5, -7], easing: 'easeOutExpo' },
        { t: 0.65, v: [0, 1.0, 5], easing: 'easeOutQuad' },
        { t: 1.2, v: [0, 0, 0], easing: 'easeInOutSine' }
      ],
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.30, v: [14, 0, 0], easing: 'easeInCubic' },
        { t: 0.42, v: [-10, 0, 0], easing: 'easeOutExpo' },
        { t: 0.68, v: [4, 0, 0], easing: 'easeOutQuad' },
        { t: 1.2, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    jaw: {
      rotation: [
        { t: 0.0, v: [-3, 0, 0] },
        { t: 0.30, v: [-38, 0, 0], easing: 'easeOutBack' },
        { t: 0.45, v: [-46, 0, 0], easing: 'easeOutQuad' },
        { t: 0.78, v: [2, 0, 0], easing: 'easeInExpo' },
        { t: 0.95, v: [-7, 0, 0], easing: 'easeOutBounce' },
        { t: 1.2, v: [-2, 0, 0], easing: 'easeOutSine' }
      ]
    },
    jaw_piston_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.42, v: [-20, 0, 0], easing: 'easeOutQuad' },
        { t: 0.85, v: [0, 0, 0], easing: 'easeInOutQuad' }
      ]
    },
    jaw_piston_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.42, v: [-20, 0, 0], easing: 'easeOutQuad' },
        { t: 0.85, v: [0, 0, 0], easing: 'easeInOutQuad' }
      ]
    },
    throat_cannon: {
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.32, v: [0, 0, -6], easing: 'easeOutCubic' },
        { t: 0.45, v: [0, 0, 2], easing: 'easeOutExpo' },
        { t: 1.0, v: [0, 0, 0], easing: 'easeInOutSine' }
      ],
      scale: [
        { t: 0.0, v: [1, 1, 1] },
        { t: 0.34, v: [1.18, 1.18, 1.18], easing: 'easeOutQuad' },
        { t: 0.46, v: [1.26, 1.26, 0.9], easing: 'easeOutExpo' },
        { t: 1.0, v: [1, 1, 1], easing: 'easeInOutSine' }
      ]
    },
    brow_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 2] },
        { t: 0.32, v: [0, 0, 14], easing: 'easeInQuad' },
        { t: 0.55, v: [0, 0, 10], easing: 'easeOutQuad' },
        { t: 1.2, v: [0, 0, 2], easing: 'easeInOutSine' }
      ]
    },
    brow_right: {
      rotation: [
        { t: 0.0, v: [0, 0, -2] },
        { t: 0.32, v: [0, 0, -14], easing: 'easeInQuad' },
        { t: 0.55, v: [0, 0, -10], easing: 'easeOutQuad' },
        { t: 1.2, v: [0, 0, -2], easing: 'easeInOutSine' }
      ]
    },
    ear_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.32, v: [18, 0, -16], easing: 'easeInQuad' },
        { t: 0.5, v: [-12, 0, 10], easing: 'easeOutBack' },
        { t: 1.2, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    ear_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.32, v: [18, 0, 16], easing: 'easeInQuad' },
        { t: 0.5, v: [-12, 0, -10], easing: 'easeOutBack' },
        { t: 1.2, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    }
  });

  // 3. Idle (2.4s loop)
  b.addAnimation('idle', 2.4, true, {
    head_root: {
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 1.2, v: [0, 1.8, -0.8], easing: 'easeInOutSine' },
        { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
      ],
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.6, v: [-1.5, 2.5, 1.2], easing: 'easeInOutSine' },
        { t: 1.8, v: [1.5, -2.5, -1.2], easing: 'easeInOutSine' },
        { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    jaw: {
      rotation: [
        { t: 0.0, v: [-2, 0, 0] },
        { t: 0.6, v: [-9, 0, 0], easing: 'easeInOutSine' },
        { t: 1.2, v: [-2, 0, 0], easing: 'easeInOutSine' },
        { t: 1.75, v: [-13, 0, 0], easing: 'easeInOutQuad' },
        { t: 2.05, v: [-1, 0, 0], easing: 'easeInQuad' },
        { t: 2.4, v: [-2, 0, 0], easing: 'easeOutSine' }
      ]
    },
    brow_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 2] },
        { t: 1.2, v: [0, 0, 7], easing: 'easeInOutSine' },
        { t: 2.4, v: [0, 0, 2], easing: 'easeInOutSine' }
      ]
    },
    brow_right: {
      rotation: [
        { t: 0.0, v: [0, 0, -2] },
        { t: 1.2, v: [0, 0, -7], easing: 'easeInOutSine' },
        { t: 2.4, v: [0, 0, -2], easing: 'easeInOutSine' }
      ]
    },
    brain_dome: {
      scale: [
        { t: 0.0, v: [1, 1, 1] },
        { t: 1.2, v: [1.02, 1.03, 1.02], easing: 'easeInOutSine' },
        { t: 2.4, v: [1, 1, 1], easing: 'easeInOutSine' }
      ]
    },
    ear_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 1.2, v: [5, 0, 6], easing: 'easeInOutSine' },
        { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    ear_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 1.2, v: [-5, 0, -6], easing: 'easeInOutSine' },
        { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    }
  });

  // 4. Retract (0.9s = 18 ticks)
  b.addAnimation('retract', 0.9, false, {
    head_root: {
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.35, v: [0, 1.5, -1.5], easing: 'easeOutQuad' },
        { t: 0.9, v: [0, -5, 14], easing: 'easeInCubic' }
      ],
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.9, v: [-10, 0, 0], easing: 'easeInCubic' }
      ]
    },
    jaw: {
      rotation: [
        { t: 0.0, v: [-4, 0, 0] },
        { t: 0.45, v: [0, 0, 0], easing: 'easeInQuad' },
        { t: 0.9, v: [0, 0, 0] }
      ]
    },
    ear_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.9, v: [15, 0, -20], easing: 'easeInQuad' }
      ]
    },
    ear_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.9, v: [15, 0, 20], easing: 'easeInQuad' }
      ]
    }
  });

  // 5. Death (3.5s = 70 ticks): detach, floor impact, bounce, then short-circuit jolts.
  // GeckoLib export negates X and Y rotation; Blockbench keeps the signs below.
  b.addAnimation('death', 3.5, false, {
    head_root: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.35, v: [10, -6, -8], easing: 'easeOutCubic' },
        { t: 0.95, v: [-16, 4, 14], easing: 'easeInQuad' },
        { t: 1.05, v: [-28, 8, 26], easing: 'easeOutExpo' },
        { t: 1.35, v: [-18, 12, 34], easing: 'easeOutQuad' },
        { t: 1.65, v: [-24, 14, 38], easing: 'easeInQuad' },
        { t: 2.0, v: [-30, 10, 42], easing: 'easeInExpo' },
        { t: 2.1, v: [-25, 13, 37], easing: 'easeOutQuad' },
        { t: 2.35, v: [-24, 14, 34], easing: 'easeInExpo' },
        { t: 2.45, v: [-26, 12, 38], easing: 'easeOutQuad' },
        { t: 2.7, v: [-29, 10, 41], easing: 'easeInExpo' },
        { t: 2.8, v: [-24, 13, 36], easing: 'easeOutQuad' },
        { t: 3.05, v: [-25, 14, 35], easing: 'easeInExpo' },
        { t: 3.25, v: [-27, 12, 38], easing: 'easeOutQuad' },
        { t: 3.5, v: [-30, 11, 42], easing: 'easeInExpo' }
      ],
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.35, v: [0, 1, 1.5], easing: 'easeOutCubic' },
        { t: 0.95, v: [0, -1, 0], easing: 'easeInQuad' },
        { t: 1.05, v: [0, -2, 0], easing: 'easeOutExpo' },
        { t: 1.35, v: [0, 3, -1], easing: 'easeOutQuad' },
        { t: 1.65, v: [0, -3, -2], easing: 'easeInQuad' },
        { t: 2.0, v: [0.7, -1.3, -2.5], easing: 'easeInExpo' },
        { t: 2.1, v: [0, -3, -2], easing: 'easeOutQuad' },
        { t: 2.35, v: [-0.8, -1.7, -1.4], easing: 'easeInExpo' },
        { t: 2.45, v: [0, -2.8, -2], easing: 'easeOutQuad' },
        { t: 2.7, v: [0.8, -1.1, -2.6], easing: 'easeInExpo' },
        { t: 2.8, v: [0, -3, -2], easing: 'easeOutQuad' },
        { t: 3.05, v: [-0.7, -1.8, -1.6], easing: 'easeInExpo' },
        { t: 3.25, v: [0, -3, -2], easing: 'easeOutQuad' },
        { t: 3.5, v: [0.9, -1.2, -2.8], easing: 'easeInExpo' }
      ]
    },
    cranium: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 1.05, v: [2, -1, -2], easing: 'easeInExpo' },
        { t: 1.35, v: [-2, 1, 2], easing: 'easeOutQuad' },
        { t: 1.65, v: [0, 0, 0], easing: 'easeOutSine' },
        { t: 2.0, v: [-2, 1, 2], easing: 'easeInExpo' },
        { t: 2.35, v: [2, -1, -2], easing: 'easeOutQuad' },
        { t: 2.7, v: [-2, 2, 2], easing: 'easeInExpo' },
        { t: 3.05, v: [1, -1, -2], easing: 'easeOutQuad' },
        { t: 3.5, v: [-3, 2, 2], easing: 'easeInExpo' }
      ]
    },
    jaw: {
      rotation: [
        { t: 0.0, v: [-2, 0, 0] },
        { t: 0.4, v: [-34, 0, 0], easing: 'easeOutBack' },
        { t: 0.95, v: [-31, 0, 0], easing: 'easeInOutSine' },
        { t: 1.05, v: [-4, 0, 0], easing: 'easeInExpo' },
        { t: 1.35, v: [-28, 0, 0], easing: 'easeOutQuad' },
        { t: 1.65, v: [-44, 0, 0], easing: 'easeOutSine' },
        { t: 2.0, v: [-26, 0, 0], easing: 'easeInExpo' },
        { t: 2.35, v: [-48, 0, 0], easing: 'easeOutExpo' },
        { t: 2.7, v: [-38, 0, 0], easing: 'easeInExpo' },
        { t: 3.05, v: [-50, 0, 0], easing: 'easeOutExpo' },
        { t: 3.25, v: [-34, 0, 0], easing: 'easeOutQuad' },
        { t: 3.5, v: [-50, 0, 0], easing: 'easeInExpo' }
      ]
    },
    jaw_piston_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.4, v: [-16, 0, -2], easing: 'easeOutQuad' },
        { t: 1.05, v: [-2, 0, 0], easing: 'easeInExpo' },
        { t: 1.65, v: [-24, -3, -8], easing: 'easeOutQuad' },
        { t: 2.0, v: [-14, 0, -4], easing: 'easeInExpo' },
        { t: 2.35, v: [-24, -4, -9], easing: 'easeOutExpo' },
        { t: 2.7, v: [-18, -2, -6], easing: 'easeInExpo' },
        { t: 3.5, v: [-24, -4, -10], easing: 'easeInQuad' }
      ],
      scale: [
        { t: 0.0, v: [1, 1, 1] },
        { t: 1.05, v: [1, 0.96, 1], easing: 'easeInExpo' },
        { t: 1.65, v: [1, 1.14, 1], easing: 'easeOutQuad' },
        { t: 2.0, v: [1, 1.05, 1], easing: 'easeInExpo' },
        { t: 2.35, v: [1, 1.16, 1], easing: 'easeOutExpo' },
        { t: 3.5, v: [1, 1.16, 1] }
      ]
    },
    jaw_piston_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.45, v: [-13, 0, 1], easing: 'easeOutQuad' },
        { t: 1.05, v: [-1, 0, 0], easing: 'easeInExpo' },
        { t: 1.65, v: [-18, 2, 5], easing: 'easeOutQuad' },
        { t: 2.1, v: [-10, 0, 3], easing: 'easeOutQuad' },
        { t: 2.45, v: [-18, 3, 7], easing: 'easeOutExpo' },
        { t: 2.8, v: [-13, 1, 4], easing: 'easeInExpo' },
        { t: 3.5, v: [-18, 3, 8], easing: 'easeInQuad' }
      ],
      scale: [
        { t: 0.0, v: [1, 1, 1] },
        { t: 1.05, v: [1, 0.97, 1], easing: 'easeInExpo' },
        { t: 1.65, v: [1, 1.1, 1], easing: 'easeOutQuad' },
        { t: 2.1, v: [1, 1.04, 1], easing: 'easeInExpo' },
        { t: 2.45, v: [1, 1.12, 1], easing: 'easeOutExpo' },
        { t: 3.5, v: [1, 1.12, 1] }
      ]
    },
    brain_dome: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.4, v: [2, -3, -4], easing: 'easeOutQuad' },
        { t: 1.05, v: [-4, 4, 9], easing: 'easeOutExpo' },
        { t: 1.35, v: [3, -5, -8], easing: 'easeOutQuad' },
        { t: 1.65, v: [0, 2, 4], easing: 'easeInOutSine' },
        { t: 2.0, v: [-3, -6, -10], easing: 'easeOutExpo' },
        { t: 2.35, v: [2, 5, 11], easing: 'easeOutExpo' },
        { t: 2.7, v: [-2, -7, -12], easing: 'easeOutExpo' },
        { t: 3.05, v: [3, 6, 10], easing: 'easeOutExpo' },
        { t: 3.3, v: [-1, -4, -7], easing: 'easeOutQuad' },
        { t: 3.5, v: [-4, 6, 12], easing: 'easeInExpo' }
      ],
      scale: [
        { t: 0.0, v: [1, 1, 1] },
        { t: 0.4, v: [1.06, 1.08, 1.06], easing: 'easeOutQuad' },
        { t: 1.05, v: [0.97, 1.04, 0.97], easing: 'easeInExpo' },
        { t: 1.35, v: [1.06, 1.08, 1.06], easing: 'easeOutQuad' },
        { t: 1.65, v: [1.01, 1.04, 1.01], easing: 'easeOutSine' },
        { t: 2.0, v: [1.08, 1.11, 1.08], easing: 'easeInExpo' },
        { t: 2.35, v: [0.97, 1.04, 0.97], easing: 'easeOutQuad' },
        { t: 2.7, v: [1.12, 1.15, 1.12], easing: 'easeInExpo' },
        { t: 3.05, v: [1.02, 1.06, 1.02], easing: 'easeOutQuad' },
        { t: 3.5, v: [1.12, 1.15, 1.12], easing: 'easeInExpo' }
      ]
    },
    brow_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 2] },
        { t: 0.4, v: [0, 0, 18], easing: 'easeOutQuad' },
        { t: 1.05, v: [0, 0, -7], easing: 'easeOutExpo' },
        { t: 1.65, v: [0, 0, 18], easing: 'easeOutQuad' },
        { t: 2.0, v: [0, 0, 6], easing: 'easeInExpo' },
        { t: 2.35, v: [0, 0, 21], easing: 'easeOutExpo' },
        { t: 2.8, v: [0, 0, 9], easing: 'easeOutQuad' },
        { t: 3.5, v: [0, 0, 18], easing: 'easeInExpo' }
      ]
    },
    brow_right: {
      rotation: [
        { t: 0.0, v: [0, 0, -2] },
        { t: 0.45, v: [0, 0, -24], easing: 'easeOutQuad' },
        { t: 1.05, v: [0, 0, 6], easing: 'easeOutExpo' },
        { t: 1.65, v: [0, 0, -24], easing: 'easeOutQuad' },
        { t: 2.1, v: [0, 0, -17], easing: 'easeOutExpo' },
        { t: 2.45, v: [0, 0, -28], easing: 'easeOutExpo' },
        { t: 3.05, v: [0, 0, -10], easing: 'easeInExpo' },
        { t: 3.5, v: [0, 0, -24], easing: 'easeInExpo' }
      ]
    },
    optic_left: {
      scale: [
        { t: 0.0, v: [1, 1, 1] },
        { t: 1.05, v: [1, 0.84, 1], easing: 'easeInExpo' },
        { t: 1.35, v: [1, 1, 1], easing: 'easeOutQuad' },
        { t: 2.0, v: [1, 0.82, 1], easing: 'easeInExpo' },
        { t: 2.1, v: [1, 1, 1], easing: 'easeOutExpo' },
        { t: 2.7, v: [1, 0.8, 1], easing: 'easeInExpo' },
        { t: 2.8, v: [1, 1, 1], easing: 'easeOutExpo' },
        { t: 3.5, v: [1, 0.86, 1], easing: 'easeInExpo' }
      ]
    },
    optic_right: {
      scale: [
        { t: 0.0, v: [1, 1, 1] },
        { t: 1.05, v: [1, 0.9, 1], easing: 'easeInExpo' },
        { t: 1.35, v: [1, 1, 1], easing: 'easeOutQuad' },
        { t: 2.35, v: [1, 0.8, 1], easing: 'easeInExpo' },
        { t: 2.45, v: [1, 1, 1], easing: 'easeOutExpo' },
        { t: 3.05, v: [1, 0.82, 1], easing: 'easeInExpo' },
        { t: 3.15, v: [1, 1, 1], easing: 'easeOutExpo' },
        { t: 3.5, v: [1, 0.9, 1], easing: 'easeInExpo' }
      ]
    },
    ear_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.4, v: [-12, 0, -18], easing: 'easeOutQuad' },
        { t: 1.05, v: [-32, 0, -38], easing: 'easeOutExpo' },
        { t: 1.35, v: [-16, 0, -27], easing: 'easeOutQuad' },
        { t: 1.65, v: [-28, 0, -42], easing: 'easeOutSine' },
        { t: 2.0, v: [-33, 0, -46], easing: 'easeInExpo' },
        { t: 2.35, v: [-24, 0, -37], easing: 'easeOutQuad' },
        { t: 2.7, v: [-31, 0, -45], easing: 'easeOutExpo' },
        { t: 3.05, v: [-26, 0, -40], easing: 'easeOutQuad' },
        { t: 3.5, v: [-28, 0, -42], easing: 'easeInQuad' }
      ]
    },
    ear_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.45, v: [10, 0, 14], easing: 'easeOutQuad' },
        { t: 1.05, v: [27, 0, 33], easing: 'easeOutExpo' },
        { t: 1.35, v: [13, 0, 22], easing: 'easeOutQuad' },
        { t: 1.65, v: [22, 0, 36], easing: 'easeOutSine' },
        { t: 2.1, v: [18, 0, 30], easing: 'easeOutQuad' },
        { t: 2.45, v: [25, 0, 41], easing: 'easeOutExpo' },
        { t: 2.8, v: [20, 0, 33], easing: 'easeOutQuad' },
        { t: 3.15, v: [25, 0, 40], easing: 'easeOutExpo' },
        { t: 3.5, v: [22, 0, 36], easing: 'easeInQuad' }
      ]
    },
    throat_cannon: {
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.4, v: [0, 0, -3.5], easing: 'easeOutQuad' },
        { t: 1.05, v: [0, 0, 3], easing: 'easeInExpo' },
        { t: 1.65, v: [0, -0.5, -2], easing: 'easeOutQuad' },
        { t: 2.0, v: [0.6, 0, -7], easing: 'easeInExpo' },
        { t: 2.1, v: [0, 0, 2], easing: 'easeOutExpo' },
        { t: 2.35, v: [-0.5, -0.6, -6], easing: 'easeInExpo' },
        { t: 2.45, v: [0, 0, 3], easing: 'easeOutExpo' },
        { t: 2.7, v: [0.7, 0, -7.5], easing: 'easeInExpo' },
        { t: 2.8, v: [0, -0.5, 1.5], easing: 'easeOutExpo' },
        { t: 3.05, v: [-0.7, 0, -6.5], easing: 'easeInExpo' },
        { t: 3.15, v: [0, 0, 3], easing: 'easeOutExpo' },
        { t: 3.5, v: [0, -0.5, -8], easing: 'easeInExpo' }
      ],
      scale: [
        { t: 0.0, v: [1, 1, 1] },
        { t: 1.05, v: [0.94, 0.94, 0.9], easing: 'easeInExpo' },
        { t: 1.65, v: [1, 1, 1], easing: 'easeOutSine' },
        { t: 2.0, v: [1.15, 1.15, 1.04], easing: 'easeInExpo' },
        { t: 2.1, v: [0.92, 0.92, 0.95], easing: 'easeOutExpo' },
        { t: 2.35, v: [1.13, 1.13, 1.02], easing: 'easeInExpo' },
        { t: 2.45, v: [0.95, 0.95, 0.92], easing: 'easeOutExpo' },
        { t: 2.7, v: [1.18, 1.18, 1.06], easing: 'easeInExpo' },
        { t: 2.8, v: [0.92, 0.92, 0.95], easing: 'easeOutExpo' },
        { t: 3.05, v: [1.16, 1.16, 1.04], easing: 'easeInExpo' },
        { t: 3.15, v: [0.94, 0.94, 0.9], easing: 'easeOutExpo' },
        { t: 3.5, v: [1.2, 1.2, 1.08], easing: 'easeInExpo' }
      ]
    }
  });

  Modes.options.edit.select();
  frameCamera([92, 62, -122], [0, 34, 0]);

  globalThis.ZombossLastBuild = { name: 'zomboss_head', stats };
})();
