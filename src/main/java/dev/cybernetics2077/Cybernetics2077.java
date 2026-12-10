package dev.cybernetics2077;

import dev.cybernetics2077.bench.*;
import dev.cybernetics2077.combat.CyberwareNetwork;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import dev.cybernetics2077.network.OpenCyberware;
import dev.cybernetics2077.scanner.ScannerNetwork;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;

@Mod(Cybernetics2077.ID)
public final class Cybernetics2077 {
  public static final String ID = "cybernetics2077";
  private static final DeferredRegister<net.minecraft.world.item.Item> ITEMS =
      DeferredRegister.create(Registries.ITEM, ID);
  private static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCKS =
      DeferredRegister.create(Registries.BLOCK, ID);
  public static final Supplier<net.minecraft.world.level.block.Block> BENCH =
      BLOCKS.register(
          "cybernetics_bench",
          () ->
              new CyberneticsBenchBlock(
                  net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                      .noOcclusion()
                      .strength(3.5f)
                      .sound(net.minecraft.world.level.block.SoundType.METAL)));
  public static final Supplier<net.minecraft.world.item.Item> BENCH_ITEM =
      ITEMS.register(
          "cybernetics_bench",
          () ->
              new net.minecraft.world.item.BlockItem(
                  BENCH.get(), new net.minecraft.world.item.Item.Properties()));
  public static final Supplier<dev.cybernetics2077.psychosis.ImmunoblockerItem> IMMUNOBLOCKER =
      ITEMS.register("immunoblocker", dev.cybernetics2077.psychosis.ImmunoblockerItem::new);
  private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES =
      DeferredRegister.create(Registries.ENTITY_TYPE, ID);
  public static final Supplier<dev.cybernetics2077.combat.FragGrenadeItem> FRAG_GRENADE =
      ITEMS.register("frag_grenade", dev.cybernetics2077.combat.FragGrenadeItem::new);
  public static final Supplier<
          net.minecraft.world.entity.EntityType<dev.cybernetics2077.combat.FragGrenade>>
      FRAG_ENTITY =
          ENTITIES.register(
              "frag_grenade",
              () ->
                  net.minecraft.world.entity.EntityType.Builder
                      .<dev.cybernetics2077.combat.FragGrenade>of(
                          dev.cybernetics2077.combat.FragGrenade::new,
                          net.minecraft.world.entity.MobCategory.MISC)
                      .sized(.2f, .2f)
                      .clientTrackingRange(8)
                      .updateInterval(2)
                      .build("frag_grenade"));
  // Keep the original tier-one registry IDs for existing saves and installed item components.
  public static final java.util.List<Supplier<OpticsItem>> OPTICS_TIERS =
      tiers("optical_scanner", "kiroshi_optics", OpticsItem::new);
  public static final java.util.List<Supplier<CyberdeckItem>> CYBERDECK_TIERS =
      tiers("cyberdeck_tier_1", "militech_paraline", CyberdeckItem::new);
  public static final java.util.List<Supplier<CyberdeckItem>> RAVEN_TIERS =
      java.util.stream.IntStream.rangeClosed(3, 5)
          .<Supplier<CyberdeckItem>>mapToObj(
              t ->
                  ITEMS.register(
                      "raven_microcyber_tier_" + t,
                      () -> new CyberdeckItem(CyberwareTier.of(t), CyberdeckItem.Model.RAVEN)))
          .toList();
  public static final java.util.List<Supplier<QuickhackItem>> SHORT_CIRCUIT_TIERS =
      tiers("short_circuit_tier_1", "short_circuit", QuickhackItem::new);
  public static final java.util.Map<QuickhackKind, java.util.List<Supplier<QuickhackItem>>>
      QUICKHACKS = registerQuickhacks();

  public static final java.util.Map<CyberdeckItem.Model, java.util.List<Supplier<CyberdeckItem>>>
      EXTRA_DECKS = registerExtraDecks();

