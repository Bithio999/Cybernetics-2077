# Monowire arm proportions — NeoForge 0.32.2

The 0.31.1 first-person shoulder correction sheared/lengthened the upper-arm skin to keep its finite ends outside the camera while leaving the wrists in place. Raising the charged pose made that bridge conspicuous: long arm columns ran from the bottom of the viewport to the raised hands.

The correction now translates the complete arm chain rigidly in camera space. The skin, sleeve, elbow, wrist hardware, filament ports and recorded hand echoes share that frame. The normal arm dimensions and skin UVs remain intact. The adjustment blends from zero with deployment so the native resting hand does not jump when drawing the wire. The affine skin-rendering overload has been removed entirely.

This necessarily brings the raised charged grip down into a more natural frame. The existing draw, idle, sweep and heavy-release choreography is retained, as are the third-person rig, camera FOV and all gameplay values.

One geometry regression samples charging and heavy release for both sides, both dominant hands and classic/slim arms: the frame must preserve all three basis vectors and elbow-to-wrist distance, keep shoulder corners outside the bottom frustum and match the uncorrected frame before deployment. Existing charge-to-release continuity, filament endpoints and momentum tests remain.

The native integrated-client review covers draw, charge rise, held charge, release, follow-through and third person. It also verifies adjacent-target damage and the real control payload, all four variants and Sandevistan hand echoes. Native screenshots replace the current wiki's older pose previews. Clean package, JVM and strict wiki checks run; no server combat changes or Forge update.

[Native preview](../PREVIEWS.md#monowire-arm-proportions-0322) · [Results](../review/results/monowire-proportions-0.32.2.json)
