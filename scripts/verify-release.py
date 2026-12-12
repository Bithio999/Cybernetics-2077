#!/usr/bin/env python3
"""Check the standalone JAR without starting Minecraft."""
from pathlib import Path
import json
import sys
import struct
import tomllib
from zipfile import ZipFile

root = Path(__file__).resolve().parents[1]
def build_version(project):
    import re
    return re.search(r"^version = '([^']+)'", (root / project / 'build.gradle').read_text(), re.M)[1]
neo_version = build_version(Path('.'))
jar = Path(sys.argv[1]) if len(sys.argv) > 1 else root / f'build/libs/Cybernetics2077-NeoForge-1.21.1-{neo_version}.jar'
forge = '-Forge-1.20.1-' in jar.name
sprite_size = (32, 32)
resource_root = root / ('forge-1.20.1/build/generated/port/resources' if forge else 'src/main/resources')
def versioned(entry):
    if not forge: return entry
    parts = entry.split('/')
    for i, part in enumerate(parts):
        if part in ('recipe', 'loot_table', 'structure', 'advancement', 'item_modifier', 'predicate'):
            parts[i] = part + 's'
    return '/'.join(parts)
class PortZip(ZipFile):
    def read(self, name, *args, **kwargs):
        return super().read(versioned(name), *args, **kwargs)
