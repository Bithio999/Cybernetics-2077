# Development preview archive

## Blackwall and approach — 0.47.0

[Watch the folds in motion](media/blackwall-motion-0.47.0.mp4) · [Full wall](images/net-0.47.0/front.png) · [Ingress terminal](images/net-0.47.0/terminal.png) · [Along the wall](images/net-0.47.0/edge.png) · [Spire and skyline](images/net-0.47.0/spire.png) · [Contact](images/net-0.47.0/crossing-contact.png) · [Arrival](images/net-0.47.0/crossing-arrival.png)

The screenshots show Minecraft gameplay. The 10-second clip samples the mod’s exterior renderer at 30 frames per second with a fixed camera and the shipped ambience. It excludes the HUD, player and world blocks.

## Blackwall and encounters — 0.46.0

[Listen to the 40-second sound preview](media/net-audio-0.46.0.mp3) · [Wave dividing around cover](images/net-0.46.0/parting.png) · [Sheltered view](images/net-0.46.0/shelter.png) · [Closed](images/net-0.46.0/closed.png) · [Open](images/net-0.46.0/open.png) · [Closing](images/net-0.46.0/warning.png) · [Anchored](images/net-0.46.0/anchor.png)

The audio preview mixes the shipped sounds into a short sequence. It starts with the Blackwall, authentication and crossing, then moves to PALINODE at 0:16, MERCATOR at 0:26 and VORAX at 0:31. In play, distance, cover and your volume settings affect the mix. The screenshots come from the Minecraft client.

## Rogue AI models — 0.45.0

[In-game motion](media/rogue-ai-0.45.0.mp4) · [PALINODE](images/net-0.45.0/palinode.png) · [Scanner view](images/net-0.45.0/palinode-scanner.png) · [MERCATOR carrying a packet symbol](images/net-0.45.0/mercator-packet.png) · [VORAX on patrol](images/net-0.45.0/vorax.png) · [VORAX under Anchor](images/net-0.45.0/vorax-held.png)

Minecraft client captures at 1280×720. The silent 20 fps video uses the standalone mod. The screenshots include TaCZ and TaCZ Tweaks. The fixture arranges the camera and encounter states. Run the NeoForge client review with `-PcompatClientReview -PcompatRogueModelsReview` against a disposable review world.

## Damaged-part icons — 0.44.3

[All five tiers at native inventory size and enlarged size](images/damaged-parts-0.44.3.png). Actual registered item models captured in Minecraft. Each texture has identical 24×21 visible bounds on a 32×32 canvas. Original artwork and tier colours are retained; atlas label fragments no longer affect packing.


## VORAX cover access — 0.44.1

[Relocated screens](images/vorax-cover-0.44.1/vorax-accessible-cover-overview.png) · [Outer-side shelter reached by real walking](images/vorax-cover-0.44.1/vorax-outer-shelter-first-person.png).

The client fixture uses actual forward input from a Phase Shift landing, rather than teleporting along the route. Server pathfinding separately checks all fifteen screens. [Implementation and scope](development/VORAX-COVER-ACCESS-0.44.1.md).


## Encounter routes, cover and tool feedback — 0.44.0

Native client captures with TaCZ and TaCZ Tweaks installed. Positions are arranged between uploads; these validate visuals and input, rather than manual encounter difficulty.

[PALINODE cover shadow](images/net-0.44.0/palinode-cover-shadow.png) · [Sheltered view](images/net-0.44.0/palinode-sheltered.png) · [Scanner action prompt](images/net-0.44.0/automatic-scanner-read.png).

[MERCATOR first row](images/net-0.44.0/mercator-routes.png) · [Second row](images/net-0.44.0/mercator-gate-row-2.png) · [Third row](images/net-0.44.0/mercator-gate-row-3.png) · [Completed terminal positions](images/net-0.44.0/mercator-delivered.png).

[VORAX thinner cover](images/net-0.44.0/vorax-thin-cover.png) · [Selecting a node at 33 blocks](images/net-0.44.0/phase-shift-33m.png) · [Successful Phase Shift acknowledgement](images/net-0.44.0/phase-shift-complete.png).

[Implementation](development/NET-ENCOUNTER-POLISH-0.44.0.md) · [Results and scope](review/results/net-encounters-0.44.0.json).


## Recall, delivery and automatic scanning — 0.43.0

[PALINODE replay](images/net-trials-0.43.0/palinode-replay.png) · [Corruption wave](images/net-trials-0.43.0/palinode-corruption-wave.png) · [Automatic scanner data](images/net-trials-0.43.0/automatic-scanner-read.png) · [Restored archive](images/net-trials-0.43.0/palinode-restored.png).

