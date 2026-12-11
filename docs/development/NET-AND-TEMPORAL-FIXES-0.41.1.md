# Net recovery and temporal feedback — 0.41.1

NeoForge 1.21.1 only; Forge remains 0.20.0.

## Architecture delivery

A new regression completed VORAX, restored a full Creative inventory, and lost the component on 0.41.0. Vanilla `Inventory.add` deletes overflow and returns success for Creative players. Survival overflow instead dropped recovery items into the world.

Recovery now uses the real main-inventory item handler and retires each component bit only after insertion succeeds. Overflow stays in the serialized player-owned Net session. Secured components have priority over received items, partial stacks retain their remainder, and the physical inventory is restored once. An inactive player retries delivery once per second and checkpoints successful claims. New connections are blocked until held items are collected, preventing a second run from overwriting/coalescing pending component bits. Receipt messages identify the AI component; the chair reports held items. No completion-history-based automatic refund is issued, since a previously delivered component might already have been consumed.

The VORAX HUD explicitly labels seal progress and changes to EXTRACT THE UPPER CACHE after the third seal. ARCHITECTURE SECURED remains reserved for actual cache extraction. A new server test exercises the real scanner targeting/upload queue through final completion; native review also clicks the final cache through the held scanner and verifies typed components on return.

## Quiet deferred wounds

`DeferredWoundMixin` wraps only the mod's delayed-wound source while its debt-payment context is active. It retains the vanilla/NeoForge damage, cancellation, health, conservation, totem and death/revival path. Payments ignore the existing hurt cooldown, create no new post-hit immunity, and preserve the previous hit amount and animation timers. Genuine revival protection remains intact. It suppresses damage/flinch packets, knockback, impact marking and hurt sounds for these payments only. A dedicated owner-only health update avoids LocalPlayer.hurtTo, which otherwise creates a flinch from every health decrease even without an attack packet. The vanilla last-sent-health cache is updated to prevent duplicate health damage animation; food updates and real attack feedback remain normal. Normal attacks keep their feedback and immunity. Nested real damage temporarily restores normal presentation through a scoped thread-local context.

## One temporal presentation

Neural fields already used the common Sandevistan world clock. Their lens, audio and pose trails were still gated on an active Sandevistan operating system. `accelerated` now gates those shared presentation paths for any active temporal implant, while OS-specific bonuses and battery logic continue using `active`. Reflex Tuner and Synaptic Accelerator now retain the same owner clock as other temporal implants; their old self-slow behavior is removed. Strength, duration, recharge and strongest-field overlap remain independent. Guns, projectiles, block/fluid/entity ticks, weather, render interpolation and relative multiplayer timing retain the existing common system.

## Verification

New server regressions cover full Creative return, saved/reloaded pending reward delivery, repeat-call idempotence, reconnect guards, full Survival overflow and automatic claiming, real final-cache upload, quiet wound motion/animation/invulnerability memory, and ordinary attacks after a payment. Native reviews check final cache clicking and typed reward return, ongoing debt without client flinch or repeated hurt audio, and PALINODE's shared Sandevistan lens without requiring an OS. Native captures use software OpenGL rather than a hardware or latency benchmark.
