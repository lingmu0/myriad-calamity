(() => {
  const { setupGeckoProject, createBuilder, frameCamera } = globalThis.ZombossBB;

  setupGeckoProject('Zomboss Leg', 'zomboss_leg', 1024);

  const palette = {
    gunmetal:      { color: [68, 76, 90],    noise: 5, edge: 18, kind: 'metal' },
    gunmetalDark:  { color: [38, 44, 54],    noise: 4, edge: 14, kind: 'steel' },
    steelLight:    { color: [134, 146, 158], noise: 4, edge: 20, kind: 'steel' },
    pistonChrome:  { color: [188, 198, 206], noise: 3, edge: 22, kind: 'steel' },
    oliveArmor:    { color: [98, 114, 86],   noise: 6, edge: 16, kind: 'zombieMetal' },
    oliveDark:     { color: [68, 80, 62],    noise: 6, edge: 14, kind: 'zombieMetal' },
    brass:         { color: [184, 134, 62],  noise: 5, edge: 20, kind: 'brass' },
    copper:        { color: [172, 92, 50],   noise: 5, edge: 16, kind: 'brass' },
    hazard:        { color: [228, 174, 40],  alt: [30, 34, 40], noise: 4, edge: 12, kind: 'hazard' },
    toeOrange:     { color: [214, 108, 46],  noise: 5, edge: 16, kind: 'metal' },
    lampRed:       { color: [238, 64, 46],   noise: 2, edge: 0,  kind: 'glow' },
    lampAmber:     { color: [255, 198, 58],  noise: 2, edge: 0,  kind: 'glow' },
    rubberDark:    { color: [28, 30, 36],    noise: 4, edge: 6,  kind: 'tire' }
  };

  // Exact 1:16 scale matching ZombossArena (14.0 blocks = 224 BB) and ZombossKick:
  // Hip = 12.8 blocks (204.8 BB), Knee = 7.35 blocks (117.6 BB), Ankle = 1.25 blocks (20.0 BB), Sole = 0.0 BB.
  // Front faces -Z (North), toe reaches -36.0 BB (2.25 blocks), width ~57.6 BB (3.6 blocks).
  const b = createBuilder(palette, 1024, 0.85);

  b.group('leg_root', [0, 0, 0]);
  b.group('ceiling_gantry', [0, 224, 0], 'leg_root');
  b.group('suspension_column', [0, 224, 0], 'leg_root');
  b.group('hip_assembly', [0, 204.8, 0], 'leg_root');
  b.group('thigh', [0, 204.8, 0], 'hip_assembly');
  b.group('shin', [0, 117.6, 0], 'thigh');
  b.group('knee_shield', [0, 117.6, -18], 'shin');
  b.group('foot', [0, 20.0, 0], 'shin');

  // === 1. CEILING GANTRY & TELESCOPING SUSPENSION PISTON ===
  // Flush with ceiling at y = 224 (14 blocks), spans down to y = 204.8
  b.boxBounds('ceiling_flange', 'ceiling_gantry', [-29.5, 216, -29.5], [29.5, 224, 29.5], 'gunmetal');
  b.boxBounds('ceiling_hazard', 'ceiling_gantry', [-30.2, 211, -30.2], [30.2, 216, 30.2], 'hazard');
  b.boxBounds('ceiling_collar', 'ceiling_gantry', [-25, 204.5, -25], [25, 211, 25], 'gunmetalDark');
  for (const sx of [-1, 1]) {
    for (const sz of [-1, 1]) {
      b.box('gantry_clamp_' + sx + '_' + sz, 'ceiling_gantry', [sx * 26.5, 219.5, sz * 26.5], [8, 8, 8], 'steelLight');
    }
  }
  // Telescoping chrome hydraulic shaft attached to ceiling_gantry (scales in Y when hip drops during kick!)
  b.boxBounds('suspension_shaft_core', 'suspension_column', [-11, 198, -11], [11, 224, 11], 'pistonChrome');
  b.boxBounds('suspension_rail_l', 'suspension_column', [13.5, 200, -5], [19, 224, 5], 'steelLight');
  b.boxBounds('suspension_rail_r', 'suspension_column', [-19, 200, -5], [-13.5, 224, 5], 'steelLight');

  // === 2. HIP CLEVIS HOUSING ===
  b.box('hip_drum', 'hip_assembly', [0, 204.8, 0], [54, 18, 36], 'gunmetalDark');
  b.box('hip_cap_l', 'hip_assembly', [28.5, 204.8, 0], [5, 16, 22], 'brass');
  b.box('hip_cap_r', 'hip_assembly', [-28.5, 204.8, 0], [5, 16, 22], 'brass');
  b.box('hip_beacon_f', 'hip_assembly', [0, 204.8, -19], [16, 5, 2.5], 'lampAmber', [0, 0, 0], null, { shade: false });

  // === 3. THIGH (HIP 204.8 -> KNEE 117.6, LENGTH 87.2 BB = 5.45 BLOCKS) ===
  b.boxBounds('thigh_core', 'thigh', [-21, 122, -16], [21, 201, 16], 'gunmetal');
  b.boxBounds('thigh_front_armor', 'thigh', [-23.5, 132, -23], [23.5, 195, -15], 'oliveArmor');
  b.boxBounds('thigh_front_ridge', 'thigh', [-14, 138, -26.5], [14, 188, -22.5], 'gunmetalDark');
  b.boxBounds('thigh_hazard_band', 'thigh', [-24.5, 178, -24.5], [24.5, 186, 20.5], 'hazard');
  b.boxBounds('thigh_rear_armor', 'thigh', [-20, 128, 15], [20, 194, 23], 'oliveDark');
  for (const sign of [-1, 1]) {
    const tag = sign > 0 ? 'l' : 'r';
    b.boxBounds('thigh_side_plate_' + tag, 'thigh',
      [sign > 0 ? 21 : -28.5, 130, -19], [sign > 0 ? 28.5 : -21, 196, 19], 'gunmetal');
    // Twin massive exterior hydraulic cylinders along thigh flanks
    b.box('thigh_piston_upper_' + tag, 'thigh', [sign * 27.5, 174, -8], [7, 36, 7], 'copper');
    b.box('thigh_piston_rod_' + tag, 'thigh', [sign * 27.5, 142, -8], [4.2, 34, 4.2], 'pistonChrome');
    b.box('thigh_rear_pipe_' + tag, 'thigh', [sign * 14, 160, 25], [5.5, 60, 5.5], 'brass');
    b.box('thigh_bolt_top_' + tag, 'thigh', [sign * 29.2, 190, -12], [2.4, 5, 5], 'steelLight');
    b.box('thigh_bolt_bot_' + tag, 'thigh', [sign * 29.2, 136, -12], [2.4, 5, 5], 'steelLight');
  }
  for (let i = 0; i < 4; i++) {
    b.box('thigh_vent_' + i, 'thigh', [0, 144 + i * 11, -27.2], [11, 3.2, 2.2], 'steelLight');
  }

  // === 4. KNEE SERVO DRUM & SHIN (KNEE 117.6 -> ANKLE 20.0, LENGTH 97.6 BB = 6.10 BLOCKS) ===
  b.box('knee_axle', 'shin', [0, 117.6, 0], [54, 21, 28], 'gunmetalDark');
  for (const sign of [-1, 1]) {
    const tag = sign > 0 ? 'l' : 'r';
    b.box('knee_gear_cap_' + tag, 'shin', [sign * 28.5, 117.6, 0], [5, 19, 19], 'copper');
    b.box('knee_gear_hub_' + tag, 'shin', [sign * 31.2, 117.6, 0], [2.4, 10, 10], 'brass');
  }
  // Articulated beveled front kneecap shield
  b.box('kneecap_main', 'knee_shield', [0, 118, -22.5], [38, 25, 10], 'oliveArmor', [8, 0, 0]);
  b.box('kneecap_crest', 'knee_shield', [0, 129, -20], [30, 8, 9], 'gunmetal', [22, 0, 0]);
  b.box('kneecap_lower', 'knee_shield', [0, 106, -21], [30, 8, 8], 'gunmetal', [-18, 0, 0]);
  b.box('kneecap_lamp', 'knee_shield', [0, 118, -28], [22, 4.5, 2.2], 'lampAmber', [8, 0, 0], null, { shade: false });

  // Shin armored shaft & heavy greaves
  b.boxBounds('shin_core', 'shin', [-18.5, 24, -14.5], [18.5, 108, 14.5], 'gunmetal');
  b.boxBounds('shin_front_greave', 'shin', [-21.5, 32, -21.5], [21.5, 103, -13.5], 'oliveArmor');
  b.boxBounds('shin_front_rib', 'shin', [-10.5, 36, -24.5], [10.5, 98, -21], 'steelLight');
  b.boxBounds('shin_ankle_collar', 'shin', [-25, 21, -22], [25, 33, 20], 'hazard');
  for (const sign of [-1, 1]) {
    const tag = sign > 0 ? 'l' : 'r';
    b.boxBounds('shin_side_greave_' + tag, 'shin',
      [sign > 0 ? 18.5 : -25.5, 34, -17], [sign > 0 ? 25.5 : -18.5, 104, 16], 'gunmetalDark');
    // Rear twin diesel exhaust stacks & calf hydraulic damper
    b.box('shin_exhaust_' + tag, 'shin', [sign * 13, 74, 21.5], [7.5, 58, 7.5], 'gunmetalDark', [-6, 0, 0]);
    b.box('shin_exhaust_tip_' + tag, 'shin', [sign * 13, 103, 18.5], [9, 6, 9], 'copper', [-6, 0, 0]);
    b.box('shin_damper_cyl_' + tag, 'shin', [sign * 25.5, 76, 6], [6, 36, 6], 'brass');
    b.box('shin_damper_rod_' + tag, 'shin', [sign * 25.5, 44, 6], [3.6, 34, 3.6], 'pistonChrome');
    b.box('shin_side_lamp_' + tag, 'shin', [sign * 26.2, 62, -6], [2, 16, 4.5], 'lampRed', [0, 0, 0], null, { shade: false });
  }

  // === 5. COLOSSAL INDUSTRIAL CRUSHER BOOT (EXACT ZOMBOSSKICK.FOOT ALIGNMENT!) ===
  // ZombossKick.FOOT = (-1.7, -1.25, -1.2) to (1.7, 0.38, 2.25) relative to ankle (0, 20.0, 0)
  // In BB coords (front = -Z): x in [-27.2, 27.2], y in [0, 26.08], z in [-36.0, +19.2]
  b.boxBounds('foot_sole_base', 'foot', [-27.2, 0, -34.5], [27.2, 5.5, 19.2], 'rubberDark');
  b.boxBounds('foot_mid_chassis', 'foot', [-26.2, 5.5, -33.5], [26.2, 19.5, 18.2], 'gunmetal');
  b.boxBounds('foot_ankle_cap', 'foot', [-22, 19.5, -17], [22, 26.0, 14], 'oliveDark');
  // Sloped armored instep & massive forward ramming toe-plow reaching EXACT z = -36.0!
  b.box('foot_instep_plate', 'foot', [0, 20.5, -24], [42, 9, 17], 'oliveArmor', [-20, 0, 0]);
  b.boxBounds('foot_toe_plow', 'foot', [-24.5, 3.5, -36.0], [24.5, 15.5, -30.5], 'toeOrange');
  b.boxBounds('foot_toe_bumper', 'foot', [-20, 6.5, -36.0], [20, 12.2, -33.8], 'hazard');
  // Heel stabilizer & perimeter warning beacons
  b.boxBounds('foot_heel_spur', 'foot', [-22, 3, 16], [22, 13, 19.2], 'gunmetalDark');
  b.box('foot_lamp_f', 'foot', [0, 17.5, -34.0], [18, 3.6, 2.2], 'lampRed', [0, 0, 0], null, { shade: false });
  b.box('foot_lamp_b', 'foot', [0, 14.5, 19.0], [18, 3.6, 2.2], 'lampRed', [0, 0, 0], null, { shade: false });
  for (const sign of [-1, 1]) {
    const tag = sign > 0 ? 'l' : 'r';
    b.box('foot_lamp_side_' + tag, 'foot', [sign * 27.0, 12.5, -8], [2.2, 4.2, 20], 'lampRed', [0, 0, 0], null, { shade: false });
    b.box('foot_toe_claw_' + tag, 'foot', [sign * 19, 4.5, -35.2], [7, 8, 5], 'steelLight');
    b.box('foot_ankle_strut_' + tag, 'foot', [sign * 23, 21, -4], [5, 11, 12], 'brass');
  }
  // Heavy sole cleats along bottom
  for (let i = 0; i < 4; i++) {
    b.box('foot_cleat_' + i, 'foot', [0, 1.0, -28 + i * 14], [52, 2.0, 5.5], 'gunmetalDark');
  }

  const stats = b.buildAndTexture('zomboss_leg');

  // === GECKOLIB ANIMATIONS ===
  // 1. Idle (2.4s loop): subtle pneumatic breathing & piston tension
  b.addAnimation('idle', 2.4, true, {
    hip_assembly: {
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 1.2, v: [0, -1.6, 0], easing: 'easeInOutSine' },
        { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    suspension_column: {
      scale: [
        { t: 0.0, v: [1, 1, 1] },
        { t: 1.2, v: [1, 1.08, 1], easing: 'easeInOutSine' },
        { t: 2.4, v: [1, 1, 1], easing: 'easeInOutSine' }
      ]
    },
    thigh: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 1.2, v: [2.5, 0, 0], easing: 'easeInOutSine' },
        { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    shin: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 1.2, v: [-5.0, 0, 0], easing: 'easeInOutSine' },
        { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    foot: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 1.2, v: [2.5, 0, 0], easing: 'easeInOutSine' },
        { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    }
  });

  // 2. Walk Step (0.8s loop): weighty mecha stride with knee lift & heavy heel-flat stomp
  b.addAnimation('walk_step', 0.8, true, {
    hip_assembly: {
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.30, v: [0, 14, 0], easing: 'easeOutQuad' },
        { t: 0.55, v: [0, 4, 0], easing: 'easeInQuad' },
        { t: 0.65, v: [0, -5, 0], easing: 'easeOutExpo' },
        { t: 0.8, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    thigh: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.32, v: [18, 0, 0], easing: 'easeOutCubic' },
        { t: 0.62, v: [5, 0, 0], easing: 'easeInCubic' },
        { t: 0.8, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    shin: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.28, v: [-28, 0, 0], easing: 'easeOutCubic' },
        { t: 0.58, v: [-10, 0, 0], easing: 'easeInQuad' },
        { t: 0.8, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    foot: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.30, v: [14, 0, 0], easing: 'easeOutQuad' },
        { t: 0.62, v: [4, 0, 0], easing: 'easeInExpo' },
        { t: 0.8, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    }
  });

  // 3. Stomp (3.2s = 64 ticks, synced to Zomboss STOMP_IMPACT = 34 (1.7s), STOMP_END = 64 (3.2s))
  b.addAnimation('stomp', 3.2, false, {
    hip_assembly: {
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.45, v: [0, -8, 0], easing: 'easeInOutQuad' },
        { t: 1.25, v: [0, 18, 0], easing: 'easeOutCubic' },
        { t: 1.55, v: [0, 14, 0], easing: 'easeInQuad' },
        { t: 1.70, v: [0, -14, 0], easing: 'easeInExpo' },
        { t: 1.95, v: [0, -6, 0], easing: 'easeOutBounce' },
        { t: 2.55, v: [0, 6, 0], easing: 'easeInOutQuad' },
        { t: 3.2, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    suspension_column: {
      scale: [
        { t: 0.0, v: [1, 1, 1] },
        { t: 1.25, v: [1, 0.5, 1], easing: 'easeOutCubic' },
        { t: 1.70, v: [1, 1.75, 1], easing: 'easeInExpo' },
        { t: 3.2, v: [1, 1, 1], easing: 'easeOutSine' }
      ]
    },
    thigh: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.45, v: [12, 0, 0], easing: 'easeInOutQuad' },
        { t: 1.25, v: [32, 0, 0], easing: 'easeOutCubic' },
        { t: 1.70, v: [14, 0, 0], easing: 'easeInExpo' },
        { t: 2.25, v: [4, 0, 0], easing: 'easeOutQuad' },
        { t: 3.2, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    shin: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.45, v: [-24, 0, 0], easing: 'easeInOutQuad' },
        { t: 1.25, v: [-54, 0, 0], easing: 'easeOutCubic' },
        { t: 1.70, v: [-28, 0, 0], easing: 'easeInExpo' },
        { t: 2.25, v: [-8, 0, 0], easing: 'easeOutQuad' },
        { t: 3.2, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    foot: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.45, v: [12, 0, 0], easing: 'easeInOutQuad' },
        { t: 1.25, v: [22, 0, 0], easing: 'easeOutCubic' },
        { t: 1.70, v: [14, 0, 0], easing: 'easeInExpo' },
        { t: 2.25, v: [4, 0, 0], easing: 'easeOutQuad' },
        { t: 3.2, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    }
  });

  // 4. Natural Biomechanical Articulated Forward Kick (2.15s = 43 ticks)
  // Phase 1 (0.00-0.25s): Foot peels off floor, slight knee bend & ankle trail
  // Phase 2 (0.25-0.68s): Deep coiled backswing windup (thigh -24°, shin local -58°)
  // Phase 3 (0.68-0.94s): Kinetic whip chamber — thigh drives forward FIRST (+38°) while shin lags bent (-56°)!
  // Phase 4 (0.94-1.18s): Explosive knee snap-extension (+62° thigh, -10° local shin = +52° world) right at player height!
  // Phase 5 (1.18-1.32s): High momentum follow-through arc (+68° thigh, toe tilts up)
  // Phase 6 (1.32-1.88s): Gravity swing-back with natural knee bend & heavy hydraulic shock-absorber plant
  // Phase 7 (1.88-2.15s): Pneumatic settle back to standing
  b.addAnimation('kick', 2.15, false, {
    hip_assembly: {
      position: [
        { t: 0.00, v: [0, 0, 0] },
        { t: 0.25, v: [0, 4, 2], easing: 'easeOutQuad' },
        { t: 0.68, v: [0, -4, 8], easing: 'easeInOutSine' },
        { t: 0.94, v: [0, -10, -6], easing: 'easeInCubic' },
        { t: 1.20, v: [0, -64, -14], easing: 'easeOutExpo' },
        { t: 1.32, v: [0, -58, -12], easing: 'easeOutSine' },
        { t: 1.62, v: [0, -4, -2], easing: 'easeInOutQuad' },
        { t: 1.88, v: [0, -2.5, 0], easing: 'easeOutQuad' },
        { t: 2.15, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    suspension_column: {
      scale: [
        { t: 0.00, v: [1, 1.0, 1] },
        { t: 0.25, v: [1, 0.88, 1], easing: 'easeOutQuad' },
        { t: 0.68, v: [1, 1.15, 1], easing: 'easeInOutSine' },
        { t: 0.94, v: [1, 1.35, 1], easing: 'easeInCubic' },
        { t: 1.20, v: [1, 3.20, 1], easing: 'easeOutExpo' },
        { t: 1.32, v: [1, 2.98, 1], easing: 'easeOutSine' },
        { t: 1.62, v: [1, 1.15, 1], easing: 'easeInOutQuad' },
        { t: 1.88, v: [1, 1.10, 1], easing: 'easeOutQuad' },
        { t: 2.15, v: [1, 1.0, 1], easing: 'easeOutSine' }
      ],
      position: [
        { t: 0.00, v: [0, 0, 0] },
        { t: 0.68, v: [0, 0, 8], easing: 'easeInOutSine' },
        { t: 0.94, v: [0, 0, -6], easing: 'easeInCubic' },
        { t: 1.20, v: [0, 0, -14], easing: 'easeOutExpo' },
        { t: 1.32, v: [0, 0, -12], easing: 'easeOutSine' },
        { t: 1.62, v: [0, 0, -2], easing: 'easeInOutQuad' },
        { t: 1.88, v: [0, 0, 0], easing: 'easeOutQuad' },
        { t: 2.15, v: [0, 0, 0] }
      ]
    },
    ceiling_gantry: {
      position: [
        { t: 0.00, v: [0, 0, 0] },
        { t: 0.68, v: [0, 0, 8], easing: 'easeInOutSine' },
        { t: 0.94, v: [0, 0, -6], easing: 'easeInCubic' },
        { t: 1.20, v: [0, 0, -14], easing: 'easeOutExpo' },
        { t: 1.32, v: [0, 0, -12], easing: 'easeOutSine' },
        { t: 1.62, v: [0, 0, -2], easing: 'easeInOutQuad' },
        { t: 1.88, v: [0, 0, 0], easing: 'easeOutQuad' },
        { t: 2.15, v: [0, 0, 0] }
      ]
    },
    thigh: {
      rotation: [
        { t: 0.00, v: [0, 0, 0] },
        { t: 0.25, v: [-8, 0, 0], easing: 'easeOutQuad' },
        { t: 0.68, v: [-24, 0, 0], easing: 'easeInOutSine' },
        { t: 0.94, v: [38, 0, 0], easing: 'easeInCubic' },
        { t: 1.20, v: [62, 0, 0], easing: 'easeOutExpo' },
        { t: 1.32, v: [68, 0, 0], easing: 'easeOutSine' },
        { t: 1.62, v: [24, 0, 0], easing: 'easeInOutQuad' },
        { t: 1.88, v: [6, 0, 0], easing: 'easeOutQuad' },
        { t: 2.15, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    shin: {
      rotation: [
        { t: 0.00, v: [0, 0, 0] },
        { t: 0.25, v: [-24, 0, 0], easing: 'easeOutQuad' },
        { t: 0.68, v: [-58, 0, 0], easing: 'easeInOutSine' },
        { t: 0.94, v: [-56, 0, 0], easing: 'easeInQuad' },
        { t: 1.20, v: [-10, 0, 0], easing: 'easeOutExpo' },
        { t: 1.32, v: [-14, 0, 0], easing: 'easeOutSine' },
        { t: 1.62, v: [-42, 0, 0], easing: 'easeInOutQuad' },
        { t: 1.88, v: [-12, 0, 0], easing: 'easeOutQuad' },
        { t: 2.15, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    knee_shield: {
      rotation: [
        { t: 0.00, v: [0, 0, 0] },
        { t: 0.68, v: [18, 0, 0], easing: 'easeInOutSine' },
        { t: 0.94, v: [16, 0, 0], easing: 'easeInQuad' },
        { t: 1.20, v: [-4, 0, 0], easing: 'easeOutExpo' },
        { t: 1.62, v: [12, 0, 0], easing: 'easeInOutQuad' },
        { t: 2.15, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    },
    foot: {
      rotation: [
        { t: 0.00, v: [0, 0, 0] },
        { t: 0.25, v: [18, 0, 0], easing: 'easeOutQuad' },
        { t: 0.68, v: [42, 0, 0], easing: 'easeInOutSine' },
        { t: 0.94, v: [26, 0, 0], easing: 'easeInQuad' },
        { t: 1.20, v: [-52, 0, 0], easing: 'easeOutExpo' },
        { t: 1.32, v: [-36, 0, 0], easing: 'easeOutSine' },
        { t: 1.62, v: [22, 0, 0], easing: 'easeInOutQuad' },
        { t: 1.88, v: [6, 0, 0], easing: 'easeOutQuad' },
        { t: 2.15, v: [0, 0, 0], easing: 'easeOutSine' }
      ]
    }
  });

  Modes.options.edit.select();
  frameCamera([235, 132, -265], [0, 112, 0]);

  globalThis.ZombossLastBuild = { name: 'zomboss_leg', stats };
})();
