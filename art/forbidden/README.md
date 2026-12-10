# Forbidden Cyberware assets

`python3 art/forbidden/build.py` (Pillow) regenerates original 32px sprites, matching wiki icons, the baked two-part Netrunning Chair models/textures, blockstates, loot and its utility recipe. These are original assets; Cyberpunk artwork is not bundled.

The head occupies the placed cell and its foot occupies the facing neighbor. The north-facing model's back is toward positive Z; the seat extends into the north cell. Both cells need overhead clearance. The model is static, without a block entity or per-chair tick/render loop. Its inventory item uses a normal flat sprite.

`python3 art/icon-index/build.py` refreshes the searchable/numbered icon reference after changes. Existing icon numbers remain stable.
