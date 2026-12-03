# Charged Monowire pose and camera comfort — 0.31.1

NeoForge 1.21.1 client visuals.

Cyberpsychosis camera roll/yaw/pitch and scanner displacement use 40% of the 0.31.0 amplitude: a 60% reduction. Episode timing and the physiological penalties remain the existing server rules.

The charged Monowire pose uses straighter raised forearms, wider wrist spacing, less forearm twist and a smaller lift closer to the ready stance. The release anticipation no longer adds a second severe elbow bend on top of the held charge. The upper-arm bridge now computes its frustum correction in the hand camera frame rather than the world-oriented event stack. It anchors against the inner shoulder cap with clearance below the view so finite shoulder ends remain concealed. Existing basic-combo and deployment tracks are retained.

The native review includes charge rise, held charge, release, follow-through and third-person charge, alongside real adjacent-target damage, payload upload, all variants and Sandevistan. The existing JVM regression checks continuity when a held charge is released. See [results](../review/results/pose-wobble-0.31.1.json).

No server gameplay changes are included; the dedicated server suites from 0.31.0 were not rerun for this visual adjustment. The Forge build remains 0.20.0.
