# Contact transfer and distinct encounters — 0.39.0

NeoForge 1.21.1 only. Forge remains 0.20.0. The accepted 0.38 membrane appearance is retained.

## Crossing and visibility

The server holds the avatar at z 125.9 for the first 48 ticks, then transfers it once to its private cell at local z 210.1 with yaw 180. The same local membrane is drawn at z 208, immediately in front of the still-raised hand. Interference and the transfer sound accompany relocation; hand withdrawal finishes at tick 80. The encounter starts after releasing the hand. There is no forward interpolation through the membrane.

Private-cell terrain uses spherical fog from 48 to 90 blocks. Even at the maximum allowed avatar displacement, neighboring terrain begins beyond the fog boundary. Custom AI renderers additionally reject models outside the current cell, since their emissive material does not use vanilla fog. Custom floor/frame/process batches are built or positioned only for the current cell. Cell allocation matches its generated encounter topology; physical inventory escrow and return remain unchanged.

## Distinct spaces and rules

`NetArena` owns deterministic collision geometry and shared process locations: six archive stations on stepped islands/bridges, five broker processes in separate bays, four hostile processes across a cover gauntlet. Generator, scanner ray tests, upload labels, effects and server rules share those positions. Existing generated Net materials are reconciled through the incremental loaded-chunk migration. Every process and exit is reachable with at most one-block steps; the JVM path test verifies routes around real cover.

PALINODE teaches a three-step replay, then tests four/five-step memory without giving away later step numbers through Inspect. Preservation lasts 44 seconds; a mismatch costs 12 integrity and retains the source. Unanchored memories eventually replay. MERCATOR requires reading a ledger and a nearby contract, comparing recipient/seal/fee, freezing terms, then linking intake and contract. Terms expire after 45 seconds unless frozen; inspected proofs expire on revision. Rejected bad contracts cost 22 integrity. Raw unread contract data is not included in client snapshots.

VORAX has three independently sweeping sensors. Server detection tests a 32-block/64-degree cone and collider line of sight; trace builds only while seen and decays behind cover. Full trace costs 25 integrity, with a strike grace period. Anchor freezes one heading for 8 seconds. Sever requires prior inspection, a live anchor, a rear angle of at least 100 degrees and distance≤7, checked when the 1.6-second upload resolves. Each disabled sensor stops detecting. All three must be disabled before the player can approach and Link the cache. The concept follows the user's encounter-design reference: navigation, readable threat, cover, tools and extraction. No new snake model or fourth encounter is introduced.

## Presentation and validation

Process silhouettes are archive pages, contract cards/ledger and directional surveillance lenses/cache. The hostile fan uses the same sweep angles and 32-block range, clipping its rays against actual cover. A slim contextual guide, trace meter and recent rejection feedback explain the next step without reinstating the old tool-card HUD.

Server regressions cover contact before/after transfer, delayed encounter start, signed-proof and freeze requirements, ordered preservation, blind-side sever/cache gates, real-cover cone occlusion and continued recovery/virtual-deck checks. The native walkthrough tests the real held-scanner upload path, captures the touch and arrival poses, reviews each space, completes all rewards, reloads resources and returns the original inventory. Software OpenGL captures are not a hardware or network-latency benchmark.
