# Quickhacks

[Wiki home](index.md) · [Cyberware](cyberware.md) · [Quickhacks](quickhacks.md) · [Village services](ripperdocs.md)

Programs are chips loaded into an installed [cyberdeck](cyberdecks.md). You also need [optics](kiroshi-optics.md) to upload them.

| Program | Tiers | Damage type | Main use |
| --- | --- | --- | --- |
| [Short Circuit](short-circuit.md) | 1–5 | Electrical | Fast, direct burst |
| [Overheat](overheat.md) | 1–5 | Thermal | Damage over time; ignites high-tier Contagion |
| [Contagion](contagion.md) | 2–5 | Chemical | Spreading infection |
| [Reboot Optics](reboot-optics.md) | 1–5 | None | Blindness and target disruption |
| [Cripple Movement](cripple-movement.md) | 2–5 | None | Movement control |
| [Weapon Glitch](weapon-glitch.md) | 2–5 | None | Jams ranged weapons, including TaCZ |
| [Cyberware Malfunction](cyberware-malfunction.md) | 2–5 | Electrical at T3+ | Disables cyberware |
| [Synapse Burnout](synapse-burnout.md) | 3–5 | Physical | Heavy burst scaling with spent RAM |

## Ultimate programs

| Program | Tiers | Damage type | Main use |
| --- | --- | --- | --- |
| [Suicide](suicide.md) | 4–5 | Physical | Lethal ordinary-mob self-attack; protected boss/player damage |
| [System Collapse](system-collapse.md) | 4–5 | None | Nonlethal shutdown; wakes on damage |
| [Cyberpsychosis](cyberpsychosis-quickhack.md) | 4–5 | None | Temporary hostility override |
| [Detonate Grenade](detonate-grenade.md) | 4–5 | Explosive | Consume a carried explosive; no block damage |

Tier 4 decks allow **one Ultimate**, tier 5 decks **two**. Ultimate stock unlocks at **40 / 50 Street Cred**, costing **24,000 / 37,500 eddies**. These programs have individual cooldowns and longer uploads, shown in the scanner. They do not relay through Raven. Ordinary-program pricing below is unchanged.

![Ultimate programs in the scanner](../images/ultimate-scanner.png)

## Upload and queue

1. Load a chip using **Operating System → Manage Quickhacks**.
2. Hold **V** and aim at a visible living target.
3. **Scroll** to select an installed program, then **left-click** to upload.

RAM is reserved immediately. Different programs can share the queue, up to the deck's limit. Upload progress appears above the target's head. Removing a program or changing decks cancels affected uploads and refunds their reserved RAM, capped to current capacity.

![Combat and Control programs in the scanner](../images/scanner-six-quickhacks.png)

## Damage and timing

Electrical, thermal and chemical quickhack damage bypasses armor. Physical Synapse Burnout respects armor. Fire immunity and Fire Resistance affect thermal damage. Team/PvP rules and ordinary invulnerability still apply.

The scanner displays the selected program's actual cost, damage, duration and upload time. Damage values on program pages are **base values**; deck bonuses apply to direct hits and damage-over-time totals.

| Program type | Upload time before Ex-Disk |
| --- | --- |
| Short Circuit | Deck base time |
| Overheat / Contagion | Deck base + 6 ticks |
| Reboot Optics / Cripple Movement / Weapon Glitch / Cyberware Malfunction | Half base, minimum 6 ticks |
| Synapse Burnout | Deck base + 12 ticks |

Ex-Disk then reduces the time; no upload can be shorter than 6 ticks. Twenty ticks equal one second at normal game speed.

Buy chips from [daily ripperdoc stock](ripperdocs.md#daily-stock) for **300 × tier² eddies** for ordinary programs. All quickhack chips are purchased; none have crafting or smithing upgrade recipes.

## Defending against player quickhacks

- Server **PvP off** and team friendly-fire protection prevent hostile player targeting.
- Walls, invisibility and distance can prevent the initial scanner lock. For ordinary programs, cover alone does not cancel an upload; Ultimate uploads are interrupted by lost line of sight. moving beyond the attacker’s scan range **plus 16 blocks** prevents delivery.
- **[Self-ICE](self-ice.md)** automatically blocks one incoming program, including control effects, then recharges for **20–32 seconds** depending on tier. It does not remove an already active hack.
- **[Pain Editor](pain-editor.md)** reduces damaging hacks by **8–10%**. Applicable Resistance, enchantments, shields and invulnerability also use Minecraft’s normal damage handling.
- Armor and toughness help against **Synapse Burnout**; **Short Circuit, Overheat and Contagion bypass both**. Control hacks are not damage and cannot be reduced by armor.
