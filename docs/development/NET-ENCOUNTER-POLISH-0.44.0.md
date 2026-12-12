# Encounter routes, cover and tool feedback — 0.44.0

NeoForge 1.21.1 only. Forge remains 0.20.0.

MERCATOR starts with one row of three gates and adds a row after each delivery. The rows occupy Z236/248/260. Each downstream row shifts its stagger by two seconds; the existing twelve-second cycle, narrowing windows and selected-gate Anchor remain. Physical updates compare at most 180 cells every other tick and write only changed states. Inactive rows remain empty and cannot be targeted. Gate controls remain readable through their own forcefield, while unrelated cover blocks access. Completion opens all rows. The crosswalk and back platform no longer bypass the added gate planes. Express delivery is removed. Terminal Z is clamped at the third delivery position, so the completed symbols stay in front of the return terminal.

PALINODE's wave now renders as a layered membrane with travelling filaments. A bounded 80 × 13 visibility mask uses the same six-block upstream collision ray as server protection. The mask is cached across frames and refreshed at most every two ticks; shielded cells are omitted and the cut boundary glows cyan. No particle entities, block changes or unbounded geometry are used. The existing warning, hold timing and damage are preserved.

VORAX cover uses one-block-thick, three-block-wide screens at the outside of each ring, three blocks high. Pads and the inner walkway remain clear. Trace accumulation and strikes are removed. Actual cone/cover visibility drives a quiet six-integrity-per-second debit while spotted; it stops immediately when unseen. Last-seen search behavior remains. Phase Shift reaches 34 blocks, with one targeting function shared by client selection and server resolution. Other tools retain their existing ranges, RAM costs and recharge.

Use supplies a contextual action: Link objectives, Anchor gates/VORAX, or Phase Shift to a traversal node. Crouch + Use Anchors a PALINODE memory. Existing scanner scrolling/click controls remain. The server resolves the target and validates visibility, proximity, tool applicability, RAM, cooldown and queue limits. Ordinary physical return-terminal use is preserved. The centre prompt identifies the action/range, shows upload progress and then the authoritative outcome. A successful action emits a chime and green process pulse; interruption/rejection supplies a reason. Merely accepting an upload is not reported as completion. Interrupted/ineffective uploads refund their RAM. Contextual Use also reads the selected process, supplying VORAX's scan proof.

Layout version six restarts an old active attempt with the updated layout, preserving physical escrow and secured rewards. Loaded Net scenery migrates known generated materials. No physical inventory, combat, gun or temporal-runtime mechanics change.

## Validation scope

- 152 JVM tests and clean production build.
- All 42 focused Net GameTests, standalone and with TaCZ 1.2.0-hotfix / TaCZ Tweaks 3.0.0-alpha.12. Existing projection, recovery, traversal and cache-reward checks remain included.
- Native client with the same optional mods: actual scanner Link input, contextual packet pickup, queued completion of all PALINODE rounds and MERCATOR deliveries, visible cover shadow, progressive gate captures, VORAX automatic read proof, actual contextual Phase Shift from 33 blocks, completion acknowledgement, physical inventory and both earned components returned.
- Client fixture positions are arranged between uploads; it is not a manual difficulty or hardware performance benchmark. The wave capture holds the front in place for inspection.
- Broader combat/temporal fixtures were not rerun. Earlier intermittent failures recorded in 0.43.0 remain outside this focused result; the full suite is not claimed to pass.

[Results](../review/results/net-encounters-0.44.0.json) · [Native captures](../PREVIEWS.md#encounter-routes-cover-and-tool-feedback--0440)
