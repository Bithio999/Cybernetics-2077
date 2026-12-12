# Blackwall reference study

Target: Cybernetics 2077 **NeoForge 1.21.1**, 0.35.0. Forge is unchanged.

## Primary material reviewed

The user supplied two local MP4s. Frames were extracted and visually inspected from both; their footage and audio are reference material only and are not redistributed in the mod.

- **Standing in front of the Blackwall (Ambience)**, 60.98 s, 1920×1080, approximately 59.94 fps. Reviewed a nine-frame sequence sampled every four seconds, then the audio's spectral distribution.
- **V goes beyond the Black Wall**, 26.01 s, 1920×1080. Reviewed a nine-frame sequence sampled every three seconds.
- Supporting original-game still: [Transmission scene, PlayCentral](https://www.playcentral.de/wp-content/uploads/2023/09/Blackwall-in-Cyberpunk-2077-a.jpg). The wiki's Blackwall captures are our native Minecraft rendering, not this still.

YouTube playback was unavailable in this environment; the uploaded MP4s provided the direct animation reference. Search-result snippets and third-party mod screenshots were not treated as evidence of canonical animation.

## Appearance

The boundary reads as a vast woven curtain rather than a flat red portal. Fine vertical fibers overlap larger, slowly moving folds. Dark gaps are essential; magenta, deep red and cool blue occupy different patches. White highlights are sparse. The floor contains a red point lattice with more diffuse illumination near the wall. Motion is continuous and restrained while standing still.

The shader separates broad surface color, fine filaments, hairline fibers, slow fold deformation, packet seams and a modest additive light pass. Screen-space derivatives reduce distant filament aliasing. The floor and server-spire outlines use static GPU meshes; detail does not spawn particle entities or continually place blocks.

## Crossing

The useful reference sequence is approximately:

| Time in supplied crossing clip | Observation | Adaptation |
| --- | --- | --- |
| 0–9 s | Approach and look at the membrane | Physical walk to a narrow authorized touch zone |
| 12 s | Left hand reaches into the boundary; thin horizontal red sweep | Native player-skin arm, eased reach, short red sweep |
| 15 s | Blue-white vertical layers interlace the arm/image | Layered blue vertical interference and surface response |
| 18–21 s | Red Old Net resolves through the distortion | Brief dark/red transition, controlled walk through the existing surface |
| 24 s | Looking back reveals the same blue/pink curtain | Two-sided membrane remains in place |

There is no invented circular aperture or conventional portal-hole opening. Minecraft's rigid player arm and first-person projection are retained; the cinematic animation is adapted, not claimed to reproduce the original skeletal rig.

## Ambience

A mono analysis of the 61-second ambience found approximately 97.6% of measured energy below 500 Hz. Broad resonances were near 42, 53, 107, 171 and 374 Hz. This supports a low, filtered rumble with slow modulation, rather than high-frequency static.

`art/blackwall/build.py` creates an **original 32-second periodic sound bed** using seeded frequency-domain noise and those broad low-frequency regions, plus an original five-second breach sound. No samples from the game are included. One tickable client loop fades toward the wall and out on disconnect; it can begin silently, which is required by its zero-volume fade-in. Playback uses the Ambient/Environment slider.

## Original gameplay

The finite platform layout, prerequisites, exposure balance, authentication and PALINODE encounter are original Minecraft gameplay. PALINODE is not represented as an existing Cyberpunk character. Its cross/disk attacks capture an aim point before striking, with forty ticks of warning. A separate sentinel responds to repeated breach attempts and cannot unlock PALINODE's archive.

Projection uses the actual player and inventory, with a damage-forwarding physical anchor. It does not clone inventories. Recovery is serialized before dimension travel; interrupted links return to their saved origin, using a collision-free nearby position if the origin is obstructed. An avatar defeat extracts instead of causing ordinary inventory loss. Physical-body damage first extracts, then runs the real player's damage pipeline once.

## Full ambience re-review for 0.37.0

The original 60.98-second uploaded ambience clip was re-extracted at two-second intervals across the full duration and inspected as two contact sheets. Large asymmetric protrusions repeatedly push toward the observer, with a faster pressure rise and slower recoil. Fine red/purple threads stretch around the lobes; smaller ripples and sparse pale highlights move across the same surface. The shape change is spatial, not merely a scrolling texture. Camera motion in parts of the clip is distinguished from the independently changing wall outline.

The revised original shader adds three staggered, localized pressure fronts, uneven secondary lobes, moving folds, filament advection and tension-dependent highlights. A denser central mesh carries the deformation; the distant perimeter stays coarser. A narrow contact response preserves the hand crossing. The clip itself and extracted official-game frames are not bundled. The original generated sound bed remains in use.

## Fold and flow re-review for 0.38.0

The supplied ambience was inspected again at quarter-second intervals around 10–14 s and half-second intervals around 32–38 s, alongside the full-duration contact sheets. These fixed-angle stretches separate membrane motion from the camera pans. A protrusion develops a bent leading lip and several smaller scalloped ridges. Its highlights run laterally across the crest while nearby strands move in the opposite direction; fine beaded fibres remain identifiable. The crest curls and relaxes rather than uniformly expanding along one axis. Blue/purple regions and sparse pale tips break up the darker red sheet.

The previous adaptation remained dominated by smooth depth swells and a uniform vertical texture drift. The replacement uses tangential as well as depth displacement, a turning lip, smaller crest ridges, independently timed pressure events, and two counter-propagating evolving flow fields. Fibre material remains attached to the sheet; bead/grain motion varies by local current. Derivative-based surface orientation and sparse cool glints emphasize the curled ridges. This is an original procedural Minecraft adaptation of the reference, not a claim that the proprietary game shader was reproduced.

The central crossing corridor (x ±12, height up to 115) has zero ambient geometry displacement. Pressure lives beside or above that region. The native review samples the actual shipped vertex shader using OpenGL transform feedback over 128 seconds to verify that separation, finite bounded vertices, motion on all three axes and continuity at event boundaries. Official footage/audio and extracted frames remain outside the repository.

## Contact transfer correction — 0.39.0

The crossing reference and supplied clarification establish a contact transition, not locomotion through the curtain. The avatar reaches the membrane, interference and a sound mark a single relocation, and wall contact persists at the destination. The previous forward interpolation is removed. The private side now includes the reverse-facing membrane immediately in front of the still-raised native arm; withdrawal occurs after relocation. The membrane's accepted fold shader is retained.

## Exterior study for NeoForge 0.47.0

The ambience clip shows a quiet interval around 27 seconds where the blue and red ribs remain relatively straight. At 16 and 38 seconds, bright horizontal threads cross the vertical weave and scatter at the raised edge. The updated surface uses a second moving layer there. The sparse lights above the wall and the dark space between folds keep the silhouette visible.

In the crossing clip, the floor lights meet the vertical fibres at about 5 seconds. Around 13 seconds a narrow red line touches the raised hand against blue-white fibres. Those cues informed the spacing of the approach lights, the camera-relative lines during transfer and the timing of the red pulse. The skyline and illuminated terminal ring are original navigation details for the Minecraft platform.
