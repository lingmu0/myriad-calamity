(() => {
  const { openOrCreateFreeTab, createMeshBuilder } = globalThis.CelestialMeshBB;
  if (!openOrCreateFreeTab) throw new Error('Load celestial_mesh_lib.js first!');

  const summary = {};

  // =========================================================================
  // PHASE 1 — TRIPEDAL CRACKED LUNAR SPHERE (celestial_champion_p1)
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial Champion P1', 'celestial_champion_p1', 512);
    const b = createMeshBuilder('celestial_champion_p1');

    b.group('root', [0, 0, 0]);
    b.group('body_pivot', [0, 29, 0], 'root');
    b.group('sphere_core', [0, 30.5, 0], 'body_pivot');

    // 1. Inner shadowed moon-rock core boulder (visible inside deep 3D tectonic fracture canyons!)
    b.sphereMesh('core_inner_boulder', 'sphere_core', [0, 30.5, 0], 16.5, 16.0, 16.5, 14, 9, 'lunarDark');

    // 2. Sculpted thick curved cracked tectonic stone plates wrapping the boulder with genuine 3D canyons!
    // Front is -Z (lon = -90), Right +X (lon = 0), Back +Z (lon = +90), Left -X (lon = 180 / -180)
    b.shellPatchMesh('shell_upper_left', 'sphere_core', [0, 30.5, 0], 15.8, 19.3, -162, -76, 14, 78, 5, 4, 'moonRockCracked', 'lunarDark');
    b.shellPatchMesh('shell_upper_right', 'sphere_core', [0, 30.5, 0], 15.8, 19.6, -64, 34, 12, 74, 6, 4, 'moonRockCracked', 'lunarDark');
    // Offset cracked front-center boulder slab right above the front leg (iconic DST reference fissure!)
    b.shellPatchMesh('shell_front_slab', 'sphere_core', [0, 30.5, 0], 15.9, 18.9, -104, -34, 62, 114, 4, 3, 'moonRock', 'lunarDark');
    b.shellPatchMesh('shell_upper_rear', 'sphere_core', [0, 30.5, 0], 15.8, 19.3, 44, 190, 14, 82, 7, 4, 'moonRockCracked', 'lunarDark');
    b.shellPatchMesh('shell_lower_left', 'sphere_core', [0, 30.5, 0], 15.7, 19.0, -172, -108, 84, 152, 4, 4, 'moonRock', 'moonRockDark');
    b.shellPatchMesh('shell_lower_right', 'sphere_core', [0, 30.5, 0], 15.7, 19.0, -24, 68, 80, 152, 5, 4, 'moonRock', 'moonRockDark');
    b.shellPatchMesh('shell_lower_rear', 'sphere_core', [0, 30.5, 0], 15.7, 18.8, 76, 182, 88, 156, 5, 4, 'moonRockDark', 'lunarDark');
    // Split polar cap wedges so top has crisp tectonic crack lines instead of a pole pinch
    b.shellPatchMesh('shell_crown_a', 'sphere_core', [0, 30.5, 0], 15.9, 19.2, -165, -48, 3, 22, 4, 2, 'moonRockLight', 'lunarDark');
    b.shellPatchMesh('shell_crown_b', 'sphere_core', [0, 30.5, 0], 15.9, 19.4, -30, 175, 4, 22, 6, 2, 'moonRockCracked', 'lunarDark');
    // Subtle fractured bottom boulder cap
    b.shellPatchMesh('shell_bottom_cap', 'sphere_core', [0, 30.5, 0], 15.6, 18.2, -180, 180, 154, 176, 8, 2, 'moonRockDark', 'lunarDark');

    // 3. Three Radial Splayed Kite-Shield Legs (0 deg front, +120 deg back-right, -120 deg back-left)
    function buildKiteShieldLeg(idx, angleDeg) {
      const anchorName = 'leg_anchor_' + idx;
      const legName = 'leg_' + idx;
      b.group(anchorName, [0, 28, 0], 'body_pivot', [0, angleDeg, 0]);
      // Wide splayed tripod pivot so side legs flare dramatically outward past the sphere (exact Reference 1 silhouette!)
      const P = [0, 27.5, -18.6];
      b.group(legName, P, anchorName);

      // A. Primary 3D Sculpted Kite-Shield Blade (wide athletic shoulders tapering to razor tip touching Y=0!)
      const shieldVerts = [
        // Front face perimeter & chiseled center spine ridge (local coords relative to P = [0, 27.5, -18.6])
        [0,    6.6,  1.2],   // 0: top crown peak
        [-4.0, 5.2, -0.2],   // 1: upper-left shoulder notch
        [ 4.0, 5.2, -0.2],   // 2: upper-right shoulder notch
        [-9.8, 0.8, -2.4],   // 3: left wide shoulder corner
        [ 9.8, 0.8, -2.4],   // 4: right wide shoulder corner
        [ 0,   0.4, -4.6],   // 5: center chest apex (under diamond boss)
        [-8.4,-5.4, -3.4],   // 6: left blade hip
        [ 8.4,-5.4, -3.4],   // 7: right blade hip
        [ 0,  -6.0, -5.2],   // 8: center mid-blade spine
        [-5.0,-16.0,-4.8],   // 9: left lower blade taper
        [ 5.0,-16.0,-4.8],   // 10: right lower blade taper
        [ 0,  -16.4,-6.1],   // 11: center lower spine
        [ 0,  -27.5,-6.6],   // 12: RAZOR POINTED FOOT TIP (World Y=0, Z=-25.2!)

        // Back fluted wedge spine (sweeping cleanly back into the sphere!)
        [ 0,   5.8,  7.4],   // 13: top-back socket into sphere
        [-7.2, 0.2,  3.8],   // 14: back-left shoulder wing
        [ 7.2, 0.2,  3.8],   // 15: back-right shoulder wing
        [-6.0,-5.8,  4.4],   // 16: back-left hip rib
        [ 6.0,-5.8,  4.4],   // 17: back-right hip rib
        [ 0,  -6.4,  9.8],   // 18: deep inner back keel attaching to lower sphere
        [-3.4,-16.2, 1.4],   // 19: back-left lower rib
        [ 3.4,-16.2, 1.4],   // 20: back-right lower rib
        [ 0,  -16.6, 4.8],   // 21: back lower keel
        [ 0,  -27.1,-3.8]    // 22: back thickness right behind razor tip
      ];

      // Consistent top-to-bottom UVs on all fluted faces so stone ribs ALWAYS run vertically!
      const vQuad = [[0, 0], [1, 0], [1, 1], [0, 1]];
      const shieldFaces = [
        // Front Upper Shoulder Armor (moonRock / moonRockLight)
        { verts: [0, 1, 5], outward: [-0.3, 0.3, -1], mat: 'moonRockLight' },
        { verts: [0, 5, 2], outward: [ 0.3, 0.3, -1], mat: 'moonRockLight' },
        { verts: [1, 3, 5], outward: [-0.4, 0.1, -1], mat: 'moonRock' },
        { verts: [2, 5, 4], outward: [ 0.4, 0.1, -1], mat: 'moonRock' },
        // Front Carved Rune Blade Faces (symmetrical glowing pale turquoise-mint runes!)
        { verts: [3, 6, 8, 5], outward: [-0.4, 0, -1], mat: 'shieldRune', uvs: [[0.04, 0.08], [0.08, 0.36], [0.50, 0.36], [0.50, 0.08]] },
        { verts: [5, 8, 7, 4], outward: [ 0.4, 0, -1], mat: 'shieldRune', uvs: [[0.50, 0.08], [0.50, 0.36], [0.92, 0.36], [0.96, 0.08]] },
        { verts: [6, 9, 11, 8], outward: [-0.4, -0.1, -1], mat: 'shieldRune', uvs: [[0.10, 0.36], [0.22, 0.72], [0.50, 0.72], [0.50, 0.36]] },
        { verts: [8, 11, 10, 7], outward: [ 0.4, -0.1, -1], mat: 'shieldRune', uvs: [[0.50, 0.36], [0.50, 0.72], [0.78, 0.72], [0.90, 0.36]] },
        { verts: [9, 12, 11], outward: [-0.35, -0.2, -1], mat: 'shieldRune', uvs: [[0.22, 0.72], [0.50, 0.98], [0.50, 0.72]] },
        { verts: [11, 12, 10], outward: [ 0.35, -0.2, -1], mat: 'shieldRune', uvs: [[0.50, 0.72], [0.50, 0.98], [0.78, 0.72]] },

        // Beveled Perimeter Side Chamfers (vertical fluted stone ribs!)
        { verts: [0, 13, 14, 1], outward: [-0.5, 0.8, 0.2], mat: 'moonRockDark' },
        { verts: [0, 2, 15, 13], outward: [ 0.5, 0.8, 0.2], mat: 'moonRockDark' },
        { verts: [1, 14, 3], outward: [-0.9, 0.4, -0.1], mat: 'moonRockLight' },
        { verts: [2, 4, 15], outward: [ 0.9, 0.4, -0.1], mat: 'moonRockLight' },
        { verts: [3, 14, 16, 6], outward: [-1, 0, -0.2], mat: 'shieldFlute', uvs: vQuad },
        { verts: [15, 4, 7, 17], outward: [ 1, 0, -0.2], mat: 'shieldFlute', uvs: vQuad },
        { verts: [6, 16, 19, 9], outward: [-1, -0.2, -0.1], mat: 'shieldFlute', uvs: vQuad },
        { verts: [17, 7, 10, 20], outward: [ 1, -0.2, -0.1], mat: 'shieldFlute', uvs: vQuad },
        { verts: [9, 19, 22, 12], outward: [-0.9, -0.3, -0.1], mat: 'shieldFlute', uvs: vQuad },
        { verts: [20, 10, 12, 22], outward: [ 0.9, -0.3, -0.1], mat: 'shieldFlute', uvs: vQuad },

        // Deep Fluted Dark Stone Underside Wedge (vertical grooves visible on side legs!)
        { verts: [14, 13, 18, 16], outward: [-0.5, 0.1, 0.85], mat: 'shieldFlute', uvs: vQuad },
        { verts: [13, 15, 17, 18], outward: [ 0.5, 0.1, 0.85], mat: 'shieldFlute', uvs: vQuad },
        { verts: [16, 18, 21, 19], outward: [-0.5, -0.2, 0.85], mat: 'shieldFlute', uvs: vQuad },
        { verts: [18, 17, 20, 21], outward: [ 0.5, -0.2, 0.85], mat: 'shieldFlute', uvs: vQuad },
        { verts: [19, 21, 22], outward: [-0.4, -0.3, 0.85], mat: 'shieldFlute', uvs: [[0, 0], [1, 0], [0.5, 1]] },
        { verts: [21, 20, 22], outward: [ 0.4, -0.3, 0.85], mat: 'shieldFlute', uvs: [[0, 0], [1, 0], [0.5, 1]] }
      ];
      b.buildMesh('shield_body_' + idx, legName, P, shieldVerts, shieldFaces);

      // B. Sculpted 3D Raised Central Diamond Medallion (exact DST emblem!)
      const dmVerts = [
        [0,    4.4, -3.5],  // 0 top
        [-3.4,-0.4, -4.0],  // 1 left
        [0,   -5.4, -4.6],  // 2 bot
        [ 3.4,-0.4, -4.0],  // 3 right
        [0,    3.6, -5.2],  // 4 top raised
        [-2.7,-0.4, -5.5],  // 5 left raised
        [0,   -4.6, -6.1],  // 6 bot raised
        [ 2.7,-0.4, -5.5],  // 7 right raised
        [0,    2.1, -5.1],  // 8
        [-1.5,-0.4, -5.3],  // 9
        [0,   -3.1, -5.7],  // 10
        [ 1.5,-0.4, -5.3],  // 11
        [0,   -0.4, -6.4]   // 12 center boss
      ];
      const dmFaces = [
        { verts: [0, 1, 5, 4], outward: [-0.5, 0.4, -0.8], mat: 'moonRockLight' },
        { verts: [1, 2, 6, 5], outward: [-0.5,-0.4, -0.8], mat: 'moonRock' },
        { verts: [2, 3, 7, 6], outward: [ 0.5,-0.4, -0.8], mat: 'moonRock' },
        { verts: [3, 0, 4, 7], outward: [ 0.5, 0.4, -0.8], mat: 'moonRockLight' },
        { verts: [4, 5, 9, 8], outward: [-0.2, 0.2, -1], mat: 'lunarDark' },
        { verts: [5, 6, 10, 9], outward: [-0.2,-0.2, -1], mat: 'lunarDark' },
        { verts: [6, 7, 11, 10], outward: [ 0.2,-0.2, -1], mat: 'lunarDark' },
        { verts: [7, 4, 8, 11], outward: [ 0.2, 0.2, -1], mat: 'lunarDark' },
        { verts: [8, 9, 12], outward: [-0.3, 0.3, -1], mat: 'moonRockLight' },
        { verts: [9, 10, 12], outward: [-0.3,-0.3, -1], mat: 'moonRock' },
        { verts: [10, 11, 12], outward: [ 0.3,-0.3, -1], mat: 'moonRock' },
        { verts: [11, 8, 12], outward: [ 0.3, 0.3, -1], mat: 'moonRockLight' }
      ];
      b.buildMesh('shield_diamond_' + idx, legName, P, dmVerts, dmFaces);

      // C. Flush Carved Radiating Bevel Ribs lying cleanly along the upper shield shoulder armor!
      const ribTargets = [
        [ 0,    33.6, -18.0], // up-center crown crest
        [-8.6,  28.2, -21.0], // left shoulder
        [ 8.6,  28.2, -21.0], // right shoulder
        [-7.2,  22.8, -22.0], // left hip
        [ 7.2,  22.8, -22.0], // right hip
        [-3.6,  32.2, -19.0], // upper-left notch
        [ 3.6,  32.2, -19.0]  // upper-right notch
      ];
      const hub = [0, 27.2, -23.0];
      ribTargets.forEach((tgt, ri) => {
        b.loftSpireMesh('shield_rib_' + idx + '_' + ri, legName, P, [
          { p: hub, rx: 0.78, rz: 0.42 },
          { p: [(hub[0] + tgt[0]) * 0.5, (hub[1] + tgt[1]) * 0.5, (hub[2] + tgt[2]) * 0.5 - 0.15], rx: 0.68, rz: 0.38 },
          { p: tgt, rx: 0.45, rz: 0.32 }
        ], 4, 'moonRockLight', 'moonRock');
      });

      // D. Top notched shoulder crest cap (clean stepped silhouette at the upper rim)
      b.loftSpireMesh('shield_crown_cap_' + idx, legName, P, [
        { p: [-4.6, 32.0, -18.8], rx: 1.05, rz: 1.25 },
        { p: [ 0.0, 34.4, -17.5], rx: 1.45, rz: 1.55 },
        { p: [ 4.6, 32.0, -18.8], rx: 1.05, rz: 1.25 }
      ], 4, 'moonRockLight', 'moonRock');
    }

    buildKiteShieldLeg(0, 0);
    buildKiteShieldLeg(1, 120);
    buildKiteShieldLeg(2, -120);

    // 4. Phase 1 Animations (all 9 canonical gameplay clips)
    b.addAnimation('idle', 2.4, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, -1.2, 0] }, { t: 2.4, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 6, 0] }, { t: 2.4, v: [0, 0, 0] }]
      },
      sphere_core: {
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [4, 10, -3] }, { t: 2.4, v: [0, 0, 0] }]
      },
      leg_0: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [4, 0, 0] }, { t: 2.4, v: [0, 0, 0] }] }
    });
    b.addAnimation('walk', 1.2, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [0, 2.2, 0] }, { t: 0.6, v: [0, 0, 0] }, { t: 0.9, v: [0, 2.2, 0] }, { t: 1.2, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [0, 12, 0] }, { t: 1.2, v: [0, 0, 0] }]
      },
      leg_0: { rotation: [{ t: 0, v: [-12, 0, 0] }, { t: 0.4, v: [16, 0, 0] }, { t: 0.8, v: [-4, 0, 0] }, { t: 1.2, v: [-12, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [12, 0, 0] }, { t: 0.4, v: [-12, 0, 0] }, { t: 0.8, v: [16, 0, 0] }, { t: 1.2, v: [12, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [4, 0, 0] }, { t: 0.4, v: [14, 0, 0] }, { t: 0.8, v: [-14, 0, 0] }, { t: 1.2, v: [4, 0, 0] }] }
    });
    b.addAnimation('roll_windup', 0.9, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.9, v: [0, -14, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.9, v: [-58, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.9, v: [-58, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.9, v: [-58, 0, 0] }] }
    });
    b.addAnimation('roll', 0.6, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, -14, 0] }, { t: 0.6, v: [0, -14, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.6, v: [360, 0, 0] }]
      },
      leg_0: { rotation: [{ t: 0, v: [-58, 0, 0] }, { t: 0.6, v: [-58, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-58, 0, 0] }, { t: 0.6, v: [-58, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-58, 0, 0] }, { t: 0.6, v: [-58, 0, 0] }] }
    });
    b.addAnimation('roll_slam', 0.8, false, {
      body_pivot: {
        position: [{ t: 0, v: [0, 8, 0] }, { t: 0.25, v: [0, -5, 0] }, { t: 0.8, v: [0, 0, 0] }]
      },
      leg_0: { rotation: [{ t: 0, v: [-40, 0, 0] }, { t: 0.25, v: [24, 0, 0] }, { t: 0.8, v: [0, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-40, 0, 0] }, { t: 0.25, v: [24, 0, 0] }, { t: 0.8, v: [0, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-40, 0, 0] }, { t: 0.25, v: [24, 0, 0] }, { t: 0.8, v: [0, 0, 0] }] }
    });
    b.addAnimation('tantrum', 1.4, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [0, 12, 0] }, { t: 0.6, v: [0, -3.5, 0] }, { t: 1.0, v: [0, 10, 0] }, { t: 1.4, v: [0, 0, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.7, v: [0, 120, 0] }, { t: 1.4, v: [0, 240, 0] }]
      },
      leg_0: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [28, 0, 0] }, { t: 0.6, v: [-12, 0, 0] }, { t: 1.4, v: [0, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [28, 0, 0] }, { t: 0.6, v: [-12, 0, 0] }, { t: 1.4, v: [0, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [28, 0, 0] }, { t: 0.6, v: [-12, 0, 0] }, { t: 1.4, v: [0, 0, 0] }] }
    });
    b.addAnimation('shield', 1.6, true, {
      body_pivot: { position: [{ t: 0, v: [0, -8, 0] }, { t: 0.8, v: [0, -9.5, 0] }, { t: 1.6, v: [0, -8, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-36, 0, 0] }, { t: 0.8, v: [-40, 0, 0] }, { t: 1.6, v: [-36, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-36, 0, 0] }, { t: 0.8, v: [-40, 0, 0] }, { t: 1.6, v: [-36, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-36, 0, 0] }, { t: 0.8, v: [-40, 0, 0] }, { t: 1.6, v: [-36, 0, 0] }] }
    });
    b.addAnimation('spawn', 1.8, false, {
      body_pivot: { position: [{ t: 0, v: [0, -40, 0] }, { t: 1.1, v: [0, 5, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      leg_0: { rotation: [{ t: 0, v: [-55, 0, 0] }, { t: 1.1, v: [18, 0, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [-55, 0, 0] }, { t: 1.1, v: [18, 0, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [-55, 0, 0] }, { t: 1.1, v: [18, 0, 0] }, { t: 1.8, v: [0, 0, 0] }] }
    });
    b.addAnimation('phase_break', 1.4, false, {
      body_pivot: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 0.7, v: [0, 8, 0] }, { t: 1.4, v: [0, 14, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [8, 22, -8] }, { t: 0.7, v: [-10, -25, 10] }, { t: 1.4, v: [0, 0, 0] }]
      },
      leg_0: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.4, v: [42, 0, 0] }] },
      leg_1: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.4, v: [42, 0, 0] }] },
      leg_2: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.4, v: [42, 0, 0] }] }
    });

    summary.p1 = b.saveBbAndTexture('celestial_champion_p1');
  }

  // =========================================================================
  // PHASE 2 — CRACKED-SHELL ORBITING LUNAR CORE (celestial_champion_p2)
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial Champion P2', 'celestial_champion_p2', 512);
    const b = createMeshBuilder('celestial_champion_p2');

    b.group('root', [0, 0, 0]);
    b.group('body_pivot', [0, 35, 0], 'root');
    b.group('core_orb', [0, 35, 0], 'body_pivot');
    b.group('shell_cage', [0, 35, 0], 'body_pivot');
    b.group('head_collar', [0, 52, 0], 'body_pivot');
    b.group('blade_center', [0, 22, 0], 'body_pivot');
    b.group('blade_left', [-19.5, 29, 0], 'body_pivot');
    b.group('blade_right', [19.5, 29, 0], 'body_pivot');

    // 1. Radiant Incandescent Lunar Energy Core (enlarged brilliant ice-white core + soft cyan mist aura)
    b.sphereMesh('core_white', 'core_orb', [0, 35, 0], 12.6, 13.0, 12.6, 14, 9, 'lunarCoreWhite', { shade: false });
    b.sphereMesh('core_halo', 'core_orb', [0, 35, 0], 13.9, 14.3, 13.9, 14, 9, 'lunarCoreCyan', { shade: false });

    // 2. Shattered Hollow Curved Moon-Rock Shell Cage (wide-open front aperture exposing the blazing core!)
    // Front is lon = -90, Right = 0, Left = -180/180, Back = +90
    b.shellPatchMesh('cage_brow_left', 'shell_cage', [0, 35, 0], 15.1, 18.7, -172, -104, 18, 60, 4, 3, 'moonRockCracked', 'moonRockDark');
    b.shellPatchMesh('cage_brow_right', 'shell_cage', [0, 35, 0], 15.1, 18.7, -76, -8, 18, 60, 4, 3, 'moonRockCracked', 'moonRockDark');
    // Massive thick curved cheek/flank armor plates framing the glowing core!
    b.shellPatchMesh('cage_cheek_left', 'shell_cage', [0, 35, 0], 15.2, 19.3, -206, -128, 56, 134, 5, 4, 'moonRockCracked', 'moonRockDark');
    b.shellPatchMesh('cage_cheek_right', 'shell_cage', [0, 35, 0], 15.2, 19.3, -52, 26, 56, 134, 5, 4, 'moonRockCracked', 'moonRockDark');
    // Lower cradle bowl beneath the core
    b.shellPatchMesh('cage_lower_bowl', 'shell_cage', [0, 35, 0], 15.0, 18.5, -148, -32, 126, 166, 6, 3, 'moonRock', 'moonRockDark');
    // Rear broken dome plates (with jagged glowing gaps between them)
    b.shellPatchMesh('cage_rear_upper', 'shell_cage', [0, 35, 0], 15.1, 18.6, 34, 146, 20, 72, 6, 3, 'moonRockCracked', 'moonRockDark');
    b.shellPatchMesh('cage_rear_lower_l', 'shell_cage', [0, 35, 0], 15.1, 18.6, 96, 152, 82, 148, 4, 3, 'moonRock', 'moonRockDark');
    b.shellPatchMesh('cage_rear_lower_r', 'shell_cage', [0, 35, 0], 15.1, 18.6, 28, 84, 82, 148, 4, 3, 'moonRock', 'moonRockDark');

    // Iconic Lower-Front Upward-Pointing Jagged Stone Prow (tucked seamlessly into lower bowl!)
    const prowO = [0, 22, -15.5];
    b.loftSpireMesh('cage_front_prow', 'shell_cage', prowO, [
      { p: [0, 17.6, -12.8], rx: 6.2, rz: 2.5 },
      { p: [0, 22.4, -16.4], rx: 4.8, rz: 2.3 },
      { p: [0, 27.4, -17.0], rx: 2.2, rz: 1.5 },
      { p: [0, 31.2, -16.2], rx: 0, rz: 0 }
    ], 4, 'moonRockCracked', 'moonRockLight');
    // Jagged upper-left & upper-right overhanging fractured teeth hugging the dome curve
    for (const s of [-1, 1]) {
      b.loftSpireMesh('cage_brow_tooth_' + (s < 0 ? 'l' : 'r'), 'shell_cage', [0, 35, 0], [
        { p: [s * 7.8, 47.4, -13.0], rx: 3.1, rz: 1.8 },
        { p: [s * 5.6, 43.2, -15.4], rx: 2.0, rz: 1.4 },
        { p: [s * 4.2, 40.0, -16.0], rx: 0, rz: 0 }
      ], 4, 'moonRock', 'moonRockDark');

      // Twin Upward-Sweeping V-Shaped Moonglass Shoulder Crests right under the keyhole neck!
      b.loftSpireMesh('shoulder_moonglass_crest_' + (s < 0 ? 'l' : 'r'), 'shell_cage', [0, 35, 0], [
        { p: [s * 6.8, 51.0, -3.5], rx: 2.6, rz: 2.4 },
        { p: [s * 12.2, 50.6, -1.5], rx: 3.1, rz: 2.7 },
        { p: [s * 16.5, 53.5, -0.5], rx: 2.2, rz: 1.9 },
        { p: [s * 20.4, 57.6, 0.0], rx: 0, rz: 0 }
      ], 5, 'moonglass', 'moonglassBright');
    }

    // 3. Sculpted Top Keyhole Head Finial (head_collar) — SEAMLESS chess-piece silhouette with TRUE HOLLOW DIAMOND HOLE!
    const HO = [0, 52, 0];
    // Flared sculpted stone pedestal base + downward front V-beak (blends seamlessly into keyhole waist!)
    b.loftSpireMesh('keyhole_pedestal', 'head_collar', HO, [
      { p: [0, 50.8, 0], rx: 7.8, rz: 5.5 },
      { p: [0, 53.6, 0], rx: 8.1, rz: 5.8 },
      { p: [0, 56.2, 0], rx: 5.9, rz: 4.5 },
      { p: [0, 59.2, 0], rx: 5.2, rz: 3.7 }
    ], 8, 'moonRockCracked', 'moonRock');
    b.loftSpireMesh('keyhole_front_beak', 'head_collar', HO, [
      { p: [0, 55.0, -4.6], rx: 4.3, rz: 1.8 },
      { p: [0, 51.4, -6.2], rx: 2.5, rz: 1.5 },
      { p: [0, 48.2, -6.6], rx: 0, rz: 0 }
    ], 4, 'moonRockLight', 'moonRock');

    // TRUE HOLLOW ROUNDED KEYHOLE RING with SEE-THROUGH DIAMOND APERTURE (seamless broad waist fusing into pedestal!)
    const cy = 65.0; // World Y of keyhole center -> local Y = 13.0
    const ringOuter = [
      [ 0.0,  7.4], // 0: 12 o'clock top
      [ 5.4,  5.6], // 1: upper-right
      [ 7.6,  0.6], // 2: right
      [ 5.4, -4.2], // 3: lower-right waist
      [ 5.0, -7.8], // 4: right pedestal blend
      [-5.0, -7.8], // 5: left pedestal blend
      [-5.4, -4.2], // 6: lower-left waist
      [-7.6,  0.6], // 7: left
      [-5.4,  5.6]  // 8: upper-left
    ];
    // Crisp 4-point hollow diamond hole mapped cleanly around the 9 outer segments!
    const ringInner = [
      [ 0.0,  3.8], // 0: top apex
      [ 1.6,  1.9], // 1: upper-right edge
      [ 3.2,  0.0], // 2: right apex
      [ 1.6, -1.9], // 3: lower-right edge
      [ 0.5, -3.3], // 4: bottom-right near apex
      [-0.5, -3.3], // 5: bottom-left near apex
      [-1.6, -1.9], // 6: lower-left edge
      [-3.2,  0.0], // 7: left apex
      [-1.6,  1.9]  // 8: upper-left edge
    ];
    const nKH = ringOuter.length;
    const khVerts = [];
    const zF = -3.5, zB = 3.5, zFIn = -2.8, zBIn = 2.8;
    const localCy = cy - HO[1];
    for (let i = 0; i < nKH; i++) khVerts.push([ringOuter[i][0], localCy + ringOuter[i][1], zF]);
    for (let i = 0; i < nKH; i++) khVerts.push([ringInner[i][0], localCy + ringInner[i][1], zFIn]);
    for (let i = 0; i < nKH; i++) khVerts.push([ringOuter[i][0], localCy + ringOuter[i][1], zB]);
    for (let i = 0; i < nKH; i++) khVerts.push([ringInner[i][0], localCy + ringInner[i][1], zBIn]);

    const khFaces = [];
    for (let i = 0; i < nKH; i++) {
      const ni = (i + 1) % nKH;
      const fo0 = i, fo1 = ni, fi0 = nKH + i, fi1 = nKH + ni;
      const bo0 = nKH * 2 + i, bo1 = nKH * 2 + ni, bi0 = nKH * 3 + i, bi1 = nKH * 3 + ni;
      const mx = (ringOuter[i][0] + ringOuter[ni][0]) * 0.5;
      const my = (ringOuter[i][1] + ringOuter[ni][1]) * 0.5;
      khFaces.push({ verts: [fo0, fo1, fi1, fi0], outward: [0, 0, -1], mat: (i === 0 || i === nKH - 1) ? 'moonRockLight' : 'moonRockCracked' });
      khFaces.push({ verts: [bo0, bi0, bi1, bo1], outward: [0, 0, 1], mat: 'moonRockCracked' });
      khFaces.push({ verts: [fo0, bo0, bo1, fo1], outward: [mx, my, 0], mat: 'moonRock' });
      khFaces.push({ verts: [fi0, fi1, bi1, bi0], outward: [-mx, -my, 0], mat: 'moonRockLight' });
    }
    b.buildMesh('keyhole_hollow_ring', 'head_collar', HO, khVerts, khFaces);

    // Subtle dark sculpted crown ridge right at 12 o'clock on top of the keyhole
    b.loftSpireMesh('keyhole_top_crest', 'head_collar', HO, [
      { p: [0, 72.0, 0], rx: 2.2, rz: 2.8 },
      { p: [0, 74.2, 0], rx: 1.2, rz: 1.8 },
      { p: [0, 75.2, 0], rx: 0, rz: 0 }
    ], 4, 'moonRockLight', 'moonRock');

    // 4 Razor-Sharp 4-Sided Pyramidal Jade-Mint Moonglass Spikes seated directly into the keyhole disk!
    for (const s of [-1, 1]) {
      // Horizontal left & right spikes
      b.loftSpireMesh('head_spike_side_' + (s < 0 ? 'l' : 'r'), 'head_collar', HO, [
        { p: [s * 6.5, cy + 0.4, 0], rx: 2.1, rz: 2.1 },
        { p: [s * 10.2, cy + 0.4, 0], rx: 1.4, rz: 1.4 },
        { p: [s * 14.4, cy + 0.4, 0], rx: 0, rz: 0 }
      ], 4, 'moonglass', 'moonglassBright');

      // Upper diagonal spikes (~26 deg from vertical)
      b.loftSpireMesh('head_spike_top_' + (s < 0 ? 'l' : 'r'), 'head_collar', HO, [
        { p: [s * 3.8, cy + 5.6, 0], rx: 2.0, rz: 2.0 },
        { p: [s * 5.8, cy + 9.2, 0], rx: 1.35, rz: 1.35 },
        { p: [s * 8.2, cy + 13.4, 0], rx: 0, rz: 0 }
      ], 4, 'moonglass', 'moonglassBright');
    }

    // 4. Center Massive Downward Moonglass Stalactite Fang (blade_center -> razor tip at Y=0!)
    const BC = [0, 22, 0];
    b.loftSpireMesh('center_fang_socket', 'blade_center', BC, [
      { p: [0, 24.5, 0], rx: 6.4, rz: 5.6 },
      { p: [0, 21.0, 0], rx: 6.8, rz: 5.8 },
      { p: [0, 18.2, 0], rx: 5.2, rz: 4.6 }
    ], 6, 'moonRockDark', 'moonRock');
    b.loftSpireMesh('center_fang_crystal', 'blade_center', BC, [
      { p: [0, 20.5, 0], rx: 5.4, rz: 4.8 },
      { p: [0, 14.8, 0], rx: 5.1, rz: 4.5 },
      { p: [0, 10.6, 0], rx: 3.6, rz: 3.3 },
      { p: [0,  5.6, 0], rx: 2.1, rz: 1.9 },
      { p: [0,  0.0, 0], rx: 0, rz: 0 }
    ], 6, 'moonglass', 'moonglassBright');
    // Flanking jagged crystal shoulder ridges on center fang
    for (const s of [-1, 1]) {
      b.loftSpireMesh('center_fang_ridge_' + (s < 0 ? 'l' : 'r'), 'blade_center', BC, [
        { p: [s * 3.8, 18.8, -1.2], rx: 1.9, rz: 1.7 },
        { p: [s * 4.4, 13.5, -0.8], rx: 1.4, rz: 1.3 },
        { p: [s * 2.2, 8.2, -0.2], rx: 0, rz: 0 }
      ], 4, 'moonglassBright', 'moonglass');
    }

    // 5. Left & Right Flanking Pauldron + Jagged Moonglass Stalactite Blades (blade_left / blade_right)
    for (const s of [-1, 1]) {
      const bName = s < 0 ? 'blade_left' : 'blade_right';
      const BO = [s * 19.5, 29, 0];
      // Angular dark moon-rock pauldron hood gripping the stalactite
      b.loftSpireMesh('flank_pauldron_' + bName, bName, BO, [
        { p: [s * 18.0, 24.5, 0], rx: 5.4, rz: 5.2 },
        { p: [s * 21.8, 28.5, 0], rx: 5.6, rz: 5.2 },
        { p: [s * 23.6, 34.0, 0], rx: 4.1, rz: 3.8 },
        { p: [s * 24.4, 38.8, 0], rx: 2.1, rz: 2.1 },
        { p: [s * 24.6, 42.6, 0], rx: 0, rz: 0 }
      ], 6, 'moonRockCracked', 'moonRockLight');
      // Inner armored bevel clamp hugging the sphere
      b.loftSpireMesh('flank_clamp_' + bName, bName, BO, [
        { p: [s * 16.5, 26.5, 0], rx: 3.8, rz: 4.2 },
        { p: [s * 20.5, 25.0, 0], rx: 4.2, rz: 4.5 },
        { p: [s * 23.2, 26.2, 0], rx: 3.2, rz: 3.4 }
      ], 5, 'moonRockDark', 'moonRock');
      // Massive downward-pointing jagged pale jade-mint moonglass stalactite blade curving slightly inward!
      b.loftSpireMesh('flank_crystal_' + bName, bName, BO, [
        { p: [s * 21.8, 26.2, 0], rx: 4.5, rz: 4.1 },
        { p: [s * 22.6, 20.8, 0], rx: 4.3, rz: 3.9 },
        { p: [s * 21.6, 15.2, 0], rx: 3.3, rz: 3.0 },
        { p: [s * 19.8, 10.0, 0], rx: 1.9, rz: 1.8 },
        { p: [s * 17.8,  5.0, 0], rx: 0, rz: 0 }
      ], 6, 'moonglass', 'moonglassBright');
      // Outer stepped crystal barb facet
      b.loftSpireMesh('flank_barb_' + bName, bName, BO, [
        { p: [s * 24.2, 23.8, -0.8], rx: 1.7, rz: 1.6 },
        { p: [s * 24.8, 18.6, -0.5], rx: 1.2, rz: 1.2 },
        { p: [s * 23.0, 14.0, 0], rx: 0, rz: 0 }
      ], 4, 'moonglassDark', 'moonglassBright');
    }

    // 6. Phase 2 Animations (all 9 canonical clips)
    b.addAnimation('idle', 2.4, true, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 3.2, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      core_orb: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.4, v: [0, 360, 0] }] },
      head_collar: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 1.4, 0] }, { t: 2.4, v: [0, 0, 0] }] },
      blade_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 0, 6] }, { t: 2.4, v: [0, 0, 0] }] },
      blade_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 0, -6] }, { t: 2.4, v: [0, 0, 0] }] }
    });
    b.addAnimation('walk', 1.4, true, {
      body_pivot: {
        position: [{ t: 0, v: [0, 1.5, 0] }, { t: 0.7, v: [0, 4.5, 0] }, { t: 1.4, v: [0, 1.5, 0] }],
        rotation: [{ t: 0, v: [8, 0, 0] }, { t: 0.7, v: [12, 0, 0] }, { t: 1.4, v: [8, 0, 0] }]
      },
      blade_left: { rotation: [{ t: 0, v: [0, 0, -6] }, { t: 0.7, v: [10, 0, -10] }, { t: 1.4, v: [0, 0, -6] }] },
      blade_right: { rotation: [{ t: 0, v: [0, 0, 6] }, { t: 0.7, v: [-10, 0, 10] }, { t: 1.4, v: [0, 0, 6] }] }
    });
    b.addAnimation('chop', 1.0, false, {
      body_pivot: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [-16, 0, 0] }, { t: 0.55, v: [26, 0, 0] }, { t: 1.0, v: [0, 0, 0] }] },
      blade_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [-55, 0, -18] }, { t: 0.55, v: [42, 0, 10] }, { t: 1.0, v: [0, 0, 0] }] },
      blade_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.3, v: [-55, 0, 18] }, { t: 0.55, v: [42, 0, -10] }, { t: 1.0, v: [0, 0, 0] }] }
    });
    b.addAnimation('spike_stab', 1.1, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [0, 14, 0] }, { t: 0.55, v: [0, -7, 0] }, { t: 1.1, v: [0, 0, 0] }] },
      blade_center: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.55, v: [0, -5, 0] }, { t: 1.1, v: [0, 0, 0] }] },
      blade_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [0, 0, -28] }, { t: 0.55, v: [0, 0, 8] }, { t: 1.1, v: [0, 0, 0] }] },
      blade_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [0, 0, 28] }, { t: 0.55, v: [0, 0, -8] }, { t: 1.1, v: [0, 0, 0] }] }
    });
    b.addAnimation('spin_windup', 0.8, false, {
      body_pivot: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, -45, 0] }] },
      blade_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 0, -58] }] },
      blade_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 0, 58] }] }
    });
    b.addAnimation('spin', 0.5, true, {
      body_pivot: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 360, 0] }] },
      blade_left: { rotation: [{ t: 0, v: [0, 0, -68] }, { t: 0.5, v: [0, 0, -68] }] },
      blade_right: { rotation: [{ t: 0, v: [0, 0, 68] }, { t: 0.5, v: [0, 0, 68] }] }
    });
    b.addAnimation('summon_slam', 1.3, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 16, 0] }, { t: 0.78, v: [0, -8, 0] }, { t: 1.3, v: [0, 0, 0] }] },
      head_collar: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [-14, 0, 0] }, { t: 1.3, v: [0, 0, 0] }] }
    });
    b.addAnimation('spawn', 1.6, false, {
      body_pivot: { position: [{ t: 0, v: [0, -24, 0] }, { t: 1.0, v: [0, 8, 0] }, { t: 1.6, v: [0, 0, 0] }] },
      blade_left: { rotation: [{ t: 0, v: [0, 0, 40] }, { t: 1.6, v: [0, 0, 0] }] },
      blade_right: { rotation: [{ t: 0, v: [0, 0, -40] }, { t: 1.6, v: [0, 0, 0] }] }
    });
    b.addAnimation('phase_break', 1.4, false, {
      body_pivot: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 1.4, v: [0, 14, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 45, 10] }, { t: 1.0, v: [0, -55, -10] }, { t: 1.4, v: [0, 0, 0] }]
      },
      shell_cage: { scale: [{ t: 0, v: [1, 1, 1] }, { t: 1.4, v: [1.18, 1.18, 1.18] }] }
    });

    summary.p2 = b.saveBbAndTexture('celestial_champion_p2');
  }

  // =========================================================================
  // PHASE 3 — ASCENDED MOONGLASS CRESCENT CHALICE (celestial_champion_p3)
  // =========================================================================
  {
    openOrCreateFreeTab('Celestial Champion P3', 'celestial_champion_p3', 512);
    const b = createMeshBuilder('celestial_champion_p3');

    b.group('root', [0, 0, 0]);
    b.group('body_pivot', [0, 34, 0], 'root');
    b.group('lower_spire', [0, 28, 0], 'body_pivot');
    b.group('horn_left', [-9.5, 31, 0], 'body_pivot');
    b.group('horn_right', [9.5, 31, 0], 'body_pivot');
    // Clean shader anchor bone: in Minecraft, hide `shader_head_preview` and render custom volumetric glow shader on `head_anchor`!
    b.group('head_anchor', [0, 48, 0], 'body_pivot');
    b.group('shader_head_preview', [0, 48, 0], 'head_anchor');
    b.group('crown_halo', [0, 72, 0], 'body_pivot');

    // 1. Lower Inverted Pale Jade-Mint Moonglass Spear + Dark Slate Armored Chalice Carapace (lower_spire)
    const LO = [0, 28, 0];
    // Razor-pointed inverted jade-mint crystal spear (tip at Y=1.0)
    b.loftSpireMesh('lower_moonglass_spear', 'lower_spire', LO, [
      { p: [0, 25.0, 0], rx: 7.4, rz: 6.2 },
      { p: [0, 19.2, 0], rx: 7.0, rz: 5.8 },
      { p: [0, 14.2, 0], rx: 5.6, rz: 4.8 },
      { p: [0,  9.2, 0], rx: 3.4, rz: 3.0 },
      { p: [0,  4.8, 0], rx: 1.8, rz: 1.6 },
      { p: [0,  0.8, 0], rx: 0, rz: 0 }
    ], 6, 'moonglass', 'moonglassBright');

    // Faceted crystal flank ridges on the lower spear (authentic jagged DST carving!)
    for (const s of [-1, 1]) {
      b.loftSpireMesh('spear_ridge_' + (s < 0 ? 'l' : 'r'), 'lower_spire', LO, [
        { p: [s * 5.2, 19.5, -1.5], rx: 2.1, rz: 1.8 },
        { p: [s * 5.4, 14.0, -1.0], rx: 1.7, rz: 1.5 },
        { p: [s * 2.5,  8.5, -0.3], rx: 0, rz: 0 }
      ], 4, 'moonglassBright', 'moonglass');
    }

    // Dark Slate Moon-Rock Chalice Carapace gripping the upper spear (open concave saddle top, NO flat horizontal lid!)
    b.loftSpireMesh('chalice_armor_bowl', 'lower_spire', LO, [
      { p: [0, 17.0, 0], rx: 7.8, rz: 6.5 },
      { p: [0, 22.8, 0], rx: 9.8, rz: 7.8 },
      { p: [0, 28.4, 0], rx: 10.4, rz: 8.0 },
      { p: [0, 31.2, 0], rx: 7.4, rz: 6.0 }
    ], 8, 'moonRockCracked', 'moonRock');

    // Sculpted Front & Back Downward Armored V-Skirt Points overhanging the spear!
    for (const zSign of [-1, 1]) {
      b.loftSpireMesh('chalice_skirt_v_' + (zSign < 0 ? 'f' : 'b'), 'lower_spire', LO, [
        { p: [0, 28.5, zSign * 6.4], rx: 7.2, rz: 2.3 },
        { p: [0, 21.2, zSign * 6.6], rx: 5.0, rz: 2.1 },
        { p: [0, 16.0, zSign * 5.6], rx: 2.3, rz: 1.5 },
        { p: [0, 12.6, zSign * 4.8], rx: 0, rz: 0 }
      ], 4, 'moonRockCracked', 'moonRockLight');
    }
    // Side armored chalice cheek fins
    for (const s of [-1, 1]) {
      b.loftSpireMesh('chalice_side_fin_' + (s < 0 ? 'l' : 'r'), 'lower_spire', LO, [
        { p: [s * 7.8, 28.5, 0], rx: 3.0, rz: 5.8 },
        { p: [s * 10.2, 22.8, 0], rx: 2.6, rz: 4.8 },
        { p: [s * 8.6, 17.5, 0], rx: 1.4, rz: 2.6 },
        { p: [s * 7.0, 14.8, 0], rx: 0, rz: 0 }
      ], 4, 'moonRockDark', 'moonRock');

      // Protruding Lower-Outer Sharp Jade Crystal Splinter bursting from the chalice side!
      b.loftSpireMesh('chalice_splinter_outer_' + (s < 0 ? 'l' : 'r'), 'lower_spire', LO, [
        { p: [s * 8.0, 24.4, -1.2], rx: 2.3, rz: 2.0 },
        { p: [s * 13.0, 21.0, -2.0], rx: 1.7, rz: 1.5 },
        { p: [s * 17.8, 17.4, -2.6], rx: 0, rz: 0 }
      ], 4, 'moonglass', 'moonglassBright');

      // Angled Front-Lower Jade Crystal Shard emerging diagonally from the dark stone armor seam!
      b.loftSpireMesh('chalice_front_shard_' + (s < 0 ? 'l' : 'r'), 'lower_spire', LO, [
        { p: [s * 4.4, 24.5, -5.6], rx: 1.6, rz: 1.3 },
        { p: [s * 5.6, 20.6, -7.2], rx: 2.0, rz: 1.6 },
        { p: [s * 6.8, 16.2, -7.4], rx: 0, rz: 0 }
      ], 4, 'moonglassBright', 'moonglass');
    }

    // 2. Twin Curved Dark Slate Collar C-Clamps + Massive Sweeping Multi-Tined Moonglass Crescent Horns!
    for (const s of [-1, 1]) {
      const hName = s < 0 ? 'horn_left' : 'horn_right';
      const HO = [s * 9.5, 31, 0];

      // A. Curved Dark Slate Stone Collar C-Clamp snugly embracing the front/upper root of the crescent horn (zero clipping!)
      b.loftSpireMesh('collar_c_clamp_' + hName, hName, HO, [
        { p: [s * 3.0, 31.4,  0.4], rx: 2.8, rz: 3.6 },
        { p: [s * 7.0, 36.0, -0.2], rx: 3.0, rz: 3.9 },
        { p: [s * 10.6, 33.8, -1.8], rx: 2.5, rz: 3.0 },
        { p: [s * 10.2, 28.8, -3.4], rx: 2.1, rz: 2.4 },
        { p: [s * 7.2, 26.2, -3.6], rx: 1.7, rz: 1.9 },
        { p: [s * 4.8, 27.0, -3.0], rx: 0.9, rz: 1.1 }
      ], 6, 'moonRockCracked', 'moonRockLight');

      // B. Primary Massive Sweeping Crescent Sickle-Horn curving grandly up and gently inward at the razor tip!
      b.loftSpireMesh('crescent_main_horn_' + hName, hName, HO, [
        { p: [s * 7.6, 30.2, 0.2], rx: 4.8, rz: 4.3 },
        { p: [s * 14.4, 28.6, 0.4], rx: 5.2, rz: 4.5 },
        { p: [s * 21.0, 32.0, 0.2], rx: 4.5, rz: 3.9 },
        { p: [s * 25.8, 38.6, -0.2], rx: 3.6, rz: 3.1 },
        { p: [s * 28.0, 46.2, -0.4], rx: 2.4, rz: 2.0 },
        { p: [s * 28.2, 52.8, -0.5], rx: 1.1, rz: 1.0 },
        { p: [s * 27.6, 58.0, -0.5], rx: 0, rz: 0 }
      ], 6, 'moonglass', 'moonglassBright');

      // C. Parallel Sweeping Inner Tall Crystal Tine (curved slightly inward toward the glowing cloud!)
      b.loftSpireMesh('crescent_inner_tine_' + hName, hName, HO, [
        { p: [s * 12.6, 30.8, 1.8], rx: 3.4, rz: 2.8 },
        { p: [s * 18.0, 35.8, 2.2], rx: 3.0, rz: 2.5 },
        { p: [s * 21.6, 43.4, 2.0], rx: 2.2, rz: 1.9 },
        { p: [s * 22.8, 51.6, 1.6], rx: 1.3, rz: 1.1 },
        { p: [s * 22.4, 59.4, 1.2], rx: 0, rz: 0 }
      ], 5, 'moonglassBright', 'moonglassBright');

      // D. Basal Inner Upward Crystal Spur right outside the dark stone C-clamp!
      b.loftSpireMesh('crescent_basal_spur_' + hName, hName, HO, [
        { p: [s * 11.4, 31.0, -1.6], rx: 2.2, rz: 1.9 },
        { p: [s * 13.8, 37.2, -1.8], rx: 1.4, rz: 1.3 },
        { p: [s * 15.0, 42.8, -1.6], rx: 0, rz: 0 }
      ], 4, 'moonglass', 'moonglassBright');

      // E. Lower Outer Crystal Barb jutting down-and-out from the horn elbow!
      b.loftSpireMesh('crescent_lower_barb_' + hName, hName, HO, [
        { p: [s * 14.0, 27.2, 0.5], rx: 2.1, rz: 1.8 },
        { p: [s * 18.2, 24.0, 0.8], rx: 1.3, rz: 1.2 },
        { p: [s * 21.8, 21.2, 1.0], rx: 0, rz: 0 }
      ], 4, 'moonglassDark', 'moonglass');
    }

    // 3. Ethereal Glowing Cloud-Flame Head Preview (shader_head_preview inside head_anchor!)
    // Nestled snugly in the crescent chalice cradle; replaced by custom animated GPU shader in Minecraft!
    b.sphereMesh('shader_preview_cloud_main', 'shader_head_preview', [0, 47.0, 0], 11.0, 10.6, 10.0, 12, 8, 'shaderCloud', { shade: false });
    b.sphereMesh('shader_preview_cloud_top', 'shader_head_preview', [0, 54.0, 0], 7.4, 6.4, 6.8, 10, 6, 'shaderCloud', { shade: false });
    b.sphereMesh('shader_preview_cloud_l', 'shader_head_preview', [-6.6, 45.8, 0.4], 6.6, 6.4, 6.4, 10, 6, 'shaderCloud', { shade: false });
    b.sphereMesh('shader_preview_cloud_r', 'shader_head_preview', [ 6.6, 45.8, 0.4], 6.6, 6.4, 6.4, 10, 6, 'shaderCloud', { shade: false });
    // Radiant pure-white inner teardrop flame heart
    b.loftSpireMesh('shader_preview_flame_core', 'shader_head_preview', [0, 46.0, 0], [
      { p: [0, 38.6, 0], rx: 0, rz: 0 },
      { p: [0, 41.2, 0], rx: 4.1, rz: 4.1 },
      { p: [0, 44.4, 0], rx: 4.5, rz: 4.5 },
      { p: [0, 48.2, 0], rx: 2.8, rz: 2.8 },
      { p: [0, 52.2, 0], rx: 0, rz: 0 }
    ], 10, 'shaderCore', 'shaderCore', { shade: false });

    // 4. Five Hovering Razor-Sharp 3D Diamond-Faceted Enlightened Crown Crystals (crown_halo)
    // Bright luminous pale jade facets (matching Reference 3's radiant floating gems!)
    b.diamondMesh('crown_diamond_center', 'crown_halo', [  0.0, 66.2, -5.2], 2.9, 5.8, 2.3,   0, 'moonglassDiamond', 'moonglass');
    b.diamondMesh('crown_diamond_in_l',   'crown_halo', [ -6.8, 74.2, -2.4], 2.5, 5.1, 2.1,  18, 'moonglassDiamond', 'moonglass');
    b.diamondMesh('crown_diamond_in_r',   'crown_halo', [  6.8, 74.2, -2.4], 2.5, 5.1, 2.1, -18, 'moonglassDiamond', 'moonglass');
    b.diamondMesh('crown_diamond_out_l',  'crown_halo', [-13.4, 69.8,  1.8], 2.4, 4.9, 2.0,  38, 'moonglassDiamond', 'moonglass');
    b.diamondMesh('crown_diamond_out_r',  'crown_halo', [ 13.4, 69.8,  1.8], 2.4, 4.9, 2.0, -38, 'moonglassDiamond', 'moonglass');

    // 5. Phase 3 Animations (all 10 canonical clips)
    b.addAnimation('idle', 2.6, true, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.3, v: [0, 3.8, 0] }, { t: 2.6, v: [0, 0, 0] }] },
      horn_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.3, v: [0, 0, -5] }, { t: 2.6, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.3, v: [0, 0, 5] }, { t: 2.6, v: [0, 0, 0] }] },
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
      horn_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [0, 0, -24] }, { t: 0.58, v: [0, 0, 12] }, { t: 1.1, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.35, v: [0, 0, 24] }, { t: 0.58, v: [0, 0, -12] }, { t: 1.1, v: [0, 0, 0] }] }
    });
    b.addAnimation('beam_charge', 1.2, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 8, 0] }] },
      horn_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 0, -22] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 0, 22] }] },
      crown_halo: { position: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 5, 0] }], rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.2, v: [0, 180, 0] }] }
    });
    b.addAnimation('beam_fire', 0.8, true, {
      body_pivot: { rotation: [{ t: 0, v: [12, 0, 0] }, { t: 0.4, v: [15, 0, 0] }, { t: 0.8, v: [12, 0, 0] }] },
      horn_left: { rotation: [{ t: 0, v: [0, 0, -24] }, { t: 0.4, v: [0, 0, -28] }, { t: 0.8, v: [0, 0, -24] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 24] }, { t: 0.4, v: [0, 0, 28] }, { t: 0.8, v: [0, 0, 24] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 360, 0] }] }
    });
    b.addAnimation('sweep_fire', 1.6, false, {
      body_pivot: { rotation: [{ t: 0, v: [8, -42, 0] }, { t: 0.8, v: [12, 42, 0] }, { t: 1.6, v: [0, 0, 0] }] },
      horn_left: { rotation: [{ t: 0, v: [0, 0, -26] }, { t: 1.6, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 26] }, { t: 1.6, v: [0, 0, 0] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.6, v: [0, 360, 0] }] }
    });
    b.addAnimation('skybeam', 1.4, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 14, 0] }, { t: 1.4, v: [0, 0, 0] }] },
      horn_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 0, -32] }, { t: 1.4, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 0, 32] }, { t: 1.4, v: [0, 0, 0] }] },
      crown_halo: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.5, v: [0, 9, 0] }, { t: 1.4, v: [0, 0, 0] }] }
    });
    b.addAnimation('summon_ritual', 1.6, false, {
      body_pivot: { position: [{ t: 0, v: [0, 0, 0] }, { t: 0.8, v: [0, 10, 0] }, { t: 1.6, v: [0, 0, 0] }] },
      crown_halo: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.6, v: [0, 360, 0] }] }
    });
    b.addAnimation('spawn', 1.8, false, {
      body_pivot: { position: [{ t: 0, v: [0, -30, 0] }, { t: 1.2, v: [0, 8, 0] }, { t: 1.8, v: [0, 0, 0] }] },
      horn_left: { rotation: [{ t: 0, v: [0, 0, 36] }, { t: 1.8, v: [0, 0, 0] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, -36] }, { t: 1.8, v: [0, 0, 0] }] },
      crown_halo: { position: [{ t: 0, v: [0, 26, 0] }, { t: 1.8, v: [0, 0, 0] }] }
    });
    b.addAnimation('death', 2.2, false, {
      body_pivot: {
        position: [{ t: 0, v: [0, 0, 0] }, { t: 1.4, v: [0, 16, 0] }, { t: 2.2, v: [0, -14, 0] }],
        rotation: [{ t: 0, v: [0, 0, 0] }, { t: 1.4, v: [0, 180, 0] }, { t: 2.2, v: [24, 360, 0] }]
      },
      horn_left: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.2, v: [0, 0, -52] }] },
      horn_right: { rotation: [{ t: 0, v: [0, 0, 0] }, { t: 2.2, v: [0, 0, 52] }] },
      crown_halo: { position: [{ t: 0, v: [0, 0, 0] }, { t: 2.2, v: [0, -20, 0] }] }
    });

    summary.p3 = b.saveBbAndTexture('celestial_champion_p3');
  }

  return summary;
})();
