(() => {
  const { setupGeckoProject, createBuilder, frameCamera } = globalThis.ZombossBB;

  setupGeckoProject('Mutant Zombie', 'mutant_zombie', 1024);

  // 100% original Myriad Calamity Bio-Hulk Undead Brute palette
  const palette = {
    skinBase:     { color: [86, 122, 68],   noise: 6, edge: 14, kind: 'zombieMetal' },
    skinLight:    { color: [112, 148, 86],  noise: 5, edge: 14, kind: 'zombieMetal' },
    skinBruise:   { color: [62, 86, 56],    noise: 6, edge: 12, kind: 'zombieMetal' },
    skinScar:     { color: [118, 72, 68],   noise: 5, edge: 10, kind: 'brain' },
    coatTeal:     { color: [42, 114, 116],  noise: 6, edge: 12, kind: 'stone' },
    coatDark:     { color: [28, 76, 82],    noise: 6, edge: 10, kind: 'stone' },
    pantsIndigo:  { color: [52, 48, 92],    noise: 6, edge: 12, kind: 'stone' },
    pantsDark:    { color: [34, 30, 62],    noise: 5, edge: 10, kind: 'stone' },
    bandage:      { color: [194, 184, 152], noise: 6, edge: 10, kind: 'rv' },
    shackleIron:  { color: [66, 72, 82],    noise: 5, edge: 18, kind: 'steel' },
    shackleRust:  { color: [116, 70, 48],   noise: 6, edge: 14, kind: 'metal' },
    boneExposed:  { color: [216, 206, 174], noise: 5, edge: 12, kind: 'stone' },
    veinGlow:     { color: [132, 244, 72],  noise: 2, edge: 0,  kind: 'glow' },
    eyeGlow:      { color: [246, 224, 78],  noise: 2, edge: 0,  kind: 'glow' },
    mouthDark:    { color: [28, 22, 24],    noise: 3, edge: 4,  kind: 'steel' }
  };

  // Scale: 16 BB units = 1 block. Hitbox is 1.8 x 3.2 blocks (~29 wide x 51 tall BB units).
  // Front faces -Z (North).
  const b = createBuilder(palette, 1024, 1.5);

  // Articulated 15-bone juggernaut skeleton
  b.group('root', [0, 0, 0]);
  b.group('pelvis', [0, 20, 0], 'root');
  b.group('waist', [0, 23, 0], 'pelvis');
  b.group('chest', [0, 31, -1], 'waist');
  b.group('neck', [0, 43, -5], 'chest');
  b.group('head', [0, 45.5, -7.5], 'neck');
  b.group('jaw', [0, 42.5, -6.5], 'head');
  b.group('arm_left', [16.5, 42, -2], 'chest');
  b.group('forearm_left', [19.5, 29, -3.5], 'arm_left');
  b.group('arm_right', [-16.5, 42, -2], 'chest');
  b.group('forearm_right', [-19.5, 29, -3.5], 'arm_right');
  b.group('leg_left', [6.8, 19.5, 1.0], 'pelvis');
  b.group('shin_left', [7.2, 10.0, 1.5], 'leg_left');
  b.group('leg_right', [-6.8, 19.5, 1.0], 'pelvis');
  b.group('shin_right', [-7.2, 10.0, 1.5], 'leg_right');

  // === 1. PELVIS & TORN INDIGO TROUSERS ===
  b.box('pelvis_core', 'pelvis', [0, 21.5, 0.5], [19.5, 6.5, 11.5], 'pantsIndigo');
  b.box('belt_strap', 'pelvis', [0, 24.5, 0.2], [20.5, 2.4, 12.2], 'shackleRust');
  b.box('belt_buckle', 'pelvis', [0, 24.5, -6.1], [4.5, 3.2, 1.4], 'shackleIron');
  b.box('waist_abs', 'waist', [0, 27.5, -0.5], [17.5, 8.5, 10.5], 'skinBruise');
  b.box('waist_tatter_f', 'waist', [-3.5, 27.0, -5.8], [8.5, 6.5, 1.6], 'coatTeal', [0, 0, -6]);
  b.box('waist_tatter_b', 'waist', [2.0, 26.8, 5.2], [12.0, 7.5, 1.8], 'coatDark', [6, 0, 4]);

  // === 2. COLOSSAL HUNCHED BARREL CHEST & MUTAGENIC HUMP ===
  b.box('chest_core', 'chest', [0, 37.0, -2.0], [27.0, 14.5, 16.5], 'skinBase');
  b.box('chest_pec_l', 'chest', [6.8, 38.5, -9.8], [11.0, 9.2, 4.2], 'skinLight', [0, -8, 0]);
  b.box('chest_pec_r', 'chest', [-6.8, 38.5, -9.8], [11.5, 9.8, 4.8], 'skinLight', [0, 8, 0]);
  b.box('chest_sternum_scar', 'chest', [0, 36.8, -10.5], [4.2, 8.8, 2.2], 'skinScar');
  b.box('chest_rib_1', 'chest', [-1.8, 34.5, -10.8], [7.5, 1.6, 1.8], 'boneExposed', [0, 0, 6]);
  b.box('chest_rib_2', 'chest', [2.2, 32.2, -10.6], [6.8, 1.6, 1.8], 'boneExposed', [0, 0, -5]);

  // Shredded teal coat draped over hunched shoulders
  b.box('coat_shoulder_l', 'chest', [10.8, 43.2, -1.5], [10.5, 4.8, 17.5], 'coatTeal', [4, 0, -10]);
  b.box('coat_shoulder_r', 'chest', [-10.8, 42.6, -1.5], [10.0, 4.5, 17.0], 'coatDark', [4, 0, 12]);
  b.box('coat_back_shred', 'chest', [0, 36.0, 6.2], [22.5, 12.0, 2.5], 'coatDark');
  // Massive muscular hunchback traps + protruding vertebrae + glowing mutagenic pustules
  b.box('hunch_traps', 'chest', [0, 44.5, 1.0], [22.0, 7.5, 13.5], 'skinBruise', [16, 0, 0]);
  for (let i = 0; i < 4; i++) {
    b.box('spine_ridge_' + i, 'chest', [0, 31.5 + i * 4.2, 7.5 - i * 0.4], [3.6, 2.8, 3.8], 'boneExposed', [-18, 0, 0]);
  }
  b.box('mutagen_vein_l', 'chest', [7.8, 45.2, 4.8], [4.2, 5.2, 4.2], 'veinGlow', [10, 0, -14], null, { shade: false });
  b.box('mutagen_vein_r', 'chest', [-9.2, 44.0, 3.2], [5.4, 6.0, 5.4], 'veinGlow', [12, 0, 16], null, { shade: false });
  b.box('mutagen_collar_ring', 'chest', [-9.2, 42.5, 3.2], [6.6, 2.2, 6.6], 'shackleIron', [12, 0, 16]);
  b.box('mutagen_chest_glow', 'chest', [-5.5, 39.0, -11.4], [2.6, 4.2, 1.6], 'veinGlow', [0, 0, 14], null, { shade: false });

  // === 3. SCULPTED FIERCE ZOMBIE HEAD & ARTICULATED ROARING JAW ===
  b.box('neck_muscle', 'neck', [0, 44.5, -5.5], [9.5, 6.0, 8.5], 'skinBruise', [18, 0, 0]);
  b.box('head_cranium', 'head', [0, 48.2, -9.8], [12.5, 9.2, 12.2], 'skinBase');
  b.box('head_brow_ridge', 'head', [0, 50.8, -15.6], [13.2, 3.2, 2.8], 'skinLight', [6, 0, 0]);
  b.box('head_scar_forehead', 'head', [3.2, 50.6, -16.1], [3.6, 1.8, 1.2], 'skinScar', [0, 0, -10]);
  b.box('head_nose', 'head', [0, 47.4, -16.4], [2.8, 3.2, 2.2], 'skinLight');
  b.box('head_cheek_l', 'head', [5.2, 45.8, -14.8], [3.4, 4.2, 4.0], 'skinBruise');
  b.box('head_cheek_r', 'head', [-5.2, 45.8, -14.8], [3.4, 4.2, 4.0], 'skinBruise');
  // Deep sunken eye sockets with glowing sickly-yellow eyes
  b.box('eye_socket_l', 'head', [3.3, 48.8, -15.7], [3.6, 2.6, 1.4], 'mouthDark');
  b.box('eye_socket_r', 'head', [-3.3, 48.8, -15.7], [3.6, 2.6, 1.4], 'mouthDark');
  b.box('eye_glow_l', 'head', [3.2, 48.8, -16.2], [2.4, 1.5, 0.9], 'eyeGlow', [0, 0, 0], null, { shade: false });
  b.box('eye_glow_r', 'head', [-3.2, 48.8, -16.2], [2.4, 1.5, 0.9], 'eyeGlow', [0, 0, 0], null, { shade: false });
  b.box('mouth_cavity', 'head', [0, 44.2, -13.2], [8.5, 4.2, 5.0], 'mouthDark');
  // Upper teeth
  for (const tx of [-3.2, -1.1, 1.1, 3.2]) {
    b.box('tooth_u_' + tx, 'head', [tx, 44.4, -15.8], [1.4, 1.8, 1.2], 'boneExposed');
  }
  // Articulated lower jaw
  b.box('jaw_main', 'jaw', [0, 42.0, -11.8], [10.6, 3.6, 9.6], 'skinBruise');
  b.box('jaw_chin', 'jaw', [0, 41.6, -16.2], [9.4, 3.2, 2.2], 'skinBase');
  for (const tx of [-2.8, -0.8, 1.2, 3.0]) {
    b.box('tooth_l_' + tx, 'jaw', [tx, 43.8, -16.0], [1.3, 1.6, 1.1], 'boneExposed');
  }

  // === 4. MASSIVE GORILLA ARMS, IRON LAB SHACKLES & SEISMIC FISTS ===
  for (const sign of [-1, 1]) {
    const side = sign > 0 ? 'left' : 'right';
    const ax = sign * 17.5;
    const bulk = sign < 0 ? 1.12 : 1.0; // Mutated asymmetric right arm slightly bulkier!
    b.box('deltoid_' + side, 'arm_' + side, [ax, 42.5, -2.0], [11.5 * bulk, 11.2 * bulk, 11.5 * bulk], 'skinLight', [0, 0, -sign * 10]);
    b.box('bicep_' + side, 'arm_' + side, [sign * 19.2, 34.5, -2.5], [9.5 * bulk, 13.0, 9.8 * bulk], 'skinBase', [0, 0, -sign * 6]);
    b.box('sleeve_shred_' + side, 'arm_' + side, [ax, 44.2, -2.0], [12.0 * bulk, 4.8, 12.0 * bulk], 'coatTeal', [0, 0, -sign * 12]);
    if (sign < 0) {
      b.box('arm_mutagen_r1', 'arm_right', [-22.8, 43.8, -4.2], [4.0, 4.6, 4.0], 'veinGlow', [0, 0, 18], null, { shade: false });
      b.box('arm_mutagen_r2', 'arm_right', [-21.5, 36.5, -6.5], [3.0, 4.0, 3.0], 'veinGlow', [12, 0, 10], null, { shade: false });
    }
    // Forearm & colossal crusher fist
    b.box('forearm_core_' + side, 'forearm_' + side, [sign * 20.4, 21.5, -4.5], [10.6 * bulk, 15.5, 11.2 * bulk], 'skinBase', [-10, 0, -sign * 4]);
    b.box('shackle_cuff_' + side, 'forearm_' + side, [sign * 20.2, 26.8, -3.8], [11.8 * bulk, 4.2, 12.2 * bulk], 'shackleIron', [-10, 0, -sign * 4]);
    b.box('shackle_ring_' + side, 'forearm_' + side, [sign * 26.2 * bulk, 25.5, -3.5], [2.4, 4.8, 3.2], 'shackleRust');
    b.box('chain_link_1_' + side, 'forearm_' + side, [sign * 27.0 * bulk, 21.2, -3.2], [2.2, 4.6, 2.2], 'shackleIron', [0, 0, sign * 12]);
    b.box('chain_link_2_' + side, 'forearm_' + side, [sign * 27.6 * bulk, 17.0, -3.0], [2.2, 4.4, 2.2], 'shackleRust', [0, 0, sign * 22]);
    b.box('fist_knuckles_' + side, 'forearm_' + side, [sign * 20.6, 12.8, -6.2], [11.4 * bulk, 8.8, 12.0 * bulk], 'skinLight', [-10, 0, 0]);
    b.box('fist_wrap_' + side, 'forearm_' + side, [sign * 20.6, 15.6, -5.8], [11.8 * bulk, 3.4, 12.4 * bulk], 'bandage', [-10, 0, 0]);
    b.box('fist_thumb_' + side, 'forearm_' + side, [sign * 15.0, 12.4, -10.5], [4.2, 5.2, 5.5], 'skinBruise', [12, -sign * 22, 0]);
  }

  // === 5. STOUT MUSCULAR LEGS & HEAVY STOMPING FEET ===
  for (const sign of [-1, 1]) {
    const side = sign > 0 ? 'left' : 'right';
    const lx = sign * 7.0;
    b.box('thigh_' + side, 'leg_' + side, [lx, 14.8, 1.0], [8.8, 11.2, 9.2], 'pantsIndigo', [4, 0, 0]);
    b.box('knee_patch_' + side, 'leg_' + side, [lx, 10.6, -3.6], [7.2, 4.0, 2.0], 'pantsDark');
    b.box('shin_' + side, 'shin_' + side, [sign * 7.3, 6.2, 1.4], [8.2, 9.5, 8.6], 'skinBruise', [-4, 0, 0]);
    b.box('shin_cuff_' + side, 'shin_' + side, [sign * 7.3, 9.6, 1.2], [8.8, 3.2, 9.2], 'pantsDark');
    b.box('shin_wrap_' + side, 'shin_' + side, [sign * 7.3, 4.6, 1.2], [8.6, 3.6, 9.0], 'bandage');
    b.box('foot_' + side, 'shin_' + side, [sign * 7.4, 2.2, -1.2], [9.0, 4.4, 12.8], 'skinBase');
    b.box('toes_' + side, 'shin_' + side, [sign * 7.4, 1.6, -7.8], [8.4, 3.0, 2.8], 'skinLight');
  }

  const stats = b.buildAndTexture('mutant_zombie');

  // === GECKOLIB ANIMATIONS (SYNCED TO MutantZombie.java!) ===
  // Verified axis signs:
  //   Upward bones (chest/head): -X leans forward (-Z), +X leans backward (+Z)
  //   Downward limbs (arms/legs): +X swings forward (-Z), -X swings backward (+Z)
  //   Downward limbs Z: +Z moves toward +X (outward for left), -Z moves toward -X (outward for right)

  // 1. Idle (2.4s loop)
  b.addAnimation('idle', 2.4, true, {
    chest: {
      rotation: [
        { t: 0.0, v: [-4, 0, 0] },
        { t: 1.2, v: [-8, 0, 0], easing: 'easeInOutSine' },
        { t: 2.4, v: [-4, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    head: {
      rotation: [
        { t: 0.0, v: [4, 0, 0] },
        { t: 1.2, v: [8, 4, 2], easing: 'easeInOutSine' },
        { t: 2.4, v: [4, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    jaw: {
      rotation: [
        { t: 0.0, v: [-4, 0, 0] },
        { t: 1.2, v: [-14, 0, 0], easing: 'easeInOutSine' },
        { t: 2.4, v: [-4, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    arm_left: {
      rotation: [
        { t: 0.0, v: [4, 0, 6] },
        { t: 1.2, v: [-4, 0, 10], easing: 'easeInOutSine' },
        { t: 2.4, v: [4, 0, 6], easing: 'easeInOutSine' }
      ]
    },
    arm_right: {
      rotation: [
        { t: 0.0, v: [4, 0, -6] },
        { t: 1.2, v: [-4, 0, -10], easing: 'easeInOutSine' },
        { t: 2.4, v: [4, 0, -6], easing: 'easeInOutSine' }
      ]
    }
  });

  // 2. Walk (1.6s loop): heavy, deliberate long-stride juggernaut march (big steps, slow weight shift)
  b.addAnimation('walk', 1.6, true, {
    pelvis: {
      position: [
        { t: 0.0, v: [0, -1.0, 0] },
        { t: 0.4, v: [0, 2.8, 0], easing: 'easeOutQuad' },
        { t: 0.8, v: [0, -1.2, 0], easing: 'easeInQuad' },
        { t: 1.2, v: [0, 2.8, 0], easing: 'easeOutQuad' },
        { t: 1.6, v: [0, -1.0, 0], easing: 'easeInQuad' }
      ],
      rotation: [
        { t: 0.0, v: [0, 6, -6] },
        { t: 0.8, v: [0, -6, 6], easing: 'easeInOutSine' },
        { t: 1.6, v: [0, 6, -6], easing: 'easeInOutSine' }
      ]
    },
    chest: {
      rotation: [
        { t: 0.0, v: [-10, 14, -5] },
        { t: 0.8, v: [-10, -14, 5], easing: 'easeInOutSine' },
        { t: 1.6, v: [-10, 14, -5], easing: 'easeInOutSine' }
      ]
    },
    leg_left: {
      rotation: [
        { t: 0.0, v: [42, 0, 0] },
        { t: 0.8, v: [-38, 0, 0], easing: 'easeInOutSine' },
        { t: 1.6, v: [42, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    shin_left: {
      rotation: [
        { t: 0.0, v: [-10, 0, 0] },
        { t: 0.4, v: [-44, 0, 0], easing: 'easeOutQuad' },
        { t: 0.8, v: [-8, 0, 0], easing: 'easeInQuad' },
        { t: 1.2, v: [-24, 0, 0], easing: 'easeOutQuad' },
        { t: 1.6, v: [-10, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    leg_right: {
      rotation: [
        { t: 0.0, v: [-38, 0, 0] },
        { t: 0.8, v: [42, 0, 0], easing: 'easeInOutSine' },
        { t: 1.6, v: [-38, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    shin_right: {
      rotation: [
        { t: 0.0, v: [-8, 0, 0] },
        { t: 0.4, v: [-24, 0, 0], easing: 'easeOutQuad' },
        { t: 0.8, v: [-10, 0, 0], easing: 'easeInOutSine' },
        { t: 1.2, v: [-44, 0, 0], easing: 'easeOutQuad' },
        { t: 1.6, v: [-8, 0, 0], easing: 'easeInQuad' }
      ]
    },
    arm_left: {
      rotation: [
        { t: 0.0, v: [-38, 0, 10] },
        { t: 0.8, v: [44, 0, 12], easing: 'easeInOutSine' },
        { t: 1.6, v: [-38, 0, 10], easing: 'easeInOutSine' }
      ]
    },
    arm_right: {
      rotation: [
        { t: 0.0, v: [44, 0, -12] },
        { t: 0.8, v: [-38, 0, -10], easing: 'easeInOutSine' },
        { t: 1.6, v: [44, 0, -12], easing: 'easeInOutSine' }
      ]
    }
  });

  // 3. Slam Ground (1.25s = 25 ticks, impact at 0.60s = tick 12)
  b.addAnimation('slam', 1.25, false, {
    pelvis: {
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.42, v: [0, 2.5, 2], easing: 'easeOutCubic' },
        { t: 0.60, v: [0, -2.2, -3], easing: 'easeInExpo' },
        { t: 0.90, v: [0, -1.5, -2], easing: 'easeOutQuad' },
        { t: 1.25, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    leg_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.60, v: [22, 0, 6], easing: 'easeInExpo' },
        { t: 1.25, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    shin_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.60, v: [-22, 0, 0], easing: 'easeInExpo' },
        { t: 1.25, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    leg_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.60, v: [22, 0, -6], easing: 'easeInExpo' },
        { t: 1.25, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    shin_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.60, v: [-22, 0, 0], easing: 'easeInExpo' },
        { t: 1.25, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    chest: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.42, v: [22, 0, 0], easing: 'easeOutCubic' },
        { t: 0.60, v: [-36, 0, 0], easing: 'easeInExpo' },
        { t: 0.88, v: [-28, 0, 0], easing: 'easeOutQuad' },
        { t: 1.25, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    arm_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 6] },
        { t: 0.42, v: [148, 0, 18], easing: 'easeOutBack' },
        { t: 0.60, v: [38, 0, 8], easing: 'easeInExpo' },
        { t: 0.88, v: [32, 0, 8], easing: 'easeOutQuad' },
        { t: 1.25, v: [0, 0, 6], easing: 'easeInOutSine' }
      ]
    },
    arm_right: {
      rotation: [
        { t: 0.0, v: [0, 0, -6] },
        { t: 0.42, v: [148, 0, -18], easing: 'easeOutBack' },
        { t: 0.60, v: [38, 0, -8], easing: 'easeInExpo' },
        { t: 0.88, v: [32, 0, -8], easing: 'easeOutQuad' },
        { t: 1.25, v: [0, 0, -6], easing: 'easeInOutSine' }
      ]
    },
    forearm_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.42, v: [24, 0, 0], easing: 'easeOutQuad' },
        { t: 0.60, v: [-10, 0, 0], easing: 'easeInExpo' },
        { t: 1.25, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    forearm_right: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.42, v: [24, 0, 0], easing: 'easeOutQuad' },
        { t: 0.60, v: [-10, 0, 0], easing: 'easeInExpo' },
        { t: 1.25, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    jaw: {
      rotation: [
        { t: 0.0, v: [-4, 0, 0] },
        { t: 0.42, v: [-36, 0, 0], easing: 'easeOutQuad' },
        { t: 0.70, v: [-18, 0, 0], easing: 'easeInQuad' },
        { t: 1.25, v: [-4, 0, 0], easing: 'easeOutSine' }
      ]
    }
  });

  // 4. Throw Attack (0.75s = 15 ticks): low scoop -> explosive upward heave!
  b.addAnimation('throw', 0.75, false, {
    chest: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.25, v: [-30, 0, 0], easing: 'easeInQuad' },
        { t: 0.50, v: [22, 0, 0], easing: 'easeOutExpo' },
        { t: 0.75, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    arm_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 6] },
        { t: 0.25, v: [22, 12, -4], easing: 'easeInQuad' },
        { t: 0.50, v: [132, -10, 22], easing: 'easeOutExpo' },
        { t: 0.75, v: [0, 0, 6], easing: 'easeInOutSine' }
      ]
    },
    arm_right: {
      rotation: [
        { t: 0.0, v: [0, 0, -6] },
        { t: 0.25, v: [22, -12, 4], easing: 'easeInQuad' },
        { t: 0.50, v: [132, 10, -22], easing: 'easeOutExpo' },
        { t: 0.75, v: [0, 0, -6], easing: 'easeInOutSine' }
      ]
    },
    jaw: {
      rotation: [
        { t: 0.0, v: [-4, 0, 0] },
        { t: 0.45, v: [-34, 0, 0], easing: 'easeOutExpo' },
        { t: 0.75, v: [-4, 0, 0], easing: 'easeOutSine' }
      ]
    }
  });

  // 5. Roar (6.0s = 120 ticks): summon roar shaking with fury
  b.addAnimation('roar', 6.0, false, {
    chest: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.6, v: [-22, 0, 0], easing: 'easeInOutQuad' },
        { t: 1.1, v: [24, 0, 0], easing: 'easeOutExpo' },
        { t: 2.4, v: [20, 6, 0], easing: 'easeInOutSine' },
        { t: 3.8, v: [26, -6, 0], easing: 'easeInOutSine' },
        { t: 5.1, v: [16, 0, 0], easing: 'easeInOutSine' },
        { t: 6.0, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    head: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.6, v: [-12, 0, 0], easing: 'easeInQuad' },
        { t: 1.1, v: [30, 0, 0], easing: 'easeOutExpo' },
        { t: 2.8, v: [26, 10, 0], easing: 'easeInOutSine' },
        { t: 4.5, v: [28, -10, 0], easing: 'easeInOutSine' },
        { t: 6.0, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    jaw: {
      rotation: [
        { t: 0.0, v: [-4, 0, 0] },
        { t: 1.0, v: [-44, 0, 0], easing: 'easeOutBack' },
        { t: 4.8, v: [-40, 0, 0], easing: 'easeInOutSine' },
        { t: 6.0, v: [-4, 0, 0], easing: 'easeInQuad' }
      ]
    },
    arm_left: {
      rotation: [
        { t: 0.0, v: [0, 0, 6] },
        { t: 0.6, v: [24, 0, -6], easing: 'easeInQuad' },
        { t: 1.1, v: [42, 16, 48], easing: 'easeOutBack' },
        { t: 4.8, v: [34, 12, 40], easing: 'easeInOutSine' },
        { t: 6.0, v: [0, 0, 6], easing: 'easeInOutSine' }
      ]
    },
    arm_right: {
      rotation: [
        { t: 0.0, v: [0, 0, -6] },
        { t: 0.6, v: [24, 0, 6], easing: 'easeInQuad' },
        { t: 1.1, v: [42, -16, -48], easing: 'easeOutBack' },
        { t: 4.8, v: [34, -12, -40], easing: 'easeInOutSine' },
        { t: 6.0, v: [0, 0, -6], easing: 'easeInOutSine' }
      ]
    }
  });

  // The landing and revive share the same resting pose in Blockbench coordinates.
  const floorPose = {
    root: { rotation: [88.76, 0, 0], position: [0, 6.38, -14] },
    waist: { rotation: [-21.46, 0, 0] },
    chest: { rotation: [26.79, 0, 0] },
    neck: { rotation: [25.45, 0, 0], position: [0, 0.6, 6.32] },
    head: { rotation: [7.65, 0, 0] },
    jaw: { rotation: [-11, 0, 0] },
    arm_left: { rotation: [13.15, -54.12, 22.23] },
    arm_right: { rotation: [35.23, 68.29, -8.29] },
    forearm_left: { rotation: [9.93, -117.42, 7.19] },
    forearm_right: { rotation: [11.95, 103.49, -7.98] },
    leg_left: { rotation: [1.85, 5.11, 10.26] },
    leg_right: { rotation: [1.85, -5.11, -10.26] },
    shin_left: { rotation: [0.24, 0, 0] },
    shin_right: { rotation: [0.24, 0, 0] }
  };
  const addGroundAnimation = (name, times, tracks, restingAtEnd, easingByTime) => {
    const bones = {};
    for (const [bone, channels] of Object.entries(tracks)) {
      bones[bone] = {};
      for (const [channel, middle] of Object.entries(channels)) {
        const resting = floorPose[bone][channel];
        const values = restingAtEnd ? [...middle, resting] : [resting, ...middle, [0, 0, 0]];
        if (values.length !== times.length) throw new Error(name + ': wrong key count for ' + bone + '/' + channel);
        bones[bone][channel] = times.map((t, i) => {
          const key = { t, v: values[i] };
          if (easingByTime[t]) key.easing = easingByTime[t];
          return key;
        });
      }
    }
    b.addAnimation(name, times[times.length - 1], false, bones);
  };

  // The impact lands at 0.80 s. The forearms and back settle as the legs relax.
  addGroundAnimation('knockdown', [0, 0.25, 0.5, 0.65, 0.8, 0.9, 1], {
    root: {
      rotation: [
        [0, 0, 0], [14, 0, 0], [43, 0, 0], [68, 0, 0], [86, 0, 0],
        [89, 0, 0]
      ],
      position: [
        [0, 0, 0], [0, 1.37, -1], [0, 4.26, -5], [0, 5.48, -9], [0, 6.11, -13],
        [0, 7.2, -14.3]
      ]
    },
    waist: {
      rotation: [
        [0, 0, 0], [-3, 0, 0], [-10, 0, 0], [-15, 0, 0], [-17, 0, 0],
        [-18.4, 0, 0]
      ]
    },
    chest: {
      rotation: [
        [0, 0, 0], [5, 0, 0], [9, 0, 0], [12, 0, 0], [22, 0, 0],
        [25, 0, 0]
      ]
    },
    neck: {
      rotation: [
        [0, 0, 0], [0, 0, 0], [5, 0, 0], [13, 0, 0], [23, 0, 0],
        [26, 0, 0]
      ],
      position: [
        [0, 0, 0], [0, 0, 0], [0, 0, 0], [0, 0.26, 2.8], [0, 0.54, 5.7],
        [0, 0.6, 6.4]
      ]
    },
    head: {
      rotation: [
        [0, 0, 0], [-5, 0, 0], [-7, 0, 0], [-2, 0, 0], [7, 0, 0],
        [8, 0, 0]
      ]
    },
    jaw: {
      rotation: [
        [-4, 0, 0], [-9, 0, 0], [-15, 0, 0], [-20, 0, 0], [-15, 0, 0],
        [-11, 0, 0]
      ]
    },
    arm_left: {
      rotation: [
        [0, 0, 6], [10.05, -4.33, 14.78], [16.68, -15.15, 33.23], [14.49, -30.85, 35.67], [14.09, -49.79, 29.46],
        [13.15, -54.12, 22.23]
      ]
    },
    arm_right: {
      rotation: [
        [0, 0, -6], [11.82, 5.46, -13.66], [22.86, 19.12, -29.32], [27.08, 38.93, -27.73], [34.41, 62.83, -16.63],
        [35.23, 68.29, -8.29]
      ]
    },
    forearm_left: {
      rotation: [
        [0, 0, 0], [0.79, -9.39, 0.58], [2.78, -32.88, 2.01], [5.66, -66.93, 4.1], [9.14, -108.02, 6.62],
        [9.93, -117.42, 7.19]
      ]
    },
    forearm_right: {
      rotation: [
        [0, 0, 0], [0.96, 8.28, -0.64], [3.35, 28.98, -2.23], [6.81, 58.99, -4.55], [10.99, 95.21, -7.34],
        [11.95, 103.49, -7.98]
      ]
    },
    leg_left: {
      rotation: [
        [0, 0, 0], [2, 0, 2], [3, 0, 5], [4, 2, 7], [2, 5, 9.5],
        [1.1, 5.2, 10.4]
      ]
    },
    leg_right: {
      rotation: [
        [0, 0, 0], [2, 0, -2], [3, 0, -5], [4, -2, -7], [2, -5, -9.5],
        [1.1, -5.2, -10.4]
      ]
    },
    shin_left: {
      rotation: [
        [0, 0, 0], [-8, 0, 0], [-14, 0, 0], [-10, 0, 0], [-2, 0, 0],
        [0.4, 0, 0]
      ]
    },
    shin_right: {
      rotation: [
        [0, 0, 0], [-8, 0, 0], [-14, 0, 0], [-10, 0, 0], [-2, 0, 0],
        [0.4, 0, 0]
      ]
    }
  }, true, { 0.25: 'easeInQuad', 1: 'easeOutQuad' });

  // Roll the fists onto the floor, brace from 0.40 to 1.00 s, then stand.
  addGroundAnimation('revive', [0, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1, 1.15, 1.35, 1.55, 1.75, 2], {
    root: {
      rotation: [
        [86, 0, 0], [84, 0, 0], [81, 0, 0], [79, 0, 0], [76, 0, 0],
        [71, 0, 0], [67, 0, 0], [65, 0, 0], [62, 0, 0], [44, 0, 0],
        [22, 0, 0], [5, 0, 0], [-2, 0, 0]
      ],
      position: [
        [0, 8.15, -13], [0, 9.21, -11.5], [0, 11.1, -10], [0, 12.82, -9], [0, 13.44, -8],
        [0, 13.14, -7], [0, 12.45, -6], [0, 11.95, -5], [0, 11.18, -4], [0, 6.76, -3],
        [0, 2.29, -1.5], [0, 0.44, -0.3], [0, 0.06, 0]
      ]
    },
    waist: {
      rotation: [
        [-16, 0, 0], [-14, 0, 0], [-13, 0, 0], [-10, 0, 0], [-9, 0, 0],
        [-7, 0, 0], [-5, 0, 0], [-4, 0, 0], [-3, 0, 0], [-1, 0, 0],
        [0, 0, 0], [0, 0, 0], [0, 0, 0]
      ]
    },
    chest: {
      rotation: [
        [20, 0, 0], [15, 0, 0], [11, 0, 0], [9, 0, 0], [6, 0, 0],
        [3, 0, 0], [0, 0, 0], [-1, 0, 0], [-2, 0, 0], [-8, 0, 0],
        [-7, 0, 0], [-3, 0, 0], [4, 0, 0]
      ]
    },
    neck: {
      rotation: [
        [20, 0, 0], [17, 0, 0], [13, 0, 0], [11, 0, 0], [10, 0, 0],
        [7, 0, 0], [4, 0, 0], [2, 0, 0], [1, 0, 0], [0, 0, 0],
        [0, 0, 0], [0, 0, 0], [0, 0, 0]
      ],
      position: [
        [0, 0.49, 5.2], [0, 0.43, 4.5], [0, 0.37, 3.9], [0, 0.3, 3.2], [0, 0.25, 2.6],
        [0, 0.19, 2], [0, 0.14, 1.5], [0, 0.09, 0.9], [0, 0.05, 0.5], [0, 0.02, 0.25],
        [0, 0, 0], [0, 0, 0], [0, 0, 0]
      ]
    },
    head: {
      rotation: [
        [6, 0, 0], [4, 0, 0], [3, 0, 0], [3, 0, 0], [4, 0, 0],
        [4, 0, 0], [5, 0, 0], [6, 0, 0], [7, 0, 0], [10, 0, 0],
        [12, 0, 0], [9, 0, 0], [4, 0, 0]
      ]
    },
    jaw: {
      rotation: [
        [-10, 0, 0], [-9, 0, 0], [-9, 0, 0], [-10, 0, 0], [-11, 0, 0],
        [-12, 0, 0], [-14, 0, 0], [-16, 0, 0], [-20, 0, 0], [-22, 0, 0],
        [-26, 0, 0], [-17, 0, 0], [-6, 0, 0]
      ]
    },
    arm_left: {
      rotation: [
        [18.63, -54.38, 20.97], [37.66, -33.97, 3.84], [33.55, -43.9, 4.71], [25.11, -50.32, 5.23], [16.72, -56.35, 7.32],
        [3.94, -63.62, 15.61], [-11.04, -60.22, 26.68], [-19.45, -55.75, 33.83], [-28.52, -56.94, 43.42], [-29.93, -64.59, 46.11],
        [-16.55, -39.51, 43.2], [22, -13, 22], [9, 0, 11]
      ]
    },
    arm_right: {
      rotation: [
        [37.5, 53.32, -3.52], [39.83, 30.62, -2.38], [35.54, 45.68, -6.07], [27.45, 51.08, -6.04], [19.78, 55.81, -7.04],
        [8.11, 60.64, -12.44], [-8.67, 55.3, -20.38], [-17.29, 50.65, -27.52], [-27.01, 57.98, -43.71], [-27.42, 58.99, -40.28],
        [-14.74, 35.47, -39], [22, 13, -22], [9, 0, -11]
      ]
    },
    forearm_left: {
      rotation: [
        [14.75, -123.56, 8.99], [42.25, -135.22, 39.07], [45.85, -132.07, 43.64], [39.49, -124.9, 36.33], [32.57, -115.6, 28.21],
        [24.89, -101.73, 18.88], [18.23, -96.28, 10.14], [12.97, -93.23, 2.84], [9.75, -86.76, -5.07], [8.25, -88.26, -8.04],
        [10.94, -63.55, -5.79], [-10, -27, 2], [-4, 0, 0]
      ]
    },
    forearm_right: {
      rotation: [
        [24.37, 118.87, -14.93], [44.96, 135.71, -41.3], [46.3, 134.3, -44.06], [40.24, 127.68, -36.67], [33.93, 119.64, -28.79],
        [26.76, 106.59, -20], [19.6, 91.98, -12.08], [13.92, 86.16, -4.67], [9.38, 84.91, 6], [7.52, 77.27, 7.42],
        [10.42, 55.64, 5.34], [-10, 27, -2], [-4, 0, 0]
      ]
    },
    leg_left: {
      rotation: [
        [-2, 4, 10], [-8, 3.5, 9.5], [-15, 3, 9], [-21, 3, 9], [-26, 2, 9],
        [-30, 2, 8], [-32, 2, 8], [-32, 1, 7], [-31, 1, 7], [-27, 0, 6],
        [-17, 0, 5], [-4, 0, 3], [1, 0, 1]
      ]
    },
    leg_right: {
      rotation: [
        [-2, -4, -10], [-8, -3.5, -9.5], [-15, -3, -9], [-21, -3, -9], [-26, -2, -9],
        [-30, -2, -8], [-32, -2, -8], [-32, -1, -7], [-31, -1, -7], [-27, 0, -6],
        [-17, 0, -5], [-4, 0, -3], [1, 0, -1]
      ]
    },
    shin_left: {
      rotation: [
        [-3, 0, 0], [-6, 0, 0], [-8, 0, 0], [-13, 0, 0], [-15, 0, 0],
        [-17, 0, 0], [-16, 0, 0], [-13, 0, 0], [-10, 0, 0], [-8, 0, 0],
        [-4, 0, 0], [0, 0, 0], [1, 0, 0]
      ]
    },
    shin_right: {
      rotation: [
        [-3, 0, 0], [-6, 0, 0], [-8, 0, 0], [-13, 0, 0], [-15, 0, 0],
        [-17, 0, 0], [-16, 0, 0], [-13, 0, 0], [-10, 0, 0], [-8, 0, 0],
        [-4, 0, 0], [0, 0, 0], [1, 0, 0]
      ]
    }
  }, false, { 0.2: 'easeInQuad', 2: 'easeOutQuad' });
  Modes.options.edit.select();
  frameCamera([64, 42, -78], [0, 27, 0]);
  globalThis.ZombossLastBuild = { name: 'mutant_zombie', stats };
})();
