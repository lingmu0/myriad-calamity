(() => {
  const { setupGeckoProject, createBuilder, frameCamera } = globalThis.ZombossBB;

  setupGeckoProject('Mutant Arrow', 'mutant_arrow', 256);

  const palette = {
    boneShaft:   { color: [218, 210, 186], noise: 5, edge: 14, kind: 'stone' },
    ironBlade:   { color: [152, 164, 178], noise: 4, edge: 20, kind: 'steel' },
    ironDark:    { color: [48, 54, 64],    noise: 4, edge: 16, kind: 'steel' },
    fletchRed:   { color: [148, 38, 46],   noise: 5, edge: 12, kind: 'rv' },
    soulGlow:    { color: [88, 232, 246],  noise: 2, edge: 0,  kind: 'glow' }
  };

  // Heavy ossuary bone spear bolt, front tip facing -Z
  const b = createBuilder(palette, 256, 2.0);
  b.group('arrow_root', [0, 0, 0]);
  b.box('shaft', 'arrow_root', [0, 0, 0], [1.6, 1.6, 22.0], 'boneShaft');
  b.box('collar_front', 'arrow_root', [0, 0, -9.5], [2.4, 2.4, 2.0], 'ironDark');
  b.box('rune_ring', 'arrow_root', [0, 0, -7.2], [2.2, 2.2, 1.6], 'soulGlow', [0, 0, 45], null, { shade: false });
  b.box('broadhead_h', 'arrow_root', [0, 0, -12.6], [4.6, 1.0, 5.2], 'ironBlade');
  b.box('broadhead_v', 'arrow_root', [0, 0, -12.6], [1.0, 4.6, 5.2], 'ironBlade');
  b.box('tip_point', 'arrow_root', [0, 0, -15.4], [1.8, 1.8, 2.6], 'ironBlade');
  b.box('fletch_h', 'arrow_root', [0, 0, 9.2], [5.4, 0.8, 4.8], 'fletchRed');
  b.box('fletch_v', 'arrow_root', [0, 0, 9.2], [0.8, 5.4, 4.8], 'fletchRed');
  b.box('nock_cap', 'arrow_root', [0, 0, 11.4], [2.0, 2.0, 1.2], 'ironDark');

  const stats = b.buildAndTexture('mutant_arrow');

  b.addAnimation('spin', 0.6, true, {
    arrow_root: {
      rotation: [
        { t: 0.0, v: [0, 0, 0] },
        { t: 0.6, v: [0, 0, 360] }
      ]
    }
  });

  Modes.options.edit.select();
  frameCamera([24, 16, -28], [0, 0, 0]);
  globalThis.ZombossLastBuild = { name: 'mutant_arrow', stats };
})();
