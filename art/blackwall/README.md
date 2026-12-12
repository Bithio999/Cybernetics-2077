# Blackwall assets

The exterior uses the static meshes in `client/net/NetScene` and the two shaders in `shaders/core/blackwall`. The GPU animates the folds, light fragments, floor and distant silhouettes. No particle entities or extra world blocks are needed. The first-person transfer samples the same membrane at a fixed distance while the destination loads.

Run `python3 art/blackwall/sound.py` with NumPy, SciPy and FFmpeg to regenerate the Net sound bank. The older `build.py` also rebuilds the legacy block props and inventory sprites and needs Pillow.

The mod includes original effects. The supplied clips remain [visual and sound references](../../docs/research/blackwall/README.md).
