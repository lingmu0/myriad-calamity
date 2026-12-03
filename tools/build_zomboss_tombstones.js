(() => {
  const { setupGeckoProject, createBuilder, frameCamera } = globalThis.ZombossBB;

  function buildTombstone(kind) {
    const id = 'zomboss_tombstone_' + kind;
    const title = 'Zomboss Tombstone (' + kind[0].toUpperCase() + kind.slice(1) + ')';
    setupGeckoProject(title, id, 512);

    const palettes = {
      warding: {
        stoneMain:   { color: [68, 86, 112],   noise: 6, edge: 14, kind: 'stone' },
        stoneDark:   { color: [42, 54, 74],    noise: 5, edge: 12, kind: 'stone' },
        stoneTrim:   { color: [104, 126, 152], noise: 5, edge: 14, kind: 'stone' },
        iron:        { color: [52, 60, 74],    noise: 4, edge: 16, kind: 'steel' },
        ironLight:   { color: [132, 148, 168], noise: 4, edge: 18, kind: 'steel' },
        runeGlow:    { color: [88, 186, 252],  noise: 2, edge: 0,  kind: 'glow' },
        runeCore:    { color: [212, 246, 255], noise: 1, edge: 0,  kind: 'glow' }
      },
      healing: {
        stoneMain:   { color: [68, 102, 86],   noise: 6, edge: 14, kind: 'stone', moss: true },
        stoneDark:   { color: [44, 68, 56],    noise: 5, edge: 12, kind: 'stone', moss: true },
        stoneTrim:   { color: [106, 138, 114], noise: 5, edge: 14, kind: 'stone' },
        iron:        { color: [72, 92, 74],    noise: 4, edge: 14, kind: 'zombieMetal' },
        ironLight:   { color: [154, 184, 148], noise: 4, edge: 16, kind: 'metal' },
        runeGlow:    { color: [72, 224, 142],  noise: 2, edge: 0,  kind: 'glow' },
        runeCore:    { color: [216, 255, 232], noise: 1, edge: 0,  kind: 'glow' }
      },
      fury: {
        stoneMain:   { color: [94, 56, 54],    noise: 6, edge: 14, kind: 'obsidian' },
        stoneDark:   { color: [46, 28, 32],    noise: 5, edge: 12, kind: 'obsidian' },
        stoneTrim:   { color: [134, 78, 66],   noise: 5, edge: 14, kind: 'stone' },
        iron:        { color: [54, 38, 42],    noise: 4, edge: 16, kind: 'steel' },
        ironLight:   { color: [172, 96, 68],   noise: 4, edge: 18, kind: 'brass' },
        runeGlow:    { color: [248, 92, 56],   noise: 2, edge: 0,  kind: 'glow' },
        runeCore:    { color: [255, 226, 146], noise: 1, edge: 0,  kind: 'glow' }
      }
    };

    // Exact scale matching ZombossTombstoneRules: MARKER_WIDTH = 0.88 (14 BB), MARKER_HEIGHT = 1.7 (27.2 BB).
    // Front faces -Z.
    const b = createBuilder(palettes[kind], 512, 2.0);

    b.group('tomb_root', [0, 0, 0]);
    b.group('slab', [0, 0, 0], 'tomb_root');
    b.group('rune_core', [0, 15.5, 0], 'slab');
    b.group('crest', [0, 24.5, 0], 'slab');
    b.group('floater_left', [9.5, 16.0, 0], 'tomb_root');
    b.group('floater_right', [-9.5, 16.0, 0], 'tomb_root');

    // Common carved stepped plinth sitting flush on the tombstone base block
    b.boxBounds('plinth_bot', 'slab', [-7.5, 0, -5.0], [7.5, 2.5, 5.0], 'stoneDark');
    b.boxBounds('plinth_top', 'slab', [-6.6, 2.5, -4.4], [6.6, 4.4, 4.4], 'stoneTrim');

    if (kind === 'warding') {
      // BLUE WARDING BULWARK SLAB
      b.boxBounds('slab_body', 'slab', [-6.4, 4.4, -3.4], [6.4, 20.8, 3.4], 'stoneMain');
      b.boxBounds('slab_arch_mid', 'slab', [-5.0, 20.8, -3.1], [5.0, 24.0, 3.1], 'stoneMain');
      b.boxBounds('slab_arch_cap', 'slab', [-3.2, 24.0, -2.6], [3.2, 25.8, 2.6], 'stoneTrim');
      // Heavy riveted iron side brackets
      for (const sign of [-1, 1]) {
        const tag = sign > 0 ? 'l' : 'r';
        b.box('iron_pillar_' + tag, 'slab', [sign * 6.4, 12.6, 0], [1.6, 16.6, 7.6], 'iron');
        b.box('iron_clasp_top_' + tag, 'slab', [sign * 5.8, 20.2, 0], [2.4, 2.0, 8.2], 'ironLight');
        b.box('iron_clasp_bot_' + tag, 'slab', [sign * 5.8, 5.4, 0], [2.4, 2.0, 8.2], 'ironLight');
      }
      // Sculpted glowing shield emblem embedded on front & back
      b.box('shield_frame', 'rune_core', [0, 15.2, 0], [8.8, 9.6, 7.4], 'iron');
      b.box('shield_body', 'rune_core', [0, 15.6, 0], [6.8, 7.6, 8.0], 'runeGlow', [0, 0, 0], null, { shade: false });
      b.box('shield_point', 'rune_core', [0, 10.6, 0], [4.2, 2.8, 8.0], 'runeGlow', [0, 0, 0], null, { shade: false });
      b.box('shield_heart', 'rune_core', [0, 15.8, 0], [2.8, 4.4, 8.4], 'runeCore', [0, 0, 0], null, { shade: false });
      // Crown jewel
      b.box('crest_diamond', 'crest', [0, 26.8, 0], [3.0, 3.0, 3.0], 'runeGlow', [0, 0, 45], null, { shade: false });
      // Twin hovering barrier shield plates
      for (const sign of [-1, 1]) {
        const side = sign > 0 ? 'left' : 'right';
        b.box('ward_plate_frame_' + side, 'floater_' + side, [sign * 9.5, 16.0, 0], [1.6, 7.2, 5.4], 'iron');
        b.box('ward_plate_glow_' + side, 'floater_' + side, [sign * 9.5, 16.0, 0], [2.0, 5.2, 3.4], 'runeGlow', [0, 0, 0], null, { shade: false });
      }
    } else if (kind === 'healing') {
      // GREEN HEALING MOSSY CROSS STELE
      b.boxBounds('stele_shaft', 'slab', [-4.0, 4.4, -3.5], [4.0, 26.5, 3.5], 'stoneMain');
      b.boxBounds('stele_crossbar', 'slab', [-7.6, 15.2, -3.2], [7.6, 21.8, 3.2], 'stoneMain');
      b.boxBounds('stele_cross_trim_l', 'slab', [6.8, 14.8, -3.6], [8.2, 22.2, 3.6], 'stoneTrim');
      b.boxBounds('stele_cross_trim_r', 'slab', [-8.2, 14.8, -3.6], [-6.8, 22.2, 3.6], 'stoneTrim');
      b.boxBounds('stele_top_trim', 'slab', [-4.4, 25.8, -3.8], [4.4, 27.4, 3.8], 'stoneTrim');
      b.box('stele_ring_f', 'slab', [0, 18.5, 0], [10.4, 10.4, 6.2], 'stoneDark', [0, 0, 45]);
      // Glowing emerald life cross inlaid through the stele
      b.box('cross_v_glow', 'rune_core', [0, 17.5, 0], [2.6, 14.5, 7.6], 'runeGlow', [0, 0, 0], null, { shade: false });
      b.box('cross_h_glow', 'rune_core', [0, 18.5, 0], [12.4, 2.6, 7.6], 'runeGlow', [0, 0, 0], null, { shade: false });
      b.box('cross_center_core', 'rune_core', [0, 18.5, 0], [3.6, 3.6, 8.2], 'runeCore', [0, 0, 45], null, { shade: false });
      // Floating emerald crown mote
      b.box('crest_mote', 'crest', [0, 29.2, 0], [2.8, 2.8, 2.8], 'runeCore', [45, 45, 0], null, { shade: false });
      // Twin hovering healing crystals
      for (const sign of [-1, 1]) {
        const side = sign > 0 ? 'left' : 'right';
        b.box('heal_crystal_' + side, 'floater_' + side, [sign * 9.5, 13.0, 0], [2.4, 5.4, 2.4], 'runeGlow', [0, 45, sign * 12], null, { shade: false });
        b.box('heal_crystal_core_' + side, 'floater_' + side, [sign * 9.5, 13.0, 0], [1.4, 3.0, 2.8], 'runeCore', [0, 45, sign * 12], null, { shade: false });
      }
    } else {
      // RED FURY HORNED OBSIDIAN WAR-OBELISK
      b.boxBounds('obelisk_base', 'slab', [-6.6, 4.4, -4.0], [6.6, 11.2, 4.0], 'stoneDark');
      b.boxBounds('obelisk_mid', 'slab', [-5.2, 11.2, -3.4], [5.2, 19.6, 3.4], 'stoneMain');
      b.boxBounds('obelisk_upper', 'slab', [-3.6, 19.6, -2.7], [3.6, 24.4, 2.7], 'stoneMain');
      b.boxBounds('obelisk_spike', 'slab', [-1.8, 24.4, -1.8], [1.8, 27.6, 1.8], 'runeGlow', [0, 0, 0], null, { shade: false });
      // Swept demonic side horns & iron armor bands
      for (const sign of [-1, 1]) {
        const tag = sign > 0 ? 'l' : 'r';
        b.box('horn_lower_' + tag, 'slab', [sign * 6.2, 18.2, 0], [3.2, 6.5, 3.2], 'iron', [0, 0, -sign * 26]);
        b.box('horn_tip_' + tag, 'slab', [sign * 7.8, 23.0, 0], [2.2, 5.5, 2.2], 'ironLight', [0, 0, -sign * 14]);
        b.box('obelisk_band_' + tag, 'slab', [sign * 5.6, 11.2, 0], [1.8, 2.4, 8.2], 'ironLight');
      }
      // Cracked crimson magma fissure & rage diamond core
      b.box('fury_fissure_v', 'rune_core', [0, 15.2, 0], [2.4, 11.2, 7.4], 'runeGlow', [0, 0, 0], null, { shade: false });
      b.box('fury_diamond', 'rune_core', [0, 15.8, 0], [5.4, 5.4, 7.8], 'runeGlow', [0, 0, 45], null, { shade: false });
      b.box('fury_hot_core', 'rune_core', [0, 15.8, 0], [2.8, 2.8, 8.2], 'runeCore', [0, 0, 45], null, { shade: false });
      b.box('crest_flame', 'crest', [0, 29.2, 0], [2.6, 3.8, 2.6], 'runeCore', [0, 45, 0], null, { shade: false });
      // Twin hovering jagged war-blades
      for (const sign of [-1, 1]) {
        const side = sign > 0 ? 'left' : 'right';
        b.box('fury_blade_' + side, 'floater_' + side, [sign * 9.8, 16.0, 0], [1.6, 8.4, 3.0], 'ironLight', [0, 0, -sign * 16]);
        b.box('fury_blade_edge_' + side, 'floater_' + side, [sign * 9.8, 16.0, -1.3], [1.2, 7.2, 1.4], 'runeGlow', [0, 0, -sign * 16], null, { shade: false });
      }
    }

    const stats = b.buildAndTexture(id);

    // === SHARED GECKOLIB ANIMATIONS ===
    // 1. Emerge (0.75s = 15 ticks): heavy stone slab bursts out of the floor and settles!
    b.addAnimation('emerge', 0.75, false, {
      tomb_root: {
        position: [
          { t: 0.0, v: [0, -26, 0] },
          { t: 0.45, v: [0, 2.5, 0], easing: 'easeOutBack' },
          { t: 0.75, v: [0, 0, 0], easing: 'easeOutBounce' }
        ],
        rotation: [
          { t: 0.0, v: [12, 0, -8] },
          { t: 0.45, v: [-5, 0, 4], easing: 'easeOutQuad' },
          { t: 0.75, v: [0, 0, 0], easing: 'easeOutSine' }
        ]
      },
      floater_left: {
        scale: [
          { t: 0.0, v: [0.1, 0.1, 0.1] },
          { t: 0.65, v: [1, 1, 1], easing: 'easeOutBack' }
        ]
      },
      floater_right: {
        scale: [
          { t: 0.0, v: [0.1, 0.1, 0.1] },
          { t: 0.65, v: [1, 1, 1], easing: 'easeOutBack' }
        ]
      }
    });

    // 2. Idle (2.4s loop): levitating arcane core & orbiting side floaters
    b.addAnimation('idle', 2.4, true, {
      rune_core: {
        scale: [
          { t: 0.0, v: [1, 1, 1] },
          { t: 1.2, v: [1.06, 1.06, 1.06], easing: 'easeInOutSine' },
          { t: 2.4, v: [1, 1, 1], easing: 'easeInOutSine' }
        ]
      },
      crest: {
        position: [
          { t: 0.0, v: [0, 0, 0] },
          { t: 1.2, v: [0, 2.0, 0], easing: 'easeInOutSine' },
          { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
        ],
        rotation: [
          { t: 0.0, v: [0, 0, 0] },
          { t: 2.4, v: [0, 360, 0] }
        ]
      },
      floater_left: {
        position: [
          { t: 0.0, v: [0, 0, 0] },
          { t: 1.2, v: [0.8, 2.6, 0], easing: 'easeInOutSine' },
          { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
        ],
        rotation: [
          { t: 0.0, v: [0, 0, 0] },
          { t: 1.2, v: [8, 18, -6], easing: 'easeInOutSine' },
          { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
        ]
      },
      floater_right: {
        position: [
          { t: 0.0, v: [0, 2.6, 0] },
          { t: 1.2, v: [-0.8, 0, 0], easing: 'easeInOutSine' },
          { t: 2.4, v: [0, 2.6, 0], easing: 'easeInOutSine' }
        ],
        rotation: [
          { t: 0.0, v: [0, 0, 0] },
          { t: 1.2, v: [-8, -18, 6], easing: 'easeInOutSine' },
          { t: 2.4, v: [0, 0, 0], easing: 'easeInOutSine' }
        ]
      }
    });

    // 3. Hurt (0.35s): sharp impact shudder when struck by player
    b.addAnimation('hurt', 0.35, false, {
      slab: {
        rotation: [
          { t: 0.0, v: [0, 0, 0] },
          { t: 0.08, v: [9, 0, -7], easing: 'easeOutExpo' },
          { t: 0.20, v: [-5, 0, 5], easing: 'easeInOutQuad' },
          { t: 0.35, v: [0, 0, 0], easing: 'easeOutSine' }
        ]
      },
      floater_left: {
        position: [
          { t: 0.0, v: [0, 0, 0] },
          { t: 0.10, v: [2.2, 1.5, 0], easing: 'easeOutExpo' },
          { t: 0.35, v: [0, 0, 0], easing: 'easeOutQuad' }
        ]
      },
      floater_right: {
        position: [
          { t: 0.0, v: [0, 0, 0] },
          { t: 0.10, v: [-2.2, 1.5, 0], easing: 'easeOutExpo' },
          { t: 0.35, v: [0, 0, 0], easing: 'easeOutQuad' }
        ]
      }
    });

    Modes.options.edit.select();
    frameCamera([34, 26, -42], [0, 15, 0]);
    globalThis.ZombossLastBuild = { name: id, stats };
  }

  globalThis.buildZombossTombstone = buildTombstone;
})();
