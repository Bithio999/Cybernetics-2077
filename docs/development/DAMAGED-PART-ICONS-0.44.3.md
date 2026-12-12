# Damaged-part icon alignment — 0.44.3

NeoForge 1.21.1 only. Forge remains 0.20.0.

The five item models already share Minecraft's generated-item parent and display transforms. Their source atlas cells were packed differently: label fragments at the top of tiers 1, 3 and 4 affected the trim bounds, shrinking and vertically displacing the actual artwork. Tier 2 lacked those visible fragments after rasterization but was also fitted against the full source-cell content. Tier 5 was already packed at the intended size.

Explicit per-cell `contentCrop` metadata now isolates each existing source illustration before fitting it to the 24px budget and padding to a 32×32 canvas. All five textures have identical visible bounds `(4, 5, 28, 26)`, or 24×21 pixels, with binary alpha and nearest-neighbour sampling. Tier 5 remains byte-for-byte unchanged. Source artwork, models, IDs and gameplay are unchanged. No new runtime rendering work is added.

The exporter accepts `--only` so repairing these five cannot overwrite the separate 84-sprite identity pass. It regenerates a bounds/alpha/hash audit; the release verifier checks the packaged textures against that audit. The numbered PNG sheets, PDF, searchable HTML and ZIP are regenerated with current textures and stable icon numbers. The reference generator now reads the build version and preserves Predatory Optics' existing Face category.

The native client fixture renders all five actual registered item models at 16 GUI pixels and at 32 GUI pixels. Its capture was read back visually. The clean production build and 152 JVM tests pass; all five sprite bounds/alpha audits, gallery embedding checks, release verification and strict wiki checks pass. Gameplay server suites are not repeated for this texture-packing-only fix. Forge is unchanged.

[Native capture](../images/damaged-parts-0.44.3.png) · [Reproducible packing and audit](../../art/inventory-icons/README.md).
