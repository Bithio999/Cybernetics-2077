# Gorilla Arms art source

Original Blender 4.3 hardware and hand-authored 32×32 icons. No game meshes, textures or downloaded reference footage are included.

Rebuild from the repository root:

```sh
blender -b --python art/gorilla/build.py -- "$PWD"
python3 art/gorilla/icons.py
```

`gorilla_arms.blend` contains the editable rigid hierarchy. MCP/PIP/DIP finger pivots form serial chains; the opposing thumb has two joints. The runtime uses those same pivots through `GorillaRig`. A short wrist/cuff interface meets the player's actual skin; no texture-stretched glove replaces the whole arm.

Near: 4,556 triangles, including all variant components (only the selected variant is drawn). Far: 1,260 triangles after offline detail removal/decimation. The far mesh is also used for recorded afterimage geometry. Meshes are cached until resource reload; there are no runtime subdivisions, Blender dependencies, physics bodies or ticking block entities.

Physical uses ceramic knuckle guards and a mechanical palm. Thermal adds copper dorsal radiator fins; Electrifying adds insulated capacitors; Toxic adds sealed ampoules and clamps. Elemental emissions stay local to the knuckles. Draw animation flexes separate fingers, seats the fist, and primes the short wrist pistons. Attack animation uses independent boxing strokes, a strong windup/recovery and directional guard.

`export.json` records exact group names, pivots and budgets. `icons.json` records the sprite palette and safe transparent margins. Reference review and adaptation notes: [research](../../docs/research/gorilla-arms/README.md).

The 0.33.1 punch revision uses `GorillaArmRig` for the native shoulder/elbow chain: elbow Y=0.19, knuckle target Y=0.493. This keeps the joint close to the existing forearm housing. Inverse kinematics rotates two fixed-length bones, including the skin, instead of translating the whole fist or stretching an arm. The Blender finger/hand geometry and LOD budgets are unchanged.
