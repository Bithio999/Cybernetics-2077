# Ultimate quickhacks: references and Minecraft adaptation

Active target: NeoForge 1.21.1. Forge 1.20.1 is unchanged.

The four approved programs use Cyberpunk's distinct categories: forced self-attack, nonlethal system shutdown, temporary hostile override, and carried-explosive detonation. This implementation deliberately uses Minecraft defenses and multiplayer permissions instead of unconditional player/boss death or permanent mind-control progression.

## Sources and inspection

- [Gamestegy: Netrunner build and queue combinations](https://gamestegy.com/post/cyberpunk-2077/698/netrunner-build). The retrieved guide discusses Combat/Control queues and setup combinations. It is not a source for this release's numerical Ultimate values or every Ultimate effect.
- Pinned TaCZ 1.2.0-hotfix NeoForge classes inspected directly: `TimelessAPI.getCommonGunIndex`, `CommonGunIndex.getBulletData`, `BulletData.getExplosionData`, and `ExplosionData.isExplode/getRadius/getDamage/isDestroyBlock`. `IGun` supplies chamber, current ammunition and dummy-ammunition state. TaCZ Tweaks 3.0.0-alpha.12 is included in the optional runtime tests.
- Minecraft 1.21.1 mapped `LivingEntityRenderer`, `EntityModel`, `HumanoidModel`, `ThrowableItemProjectile`, `Explosion.getSeenPercent`, and NeoForge damage/interaction events were inspected for native pose, projectile, cover and damage behavior.

No external game artwork is bundled. Chip glyphs are original 32-pixel sprites generated from an integer-grid source in `art/ultimate`.

## Deliberate balance choices

All RAM values, durations, cooldowns, Street Cred gates, prices, slot limits, boss/player exceptions and setup discounts are mod-specific choices. They are documented on the player wiki rather than presented as exact Cyberpunk 2077 statistics.

- T4/T5 programs occupy one/two available Ultimate slots respectively. Existing item and catalogue IDs are preserved.
- Ultimate uploads require continuous visibility, retain cooldown on interruption, and refund reserved RAM. Self-ICE blocks before payload consumption.
- Suicide inflicts ordinary physical damage; it never directly sets health to zero or bypasses Second Heart. The resistant entity tag can be extended by datapacks.
- System Collapse immobilizes without damage, wakes on damage, and grants recovery immunity. Bosses/players have short fixed durations.
- Cyberpsychosis is a temporary neural override. It never advances irreversible cyberpsychosis stages. Animals without Minecraft’s attack attribute receive a temporary 2-damage strike without permanently adding attributes. Player bursts use nearby melee; they do not arbitrarily fire a held TaCZ weapon. NPC hostility remains bounded by the original caster's team/PvP permissions.
- Detonate Grenade consumes one actual carried payload. Native explosive TaCZ ammunition contributes its gun index's base explosion radius/damage; attachment-specific explosion overrides are not reconstructed. Empty weapons, dummy ammunition and ordinary bullets are rejected.

## Terrain guarantee

`ExplosivePayloads.blast` queries living entities, uses block exposure for cover, applies a normal explosive damage source and knockback, and emits particles/sound. It never calls `Level.explode`, edits blocks, starts fires, primes TNT, or spawns native explosive bullets. The same entity-only path handles F-GX grenade throws and remote detonation. Carried TNT/crystals are consumed as inventory items; placed TNT and crystal entities are never detonated by this program.

Tests compare exact neighboring block states and container contents, check unprimed TNT, exercise glass cover, and repeat with TaCZ explosion metadata that explicitly enables native block destruction.
