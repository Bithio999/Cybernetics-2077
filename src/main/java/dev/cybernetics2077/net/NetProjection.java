package dev.cybernetics2077.net;

import dev.cybernetics2077.forbidden.*;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * Durable player-owned escrow. Restoration replaces the avatar inventory; it never merges a copy.
 */
public final class NetProjection {
  public static void checkpoint(ServerPlayer p) {
    if (!p.isFakePlayer())
      ((dev.cybernetics2077.mixin.PlayerSaveAccess) p.server.getPlayerList()).cybernetics$save(p);
  }

  public static void detach(ServerPlayer p) {
    p.closeContainer();
    p.stopUsingItem();
    var session = p.getData(NetContent.SESSION.get()).data;
    var t = new CompoundTag();
    t.put("inventory", p.getInventory().save(new ListTag()));
    t.putInt("selected", p.getInventory().selected);
    t.putFloat("health", p.getHealth());
    t.putFloat("maxHealth", p.getMaxHealth());
    t.putFloat("absorption", p.getAbsorptionAmount());
    t.putInt("air", p.getAirSupply());
    t.putInt("fire", p.getRemainingFireTicks());
    t.putInt("frozen", p.getTicksFrozen());
    t.putBoolean("gravity", p.isNoGravity());
    t.putInt("gameMode", p.gameMode.getGameModeForPlayer().getId());
    p.getAbilities().addSaveData(t);
    p.getFoodData().addAdditionalSaveData(t);
    t.putInt("xpLevel", p.experienceLevel);
    t.putInt("xpTotal", p.totalExperience);
    t.putFloat("xpProgress", p.experienceProgress);
    var effects = new ListTag();
    for (var effect : p.getActiveEffects()) effects.add(effect.save());
    t.put("effects", effects);
    var attributes = new ListTag();
    for (var h : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
      var a = p.getAttribute(h);
      if (a == null) continue;
      var saved = a.save();
      var transientMods = new ListTag();
      var permanent = new HashSet<ResourceLocation>();
      for (var raw : saved.getList("modifiers", Tag.TAG_COMPOUND)) {
        var m = AttributeModifier.load((CompoundTag) raw);
        if (m != null) permanent.add(m.id());
      }
      for (var mod : a.getModifiers())
        if (!permanent.contains(mod.id())) transientMods.add(mod.save());
      saved.put("transient", transientMods);
      attributes.add(saved);
    }
    t.put("attributes", attributes);
    session.put("physical", t);
    session.putInt("projectionVersion", 1);
    p.getInventory().clearContent();
    p.inventoryMenu.setCarried(ItemStack.EMPTY);
    p.getInventory().selected = 0;
    p.removeAllEffects();
    p.setAbsorptionAmount(0);
    p.clearFire();
    p.setTicksFrozen(0);
    p.setAirSupply(300);
    p.setNoGravity(false);
    for (var h : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
      var a = p.getAttribute(h);
      if (a == null) continue;
      a.removeModifiers();
      var defaults = DefaultAttributes.getSupplier(net.minecraft.world.entity.EntityType.PLAYER);
      if (defaults.hasAttribute(h)) a.setBaseValue(defaults.getBaseValue(h));
    }
    p.setGameMode(GameType.ADVENTURE);
    p.getAbilities().flying = false;
    p.getAbilities().mayfly = false;
    p.onUpdateAbilities();
    p.setHealth(p.getMaxHealth());
    p.getFoodData().setFoodLevel(20);
    p.getFoodData().setSaturation(5);
    p.experienceLevel = 0;
    p.experienceProgress = 0;
    p.totalExperience = 0;
    checkpoint(p);
  }

