(() => {
  const { setupGeckoProject, createBuilder, frameCamera } = globalThis.ZombossBB;

  setupGeckoProject('Mutant Skeleton Parts', 'mutant_skeleton_parts', 256);

  const palette = {
    boneIvory:    { color: [230, 232, 235], noise: 5, edge: 14, kind: 'stone' },
    boneAged:     { color: [174, 178, 182], noise: 6, edge: 14, kind: 'stone' },
    boneShadow:   { color: [110, 114, 120], noise: 5, edge: 12, kind: 'stone' },
    ironDark:     { color: [42, 46, 54],    noise: 5, edge: 18, kind: 'steel' },
    ironEdge:     { color: [88, 96, 110],   noise: 4, edge: 20, kind: 'steel' },
    eyeCyan:      { color: [88, 232, 246],  noise: 2, edge: 0,  kind: 'glow' },
    socketVoid:   { color: [18, 20, 26],    noise: 2, edge: 4,  kind: 'steel' }
  };

  // Six independent 3D bone-fragment bones centered at [0, 0, 0] for BodyPartRenderer
  const b = createBuilder(palette, 256, 2.0);

  // 1. Pelvis
  b.group('pelvis', [0, 0, 0]);
  b.box('pelvis_center', 'pelvis', [0, 0, 0], [11.0, 5.2, 7.2], 'boneAged');
  b.box('pelvis_crest_l', 'pelvis', [5.6, 1.4, -0.4], [3.6, 4.4, 8.0], 'boneIvory', [0, 0, -14]);
  b.box('pelvis_crest_r', 'pelvis', [-5.6, 1.4, -0.4], [3.6, 4.4, 8.0], 'boneIvory', [0, 0, 14]);
  b.box('pelvis_band', 'pelvis', [0, 0.8, 0], [12.0, 1.8, 8.0], 'ironDark');

  // 2. Rib
  b.group('rib', [0, 0, 0]);
  b.box('rib_arc_1', 'rib', [0, 0.6, 2.0], [2.4, 2.2, 6.2], 'boneIvory', [0, 14, 0]);
  b.box('rib_arc_2', 'rib', [-2.2, 0.2, -2.0], [2.2, 2.0, 6.0], 'boneAged', [0, -28, 0]);
  b.box('rib_tip', 'rib', [-4.2, -0.2, -5.0], [1.6, 1.6, 2.8], 'boneIvory', [0, -48, 0]);

  // 3. Skull
  b.group('skull', [0, 0, 0]);
  b.box('skull_cranium', 'skull', [0, 1.0, 0], [9.6, 8.8, 9.8], 'boneIvory');
  b.box('skull_brow', 'skull', [0, 3.0, -5.0], [10.4, 2.2, 1.8], 'boneAged');
  b.box('skull_socket_l', 'skull', [2.4, 1.2, -4.9], [2.6, 2.4, 1.2], 'socketVoid');
  b.box('skull_socket_r', 'skull', [-2.4, 1.2, -4.9], [2.6, 2.4, 1.2], 'socketVoid');
  b.box('skull_eye_l', 'skull', [2.4, 1.2, -5.3], [1.2, 1.2, 0.7], 'eyeCyan', [0, 0, 0], null, { shade: false });
  b.box('skull_eye_r', 'skull', [-2.4, 1.2, -5.3], [1.2, 1.2, 0.7], 'eyeCyan', [0, 0, 0], null, { shade: false });
  b.box('skull_horn_l', 'skull', [5.6, 5.2, -1.6], [2.2, 5.2, 2.2], 'boneShadow', [-16, 0, -26]);
  b.box('skull_horn_r', 'skull', [-5.6, 5.2, -1.6], [2.2, 5.2, 2.2], 'boneShadow', [-16, 0, 26]);
  b.box('skull_jaw', 'skull', [0, -3.2, -1.2], [7.2, 2.4, 6.4], 'boneAged');

  // 4. Limb
  b.group('limb', [0, 0, 0]);
  b.box('limb_shaft', 'limb', [0, 0, 0], [3.2, 14.0, 3.2], 'boneIvory');
  b.box('limb_knob_top', 'limb', [0, 7.0, 0], [4.6, 2.8, 4.4], 'boneAged');
  b.box('limb_knob_bot', 'limb', [0, -7.0, 0], [4.6, 2.8, 4.4], 'boneAged');
  b.box('limb_ring', 'limb', [0, 1.2, 0], [4.2, 2.2, 4.2], 'ironDark');

  // 5. Shoulder Pad
  b.group('shoulder_pad', [0, 0, 0]);
  b.box('pad_plate', 'shoulder_pad', [0, 0, 0], [9.4, 4.2, 10.6], 'ironDark');
  b.box('pad_trim', 'shoulder_pad', [0, 2.0, 0], [8.0, 1.4, 9.2], 'ironEdge');
  b.box('pad_spike_1', 'shoulder_pad', [2.2, 4.6, -2.0], [2.0, 5.6, 2.0], 'boneIvory', [-14, 0, -18]);
  b.box('pad_spike_2', 'shoulder_pad', [-1.8, 4.2, 2.2], [1.8, 4.8, 1.8], 'boneAged', [14, 0, 12]);

  // 6. Spine
  b.group('spine', [0, 0, 0]);
  b.box('spine_core', 'spine', [0, 0, 0], [4.0, 11.0, 4.4], 'boneAged');
  b.box('spine_fin_1', 'spine', [0, 3.2, 3.0], [2.0, 2.4, 3.4], 'boneIvory', [-18, 0, 0]);
  b.box('spine_fin_2', 'spine', [0, -0.4, 3.0], [2.0, 2.4, 3.4], 'boneIvory', [-18, 0, 0]);
  b.box('spine_fin_3', 'spine', [0, -3.8, 3.0], [2.0, 2.4, 3.4], 'boneIvory', [-18, 0, 0]);

  const stats = b.buildAndTexture('mutant_skeleton_parts');

  b.addAnimation('rest', 1.0, true, {
    skull: { rotation: [{ t: 0.0, v: [0, 0, 0] }, { t: 1.0, v: [0, 0, 0] }] }
  });

  Modes.options.edit.select();
  frameCamera([24, 18, -28], [0, 0, 0]);
  globalThis.ZombossLastBuild = { name: 'mutant_skeleton_parts', stats };
})();
