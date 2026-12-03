# Every-family cyberware audit

All listed tiers passed the physical install → runtime lookup → save/load → malfunction → removal matrix. Routes below were reviewed in source. Focused conditional/combat tests are in [CyberwareAuditGameTests](../../../../docs/review/CyberwareAuditGameTests.java) and the existing linked suites; the matrix alone does not prove every conditional ability or every possible loadout.

| Family | Tiers checked | Runtime routes / scope |
| --- | --- | --- |
| Adrenaline Booster (`adrenaline_booster`) | 1, 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Adrenaline Converter (`adrenaline_converter`) | 1, 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Adreno-trigger (`adreno_trigger`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java) |
| Arasaka (`arasaka`) | 1, 2, 3, 4, 5 | Physical program slots, RAM/cost/duration/queue calculations, upload/payload runtime and deck-swap reconciliation. |
| Atomic Sensors (`atomic_sensors`) | 1, 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Axolotl (`axolotl`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Ballistic Coprocessor (`ballistic_coprocessor`) | 1, 2, 3, 4, 5 | [HandsRuntime](../../../../src/main/java/dev/cybernetics2077/combat/HandsRuntime.java), [TacZCompat](../../../../src/main/java/dev/cybernetics2077/compat/TacZCompat.java) |
| Behavioral Imprint-synced Faceplate (`behavioral_imprint_synced_faceplate`) | 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java) |
| Bioconductor (`bioconductor`) | 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| BioDyne Berserk (`biodyne_berserk`) | 2, 3, 4, 5 | [BerserkSpecs](../../../../src/main/java/dev/cybernetics2077/cyberware/BerserkSpecs.java) |
| Biomonitor (`biomonitor`) | 1, 2, 3, 4, 5 | [AugmentExpansion](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentExpansion.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Bionic Joints (`bionic_joints`) | 1, 2, 3, 4, 5 | Shared attribute table and equipment lifecycle. |
| Biotech Sigma (`biotech_sigma`) | 2, 3, 4, 5 | Physical program slots, RAM/cost/duration/queue calculations, upload/payload runtime and deck-swap reconciliation. |
| Black Mamba (`black_mamba`) | 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Blood Pump (`blood_pump`) | 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Camillo RAM Manager (`camillo_ram_manager`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java) |
| Carapace (`carapace`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Cellular Adapter (`cellular_adapter`) | 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Chitin (`chitin`) | 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Chrome Compressor (`chrome_compressor`) | 4, 5 | Shared attribute table and equipment lifecycle. |
| Clutch Padding (`clutch_padding`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Cogito Lattice (`cogito_lattice`) | 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Countershell (`countershell`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| COX-2 Cybersomatic Optimizer (`cox_2_cybersomatic_optimizer`) | 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Creative Sandevistan (`creative_sandevistan`) | 5 | Shared attribute table and equipment lifecycle. |
| David's Sandevistan (`davids_sandevistan`) | 5 | Shared attribute table and equipment lifecycle. |
| Deep-field Visual Interface (`deep_field_visual_interface`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Defenzikov (`defenzikov`) | 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Dense Marrow (`dense_marrow`) | 2, 3, 4, 5 | [AugmentExpansion](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentExpansion.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Dynalar Sandevistan (`dynalar_sandevistan`) | 2, 3, 4, 5 | Shared attribute table and equipment lifecycle. |
| Electrical Mantis Blades (`electrical_mantis_blades`) | 2, 3, 4, 5 | Typed cyberarm contacts, [MantisEffects](../../../../src/main/java/dev/cybernetics2077/combat/MantisEffects.java), weapon modifiers and native first/third-person review. |
| Electrical Monowire (`electrical_monowire`) | 2, 3, 4, 5 | Typed cyberarm contacts, [MantisEffects](../../../../src/main/java/dev/cybernetics2077/combat/MantisEffects.java), weapon modifiers and native first/third-person review. |
| Electromag Recycler (`electromag_recycler`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Epimorphic Skeleton (`epimorphic_skeleton`) | 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Ex-Disk (`ex_disk`) | 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Feedback Circuit (`feedback_circuit`) | 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Feen-X (`feen_x`) | 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Fortified Ankles (`fortified_ankles`) | 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Handle Wrap (`handle_wrap`) | 3, 4, 5 | [HandsRuntime](../../../../src/main/java/dev/cybernetics2077/combat/HandsRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Heal-On-Kill (`heal_on_kill`) | 1, 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Immovable Force (`immovable_force`) | 2, 3, 4, 5 | [HandsRuntime](../../../../src/main/java/dev/cybernetics2077/combat/HandsRuntime.java), [TacZCompat](../../../../src/main/java/dev/cybernetics2077/compat/TacZCompat.java) |
| Isometric Stabilizer (`isometric_stabilizer`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Jenkins’ Tendons (`jenkins_tendons`) | 2, 3, 4, 5 | [AugmentExpansion](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentExpansion.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Tattoo: Johnny’s Special (`johnnys_special`) | 1, 2, 3, 4, 5 | Cosmetic inventory item; no combat modifier. |
| Kerenzikov (`kerenzikov`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java) |
| Kerenzikov Boost System (`kerenzikov_boost_system`) | 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Kinetic Frame (`kinetic_frame`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Kiroshi "Clairvoyant" Optics (`kiroshi_clairvoyant_optics`) | 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java) |
| Kiroshi “Cockatrice” Optics (`kiroshi_cockatrice_optics`) | 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Kiroshi “Doomsayer” Optics (`kiroshi_doomsayer_optics`) | 1, 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java) |
| Kiroshi Optics (`kiroshi_optics`) | 1, 2, 3, 4, 5 | Scanner installation/range, actual scanner and cyberware menus. |
| Kiroshi “The Oracle” Optics (`kiroshi_oracle_optics`) | 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java) |
| Kiroshi “Sentry” Optics (`kiroshi_sentry_optics`) | 1, 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java) |
| Kiroshi “Stalker” Optics (`kiroshi_stalker_optics`) | 1, 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java) |
| Leeroy Ligament System (`leeroy_ligament_system`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Lynx Paws (`lynx_paws`) | 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [AugmentExpansion](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentExpansion.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Mechatronic Core (`mechatronic_core`) | 1, 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Memory Boost (`memory_boost`) | 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Microgenerator (`microgenerator`) | 1, 2, 3, 4, 5 | [HandsRuntime](../../../../src/main/java/dev/cybernetics2077/combat/HandsRuntime.java), [TacZCompat](../../../../src/main/java/dev/cybernetics2077/compat/TacZCompat.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Microrotors (`microrotors`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Militech “Apogee” Sandevistan (`militech_apogee_sandevistan`) | 5 | Shared attribute table and equipment lifecycle. |
| Militech Berserk (`militech_berserk`) | 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [BerserkSpecs](../../../../src/main/java/dev/cybernetics2077/cyberware/BerserkSpecs.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Militech “Falcon” Sandevistan (`militech_falcon_sandevistan`) | 4, 5 | Shared attribute table and equipment lifecycle. |
| Militech Paraline (`militech_paraline`) | 1, 2, 3, 4, 5 | Physical program slots, RAM/cost/duration/queue calculations, upload/payload runtime and deck-swap reconciliation. |
| Moore Tech Berserk (`moore_tech_berserk`) | 2, 3, 4, 5 | [BerserkSpecs](../../../../src/main/java/dev/cybernetics2077/cyberware/BerserkSpecs.java) |
| Nano-plating (`nano_plating`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| NeoFiber (`neofiber`) | 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Netwatch Netdriver (`netwatch_netdriver`) | 5 | Physical program slots, RAM/cost/duration/queue calculations, upload/payload runtime and deck-swap reconciliation. |
| Newton Module (`newton_module`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Optical Camo (`optical_camo`) | 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Pain Editor (`pain_editor`) | 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Painducer (`painducer`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Para Bellum (`para_bellum`) | 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Peripheral Inverse (`peripheral_inverse`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Physical Mantis Blades (`physical_mantis_blades`) | 2, 3, 4, 5 | Typed cyberarm contacts, [MantisEffects](../../../../src/main/java/dev/cybernetics2077/combat/MantisEffects.java), weapon modifiers and native first/third-person review. |
| Physical Monowire (`physical_monowire`) | 2, 3, 4, 5 | Typed cyberarm contacts, [MantisEffects](../../../../src/main/java/dev/cybernetics2077/combat/MantisEffects.java), weapon modifiers and native first/third-person review. |
| ProxiShield (`proxishield`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| QianT “Warp Dancer” Sandevistan (`qiant_warp_dancer`) | 2, 3, 4, 5 | Shared attribute table and equipment lifecycle. |
| Quantum Tuner (`quantum_tuner`) | 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| RAM Reallocator (`ram_reallocator`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java) |
| RAM Recoup (`ram_recoup`) | 1, 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| RAM Upgrade (`ram_upgrade`) | 1, 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [AugmentExpansion](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentExpansion.java) |
| RangeGuard (`rangeguard`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Rara Avis (`rara_avis`) | 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Raven Microcyber (`raven_microcyber`) | 3, 4, 5 | Physical program slots, RAM/cost/duration/queue calculations, upload/payload runtime and deck-swap reconciliation. |
| Reflex Tuner (`reflex_tuner`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java) |
| Reinforced Tendons (`reinforced_tendons`) | 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Revulsor (`revulsor`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java) |
| Scar Coalescer (`scar_coalescer`) | 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Scarab (`scarab`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Second Heart (`second_heart`) | 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [AugmentExpansion](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentExpansion.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Self-ICE (`self_ice`) | 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [AugmentExpansion](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentExpansion.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java) |
| Shock Absorber (`shock_absorber`) | 1, 2, 3, 4, 5 | [HandsRuntime](../../../../src/main/java/dev/cybernetics2077/combat/HandsRuntime.java), [TacZCompat](../../../../src/main/java/dev/cybernetics2077/compat/TacZCompat.java) |
| Shock-n-Awe (`shock_n_awe`) | 1, 2, 3, 4, 5 | [AugmentExpansion](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentExpansion.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Smart Link (`smart_link`) | 1, 2, 3, 4, 5 | [HandsRuntime](../../../../src/main/java/dev/cybernetics2077/combat/HandsRuntime.java) |
| Spring Joints (`spring_joints`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Stabber (`stabber`) | 2, 3, 4, 5 | [AugmentExpansion](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentExpansion.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Subdermal Armor (`subdermal_armor`) | 1, 2, 3, 4, 5 | Shared attribute table and equipment lifecycle. |
| Synaptic Accelerator (`synaptic_accelerator`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [CyberwareCooldowns](../../../../src/main/java/dev/cybernetics2077/cyberware/CyberwareCooldowns.java) |
| Tetratronic Rippler (`tetratronic_rippler`) | 1, 2, 3, 4, 5 | Physical program slots, RAM/cost/duration/queue calculations, upload/payload runtime and deck-swap reconciliation. |
| Thermal Mantis Blades (`thermal_mantis_blades`) | 2, 3, 4, 5 | Typed cyberarm contacts, [MantisEffects](../../../../src/main/java/dev/cybernetics2077/combat/MantisEffects.java), weapon modifiers and native first/third-person review. |
| Thermal Monowire (`thermal_monowire`) | 2, 3, 4, 5 | Typed cyberarm contacts, [MantisEffects](../../../../src/main/java/dev/cybernetics2077/combat/MantisEffects.java), weapon modifiers and native first/third-person review. |
| ThreatEvac (`threatevac`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Titanium Bones (`titanium_bones`) | 1, 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Tattoo: Together Forever (`together_forever`) | 1, 2, 3, 4, 5 | Cosmetic inventory item; no combat modifier. |
| Toxic Mantis Blades (`toxic_mantis_blades`) | 2, 3, 4, 5 | Typed cyberarm contacts, [MantisEffects](../../../../src/main/java/dev/cybernetics2077/combat/MantisEffects.java), weapon modifiers and native first/third-person review. |
| Toxic Monowire (`toxic_monowire`) | 2, 3, 4, 5 | Typed cyberarm contacts, [MantisEffects](../../../../src/main/java/dev/cybernetics2077/combat/MantisEffects.java), weapon modifiers and native first/third-person review. |
| Tattoo: Tyger Claws Dermal Imprint (`tyger_claws_dermal_imprint`) | 1, 2, 3, 4, 5 | [HandsRuntime](../../../../src/main/java/dev/cybernetics2077/combat/HandsRuntime.java) |
| Tyrosine Injector (`tyrosine_injector`) | 1, 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Universal Booster (`universal_booster`) | 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
| Visual Cortex Support (`visual_cortex_support`) | 1, 2, 3, 4, 5 | [AugmentExpansion](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentExpansion.java), [TacZCompat](../../../../src/main/java/dev/cybernetics2077/compat/TacZCompat.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Zetatech Berserk (`zetatech_berserk`) | 2, 3, 4, 5 | [AugmentRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/AugmentRuntime.java), [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java), [BerserkSpecs](../../../../src/main/java/dev/cybernetics2077/cyberware/BerserkSpecs.java), [MobImplants](../../../../src/main/java/dev/cybernetics2077/mob/MobImplants.java) |
| Zetatech Sandevistan (`zetatech_sandevistan`) | 2, 3, 4, 5 | [ExpansionRuntime](../../../../src/main/java/dev/cybernetics2077/cyberware/ExpansionRuntime.java) |