  private static java.util.Map<CyberdeckItem.Model, java.util.List<Supplier<CyberdeckItem>>>
      registerExtraDecks() {
    var result =
        new java.util.EnumMap<CyberdeckItem.Model, java.util.List<Supplier<CyberdeckItem>>>(
            CyberdeckItem.Model.class);
    for (var model : CyberdeckItem.Model.values()) {
      if (model == CyberdeckItem.Model.PARALINE || model == CyberdeckItem.Model.RAVEN) continue;
      var list = new java.util.ArrayList<Supplier<CyberdeckItem>>();
      for (int t = CyberdeckItem.firstTier(model); t <= 5; t++) {
        var tier = CyberwareTier.of(t);
        list.add(
            ITEMS.register(
                CyberdeckItem.id(model) + "_tier_" + t, () -> new CyberdeckItem(tier, model)));
      }
      result.put(model, java.util.List.copyOf(list));
    }
    return java.util.Collections.unmodifiableMap(result);
  }

  public static CyberdeckItem deck(CyberdeckItem.Model model, int tier) {
    return model == CyberdeckItem.Model.PARALINE
        ? CYBERDECK_TIERS.get(tier - 1).get()
        : model == CyberdeckItem.Model.RAVEN
            ? RAVEN_TIERS.get(tier - 3).get()
            : EXTRA_DECKS.get(model).get(tier - CyberdeckItem.firstTier(model)).get();
  }

  private static java.util.Map<QuickhackKind, java.util.List<Supplier<QuickhackItem>>>
      registerQuickhacks() {
    var result =
        new java.util.EnumMap<QuickhackKind, java.util.List<Supplier<QuickhackItem>>>(
            QuickhackKind.class);
    result.put(QuickhackKind.SHORT_CIRCUIT, SHORT_CIRCUIT_TIERS);
    for (var kind : QuickhackKind.values()) {
      if (kind == QuickhackKind.SHORT_CIRCUIT) continue;
      var family = new java.util.ArrayList<Supplier<QuickhackItem>>();
      for (int t = kind.firstTier; t <= 5; t++) {
        var tier = CyberwareTier.of(t);
        family.add(ITEMS.register(kind.id + "_tier_" + t, () -> new QuickhackItem(tier, kind)));
      }
      result.put(kind, java.util.List.copyOf(family));
    }
    return java.util.Collections.unmodifiableMap(result);
  }

  public static QuickhackItem quickhack(QuickhackKind kind, int tier) {
    return QUICKHACKS.get(kind).get(tier - kind.firstTier).get();
  }

  public static final java.util.Map<MantisVariant, java.util.List<Supplier<MonowireItem>>>
      MONOWIRES = registerMonowires();

  private static java.util.Map<MantisVariant, java.util.List<Supplier<MonowireItem>>>
      registerMonowires() {
    var map =
        new java.util.EnumMap<MantisVariant, java.util.List<Supplier<MonowireItem>>>(
            MantisVariant.class);
    for (var v : MantisVariant.values()) {
      var list = new java.util.ArrayList<Supplier<MonowireItem>>();
      for (int t = 2; t <= 5; t++) {
        var tier = CyberwareTier.of(t);
        list.add(
            ITEMS.register(MonowireItem.family(v) + "_tier_" + t, () -> new MonowireItem(tier, v)));
      }
      map.put(v, java.util.List.copyOf(list));
    }
    return java.util.Collections.unmodifiableMap(map);
  }

  public static final java.util.Map<MantisVariant, java.util.List<Supplier<GorillaArmsItem>>>
      GORILLA_ARMS = registerGorillaArms();

  private static java.util.Map<MantisVariant, java.util.List<Supplier<GorillaArmsItem>>>
      registerGorillaArms() {
    var map =
        new java.util.EnumMap<MantisVariant, java.util.List<Supplier<GorillaArmsItem>>>(
            MantisVariant.class);
    for (var variant : MantisVariant.values()) {
      var list = new java.util.ArrayList<Supplier<GorillaArmsItem>>();
      for (int t = 2; t <= 5; t++) {
        var tier = CyberwareTier.of(t);
        list.add(
            ITEMS.register(
                GorillaArmsItem.family(variant) + "_tier_" + t,
                () -> new GorillaArmsItem(tier, variant)));
      }
      map.put(variant, java.util.List.copyOf(list));
    }
    return java.util.Collections.unmodifiableMap(map);
  }

