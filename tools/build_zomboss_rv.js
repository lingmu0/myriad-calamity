(() => {
  const { setupGeckoProject, createBuilder, frameCamera } = globalThis.ZombossBB;

  setupGeckoProject('Zomboss RV', 'zomboss_rv', 1024);

  const palette = {
    rvCream:       { color: [224, 212, 178], noise: 5, edge: 14, kind: 'rv' },
    rvCreamShade:  { color: [194, 178, 144], noise: 5, edge: 14, kind: 'rv' },
    rvStripeOrg:   { color: [196, 102, 48],  noise: 5, edge: 12, kind: 'rv' },
    rvStripeBrn:   { color: [112, 58, 38],   noise: 5, edge: 12, kind: 'rv' },
    rvRoof:        { color: [204, 196, 176], noise: 6, edge: 12, kind: 'rv' },
    chrome:        { color: [194, 204, 212], noise: 3, edge: 22, kind: 'steel' },
    steelDark:     { color: [48, 54, 62],    noise: 4, edge: 14, kind: 'steel' },
    windowDark:    { color: [46, 74, 88],    noise: 3, edge: 12, kind: 'metal' },
    awningStripe:  { color: [198, 72, 52],   alt: [232, 224, 198], noise: 3, edge: 8, kind: 'hazard' },
    tireRubber:    { color: [34, 34, 40],    noise: 4, edge: 6,  kind: 'tire' },
    headlight:     { color: [255, 226, 132], noise: 2, edge: 0,  kind: 'glow' },
    taillight:     { color: [236, 56, 48],   noise: 2, edge: 0,  kind: 'glow' },
    rustIron:      { color: [122, 68, 44],   noise: 6, edge: 12, kind: 'metal' }
  };

  // Exact 1:16 scale matching ZombossProjectile (RV_WIDTH = 3.8, RV_HEIGHT = 2.5 -> ~42 wide x 60 long x 40 tall).
  // Front faces -Z (North).
  const b = createBuilder(palette, 1024, 1.0);

  b.group('rv_root', [0, 20, 0]);
  b.group('chassis', [0, 20, 0], 'rv_root');
  b.group('rooftop_ac', [0, 40.5, 4], 'chassis');
  b.group('antenna', [13, 40.5, 19], 'chassis');
  b.group('wheel_fl', [20.5, 6.5, -18.5], 'chassis');
  b.group('wheel_fr', [-20.5, 6.5, -18.5], 'chassis');
  b.group('wheel_rl', [20.5, 6.5, 17.5], 'chassis');
  b.group('wheel_rr', [-20.5, 6.5, 17.5], 'chassis');

  // === 1. LOWER UNDERCARRIAGE & MAIN CAMPER BODY ===
  b.boxBounds('undercarriage', 'chassis', [-18.5, 5.5, -29.5], [18.5, 11.5, 28.5], 'steelDark');
  // Main living cabin (lower brown/orange stripes + upper cream box)
  b.boxBounds('body_lower_band', 'chassis', [-20.2, 11.0, -13.5], [20.2, 18.5, 29.5], 'rvStripeOrg');
  b.boxBounds('body_brown_stripe', 'chassis', [-20.6, 18.2, -13.8], [20.6, 21.0, 29.7], 'rvStripeBrn');
  b.boxBounds('body_upper_cabin', 'chassis', [-20.2, 20.8, -13.5], [20.2, 39.5, 29.5], 'rvCream');
  b.boxBounds('body_overcab_bunk', 'chassis', [-19.8, 30.8, -24.5], [19.8, 39.5, -13.5], 'rvCream');
  b.box('overcab_nose_slope', 'chassis', [0, 35.2, -25.2], [38.5, 7.6, 4.0], 'rvCreamShade', [18, 0, 0]);
  b.boxBounds('roof_cap', 'chassis', [-19.4, 39.4, -23.5], [19.4, 41.0, 29.0], 'rvRoof');

  // === 2. DRIVER CAB, WINDSHIELD, GRILLE & LIGHTS (-Z FRONT) ===
  b.boxBounds('cab_lower', 'chassis', [-18.8, 11.0, -30.5], [18.8, 21.5, -13.5], 'rvStripeOrg');
  b.boxBounds('cab_stripe', 'chassis', [-19.1, 18.2, -30.7], [19.1, 20.8, -13.5], 'rvStripeBrn');
  b.boxBounds('cab_hood', 'chassis', [-18.2, 20.8, -29.8], [18.2, 23.0, -22.5], 'rvCreamShade');
  b.box('windshield_frame', 'chassis', [0, 26.8, -24.2], [35.5, 9.2, 3.0], 'steelDark', [-14, 0, 0]);
  b.box('windshield_glass', 'chassis', [0, 26.8, -25.2], [31.5, 7.2, 1.8], 'windowDark', [-14, 0, 0]);
  b.box('windshield_pillar_c', 'chassis', [0, 26.8, -26.0], [1.8, 7.6, 1.2], 'steelDark', [-14, 0, 0]);
  // Crooked windshield wipers
  b.box('wiper_l', 'chassis', [8, 24.4, -26.3], [9.5, 1.1, 0.9], 'steelDark', [-14, 0, 14]);
  b.box('wiper_r', 'chassis', [-7.5, 24.4, -26.3], [9.5, 1.1, 0.9], 'steelDark', [-14, 0, 10]);
  // Front chrome radiator grille, crooked bumper & glowing headlights
  b.box('front_grille_bg', 'chassis', [0, 15.8, -30.8], [20, 6.2, 1.4], 'steelDark');
  for (let i = 0; i < 3; i++) {
    b.box('front_grille_bar_' + i, 'chassis', [0, 13.8 + i * 2.0, -31.5], [18.5, 0.9, 1.0], 'chrome');
  }
  b.box('front_bumper', 'chassis', [0, 10.6, -31.8], [39.2, 3.4, 2.8], 'chrome', [0, 0, -2.5]);
  b.box('front_license', 'chassis', [0, 10.6, -33.2], [7.5, 3.2, 0.8], 'rvCream');
  for (const sign of [-1, 1]) {
    const tag = sign > 0 ? 'l' : 'r';
    b.box('headlight_bezel_' + tag, 'chassis', [sign * 14.5, 16.2, -30.8], [6.8, 5.2, 1.6], 'chrome');
    b.box('headlight_lens_' + tag, 'chassis', [sign * 14.5, 16.2, -31.6], [5.2, 3.6, 1.0], 'headlight', [0, 0, 0], null, { shade: false });
    b.box('side_mirror_arm_' + tag, 'chassis', [sign * 21.2, 25.0, -22.5], [4.5, 1.1, 1.1], 'steelDark');
    b.box('side_mirror_head_' + tag, 'chassis', [sign * 23.2, 26.2, -22.5], [1.4, 5.2, 3.2], 'chrome');
    // Fender flares around front & rear wheel wells
    b.box('fender_f_' + tag, 'chassis', [sign * 19.8, 12.6, -18.5], [3.0, 2.4, 15.5], 'rvStripeBrn');
    b.box('fender_r_' + tag, 'chassis', [sign * 20.6, 12.6, 17.5], [2.6, 2.4, 15.5], 'rvStripeBrn');
    // Cab door side windows
    b.box('cab_window_' + tag, 'chassis', [sign * 19.0, 26.5, -18.8], [1.6, 7.2, 8.8], 'windowDark');
    b.box('cab_handle_' + tag, 'chassis', [sign * 19.2, 19.5, -16.5], [1.2, 1.2, 3.2], 'chrome');
  }

  // === 3. SIDE WINDOWS, CAMPER DOOR, AWNING & REAR DETAILS ===
  // Left side (+X): camper door + rolled striped awning + rear lounge window
  b.box('camper_door_frame', 'chassis', [20.4, 23.0, -3.5], [1.4, 22.5, 11.2], 'steelDark');
  b.box('camper_door_panel', 'chassis', [20.7, 23.0, -3.5], [1.2, 20.8, 9.6], 'rvCreamShade');
  b.box('camper_door_window', 'chassis', [21.0, 28.5, -3.5], [1.0, 7.2, 6.2], 'windowDark');
  b.box('camper_door_knob', 'chassis', [21.3, 21.5, -7.2], [1.0, 1.4, 2.4], 'chrome');
  b.box('awning_roll', 'chassis', [21.5, 37.8, 8.0], [3.2, 3.2, 35.0], 'awningStripe');
  b.box('side_win_l_rear', 'chassis', [20.5, 29.5, 13.5], [1.4, 8.8, 17.5], 'windowDark');
  b.box('side_win_l_frame', 'chassis', [20.3, 29.5, 13.5], [1.2, 10.4, 19.2], 'steelDark');
  // Right side (-X): twin wide camper windows
  b.box('side_win_r_front_f', 'chassis', [-20.3, 29.5, -1.5], [1.2, 10.4, 18.0], 'steelDark');
  b.box('side_win_r_front', 'chassis', [-20.5, 29.5, -1.5], [1.4, 8.8, 16.4], 'windowDark');
  b.box('side_win_r_rear_f', 'chassis', [-20.3, 29.5, 16.5], [1.2, 10.4, 14.5], 'steelDark');
  b.box('side_win_r_rear', 'chassis', [-20.5, 29.5, 16.5], [1.4, 8.8, 12.8], 'windowDark');

  // Rear (+Z): bumper, taillights, rear window, spare tire, ladder & exhaust pipe
  b.box('rear_bumper', 'chassis', [0, 10.6, 30.8], [39.6, 3.4, 2.8], 'chrome', [0, 0, 1.5]);
  b.box('rear_window_f', 'chassis', [-4.5, 30.2, 29.6], [19.5, 10.2, 1.4], 'steelDark');
  b.box('rear_window', 'chassis', [-4.5, 30.2, 29.9], [17.8, 8.6, 1.2], 'windowDark');
  b.box('spare_tire', 'chassis', [-5.5, 17.5, 31.2], [11.5, 11.5, 4.4], 'tireRubber');
  b.box('spare_hub', 'chassis', [-5.5, 17.5, 33.4], [5.4, 5.4, 1.2], 'chrome');
  // Rear climbing ladder on +X side
  b.box('ladder_rail_l', 'chassis', [15.5, 26.5, 30.8], [1.2, 28.5, 1.2], 'chrome');
  b.box('ladder_rail_r', 'chassis', [9.5, 26.5, 30.8], [1.2, 28.5, 1.2], 'chrome');
  for (let i = 0; i < 6; i++) {
    b.box('ladder_rung_' + i, 'chassis', [12.5, 15.0 + i * 4.5, 30.8], [6.4, 1.0, 1.0], 'chrome');
  }
  b.box('exhaust_pipe', 'chassis', [-14.5, 7.6, 30.5], [2.4, 2.4, 6.0], 'rustIron');
  for (const sign of [-1, 1]) {
    const tag = sign > 0 ? 'l' : 'r';
    b.box('taillight_' + tag, 'chassis', [sign * 16.5, 15.2, 29.9], [4.6, 5.8, 1.4], 'taillight', [0, 0, 0], null, { shade: false });
  }

  // === 4. ROOFTOP AC UNIT, LUGGAGE RACK & CROOKED TV ANTENNA ===
  b.box('ac_shell', 'rooftop_ac', [0, 44.2, 4], [17.5, 6.8, 19.5], 'rvRoof');
  b.box('ac_vent', 'rooftop_ac', [0, 44.5, -5.8], [13.5, 4.4, 1.4], 'steelDark');
  b.box('ac_top_grille', 'rooftop_ac', [0, 47.7, 4], [11.5, 1.0, 11.5], 'steelDark');
  b.box('roof_rack_l', 'chassis', [16.5, 42.4, 16.5], [1.4, 2.8, 20.5], 'chrome');
  b.box('roof_rack_r', 'chassis', [-16.5, 42.4, 16.5], [1.4, 2.8, 20.5], 'chrome');
  b.box('roof_rack_b', 'chassis', [0, 42.4, 26.5], [34.4, 2.8, 1.4], 'chrome');

  b.box('antenna_base', 'antenna', [13, 41.8, 19], [3.6, 2.4, 3.6], 'steelDark');
  b.box('antenna_mast', 'antenna', [13, 48.0, 19], [1.1, 11.5, 1.1], 'chrome', [8, 0, -10]);
  b.box('antenna_cross_a', 'antenna', [12.0, 52.8, 19.8], [11.0, 0.9, 0.9], 'chrome', [8, 15, -10]);
  b.box('antenna_cross_b', 'antenna', [12.3, 49.6, 19.5], [7.5, 0.9, 0.9], 'chrome', [8, -12, -10]);

  // === 5. FOUR SPINNING WHEELS ===
  const wheelCoords = [
    ['wheel_fl', 20.2, -18.5],
    ['wheel_fr', -20.2, -18.5],
    ['wheel_rl', 20.6, 17.5],
    ['wheel_rr', -20.6, 17.5]
  ];
  for (const [wName, wx, wz] of wheelCoords) {
    const sign = wx > 0 ? 1 : -1;
    b.box(wName + '_tire_main', wName, [wx, 6.5, wz], [5.4, 13.0, 13.0], 'tireRubber');
    b.box(wName + '_tire_diag', wName, [wx, 6.5, wz], [5.0, 12.2, 12.2], 'tireRubber', [45, 0, 0]);
    b.box(wName + '_rim', wName, [wx + sign * 2.5, 6.5, wz], [1.4, 7.6, 7.6], 'chrome');
    b.box(wName + '_hub', wName, [wx + sign * 3.1, 6.5, wz], [1.0, 3.6, 3.6], 'rustIron');
  }

  const stats = b.buildAndTexture('zomboss_rv');

  // === GECKOLIB ANIMATIONS ===
  b.addAnimation('idle', 1.6, true, {
    rv_root: {
      position: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.4, v: [0, 0.7, 0], easing: 'easeInOutSine' },
        { t: 0.8, v: [0, -0.3, 0], easing: 'easeInOutSine' },
        { t: 1.2, v: [0, 0.6, 0], easing: 'easeInOutSine' },
        { t: 1.6, v: [0, 0, 0], easing: 'easeInOutSine' }
      ],
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.8, v: [0.8, 0, 1.4], easing: 'easeInOutSine' },
        { t: 1.6, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    },
    antenna: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.4, v: [8, 0, -10], easing: 'easeInOutSine' },
        { t: 1.0, v: [-7, 0, 9], easing: 'easeInOutSine' },
        { t: 1.6, v: [0, 0, 0], easing: 'easeInOutSine' }
      ]
    }
  });

  // Fly (1.05s loop = 21 ticks flight duration): dramatic hurled motorhome tumble & spinning wheels
  b.addAnimation('fly', 1.05, true, {
    rv_root: {
      rotation: [
        { t: 0.0, v: [18, 0, -12] },
        { t: 0.35, v: [-12, 8, 16], easing: 'easeInOutSine' },
        { t: 0.70, v: [-28, -6, -10], easing: 'easeInOutSine' },
        { t: 1.05, v: [18, 0, -12], easing: 'easeInOutSine' }
      ]
    },
    rooftop_ac: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.25, v: [4, 0, -5], easing: 'easeInOutQuad' },
        { t: 0.75, v: [-4, 0, 5], easing: 'easeInOutQuad' },
        { t: 1.05, v: [0, 0, 0], easing: 'easeInOutQuad' }
      ]
    },
    antenna: {
      rotation: [
        { t: 0.0, v: [-18, 0, 12] },
        { t: 0.5, v: [24, 0, -22], easing: 'easeInOutSine' },
        { t: 1.05, v: [-18, 0, 12], easing: 'easeInOutSine' }
      ]
    },
    wheel_fl: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.05, v: [720, 0, 0] }] },
    wheel_fr: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.05, v: [720, 0, 0] }] },
    wheel_rl: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.05, v: [720, 0, 0] }] },
    wheel_rr: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.05, v: [720, 0, 0] }] }
  });

  Modes.options.edit.select();
  frameCamera([72, 46, -86], [0, 22, 0]);

  globalThis.ZombossLastBuild = { name: 'zomboss_rv', stats };
})();
