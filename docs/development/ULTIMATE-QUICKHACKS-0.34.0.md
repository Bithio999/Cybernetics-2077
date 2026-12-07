# Ultimate quickhacks — NeoForge 0.34.0

Adds Suicide, System Collapse, Cyberpsychosis and Detonate Grenade at tiers 4–5. Programs, scanner status, cooldowns, defenses and temporary NPC/player state are server-authoritative. [Player guide](../wiki/quickhacks.md) · [References and adaptation](../research/ultimate-quickhacks/README.md).

## Compatibility and persistence

The original 447 catalogue offers and eight quickhack enum IDs retain their positions. Eight Ultimate program offers append to the catalogue; a grenade utility item is also registered. Old/imported overcap decks retain their physical chips but only the allowed Ultimate subset is castable. Cooldowns persist through attachment serialization and equipment changes. Dedicated status packets do not overwrite cyberarm synchronization.

Ordinary quickhacks retain their upload behavior. Ultimate uploads add line-of-sight interruption, duplicate-family prevention and cooldown reservation. Removing a deck or losing a target refunds reserved RAM without resetting the Ultimate cooldown. Raven cannot relay Ultimates. Tetratronic's Combat → Control bonus excludes them. Protected Collapse durations ignore deck duration bonuses.

Temporary intrusion state uses a separate persistent-data key from permanent cyberpsychosis. Owner loss and expiration clear movement locks. Client data is UUID checked and cleared when changing levels. An authoritative movement mixin and interaction/damage events prevent new actions during shutdown; existing projectiles remain independent. Model posing runs after the final model animation so zombies cannot overwrite the override gesture. Recovery blends out over eight ticks.

The blast is entity-only, respects cover and permissions, consumes real ammunition/items, and never invokes native terrain explosions. Supported enhanced NPCs receive a one-time finite pocket roll; reinitialization cannot replenish consumed grenades.

## Validation

JVM, standalone server, optional TaCZ/Tweaks and native-client results are recorded in [the release result file](../review/results/ultimate-quickhacks-0.34.0.json). The client review exercises a real queued upload, visible poses/status, recovery, protected self-attack damage, payload consumption, preserved adjacent glass/TNT and the affected player's synchronized input lock.

Existing Microgenerator and queue-selection fixtures spawned below ground level and could have their line of sight blocked by neighboring generated structures depending on test layout. They now run in separate batches with their actors above terrain; their original damage-limit, targeting and RAM/refund assertions are retained. Review worlds must be fresh for server suites. One optional-suite run also reported an intermittent pre-existing native Sandevistan projectile-timing assertion; a complete rerun passed all 275 tests without altering its timing assertions or temporal gameplay code. Native review resets its own saved intrusion immunity before each run.

Release checks reject review fixtures and foreign dependencies, verify packaged resources/models/translations and preserve the previous Forge release. Production is built after `clean` without review init scripts.