  public static final java.util.List<Supplier<MantisBladesItem>> MANTIS_TIERS =
      java.util.stream.IntStream.rangeClosed(2, 5)
          .<Supplier<MantisBladesItem>>mapToObj(
              t ->
                  ITEMS.register(
                      "mantis_blades_tier_" + t, () -> new MantisBladesItem(CyberwareTier.of(t))))
          .toList();
  public static final java.util.Map<MantisVariant, java.util.List<Supplier<MantisBladesItem>>>
      MANTIS_VARIANTS = registerMantisVariants();

  private static java.util.Map<MantisVariant, java.util.List<Supplier<MantisBladesItem>>>
      registerMantisVariants() {
    var result =
        new java.util.EnumMap<MantisVariant, java.util.List<Supplier<MantisBladesItem>>>(
            MantisVariant.class);
    result.put(MantisVariant.PHYSICAL, MANTIS_TIERS);
    for (var variant : MantisVariant.values())
      if (variant != MantisVariant.PHYSICAL) {
        var entries = new java.util.ArrayList<Supplier<MantisBladesItem>>();
        for (int t = 2; t <= 5; t++) {
          var tier = CyberwareTier.of(t);
          entries.add(
              ITEMS.register(
                  variant.id + "_mantis_blades_tier_" + t,
                  () -> new MantisBladesItem(tier, variant)));
        }
        result.put(variant, java.util.List.copyOf(entries));
      }
    return java.util.Collections.unmodifiableMap(result);
  }

  public static MantisBladesItem mantis(MantisVariant variant, int tier) {
    return MANTIS_VARIANTS.get(variant).get(tier - 2).get();
  }

  // Compatibility alias: existing stacks are tier TWO immediately, never tier one.
  public static final Supplier<MantisBladesItem> LEGACY_MANTIS =
      ITEMS.register("mantis_claws_tier_1", () -> new MantisBladesItem(CyberwareTier.TWO));
  public static final java.util.Map<Augment, java.util.List<Supplier<AugmentItem>>> AUGMENTS =
      registerAugments();
  public static final Supplier<OpticsItem> OPTICS = OPTICS_TIERS.get(0);
  public static final Supplier<CyberdeckItem> CYBERDECK = CYBERDECK_TIERS.get(0);
  public static final Supplier<QuickhackItem> SHORT_CIRCUIT = SHORT_CIRCUIT_TIERS.get(0);
  public static final Supplier<MantisBladesItem> MANTIS = MANTIS_TIERS.get(0);
  public static final java.util.List<Supplier<dev.cybernetics2077.mob.DamagedCyberneticPart>>
      DAMAGED_PARTS =
          java.util.Arrays.stream(CyberwareTier.values())
              .<Supplier<dev.cybernetics2077.mob.DamagedCyberneticPart>>map(
                  t ->
                      ITEMS.register(
                          "damaged_cybernetic_part_tier_" + t.level,
                          () -> new dev.cybernetics2077.mob.DamagedCyberneticPart(t)))
              .toList();

  public static final java.util.List<Supplier<dev.cybernetics2077.mob.IconicRequisition>>
      ICONIC_REQUISITIONS =
          java.util.Arrays.stream(CyberwareTier.values())
              .<Supplier<dev.cybernetics2077.mob.IconicRequisition>>map(
                  t ->
                      ITEMS.register(
                          "iconic_requisition_tier_" + t.level,
                          () -> new dev.cybernetics2077.mob.IconicRequisition(t)))
              .toList();

