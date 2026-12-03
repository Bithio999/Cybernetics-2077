# Cooldown dock — NeoForge 0.32.1

The bottom-left HUD now uses implant artwork and a single restrained action dock instead of a growing stack of outlined text plaques. No combat values, timers, charges or key mappings change.

## Layout and information

- The installed operating system, Blood Pump and Optical Camo occupy stable action positions. Cooldown transitions do not sort or move the icons.
- Self-ICE and Second Heart use a quieter row above the actions. No duplicate implant names or repeated READY labels.
- Cyan indicates usable, muted artwork/countdown indicates recharging, and amber highlights an active effect. A Sandevistan that can be toggled before full recharge remains usable; the battery percentage/bar still shows the actual charge.
- Blood Pump keeps both charge markers and the next-charge timer, including when one charge is available. Active durations and long minute:second countdowns remain visible.
- Current remapped keys and modifiers are read from Minecraft's bindings. Unbound keys have no misleading keycap.
- The dock uses up to three columns, wraps to two at a 320×240 GUI, and leaves the vanilla hotbar clear. The single action backplate follows the action group width; passive-only loadouts have no action backplate.
- The same existing scanner/menu/F1 suppression remains. Rendering uses the shared batched icon/font pipeline; no new assets, framebuffer or per-frame world queries.

Berserk's snapshot now includes its installed model's icon ID. This additive NBT field keeps the correct artwork before the first activation and after a model swap. Older snapshots safely fall back to BioDyne artwork. The creative Sandevistan uses its existing David item sprite.

## Verification

The native integrated-client fixture installs a real five-implant loadout and captures ready, recharging and active states, then repeats the layout at a 320×240 GUI and swaps Apogee for Militech Berserk. The fixture checks synchronized equipment/model data and dock bounds against the real vanilla hotbar. Captures are native framebuffer output. The fixture resets the disposable save's inherited 5,000-HP test attribute and grants sufficient Street Cred to keep unrelated test overlays out of the captures.

[Native captures](../PREVIEWS.md#cooldown-dock-0321) · [Results](../review/results/cooldown-dock-0.32.1.json)

Existing JVM tests, strict wiki checks and a clean release/package audit also run. Server gameplay suites from 0.32.0 are not rerun for this presentation change; the only common-code change is the additional snapshot string. Forge 1.20.1 remains at 0.20.0.
