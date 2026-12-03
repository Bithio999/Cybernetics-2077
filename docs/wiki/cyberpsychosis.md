# Cyberpsychosis

[Wiki home](index.md) · [Installation](installation.md) · [Immunoblocker](immunoblocker.md)

Exceeding your cyberware capacity starts **Stage 1 Cyberpsychosis**. Over-capacity installation is allowed, but deterioration continues until you remove enough implants to recover or reach an irreversible stage.

| Stage | Progression | Effects |
| --- | --- | --- |
| 1 | Reversible by returning to your capacity limit or below | Light scanner static and occasional motor/camera disturbances |
| 2 | **Irreversible**; a second timer begins | Heavy scanner interference, repeated movement/attack episodes, **25% less healing** and **15% more damage taken**; implants cannot be removed |
| 3 | **Permanent final stage** | Severe static and frequent loss of control, **50% less healing** and **35% more damage taken**; implants remain locked |

From Stage 2 onward, empty sockets still accept implants. An occupied socket accepts only a **higher tier of the same implant family**. Use a ripperdoc or bench; shift-click, drag-and-swap and hotbar swaps support upgrades. If the new implant has no programs, a deck or Monowire upgrade transfers the installed chips. You can still edit program chips normally.

![Stage 2 installation lock](../images/cyberpsychosis-0.31.0/stage-two-install-lock.png)

## Timers

The HUD and cyberware viewer show your stage and estimated time until deterioration. Base timers are **30 minutes for Stage 1** and **20 minutes for Stage 2**. Greater overload makes both run faster:

`drain rate = 1 + 5 × (capacity used − capacity limit) / capacity limit`

Only excess above the limit contributes. For example, using **120 / 100 capacity** doubles deterioration: the base timers become **15 and 10 minutes**, before medicine. Changing implants changes the remaining estimate without restoring time already lost.

Progress counts **server time while alive and online**. Logout and a paused single-player world pause it. Sandevistan does not slow it. **Death, respawn, changing dimensions and increasing capacity do not cure Stage 2 or Stage 3.**

![Stage 3 scanner interference](../images/cyberpsychosis-0.31.0/stage-three-motor-fault.png)

## Immunoblockers

Buy an **[Immunoblocker](immunoblocker.md)** from any ripperdoc for **€$750**. Each dose adds **one actual minute** before the next stage, with **five doses per stage** and **one minute between injections**. The budget and cooldown survive death and logout. Stage 3 cannot be delayed or cured.

Motor episodes can cause ground-level movement, camera sway and later-stage reflex attacks. Melee and cyberarms use normal damage and multiplayer protection. Stage 2 episodes last **1.8 seconds**, with **7–12 seconds** between episode starts. Stage 3 episodes last **3 seconds**, with **3–5 seconds** between starts. During these episodes, reflex attacks are attempted every **0.5 seconds**. With TaCZ, each gun reflex uses the normal trigger; ammunition, readiness, reloads and firing restrictions still apply. Second Heart still restores full health when it revives you.

The world's server configuration can change the two base timers, delay per dose and dose budget.

## Server settings

In the world's `serverconfig/cybernetics2077-server.toml`:

| Setting | Default |
| --- | ---: |
| `cyberpsychosisStageOneSeconds` | 1800 |
| `cyberpsychosisStageTwoSeconds` | 1200 |
| `immunoblockerDelaySeconds` | 60 |
| `immunoblockerDosesPerStage` | 5 |
