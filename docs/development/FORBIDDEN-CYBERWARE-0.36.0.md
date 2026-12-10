# The Net and Forbidden Cyberware — 0.36.0

Active target: Minecraft 1.21.1 / NeoForge 21.1.248 / Java 21. Forge remains 0.20.0.

## Player flow

Craft a two-cell Netrunning Chair, connect without personal optics/OS, authenticate at Street Cred 30, then explicitly touch the Blackwall. The existing animated reach, membrane shader and layered ambience remain the entrance. Each link allocates one of 256 non-overlapping arena lanes and chooses an undiscovered signal where possible. Known signals can be selected on later links.

Three original personalities share three tools, rather than requiring a combat build:

- PALINODE reconstructs a demonstrated record, preserving its source with Anchor.
- MERCATOR separates unreliable spoken instructions from inspectable signed beneficiaries. Revised transactions require an anchored ledger.
- VORAX commits predictions to the anchored position; evasion exposes a thread to sever. Hit areas match the bounded cross/disk warnings.

Tool input sends an action only. The server ray-tests the four process nodes, checks range, cooldowns, encounter ownership and state. Legacy combat/reward packets do not grant components. Components are a persistent pending mask until physical return; completion is guarded against repeat awards in the same link.

## Recovery and isolation

`NetProjection` saves physical main/armor/offhand inventory, selected slot, food, XP, effects, health/absorption, air/fire/frozen state, game mode, abilities and attribute instances. Permanent/transient modifier identities are retained. Closing the container precedes the snapshot so carried items are returned by vanilla handling. The avatar is emptied and normalized, then the player file is checkpointed through the server's native save method.

Cyberware operational gates return disabled in the Net; installed items remain stored on their attachment. Incoming avatar damage affects integrity instead of physical HP. Items injected while linked are quarantined until return. Public view packets explicitly omit inventory/body escrow. Return replaces the avatar inventory from the saved snapshot once, clears pending rewards before delivery, and checkpoints the recovered player. Rejoining an interrupted link uses the same recovery path. Physical-body hits restore the player first, then run the original hit through real defenses once.

Outstanding delayed damage blocks entry. Breaking the chair cannot delete escrow. Both chair halves remove their partner, and survival breaking either half yields one chair item. Source chunks stay ticketed while a link is active.

Native review found that packets during the same-dimension transition could briefly trigger the arena boundary rescue. The arrival loads destination chunks and has a bounded grace period; it also clears velocity/fall distance. Subsequent invalid positions are rescued, with a penalty debounce. Native review asserts crossing retains 100 integrity.

## Implants and interactions

All three are Tier 5, use normal categories, participate in capacity/cyberpsychosis, and are restricted to one equipped Forbidden implant. They are absent from daily stock and random NPC loadouts. Fabrication consumes a typed component, the matching T5 base item and €$100,000 atomically, replacing the core's slot so a full inventory is supported. The ripperdoc validates owner, distance, tab and empty cursor before fabrication.

- Temporal Echo Regulator (35 nervous): captures attacker-adjusted incoming damage, queues a 50% echo for eight ticks, and lets target defenses run once. Secondary execution suppresses duplicate attacker modifiers, resource procs and recursive echoes. It respects target attack permissions, visibility, range and dimension. Environmental burns, poison, bleed, Contagion and Overheat do not create echoes.
- Distributed Pain Matrix (40 integumentary): defers half the already-defended hit into bounded, serializable five-second debt buckets. Payments use the existing delayed-wound damage type without another armor/implant reduction. Removing/jamming the item or relogging does not erase debt. Rejected payments are retained. Real death clears debt; normal revival hooks remain available.
- Predatory Motor Lattice (35 nervous): cancels a direct incoming attack once every 300 ticks, granting one next-melee double-damage charge. Swapping clears the charge, not the cooldown. Its timer participates in the shared cooldown registry, including Quantum Tuner and kill-based cooldown recovery.

## Rendering and cost

The chair uses baked static block models, no ticking block entity. Original 32px item art has independent silhouettes. The existing static GPU floor/architecture is translated into each private lane; color and continuous detail come from the shader. Four bounded process constructs, route packets and VORAX warnings use immediate geometry, not particle/entity swarms. Projected node labels are rendered by the same HUD font as the tool cards. AI geometries use different silhouettes: archive rings, ledger panels and prediction spines.

## Validation

Review fixtures are excluded from production builds. `docs/review/NetGameTests.java` and `ForbiddenGameTests.java` cover recovery, effects, rewards, spatial permissions, fabrication and cooldown interactions. `compat/neo-clientreview/BlackwallClientReview.java` exercises a real integrated-server player with its on-disk checkpoint, generated dimension, crossing, tools, reward return and ripperdoc fabrication. It exports native screenshots and fails explicitly on loss/duplication or an unexpected crossing penalty.

Final validation counts and production checks are recorded in [the validation log](../VALIDATION.md).
