# Blackwall and Net projection — NeoForge 0.35.0

Adds a crafted neural terminal, the Net dimension, an authenticated Blackwall crossing, exposure and extraction, PALINODE's negotiation/combat encounter and a permanent archive cipher. [Player guide](../wiki/the-net.md) · [Direct-reference observations](../research/blackwall/README.md) · [Asset generator](../../art/blackwall/README.md).

## State and recovery

The actual player changes dimensions; no copied player inventories are created. A serialized attachment records the origin and active link before travel. A physical-body entity forwards damage by first extracting the owner and then calling the real player's normal damage pipeline once. Existing hostile targets transfer to the anchor, which also attracts nearby idle vanilla hostiles. Source chunk tickets maintain the anchor while linked.

Avatar death is intercepted separately from physical-body damage. Logout removes visible linked entities and preserves the checkpoint for recovery on login. Exposure overload and void falls have bounded recovery paths. Obstructed origins use a nearby collision-free supported position, loading the return chunk before testing collisions. Missing dimensions and malformed origin identifiers fall back to the Overworld. Bodies and AI constructs verify their UUID against the current session; an unloaded obsolete construct cannot attach itself to a later link.

Only explicit, authenticated contact starts crossing. Walking, flying or externally teleporting across the plane does not grant access. The four-second controlled transition briefly locks movement and new attacks/uses, while the emergency uplink remains available. All entry, relay, breach, echo and archive commands validate prerequisites and/or server-side position. Client packets carry action IDs, not rewards or chosen teleport coordinates.

The first archive reward is persistent and common to both routes. Cipher integration also persists through normal death. Breach attention dispatches at most one separate sentinel per link; defeating it cannot set PALINODE's completion flag.

## Rendering and audio

The membrane, light overlay, floor lattice and spire outlines use four draws over cached static GPU buffers. Fine filament detail, folds and packet motion are shader work. No wall-shaped particle entity cloud or repeated live block construction is used. The bounded chunk generator writes only its current chunk. Buffered world overlays use camera-relative positions without applying the view rotation twice; the render stage already provides that rotation. Labels, a small procedural AI construct and bounded attack warnings add conventional render work. This is not a hardware performance benchmark.

The player's own native arm/skin supplies contact animation, with a red horizontal sweep and blue vertical interlace adapted from the uploaded crossing clip. Material state is restored after the hand pass. PALINODE's warnings use alpha-weighted additive blending so a warning lane does not become an opaque glowing slab.

The low-frequency loop and breach sound are original procedural audio. A single tickable client loop starts silently and fades by distance; it fades out when leaving. Native validation uses OpenAL's null driver to verify scheduling/decoding without requiring a physical audio device. The source audio was analyzed separately; no original game sample is shipped.

## Validation

[Machine-readable results](../review/results/blackwall-0.35.0.json) record the final JVM, standalone server, optional TaCZ/Tweaks, native client, wiki and package checks. Review fixtures are opt-in and excluded from the release.

GameTestServer builds its dimension set from the Flat world preset, so the review-only preset explicitly includes the shipped Net definition. The production JAR verifier rejects that preset. NeoForge FakePlayer's default listener also suppresses actual teleport positions; Net tests use a private in-memory connection with normal positional handling and discard outbound packets. Source fixtures are above unrelated combat fixtures, and asynchronous sentinel lookup waits for chunk/entity visibility rather than assuming immediate tracking.

An early full server run reported the existing native mob/projectile pacing assertion at 12/7 ticks. Its assertions and temporal gameplay code were not weakened. Final rerun outcomes are in the result file. The native review covers a real integrated client and server, not two-machine latency or third-party shader-pack compatibility.

Forge 1.20.1 remains at 0.20.0 with its previous artifact unchanged.
