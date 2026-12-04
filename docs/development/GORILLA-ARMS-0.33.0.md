# Gorilla Arms — 0.33.0

NeoForge 1.21.1. The Forge 1.20.1 port remains unchanged.

Four Gorilla Arms families, tiers 2–5, append sixteen offers after the existing catalogue prefix. All use the researched 8-capacity cost and normal tier Street Cred gates. Daily shop stock, damaged-part discounts, installation, creative search, chromed mob pooling, save data and cyberpsycho loadouts use the normal cyberware systems.

Gameplay references were actually downloaded and inspected frame by frame. Sources and limits are recorded in [research](../research/gorilla-arms/README.md). Original Blender source and pixel-art icon generators are under [art/gorilla](../../art/gorilla/README.md). Body dialogue checks and Relic/Body perk unlocks are not invented as base-implant effects.

## Combat and presentation

Tap attack starts a light punch on release; held attack selects a strong cross. Server-owned impact ticks agree with the animation contact frames. Guard uses a frontal melee-only reduction. Physical implant identity, readiness, menus, equipment loss, malformed/repeated inputs, terrain, allies and PvP settings gate contacts. Each punch hits the nearest aimed valid target once. Ordinary held stacks remain stored and cannot contribute weapon damage, enchantments or wear.

The first-person rig has separate upper/lower arm transforms, a skin-to-cuff interface, four serial three-joint fingers and a two-joint opposing thumb. Independent lead jab/cross/hook, strong windup/release, open-hand draw, knuckle squeeze, wrist pressure, guard and bounded idle breathing replace generic Minecraft hand swinging. Native player skin/sleeves and humanoid mob textures remain attached to their shoulders. Elemental hardware has variant-specific fins/capacitors/ampoules and restrained knuckle emissions.

The detailed mesh is 4,556 triangles; distant and afterimage meshes are 1,260 triangles. The meshes are authored/decimated offline and cached, with a resource-reload invalidation hook. They do not add a runtime Blender dependency. Attack-speed implants and Sandevistan affect timing; Dense Marrow/Berserk and existing typed melee hooks apply. Stabber stays blade-only. NPCs have a dedicated single-target fist goal, not a cosmetic implant on a vanilla sword attack.

## Validation

See the release entry in [VALIDATION](../VALIDATION.md) for executed suite counts and the native review evidence. The production release check verifies all sixteen models/translations, four icons, both bounded mesh headers, expected implementation classes, resource parity and absence of disposable review classes or recipes.

The review fixture is opt-in through `compatGorillaReview`; it never ships in the release JAR. The player wiki contains controls and current stats, rather than engineering history.
