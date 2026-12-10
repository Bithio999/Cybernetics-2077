# Net scanner and Blackwall rework — 0.37.0

Active target: NeoForge 1.21.1 only. Forge remains 0.20.0.

## Flow and authority

Breaching requires Street Cred 50. The chair still escrows physical inventory and body state; it does not grant or enable physical implants. Instead `NetDeck` supplies an independent virtual scanner/deck: eight RAM, two RAM/second regeneration, three sequential uploads, a 28-block server ray test, and Inspect/Link-Sever/Anchor at 0/1/2 RAM with 6/8/12-tick uploads. Anchor retains its eight-second duration and twelve-second recharge.

Packets identify only the selected program. Server checks cover active owner/session, process ray, timing, range, menu state, duplicate requests, RAM and queue limits. RAM is reserved on enqueue and refunded if the process is out of range when its upload completes. Real combat programs, personal decks and cyberware stay disabled. Inspect is still required for verified process data; scanning does not reveal the broker's hidden beneficiary automatically.

The real existing scanner animation, RAM cells, chip silhouettes, data panel, scroll/click controls and overhead queue rendering are reused. Net process targets are geometrical endpoints, not extra mob entities. Their uploads are anchored above the node and clamped below the scanner's RAM section when viewed close up. AI transmission and verified record are separate in the data panel. Integrity and encounter progress appear there while scanning. The exploration HUD is reduced to slim integrity/objective elements, brief subtitles and input hints; it follows the scanner's native status fade.

Default key modifiers are now NONE regardless of TaCZ. Existing explicitly saved bindings remain intact; Controls → Reset uses the new defaults. No hidden override runs against user remappings.

## Scenery and motion

The local approach contains one useful ingress terminal and a bounded courtyard. Obsolete relay paths, archive furniture and shared-area objectives are no longer generated. `NetScenery` incrementally reconciles loaded Net chunks, two per world tick, so existing saves lose obsolete generated apparatus too. It only changes air/known generated construction materials and preserves unrelated blocks. Unloaded chunks are not force-generated for cleanup. Private arena floor bounds remain unchanged.

Pillar outline batches now render in the external courtyard as well as private arenas. Shader clipping separates the two sets. The wall mesh has a dense central grid and a coarse outer perimeter; three staggered pressure fronts have asymmetric lobes, rapid pressure rises, slow recoil, and continuous fold/filament motion. Tension changes highlights and thread appearance. The crossing contact response remains narrow and two-sided. The original ambience MP4 was re-reviewed across its full duration; [reference findings](../research/blackwall/README.md#full-ambience-re-review-for-0370).

AI geometry is no longer a shared core with different orbit colors. PALINODE has an unfolding archive body and mask, MERCATOR a rotating hollow ledger/abacus with contract plates, and VORAX a plated wedge head, jaw and articulated segmented limbs. Mesh topology is cached; motion uses part transforms. There are no particle swarms or additional render entities.

## Verification

The Net server regressions cover the 49/50 gate, obsolete-layout removal, preservation of unrelated blocks, virtual queue/RAM/debounce guards, timed Inspect/Anchor uploads, physical-equipment isolation and interrupted-upload refunds, including solid-cover rejection. Existing physical escrow and Forbidden implant coverage remains.

The native fixture tests actual scanner network uploads for all three programs, captures all three AI silhouettes, and verifies full integrity across crossing, resource reload, sound-loop recovery, static mesh bounds and physical return/fabrication. It also checks that the key factory uses no modifier with TaCZ installed. A silent five-second wall animation is encoded from native frames, at 20 frames/second. The software OpenGL client is not a hardware benchmark or a multi-machine latency test.

Two old combat/visibility test fixtures are isolated above neighboring test walls and targets. No damage/visibility assertions were relaxed; typed fist coverage also asserts the intended target is selected before testing its multiplier.
