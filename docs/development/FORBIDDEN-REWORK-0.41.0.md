# Forbidden architecture rework — 0.41.0

Minecraft 1.21.1 / NeoForge only. Forge stays 0.20.0.

## Approved behaviors

PALINODE derives from Synaptic Accelerator: combat entry starts a 120-tick 75% neural field with normal owner pace and enables damage-only 50% echoes at eight ticks. Recharge is 1,200 ticks. A durable 120-tick +25% incoming damage liability follows the burst. Its interval is independent of cooldown recovery and prevents another activation from postponing it. Sparse scanner faults and doubled silhouette brackets provide feedback without moving the camera.

MERCATOR derives from Pain Editor: +5 armor, +2 toughness, then 20% reduction after normal mitigation. Half the remainder is paid immediately and half over 100 ticks. Deferred wounds retain the already-mitigated amount, ignore another defensive pass and cannot erase themselves if payment is rejected. Outstanding debt applies a 0.7 healing multiplier even after uninstall; the mod's direct-health Second Heart revival also observes it. Net entry remains blocked by debt. Existing death/recovery semantics remain.

VORAX derives from Oracle Optics: a server-authorized zero-RAM optical program uses the existing held scanner and click packet without needing a cyberdeck. Activation requires a visible hostile/combat opponent in range, a valid equipped Face implant, a held-scanner lease and an available cooldown. Pursuit lasts 400 ticks, recharges over 600 ticks, reveals prey within 64 blocks and grants +20% movement toward it. Successful direct hits increment a target-specific 0–10 counter **after** using the previous multiplier. Canceled/hurt-window-rejected hits and damage over time cannot build it. The target's direct attacks are exempt from fixation; other attackers' direct damage is multiplied by 1.35. Death, invalid target/dimension, removal, disable or expiry ends the hunt without refunding recharge.

Movement uses accepted consecutive server positions instead of `ServerPlayer.getDeltaMovement()`, which does not describe ordinary client-driven walking. Teleports and dimension discontinuities do not grant chase speed. The shared time system takes the strongest field, preserving allies/PvP boundaries and existing firearm pacing.

## Persistence and client presentation

The saved VORAX item ID remains `predatory_motor_lattice`; its visible name is Predatory Optics, its category is Face and fabrication consumes Oracle T5. A legacy installed copy moves into Face and returns an occupied optic to inventory. A full inventory leaves both intact and the legacy copy dormant, with one explanatory message until space is available. No item is dropped or deleted. The scanner refreshes after migration and changes in disabled state.

Native tooltip components retain their text, wrapping, font, advanced-item details and positioning. A client-only Pre hook renders them on a dark card with per-AI edge color, low-alpha scanlines and infrequent edge tears. Text itself never jitters or becomes obfuscated. No shaders, render targets or per-frame textures are allocated. Scanner labels are bounded and kept outside the scanner panels; the focused prey's ramp is in the data panel. The cooldown dock shows the hunt/burst, outstanding debt and memory fault.

## Verification scope

Server integration cases cover fabrication and single-implant validation, original echo/armor/recursion behavior, burst activation and durable backlash, shared cooldown recovery, full damage conservation, healing and revival, scanner authorization without a deck, successful/blocked/DoT hits, target-specific capped progression, fixation and environmental exclusions, target expiration, allies and legacy migration with a full inventory. Native review exercises a real held-scanner click over the network with TaCZ/Tweaks loaded, actual accepted walking, synchronized HUD, healing liabilities and dark tooltip rendering at two UI scales. Captures use software OpenGL, not a hardware benchmark or a two-machine latency test.

The existing native clock fixture now starts its finite Sandevistan battery after asynchronous chunk/entity activation and allows a longer warmup. Its tick-rate and displacement assertions are unchanged. This removes world-generation time from the measured field interval.
