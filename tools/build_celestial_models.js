(() => {
  const { setupProject, createBuilder, exportAll, frameCamera, LUNAR_PALETTE } = globalThis.CelestialBB;

  function buildPhase1() {
    setupProject('Celestial Champion Phase 1', 'celestial_champion_p1', 1024);
    const b = createBuilder(LUNAR_PALETTE, 1024, 1.4);

    // Coordinates: 16 BB units = 1 block. Front faces -Z. Total height ~58 units (~3.6 blocks).
    b.group('root', [0, 0, 0]);
    b.group('roll_body', [0, 29, 0], 'root');
    b.group('monolith_core', [0, 29, 0], 'roll_body');
    b.group('eye_socket', [0, 41, -15], 'monolith_core');
    b.group('shell_front', [0, 34, -12], 'roll_body');
    b.group('shell_back', [0, 34, 12], 'roll_body');
    b.group('shell_left', [14, 30, 0], 'roll_body');
    b.group('shell_right', [-14, 30, 0], 'roll_body');
    b.group('shell_crown', [0, 52, 0], 'roll_body');
    b.group('foot_left', [10, 12, 0], 'root');
    b.group('foot_right', [-10, 12, 0], 'root');

    // Inner spherical moon-rock core (visible when rolling or through armor seams)
    b.box('inner_sphere_a', 'monolith_core', [0, 30, 0], [26, 26, 26], 'moonRockDark');
    b.box('inner_sphere_b', 'monolith_core', [0, 30, 0], [30, 20, 20], 'moonRock');
    b.box('inner_sphere_c', 'monolith_core', [0, 30, 0], [20, 30, 20], 'moonRock');
    b.box('inner_sphere_d', 'monolith_core', [0, 30, 0], [20, 20, 30], 'moonRock');
    b.box('core_glow_seam_x', 'monolith_core', [0, 30, 0], [31, 4, 12], 'lunarCore');
    b.box('core_glow_seam_z', 'monolith_core', [0, 30, 0], [12, 4, 31], 'lunarCore');

    // Tapered inverted-teardrop shield monolith front & back (matching alterguardian_phase1.png!)
    b.box('shield_front_upper', 'shell_front', [0, 42, -13], [28, 16, 7], 'moonRune');
    b.box('shield_front_mid', 'shell_front', [0, 28, -14], [22, 16, 7], 'moonRune', [6, 0, 0]);
    b.box('shield_front_tip', 'shell_front', [0, 14, -11.5], [13, 14, 6], 'moonRock', [14, 0, 0]);
    b.box('shield_front_point', 'shell_front', [0, 6, -8.5], [7, 7, 5], 'moonRockDark', [20, 0, 0]);
    b.box('shield_front_rib_l', 'shell_front', [12, 34, -14.5], [6, 26, 5], 'moonRockLight', [0, -14, -10]);
    b.box('shield_front_rib_r', 'shell_front', [-12, 34, -14.5], [6, 26, 5], 'moonRockLight', [0, 14, 10]);

    // Iconic diamond eye cavity on upper front shield
    b.box('eye_frame_outer', 'eye_socket', [0, 41, -16.8], [10, 10, 3], 'moonRockDark', [0, 0, 45]);
    b.box('eye_frame_inner', 'eye_socket', [0, 41, -17.6], [7, 7, 2.5], 'lunarDark', [0, 0, 45]);
    b.box('eye_pupil_glow', 'eye_socket', [0, 41, -18.2], [4, 4, 2], 'lunarEye', [0, 0, 45]);

    // Back carved shield monolith
    b.box('shield_back_upper', 'shell_back', [0, 42, 13], [28, 16, 7], 'moonRune');
    b.box('shield_back_mid', 'shell_back', [0, 28, 14], [22, 16, 7], 'moonRock', [-6, 0, 0]);
    b.box('shield_back_tip', 'shell_back', [0, 14, 11.5], [13, 14, 6], 'moonRockDark', [-14, 0, 0]);
    b.box('shield_back_spine', 'shell_back', [0, 34, 16.8], [6, 30, 4], 'moonRockLight');

    // Heavy curved side carapace shell-flaps (left & right)
    for (const [sign, bone] of [[1, 'shell_left'], [-1, 'shell_right']]) {
      const s = sign > 0 ? 'l' : 'r';
      b.box('side_upper_' + s, bone, [sign * 16, 40, 0], [8, 18, 22], 'moonRune', [0, 0, -sign * 10]);
      b.box('side_mid_' + s, bone, [sign * 17.5, 26, 0], [7, 16, 18], 'moonRock', [0, 0, sign * 8]);
      b.box('side_lower_' + s, bone, [sign * 14, 14, 0], [6, 12, 13], 'moonRockDark', [0, 0, sign * 22]);
      b.box('side_ridge_f_' + s, bone, [sign * 16.5, 34, -9], [5, 22, 5], 'moonRockLight', [0, -sign * 25, -sign * 6]);
      b.box('side_ridge_b_' + s, bone, [sign * 16.5, 34, 9], [5, 22, 5], 'moonRockLight', [0, sign * 25, -sign * 6]);
      b.box('side_jade_seam_' + s, bone, [sign * 19.2, 32, 0], [2, 12, 4], 'moonglass');
    }

    // Layered crown cap at top of monolith
    b.box('crown_center', 'shell_crown', [0, 54, 0], [16, 8, 16], 'moonRockLight');
    b.box('crown_crest_l', 'shell_crown', [10, 51, 0], [10, 7, 18], 'moonRock', [0, 0, -18]);
    b.box('crown_crest_r', 'shell_crown', [-10, 51, 0], [10, 7, 18], 'moonRock', [0, 0, 18]);
    b.box('crown_crest_f', 'shell_crown', [0, 51, -10], [16, 7, 8], 'moonRune', [18, 0, 0]);
    b.box('crown_crest_b', 'shell_crown', [0, 51, 10], [16, 7, 8], 'moonRockDark', [-18, 0, 0]);
    b.box('crown_gem', 'shell_crown', [0, 59, 0], [5, 5, 5], 'moonglassBright', [0, 45, 0]);

    // Heavy stone shell-plate stomp feet (retract when rolling!)
    for (const [sign, bone] of [[1, 'foot_left'], [-1, 'foot_right']]) {
      const s = sign > 0 ? 'l' : 'r';
      b.box('foot_upper_' + s, bone, [sign * 11, 10, 0], [10, 8, 12], 'moonRockDark');
      b.box('foot_sole_' + s, bone, [sign * 12, 3.5, -1], [12, 7, 15], 'moonRock');
      b.box('foot_toe_' + s, bone, [sign * 12, 2.5, -9], [9, 5, 5], 'moonRockLight');
    }

    const stats = b.buildAndTexture('celestial_champion_p1');

    // Animations
    b.addAnimation('idle', 2.4, true, {
      roll_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 2.2, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      shell_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 0, -5] }, { t: 2.4, v: [0, 0, 0] }] },
      shell_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 0, 5] }, { t: 2.4, v: [0, 0, 0] }] }
    });
    b.addAnimation('walk', 1.0, true, {
      roll_body: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.25, v: [0, 3, 0] }, { t: 0.5, v: [0, 0, 0] }, { t: 0.75, v: [0, 3, 0] }, { t: 1.0, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, -4] }, { t: 0.5, v: [0, 0, 4] }, { t: 1.0, v: [0, 0, -4] }]
      },
      foot_left: { position: [{ t: 0, v: [0, 0, -4] }, { t: 0.25, v: [0, 5, 0] }, { t: 0.5, v: [0, 0, 4] }, { t: 1.0, v: [0, 0, -4] }] },
      foot_right: { position: [{ t: 0, v: [0, 0, 4] }, { t: 0.5, v: [0, 0, -4] }, { t: 0.75, v: [0, 5, 0] }, { t: 1.0, v: [0, 0, 4] }] }
    });
    b.addAnimation('roll_windup', 0.9, false, {
      roll_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 6, 0] }, { t: 0.9, v: [0, -6, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [-18, 0, 0] }, { t: 0.9, v: [22, 0, 0] }] },
      foot_left: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [-4, 10, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 0.6, v: [0.3, 0.3, 0.3] }] },
      foot_right: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [4, 10, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 0.6, v: [0.3, 0.3, 0.3] }] },
      shell_left: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.7, v: [-3, 0, 0] }] },
      shell_right: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.7, v: [3, 0, 0] }] }
    });
    b.addAnimation('roll', 0.5, true, {
      roll_body: {
        position: [{ t: 0, v: [0, -6, 0] }, { t: 0.25, v: [0, -3, 0] }, { t: 0.5, v: [0, -6, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.25, v: [180, 0, 0] }, { t: 0.5, v: [360, 0, 0] }]
      },
      foot_left: { scale: [{ t: 0, v: [0.1, 0.1, 0.1] }] },
      foot_right: { scale: [{ t: 0, v: [0.1, 0.1, 0.1] }] }
    });
    b.addAnimation('roll_slam', 0.9, false, {
      roll_body: {
        position: [{ t: 0, v: [0, 14, 0] }, { t: 0.3, v: [0, -5, 0] }, { t: 0.55, v: [0, 2, 0] }, { t: 0.9, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [15, 0, 0] }, { t: 0.3, v: [0, 0, 0] }]
      }
    });
    b.addAnimation('tantrum', 0.65, true, {
      roll_body: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.28, v: [0, 12, 0] }, { t: 0.45, v: [0, -4, 0] }, { t: 0.65, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.28, v: [-12, 0, 0] }, { t: 0.45, v: [10, 0, 0] }, { t: 0.65, v: [0, 0, 0] }]
      },
      shell_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.28, v: [0, 0, -18] }, { t: 0.45, v: [0, 0, 6] }, { t: 0.65, v: [0, 0, 0] }] },
      shell_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.28, v: [0, 0, 18] }, { t: 0.45, v: [0, 0, -6] }, { t: 0.65, v: [0, 0, 0] }] }
    });
    b.addAnimation('shield', 1.6, true, {
      roll_body: { position: [{ t: 0, v: [0, -7, 0] }, { t: 0.8, v: [0, -5.5, 0] }, { t: 1.6, v: [0, -7, 0] }] },
      shell_front: { position: [{ t: 0, v: [0, 0, 3] }] },
      shell_back: { position: [{ t: 0, v: [0, 0, -3] }] },
      shell_left: { position: [{ t: 0, v: [-3.5, 0, 0] }] },
      shell_right: { position: [{ t: 0, v: [3.5, 0, 0] }] },
      shell_crown: { position: [{ t: 0, v: [0, -4, 0] }] },
      foot_left: { scale: [{ t: 0, v: [0.2, 0.2, 0.2] }] },
      foot_right: { scale: [{ t: 0, v: [0.2, 0.2, 0.2] }] }
    });
    b.addAnimation('spawn', 1.8, false, {
      roll_body: {
        position: [{ t: 0, v: [0, 60, 0] }, { t: 0.55, v: [0, -6, 0] }, { t: 0.9, v: [0, 4, 0] }, { t: 1.4, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [360, 0, 0] }, { t: 0.55, v: [0, 0, 0] }]
      }
    });
    b.addAnimation('phase_break', 3.0, false, {
      roll_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 5, 0] }, { t: 2.2, v: [0, 10, 0] }] },
      shell_front: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 2, -6] }, { t: 2.8, v: [0, -10, -28] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.8, v: [-55, 0, 0] }] },
      shell_back: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 2, 6] }, { t: 2.8, v: [0, -10, 28] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.8, v: [55, 0, 0] }] },
      shell_left: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [6, 2, 0] }, { t: 2.8, v: [28, -8, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.8, v: [0, 0, -65] }] },
      shell_right: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [-6, 2, 0] }, { t: 2.8, v: [-28, -8, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.8, v: [0, 0, 65] }] },
      shell_crown: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 8, 0] }, { t: 2.8, v: [0, 32, 0] }] }
    });

    Modes.options.edit.select();
    frameCamera([72, 48, -96], [0, 28, 0]);
    return { name: 'celestial_champion_p1', stats, exp: exportAll('celestial_champion_p1', stats.dataUrl) };
  }

  function buildPhase2() {
    setupProject('Celestial Champion Phase 2', 'celestial_champion_p2', 1024);
    const b = createBuilder(LUNAR_PALETTE, 1024, 1.35);

    // Height ~72 units (~4.5 blocks). Glowing cloud torso, horned slate/moonglass collar, twin floating moonglass blade arms!
    b.group('root', [0, 0, 0]);
    b.group('spin_root', [0, 34, 0], 'root');
    b.group('torso_mist', [0, 34, 0], 'spin_root');
    b.group('head_collar', [0, 56, 0], 'torso_mist');
    b.group('arm_left', [22, 42, 0], 'spin_root');
    b.group('arm_right', [-22, 42, 0], 'spin_root');
    b.group('skirt_ring', [0, 14, 0], 'spin_root');

    // Luminous ice-cyan mist cloud torso (matching alterguardian_phase2.png!)
    b.box('mist_center', 'torso_mist', [0, 35, 0], [26, 28, 24], 'lunarMist');
    b.box('mist_lobe_l', 'torso_mist', [11, 37, 1], [14, 22, 18], 'lunarMistPale', [0, 0, -10]);
    b.box('mist_lobe_r', 'torso_mist', [-11, 37, 1], [14, 22, 18], 'lunarMistPale', [0, 0, 10]);
    b.box('mist_lobe_f', 'torso_mist', [0, 33, -10], [18, 22, 10], 'lunarMistPale');
    b.box('mist_lobe_b', 'torso_mist', [0, 35, 10], [20, 24, 10], 'lunarMist');
    b.box('mist_upper_puff', 'torso_mist', [0, 47, 0], [18, 10, 16], 'lunarMistPale');
    b.box('mist_lower_tail', 'torso_mist', [0, 18, 0], [14, 14, 14], 'lunarMist');
    // Glowing blue lunar core star inside chest
    b.box('inner_star_a', 'torso_mist', [0, 36, -15.5], [7, 7, 3], 'lunarCore', [0, 0, 45]);
    b.box('inner_star_b', 'torso_mist', [0, 36, -16.2], [4, 4, 2], 'lunarEye');

    // Iconic horned dark slate collar/headpiece with diamond eye & 4 jade moonglass spikes + 2 curved mandibles
    b.box('collar_base', 'head_collar', [0, 56, 0], [16, 14, 14], 'moonRock');
    b.box('collar_crown_arch', 'head_collar', [0, 64, 0], [12, 8, 12], 'moonRockDark');
    b.box('collar_eye_hole', 'head_collar', [0, 58, -7.2], [7, 7, 2], 'lunarDark', [0, 0, 45]);
    b.box('collar_eye_glow', 'head_collar', [0, 58, -7.8], [4, 4, 1.5], 'lunarEye', [0, 0, 45]);
    // 4 radial jade moonglass crest spikes around collar
    b.box('crest_spike_tl', 'head_collar', [6, 68, 0], [4, 8, 4], 'moonglassBright', [0, 0, -25]);
    b.box('crest_spike_tr', 'head_collar', [-6, 68, 0], [4, 8, 4], 'moonglassBright', [0, 0, 25]);
    b.box('crest_spike_sl', 'head_collar', [11, 61, 0], [7, 4, 4], 'moonglass', [0, 0, -10]);
    b.box('crest_spike_sr', 'head_collar', [-11, 61, 0], [7, 4, 4], 'moonglass', [0, 0, 10]);
    // Two downward/outward jade moonglass mandibles under the collar
    b.box('mandible_l', 'head_collar', [11, 50, -3], [11, 4.5, 4.5], 'moonglassBright', [0, -18, 28]);
    b.box('mandible_r', 'head_collar', [-11, 50, -3], [11, 4.5, 4.5], 'moonglassBright', [0, 18, -28]);

    // Twin massive floating arms: rocky moon-rock pauldrons + huge jagged jade moonglass stalactite blades!
    for (const [sign, bone] of [[1, 'arm_left'], [-1, 'arm_right']]) {
      const s = sign > 0 ? 'l' : 'r';
      b.box('pauldron_top_' + s, bone, [sign * 25, 46, -2], [11, 14, 12], 'moonRock', [0, 0, -sign * 12]);
      b.box('pauldron_crest_' + s, bone, [sign * 27, 54, -2], [7, 8, 8], 'moonRockLight', [0, 0, -sign * 18]);
      b.box('pauldron_rune_' + s, bone, [sign * 25, 42, -7], [9, 10, 4], 'moonRune');
      // Giant tapered jade-mint moonglass blade
      b.box('blade_upper_' + s, bone, [sign * 25, 33, -3], [10, 14, 10], 'moonglass');
      b.box('blade_mid_' + s, bone, [sign * 25, 21, -3], [8, 12, 8], 'moonglassBright', [4, 0, 0]);
      b.box('blade_tip_' + s, bone, [sign * 25, 11, -3], [5, 10, 5], 'moonglassBright', [6, 0, 0]);
      b.box('blade_point_' + s, bone, [sign * 25, 4, -3], [3, 6, 3], 'moonglassDark');
      b.box('blade_edge_' + s, bone, [sign * 28.5, 24, -3], [3, 18, 4], 'moonglassDark', [0, 0, sign * 6]);
    }

    // Broken dark slate carapace skirt plates floating around lower cloud body
    for (let i = 0; i < 6; i++) {
      const ang = (i / 6) * Math.PI * 2;
      const deg = ang * 180 / Math.PI;
      const r = 16;
      b.box('skirt_plate_' + i, 'skirt_ring', [Math.cos(ang) * r, 14, Math.sin(ang) * r], [5, 11, 11],
        i % 2 === 0 ? 'moonRock' : 'moonRockDark', [0, -deg, 14]);
      b.box('skirt_shard_' + i, 'skirt_ring', [Math.cos(ang) * (r + 1), 7, Math.sin(ang) * (r + 1)], [3.5, 6, 5],
        'moonglass', [0, -deg, 18]);
    }

    const stats = b.buildAndTexture('celestial_champion_p2');

    // Animations
    b.addAnimation('idle', 2.4, true, {
      torso_mist: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 3, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      arm_left: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [1.5, 4, 0] }, { t: 2.4, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, -5] }, { t: 1.2, v: [0, 0, -12] }, { t: 2.4, v: [0, 0, -5] }] },
      arm_right: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [-1.5, 4, 0] }, { t: 2.4, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, 5] }, { t: 1.2, v: [0, 0, 12] }, { t: 2.4, v: [0, 0, 5] }] },
      skirt_ring: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.4, v: [0, 360, 0] }] }
    });
    b.addAnimation('walk', 1.2, true, {
      torso_mist: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 4, 0] }, { t: 1.2, v: [0, 0, 0] }], rotation: [{ t: 0, v: [8, 0, 0] }] },
      arm_left: { rotation: [{ t: 0, v: [-15, 0, -8] }, { t: 0.6, v: [15, 0, -8] }, { t: 1.2, v: [-15, 0, -8] }] },
      arm_right: { rotation: [{ t: 0, v: [15, 0, 8] }, { t: 0.6, v: [-15, 0, 8] }, { t: 1.2, v: [15, 0, 8] }] },
      skirt_ring: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 360, 0] }] }
    });
    b.addAnimation('chop', 1.1, false, {
      torso_mist: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [-18, 0, 0] }, { t: 0.65, v: [24, 0, 0] }, { t: 1.1, v: [0, 0, 0] }] },
      arm_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [-135, 0, -15] }, { t: 0.65, v: [40, 0, -5] }, { t: 1.1, v: [0, 0, 0] }] },
      arm_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [-135, 0, 15] }, { t: 0.65, v: [40, 0, 5] }, { t: 1.1, v: [0, 0, 0] }] }
    });
    b.addAnimation('spike_stab', 1.6, false, {
      torso_mist: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.55, v: [0, 8, 0] }, { t: 0.85, v: [0, -10, 0] }, { t: 1.6, v: [0, 0, 0] }] },
      arm_left: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.55, v: [0, 14, -4] }, { t: 0.85, v: [-6, -14, -10] }, { t: 1.6, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.85, v: [25, 0, 10] }, { t: 1.6, v: [0, 0, 0] }] },
      arm_right: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.55, v: [0, 14, -4] }, { t: 0.85, v: [6, -14, -10] }, { t: 1.6, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.85, v: [25, 0, -10] }, { t: 1.6, v: [0, 0, 0] }] }
    });
    b.addAnimation('spin_windup', 1.0, false, {
      arm_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 0, -88] }] },
      arm_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 0, 88] }] },
      spin_root: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.0, v: [0, 180, 0] }] }
    });
    b.addAnimation('spin', 0.45, true, {
      arm_left: { rotation: [{ t: 0, v: [0, 0, -88] }] },
      arm_right: { rotation: [{ t: 0, v: [0, 0, 88] }] },
      spin_root: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.225, v: [0, 180, 0] }, { t: 0.45, v: [0, 360, 0] }] }
    });
    b.addAnimation('summon_slam', 0.9, true, {
      arm_left: { rotation: [{ t: 0, v: [-120, 0, -25] }, { t: 0.45, v: [35, 0, -5] }, { t: 0.9, v: [-120, 0, -25] }] },
      arm_right: { rotation: [{ t: 0, v: [-120, 0, 25] }, { t: 0.45, v: [35, 0, 5] }, { t: 0.9, v: [-120, 0, 25] }] },
      torso_mist: { position: [{ t: 0, v: [0, 6, 0] }, { t: 0.45, v: [0, -4, 0] }, { t: 0.9, v: [0, 6, 0] }] }
    });
    b.addAnimation('spawn', 2.0, false, {
      torso_mist: { scale: [{ t: 0, v: [0.2, 0.2, 0.2] }, { t: 1.2, v: [1.15, 1.15, 1.15] }, { t: 2.0, v: [1, 1, 1] }] },
      arm_left: { position: [{ t: 0, v: [-14, -18, 0] }, { t: 1.4, v: [0, 0, 0] }] },
      arm_right: { position: [{ t: 0, v: [14, -18, 0] }, { t: 1.4, v: [0, 0, 0] }] }
    });
    b.addAnimation('phase_break', 3.0, false, {
      torso_mist: { position: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [0, 22, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 2.5, v: [1.3, 1.4, 1.3] }] },
      arm_left: { position: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [24, -18, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [0, 0, -90] }] },
      arm_right: { position: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [-24, -18, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [0, 0, 90] }] },
      skirt_ring: { position: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [0, -14, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 2.5, v: [1.8, 0.4, 1.8] }] }
    });

    Modes.options.edit.select();
    frameCamera([84, 54, -110], [0, 36, 0]);
    return { name: 'celestial_champion_p2', stats, exp: exportAll('celestial_champion_p2', stats.dataUrl) };
  }

  function buildPhase3() {
    setupProject('Celestial Champion Phase 3', 'celestial_champion_p3', 1024);
    const b = createBuilder(LUNAR_PALETTE, 1024, 1.3);

    // Height ~82 units (~5.1 blocks), floating celestial deity (matching alterguardian_phase3.png!)
    b.group('root', [0, 0, 0]);
    b.group('float_body', [0, 44, 0], 'root');
    b.group('aura_mantle', [0, 50, 4], 'float_body');
    b.group('head_ascended', [0, 62, -2], 'float_body');
    b.group('crown_halo', [0, 72, -2], 'head_ascended');
    b.group('lower_spire', [0, 26, 0], 'float_body');
    b.group('ring_outer', [0, 46, 0], 'float_body');
    b.group('ring_mid', [0, 46, 0], 'float_body');
    b.group('ring_inner', [0, 46, 0], 'float_body');

    // Towering 3-peaked ethereal ice-cyan mist mantle (exact silhouette of alterguardian_phase3.png!)
    b.box('mantle_center_base', 'aura_mantle', [0, 48, 4], [24, 26, 12], 'lunarMist');
    b.box('mantle_center_spire', 'aura_mantle', [0, 69, 5], [14, 22, 9], 'lunarMistPale');
    b.box('mantle_center_tip', 'aura_mantle', [0, 82, 5], [7, 10, 6], 'lunarMistPale');
    b.box('mantle_wing_l', 'aura_mantle', [17, 52, 6], [14, 24, 9], 'lunarMist', [0, -14, -12]);
    b.box('mantle_wing_l_tip', 'aura_mantle', [22, 66, 6], [8, 12, 6], 'lunarMistPale', [0, -14, -18]);
    b.box('mantle_wing_r', 'aura_mantle', [-17, 52, 6], [14, 24, 9], 'lunarMist', [0, 14, 12]);
    b.box('mantle_wing_r_tip', 'aura_mantle', [-22, 66, 6], [8, 12, 6], 'lunarMistPale', [0, 14, 18]);

    // Radiant chest lunar core
    b.box('chest_core_outer', 'float_body', [0, 46, -4], [14, 16, 12], 'lunarMistPale');
    b.box('chest_core_gem', 'float_body', [0, 46, -10.5], [8, 8, 3], 'lunarCore', [0, 0, 45]);
    b.box('chest_core_pupil', 'float_body', [0, 46, -11.6], [4.5, 4.5, 2], 'lunarEye');

    // Ascended radiant face + swept dark slate helmet crest (matching alterguardian_phase3.png head!)
    b.box('head_face', 'head_ascended', [0, 61, -3], [11, 13, 10], 'moonglassBright');
    b.box('head_brow_l', 'head_ascended', [3.2, 61.5, -8.3], [3.5, 1.8, 1], 'lunarEye');
    b.box('head_brow_r', 'head_ascended', [-3.2, 61.5, -8.3], [3.5, 1.8, 1], 'lunarEye');
    b.box('helmet_top', 'head_ascended', [0, 68, -2], [13, 5, 12], 'moonRock');
    b.box('helmet_sweep_l', 'head_ascended', [6.5, 64, -2], [4, 10, 11], 'moonRockDark', [0, 0, -10]);
    b.box('helmet_sweep_r', 'head_ascended', [-6.5, 64, -2], [4, 10, 11], 'moonRockDark', [0, 0, 10]);
    b.box('helmet_crest_fin', 'head_ascended', [0, 71, 2], [4, 7, 10], 'moonRockLight', [-18, 0, 0]);

    // Floating 5-crystal Enlightened Crown halo above head
    for (let i = 0; i < 5; i++) {
      const ang = (i / 5) * Math.PI * 2 - Math.PI / 2;
      const r = 10.5;
      b.box('crown_shard_' + i, 'crown_halo', [Math.cos(ang) * r, 74, -2 + Math.sin(ang) * r],
        [4, 7.5, 2.5], 'moonglassBright', [0, -ang * 180 / Math.PI + 90, 0]);
    }

    // Lower floating inverted lunar rock cap + 4 jade moonglass horns + tapering crystal pendulum spear
    b.box('pendulum_cap', 'lower_spire', [0, 32, 0], [16, 10, 16], 'moonRock');
    b.box('pendulum_cap_trim', 'lower_spire', [0, 36, 0], [12, 5, 12], 'moonRune');
    for (let i = 0; i < 4; i++) {
      const ang = (i / 4) * Math.PI * 2 + Math.PI / 4;
      const deg = ang * 180 / Math.PI;
      b.box('pendulum_horn_' + i, 'lower_spire', [Math.cos(ang) * 11, 33, Math.sin(ang) * 11],
        [4.5, 10, 4.5], 'moonglassBright', [0, -deg, 42]);
    }
    b.box('pendulum_crystal_top', 'lower_spire', [0, 22, 0], [11, 12, 11], 'moonglass');
    b.box('pendulum_crystal_mid', 'lower_spire', [0, 13, 0], [7.5, 10, 7.5], 'moonglassBright');
    b.box('pendulum_crystal_tip', 'lower_spire', [0, 5, 0], [4, 8, 4], 'moonglassDark');

    // Three counter-rotating celestial rings + orbiting diamond crystals
    b.ring('outer_ring', 'ring_outer', [0, 46, 0], 29, 12, 2.2, 2.2, 'lunarCore', 'y');
    for (let i = 0; i < 4; i++) {
      const ang = (i / 4) * Math.PI * 2;
      b.box('outer_shard_' + i, 'ring_outer', [Math.cos(ang) * 29, 46, Math.sin(ang) * 29], [5, 10, 3], 'moonglassBright', [0, -ang * 180 / Math.PI, 0]);
    }
    b.ring('mid_ring', 'ring_mid', [0, 46, 0], 22, 10, 2.0, 2.0, 'lunarMistPale', 'z');
    b.ring('inner_ring', 'ring_inner', [0, 46, 0], 17, 8, 1.8, 1.8, 'lunarEye', 'x');

    const stats = b.buildAndTexture('celestial_champion_p3');

    // Animations
    b.addAnimation('idle', 3.0, true, {
      float_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 5, 0] }, { t: 3.0, v: [0, 0, 0] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 3.0, v: [0, 360, 0] }] },
      ring_outer: { rotation: [{ t: 0, v: [12, 0, 8] }, { t: 3.0, v: [12, 360, 8] }] },
      ring_mid: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 3.0, v: [0, -360, 360] }] },
      ring_inner: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 3.0, v: [360, 180, 0] }] }
    });
    b.addAnimation('move', 1.5, true, {
      float_body: { position: [{ t: 0, v: [0, 2, 0] }, { t: 0.75, v: [0, 6, 0] }, { t: 1.5, v: [0, 2, 0] }], rotation: [{ t: 0, v: [10, 0, 0] }] },
      ring_outer: { rotation: [{ t: 0, v: [12, 0, 8] }, { t: 1.5, v: [12, 360, 8] }] },
      ring_mid: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, -360, 180] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 360, 0] }] }
    });
    b.addAnimation('stab', 1.2, false, {
      float_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.25, v: [0, 4, 8] }, { t: 0.45, v: [0, -2, -16] }, { t: 0.7, v: [0, 2, 4] }, { t: 0.9, v: [0, -2, -18] }, { t: 1.2, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [28, 0, 0] }, { t: 0.9, v: [32, 0, 0] }, { t: 1.2, v: [0, 0, 0] }] },
      lower_spire: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [-55, 0, 0] }, { t: 0.9, v: [-65, 0, 0] }, { t: 1.2, v: [0, 0, 0] }] }
    });
    b.addAnimation('beam_charge', 1.15, false, {
      float_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 6, 6] }, { t: 1.15, v: [0, 4, -4] }] },
      ring_outer: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.15, v: [90, 360, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 0.8, v: [0.72, 0.72, 0.72] }, { t: 1.15, v: [1.15, 1.15, 1.15] }] },
      ring_mid: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.15, v: [0, 0, -540] }] },
      ring_inner: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.15, v: [0, 0, 540] }] }
    });
    b.addAnimation('beam_fire', 1.2, false, {
      float_body: { position: [{ t: 0, v: [0, 4, -4] }, { t: 0.3, v: [0, 4, 8] }, { t: 1.2, v: [0, 0, 0] }] },
      ring_outer: { rotation: [{ t: 0, v: [90, 0, 0] }, { t: 1.2, v: [12, 360, 8] }] }
    });
    b.addAnimation('sweep_fire', 1.4, false, {
      float_body: { rotation: [{ t: 0, v: [0, -38, 0] }, { t: 0.8, v: [0, 38, 0] }, { t: 1.4, v: [0, 0, 0] }] },
      ring_outer: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.4, v: [0, 720, 0] }], scale: [{ t: 0, v: [1.2, 1.2, 1.2] }, { t: 1.4, v: [1, 1, 1] }] }
    });
    b.addAnimation('skybeam', 1.8, false, {
      float_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 18, 0] }, { t: 1.4, v: [0, 14, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      head_ascended: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [-35, 0, 0] }, { t: 1.4, v: [-35, 0, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      ring_outer: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.8, v: [0, 720, 0] }] },
      crown_halo: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 6, 0] }, { t: 1.8, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.8, v: [0, 720, 0] }] }
    });
    b.addAnimation('summon_ritual', 2.0, true, {
      float_body: { position: [{ t: 0, v: [0, 10, 0] }, { t: 1.0, v: [0, 16, 0] }, { t: 2.0, v: [0, 10, 0] }] },
      ring_outer: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.0, v: [0, 720, 0] }], scale: [{ t: 0, v: [1.3, 1.3, 1.3] }] },
      ring_mid: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.0, v: [360, -360, 0] }] },
      ring_inner: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.0, v: [-360, 360, 360] }] },
      lower_spire: { position: [{ t: 0, v: [0, -6, 0] }, { t: 1.0, v: [0, -2, 0] }, { t: 2.0, v: [0, -6, 0] }] }
    });
    b.addAnimation('spawn', 2.4, false, {
      float_body: { position: [{ t: 0, v: [0, -20, 0] }, { t: 1.8, v: [0, 8, 0] }, { t: 2.4, v: [0, 0, 0] }], scale: [{ t: 0, v: [0.3, 0.3, 0.3] }, { t: 1.8, v: [1.08, 1.08, 1.08] }, { t: 2.4, v: [1, 1, 1] }] },
      ring_outer: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.4, v: [12, 720, 8] }] }
    });
    b.addAnimation('death', 3.5, false, {
      float_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 12, 0] }, { t: 3.5, v: [0, -28, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 2.8, v: [0.6, 0.6, 0.6] }, { t: 3.5, v: [0.2, 0.2, 0.2] }] },
      ring_outer: { scale: [{ t: 0, v: [1, 1, 1] }, { t: 2.0, v: [2.2, 2.2, 2.2] }, { t: 3.5, v: [0.1, 0.1, 0.1] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 3.5, v: [180, 1080, 90] }] },
      ring_mid: { scale: [{ t: 0, v: [1, 1, 1] }, { t: 2.2, v: [2.0, 2.0, 2.0] }, { t: 3.5, v: [0.1, 0.1, 0.1] }] }
    });

    Modes.options.edit.select();
    frameCamera([96, 62, -124], [0, 44, 0]);
    return { name: 'celestial_champion_p3', stats, exp: exportAll('celestial_champion_p3', stats.dataUrl) };
  }

  function buildSpike() {
    setupProject('Celestial Moonglass Spike', 'celestial_spike', 256);
    const b = createBuilder(LUNAR_PALETTE, 256, 1.4);
    b.group('root', [0, 0, 0]);
    b.group('spire', [0, 0, 0], 'root');

    // Tall jagged pale jade-mint moonglass stalagmite (matching alterguardian_spike.png!)
    b.box('base_chunk', 'spire', [0, 6, 0], [16, 12, 16], 'moonglassDark', [0, 12, 0]);
    b.box('mid_shaft', 'spire', [0, 18, 0], [11.5, 16, 11.5], 'moonglass', [0, -8, 3]);
    b.box('upper_shaft', 'spire', [0.5, 30, -0.5], [7, 14, 7], 'moonglassBright', [4, 22, -3]);
    b.box('tip_needle', 'spire', [0.8, 39, -0.8], [3.5, 8, 3.5], 'moonglassBright', [0, 45, 0]);
    b.box('side_spur_l', 'spire', [7, 10, 3], [6, 14, 6], 'moonglass', [8, 15, -18]);
    b.box('side_spur_r', 'spire', [-6.5, 8, -4], [5.5, 11, 5.5], 'moonglassDark', [-10, -20, 16]);

    const stats = b.buildAndTexture('celestial_spike');
    b.addAnimation('emerge', 0.35, false, {
      spire: { position: [{ t: 0, v: [0, -34, 0] }, { t: 0.25, v: [0, 2, 0] }, { t: 0.35, v: [0, 0, 0] }] }
    });
    b.addAnimation('idle', 1.0, true, { spire: { position: [{ t: 0, v: [0, 0, 0] }] } });
    b.addAnimation('break', 0.3, false, {
      spire: { scale: [{ t: 0, v: [1, 1, 1] }, { t: 0.3, v: [1.2, 0.1, 1.2] }], position: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [0, -10, 0] }] }
    });

    Modes.options.edit.select();
    frameCamera([46, 30, -56], [0, 20, 0]);
    return { name: 'celestial_spike', stats, exp: exportAll('celestial_spike', stats.dataUrl) };
  }

  function buildTrap() {
    setupProject('Celestial Enlightening Trap', 'celestial_trap', 256);
    const b = createBuilder(LUNAR_PALETTE, 256, 1.5);
    b.group('root', [0, 0, 0]);
    b.group('crystal', [0, 14, 0], 'root');
    b.group('pulse_halo', [0, 12, 0], 'root');

    // Faceted diamond-bipyramid jade-mint lunar meteor crystal (matching alterguardian_meteor.png!)
    b.box('gem_core', 'crystal', [0, 14, 0], [11, 11, 11], 'moonglass', [0, 45, 0]);
    b.box('gem_top_a', 'crystal', [0, 21, 0], [8, 8, 8], 'moonglassBright', [0, 45, 0]);
    b.box('gem_top_b', 'crystal', [0, 26.5, 0], [4.5, 5, 4.5], 'moonglassBright', [0, 45, 0]);
    b.box('gem_bot_a', 'crystal', [0, 7, 0], [8, 8, 8], 'moonglassDark', [0, 45, 0]);
    b.box('gem_bot_b', 'crystal', [0, 2, 0], [4.5, 4, 4.5], 'moonglassDark', [0, 45, 0]);
    b.box('gem_center_glow', 'crystal', [0, 14, 0], [12.5, 3, 12.5], 'lunarCore', [0, 45, 0]);
    b.ring('trap_ring', 'pulse_halo', [0, 12, 0], 11, 8, 1.5, 1.5, 'lunarEye', 'y');

    const stats = b.buildAndTexture('celestial_trap');
    b.addAnimation('idle', 2.4, true, {
      crystal: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 2.5, 0] }, { t: 2.4, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.4, v: [0, 360, 0] }] },
      pulse_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.4, v: [0, -360, 0] }], scale: [{ t: 0, v: [0.85, 0.85, 0.85] }, { t: 1.2, v: [1.0, 1.0, 1.0] }, { t: 2.4, v: [0.85, 0.85, 0.85] }] }
    });
    b.addAnimation('pulse', 1.2, true, {
      crystal: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 720, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 0.6, v: [1.18, 1.18, 1.18] }, { t: 1.2, v: [1, 1, 1] }] },
      pulse_halo: { scale: [{ t: 0, v: [0.9, 1, 0.9] }, { t: 0.6, v: [2.2, 1, 2.2] }, { t: 1.2, v: [0.9, 1, 0.9] }] }
    });

    Modes.options.edit.select();
    frameCamera([42, 26, -48], [0, 14, 0]);
    return { name: 'celestial_trap', stats, exp: exportAll('celestial_trap', stats.dataUrl) };
  }

  function buildGestalt(isGuard) {
    const baseName = isGuard ? 'celestial_gestalt_guard' : 'celestial_gestalt';
    setupProject(isGuard ? 'Celestial Greater Gestalt Guard' : 'Celestial Gestalt', baseName, 256);
    const b = createBuilder(LUNAR_PALETTE, 256, 1.5);

    b.group('root', [0, 0, 0]);
    b.group('body', [0, 12, 0], 'root');
    b.group('tail', [0, 12, 8], 'body');

    // Luminous ethereal ghostly head & torso (matching brightmare_gestalt.png)
    const sz = isGuard ? 1.22 : 1.0;
    b.box('head_blob', 'body', [0, 13, -3], [11 * sz, 11 * sz, 11 * sz], 'lunarMistPale');
    b.box('head_halo', 'body', [0, 14, -2], [13 * sz, 9 * sz, 9 * sz], 'lunarMist');
    b.box('eye_l', 'body', [2.6 * sz, 13.5, -8.8 * sz], [2.2 * sz, 3.0 * sz, 1], isGuard ? 'lunarCore' : 'lunarDark');
    b.box('eye_r', 'body', [-2.6 * sz, 13.5, -8.8 * sz], [2.2 * sz, 3.0 * sz, 1], isGuard ? 'lunarCore' : 'lunarDark');
    b.box('tail_a', 'tail', [0, 12, 6], [8 * sz, 7 * sz, 10 * sz], 'lunarMist');
    b.box('tail_b', 'tail', [0, 11.5, 14], [5 * sz, 5 * sz, 8 * sz], 'lunarMistPale');
    b.box('tail_c', 'tail', [0, 11, 20], [3 * sz, 3 * sz, 6 * sz], 'lunarMist');

    if (isGuard) {
      // Iconic sharp jade-mint moonglass armor spikes (matching brightmare_gestalt_evolved.png!)
      b.box('horn_top', 'body', [0, 22, -2], [4, 9, 6], 'moonglassBright', [-22, 0, 0]);
      b.box('horn_l', 'body', [9.5, 17, -2], [8, 4.5, 5], 'moonglass', [0, -18, -28]);
      b.box('horn_r', 'body', [-9.5, 17, -2], [8, 4.5, 5], 'moonglass', [0, 18, 28]);
      b.box('jaw_spike_l', 'body', [5.5, 8, -7], [3.5, 5, 6], 'moonglassDark', [22, -12, 0]);
      b.box('jaw_spike_r', 'body', [-5.5, 8, -7], [3.5, 5, 6], 'moonglassDark', [22, 12, 0]);
      b.box('dorsal_fin', 'tail', [0, 18, 8], [3, 6, 9], 'moonglass', [-18, 0, 0]);
    }

    const stats = b.buildAndTexture(baseName);
    b.addAnimation('fly', 0.8, true, {
      body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.4, v: [0, 2, 0] }, { t: 0.8, v: [0, 0, 0] }] },
      tail: { rotation: [{ t: 0, v: [0, -14, 0] }, { t: 0.4, v: [0, 14, 0] }, { t: 0.8, v: [0, -14, 0] }] }
    });

    Modes.options.edit.select();
    frameCamera([38, 22, -44], [0, 12, 2]);
    return { name: baseName, stats, exp: exportAll(baseName, stats.dataUrl) };
  }

  function buildEnlightenedCrown() {
    setupProject('Enlightened Crown', 'enlightened_crown', 256);
    const b = createBuilder(LUNAR_PALETTE, 256, 2.0);
    b.group('root', [0, 0, 0]);
    b.group('crown_ring', [0, 9, 0], 'root');

    // 5 floating diamond-faceted jade-mint moonglass crystals (exact match to hat_alterguardian.png!)
    for (let i = 0; i < 5; i++) {
      const ang = (i / 5) * Math.PI * 2 - Math.PI / 2;
      const r = 6.2;
      const x = Math.cos(ang) * r;
      const z = Math.sin(ang) * r;
      const rotY = -ang * 180 / Math.PI + 90;
      const yOff = (i % 2 === 0) ? 0.6 : -0.4;
      b.box('shard_mid_' + i, 'crown_ring', [x, 9 + yOff, z], [3.2, 3.2, 1.8], 'moonglass', [0, rotY, 45]);
      b.box('shard_top_' + i, 'crown_ring', [x, 11.4 + yOff, z], [2.0, 2.6, 1.4], 'moonglassBright', [0, rotY, 0]);
      b.box('shard_bot_' + i, 'crown_ring', [x, 6.6 + yOff, z], [2.0, 2.6, 1.4], 'moonglassDark', [0, rotY, 0]);
      b.box('shard_glint_' + i, 'crown_ring', [x, 9 + yOff, z], [1.4, 1.4, 2.1], 'lunarEye', [0, rotY, 45]);
    }

    const stats = b.buildAndTexture('enlightened_crown');
    b.addAnimation('orbit', 4.0, true, {
      crown_ring: {
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 4.0, v: [0, 360, 0] }],
        position: [{ t: 0, v: [0, 0, 0] }, { t: 2.0, v: [0, 1.2, 0] }, { t: 4.0, v: [0, 0, 0] }]
      }
    });

    Modes.options.edit.select();
    frameCamera([22, 16, -26], [0, 9, 0]);
    return { name: 'enlightened_crown', stats, exp: exportAll('enlightened_crown', stats.dataUrl) };
  }

  globalThis.CelestialBuildResults = {
    p1: buildPhase1(),
    p2: buildPhase2(),
    p3: buildPhase3(),
    spike: buildSpike(),
    trap: buildTrap(),
    gestalt: buildGestalt(false),
    gestalt_guard: buildGestalt(true),
    crown: buildEnlightenedCrown()
  };
})();
