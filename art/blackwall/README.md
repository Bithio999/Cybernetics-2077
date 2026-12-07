# Blackwall assets

`python3 art/blackwall/build.py` exports the original terminal/relay/archive block models, their textures, two 32px inventory sprites, a synthesized low-frequency ambience loop and the breach cue. Requires Pillow, NumPy and ffmpeg. Intermediate WAV files are removed after export.

The continuous Blackwall, floor lattice and static architectural outlines are rendered by `client/net/NetScene` with `shaders/core/blackwall`. PALINODE uses a small procedural faceted construct with smooth orbital bands. GPU buffers are rebuilt on resource reload and reused each frame.

The mod does not bundle the user-provided videos or any extracted Cyberpunk images/audio. [Reference observations](../../docs/research/blackwall/README.md).
