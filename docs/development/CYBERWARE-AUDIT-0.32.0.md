# Cyberware audit — NeoForge 0.32.0

The review covers the complete current catalogue: **113 cyberware families and 398 available tiered items**, including the creative Sandevistan. Quickhacks are exercised as cyberdeck/control interactions; they are not counted as implants. No item IDs, socket layout, stock tiers or crafting recipes change. Forge remains at 0.20.0.

## What was checked

- Every available implant tier is physically installed, checked through runtime tier/availability lookups, serialized/restored, disabled, and removed. Checks catch stale armor, toughness, health and attack-recovery modifiers, usable disabled arms/optics, lost components and incorrect capacity/tier lookup. This common lifecycle check is not a separate exhaustive combat scenario for every item.
- Every Sandevistan and Berserk model/tier activates and stops/expires. Ground/air model differences, independent neural fields and valid-slot operating-system/neural combinations are covered.
- Focused regressions exercise cooldown storage, exact Tuner rearm, remaining battery recovery, healing, medication, armor/proximity/directional reductions, mitigation, projectile block limits, conditional armor, poison, typed cyberarms, RAM thresholds, NPC medical/sprint/weapon effects, deck swaps and death persistence.
- The optional suite runs with TaCZ 1.2.0-hotfix, TaCZ Tweaks 3.0.0-alpha.12, Kotlin for Forge 5.13.0 and YACL 3.8.2. It includes actual gun/ricochet regressions plus Sentry recognition and single application of the Mechatronic damage bonus.
- Native integrated-client review checks actual synchronized neural strength/attack recovery, the carry reserve, NPC program uploads and an NPC Sandevistan with rendered afterimages.

[Every-family source/lifecycle index](../review/results/cyberware-audit-0.32.0/families.md) · [Every-tier machine-readable results](../review/results/cyberware-audit-0.32.0/every-tier.json) · [Final test results](../review/results/cyberware-audit-0.32.0.json)

## Corrections

### Shared cooldowns and resources

Quantum Tuner, Axolotl and Newton Module now use one inventory-aware registry of **actual** timer storage. Previously, several entries used names that were never written, some player timers were missed, and kill recovery omitted RAM managers/Faceplate. Rearmed Tuner charges still service only one longest eligible cooldown. Active durations and short internal safety debounces are preserved.

Sandevistan kill recovery now reduces the **remaining** recharge time, accounting for partial charge. Tuner's passive reduction now reaches Blood Pump, RAM managers, neural slow triggers, Microgenerator and Adrenaline triggers, including NPC counterparts. Blood Pump's reduced recharge period survives save/load instead of being clamped back to 500 ticks.

Automatic Biomonitor potion use now triggers Universal Booster. RAM-manager refills remain priority-based with a shared cooldown, rather than granting two simultaneous refills.

### Neural fields and client synchronization

The client now reads the `expansion` snapshots that the server already sends. The missing binding previously left client attack-recovery and neural-field calculations at their defaults.

Reflex Tuner/Revulsor, Synaptic Accelerator and Kerenzikov retain separate active windows, strengths, self-slow rules and cooldowns. A longer weak field cannot overwrite a stronger field, and Kerenzikov expiration can grant Defenzikov while another field remains active. Revulsor's duration matches its advertised 4.5 seconds. Kerenzikov requires ranged aiming instead of any item use. Old active neural data migrates once.

### Equipment lifecycle and combat

Malfunction now disables the actual optics/scanner and Mantis readiness, as well as Monowire and passive tiers. Removed implants no longer leave their timed movement, recovery or mitigation bonuses active. Installed Chrome Compressor capacity remains a physical installation budget during temporary malfunction, preventing temporary shutdown from changing the cyberpsychosis threshold.

Berserk activation is bound to its model: changing models cannot inherit active immunity or cash out the previous model's kills. Real death clears transient neural/buff/debuff effects and deferred wounds while preserving spent cooldowns and permanent cyberpsychosis progression. Second Heart's cancelled death does not clear those active effects.

Attacking with ranged weapons, cyberarms or queued quickhacks breaks Faceplate concealment. Missed shots and incoming non-damaging hacks count as combat for Tuner rearming. Mechatronic Core and Black Mamba's advertised target-damage bonuses apply once across owned damage paths, including elemental cyberarms and quickhacks. Black Mamba handles attributed vanilla poison separately, rather than reducing unrelated magic against a poisoned target. Unknown/environmental poison sources are not invented.

Tyger Claws Dermal Imprint now supplies its advertised 20% lock-duration extension.

### NPCs

Native elemental Mantis attacks now use their actual elemental damage source while preserving native melee/enchantment handling. Elemental cyberarms receive melee bonuses and eligible kill effects. NPC weapon-only discharges do not trigger from arbitrary hacks or damage-over-time effects.

NPC fully drawn bows can trigger Feedback Circuit/Electromag Recycler; Immovable Force's charge bonus reaches NPCs. Jenkins Tendons now start charged, fade during sprinting and recover at rest; Lynx footstep/fall benefits use the NPC's real equipment. Physical deck replacement cancels/refunds queued NPC uploads instead of transferring reserved attacks between decks. Saved queues resume only with matching saved deck contents.

## Confirmed rules and limits

- Axolotl and Newton Module use the stronger kill-recovery percentage, not their sum. COX-2 takes precedence over Bioconductor's critical chance; their shared RAM penalty is applied once. Reallocator takes priority over Camillo and both use one refill cooldown.
- Vanilla attribute bounds still apply, including **30 armor**. A high-end armor stack can reach that bound even though its component modifiers are correctly applied. The audit does not change Minecraft's global attributes or combat formulas.
- Johnny's Special and Together Forever are cosmetic inventory items with no combat modifier. They are not counted as missing combat effects.
- NPCs use their existing AI adaptations; they do not open player scanner/Faceplate/reserve screens. Iconics remain excluded from natural chromed-mob/cyberpsycho loadouts.
- The catalogue pass and focused combinations are not the full powerset of every possible loadout, every third-party modpack, or a two-machine latency test. The family index distinguishes common lifecycle evidence from source routing and focused runtime checks.

## Test-fixture corrections

The poison regression initially used an immune undead target; it now uses a susceptible cow and always cleans up its temporary player. Cleanup prevents a failed fixture from changing unrelated NPC despawning. Expectations also respect vanilla's armor cap and the existing 1.25 shared temporal carrier. The native tick-rate fixture now measures only after entities begin ticking, away from other fixtures’ time bubbles; chunk readiness can precede native entity-manager activation. Its original 11–14 native ticks per 20 world ticks assertion remains. These changes preserve production rules rather than weakening a failed gameplay assertion.
