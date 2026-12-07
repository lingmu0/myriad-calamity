(() => {
  const { openOrCreateTab, createBuilder, exportAll, frameCamera, LUNAR_PALETTE } = globalThis.CelestialBB;

  // ==================== PHASE 1: TRIPEDAL CRACKED LUNAR SPHERE (POLISHED) ====================
  function buildPhase1() {
    openOrCreateTab('Celestial Champion P1 (Tripedal)', 'celestial_champion_p1', 1024);
    const b = createBuilder(LUNAR_PALETTE, 1024, 1.45);

    // Coordinates: 16 BB units = 1 block. Front faces -Z.
    b.group('root', [0, 0, 0]);
    b.group('roll_body', [0, 35, 0], 'root');
    b.group('sphere_core', [0, 35, 0], 'roll_body');

    // Grand rounded cracked lunar boulder sitting proudly ABOVE the 3 splayed shield-legs (centered Y=36, r=17)
    b.voxelSphere('boulder', 'sphere_core', [0, 36, 0], 17.2, 16.8, 17.2, 'moonRockCracked', { tiers: 9, altMat: 'moonRock' });
    // Flush sculpted fracture armor cap-plates following the spherical curvature (clean, no ugly poking corners!)
    b.box('cap_top_l',   'sphere_core', [5.5, 49.5, -3.5], [12, 4.8, 12], 'moonRock',      [12, -16, -18]);
    b.box('cap_top_r',   'sphere_core', [-6.0, 49.0, 3.0], [12, 4.8, 12], 'moonRockLight', [-12, 16, 18]);
    b.box('cap_front_u', 'sphere_core', [0.0, 43.0, -14.2],[14, 10, 4.5], 'moonRockCracked',[24, 0, 0]);
    b.box('cap_side_l',  'sphere_core', [14.8, 39.0, 0.0], [4.5, 12, 14], 'moonRock',      [0, 0, -16]);
    b.box('cap_side_r',  'sphere_core', [-14.8, 39.0, 0.0],[4.5, 12, 14], 'moonRock',      [0, 0, 16]);
    b.box('cap_back_u',  'sphere_core', [0.0, 42.5, 14.2], [14, 10, 4.5], 'moonRockDark',  [-24, 0, 0]);
    // Deep recessed dark lunar canyon seams running across the boulder top & front (exact Image 1 cracks!)
    b.box('crack_top',   'sphere_core', [0, 52.2, 0],      [2.6, 2.2, 19], 'lunarDark', [0, 16, 0]);
    b.box('crack_front', 'sphere_core', [2.5, 42.0, -16.2],[2.4, 14, 2.2], 'lunarDark', [18, 0, -24]);

    // THREE (3) Symmetrical Wide-Splayed Pointed Shield-Legs at 0 deg (front), +120 deg, -120 deg!
    const legAngles = [0, 120, -120];
    for (let i = 0; i < 3; i++) {
      const anchor = 'leg_anchor_' + i;
      const leg = 'leg_' + i;
      b.group(anchor, [0, 35, 0], 'roll_body', [0, legAngles[i], 0]);
      // Wide hip mount (z = -18) angled gently outward-down so all 3 dramatic kite-shields frame the sphere cleanly!
      b.group(leg, [0, 33, -17.5], anchor, [-16, 0, 0]);

      // Heavy recessed hip joint strut attaching shield-leg to sphere
      b.box(`leg${i}_socket`, leg, [0, 32.0, -16.8], [10.5, 11.5, 6.5], 'moonRockDark');

      // Upper notched stepped crown cap & broad kite shoulders (exact Image 1!)
      b.box(`leg${i}_crown_mid`, leg, [0, 39.8, -21.2], [8.0, 4.6, 5.4], 'moonRockLight');
      b.box(`leg${i}_crown_l`,   leg, [6.4, 37.2, -21.0], [6.6, 5.2, 5.2], 'moonRock', [0, -8, -14]);
      b.box(`leg${i}_crown_r`,   leg, [-6.4, 37.2, -21.0], [6.6, 5.2, 5.2], 'moonRock', [0, 8, 14]);

      // Cleanly tapering 6-tier kite-shield blade plunging to razor point at Y=0
      const tiers = [
        [33.0, 21.6, 6.8, 5.8, 'shieldRune', 'shieldFlute'],
        [26.8, 18.6, 6.8, 5.4, 'shieldRune', 'shieldFlute'],
        [20.6, 14.8, 6.8, 4.8, 'shieldRune', 'shieldFlute'],
        [14.4, 10.8, 6.6, 4.2, 'shieldRune', 'shieldFlute'],
        [8.4,  6.8,  6.4, 3.6, 'shieldRune', 'shieldFlute'],
        [3.0,  3.4,  5.6, 2.8, 'moonRockDark','shieldFlute']
      ];
      for (let t = 0; t < tiers.length; t++) {
        const [ty, tw, th, td, frontMat, backMat] = tiers[t];
        const tz = -21.5 + t * 0.55;
        b.box(`leg${i}_blade_${t}`, leg, [0, ty, tz], [tw, th, td], frontMat, [0, 0, 0], null, {
          faceMats: { south: backMat, east: 'moonRockDark', west: 'moonRockDark' }
        });
      }
      // Crisp flush side bezel rails hugging the exact taper (zero floating/poking sticks!)
      for (const sgn of [-1, 1]) {
        const st = sgn > 0 ? 'l' : 'r';
        b.box(`leg${i}_rail_u_${st}`, leg, [sgn * 10.2, 32.0, -21.8], [2.6, 9.5, 4.4], 'moonRockLight', [0, -sgn * 10, -sgn * 10]);
        b.box(`leg${i}_rail_d_${st}`, leg, [sgn * 6.0, 17.5, -20.2],  [2.4, 18.5, 3.6], 'moonRock', [0, -sgn * 8, sgn * 18]);
      }
      // Iconic carved central diamond emblem + radiating carved upper ribs!
      b.box(`leg${i}_dia_outer`, leg, [0, 30.8, -24.5], [8.2, 8.2, 2.2], 'moonRockDark', [0, 0, 45]);
      b.box(`leg${i}_dia_mid`,   leg, [0, 30.8, -25.2], [5.8, 5.8, 1.8], 'moonRockLight', [0, 0, 45]);
      b.box(`leg${i}_dia_in`,    leg, [0, 30.8, -25.7], [3.4, 3.4, 1.6], 'lunarDark', [0, 0, 45]);
      b.box(`leg${i}_dia_gem`,   leg, [0, 30.8, -26.1], [1.6, 1.6, 1.2], 'shieldRune', [0, 0, 45]);
      // Radiating carved bezel lines fanning from the diamond
      b.box(`leg${i}_rib_cl`, leg, [6.2, 32.8, -24.2], [6.0, 1.8, 1.6], 'moonRockLight', [0, 0, 18]);
      b.box(`leg${i}_rib_cr`, leg, [-6.2, 32.8, -24.2], [6.0, 1.8, 1.6], 'moonRockLight', [0, 0, -18]);
      b.box(`leg${i}_rib_dl`, leg, [4.8, 26.8, -24.0], [5.0, 1.6, 1.4], 'moonRockDark', [0, 0, -28]);
      b.box(`leg${i}_rib_dr`, leg, [-4.8, 26.8, -24.0], [5.0, 1.6, 1.4], 'moonRockDark', [0, 0, 28]);
      b.box(`leg${i}_mid_seam`, leg, [0, 17.2, -22.2], [1.8, 17.5, 1.4], 'moonRockDark');
    }

    const stats = b.buildAndTexture('celestial_champion_p1');

    // Animations
    b.addAnimation('idle', 2.4, true, {
      roll_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 2.2, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 1.2, v: [-12, 0, 0] }, { t: 2.4, v: [-16, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 1.2, v: [-12, 0, 0] }, { t: 2.4, v: [-16, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 1.2, v: [-12, 0, 0] }, { t: 2.4, v: [-16, 0, 0] }] }
    });
    b.addAnimation('walk', 0.9, true, {
      roll_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [0, 3.5, 0] }, { t: 0.6, v: [0, 0.5, 0] }, { t: 0.9, v: [0, 0, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 0.25, v: [-32, 0, 0] }, { t: 0.45, v: [-10, 0, 0] }, { t: 0.9, v: [-16, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 0.45, v: [-32, 0, 0] }, { t: 0.7, v: [-10, 0, 0] }, { t: 0.9, v: [-16, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-26, 0, 0] }, { t: 0.3, v: [-10, 0, 0] }, { t: 0.75, v: [-30, 0, 0] }, { t: 0.9, v: [-26, 0, 0] }] }
    });
    b.addAnimation('roll_windup', 0.9, false, {
      roll_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [0, 8, 0] }, { t: 0.9, v: [0, -12, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 0.75, v: [40, 0, 0] }], position: [{ t: 0, v: [0, 5, 6] }] },
      leg_1: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 0.75, v: [40, 0, 0] }], position: [{ t: 0, v: [0, 5, 6] }] },
      leg_2: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 0.75, v: [40, 0, 0] }], position: [{ t: 0, v: [0, 5, 6] }] }
    });
    b.addAnimation('roll', 0.48, true, {
      roll_body: {
        position: [{ t: 0, v: [0, -12, 0] }, { t: 0.24, v: [0, -9, 0] }, { t: 0.48, v: [0, -12, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.24, v: [180, 0, 0] }, { t: 0.48, v: [360, 0, 0] }]
      },
      leg_0: { rotation: [{ t: 0, v: [40, 0, 0] }], position: [{ t: 0, v: [0, 5, 6] }] },
      leg_1: { rotation: [{ t: 0, v: [40, 0, 0] }], position: [{ t: 0, v: [0, 5, 6] }] },
      leg_2: { rotation: [{ t: 0, v: [40, 0, 0] }], position: [{ t: 0, v: [0, 5, 6] }] }
    });
    b.addAnimation('roll_slam', 0.9, false, {
      roll_body: { position: [{ t: 0, v: [0, 14, 0] }, { t: 0.3, v: [0, -6, 0] }, { t: 0.9, v: [0, 0, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-34, 0, 0] }, { t: 0.3, v: [-10, 0, 0] }, { t: 0.9, v: [-16, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-34, 0, 0] }, { t: 0.3, v: [-10, 0, 0] }, { t: 0.9, v: [-16, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-34, 0, 0] }, { t: 0.3, v: [-10, 0, 0] }, { t: 0.9, v: [-16, 0, 0] }] }
    });
    b.addAnimation('tantrum', 0.65, true, {
      roll_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.28, v: [0, 14, 0] }, { t: 0.45, v: [0, -5, 0] }, { t: 0.65, v: [0, 0, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 0.28, v: [-36, 0, 0] }, { t: 0.45, v: [-8, 0, 0] }, { t: 0.65, v: [-16, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 0.28, v: [-36, 0, 0] }, { t: 0.45, v: [-8, 0, 0] }, { t: 0.65, v: [-16, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 0.28, v: [-36, 0, 0] }, { t: 0.45, v: [-8, 0, 0] }, { t: 0.65, v: [-16, 0, 0] }] }
    });
    b.addAnimation('shield', 1.6, true, {
      roll_body: { position: [{ t: 0, v: [0, -9, 0] }, { t: 0.8, v: [0, -7.5, 0] }, { t: 1.6, v: [0, -9, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [22, 0, 0] }], position: [{ t: 0, v: [0, 3, 5] }] },
      leg_1: { rotation: [{ t: 0, v: [22, 0, 0] }], position: [{ t: 0, v: [0, 3, 5] }] },
      leg_2: { rotation: [{ t: 0, v: [22, 0, 0] }], position: [{ t: 0, v: [0, 3, 5] }] }
    });
    b.addAnimation('spawn', 1.8, false, {
      roll_body: {
        position: [{ t: 0, v: [0, 62, 0] }, { t: 0.55, v: [0, -8, 0] }, { t: 0.95, v: [0, 4, 0] }, { t: 1.8, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [360, 0, 0] }, { t: 0.55, v: [0, 0, 0] }]
      },
      leg_0: { rotation: [{ t: 0, v: [40, 0, 0] }, { t: 0.65, v: [40, 0, 0] }, { t: 1.15, v: [-26, 0, 0] }, { t: 1.8, v: [-16, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [40, 0, 0] }, { t: 0.65, v: [40, 0, 0] }, { t: 1.15, v: [-26, 0, 0] }, { t: 1.8, v: [-16, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [40, 0, 0] }, { t: 0.65, v: [40, 0, 0] }, { t: 1.15, v: [-26, 0, 0] }, { t: 1.8, v: [-16, 0, 0] }] }
    });
    b.addAnimation('phase_break', 3.0, false, {
      roll_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 10, 0] }, { t: 3.0, v: [0, 16, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 2.5, v: [-75, 0, 0] }], position: [{ t: 0, v: [0, 0, 0] }, { t: 2.8, v: [0, -14, -22] }] },
      leg_1: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 2.5, v: [-75, 0, 0] }], position: [{ t: 0, v: [0, 0, 0] }, { t: 2.8, v: [0, -14, -22] }] },
      leg_2: { rotation: [{ t: 0, v: [-16, 0, 0] }, { t: 2.5, v: [-75, 0, 0] }], position: [{ t: 0, v: [0, 0, 0] }, { t: 2.8, v: [0, -14, -22] }] }
    });

    Modes.options.edit.select();
    frameCamera([64, 46, -84], [0, 26, 0]);
    return { name: 'celestial_champion_p1', stats, exp: exportAll('celestial_champion_p1', stats.dataUrl) };
  }

  // ==================== PHASE 2: CRACKED-SHELL ORBITING LUNAR CORE (POLISHED) ====================
  function buildPhase2() {
    openOrCreateTab('Celestial Champion P2 (Cracked Core)', 'celestial_champion_p2', 1024);
    const b = createBuilder(LUNAR_PALETTE, 1024, 1.45);

    b.group('root', [0, 0, 0]);
    b.group('spin_root', [0, 35, 0], 'root');
    b.group('core_orb', [0, 34, 0], 'spin_root');
    b.group('shell_cage', [0, 34, 0], 'spin_root');
    b.group('head_collar', [0, 52, 0], 'spin_root');
    b.group('blade_center', [0, 22, -2], 'spin_root');
    b.group('blade_left', [21, 33, 0], 'spin_root');
    b.group('blade_right', [-21, 33, 0], 'spin_root');

    // 1. Pure Smooth Luminous White-Cyan Energy Orb (zero zebra striping!) + soft translucent glow mist halo
    b.voxelSphere('core_bright', 'core_orb', [0, 34, 0], 11.4, 11.8, 11.4, 'lunarCoreWhite', { tiers: 7, shade: false });
    b.voxelSphere('core_aura',   'core_orb', [0, 34, 0], 13.4, 13.8, 13.4, 'shaderCloud',    { tiers: 6, shade: false });

    // 2. Shattered Curved Moon-Rock Shell Cage — Wide jagged open heart revealing the blazing core!
    for (const sgn of [-1, 1]) {
      const s = sgn > 0 ? 'l' : 'r';
      b.box(`shell_up_a_${s}`, 'shell_cage', [sgn * 9.5, 45.8, -6.2], [10.8, 5.8, 12.2], 'moonRockCracked', [18, -sgn * 18, -sgn * 28]);
      b.box(`shell_up_b_${s}`, 'shell_cage', [sgn * 13.4, 42.0, 2.5], [8.5, 9.0, 14.0], 'moonRock', [-10, sgn * 14, -sgn * 34]);
      b.box(`shell_mid_f_${s}`, 'shell_cage', [sgn * 14.5, 34.0, -7.6], [6.6, 16.5, 11.5], 'moonRock', [0, -sgn * 28, -sgn * 8]);
      b.box(`shell_mid_b_${s}`, 'shell_cage', [sgn * 14.8, 34.0, 5.5], [6.5, 17.0, 13.0], 'moonRockDark', [0, sgn * 22, -sgn * 6]);
      b.box(`shell_rib_${s}`,   'shell_cage', [sgn * 16.6, 35.0, -4.0], [3.2, 14.0, 6.2], 'moonRockLight', [0, -sgn * 15, -sgn * 10]);
      b.box(`shell_low_f_${s}`, 'shell_cage', [sgn * 9.8, 22.8, -10.4], [11.5, 6.4, 8.2], 'moonRockCracked', [-22, -sgn * 22, sgn * 32]);
      b.box(`shell_low_b_${s}`, 'shell_cage', [sgn * 9.5, 22.5, 9.5], [11.0, 6.4, 9.0], 'moonRockDark', [22, sgn * 22, sgn * 32]);
      // Sculpted V-swept pale jade-mint moonglass shoulder wings atop broken shell (exact Image 2!)
      b.curvedSpire(`sh_wing_${s}`, 'shell_cage',
        [[sgn * 9.2, 47.2, -1.8], [sgn * 13.8, 49.5, -1.8], [sgn * 18.8, 53.6, -1.8]],
        [[5.4, 5.4], [4.4, 4.4], [1.2, 1.2]],
        ['moonglass', 'moonglassBright'], 1.8);
    }
    b.box('shell_chin_peak', 'shell_cage', [0, 22.5, -13.5], [10.0, 9.0, 6.5], 'moonRock', [-16, 0, 0]);
    b.box('shell_chin_tip',  'shell_cage', [0, 27.5, -13.8], [4.5, 5.5, 4.5], 'moonRockLight', [-10, 0, 0]);
    b.box('shell_back_top',  'shell_cage', [0, 44.0, 12.5], [15.0, 8.0, 6.5], 'moonRockDark', [-24, 0, 0]);
    b.box('shell_back_bot',  'shell_cage', [0, 22.0, 12.8], [13.0, 8.0, 6.5], 'moonRockDark', [22, 0, 0]);

    // 3. Sculpted Solid Keyhole Finial with CRISP OPEN DIAMOND WINDOW + 4 Seated Tapered Moonglass Thorns!
    b.box('collar_pedestal', 'head_collar', [0, 51.6, -1.0], [15.0, 5.0, 11.2], 'moonRock');
    b.box('collar_waist',    'head_collar', [0, 55.2, -1.0], [11.0, 4.2, 8.4], 'moonRockDark');
    // Continuous octagonal-diamond arch ring framing an unmistakably clean hollow diamond window at [0, 62.2, -1]!
    b.box('key_side_l', 'head_collar', [5.6,  62.2, -1.0], [4.2, 6.8, 6.6], 'moonRock');
    b.box('key_side_r', 'head_collar', [-5.6, 62.2, -1.0], [4.2, 6.8, 6.6], 'moonRock');
    b.box('key_bl',     'head_collar', [3.6,  57.8, -1.0], [4.4, 5.8, 6.6], 'moonRockDark', [0, 0, 40]);
    b.box('key_br',     'head_collar', [-3.6, 57.8, -1.0], [4.4, 5.8, 6.6], 'moonRockDark', [0, 0, -40]);
    b.box('key_tl',     'head_collar', [3.6,  66.6, -1.0], [4.4, 5.8, 6.6], 'moonRockLight', [0, 0, -40]);
    b.box('key_tr',     'head_collar', [-3.6, 66.6, -1.0], [4.4, 5.8, 6.6], 'moonRockLight', [0, 0, 40]);
    b.box('key_cap',    'head_collar', [0.0,  68.8, -1.0], [5.4, 3.0, 6.4], 'moonRock');
    // 4 chunky tapered jade-mint crystal thorns seated DIRECTLY inside the stone keyhole ring!
    b.curvedSpire('key_sp_tl', 'head_collar', [[3.0, 67.2, -1], [4.4, 71.2, -1], [5.6, 75.2, -1]], [[4.4, 4.4], [2.8, 2.8], [0.9, 0.9]], ['moonglass', 'moonglassBright'], 1.6);
    b.curvedSpire('key_sp_tr', 'head_collar', [[-3.0, 67.2, -1], [-4.4, 71.2, -1], [-5.6, 75.2, -1]], [[4.4, 4.4], [2.8, 2.8], [0.9, 0.9]], ['moonglass', 'moonglassBright'], 1.6);
    b.curvedSpire('key_sp_sl', 'head_collar', [[6.6, 62.4, -1], [10.4, 62.8, -1], [14.2, 63.2, -1]], [[4.4, 4.4], [2.8, 2.8], [0.9, 0.9]], ['moonglass', 'moonglassBright'], 1.6);
    b.curvedSpire('key_sp_sr', 'head_collar', [[-6.6, 62.4, -1], [-10.4, 62.8, -1], [-14.2, 63.2, -1]], [[4.4, 4.4], [2.8, 2.8], [0.9, 0.9]], ['moonglass', 'moonglassBright'], 1.6);

    // 4. Bold Sculpted Center Lower Moonglass Stalactite Fang (4 smoothly tapered overlapping tiers!)
    b.box('c_cap_a', 'blade_center', [0, 19.8, -2.0], [12.4, 5.8, 11.2], 'moonRockDark');
    b.curvedSpire('c_fang', 'blade_center',
      [[0, 18.8, -2.0], [0, 13.5, -2.0], [0, 8.2, -2.0], [0, 2.2, -2.0]],
      [[11.2, 10.4], [8.8, 8.2], [5.8, 5.4], [1.6, 1.6]],
      ['moonglass', 'moonglass', 'moonglassBright'], 2.4);

    // 5. Flanking Left & Right Moon-Rock Pauldrons + Bold Seamless Jagged Moonglass Crystal Blades!
    for (const [sgn, bone] of [[1, 'blade_left'], [-1, 'blade_right']]) {
      const s = sgn > 0 ? 'l' : 'r';
      b.box(`arm_cap_main_${s}`, bone, [sgn * 22.0, 31.5, -0.5], [9.2, 11.0, 10.5], 'moonRock', [0, 0, -sgn * 10]);
      b.box(`arm_cap_horn_${s}`, bone, [sgn * 24.4, 38.4, -0.5], [5.2, 7.5, 6.5], 'moonRockLight', [0, 0, -sgn * 20]);
      b.box(`arm_cap_rim_${s}`,  bone, [sgn * 22.0, 26.2, -0.8], [10.2, 4.2, 11.2], 'moonRockDark');
      b.curvedSpire(`arm_blade_${s}`, bone,
        [[sgn * 22.2, 26.0, -0.5], [sgn * 22.0, 19.5, -0.6], [sgn * 20.8, 13.0, -0.8], [sgn * 18.8, 6.8, -1.0]],
        [[9.8, 9.4], [7.8, 7.4], [5.2, 4.8], [1.5, 1.5]],
        ['moonglass', 'moonglass', 'moonglassBright'], 2.4);
    }

    const stats = b.buildAndTexture('celestial_champion_p2');

    // Animations
    b.addAnimation('idle', 2.4, true, {
      spin_root: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 3.2, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      core_orb: { scale: [{ t: 0, v: [1, 1, 1] }, { t: 1.2, v: [1.06, 1.06, 1.06] }, { t: 2.4, v: [1, 1, 1] }] },
      blade_left: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [1.5, 3.5, 0] }, { t: 2.4, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, -4] }, { t: 1.2, v: [0, 0, -10] }, { t: 2.4, v: [0, 0, -4] }] },
      blade_right: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [-1.5, 3.5, 0] }, { t: 2.4, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, 4] }, { t: 1.2, v: [0, 0, 10] }, { t: 2.4, v: [0, 0, 4] }] }
    });
    b.addAnimation('walk', 1.2, true, {
      spin_root: { position: [{ t: 0, v: [0, 1, 0] }, { t: 0.6, v: [0, 4.5, 0] }, { t: 1.2, v: [0, 1, 0] }], rotation: [{ t: 0, v: [10, 0, 0] }] },
      blade_left: { rotation: [{ t: 0, v: [14, 0, -8] }, { t: 0.6, v: [22, 0, -12] }, { t: 1.2, v: [14, 0, -8] }] },
      blade_right: { rotation: [{ t: 0, v: [14, 0, 8] }, { t: 0.6, v: [22, 0, 12] }, { t: 1.2, v: [14, 0, 8] }] }
    });
    b.addAnimation('chop', 1.1, false, {
      spin_root: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [-18, 0, 0] }, { t: 0.68, v: [26, 0, 0] }, { t: 1.1, v: [0, 0, 0] }] },
      blade_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [-125, 0, -18] }, { t: 0.68, v: [42, 0, -5] }, { t: 1.1, v: [0, 0, 0] }] },
      blade_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [-125, 0, 18] }, { t: 0.68, v: [42, 0, 5] }, { t: 1.1, v: [0, 0, 0] }] }
    });
    b.addAnimation('spike_stab', 1.6, false, {
      spin_root: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.55, v: [0, 10, 0] }, { t: 0.85, v: [0, -10, 0] }, { t: 1.6, v: [0, 0, 0] }] },
      blade_left: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.55, v: [2, 10, -4] }, { t: 0.85, v: [-4, -10, -8] }, { t: 1.6, v: [0, 0, 0] }] },
      blade_right: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.55, v: [-2, 10, -4] }, { t: 0.85, v: [4, -10, -8] }, { t: 1.6, v: [0, 0, 0] }] }
    });
    b.addAnimation('spin_windup', 1.0, false, {
      blade_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 0, -78] }] },
      blade_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0, v: [0, 0, 78] }] },
      spin_root: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.0, v: [0, 180, 0] }] }
    });
    b.addAnimation('spin', 0.44, true, {
      blade_left: { rotation: [{ t: 0, v: [0, 0, -78] }] },
      blade_right: { rotation: [{ t: 0, v: [0, 0, 78] }] },
      spin_root: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.22, v: [0, 180, 0] }, { t: 0.44, v: [0, 360, 0] }] }
    });
    b.addAnimation('summon_slam', 0.9, true, {
      spin_root: { position: [{ t: 0, v: [0, 7, 0] }, { t: 0.45, v: [0, -5, 0] }, { t: 0.9, v: [0, 7, 0] }] },
      blade_left: { rotation: [{ t: 0, v: [-95, 0, -25] }, { t: 0.45, v: [28, 0, -6] }, { t: 0.9, v: [-95, 0, -25] }] },
      blade_right: { rotation: [{ t: 0, v: [-95, 0, 25] }, { t: 0.45, v: [28, 0, 6] }, { t: 0.9, v: [-95, 0, 25] }] }
    });
    b.addAnimation('spawn', 2.0, false, {
      spin_root: { scale: [{ t: 0, v: [0.25, 0.25, 0.25] }, { t: 1.2, v: [1.12, 1.12, 1.12] }, { t: 2.0, v: [1, 1, 1] }] }
    });
    b.addAnimation('phase_break', 3.0, false, {
      core_orb: { position: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [0, 20, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 2.5, v: [1.4, 1.4, 1.4] }] },
      shell_cage: { scale: [{ t: 0, v: [1, 1, 1] }, { t: 2.5, v: [1.85, 0.65, 1.85] }] },
      blade_left: { position: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [24, -14, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [0, 0, -85] }] },
      blade_right: { position: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [-24, -14, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [0, 0, 85] }] }
    });

    Modes.options.edit.select();
    frameCamera([72, 48, -96], [0, 38, 0]);
    return { name: 'celestial_champion_p2', stats, exp: exportAll('celestial_champion_p2', stats.dataUrl) };
  }

  // ==================== PHASE 3: MOONGLASS CRESCENT CHALICE + SHADER HEAD + 5-CRYSTAL CROWN (POLISHED) ====================
  function buildPhase3() {
    openOrCreateTab('Celestial Champion P3 (Ascended)', 'celestial_champion_p3', 1024);
    const b = createBuilder(LUNAR_PALETTE, 1024, 1.45);

    b.group('root', [0, 0, 0]);
    b.group('float_body', [0, 34, 0], 'root');
    b.group('lower_spire', [0, 22, 0], 'float_body');
    b.group('horn_left', [10, 30, 0], 'float_body');
    b.group('horn_right', [-10, 30, 0], 'float_body');
    // Anchor for IN-GAME SHADER volumetric glowing cloud-flame head!
    b.group('head_anchor', [0, 48, 0], 'float_body');
    // Translucent cloud preview bone in Blockbench (hidden in-game, replaced by custom shader!)
    b.group('shader_head_preview', [0, 48, 0], 'head_anchor');
    b.group('crown_halo', [0, 72, 0], 'float_body');

    // 1. Bold Sculpted Inverted Jagged Moonglass Spear (4 seamless overlapping tiers -> razor point at Y=2!)
    b.curvedSpire('spire_main', 'lower_spire',
      [[0, 22.0, 0], [0, 15.5, 0], [0, 9.0, 0], [0, 2.0, 0]],
      [[14.2, 14.2], [10.6, 10.6], [6.6, 6.6], [1.6, 1.6]],
      ['moonglass', 'moonglass', 'moonglassBright'], 2.5);
    // Subtle sculpted side facets hugging the crystal spear
    for (let i = 0; i < 4; i++) {
      const ang = (i / 4) * Math.PI * 2 + Math.PI / 4;
      const deg = ang * 180 / Math.PI;
      b.box('spire_ridge_' + i, 'lower_spire', [Math.cos(ang) * 4.4, 14.5, Math.sin(ang) * 4.4], [3.2, 10.5, 3.2],
        i % 2 === 0 ? 'moonglassBright' : 'moonglassDark', [0, -deg, 10]);
    }

    // 2. Sculpted Dark Slate Moon-Rock Chalice Bowl (Y=18..34) with flush jagged V-edges & embedded crystal shards
    b.box('chalice_core',  'lower_spire', [0, 26.0, 0], [16.5, 11.5, 16.5], 'moonRock');
    b.box('chalice_upper', 'lower_spire', [0, 32.5, 0], [18.5, 5.2, 17.5], 'moonRockDark');
    b.box('chalice_v_f',   'lower_spire', [0, 21.2, -7.8], [10.5, 10.0, 4.0], 'moonRock', [14, 0, 45]);
    b.box('chalice_v_b',   'lower_spire', [0, 21.2, 7.8],  [10.5, 10.0, 4.0], 'moonRockDark', [-14, 0, 45]);
    b.box('chalice_v_l',   'lower_spire', [7.8, 21.2, 0],  [4.0, 10.0, 10.5], 'moonRock', [45, 0, -14]);
    b.box('chalice_v_r',   'lower_spire', [-7.8, 21.2, 0], [4.0, 10.0, 10.5], 'moonRock', [45, 0, 14]);
    // Embedded angular jade crystal shards bursting cleanly out of chest carapace (exact Image 3!)
    b.curvedSpire('chest_sh_fl', 'lower_spire', [[3.6, 20.5, -8.5], [5.8, 27.5, -9.8]], [[3.6, 3.2], [1.2, 1.2]], ['moonglassBright'], 1.4);
    b.curvedSpire('chest_sh_fr', 'lower_spire', [[-3.8, 21.5, -8.4], [-5.8, 28.0, -9.6]], [[3.4, 3.0], [1.2, 1.2]], ['moonglass'], 1.4);
    b.curvedSpire('chest_sh_bl', 'lower_spire', [[3.8, 21.0, 8.5], [5.6, 27.5, 9.6]], [[3.4, 3.0], [1.2, 1.2]], ['moonglass'], 1.4);
    b.curvedSpire('chest_sh_br', 'lower_spire', [[-3.8, 21.0, 8.5], [-5.6, 27.5, 9.6]], [[3.4, 3.0], [1.2, 1.2]], ['moonglassBright'], 1.4);

    // 3. Curved Dark Slate Collar Clamps + Smooth Sweeping Upward-Curving Moonglass Crescent Horns!
    for (const [sgn, bone] of [[1, 'horn_left'], [-1, 'horn_right']]) {
      const s = sgn > 0 ? 'l' : 'r';
      // Iconic curved dark slate C-clamps gripping the left & right horn bases (exact Image 3!)
      b.box(`clamp_top_${s}`, bone, [sgn * 8.4, 36.2, -3.2], [7.6, 4.4, 10.2], 'moonRockLight', [0, -sgn * 8, -sgn * 20]);
      b.box(`clamp_out_${s}`, bone, [sgn * 12.2, 31.8, -3.2], [4.4, 9.5, 9.8], 'moonRock', [0, -sgn * 8, sgn * 12]);
      b.box(`clamp_bot_${s}`, bone, [sgn * 9.0, 27.4, -3.2], [7.2, 4.0, 9.4], 'moonRockDark', [0, -sgn * 8, sgn * 22]);

      // Main Sweeping Crescent Sickle-Horn (6 smoothly overlapping tapered segments curving UPWARD & slightly INWARD at tip!)
      b.curvedSpire(`horn_main_${s}`, bone,
        [
          [sgn * 9.5,  30.0, -0.5],
          [sgn * 17.5, 31.2, -1.0],
          [sgn * 24.0, 36.8, -1.5],
          [sgn * 28.2, 44.5, -1.8],
          [sgn * 29.8, 52.8, -2.0],
          [sgn * 28.8, 60.2, -2.0]
        ],
        [[9.8, 9.0], [9.2, 8.4], [7.8, 7.2], [6.0, 5.6], [3.8, 3.6], [1.2, 1.2]],
        ['moonglass', 'moonglass', 'moonglass', 'moonglassBright', 'moonglassBright'],
        2.6
      );

      // Parallel Inner Sweeping Crescent Crystal Tine (gracefully following the inner arc!)
      b.curvedSpire(`horn_inner_${s}`, bone,
        [
          [sgn * 14.2, 33.2, 2.2],
          [sgn * 19.6, 39.2, 2.6],
          [sgn * 22.8, 46.8, 2.8],
          [sgn * 22.5, 54.5, 2.8]
        ],
        [[6.6, 6.2], [5.4, 5.0], [3.6, 3.4], [1.1, 1.1]],
        ['moonglass', 'moonglassBright', 'moonglassBright'],
        2.3
      );

      // Inner Basal Upward Crystal Spur beside the dark clamp
      b.curvedSpire(`horn_spur_in_${s}`, bone,
        [[sgn * 12.2, 32.8, -3.0], [sgn * 14.5, 38.2, -3.5], [sgn * 15.8, 43.8, -3.8]],
        [[4.6, 4.4], [3.2, 3.0], [1.0, 1.0]],
        ['moonglass', 'moonglassBright'],
        1.8
      );

      // Lower Outer Jagged Crystal Barb jutting down-outward below crescent base
      b.curvedSpire(`horn_barb_${s}`, bone,
        [[sgn * 14.5, 27.0, -0.5], [sgn * 18.8, 24.8, -0.5], [sgn * 22.8, 22.4, -0.5]],
        [[5.2, 5.0], [3.6, 3.4], [1.1, 1.1]],
        ['moonglassDark', 'moonglass'],
        1.8
      );
    }

    // 4. Translucent Volumetric Cloud-Flame Head Preview (`shader_head_preview` -> replaced by GPU shader in-game!)
    b.voxelSphere('shader_core',  'shader_head_preview', [0, 44.5, 0], 6.5, 8.2, 6.5, 'shaderCore',  { tiers: 5, shade: false });
    b.voxelSphere('shader_cloud', 'shader_head_preview', [0, 48.0, 0], 12.2, 12.8, 11.8, 'shaderCloud', { tiers: 6, shade: false });
    b.box('shader_flame_tip', 'shader_head_preview', [0, 61.5, 0], [8.5, 6.0, 8.5], 'shaderCloud', [0, 45, 0], null, { shade: false });

    // 5. Crisp Razor-Sharp 5-Crystal Floating Enlightened Crown (TRUE 45-deg diamond crystals, zero pancake lines!)
    const crownSpecs = [
      ['crown_0_front', [0.0,   68.5, -10.5], 5.6, 2.8, 0],
      ['crown_1_midl',  [11.4,  73.8, -2.5],  5.0, 2.5, -68],
      ['crown_2_midr',  [-11.4, 73.8, -2.5],  5.0, 2.5, 68],
      ['crown_3_backl', [6.8,   77.8, 8.5],   4.8, 2.4, -142],
      ['crown_4_backr', [-6.8,  77.8, 8.5],   4.8, 2.4, 142]
    ];
    for (const [n, c, sz, th, ry] of crownSpecs) {
      b.diamondCrystal(n, 'crown_halo', c, sz, th, ry, { tall: 1.5 });
    }

    const stats = b.buildAndTexture('celestial_champion_p3');

    // Animations
    b.addAnimation('idle', 3.0, true, {
      float_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 4.5, 0] }, { t: 3.0, v: [0, 0, 0] }] },
      horn_left:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 0, -4] }, { t: 3.0, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 0, 4] }, { t: 3.0, v: [0, 0, 0] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 3.0, v: [0, 360, 0] }], position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 2.5, 0] }, { t: 3.0, v: [0, 0, 0] }] },
      shader_head_preview: { scale: [{ t: 0, v: [1, 1, 1] }, { t: 1.5, v: [1.07, 1.09, 1.07] }, { t: 3.0, v: [1, 1, 1] }] }
    });
    b.addAnimation('move', 1.5, true, {
      float_body: { position: [{ t: 0, v: [0, 2, 0] }, { t: 0.75, v: [0, 6, 0] }, { t: 1.5, v: [0, 2, 0] }], rotation: [{ t: 0, v: [10, 0, 0] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 360, 0] }] }
    });
    b.addAnimation('stab', 1.2, false, {
      float_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.25, v: [0, 4, 8] }, { t: 0.45, v: [0, -2, -16] }, { t: 0.7, v: [0, 2, 4] }, { t: 0.9, v: [0, -2, -18] }, { t: 1.2, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [26, 0, 0] }, { t: 0.9, v: [30, 0, 0] }, { t: 1.2, v: [0, 0, 0] }] },
      lower_spire: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.45, v: [-48, 0, 0] }, { t: 0.9, v: [-56, 0, 0] }, { t: 1.2, v: [0, 0, 0] }] }
    });
    b.addAnimation('beam_charge', 1.15, false, {
      float_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 6, 5] }, { t: 1.15, v: [0, 4, -4] }] },
      horn_left:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 0, -16] }, { t: 1.15, v: [0, 0, 8] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 0, 16] }, { t: 1.15, v: [0, 0, -8] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.15, v: [0, 540, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 0.8, v: [0.82, 0.82, 0.82] }, { t: 1.15, v: [1.18, 1.18, 1.18] }] }
    });
    b.addAnimation('beam_fire', 1.2, false, {
      float_body: { position: [{ t: 0, v: [0, 4, -4] }, { t: 0.3, v: [0, 4, 8] }, { t: 1.2, v: [0, 0, 0] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 360, 0] }] }
    });
    b.addAnimation('sweep_fire', 1.4, false, {
      float_body: { rotation: [{ t: 0, v: [0, -38, 0] }, { t: 0.8, v: [0, 38, 0] }, { t: 1.4, v: [0, 0, 0] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.4, v: [0, 720, 0] }] }
    });
    b.addAnimation('skybeam', 1.8, false, {
      float_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 16, 0] }, { t: 1.4, v: [0, 12, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      horn_left:  { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 0, -22] }, { t: 1.8, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 0, 22] }, { t: 1.8, v: [0, 0, 0] }] },
      crown_halo: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 8, 0] }, { t: 1.8, v: [0, 0, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.8, v: [0, 720, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 0.6, v: [1.35, 1.35, 1.35] }, { t: 1.8, v: [1, 1, 1] }] }
    });
    b.addAnimation('summon_ritual', 2.0, true, {
      float_body: { position: [{ t: 0, v: [0, 10, 0] }, { t: 1.0, v: [0, 15, 0] }, { t: 2.0, v: [0, 10, 0] }] },
      horn_left:  { rotation: [{ t: 0, v: [0, 0, -18] }, { t: 1.0, v: [0, 0, -24] }, { t: 2.0, v: [0, 0, -18] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 18] }, { t: 1.0, v: [0, 0, 24] }, { t: 2.0, v: [0, 0, 18] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.0, v: [0, 720, 0] }], scale: [{ t: 0, v: [1.4, 1.4, 1.4] }] }
    });
    b.addAnimation('spawn', 2.4, false, {
      float_body: { position: [{ t: 0, v: [0, -18, 0] }, { t: 1.8, v: [0, 8, 0] }, { t: 2.4, v: [0, 0, 0] }], scale: [{ t: 0, v: [0.3, 0.3, 0.3] }, { t: 1.8, v: [1.08, 1.08, 1.08] }, { t: 2.4, v: [1, 1, 1] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.4, v: [0, 720, 0] }] }
    });
    b.addAnimation('death', 3.5, false, {
      float_body: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.5, v: [0, 12, 0] }, { t: 3.5, v: [0, -28, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 2.8, v: [0.55, 0.55, 0.55] }, { t: 3.5, v: [0.15, 0.15, 0.15] }] },
      crown_halo: { position: [{ t: 0, v: [0, 0, 0] }, { t: 2.5, v: [0, 22, 0] }], scale: [{ t: 0, v: [1, 1, 1] }, { t: 2.2, v: [1.9, 1.9, 1.9] }, { t: 3.5, v: [0.2, 0.2, 0.2] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 3.5, v: [0, 1080, 0] }] }
    });

    Modes.options.edit.select();
    frameCamera([78, 56, -112], [0, 44, 0]);
    return { name: 'celestial_champion_p3', stats, exp: exportAll('celestial_champion_p3', stats.dataUrl) };
  }

  globalThis.CelestialBuildV2 = {
    p1: buildPhase1(),
    p2: buildPhase2(),
    p3: buildPhase3()
  };
})();
