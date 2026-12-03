# Cyberpsychosis references and adaptation

Reviewed December 3, 2026. This feature follows the requested three-stage rules; those exact stages and timers are an original gameplay system, not a claim about a canonical Cyberpunk diagnosis.

Accessible reference: [Cyberpunk: Edgerunners — characters and episode summaries](https://en.wikipedia.org/wiki/Cyberpunk:_Edgerunners). The Ripperdoc entry identifies **immunoblockers**. Episode 2, *Like a Boy*, describes Doc prescribing them and warning David against overusing his implant. Episode 6, *Girl on Fire*, describes Maine's blackouts, hallucinations, mood changes and loss of control. Episode 10, *My Moon My Man*, describes David exhausting his supply. These support temporary suppression and increasing sensory/motor disturbances; they do not establish numerical dose limits or the mod's irreversible stage rules.

The Fandom medicine/cyberpsychosis pages returned HTTP 402 here; TheGamer and GameRant article requests returned HTTP 502. They were not used as evidence. Baloperidol was not substituted: the medicine being adapted is the immunoblocker used by Edgerunners' heavily augmented characters.

Implementation choices:

- Above capacity starts Stage 1; returning to the capacity limit or below reverses it. The bench's former hard capacity rejection is removed.
- Stage 2 and Stage 3 persist across real death/respawn, save/load, dimensions and capacity growth. Server simulation ticks while alive and online drive progress, independently of Sandevistan; offline time and a paused integrated server do not consume it.
- Base transition work is 30/20 minutes. Drain rate is `1 + 5 * max(0, used - limit) / limit`. A changed load changes future drain without rebasing accumulated progress.
- Immunoblockers add 60 actual online seconds, independent of overload rate, with a five-dose budget for each transition and a one-minute interval. Both budget and cooldown persist. An unsuccessful dose is not consumed. They cannot reverse a stage or extend Stage 3.
- Locked implants allow additions and atomic higher-tier upgrades within the same family, preserving physical program chips without duplicating them. Changes through native pickup, shift, hotbar swap, throw and aggregate pickup routes are guarded on the server. Software-chip editing remains available.
- Sensory effects use bounded static/tearing in the scanner, smooth episodic camera sway and small ground-level motor impulses. Late-stage melee reflexes use native combat permissions and damage. Deployed cyberarms use their ordinary attack actions. TaCZ reflexes use one native client gun-operator trigger and retain ammunition, draw/reload, fire mode, cooldown and server validation.

No third-party footage, screenshots or copied item art is redistributed. The injector sprite is original pixel art. Implementation/test history belongs here and in validation results; player instructions are in the wiki.
