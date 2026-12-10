# Blackwall folds — 0.38.0

NeoForge 1.21.1 only. The Forge build remains 0.20.0.

## Surface

Four independent seeded pressure events use different lifetimes and moving tilted centres. Their crest has a shoulder, smaller scalloped ridges, a turning lip with vertical and depth motion, a recessed rim and a slower release. Two opposing large-scale folds pass through slowly evolving flow fields. No global upward texture scroll remains: local currents shear attached beaded fibres, while independent wakes and grain move in different directions. Surface orientation, tension and sparse cool highlights emphasize crests without a screen-space postprocess or particle entities.

A world-anchored mask pins the central corridor (x ±12, y ≤115) and fades deformation outside it. It also pins the floor edge. Crossing contact remains separate. Pressure does not follow the player's camera. The static mesh has unit spacing through the visible pressure area (x ±48, y 96–160), then coarser spacing at the distant perimeter; the native review still enforces a total budget below 100,000 vertices, including pillar details. Buffers rebuild on resource reload, not every frame.

## Courtyard

The two foreground spires at x ±38 / z110 are removed. Incremental existing-chunk reconciliation removes their previous blocks without force-loading the dimension or changing foreign materials. The two approach spires at x ±38 / z78 remain; private-arena spires are unchanged.

The previous luminous frame incorrectly used centre ±5.53 on both sides. An eleven-block spire occupies [centre−5, centre+6], so its positive-facing lines were inside blocks. All four faces now use the actual bounds plus an outward 0.075 offset, with closed crown and foot rails. Ribs are also thick enough to remain readable at the 854×480 review resolution instead of rasterizing into intermittent dashes. Four native camera captures inspect opposite corners of both spires.

## Verification

The new server regression checks removal of a 0.37 foreground pillar from an existing chunk, an empty full former footprint on both sides, retained crowns/shells and unchanged private spires. The native review runs the existing chair/crossing/scanner/encounter/return flow, records 30 seconds from fixed frontal/oblique cameras, reloads resources and enforces the geometry budget.

`BlackwallSurfaceProbe` compiles the actual shipped vertex shader and reads OpenGL transform feedback, without a Java copy of its equations. It checks 450 points across 128 seconds for finite bounded motion, a stationary crossing corridor, tangential as well as depth movement, and continuous event rollover. This probe and every review fixture are excluded from production packaging. F1 now hides the Net HUD for clean native captures.