[MERCATOR lanes and gates](images/net-trials-0.43.0/mercator-routes.png) · [Packet label](images/net-trials-0.43.0/mercator-packet-data.png) · [Carrying](images/net-trials-0.43.0/mercator-carrying.png) · [Deliveries complete](images/net-trials-0.43.0/mercator-delivered.png) · [VORAX automatic seal read](images/net-trials-0.43.0/vorax-automatic-seal-read.png).

The native fixture exercises actual scanner reads and Link clicks, queued completion of all recall rounds and matching deliveries, and typed component plus original inventory return. Test positions are arranged between uploads. These software OpenGL captures verify presentation and execution, not manual difficulty or hardware performance.

## Segmented encounter boss bars — 0.42.1

[Full PALINODE bar](images/net-hud-0.42.1/palinode-0.png) · [One objective completed](images/net-hud-0.42.1/palinode-1.png) · [Two MERCATOR transfers completed](images/net-hud-0.42.1/mercator-2.png) · [VORAX seals released / cache still required](images/net-hud-0.42.1/vorax-3.png) · [Architecture secured](images/net-hud-0.42.1/vorax-secured.png) · [320×240 GUI](images/net-hud-0.42.1/boss-bar-small.png).

Native rendering fixture captures server-seeded progress snapshots, rather than playing through the encounters. All three bars start full and drain right to left: three, two, one and zero segments remain after zero, one, two and three completed objectives. VORAX's empty bar retains the cache-extraction prompt. The old top-right panel is absent; integrity remains at the left and trace appears in the existing guide/scanner. All 36 segment-centre pixel samples across twelve native captures match the expected AI colour or empty background. Software OpenGL is not a hardware benchmark.

## Open VORAX hunting shaft and Phase Shift — 0.42.0

[Native hunting motion](media/vorax-hunt-0.42.0.mp4) · [Open cylindrical shaft](images/net-0.42.0/vorax-cylindrical-arena.png) · [Articulated body](images/net-0.42.0/vorax-articulated-body.png) · [Phase Shift scanner](images/net-0.42.0/phase-shift-scanner.png) · [Arrival pad](images/net-0.42.0/phase-arrival.png) · [Secured architecture](images/net-0.42.0/vorax-architecture-secured.png).

Five staggered ring decks rise 56 blocks inside glowing circular rails and vertical accents, with open sides. The virtual Phase Shift program links fifteen safe landing pads. VORAX follows variable nearby spline routes and keeps a short last-seen search memory; its segmented body follows actual head history with travelling undulation. The native fixture exercises real scanner uploads, all seals, extraction and inventory/component return.

The silent motion clip contains 200 native frames over ten seconds at 20 fps, 854×480. Captured with software OpenGL; it is not a hardware benchmark or a two-machine latency test.

## Net rewards and temporal feedback — 0.41.1

[Seals released / cache still required](images/net-fixes-0.41.1/vorax-cache-ready.png) · [Actual scanner cache extraction](images/net-fixes-0.41.1/vorax-extraction.png) · [PALINODE with the shared Sandevistan presentation](images/net-fixes-0.41.1/palinode-shared-time-effect.png).

Native reviews exercise the final cache through a real held-scanner click and verify all typed components on physical return. A separate client review asserts no wound-driven flinch or repeated hurt audio during ongoing MERCATOR debt, and confirms PALINODE activates the Sandevistan presentation without an OS. Captures use software OpenGL, not a hardware benchmark.

## Forbidden implant rework — 0.41.0

[Animated dark tooltip](media/forbidden-tooltip-0.41.0.mp4) · [PALINODE tooltip](images/forbidden-0.41.0/palinode-dark-tooltip.png) · [MERCATOR tooltip](images/forbidden-0.41.0/mercator-dark-tooltip.png) · [VORAX tooltip](images/forbidden-0.41.0/vorax-dark-tooltip.png) · [Small UI](images/forbidden-0.41.0/vorax-tooltip-small.png)

[Optical pursuit without a cyberdeck](images/forbidden-0.41.0/vorax-scanner-pursuit.png) · [Persistent prey marker and damage ramp](images/forbidden-0.41.0/vorax-marked-prey.png) · [Player guide](wiki/forbidden-cyberware.md).

The dark card is the production item tooltip; its surrounding stage is a native review screen. Text stays fixed while scanlines and occasional edge tears animate. The silent clip contains 60 native frames at 20 fps, 1280×720. Software OpenGL is not a hardware performance benchmark.