  public static void sanitize(ServerPlayer p) {
    var s = p.getData(NetContent.SESSION.get()).data;
    var extra = s.getList("receivedItems", Tag.TAG_COMPOUND);
    for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
      var stack = p.getInventory().getItem(i);
      if (!stack.isEmpty()) {
        extra.add(stack.save(p.registryAccess()));
        p.getInventory().setItem(i, ItemStack.EMPTY);
      }
    }
    var carried = p.containerMenu.getCarried();
    if (!carried.isEmpty()) {
      extra.add(carried.save(p.registryAccess()));
      p.containerMenu.setCarried(ItemStack.EMPTY);
    }
    if (!extra.isEmpty()) s.put("receivedItems", extra);
    p.getFoodData().setFoodLevel(20);
    p.setAirSupply(300);
    p.clearFire();
    p.fallDistance = 0;
  }

  public static void restore(ServerPlayer p) {
    var s = p.getData(NetContent.SESSION.get()).data;
    if (s.contains("physical", Tag.TAG_COMPOUND)) {
      sanitize(p);
      var t = s.getCompound("physical");
      p.getInventory().clearContent();
      p.getInventory().load(t.getList("inventory", Tag.TAG_COMPOUND));
      p.getInventory().selected = Math.clamp(t.getInt("selected"), 0, 8);
      p.removeAllEffects();
      for (var raw : t.getList("effects", Tag.TAG_COMPOUND)) {
        var effect = MobEffectInstance.load((CompoundTag) raw);
        if (effect != null) p.addEffect(effect);
      }
      for (var raw : t.getList("attributes", Tag.TAG_COMPOUND)) {
        var a = (CompoundTag) raw;
        var id = ResourceLocation.tryParse(a.getString("id"));
        if (id == null) continue;
        var h = BuiltInRegistries.ATTRIBUTE.getHolder(id);
        if (h.isEmpty()) continue;
        var instance = p.getAttribute(h.get());
        if (instance == null) continue;
        instance.removeModifiers();
        instance.load(a);
        for (var mod : a.getList("transient", Tag.TAG_COMPOUND)) {
          var m = AttributeModifier.load((CompoundTag) mod);
          if (m != null) instance.addOrUpdateTransientModifier(m);
        }
      }
      p.setGameMode(GameType.byId(t.getInt("gameMode")));
      p.getAbilities().loadSaveData(t);
      p.onUpdateAbilities();
      p.setNoGravity(t.getBoolean("gravity"));
      p.setHealth(Math.clamp(t.getFloat("health"), 1, p.getMaxHealth()));
      p.setAbsorptionAmount(t.getFloat("absorption"));
      p.setAirSupply(t.getInt("air"));
      p.setRemainingFireTicks(t.getInt("fire"));
      p.setTicksFrozen(t.getInt("frozen"));
      p.getFoodData().readAdditionalSaveData(t);
      p.experienceLevel = t.getInt("xpLevel");
      p.totalExperience = t.getInt("xpTotal");
      p.experienceProgress = t.getFloat("xpProgress");
      s.remove("physical");
    }
    deliverPending(p);
    p.getInventory().setChanged();
    p.inventoryMenu.broadcastChanges();
  }

  public static boolean hasPending(ServerPlayer p) {
    var s = p.getData(NetContent.SESSION.get()).data;
    return s.getInt("pendingComponents") != 0
        || !s.getList("receivedItems", Tag.TAG_COMPOUND).isEmpty();
  }

  /**
   * Only retire an entitlement after a real insertion. Inventory.add deletes overflow in Creative.
   */
  public static boolean deliverPending(ServerPlayer p) {
    var s = p.getData(NetContent.SESSION.get()).data;
    if (NetRuntime.active(p) || NetRuntime.inNet(p) || !p.isAlive() || s.contains("physical"))
      return false;
    var inventory = new net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper(p.getInventory());
    boolean changed = false;
    int pending = s.getInt("pendingComponents");
    for (var k : ForbiddenKind.values()) {
      int bit = 1 << k.ordinal();
      if ((pending & bit) == 0) continue;
      var stack = new ItemStack(ForbiddenContent.COMPONENTS.get(k).get());
      var left =
          net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(inventory, stack, false);
      if (left.isEmpty()) {
        pending &= ~bit;
        changed = true;
        p.displayClientMessage(
            net.minecraft.network.chat.Component.literal(
                "ARCHITECTURE RECEIVED // " + k.ai + " Component"),
            false);
      }
    }
    s.putInt("pendingComponents", pending);
    var waiting = new ListTag();
    for (var raw : s.getList("receivedItems", Tag.TAG_COMPOUND)) {
      var parsed = ItemStack.parse(p.registryAccess(), (CompoundTag) raw);
      if (parsed.isEmpty()) {
        waiting.add(raw.copy());
        continue;
      }
      var stack = parsed.get();
      int before = stack.getCount();
      var left =
          net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(inventory, stack, false);
      if (left.getCount() < before) changed = true;
      if (!left.isEmpty()) waiting.add(left.save(p.registryAccess()));
    }
    if (waiting.isEmpty()) s.remove("receivedItems");
    else s.put("receivedItems", waiting);
    if (changed) {
      p.getInventory().setChanged();
      p.inventoryMenu.broadcastChanges();
    }
    return changed;
  }

  private NetProjection() {}
}