with PortZip(jar) as z:
    names = set(z.namelist())
    metadata = tomllib.loads(z.read('META-INF/mods.toml' if forge else 'META-INF/neoforge.mods.toml').decode())
    assert metadata['mods'][0]['version'] == build_version(Path('forge-1.20.1') if forge else Path('.'))
    assert [m['modId'] for m in metadata['mods']] == ['cybernetics2077']
    assert {d['modId'] for d in metadata['dependencies']['cybernetics2077']} == {'minecraft', 'forge' if forge else 'neoforge'}
    forbidden = ('review/', 'armskinboundsreview', 'review_cortex', 'structure/empty.nbt', 'structures/empty.nbt', 'dev/heavenlyrestriction/', 'dev/wildhunt/', 'tensura', 'marcos')
    assert not [n for n in names if any(s in n.lower() for s in forbidden)], 'Foreign content or review fixtures in release'
    for path in resource_root.rglob('*'):
        if path.is_file():
            entry = path.relative_to(resource_root).as_posix()
            assert entry in names and z.read(entry) == path.read_bytes(), f'Missing/stale resource: {entry}'
            if path.suffix == '.json':
                json.loads(z.read(entry))
    if not forge:
        import re
        import hashlib
        identity=json.loads((root/'art/icon-identity/manifest.json').read_text())
        expected={e['id'] for sheet in identity['sheets'] for e in sheet['icons']}
        checked=json.loads((root/'art/icon-identity/export-report.json').read_text())
        assert len(expected)==len(checked)==84 and expected=={e['id'] for e in checked}
        for e in checked:
            data=z.read('assets/cybernetics2077/textures/item/'+e['id']+'.png')
            assert hashlib.sha256(data).hexdigest()==e['sha256'], 'Icon differs from audited export: '+e['id']
            assert e['opaqueColors']<=9 and min(e['bounds'][0],e['bounds'][1],32-e['bounds'][2],32-e['bounds'][3])>=3
        coverage=json.loads((root/'docs/research/expansion-028/coverage.json').read_text())
        assert len(coverage)==103 and len({x['family'] for x in coverage})==103
        for extra in ('cyberware/ExpansionRuntime','cyberware/BerserkSpecs','mob/MobImplants','combat/NeuralActors','combat/NeuralInterference','cyberware/CarryReserveMenu','client/ui/CarryReserveScreen','client/ui/CooldownDock','client/ui/CyberpsychoModel','client/mantis/MobMantisLayer','mixin/MobGoalAccess','mixin/MobMeleeTimingMixin','mixin/MobBowTimingMixin'):
            assert 'dev/cybernetics2077/'+extra+'.class' in names, extra
        definitions=json.loads((root/'docs/research/expansion-028/new-implants.json').read_text())
        language=json.loads(z.read('assets/cybernetics2077/lang/en_us.json'))
        for d in definitions:
            for t in range(d['firstTier'],6):
                assert f"assets/cybernetics2077/models/item/{d['id']}_tier_{t}.json" in names
                assert f"item.cybernetics2077.{d['id']}_tier_{t}" in language
            assert f"assets/cybernetics2077/textures/item/{d['id']}.png" in names
        for cls in ('combat/UltimateHacks','combat/UltimateNetwork','combat/ExplosivePayloads','combat/FragGrenade','combat/FragGrenadeItem','client/ultimate/UltimateVisuals','mixin/UltimateTravelMixin','mixin/client/UltimateCollapseMixin','mixin/client/UltimateHumanoidMixin'):
            assert 'dev/cybernetics2077/'+cls+'.class' in names, 'Missing ultimate implementation: '+cls
        for family in ('suicide','system_collapse','cyberpsychosis','detonate_grenade'):
            for tier in (4,5):
                assert f'assets/cybernetics2077/models/item/{family}_tier_{tier}.json' in names
                assert f'item.cybernetics2077.{family}_tier_{tier}' in language
            sprite=z.read(f'assets/cybernetics2077/textures/item/{family}.png')
            assert struct.unpack('>II',sprite[16:24])==(32,32)
            assert not any('/recipe/' in n and family in n for n in names)
        for cls in ('forbidden/ForbiddenKind','forbidden/ForbiddenContent','forbidden/ForbiddenState','forbidden/ForbiddenRuntime','mixin/DeferredWoundMixin','mixin/DeferredHealthAccess','client/ui/ForbiddenTooltip','client/ui/ForbiddenClient','forbidden/ForbiddenImplant','forbidden/ForbiddenFabrication','net/NetProjection','net/NetDeck','net/NetScenery','client/net/NetAiGeometry','client/net/RogueMesh','client/net/VoraxModel','net/NetEncounter','net/NetArena','net/NetSerpent','net/SerpentPath','net/VoraxArena','net/NetPhase','net/NetTrials','net/NetPressure','net/NetFeedback','net/NetrunningChair','client/ui/NetHud','mixin/PlayerSaveAccess','net/NetRules','net/NetSession','net/NetRuntime','net/NetChunkGenerator','net/NetContent','net/NetBody','net/RogueAI','net/PalinodeCipher','net/NetNetwork','client/net/NetScene','client/net/NetReach','client/net/NetHum','client/ui/NetAccessScreen','mixin/NetMovementMixin'):
            assert 'dev/cybernetics2077/'+cls+'.class' in names, 'Missing Net implementation: '+cls
        assert struct.unpack('>II',z.read('assets/cybernetics2077/textures/gui/net/phase.png')[16:24])==(32,32)
        for name in ('neural_access_terminal','rogue_ai_fragment'):
            assert struct.unpack('>II',z.read('assets/cybernetics2077/textures/item/'+name+'.png')[16:24])==(32,32)
            assert 'assets/cybernetics2077/models/item/'+name+'.json' in names
        assert json.loads(z.read('data/cybernetics2077/dimension/net.json'))['generator']['type']=='cybernetics2077:net'
        assert json.loads(z.read('data/cybernetics2077/dimension_type/net.json'))['effects']=='cybernetics2077:net'
        assert 'data/minecraft/worldgen/world_preset/flat.json' not in names, 'Test world preset leaked into release'
        for ext in ('fsh','vsh','json'):
            for shader in ('blackwall','net_hazard'):
                assert f'assets/cybernetics2077/shaders/core/{shader}.{ext}' in names
        for item in ('netrunning_chair','temporal_echo_regulator','distributed_pain_matrix','predatory_motor_lattice','palinode_component','mercator_component','vorax_component'):
            assert f'assets/cybernetics2077/models/item/{item}.json' in names
            assert 'item.cybernetics2077.'+item in language or 'block.cybernetics2077.'+item in language
            sprite=z.read(f'assets/cybernetics2077/textures/item/{item}.png')
            assert struct.unpack('>II',sprite[16:24])==(32,32)
        assert 'data/minecraft/worldgen/world_preset/flat.json' not in names, 'Review dimension preset shipped'
        for cls in ('client/net/NetFields', 'net/NetSound'):
            assert f'dev/cybernetics2077/{cls}.class' in names
        sounds=json.loads(z.read('assets/cybernetics2077/sounds.json'))
        for name in ('blackwall_ambience','blackwall_breach','blackwall_touch','blackwall_transfer',
                     'net_upload','net_reject','net_anchor','net_phase','net_secured',
                     'palinode_memory','palinode_warning','palinode_surge','palinode_hit',
                     'mercator_packet','mercator_delivery','mercator_gate','mercator_warning',
                     'vorax_lock','vorax_seal'):
            assert sounds[name]['subtitle'] in language
            assert sounds[name]['sounds'][0]['name']=='cybernetics2077:'+name
            assert z.read('assets/cybernetics2077/sounds/'+name+'.ogg').startswith(b'OggS')
        for name in ('neural_body','palinode'):
            assert json.loads(z.read('data/cybernetics2077/loot_table/entities/'+name+'.json'))['pools']==[]
        assert 'dev/cybernetics2077/city/StreetCredCommands.class' in names
        for key in ('query', 'changed'):
            assert 'cybernetics2077.command.streetcred.'+key in language
        assert 'assets/cybernetics2077/models/item/frag_grenade.json' in names
        assert 'data/cybernetics2077/damage_type/detonate_grenade.json' in names
        assert 'data/cybernetics2077/tags/entity_type/ultimate_resistant.json' in names
        assert 'assets/cybernetics2077/models/item/creative_sandevistan_tier_5.json' in names
        assert language['item.cybernetics2077.creative_sandevistan_tier_5'] == 'Creative Sandevistan — Tier 5'
        for n in names:
            if n.startswith('data/') and ('/recipe/' in n or '/loot_table/' in n):
                assert b'creative_sandevistan' not in z.read(n), 'Creative implant in survival acquisition: '+n
        for cls in ('temporal/GunRecoveryClock', 'compat/GunRecovery', 'mixin/TacZRecoveryMixin', 'mixin/TacZBurstRecoveryMixin', 'mixin/client/TacZClientRecoveryMixin'):
            assert 'dev/cybernetics2077/'+cls+'.class' in names, 'Missing gun recovery integration: '+cls
        for cls in ('psychosis/CyberpsychosisProgress','psychosis/CyberpsychosisState','psychosis/CyberpsychosisRuntime','psychosis/PsychosisEffects','cyberware/QuantumTuner','cyberware/CyberwareCooldowns','cyberware/PoisonAttribution','mixin/MobCyberarmDamageMixin','psychosis/ImmunoblockerItem','psychosis/ImplantLock','client/ui/CyberpsychosisClient'):
            assert 'dev/cybernetics2077/'+cls+'.class' in names, 'Missing cyberpsychosis implementation: '+cls
        assert language['item.cybernetics2077.immunoblocker']=='Immunoblocker'
        assert struct.unpack('>II',z.read('assets/cybernetics2077/textures/item/immunoblocker.png')[16:24])==(32,32)
        assert json.loads(z.read('assets/cybernetics2077/models/item/immunoblocker.json'))['textures']['layer0']=='cybernetics2077:item/immunoblocker'
        for family in ('gorilla_arms','thermal_gorilla_arms','electrical_gorilla_arms','toxic_gorilla_arms'):
            for tier in range(2,6):
                assert f'assets/cybernetics2077/models/item/{family}_tier_{tier}.json' in names
                assert f'item.cybernetics2077.{family}_tier_{tier}' in language
            assert struct.unpack('>II',z.read(f'assets/cybernetics2077/textures/item/{family}.png')[16:24])==(32,32)
            assert not any('/recipe/' in n and family in n for n in names)
        for lod in ('near','far'):
            data=z.read(f'assets/cybernetics2077/meshes/gorilla/{lod}.gmesh')
            assert data[:12]==struct.pack('>III',0x474f5241,1,21)
        for cls in ('combat/GorillaRuntime','combat/GorillaRules','cyberware/GorillaArmsItem','client/gorilla/GorillaClient','client/gorilla/GorillaMesh','client/gorilla/GorillaRig','client/gorilla/GorillaView','client/gorilla/GorillaMobLayer','client/gorilla/GorillaArmRig'):
            assert 'dev/cybernetics2077/'+cls+'.class' in names
        for family in ('monowire','thermal_monowire','electrical_monowire','toxic_monowire'):
            for tier in range(2,6):
                assert f'assets/cybernetics2077/models/item/{family}_tier_{tier}.json' in names
                assert f'item.cybernetics2077.{family}_tier_{tier}' in language
            assert f'assets/cybernetics2077/textures/item/{family}.png' in names
        for lod in ('near','far'):
            data=z.read(f'assets/cybernetics2077/meshes/monowire/{lod}.wmesh')
            assert data[:12]==struct.pack('>III',0x57495245,1,6), 'Invalid Monowire mesh header'
        for cls in ('combat/MonowireRuntime','combat/MonowireRules','cyberware/MonowireItem','client/monowire/MonowireClient','client/monowire/MonowireMesh','client/monowire/WireDynamics','client/monowire/MonowireView'):
            assert 'dev/cybernetics2077/'+cls+'.class' in names
        assert 'assets/cybernetics2077/textures/entity/cyberpsycho.png' in names
        assert not [n for n in names if 'canto' in n.lower() or '/recipe/' in n and any(d['id'] in n for d in definitions)], 'Excluded cyberdeck or unrequested cyberware recipes'
    for required in ('dev/cybernetics2077/Cybernetics2077.class',
                     'dev/cybernetics2077/mob/EnhancedMobs.class',
                     'dev/cybernetics2077/mob/SalvageOdds.class',
                     'dev/cybernetics2077/mob/IconicOdds.class',
                     'dev/cybernetics2077/mob/IconicRequisition.class',
                     'dev/cybernetics2077/temporal/SandevistanModel.class',
                     'dev/cybernetics2077/temporal/ApogeeEffects.class',
                     'dev/cybernetics2077/temporal/PistonTime.class',
                     'dev/cybernetics2077/temporal/AnimationLattice.class',
                     'dev/cybernetics2077/client/temporal/BlockAnimations.class',
                     'dev/cybernetics2077/client/temporal/AnimationShaders.class',
                     'assets/cybernetics2077/shaders/include/local_animation.glsl',
                     'dev/cybernetics2077/mob/DamagedCyberneticPart.class',
                     'dev/cybernetics2077/client/EnhancedMobLayer.class',
                     'dev/cybernetics2077/city/DeliveryContracts.class',
                     'dev/cybernetics2077/combat/QuickhackEffects.class',
                     'dev/cybernetics2077/deck/QuickhackKind.class',
                     'dev/cybernetics2077/city/DailyStock.class',
                     'dev/cybernetics2077/city/DeliveryContract.class',
                     'dev/cybernetics2077/city/ClinicDirectory.class',
                     'assets/cybernetics2077/models/item/delivery_contract.json',
                     'assets/cybernetics2077/textures/item/delivery_contract.png',
                     'dev/cybernetics2077/client/ui/CyberwareScreen.class',
                     'dev/cybernetics2077/client/ui/HologramRenderer.class',
                     'dev/cybernetics2077/bench/CyberneticsBenchMenu.class',
                     'dev/cybernetics2077/client/ui/ScannerClient.class',
                     'dev/cybernetics2077/deck/CyberdeckMenu.class',
                     'dev/cybernetics2077/combat/CyberwareRuntime.class',
                     'dev/cybernetics2077/client/mantis/MantisMesh.class',
                     'dev/cybernetics2077/client/mantis/MantisArticulation.class',
                     'dev/cybernetics2077/client/mantis/MantisMeshData.class',
                     'dev/cybernetics2077/client/mantis/MantisBlenderMesh.class',
                     'dev/cybernetics2077/client/mantis/MantisMaterial.class',
                     'dev/cybernetics2077/client/mantis/MantisSkinPanels.class',
                     'assets/cybernetics2077/meshes/mantis/near.cymesh',
                     'assets/cybernetics2077/meshes/mantis/far.cymesh',
                     'dev/cybernetics2077/client/mantis/MantisElementalEffects.class',
                     'assets/cybernetics2077/textures/entity/mantis_elemental.png',
                     'assets/cybernetics2077/textures/entity/mantis_blender.png',
                     'dev/cybernetics2077/client/mantis/MantisRig.class',
                     'dev/cybernetics2077/client/mantis/MantisView.class',
                     'dev/cybernetics2077/client/mantis/MantisDeployment.class',
                     'dev/cybernetics2077/client/mantis/NativeArmSkin.class',
                     'dev/cybernetics2077/combat/LungePath.class',
                     'dev/cybernetics2077/combat/MantisHands.class',
                     'dev/cybernetics2077/cyberware/OpticsItem.class',
                     'dev/cybernetics2077/cyberware/MantisBladesItem.class',
                     'dev/cybernetics2077/cyberware/CyberwareTier.class',
                     'dev/cybernetics2077/cyberware/Augment.class',
                     'dev/cybernetics2077/cyberware/AugmentExpansion.class',
                     'dev/cybernetics2077/temporal/Sandevistan.class',
                     'dev/cybernetics2077/temporal/LocalTime.class',
                     'dev/cybernetics2077/temporal/TemporalEnvironment.class',
                     'dev/cybernetics2077/temporal/TemporalScheduled.class',
                     'dev/cybernetics2077/temporal/TemporalTickAccess.class',
                     'dev/cybernetics2077/client/temporal/TemporalWeather.class',

                     'dev/cybernetics2077/client/temporal/TemporalMesh.class',
                     'dev/cybernetics2077/client/temporal/TrailTransform.class',
                     'dev/cybernetics2077/client/temporal/TrailStyle.class',
                     'dev/cybernetics2077/client/temporal/SandevistanLens.class',
                     'data/cybernetics2077/damage_type/cybernetic_discharge.json',
                     'dev/cybernetics2077/cyberware/AugmentItem.class',
                     'dev/cybernetics2077/cyberware/AugmentState.class',
                     'dev/cybernetics2077/cyberware/AugmentRuntime.class',
                     'dev/cybernetics2077/client/ui/AugmentClient.class',
                     'dev/cybernetics2077/mixin/OpticalCamoMixin.class',
                     'dev/cybernetics2077/mixin/MantisHandsMixin.class',
                     'cybernetics2077.common.mixins.json',
                     'dev/cybernetics2077/mixin/client/MantisTravelMixin.class',
                     'assets/cybernetics2077/textures/item/cyberdeck_tier_1.png',
                     'assets/cybernetics2077/textures/item/mantis_claws_tier_1.png',
                     'data/cybernetics2077/damage_type/short_circuit.json',
                     'cybernetics2077.mixins.json',
                     'assets/cybernetics2077/font/rajdhani-license.txt'):
        assert versioned(required) in names, required
    if not forge:
        assert metadata['mods'][0]['logoFile'] in names
        assert struct.unpack('>II',z.read(metadata['mods'][0]['logoFile'])[16:24])==(128,128)
        for name in names:
            if name.startswith('assets/cybernetics2077/textures/item/') and name.endswith('.png'):
                png=z.read(name)
                assert struct.unpack('>II',png[16:24])==sprite_size and png[25]==6, name
        for required in (
            'dev/cybernetics2077/cyberware/CyberwareCapacity.class',
            'dev/cybernetics2077/city/BountyCombat.class',
            'dev/cybernetics2077/CreativeContent.class',
            'dev/cybernetics2077/mob/Cyberpsycho.class',
            'dev/cybernetics2077/mob/CyberpsychoCombat.class',
            'dev/cybernetics2077/mob/CyberpsychoLoadouts.class',
            'dev/cybernetics2077/mob/CyberpsychoRules.class',
            'dev/cybernetics2077/client/ui/CyberpsychoRenderer.class',
            'assets/cybernetics2077/models/item/cyberpsycho_spawn_egg.json',
            'data/cybernetics2077/loot_table/entities/cyberpsycho.json',
            'dev/cybernetics2077/client/GuidedBulletClient.class',
            'dev/cybernetics2077/client/SmoothBulletClient.class',
            'dev/cybernetics2077/client/GunCycleTime.class',
            'dev/cybernetics2077/temporal/BulletTime.class',
            'dev/cybernetics2077/temporal/FlightMath.class',
            'dev/cybernetics2077/temporal/BulletFlightAccess.class',
            'dev/cybernetics2077/mixin/client/TacZAnimationTimeMixin.class',
            'dev/cybernetics2077/client/ReboundTrailClient.class',
            'dev/cybernetics2077/client/ui/ServiceStyle.class',
            'dev/cybernetics2077/mixin/TacZBulletMixin.class',
            'dev/cybernetics2077/mixin/TacZTweaksTraceMixin.class',
            'dev/cybernetics2077/mixin/client/TacZBulletVisualMixin.class',
            'dev/cybernetics2077/mixin/client/TacZTracerMixin.class',
        ):
            assert required in names, required
    assert not any(n.endswith(('.blend','.py','.cyh')) or 'DiagnosticModel' in n for n in names), 'Replaced hologram pipeline leaked into release'
    assert 'assets/cybernetics2077/textures/entity/diagnostic.png' not in names, 'Diagnostic placeholder skin still shipped'
    for icon in ('optical_scanner','cyberdeck_tier_1','mantis_claws_tier_1','short_circuit_tier_1'):
        png=z.read('assets/cybernetics2077/textures/item/'+icon+'.png')
        assert struct.unpack('>II',png[16:24]) == sprite_size, 'Incorrect equipment sprite dimensions: '+icon
    assert struct.unpack('>II', z.read('assets/cybernetics2077/textures/entity/mantis_elemental.png')[16:24]) == (64, 32)
    recipes = {n for n in names if n.startswith(versioned('data/cybernetics2077/recipe/')) and n.endswith('.json')}
    unlocks = {n for n in names if n.startswith(versioned('data/cybernetics2077/advancement/recipes/')) and n.endswith('.json')}
    utility_recipes = {versioned('data/cybernetics2077/recipe/cybernetics_bench.json')}
    if not forge:
        utility_recipes.add('data/cybernetics2077/recipe/neural_access_terminal.json')
        utility_recipes.add('data/cybernetics2077/recipe/netrunning_chair.json')
    assert recipes == utility_recipes, 'Cyberware crafting/upgrade recipes shipped'
    assert unlocks == {versioned('data/cybernetics2077/advancement/recipes/cybernetics_bench.json')}, 'Removed recipe unlocks shipped'
    bench = json.loads(z.read('data/cybernetics2077/recipe/cybernetics_bench.json'))
    assert bench['type'] == 'minecraft:crafting_shaped' and bench['result']['item' if forge else 'id'] == 'cybernetics2077:cybernetics_bench'
    if not forge:
        terminal = json.loads(z.read('data/cybernetics2077/recipe/neural_access_terminal.json'))
        assert terminal['type']=='minecraft:crafting_shaped' and terminal['result']['id']=='cybernetics2077:neural_access_terminal'
    advancement = json.loads(z.read(next(iter(unlocks))))
    assert advancement['rewards']['recipes'] == ['cybernetics2077:cybernetics_bench']
    lang = json.loads(z.read('assets/cybernetics2077/lang/en_us.json'))
    if not forge:
        part_audit=json.loads((root/'art/inventory-icons/damaged-parts-export-report.json').read_text())
        assert part_audit['sourceArtworkChanged'] is False and len(part_audit['sprites'])==5
        part_rows={e['tier']:e for e in part_audit['sprites']}
    for tier in range(1,6):
        part=f'damaged_cybernetic_part_tier_{tier}'
        assert lang['item.cybernetics2077.'+part].endswith(f'Tier {tier}')
        model=json.loads(z.read(f'assets/cybernetics2077/models/item/{part}.json'))
        assert model['textures']['layer0']=='cybernetics2077:item/'+part
        png=z.read(f'assets/cybernetics2077/textures/item/{part}.png')
        assert struct.unpack('>II',png[16:24])==sprite_size
        if not forge:
            assert part_rows[tier]['canvas']==[32,32] and part_rows[tier]['bounds']==[4,5,28,26]
            assert hashlib.sha256(png).hexdigest()==part_rows[tier]['sha256'], 'Salvage icon differs from normalized export: '+part
    for original, prefix, title in (
        ('optical_scanner', 'kiroshi_optics', 'Basic Kiroshi Optics'),
        ('cyberdeck_tier_1', 'militech_paraline', 'Militech Paraline'),
        ('mantis_claws_tier_1', 'mantis_blades', 'Mantis Blades'),
        ('short_circuit_tier_1', 'short_circuit', 'Short Circuit')):
        assert lang['item.cybernetics2077.' + original] == title
        for tier in range(2, 6):
            item = f'{prefix}_tier_{tier}'
            assert lang['item.cybernetics2077.' + item] == title
            model = json.loads(z.read(f'assets/cybernetics2077/models/item/{item}.json'))
            assert model['parent'] == 'cybernetics2077:item/' + original
    for tier in range(3,6):
        item=f'raven_microcyber_tier_{tier}'
        assert lang['item.cybernetics2077.'+item]=='Raven Microcyber'
        assert f'assets/cybernetics2077/models/item/{item}.json' in names
    for kind, first in {'overheat':1,'contagion':2,'reboot_optics':1,'cripple_movement':2,'synapse_burnout':3}.items():
        png=z.read(f'assets/cybernetics2077/textures/item/{kind}.png')
        assert struct.unpack('>II',png[16:24])==sprite_size
        for tier in range(first,6):
            item=f'{kind}_tier_{tier}'
            assert 'item.cybernetics2077.'+item in lang
            assert f'assets/cybernetics2077/models/item/{item}.json' in names
        for tier in range(1,first):
            assert f'assets/cybernetics2077/models/item/{kind}_tier_{tier}.json' not in names
    for tier in range(1, 6):
        chip=f'iconic_requisition_tier_{tier}'
        assert 'item.cybernetics2077.'+chip in lang
        assert f'assets/cybernetics2077/models/item/{chip}.json' in names
        png=z.read(f'assets/cybernetics2077/textures/item/{chip}.png')
        assert struct.unpack('>II',png[16:24])==sprite_size
    assert 'cybernetics2077.implant.iconic' in lang
    augment_starts = {
        'ex_disk': 3, 'memory_boost': 2, 'biodyne_berserk': 2, 'kiroshi_clairvoyant_optics': 3,
        'bionic_joints': 1, 'epimorphic_skeleton': 4, 'neofiber': 3, 'adrenaline_converter': 1,
        'blood_pump': 2, 'heal_on_kill': 1, 'subdermal_armor': 1, 'optical_camo': 2,
        'reinforced_tendons': 2, 'fortified_ankles': 2, 'dynalar_sandevistan': 2, 'militech_apogee_sandevistan': 5,
        'ram_upgrade': 1,
        'self_ice': 3,
        'kiroshi_doomsayer_optics': 1,
        'kiroshi_stalker_optics': 1,
        'dense_marrow': 2,
        'para_bellum': 3,
        'stabber': 2,
        'visual_cortex_support': 1,
        'biomonitor': 1,
        'second_heart': 4,
        'shock_n_awe': 1,
        'pain_editor': 4,
        'lynx_paws': 2,
        'jenkins_tendons': 2,
        'smart_link': 1, 'ballistic_coprocessor': 1, 'microgenerator': 1,
        'handle_wrap': 3, 'shock_absorber': 1, 'immovable_force': 2,
    }
    if not forge:
        assert 'dev/cybernetics2077/mob/MobCyberwarePool.class' in names
        for cls in ('BountyRules', 'BountyLedger', 'BountyContracts', 'BountyNetwork', 'BountyContract'):
            assert f'dev/cybernetics2077/city/{cls}.class' in names
        png = z.read('assets/cybernetics2077/textures/item/bounty_contract.png')
        assert struct.unpack('>II', png[16:24]) == sprite_size
        assert lang['item.cybernetics2077.bounty_contract'] == 'Bounty Dossier'
        augment_starts['davids_sandevistan'] = 5
    assert 'data/cybernetics2077/recipe/mantis_claws_tier_1.json' not in names
    assert not any('CrossbowReloadMixin' in n for n in names), 'Obsolete crossbow reload hook shipped'
    for variant, title in [('thermal', 'Thermal'), ('electrical', 'Electrifying'), ('toxic', 'Toxic')]:
        icon = variant + '_mantis_blades'
        assert struct.unpack('>II', z.read(f'assets/cybernetics2077/textures/item/{icon}.png')[16:24]) == sprite_size
        assert struct.unpack('>II', z.read(f'assets/cybernetics2077/textures/entity/mantis_{variant}.png')[16:24]) == (512, 544)
        for lod in ('near', 'far'):
            assert f'assets/cybernetics2077/meshes/mantis/{variant}_{lod}.cymesh' in names
        for tier in range(2, 6):
            item = f'{icon}_tier_{tier}'
            assert lang['item.cybernetics2077.' + item] == title + ' Mantis Blades'
            assert f'assets/cybernetics2077/models/item/{item}.json' in names
        assert f'assets/cybernetics2077/models/item/{icon}_tier_1.json' not in names
    for cls in ('combat/HandsRuntime', 'combat/HandsRules', 'combat/MantisEffects',
                'combat/SecondaryDamage', 'cyberware/MantisVariant', 'client/ui/HandsClient',
                'mixin/LivingDamageMemory'):
        assert f'dev/cybernetics2077/{cls}.class' in names
    for damage in ('mantis_thermal', 'mantis_electrical', 'mantis_toxic', 'mantis_bleed', 'hand_discharge'):
        assert f'data/cybernetics2077/damage_type/{damage}.json' in names

    for implant, first in augment_starts.items():
        png = z.read(f'assets/cybernetics2077/textures/item/{implant}.png')
        assert struct.unpack('>II', png[16:24]) == sprite_size
        for tier in range(first, 6):
            item = f'{implant}_tier_{tier}'
            assert lang['item.cybernetics2077.' + item] == lang['cybernetics2077.augment.' + implant]
            model = json.loads(z.read(f'assets/cybernetics2077/models/item/{item}.json'))
            assert model['textures']['layer0'] == 'cybernetics2077:item/' + implant
            assert f'data/cybernetics2077/recipe/{item}.json' not in names, 'Unrequested expansion recipe'
        if first > 1:
            assert f'assets/cybernetics2077/models/item/{implant}_tier_{first - 1}.json' not in names
    for sound in ('sandy_on', 'sandy_off', 'sandy_hum'):
        assert z.read(f'assets/cybernetics2077/sounds/{sound}.ogg').startswith(b'OggS')
        assert sound in json.loads(z.read('assets/cybernetics2077/sounds.json'))
    for shader in ('temporal_ghost', 'temporal_lens'):
        for extension in ('json', 'vsh', 'fsh'):
            assert f'assets/cybernetics2077/shaders/core/{shader}.{extension}' in names
    for mixin in json.loads(z.read('cybernetics2077.mixins.json'))['client']:
        assert 'dev/cybernetics2077/mixin/client/'+mixin+'.class' in names
    for mixin in json.loads(z.read('cybernetics2077.common.mixins.json'))['mixins']:
        assert 'dev/cybernetics2077/mixin/'+mixin+'.class' in names
    city_blocks=('reinforced_panel','clinic_tile','ribbed_floor','medical_cabinet','vent_grille',
                 'diagnostic_monitor','surgical_chair','surgical_footrest','ceiling_truss',
                 'surgical_light','service_pipe','cyan_strip','red_strip','green_strip',
                 'bar_counter','bar_stool','ripperdoc_sign','afterlife_sign','bottle_shelf',
                 'bar_corner','canopy_panel','ceiling_diffuser','recessed_panel','facade_duct','booth_seat')
    for block in city_blocks:
        assert 'block.cybernetics2077.'+block in lang
        model=json.loads(z.read(f'assets/cybernetics2077/models/block/{block}.json'))
        assert model['parent']=='minecraft:block/block', 'Furniture lacks standard block display inheritance'
        item_model=json.loads(z.read(f'assets/cybernetics2077/models/item/{block}.json'))
        for view,budget in [('gui',.625),('firstperson_righthand',.4),('firstperson_lefthand',.4),('thirdperson_righthand',.375),('thirdperson_lefthand',.375),('ground',.25),('fixed',.5)]:
            assert view in item_model['display'] and max(item_model['display'][view]['scale'])<=budget
        states=json.loads(z.read(f'assets/cybernetics2077/blockstates/{block}.json'))
        assert set(states['variants'])=={'facing='+d for d in ('north','east','south','west')}
        assert f'assets/cybernetics2077/models/item/{block}.json' in names
        assert versioned(f'data/cybernetics2077/loot_table/blocks/{block}.json') in names
        for texture in model['textures'].values():
            assert 'assets/'+texture.replace(':','/textures/')+'.png' in names, texture
        for part in model['elements']:
            assert all(-16<=v<=32 for v in part['from']+part['to']), 'Out-of-range geometry'
            if part['from']==[0,0,0] and part['to']==[16,16,16]:
                assert all(face.get('cullface')==name for name,face in part['faces'].items()), 'Unculled full cube'
    for skin in ('ripperdoc','ripperdoc_iris','fixer_mara','fixer_ren'):
        png=z.read('assets/cybernetics2077/textures/entity/'+skin+'.png');assert struct.unpack('>II',png[16:24])==(64,64)
    for cls in ('CityContent','CityPoolElement','VillageServices','CityResident','RipperdocMenu','FixerMenu','StreetAccount','CyberwareCatalogue'):
        assert f'dev/cybernetics2077/city/{cls}.class' in names
    for cls in ('RipperdocScreen','FixerScreen','CityResidentRenderer'):
        assert f'dev/cybernetics2077/client/ui/{cls}.class' in names
    sys.path.insert(0,str(root/'art/city'))
    from nbt import read as read_structure
    for building,people in [('clinic_small',1),('clinic_large',1),('afterlife',2)]:
        template=read_structure(z.read(f'data/cybernetics2077/structure/village/{building}.nbt'))
        assert len(template['entities'])==people
        assert sum(template['palette'][b['state']]['Name']=='minecraft:jigsaw' for b in template['blocks'])==3
        assert sum(template['palette'][b['state']]['Name']=='minecraft:barrel' for b in template['blocks'])==1
        for entry in template['palette']:
            if entry['Name'].startswith('cybernetics2077:'):
                assert entry['Name'].split(':')[1] in city_blocks
        pool=json.loads(z.read(f'data/cybernetics2077/worldgen/template_pool/village/{building}.json'))
        assert pool['elements'][0]['element']['element_type']=='cybernetics2077:supported_building'
        assert versioned(f'data/cybernetics2077/loot_table/chests/{building}.json') in names
    for entry in names:
        if entry.endswith('.class'):
            major = struct.unpack('>H', z.read(entry)[6:8])[0]
            assert major <= (61 if forge else 65), f'Wrong Java target: {entry}'
            if forge: assert b'net/neoforged/' not in z.read(entry), entry
    for cls in ('compat/TacZCompat', 'mixin/TacZGunDataMixin', 'mixin/TacZBurstMixin',
                'mixin/client/TacZRecoilMixin', 'mixin/client/TacZClientBurstMixin'):
        assert f'dev/cybernetics2077/{cls}.class' in names
    if not forge:
        assert 'dev/cybernetics2077/mixin/client/TacZCrosshairMixin.class' in names
    if forge:
        assert 'META-INF/neoforge.mods.toml' not in names
        assert 'cybernetics2077.refmap.json' in names
        assert any(n.startswith('META-INF/jarjar/') and 'mixinextras-forge' in n for n in names)
        for shader in ('hologram', 'temporal_ghost', 'skin_composite', 'ui_texture'):
            data = json.loads(z.read(f'assets/cybernetics2077/shaders/core/{shader}.json'))
            assert data.get('attributes') and data.get('blend'), shader
print(f'PASS: standalone metadata, classes, resource parity, JSON, font license, no review fixtures: {jar.name}')