  private static java.util.Map<Augment, java.util.List<Supplier<AugmentItem>>> registerAugments() {
    var result =
        new java.util.EnumMap<Augment, java.util.List<Supplier<AugmentItem>>>(Augment.class);
    for (var kind : Augment.values()) {
      var entries = new java.util.ArrayList<Supplier<AugmentItem>>();
      for (int t = kind.firstTier; t <= 5; t++) {
        var tier = CyberwareTier.of(t);
        entries.add(ITEMS.register(kind.id + "_tier_" + t, () -> new AugmentItem(kind, tier)));
      }
      result.put(kind, java.util.List.copyOf(entries));
    }
    return java.util.Collections.unmodifiableMap(result);
  }

  public static AugmentItem augment(Augment kind, int tier) {
    if (tier < kind.firstTier || tier > 5)
      throw new IllegalArgumentException("Unavailable implant tier");
    return AUGMENTS.get(kind).get(tier - kind.firstTier).get();
  }

  private static <T extends net.minecraft.world.item.Item> java.util.List<Supplier<T>> tiers(
      String originalId, String prefix, java.util.function.Function<CyberwareTier, T> factory) {
    var result = new java.util.ArrayList<Supplier<T>>();
    for (var tier : CyberwareTier.values())
      result.add(
          ITEMS.register(
              tier == CyberwareTier.ONE ? originalId : prefix + "_tier_" + tier.level,
              () -> factory.apply(tier)));
    return java.util.List.copyOf(result);
  }

  private static final DeferredRegister<MenuType<?>> MENUS =
      DeferredRegister.create(Registries.MENU, ID);
  private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
      DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
  public static final Supplier<MenuType<CyberwareMenu>> MENU =
      MENUS.register(
          "cyberware", () -> new MenuType<>(CyberwareMenu::new, FeatureFlags.DEFAULT_FLAGS));
  public static final Supplier<MenuType<CyberneticsBenchMenu>> BENCH_MENU =
      MENUS.register(
          "cybernetics_bench",
          () -> new MenuType<>(CyberneticsBenchMenu::new, FeatureFlags.DEFAULT_FLAGS));
  public static final Supplier<MenuType<CyberdeckMenu>> DECK_MENU =
      MENUS.register(
          "cyberdeck",
          () ->
              net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(
                  CyberdeckMenu::new));
  public static final Supplier<MenuType<CarryReserveMenu>> RESERVE_MENU =
      MENUS.register(
          "carry_reserve", () -> new MenuType<>(CarryReserveMenu::new, FeatureFlags.DEFAULT_FLAGS));
  public static final Supplier<AttachmentType<CarryReserve>> CARRY_RESERVE =
      ATTACHMENTS.register(
          "carry_reserve",
          () -> AttachmentType.serializable(CarryReserve::new).copyOnDeath().build());
  public static final Supplier<AttachmentType<CyberwareInventory>> CYBERWARE =
      ATTACHMENTS.register(
          "cyberware",
          () -> AttachmentType.serializable(CyberwareInventory::new).copyOnDeath().build());
  public static final Supplier<AttachmentType<dev.cybernetics2077.psychosis.CyberpsychosisState>>
      PSYCHOSIS =
          ATTACHMENTS.register(
              "cyberpsychosis",
              () ->
                  AttachmentType.serializable(
                          dev.cybernetics2077.psychosis.CyberpsychosisState::new)
                      .copyOnDeath()
                      .build());
  public static final Supplier<AttachmentType<AugmentState>> AUGMENT_STATE =
      ATTACHMENTS.register(
          "augment_state",
          () -> AttachmentType.serializable(AugmentState::new).copyOnDeath().build());
  private static final ModConfigSpec.Builder CONFIG = new ModConfigSpec.Builder();
  public static final ModConfigSpec.IntValue CAPACITY =
      CONFIG
          .comment("Base cyberware capacity; Street Cred adds 10 capacity per 10 levels.")
          .defineInRange("baseCapacity", 100, 1, 100000);
  public static final ModConfigSpec.IntValue PSYCHOSIS_STAGE_ONE_SECONDS =
      CONFIG
          .comment("Stage 1 base online seconds. Overload drains time at 1 + 5 * excess/capacity.")
          .defineInRange("cyberpsychosisStageOneSeconds", 1800, 1, 604800);
  public static final ModConfigSpec.IntValue PSYCHOSIS_STAGE_TWO_SECONDS =
      CONFIG
          .comment("Stage 2 base online seconds. Irreversible even if capacity later increases.")
          .defineInRange("cyberpsychosisStageTwoSeconds", 1200, 1, 604800);
  public static final ModConfigSpec.IntValue PSYCHOSIS_DOSE_SECONDS =
      CONFIG
          .comment("Actual online seconds added by one immunoblocker injection.")
          .defineInRange("immunoblockerDelaySeconds", 60, 1, 3600);
  public static final ModConfigSpec.IntValue PSYCHOSIS_MAX_DOSES =
      CONFIG
          .comment("Finite injection budget per stage; retained across death, logout and upgrades.")
          .defineInRange("immunoblockerDosesPerStage", 5, 1, 20);
  public static final ModConfigSpec.DoubleValue ENHANCED_SPAWN_CHANCE =
      CONFIG
          .comment(
              "Chance per eligible natural hostile spawn to receive cyberware. 0 disables new"
                  + " variants.")
          .defineInRange("enhancedMobSpawnChance", .02, 0, 1);
  public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>>
      TIME_BUBBLE_EXCLUDED_BLOCK_NAMESPACES =
          CONFIG
              .comment(
                  "Block namespaces whose machinery keeps normal simulation time inside a"
                      + " Sandevistan bubble. Add networked machines or physics mods here.")
              .defineListAllowEmpty(
                  "timeBubbleExcludedBlockNamespaces",
                  java.util.List.of(
                      "create",
                      "valkyrienskies",
                      "vs_clockwork",
                      "vs_eureka",
                      "mekanism",
                      "mekanismgenerators",
                      "extremereactors",
                      "compactextremereactor",
                      "zerocore",
                      "immersiveengineering",
                      "immersivevehicles",
                      "ad_astra",
                      "create_ad_astra_compat",
                      "botarium",
                      "refinedstorage",
                      "pipez",
                      "tconstruct",
                      "quarry",
                      "simplequarry",
                      "cyclic",
                      "botania",
                      "mcef",
                      "webdisplays"),
                  value -> value instanceof String name && name.matches("[a-z0-9_.-]+"));
  private static final ModConfigSpec SPEC = CONFIG.build();