## Segmented VORAX and vertical infiltration — 0.40.0

[12-second native patrol preview](media/vorax-serpent-0.40.0.mp4) · [Vertical layout](images/net-0.40.0/vorax-surveillance.png) · [Snake profile](images/net-0.40.0/vorax-serpent-profile.png) · [Bridge view](images/net-0.40.0/vorax-serpent-bridge.png) · [Patrol held through the scanner](images/net-0.40.0/vorax-patrol-held.png)

One 24-segment geometric serpent follows a constant-speed three-dimensional patrol. The vision cone follows its head and is blocked by real geometry. Half-step ramps lead to terraces and a high catwalk; the overhead bridge provides an alternative route and cover underneath. Three seals occupy different heights before the upper cache can be extracted. [Player guide](wiki/rogue-ai-encounters.md#vorax--the-segmented-serpent).

The silent clip uses two native tracking views at 20 fps, 854×480. It demonstrates animation and layout; it is not a hardware benchmark.

## Contact transfer and distinct AI encounters — 0.39.0

[Native crossing video](media/net-crossing-0.39.0.mp4) · [Before transfer](images/net-0.39.0/crossing-contact.png) · [Arrival with continued contact](images/net-0.39.0/crossing-arrival.png)

The avatar holds still against the membrane, transfers once under interference, and arrives facing the reverse side with its hand still raised. The native capture is silent; the game also plays a transfer cue.

[Archive islands](images/net-0.39.0/palinode-gallery.png) · [Archive scanner](images/net-0.39.0/palinode-scanner.png) · [Contract bays](images/net-0.39.0/mercator-vaults.png) · [Signed ledger](images/net-0.39.0/mercator-ledger.png) · [Surveillance route](images/net-0.39.0/vorax-cover-route.png) · [Watchers and cover](images/net-0.39.0/vorax-surveillance.png)

PALINODE uses stepped memory islands and longer sequences; MERCATOR uses separated contract vaults with signed conditions; VORAX uses sweeping watchers, real cover, blind-side severing and a final cache. [Player guide](wiki/rogue-ai-encounters.md).

## Blackwall folds and open courtyard — 0.38.0

[30-second native motion preview](media/blackwall-motion-0.38.0.mp4) · [Frontal view](images/net-0.38.0/blackwall-frontal.png) · [Oblique view](images/net-0.38.0/blackwall-oblique.png)

The membrane has locally rolling lips, smaller pressure ridges, lateral shear, opposing currents, beaded fibres and sparse cool crest highlights. The crossing corridor remains calm. The two tall foreground pillars are removed in new and loaded existing chunks; the remaining spires have complete luminous frames outside all four block faces.

[Pillar: front/east](images/net-0.38.0/pillar-left-front-east.png) · [Pillar: back/west](images/net-0.38.0/pillar-left-back-west.png) · [Right pillar: front/east](images/net-0.38.0/pillar-right-front-east.png) · [Right pillar: back/west](images/net-0.38.0/pillar-right-back-west.png)

The silent video uses two fixed camera positions, 15 seconds each, at 20 fps. It is native Minecraft footage, not the reference video or a hardware performance benchmark.

## Net scanner and Blackwall motion (0.37.0)

[Wall motion video](media/blackwall-motion-0.37.0.mp4) · [Player guide](wiki/the-net.md) · [Implementation](development/NET-SCANNER-0.37.0.md)

Silent 5-second, 854×480 native frame capture. The camera stays fixed while localized pressure fronts displace the membrane. This is an animation review, not a hardware performance benchmark.

[Quiet HUD and wall](images/net-0.37.0/blackwall-pressure-2.png) · [Scanner](images/net-0.37.0/net-scanner-inspect.png) · [Upload indicator](images/net-0.37.0/net-anchor-upload.png) · [PALINODE](images/net-0.37.0/palinode-archive.png) · [MERCATOR](images/net-0.37.0/mercator-signed-ledger.png) · [VORAX](images/net-0.37.0/vorax-exposed-thread.png)

## The Net and Forbidden Cyberware (0.36.0)

[Player guide](wiki/the-net.md) · [Encounters](wiki/rogue-ai-encounters.md) · [Implementation](development/FORBIDDEN-CYBERWARE-0.36.0.md)

Native 854×480 captures from the integrated Minecraft client, including durable physical recovery and actual fabrication.

[Chair](images/forbidden-0.36.0/netrunning-chair.png) · [Connect](images/forbidden-0.36.0/chair-interface.png) · [PALINODE](images/forbidden-0.36.0/palinode-source-anchored.png) · [MERCATOR](images/forbidden-0.36.0/mercator-signed-ledger.png) · [VORAX](images/forbidden-0.36.0/vorax-prediction.png) · [Fabrication](images/forbidden-0.36.0/forbidden-fabrication.png)

## Ultimate quickhacks (0.34.0)

[Player guide](wiki/quickhacks.md) · [Implementation](development/ULTIMATE-QUICKHACKS-0.34.0.md)

![Ultimate scanner programs](images/ultimate-scanner.png)

[Shutdown](images/system-collapse.png) · [Self-attack override](images/suicide-windup.png) · [Hostility override](images/cyberpsychosis-override.png) · [Detonation with intact glass/TNT](images/detonate-grenade.png) · [Player shutdown](images/player-shutdown.png)


Older captures and implementation history are kept here for contributors. **[Current player wiki](wiki/index.md)** pages include the relevant screenshots and videos beside the item they describe.


## Gorilla Arms punch motion (0.33.1)

[Watch the revised native punches](media/gorilla-arms-0.33.1.mp4) · [Player guide](wiki/gorilla-arms.md) · [Implementation and scope](development/GORILLA-PUNCHES-0.33.1.md)

Silent native 854×480 recording. The hands turn into contact, elbows extend, the supporting fist stays in guard, and the striking arm follows a separate recovery arc. The finger roots also close the fingertips over the palm.

![Revised punch contact](images/gorilla-0.33.1/gorilla-jab.png)

[Ready](images/gorilla-0.33.1/gorilla-ready.png) · [Strong punch](images/gorilla-0.33.1/gorilla-heavy-contact.png) · [Guard](images/gorilla-0.33.1/gorilla-block.png) · [Third person](images/gorilla-0.33.1/gorilla-third-person.png)

## Gorilla Arms (0.33.0)

[Watch the native gameplay preview](media/gorilla-arms-0.33.0.mp4) · [Player guide and tier stats](wiki/gorilla-arms.md) · [Reference review](research/gorilla-arms/README.md)

Direct silent 854×480 recording: mechanical finger-flex deployment, alternating light punches, strong windup/release, blocking, third person, four variants, NPC fist contacts and Sandevistan. Minecraft's native player skin remains attached to rigid jointed arms.

![Readied Gorilla Arms](images/gorilla-0.33.0/gorilla-ready.png)

[Draw](images/gorilla-0.33.0/gorilla-deploy-open.png) · [Jab](images/gorilla-0.33.0/gorilla-jab.png) · [Strong punch](images/gorilla-0.33.0/gorilla-heavy-contact.png) · [Guard](images/gorilla-0.33.0/gorilla-block.png) · [Third person](images/gorilla-0.33.0/gorilla-third-person.png) · [Cyberware menu](images/gorilla-0.33.0/gorilla-cyberware-menu.png)

## Monowire arm proportions (0.32.2)

The first-person arms now keep their original proportions throughout charging. Native captures include charge rise, held charge, release and follow-through.

![Held charge with corrected arm proportions](images/monowire-0.32.2/monowire-charge.png)

[Charge rise](images/monowire-0.32.2/monowire-charge-rise.png) · [Release](images/monowire-0.32.2/monowire-release.png) · [Follow-through](images/monowire-0.32.2/monowire-follow-through.png) · [Third-person charge](images/monowire-0.32.2/monowire-third-person-charge.png)

## Cooldown dock (0.32.1)

Native in-game HUD captures: icon-based actions, a quieter automatic row, charge markers and a live battery gauge. The dock wraps at smaller UI sizes and leaves the vanilla hotbar clear.

![Active implants and automatic cooldowns](images/cooldown-dock-0.32.1/cooldown-dock-active.png)

[Ready](images/cooldown-dock-0.32.1/cooldown-dock-ready.png) · [Recharging](images/cooldown-dock-0.32.1/cooldown-dock-recharging.png) · [Small UI](images/cooldown-dock-0.32.1/cooldown-dock-small.png) · [Berserk model swap](images/cooldown-dock-0.32.1/cooldown-dock-berserk.png)

## Charged Monowire framing (0.31.1)

Straighter raised forearms and corrected camera-space shoulder anchoring through charge, release and follow-through. Direct silent native capture, 854×480.

[Watch the updated motion](media/monowire-charge-0.31.1.mp4) · [Player guide](wiki/monowire.md)

![Held charge](images/monowire-0.31.1/monowire-charge.png)

[Release](images/monowire-0.31.1/monowire-release.png) · [Follow-through](images/monowire-0.31.1/monowire-follow-through.png) · [Third person](images/monowire-0.31.1/monowire-third-person-charge.png)

## Monowire reference rework (0.31.0)

Grip-and-pull deployment, alternating basic cuts, overhead charged lash and inertial filament, recorded directly from the running integrated client. Silent 854×480/60fps X11 capture; no generated or interpolated frames.

[Watch deployment and attacks](media/monowire-reference-rework-0.31.0.mp4) · [Player guide](wiki/monowire.md) · [Reference observations](research/monowire/README.md#user-supplied-deployment-and-attack-references)

![Charged overhead stance](images/monowire-0.31.0/monowire-charge.png)

[Draw](images/monowire-0.31.0/deployment-draw.png) · [Sweep](images/monowire-0.31.0/monowire-sweep.png) · [Third person](images/monowire-0.31.0/monowire-third-person-sweep.png)

## Stronger cyberpsychosis (0.31.0)

Later-stage scanner deterioration, movement/attack bursts and persistent progression, captured with TaCZ/Tweaks installed.

![Stage 3 motor episode](images/cyberpsychosis-0.31.0/stage-three-motor-fault.png)

[Stage 2 scanner](images/cyberpsychosis-0.31.0/stage-two-scanner.png) · [Player guide](wiki/cyberpsychosis.md)

## Cyberpsychosis (0.30.0)

Native client captures of real stage transitions, the neural-status display, clinic medication purchase, permanent installation locks and scanner interference. The same review exercises real motor displacement, melee damage and death/respawn persistence.

![Peak scanner interference](images/cyberpsychosis-0.30.0/stage-three-motor-fault.png)

[Stage 1](images/cyberpsychosis-0.30.0/stage-one-status.png) · [Cyberware viewer](images/cyberpsychosis-0.30.0/overload-viewer.png) · [Locked installation](images/cyberpsychosis-0.30.0/stage-two-install-lock.png) · [Medicine](images/cyberpsychosis-0.30.0/immunoblocker-shop.png) · [Player guide](wiki/cyberpsychosis.md)

## Monowire (0.29.0)

Native integrated-client captures: animated wrist receivers and reels, three-hit sweeps, charged contact, four elemental variants, the actual control-chip menu, third-person presentation and Sandevistan. These are Minecraft screenshots; the Blender source is in `art/monowire`.

![Deployed Monowire](images/monowire-0.29.0/monowire-ready.png)

[Charged lash](images/monowire-0.29.0/monowire-charged-lash.png) · [Control-chip editor](images/monowire-0.29.0/monowire-payload.png) · [Third person](images/monowire-0.29.0/monowire-third-person-sweep.png) · [Player guide](wiki/monowire.md)

## Sandevistan trails (0.15.1)

Longer eleven-stop spectrum, movement reversal through the previous poses, and a return to first person. Direct silent X11 capture; no generated or interpolated frames.

[Watch the updated trail](media/sandevistan-trails-0.15.1.mp4) · [Player guide](wiki/dynalar-sandevistan.md)

![Long spectrum trail](images/sandevistan-long-trails.png)

[Stationary third person](images/sandevistan-stationary.png) · [Camera inside a saved pose](images/sandevistan-camera-clear.png)

## Dynalar Sandevistan (0.15.0)

Native footage of activation, first-person Mantis echoes and colored textured pose trails. Includes the real integrated-server player and a tracked scripted second runner. The silent recording is captured at 960×540; it is not an offline render or a two-computer latency test.

[Watch the native preview](media/sandevistan-native-preview.mp4) · [Implant guide](wiki/dynalar-sandevistan.md)

![Sandevistan pose afterimages](images/sandevistan-afterimages.png)

[Implant details](images/sandevistan-details.png) · [First-person effects](images/sandevistan-first-person.png) · [Recharge](images/sandevistan-recharge.png)

## Cyberware expansion (0.14.0)

Fourteen new implant families, captured with Minecraft’s native item renderer. The review installs both loadouts using real bench transactions, opens Self-ICE’s detail page, and confirms a fatal hit restores the actual integrated-server player’s HP and synchronizes Second Heart’s cooldown.

![Fourteen new implants](images/cyberware-0.14-catalogue.png)

[Installation](images/cyberware-0.14-bench.png) · [Self-ICE](images/cyberware-0.14-self-ice.png) · [Medical loadout](images/cyberware-0.14-medical.png) · [Revival](images/cyberware-0.14-second-heart.png) · [Player guide](wiki/cyberware.md)

## Enhanced mobs and salvage (0.13.0)

Actual native entity models with the new animated plating/circuit layers, all five part item models, and real ripperdoc stock with separate normal and salvage purchases.

![Chromed mobs and salvage](images/chromed-mobs-and-salvage.png)

[Discount menu](images/ripperdoc-salvage-discount.png) · [Trade tooltip](images/ripperdoc-salvage-tooltip.png) · [Minimum-size shop](images/ripperdoc-salvage-small.png) · [Player guide](wiki/enhanced-mobs.md)

## Raven and six quickhacks (0.12.0)

Captured from the actual game: installation through the bench, the Raven-specific chip editor, Operating System page, all six scanner entries and program-specific uploads. [Costs and effects](CYBERWARE.md#additional-quickhacks).

![Six loaded programs](images/raven-six-program-loadout.png)
![Scanner selection](images/scanner-six-quickhacks.png)

[Raven OS page](images/raven-operating-system.png) · [Overheat upload](images/quickhack-overheat-upload.png) · [Contagion spread](images/raven-contagion-spread.png) · [Synapse upload](images/quickhack-synapse-upload.png) · [Raven daily stock](images/raven-ripperdoc-stock.png)

## Daily ripperdoc stock (0.11.0)

Daily selection, live restock countdown and Street Cred quality weighting, captured in Minecraft. Locked tiers are hidden. The starter eye remains guaranteed at SC 0–10.

![Starter stock](images/ripperdoc-daily-stock-starter.png)
![Street Cred 19](images/ripperdoc-daily-stock-sc19.png)
![Street Cred 50](images/ripperdoc-daily-stock-sc50.png)

[Next dawn](images/ripperdoc-daily-stock-dawn.png) · [Rotated-out purchase rejected](images/ripperdoc-daily-stock-stale.png)

## Fixer contract and Street Cred (0.10.0)

Actual native menu, item tooltip and scanner captures from the one-time **First Impressions** delivery. Cargo is digital; the shard authorizes delivery. The scanner route works before optics are installed, without revealing target data. [How to play](VILLAGE-SERVICES.md#first-impressions).

![Fixer offer](images/contract-offer.png)
![Hoverable contract details](images/contract-shard-tooltip.png)
![Scanner navigation](images/contract-scanner-route.png)
![Stock gated by Street Cred](images/ripperdoc-street-cred.png)

[Active contract](images/contract-active.png) · [Completion dialogue](images/contract-complete-dialogue.png) · [Completed dossier at minimum resolution](images/contract-completed-small.png)

## Classic and slim skins

The review switches the local player's loaded skin to Minecraft's built-in Steve and Alex skins to verify live texture and model changes. These textures are supplied by Minecraft and are not bundled in the mod.

| Classic model | Slim model |
| --- | --- |
| ![Classic Steve skin](images/player-skin-wide.png) | ![Slim Alex skin](images/player-skin-slim.png) |

[Outer layers enabled](images/player-skin-layers-enabled.png) · [Outer layers disabled](images/player-skin-layers-disabled.png)

## Cyberdeck and Mantis Claws

[Deployment, combo, charged lunge and retraction](media/mantis-claws.mp4) · [Short Circuit upload](media/short-circuit.mp4)

![Cyberdeck quickhack sockets](images/cyberdeck-loadout.png)

![Short Circuit scanner](images/short-circuit-scanner.png)

![Target-mounted upload chip](images/short-circuit-upload.png)

![Mantis Claws in first person](images/mantis-first-person.png)

The 0.5.8 blades use the [original Blender model](../art/mantis/README.md). The lower support angles backward and upward, then the shorter cutting section points forward from its hinge. The mount and linkage retain their size, while the housing is deeper and wider and the cutting section is shorter. Eight independent covers lift and shift away to expose the harness. The covers start opening before the folded support and receiver rise together; the palm and hand stay closed. The gameplay clips above use this model.

![Mantis Claws in third person](images/mantis-third-person.png)

![Connected arm during a cut](images/mantis-cut.png)

These are native Minecraft captures. The hatch and mount sit on the **dorsal side** of each forearm. The mount faces up and the blades point forward past the hands. The recess has an opaque backing; the rest of the arm remains closed. Player skin and sleeve pixels follow the articulated panels; the blade has a tapered mesh, separate bevels, fuller, serrated heel and articulated hinge.

## Quickhack management

[Watch quickhack editing from the cyberware menu](media/quickhack-management.mp4)

Select your installed Operating System, then **Manage Quickhacks**. Implant installation is available at ripperdoc clinics and the bench.

![Quickhack action on the OS page](images/cyberware-quickhack-entry.png)

![Server-backed quickhack loadout editor](images/cyberware-quickhack-editor.png)

![32px equipment sprites](images/equipment-icons.png)

[Watch the distal tip retract and extend in a native close-up](media/mantis-mechanism.mp4)

![Dorsal mounts and closed forearms](images/mantis-dorsal-ready.png)

The current Mantis clips are native 960×540 recordings exported at 30 fps. They use a recording profile without per-tick screenshot capture, which caused stalls in the earlier preview. Full-size diagnostic screenshots are collected separately.

[Watch the segmented forearm opening from a fixed native close-up](media/mantis-forearm-panels.mp4)

![Separate forearm covers and exposed wiring](images/mantis-forearm-quarter.png)

The 0.5.8 captures show overlapping cover opening and shared support/receiver rise, a backward carriage slide, then forward blade unfolding. The first-person weapon lens and hand framing are adjusted against the supplied Cyberpunk video. World FOV remains unchanged.

## Lower first-person stance (0.5.9)

The ready hands sit near the bottom corners rather than floating in the centre of the view. The upper arms continue below the bottom edge, with the forearms angled forward. The supplied Cyberpunk physical-blade video guides the idle framing; deployment still lifts into view for inspection. This changes only first-person placement, retaining the segmented covers, shared lift and backward housing slide from 0.5.8.

## Reference-based first-person stance (0.5.10)

The first-person rig now has its own resting shoulder angles, outward forearm presentation, a slightly higher off hand and a wider 68° vertical weapon lens. The hands remain visible and the blade profiles occupy the outer sides of the screen, rather than forming a narrow triangle over the crosshair. A smooth camera-space anchor keeps the upper arm ends below the viewport through cuts and charging. Player skin, physical implant size and third-person animations are unchanged. The supplied Cyberpunk clip’s physical-blade idle holds guide the composition; the world FOV setting remains independent.

![First-person strike with the revised stance](images/mantis-first-person-cut.png)

## Slight inward rotation (0.5.11)

Both first-person arms roll 7° inward from the 0.5.10 stance. The hand anchors, asymmetric placement, weapon FOV and implant size stay the same. The current clips and screenshots show this adjustment.

## Further inward rotation (0.5.12)

Both first-person arms roll another 10° inward from 0.5.11, for a total of 17° inward from the 0.5.10 stance. The existing hand anchors, asymmetric placement, weapon FOV and implant size are retained. The current screenshots and clips show this pose.

## Stronger inward forearm roll (0.5.13)

Both forearms roll another 30° inward from 0.5.12. The tops of the forearms and dorsal mounts face upward more directly. The existing hand anchors, weapon lens and arm-aim directions remain in place. The current screenshots and clips show this pose.

## Slightly lower ready pose (0.5.14)

The first-person ready pose sits a little lower. A 0.025-block downward offset blends in with deployment after the shoulder-visibility correction, preserving the selected inward roll and weapon lens. The current clips and screenshots show this position.

## Combat, lunge and idle motion (0.6.0)

[Attack and lunge preview](media/mantis-attacks.mp4) · [First- and third-person idle preview](media/mantis-idle.mp4)

Light attacks alternate cross-body cuts, then use a rising third strike. The other hand guards; sliding blade sections change length through each action. The lunge has a rearward pull, a forward drive and recovery timed to contact. Idle motion is deliberately small. The third-person guard places each mechanism outside the chest and keeps the shoulders attached. The existing first-person ready framing remains the baseline beneath the idle movement.

![Reworked cross-body cut](images/mantis-first-person-cut.png)

![Reeled-back lunge wind-up](images/mantis-windup.png)

![Forward lunge strike](images/mantis-lunge.png)

![Wider third-person guard](images/mantis-detail.png)

## Momentum and selected items (0.6.1)

The lunge hands its remaining velocity back to normal Minecraft movement rather than forcing a stop. Selecting a hotbar item or browsing inventory leaves deployed claws out. Stored hand items are inactive until the claws retract; their attributes and enchantments do not affect the Mantis attacks. Deployment still requires empty hands. The current combat preview includes an enchanted sword selected while using the claws.

## Cyberware tiers (0.7.0)

Basic Kiroshi Optics, Militech Paraline and Mantis Blades now support tiers 1–5. These captures show a native tier-5 bench installation, an eight-socket chip editor with Short Circuit in its final socket, the equipment viewer and the scanner’s 12 RAM cells. The client review also uploaded the program and verified 26.4 electrical damage.

![Tier-5 installation](images/tier-five-bench.png)

![Tier-5 chip editor](images/tier-five-cyberdeck.png)

![Tier-5 Paraline detail](images/tier-five-viewer.png)

![Tier-5 scanner](images/tier-five-scanner.png)

## Cyberware expansion (0.8.0)

Fourteen new families use their researched starting tiers and continue through tier 5. [Controls and tier values](IMPLANTS.md). The native review installs a netrunner loadout at exactly 100 capacity and a Berserk loadout at 97, then exercises retained enemy highlights, healing, Berserk’s health floor, Camo and both leg implants. The hands system remains empty.

[Watch the native expansion preview](media/cyberware-expansion.mp4)

![Netrunner loadout](images/expansion-netrunner-overview.png)

![Ex-Disk details](images/expansion-ex-disk.png)

![Epimorphic Skeleton details](images/expansion-epimorphic-details.png)

![Clairvoyant scanner with 18 RAM](images/expansion-clairvoyance.png)

![Retained highlight after closing scanner](images/expansion-retained-highlight.png)

![Berserk implant details](images/expansion-berserk-details.png)

![Blood Pump and active-implant HUD](images/expansion-blood-pump.png)

![Optical Camo active](images/expansion-optical-camo.png)

![Charged ankle jump](images/expansion-charged-jump.png)

## Village services (0.9.0)

Native Minecraft captures, including vanilla village jigsaw/chunk placement on flat review terrain. The references are documented in [building notes](research/VILLAGE-SERVICES.md).

![Services in a village](images/village-services.png)

| Small clinic | Rare two-storey clinic |
| --- | --- |
| ![Small clinic](images/clinic-small-exterior.png) | ![Large clinic](images/clinic-large-exterior.png) |

[Small clinic interior](images/clinic-small-interior.png) · [Upper treatment floor](images/clinic-large-surgery.png) · [Rear service wall](images/clinic-large-rear.png)

| Afterlife exterior | Bar |
| --- | --- |
| ![Afterlife](images/afterlife-exterior.png) | ![Bar](images/afterlife-bar.png) |

[Fixer booth](images/afterlife-booth.png) · [Fixer dossier](images/afterlife-fixer.png)

| Purchase | Install |
| --- | --- |
| ![Purchase](images/ripperdoc-purchase.png) | ![Install](images/ripperdoc-install.png) |

[Installation at the minimum 320 × 240 GUI size](images/ripperdoc-install-compact.png) · [Guide](VILLAGE-SERVICES.md)

## Afterlife and clinic corrections (0.9.1)

The [primary location artist and original concept designs](research/VILLAGE-SERVICES.md) guide the industrial entrance, pipe bands, inset service bays, chamfered island counter and luminous canopy. These are native Minecraft captures on the review terrain.

| Entrance by day | Entrance by night |
| --- | --- |
| ![Afterlife entrance](images/afterlife-exterior.png) | ![Afterlife at night](images/afterlife-exterior-night.png) |

[Rear elevation](images/afterlife-rear.png) · [Island bar and continuous light channels](images/afterlife-island-bar.png) · [Illuminated canopy](images/afterlife-bar.png)

![Suspended clinical task light and neutral room lighting](images/clinic-small-interior.png)

![Four distinct resident skins and native body models](images/city-residents.png)

The character sheet uses Minecraft's inventory entity renderer as a test fixture. It is not a new player-facing menu.

![Furniture inventory icons](images/city-block-icons.png)

[Held surgical chair](images/held-surgical-chair.png) · [Held wall block](images/held-reinforced-panel.png) · [Held sign](images/held-afterlife-sign.png). Native checks measure every furniture item's baked bounds in all seven display contexts.

Credit chips now deposit **100 eddies**. Existing placed buildings retain their layout; generate or place a new copy to inspect the architectural changes.

## NeoForge 0.23.0 — hands and services

Native in-game captures: [Ricochet preview](images/neo023-gun-ricochet.png) · [Smart Link](images/neo023-smart-lock.png) · [Ripperdoc](images/neo023-ripperdoc-shop.png) · [Install](images/neo023-ripperdoc-install.png) · [Bench](images/neo023-bench.png) · [Quickhacks](images/neo023-quickhack-loadout.png) · [Fixer](images/neo023-fixer-board.png) · [Small window](images/neo023-fixer-small.png) · [Iconic Immovable Force](images/neo023-immovable-iconic.png).
