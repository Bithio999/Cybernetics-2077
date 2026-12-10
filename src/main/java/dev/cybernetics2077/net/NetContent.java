package dev.cybernetics2077.net;

import com.mojang.serialization.MapCodec;
import dev.cybernetics2077.Cybernetics2077;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.*;

public final class NetContent {
  public static final ResourceKey<Level> NET =
      ResourceKey.create(Registries.DIMENSION, Cybernetics2077.id("net"));
  private static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS =
      DeferredRegister.create(Registries.SOUND_EVENT, Cybernetics2077.ID);
  public static final Supplier<net.minecraft.sounds.SoundEvent> HUM =
      SOUNDS.register(
          "blackwall_ambience",
          () ->
              net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
                  Cybernetics2077.id("blackwall_ambience")));
  public static final Supplier<net.minecraft.sounds.SoundEvent> BREACH =
      SOUNDS.register(
          "blackwall_breach",
          () ->
              net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
                  Cybernetics2077.id("blackwall_breach")));
  private static final DeferredRegister<Block> BLOCKS =
      DeferredRegister.create(Registries.BLOCK, Cybernetics2077.ID);
  private static final DeferredRegister<Item> ITEMS =
      DeferredRegister.create(Registries.ITEM, Cybernetics2077.ID);
  private static final DeferredRegister<EntityType<?>> ENTITIES =
      DeferredRegister.create(Registries.ENTITY_TYPE, Cybernetics2077.ID);
  private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
      DeferredRegister.create(Registries.CHUNK_GENERATOR, Cybernetics2077.ID);
  private static final DeferredRegister<AttachmentType<?>> DATA =
      DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Cybernetics2077.ID);
  public static final Supplier<AttachmentType<NetSession>> SESSION =
      DATA.register(
          "net_session", () -> AttachmentType.serializable(NetSession::new).copyOnDeath().build());
  public static final Supplier<Block> TERMINAL =
      BLOCKS.register(
          "neural_access_terminal",
          () ->
              new NetNodeBlock(
                  BlockBehaviour.Properties.of()
                      .strength(4)
                      .noOcclusion()
                      .sound(SoundType.METAL)
                      .lightLevel(s -> 9),
                  "terminal"));
  public static final Supplier<Block> RELAY =
      BLOCKS.register(
          "net_relay",
          () ->
              new NetNodeBlock(
                  BlockBehaviour.Properties.of()
                      .strength(-1, 3600000)
                      .noLootTable()
                      .noOcclusion()
                      .lightLevel(s -> 12),
                  "relay"));
  public static final Supplier<Block> CORE =
      BLOCKS.register(
          "archive_core",
          () ->
              new NetNodeBlock(
                  BlockBehaviour.Properties.of()
                      .strength(-1, 3600000)
                      .noLootTable()
                      .noOcclusion()
                      .lightLevel(s -> 12),
                  "core"));
  public static final Supplier<Block> CHAIR =
      BLOCKS.register(
          "netrunning_chair",
          () ->
              new NetrunningChair(
                  BlockBehaviour.Properties.of()
                      .strength(4)
                      .noOcclusion()
                      .sound(SoundType.METAL)
                      .lightLevel(s -> 3)));
  public static final Supplier<Item> CHAIR_ITEM =
      ITEMS.register("netrunning_chair", () -> new BlockItem(CHAIR.get(), new Item.Properties()));
  public static final Supplier<Item> TERMINAL_ITEM =
      ITEMS.register(
          "neural_access_terminal", () -> new BlockItem(TERMINAL.get(), new Item.Properties()));
  public static final Supplier<Item> AI_FRAGMENT =
      ITEMS.register("rogue_ai_fragment", () -> new PalinodeCipher());
  public static final Supplier<EntityType<NetBody>> BODY =
      ENTITIES.register(
          "neural_body",
          () ->
              EntityType.Builder.of(NetBody::new, MobCategory.MISC)
                  .sized(.6f, 1.3f)
                  .clientTrackingRange(8)
                  .build("cybernetics2077:neural_body"));
  public static final Supplier<EntityType<RogueAI>> ROGUE =
      ENTITIES.register(
          "palinode",
          () ->
              EntityType.Builder.of(RogueAI::new, MobCategory.MONSTER)
                  .sized(1.8f, 2.8f)
                  .clientTrackingRange(12)
                  .updateInterval(2)
                  .fireImmune()
                  .build("cybernetics2077:palinode"));

  public static void register(IEventBus bus) {
    SOUNDS.register(bus);
    BLOCKS.register(bus);
    ITEMS.register(bus);
    ENTITIES.register(bus);
    GENERATORS.register("net", () -> NetChunkGenerator.CODEC);
    GENERATORS.register(bus);
    DATA.register(bus);
    bus.addListener(NetNetwork::register);
    bus.addListener(
        (net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> {
          e.put(BODY.get(), NetBody.attributes().build());
          e.put(ROGUE.get(), RogueAI.attributes().build());
        });
  }

  private NetContent() {}
}
