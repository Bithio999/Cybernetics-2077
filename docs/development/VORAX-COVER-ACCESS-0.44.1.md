# VORAX cover access — 0.44.1

NeoForge 1.21.1 only. Forge remains 0.20.0.

The thin screens introduced in 0.44.0 were positioned at radius 27 on a ring whose outer floor ends at radius 28. Many screens lacked usable floor on their outer face; one was clipped by a deck gap. Previous traversal checks reached the seals, landing pads and exit but did not prove that cover itself was usable.

Screens now sit at radius 25. A small deterministic angular search keeps the complete three-block screen, both adjacent faces, both ends, and a second standing tile on either side supported by walkable floor. Landing pads, process space and inner parapets are respected. Screens remain one block thick and three blocks high. Their masks are computed once; per-tick/per-frame work does not increase. The existing loaded-chunk migration relocates generated screens in old arenas without discarding character inventory, earned components or encounter progress.

The new server regression flood-fills actual full-floor, player-sized collision-free routes from each deck's Phase Shift landings. It finds all fifteen screen components, requires three blocks in each, checks both faces and both ends against reachable floor, and verifies that each screen still blocks sight. The existing complete Phase Shift/seal/cache/exit traversal check remains.

[Results](../review/results/vorax-cover-0.44.1.json).

The native client fixture loads the existing saved arena with TaCZ/Tweaks installed, walks a collision-checked route using actual forward input from a Phase Shift landing to the outer side of a formerly inaccessible screen, then verifies standing support, player clearance and blocked sight. It captures the relocated layout and sheltered first-person view. Test setup positions the avatar at the starting landing; it does not teleport along the walking route.

152 JVM tests, all 43 focused Net server checks and the native walking review pass. The broader combat/temporal suite is not rerun or claimed as passing. The Forge artifact is unchanged.
