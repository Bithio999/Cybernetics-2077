# Segmented VORAX and vertical infiltration — 0.40.0

NeoForge 1.21.1 only. Forge stays 0.20.0.

## One moving intelligence

VORAX replaces the three static watchers. `SerpentPath` defines a closed Catmull–Rom route, an arc-length lookup and a normalized 3D direction. The head and 23 body sections follow the same path at fixed arc-distance intervals, with small traveling lateral displacement and roll. The head has a faceted wedge, articulated mandibles, and a luminous eye slit. Cached octagonal armor plates, hinges and dorsal spines taper toward the tail. One logical AI entity owns the whole model; no segment entities, particle clouds, physics chains or per-frame mesh rebuilds are used. Whole-body rendering stays eligible when the head is outside the camera frustum.

`NetSerpent` adapts this math to the server/session and supplies exactly the same clock and target position to the entity, renderer, scanner, overhead upload indicators and detection. Anchor records a bounded pause; repeated holds accumulate paused time rather than restarting the spline. The entire path, body wave and cone hold, then resume without snapping. Server-authoritative head targeting is process index 4, with dynamic range and line-of-sight checks at upload completion.

## Vertical geometry

The main route rises from the lower court (walk height 97) through a middle terrace (101) to an upper terrace (105). A separate left staircase reaches a high catwalk (109), crosses the overhead bridge and descends along the right stairs. Half slabs create walkable half steps between integer-height columns. The upper deck has a real underside and an open lower route beneath it; it is not a solid mound. Cover banks follow local terrace height. One seal occupies the lower court, one the high catwalk and one the upper terrace; the cache is on the upper terrace. The return terminal follows its actual floor height.

`NetScenery` reconciles existing loaded cells, including the new slab material. PALINODE, MERCATOR and the accepted Blackwall remain unchanged. Static floor grids include the lower surface underneath raised decks. Geometry remains bounded to the current cell.

## Detection and tools

Detection is a 32-block circular cone with 32-degree half-angle in 3D, followed by an actual collider ray from the head eye to the avatar eye. This permits floors, ceilings and bridges to hide the avatar. The visual cone uses the same head direction/range/angle and clips its rim rays against the actual blocks. Full trace costs 25 integrity with a strike grace period; trace falls while unseen.

Inspect identifies the head or seal. Anchor only applies to the moving head and holds the patrol/facing for 8 seconds without disabling sight. Each seal requires prior inspection, a completed 1.6-second Link and distance≤7. Detection or leaving range at any tick marks that upload interrupted; resolution refunds reserved RAM and does not apply the seal. Three released seals unlock the upper cache, which also requires a nearby unseen upload. No physical attacks grant architecture.

## Verification

JVM tests exercise constant-speed closed-loop movement, stable segment spacing, vertical range, cone direction/range/height, continuous held/resumed clocks and reachable multi-level routes. Server tests exercise actual occluding blocks, open underpass/headroom, patrol clearance against world collision, repeated pause accumulation, rejected/accepted seal conditions, cache gating and interrupted-upload refunds. The native fixture captures two patrol views and the vertical arena, uses actual scanner/network Inspect/Anchor on the moving head, completes the three height-separated seals, extracts and verifies all typed components and original inventory return. The software OpenGL capture is not a hardware benchmark or a multiplayer latency test.

The renderer compensates for the entity origin using Minecraft's actual `xOld/yOld/zOld` render interpolation, rather than its separate `xo/yo/zo` eye-position interpolation. This keeps the visible eye aligned with the deterministic vision cone.
