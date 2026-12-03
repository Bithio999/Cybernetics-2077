# Monowire reference and implementation

Reference review: December 2026. Third-party footage/screenshots are used locally for research and are not redistributed with the mod.

- [Gamestegy: Monowire build](https://gamestegy.com/post/cyberpunk-2077/676/monowire-build): describes the Siphon RAM loop, elemental variants and Jailbreak's control-quickhack delivery through strong attacks. Its embedded thermal-Monowire inventory screenshot confirms the control-chip slot and elemental status effect.
- [Public embedded combat clip](https://cdn.gamestegy.com/posts-videos/monowire-build-combat-cyberpunk-2077.mp4): examined sampled sequences at 0–1.4s and 5–7s. Paired wrists present toward the camera, then separate into sweeping filament arcs. The filament is thin and bright; the forearms remain opaque and attached. It is not a rigid blade.
- [Public Maxtac combat clip](https://cdn.gamestegy.com/posts-videos/monowire-build-neautralize-maxtac-cyberpunk-2077.mp4): secondary combat reference.

The mod adapts these mechanics without adding a separate Relic perk tree: tier 2–5 Monowire variants have a single physical control-chip slot. A charged contact delivers its control payload with no RAM expenditure, requiring a cyberdeck of sufficient tier. A four-second payload cooldown and 0.5 RAM returned once per connected swing keep multi-target attacks bounded. The underlying quickhack system still handles Self-ICE, allies and permissions.

Light attacks use a broad fan; the charged lash has greater reach and a narrower fan. The same impact timing is shared between server contacts and client animation. Damage, charge, attack cadence and payload limits are server-owned. Hits require line of sight and are limited to eight valid targets; held tools do not supply damage or enchantments while deployed.

Visuals use an editable Blender wrist receiver, exposed reel, sliding ceramic service fascia and finger guides. Baked primitive arrays load once. The physical receiver uses 1,528/704 near/far triangles per wrist; the shared bundle includes variant-specific fins, capacitors and cartridges (2,344/1,520 triangles total, only the selected variant is drawn). An analytical, anchored filament has 56/20 segments; a pale core and two narrow emissive layers provide readability without projectile entities or particle clouds. The wearer's original skin/sleeve UVs are retained. Existing Mantis framing/shoulder constraints are reused, with separate Monowire motion and geometry.

Original sprite sources, Blender file, exports and scripts are in `art/monowire`.
