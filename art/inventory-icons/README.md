# Cyberware inventory artwork

`atlas.png` is the authoritative image-generated source for 63 item icons and the mod badge. The illustrations adapt clean pixel art inspired by the colored cyberware inventory-art direction of Cyberpunk 2077: distinct anatomical/electronic silhouettes, ivory shells, red conduits and restrained material highlights. See `reference-sources.json` for visual references and attribution. Reference images themselves are not bundled.

Run `python3 art/inventory-icons/export.py` with ImageMagick 7 and Pillow installed. The manifest fixes the cell-to-registry mapping, so later additions cannot silently shift the atlas. Export crops each cell, removes near-transparent source artifacts, fits its silhouette without stretching, centers it and adds clear padding. Items use 32×32 RGBA; the badge uses 128×128. Alpha is binary to avoid colored edge fringes and translucent noise in generated item models. No texture filtering, renderer, dynamic lighting or per-frame work is added.

The exporter updates existing wiki icon copies as well as Minecraft item textures. Run it after any older art generator that overwrites these sprites. Keep the source atlas unchanged during export; in-game textures are the normalized production files.

The current [icon identity pass](../icon-identity/README.md) overrides selected historical sprites. Run its exporter last when rebuilding artwork.

## Damaged cybernetic parts

The five damaged-part cells include small label fragments above the artwork in the original atlas. Their explicit `contentCrop` bounds in the manifest isolate the existing item artwork **before** fitting; this keeps unrelated pixels from shrinking or vertically displacing the icon. All five use the same 32×32 canvas and visible bounds `(4, 5, 28, 26)` — a centred 24×21 footprint. The Tier 5 texture is unchanged; tiers 1–4 match its established size.

Repack only these five without overwriting the later icon-identity pass:

```sh
python3 art/inventory-icons/export.py --only damaged_cybernetic_part_tier_1 damaged_cybernetic_part_tier_2 damaged_cybernetic_part_tier_3 damaged_cybernetic_part_tier_4 damaged_cybernetic_part_tier_5
```

Export audits dimensions, alpha and visible bounds and writes `damaged-parts-export-report.json`. The release verifier checks the packed textures against that report. Source artwork, item models and tier colours are preserved.
