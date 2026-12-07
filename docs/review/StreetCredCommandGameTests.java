package dev.cybernetics2077.review;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.cybernetics2077.city.*;
import dev.cybernetics2077.cyberware.CyberwareCapacity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("cybernetics2077")
@PrefixGameTestTemplate(false)
public final class StreetCredCommandGameTests {
  private static int execute(GameTestHelper h, CommandSourceStack source, String command)
      throws CommandSyntaxException {
    return h.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
  }

  private static void rejected(GameTestHelper h, CommandSourceStack source, String command) {
    boolean denied = false;
    try {
      execute(h, source, command);
    } catch (CommandSyntaxException expected) {
      denied = true;
    }
    h.assertTrue(denied, "Command unexpectedly allowed: " + command);
  }

  private static CommandSourceStack source(ServerPlayer p, int permission) {
    return p.createCommandSourceStack().withPermission(permission).withSuppressedOutput();
  }

  @GameTest(template = "empty", batch = "streetCredCommands", timeoutTicks = 80)
  public static void operatorEditsClampSafelyUpdateCapacityAndPersistWithoutChangingWallet(
      GameTestHelper h) throws CommandSyntaxException {
    var p = AugmentGameTests.player(h);
    var account = p.getData(CityContent.ACCOUNT);
    account.credit(1234);
    var original = account.serializeNBT(p.registryAccess());
    var admin = source(p, 2);
    int base = CyberwareCapacity.limit(p);
    h.assertTrue(
        execute(h, admin, "cybernetics streetcred set @s 30") == 1, "Set was not successful");
    h.assertTrue(
        execute(h, admin, "cybernetics streetcred get @s") == 30
            && CyberwareCapacity.limit(p) == base + 30,
        "Set/query/capacity did not use the real account");
    execute(h, admin, "cybernetics streetcred add @s 10");
    h.assertTrue(account.streetCred() == 40, "Positive gain not applied");
    execute(h, admin, "cybernetics streetcred add @s -10");
    h.assertTrue(account.streetCred() == 30, "Negative gain not applied");
    execute(h, admin, "cybernetics streetcred add @s 2147483647");
    h.assertTrue(account.streetCred() == 50, "Large gain overflowed or escaped cap");
    execute(h, admin, "cybernetics streetcred add @s -2147483648");
    h.assertTrue(account.streetCred() == 0, "Large reduction overflowed or escaped floor");
    execute(h, admin, "cybernetics streetcred set @s 50");
    var saved = account.serializeNBT(p.registryAccess());
    var restored = new StreetAccount();
    restored.deserializeNBT(p.registryAccess(), saved);
    h.assertTrue(
        restored.streetCred() == 50
            && restored.eddies() == 1234
            && saved.getCompound("delivery").equals(original.getCompound("delivery"))
            && saved.getCompound("bountyProgress").equals(original.getCompound("bountyProgress")),
        "Account edit was not durable or changed unrelated progress");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "streetCredCommands", timeoutTicks = 80)
  public static void ordinaryPlayersCanQuerySelfButCannotEditOrGainCurrency(GameTestHelper h)
      throws CommandSyntaxException {
    var p = AugmentGameTests.player(h);
    var account = p.getData(CityContent.ACCOUNT);
    account.reputation(23);
    var normal = source(p, 0);
    h.assertTrue(
        execute(h, normal, "cybernetics streetcred get") == 23
            && execute(h, normal, "cybernetics streetcred") == 23,
        "Personal query requires operator status");
    for (var command :
        new String[] {
          "cybernetics streetcred set @s 50",
          "cybernetics streetcred add @s 10",
          "cybernetics streetcred get @s",
          "cybernetics eddies add @s 100"
        }) rejected(h, normal, command);
    h.assertTrue(
        account.streetCred() == 23 && account.eddies() == 0,
        "Unauthorized edit changed an account");
    execute(h, source(p, 2), "cybernetics eddies add @s 100");
    h.assertTrue(account.eddies() == 100, "Existing operator eddies command regressed");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "streetCredCommands", timeoutTicks = 80)
  public static void invalidValuesAmbiguousTargetsAndConsoleSelfQueriesAreRejected(GameTestHelper h)
      throws CommandSyntaxException {
    var p = AugmentGameTests.player(h);
    var admin = source(p, 2);
    var account = p.getData(CityContent.ACCOUNT);
    account.reputation(17);
    for (var command :
        new String[] {
          "cybernetics streetcred set @s -1",
          "cybernetics streetcred set @s 51",
          "cybernetics streetcred set @s 1.5",
          "cybernetics streetcred set @a 20",
          "cybernetics streetcred add @s 2147483648",
          "cybernetics streetcred set @s 20 unexpected"
        }) rejected(h, admin, command);
    var console = h.getLevel().getServer().createCommandSourceStack().withSuppressedOutput();
    rejected(h, console, "cybernetics streetcred get");
    h.assertTrue(account.streetCred() == 17, "Malformed command partially edited an account");
    execute(h, admin, "cybernetics streetcred set @s 0");
    h.assertTrue(account.streetCred() == 0, "Explicit zero not accepted");
    h.succeed();
  }
}
