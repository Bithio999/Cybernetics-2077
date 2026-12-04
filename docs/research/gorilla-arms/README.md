# Gorilla Arms reference review

Reviewed 2026-12-03. Reference media is inspected locally and is not redistributed in the release or repository. Runtime meshes and icons are original work.

## Current item definitions

- [Gorilla Arms](https://gamestegy.com/cyberpunk-2077/wiki/1011/gorilla-arms): Arasaka, Tier 2 onward, 8 capacity, physical/bleeding; the Body-check bonus scales with tier.
- [Thermal](https://gamestegy.com/cyberpunk-2077/wiki/14482/thermal-gorilla-arms), [Electrifying](https://gamestegy.com/cyberpunk-2077/wiki/14491/electrifying-gorilla-arms), [Toxic](https://gamestegy.com/cyberpunk-2077/wiki/14486/toxic-gorilla-arms): thermal/burn, electrical/shock, chemical/poison. Current sources list 7–20% status chance over the available game tiers.
- [Current Gorilla Arms build guide](https://gamestegy.com/post/cyberpunk-2077/389/king-kong-gorilla-arms-melee-build): separates strong attacks/blocking from Body perks such as Quake, Savage Sling and the Relic Jailbreak enhancement.
- [CDPR Update 2.0 notes](https://www.cyberpunk.net/en/news/49060/update-2-1-patch-notes): retrieved page currently describes Update 2.0, melee stamina, revised cyberware and perks. Page content, not its numerical URL, was used to identify the patch context.

The wiki's numeric IDs are not always global item identifiers. An attempted guessed Jailbreak route returned unrelated equipment, so that page was discarded. Fandom returned HTTP 402 and Game8 HTTP 403; no claims here rely on their unavailable pages.

## Gameplay footage actually inspected

Both clips are linked by the build guide and were directly downloadable without YouTube access:

- [Combat showcase, 26.587 seconds](https://cdn.gamestegy.com/posts-videos/gorilla-arms-combat-showcase-cyberpunk-2077.mp4): full clip sampled at two-second intervals, with closer sampling of the opening guard/strong attack.
- [Microgenerator combat](https://cdn.gamestegy.com/posts-videos/gorilla-arms-build-micorgoenerator-shock-combat.mp4): close samples around 6–7.2 seconds show fist extension/recovery and the hand/forearm silhouette. Visible prompts confirm tap/hold attack versus held block.
- [Item silhouette reference](https://cdn.gamestegy.com/cp2077/icons/cyberware/gorilla-arms.png): normal-width forearm with skin, a reinforced wrist and separate mechanical fingers. This informed original Blender geometry and new 32-pixel icon silhouettes.

## Translation into Minecraft

Use a close boxing guard, independent fists, committed strong attack, wrist pistons and finger flex. Tap/hold the attack input for light/strong punches; hold use for frontal melee blocking. Contact frames agree with the server. Fingers remain articulated during draw/relaxation; the implant does not deploy a blade or hatch.

Four variants start at Tier 2, cost 8 capacity, and use 7/10/15/20% effects at mod tiers 2/3/4/5. Vanilla damage, knockback, blocking, bleeding and existing elemental status systems provide the Minecraft equivalents. Distinct knuckle hardware and small local emissions identify elemental types.

The mod has no Body dialogue checks or Cyberpunk perk tree. It does not silently grant Quake, Savage Sling, Jailbreak's radial blast or Limiter Removal as part of the base item. Minecraft damage values/timing are calibrated to the other cyberarms rather than copying Cyberpunk's incomparable hit-point totals. Standard weapons keep their original handling when the fists are stowed; TaCZ's own hand meshes are not replaced.

## Punch-motion revision (0.33.1)

Re-inspected the combat showcase at 5.50–6.55 seconds in 70-millisecond steps. These clearer close contacts show alternating forward punches, elbow extension, wrist pronation and quick recovery; the wide samples in the original review were less useful for the motion between contacts. The earlier implementation translated a fist while barely changing its elbow angle and used a reversible outbound/return path.

The revision uses rigid shoulder/elbow bones with a fixed down/out elbow pole and hand-target inverse kinematics. Each fist turns into contact; the supporting hand remains in guard. Separate anticipation, accelerated drive, contact/follow-through and curved recovery have continuous velocities. The native shoulder remains attached in third person; first-person shoulders use dedicated roots below the lens instead of being pushed up/down by the previous generic shoulder guard. Native contact ticks, combat values and inputs are unchanged.
