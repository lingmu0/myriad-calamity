#!/usr/bin/env node
'use strict';

/**
 * Node entry point for the original Mutant Skeleton asset build.
 *
 * Geometry, per-face UV baking, GeckoLib clips, and the six-view preview live
 * in build_mutant_skeleton_v2.py. The generator writes the same five assets to
 * this checkout and the sibling -1201 checkout. Set PYTHON to select an
 * interpreter with NumPy and Pillow installed.
 *
 * In Blockbench, open mutant_skeleton.geo.json and attach mutant_skeleton.png,
 * then import mutant_skeleton.animation.json. The 58-unit rig faces -Z. The
 * chest drives both ribs, the right wrist carries the bow, and the two string
 * segments follow the moving limb tips and nock. The parts model has its own
 * 256-square atlas. Item icons are built separately by generate_mutant_items.py.
 */

const { spawnSync } = require('child_process');
const path = require('path');

const generator = path.join(__dirname, 'build_mutant_skeleton_v2.py');
const result = spawnSync(process.env.PYTHON || 'python', [generator], { stdio: 'inherit' });

if (result.error) {
  console.error(result.error.message);
}
process.exitCode = result.status ?? 1;
