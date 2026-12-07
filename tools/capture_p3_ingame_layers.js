(async () => {
  const fs = require('fs');
  const path = require('path');

  const ROOT = 'E:/大学/javacode/mc/myriad_calamity';
  const VDIR = path.join(ROOT, 'modeling/previews/v8_tex_variants');
  const OUT  = path.join(ROOT, 'modeling/previews/v8_ingame_layers');
  fs.mkdirSync(OUT, { recursive: true });

  const proj = ModelProject.all.find(p => p.model_identifier === 'celestial_champion_p3');
  if (!proj) throw new Error('Celestial Champion P3 tab not found!');
  proj.select();
  Modes.options.edit.select();

  const tex = Texture.all[0];
  const p = Preview.selected;
  p.setProjectionMode(false);

  // Temporarily hide grid/gizmos & capture transparent background via WebGL renderer clear alpha = 0
  const renderer = p.renderer;
  const oldClearColor = new THREE.Color();
  renderer.getClearColor(oldClearColor);
  const oldClearAlpha = renderer.getClearAlpha();
  const prevGrid = p.grid && p.grid.visible;
  const scene = p.scene || Canvas.scene;
  const prevHelperVis = [];
  if (scene) {
    for (const obj of scene.children) {
      if (obj.type === 'GridHelper' || obj.type === 'AxesHelper' || obj.type === 'LineSegments' || obj.name === 'grid' || obj.name === 'axis') {
        prevHelperVis.push([obj, obj.visible]);
        obj.visible = false;
      }
    }
  }
  if (p.grid) p.grid.visible = false;

  const byName = {};
  for (const g of Group.all) byName[g.name] = g;
  const setGroupVis = (name, vis) => {
    const g = byName[name];
    if (!g) return;
    g.visibility = vis;
    if (g.mesh) g.mesh.visible = vis;
  };

  async function applyTextureFromFile(filePath) {
    const dataUrl = 'data:image/png;base64,' + fs.readFileSync(filePath).toString('base64');
    const img = new Image();
    img.src = dataUrl;
    await img.decode();
    tex.img = img;
    tex.source = dataUrl;
    tex.canvas.width = img.width;
    tex.canvas.height = img.height;
    const tctx = tex.canvas.getContext('2d');
    tctx.clearRect(0, 0, img.width, img.height);
    tctx.drawImage(img, 0, 0);
    if (tex.material && tex.material.map) {
      tex.material.map.image = tex.canvas;
      tex.material.map.needsUpdate = true;
    }
    tex.updateMaterial();
    Canvas.updateAll();
  }

  function renderTransparent(filePath) {
    const prevBg = scene.background;
    scene.background = null;
    renderer.setClearColor(0x000000, 0);
    renderer.clear(true, true, true);
    renderer.render(scene, p.camera);
    const dataUrl = p.canvas.toDataURL('image/png');
    fs.writeFileSync(filePath, Buffer.from(dataUrl.split(',')[1], 'base64'));
    scene.background = prevBg;
  }

  function projectPoint(pt) {
    p.camera.updateMatrixWorld();
    const v = new THREE.Vector3(pt[0], pt[1], pt[2]).project(p.camera);
    const w = p.canvas.width, h = p.canvas.height;
    return [(v.x * 0.5 + 0.5) * w, (-v.y * 0.5 + 0.5) * h];
  }

  const shots = [
    { key: 'front', pos: [ 0, 44, -104], target: [0, 42, 0] },
    { key: 'hero',  pos: [62, 50,  -84], target: [0, 42, 0] }
  ];

  // Hide shader_head_preview (exact same as in-game!)
  setGroupVis('shader_head_preview', false);

  const meta = { canvas: [p.canvas.width, p.canvas.height], shots: {} };
  for (const s of shots) {
    p.camera.position.set(s.pos[0], s.pos[1], s.pos[2]);
    p.controls.target.set(s.target[0], s.target[1], s.target[2]);
    p.camera.lookAt(p.controls.target);
    p.controls.update();
    const c = projectPoint([0, 47.0, 0]);
    const top = projectPoint([0, 47.0 + 18.88, 0]); // radius = 1.18 blocks = 18.88 BB units!
    meta.shots[s.key] = { center: c, radiusPx: Math.hypot(top[0] - c[0], top[1] - c[1]) };
  }

  for (const vid of ['A', 'B', 'C', 'D']) {
    await applyTextureFromFile(path.join(VDIR, `atlas_${vid}.png`));
    for (const s of shots) {
      p.camera.position.set(s.pos[0], s.pos[1], s.pos[2]);
      p.controls.target.set(s.target[0], s.target[1], s.target[2]);
      p.camera.lookAt(p.controls.target);
      p.controls.update();

      // Back depth pass: lower_spire + rear horn (sits BEHIND the shader cloud-flame head)
      setGroupVis('lower_spire', true);
      setGroupVis('horn_anchor_b', true);
      setGroupVis('horn_anchor_l', false);
      setGroupVis('horn_anchor_r', false);
      setGroupVis('crown_halo', false);
      renderTransparent(path.join(OUT, `${vid}_${s.key}_back.png`));

      // Front depth pass: front-left horn + front-right horn + 5 crown diamonds (cradles/overlaps front of cloud!)
      setGroupVis('lower_spire', false);
      setGroupVis('horn_anchor_b', false);
      setGroupVis('horn_anchor_l', true);
      setGroupVis('horn_anchor_r', true);
      setGroupVis('crown_halo', true);
      renderTransparent(path.join(OUT, `${vid}_${s.key}_front.png`));
    }
  }

  // Restore all visibility, grid, background & leave Variant A live in Blockbench!
  for (const name of ['lower_spire', 'horn_anchor_b', 'horn_anchor_l', 'horn_anchor_r', 'crown_halo', 'shader_head_preview']) {
    setGroupVis(name, true);
  }
  await applyTextureFromFile(path.join(VDIR, 'atlas_A.png'));
  for (const [obj, vis] of prevHelperVis) obj.visible = vis;
  if (p.grid && prevGrid !== undefined) p.grid.visible = prevGrid;
  renderer.setClearColor(oldClearColor, oldClearAlpha);
  p.camera.position.set(62, 50, -84);
  p.controls.target.set(0, 42, 0);
  p.camera.lookAt(p.controls.target);
  p.controls.update();
  p.render();

  fs.writeFileSync(path.join(OUT, 'meta.json'), JSON.stringify(meta, null, 2));
  return JSON.stringify(meta);
})();
