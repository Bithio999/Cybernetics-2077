# Monowire, cyberpsychosis and Quantum Tuner — 0.31.0

Minecraft 1.21.1 / NeoForge only. The Forge 1.20.1 build remains at 0.20.0.

## Monowire

The two user-supplied clips were reviewed locally as timestamped frame sequences. See [observations](../research/monowire/README.md#user-supplied-deployment-and-attack-references). No third-party footage or extracted frames is redistributed.

The draw now takes 48 ticks: left-palm presentation, right-hand grip, filament payout, central regrip, wide ready stance. Continuous-tangent hand tracks replace the mirrored swing. Basic cuts alternate their lead hand; the third rises diagonally. Charging raises both wrists overhead before a downstroke. Minecraft cuboid hands are retained.

The filament uses 33 cached nodes, bounded 120Hz substeps, spring guidance and length constraints, then 64/20-segment near/far interpolation. Both wrist endpoints are pinned. Camera-relative origins preserve far-world precision; discontinuities/teleports reset the state. Separate weak player caches handle first- and third-person rendering without spawning entities. First-person upper-arm anchoring leaves the animated wrists free to move; the existing Mantis framing is preserved.

Impact ticks, damage, reach, allies, LOS, attack/charge rates and payload rules remain server-authoritative. Only the Monowire draw/retract lock duration changes. The native review checks actual viewer/payload transactions, both targets taking damage, all variants, third person and Sandevistan. The silent preview is a direct 854×480/60fps X11 capture, not an offline render or synthesized motion.

## Cyberpsychosis

Stage 1 remains reversible with its existing mild episodes. Later stages now have sustained costs as well as stronger distortion:

| Stage | Healing received | Damage taken | Episode length | Interval between starts |
| --- | ---: | ---: | ---: | ---: |
| 2 | ×0.75 | ×1.15 | 36 ticks | 7–12 seconds |
| 3 | ×0.50 | ×1.35 | 60 ticks | 3–5 seconds |

Later-stage reflexes repeat every ten ticks and ground motor impulses repeat every six ticks during an episode. Normal attack cooldowns, cyberarm checks, ammunition and multiplayer permissions still apply. Gun pulses use integer client ticks and a per-episode high-water mark, preventing render partials or backward time synchronization from repeating an older pulse. Scanner static, camera sway, tears and temporary occlusion escalate. Second Heart's direct full-health revival is preserved. Progression, finite medicine, permanence and implant locks are unchanged.

## Quantum Tuner

The original rearm set a boolean without consuming that charge against an existing pending cooldown. Second Heart also never called the Tuner discharge path. Both paths now share a persisted single-charge implementation.

A charge removes up to 1,000 ticks from one eligible cooldown. After 1,200 peaceful ticks since expenditure/last threat, rearming can service the longest pending installed cyberware cooldown immediately. It cannot refund every tick. Attack/damage timestamps and nearby hostile aggro determine combat; the existing five-second combat hysteresis does not accidentally extend this to 65 seconds. Already-running active effects are not prematurely shortened. Cooldown and charge state survive serialization. Second Heart uses the existing passive 15% cooldown reduction plus the charged refund, for players and mobs.

## Validation

See [machine-readable results](../review/results/refinements-0.31.0.json) and [validation summary](../VALIDATION.md). GameTests verify the exact 1,199/1,200 tick boundary, a second refund against a running Second Heart cooldown, no duplicate discharge, hostile targeting and persistence. Healing and vulnerability checks use real server events. Native reviews exercise actual player deployment/combat and late-stage scanner/motor/gun behavior.

Native captures use software rendering on the cloud display. They establish functional/visual behavior, not hardware performance or two-machine latency guarantees.