  public Cybernetics2077(IEventBus bus, ModContainer container) {
    dev.cybernetics2077.city.CityContent.register(bus);
    dev.cybernetics2077.net.NetContent.register(bus);
    dev.cybernetics2077.forbidden.ForbiddenContent.register(bus);
    BLOCKS.register(bus);
    ITEMS.register(bus);
    ENTITIES.register(bus);
    bus.addListener(dev.cybernetics2077.combat.UltimateNetwork::register);
    MENUS.register(bus);
    ATTACHMENTS.register(bus);
    container.registerConfig(ModConfig.Type.SERVER, SPEC);
    bus.addListener(this::network);
    bus.addListener(ScannerNetwork::register);
    bus.addListener(CyberwareNetwork::register);
    CreativeContent.register(bus);
    dev.cybernetics2077.compat.TacZCompat.init();
  }

  private void network(RegisterPayloadHandlersEvent e) {
    e.registrar("2")
        .playToServer(
            OpenCyberware.TYPE,
            OpenCyberware.CODEC,
            (payload, context) ->
                context.enqueueWork(
                    () -> {
                      if (context.player() instanceof ServerPlayer p
                          && p.isAlive()
                          && (p.containerMenu == p.inventoryMenu
                              || p.containerMenu instanceof dev.cybernetics2077.deck.CyberdeckMenu
                                  && p.containerMenu.stillValid(p))
                          && p.containerMenu.getCarried().isEmpty())
                        p.openMenu(
                            new SimpleMenuProvider(
                                (id, inventory, owner) -> CyberwareMenu.server(id, inventory),
                                Component.translatable("cybernetics2077.screen.title")));
                    }));
  }

  public static ResourceLocation id(String path) {
    return ResourceLocation.fromNamespaceAndPath(ID, path);
  }
}
