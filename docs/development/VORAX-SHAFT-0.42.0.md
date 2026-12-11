# VORAX hunting shaft and Phase Shift — 0.42.0

Minecraft 1.21.1 / NeoForge only. Forge remains 0.20.0.

## Space and traversal

VORAX occupies a five-deck cylinder centred at local (0, 246). Deck floors are Y96, 110, 124, 138 and 152. Upper walkways form interrupted annuli with real undersides, inner parapets, three cover obelisks and clear landing bays. There are no enclosing outer walls: glowing circumferential rails and twelve vertical accents describe the cylinder against the void. Existing generated outer-wall blocks reconcile to air through the bounded, material-whitelisted scenery migration.

Fifteen public phase nodes are staggered thirty degrees between successive decks. Each has a split cyan iris, address marks, scan cursor, braces leading back to its landing bay and an arrival ring. The three seals occupy decks two through four; the final cache and physical return terminal occupy deck five. The original seal proof, unseen continuous upload, cache gate and secured-reward handling remain authoritative.

Phase Shift is a fourth chair-supplied scanner program, available in VORAX's encounter. It reserves 2 RAM, uploads for 12 ticks and starts a 100-tick cooldown only after success. The server resolves an indexed destination within the player's current private arena, requires a visible target within 28 blocks, checks solid support and the player's full arrival box, then teleports once. Movement and fall distance reset; view direction and trace remain. A destination obstructed during upload refunds the reservation and does not start the cooldown. No arbitrary coordinates, physical implants or client-provided destinations are accepted. Other encounters retain their three programs.

## One serpent, variable routes

The closed repeating patrol is replaced by server-authored cubic spline legs. Random goals favour the player's approximate bearing and height inside the open central shaft, with broader variation during normal search. An actual three-dimensional cone plus collider sighting records the last seen position and starts a six-second close-search memory. Breaking sight and changing levels leaves VORAX searching the previous location before returning to wider nearby routes. No sighting is inferred through cover.

Control points remain inside a convex hunting cylinder. The server publishes the upcoming leg one second before the current one ends; the client evaluates the same controls at fractional ticks. Scanner selection, entity placement, visible head, vision cone and server detection share this pose. First detection replans from the current position and facing, preserving continuity instead of teleporting the head.

The twenty-four-section body follows a bounded history of actual head positions, sampled after at least 0.3 blocks of movement. A travelling lateral wave and fixed-length reconstruction keep the body articulated while maintaining 0.72-block vertebra spacing. The initial history is a curved arc inside the shaft, avoiding a collapsed or terrain-clipping tail on spawn. Anchor pauses the spline clock, body wave and facing, then resumes using accumulated paused time.

One logical AI entity owns the entire cached model. No per-segment entities or per-frame model rebuilds are introduced. The history is bounded to 128 positions (1.5 KB packed before protocol compression); existing five-tick session synchronization carries the controls and trail. Deck/cover masks are precomputed, and static floor/frame meshes rebuild only when changing encounter kind or reloading resources. Node effects are bounded line geometry and two short particle bursts on a successful jump.

## Checks

Pure tests cover spline bounds/continuity, fixed body spacing, travelling waves, vision and held-clock continuity. Native GameTests cover physical cover, collision-free head/body paths, all fifteen safe pads, the connected walk-plus-teleport graph including seals/cache/exit, actual queued Phase Shift, trace preservation, cooldown/invalid-target guards, blocked-arrival refunds, outer-wall migration, snapshot prediction, last-seen memory and the existing reward/recovery regressions.

The native client fixture uses the actual scanner/network Phase Shift and moving-head Anchor, releases the three seals, performs the real final-cache upload, verifies typed component plus inventory return and reloads resources under the existing 160,000 static-vertex ceiling. Captures use software OpenGL; the clip demonstrates motion, not hardware performance or two-machine network latency.
