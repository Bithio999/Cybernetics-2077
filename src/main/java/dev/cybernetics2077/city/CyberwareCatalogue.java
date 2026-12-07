package dev.cybernetics2077.city;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.QuickhackItem;
import java.util.*;
import net.minecraft.world.item.Item;

/** One canonical, server-priced catalogue shared by both clinic sizes. */
public final class CyberwareCatalogue {
  public record Offer(Item item, int tier, int price, CyberwareCategory category) {
    public boolean iconic() {
      return item instanceof CyberwareItem implant && implant.iconic();
    }

    public Item prerequisite() {
      return item instanceof AugmentItem a && a.augment() == Augment.DAVIDS_SANDEVISTAN
          ? Cybernetics2077.augment(Augment.MILITECH_APOGEE, 5)
          : null;
    }

    public int requiredStreetCred() {
      if (item instanceof QuickhackItem q && q.kind().ultimate()) return tier == 4 ? 40 : 50;
      return item instanceof AugmentItem a && a.augment() == Augment.DAVIDS_SANDEVISTAN
          ? 50
          : (tier - 1) * 10;
    }
  }

  private static List<Offer> offers;

  public static List<Offer> offers() {
    if (offers == null) {
      var list = new ArrayList<Offer>();
      for (var family :
          List.of(
              Cybernetics2077.OPTICS_TIERS,
              Cybernetics2077.CYBERDECK_TIERS,
              Cybernetics2077.MANTIS_TIERS,
              Cybernetics2077.SHORT_CIRCUIT_TIERS)) for (var entry : family) add(list, entry.get());
      for (var kind : Augment.values())
        if (kind.ordinal() <= Augment.FORTIFIED_ANKLES.ordinal())
          for (var entry : Cybernetics2077.AUGMENTS.get(kind)) add(list, entry.get());
      for (var entry : Cybernetics2077.RAVEN_TIERS) add(list, entry.get());
      for (var kind : dev.cybernetics2077.deck.QuickhackKind.values())
        if (kind != dev.cybernetics2077.deck.QuickhackKind.SHORT_CIRCUIT
            && kind.ordinal() <= dev.cybernetics2077.deck.QuickhackKind.SYNAPSE_BURNOUT.ordinal())
          for (var entry : Cybernetics2077.QUICKHACKS.get(kind)) add(list, entry.get());
      // Append new families: saved daily stock IDs keep referring to the same original offers.
      for (var kind : Augment.values())
        if (kind.ordinal() > Augment.FORTIFIED_ANKLES.ordinal()
            && kind != Augment.MILITECH_APOGEE
            && kind != Augment.DAVIDS_SANDEVISTAN
            && !ExpansionImplants.added(kind))
          for (var entry : Cybernetics2077.AUGMENTS.get(kind)) add(list, entry.get());
      for (var variant : MantisVariant.values())
        if (variant != MantisVariant.PHYSICAL)
          for (var entry : Cybernetics2077.MANTIS_VARIANTS.get(variant)) add(list, entry.get());
      // Iconics append after every existing offer, including elemental arm variants.
      for (var kind : Augment.values())
        if (kind == Augment.MILITECH_APOGEE || kind == Augment.DAVIDS_SANDEVISTAN)
          for (var entry : Cybernetics2077.AUGMENTS.get(kind)) add(list, entry.get());
      for (var kind : Augment.values())
        if (ExpansionImplants.added(kind))
          for (var entry : Cybernetics2077.AUGMENTS.get(kind)) add(list, entry.get());
      for (var family : Cybernetics2077.EXTRA_DECKS.values())
        for (var entry : family) add(list, entry.get());
      for (var kind : dev.cybernetics2077.deck.QuickhackKind.values())
        if (!kind.ultimate()
            && kind.ordinal() > dev.cybernetics2077.deck.QuickhackKind.SYNAPSE_BURNOUT.ordinal())
          for (var entry : Cybernetics2077.QUICKHACKS.get(kind)) add(list, entry.get());
      for (var family : Cybernetics2077.MONOWIRES.values())
        for (var entry : family) add(list, entry.get());
      for (var family : Cybernetics2077.GORILLA_ARMS.values())
        for (var entry : family) add(list, entry.get());
      for (var kind : dev.cybernetics2077.deck.QuickhackKind.values())
        if (kind.ultimate())
          for (var entry : Cybernetics2077.QUICKHACKS.get(kind)) add(list, entry.get());
      offers = List.copyOf(list);
    }
    return offers;
  }

  private static void add(List<Offer> list, Item item) {
    if (item instanceof AugmentItem a && a.augment().creativeOnly()) return;
    int t = item instanceof CyberwareItem i ? i.tier().level : ((QuickhackItem) item).tier().level;
    int base =
        item instanceof CyberwareItem i && i.iconic()
            ? 3000
            : item instanceof QuickhackItem q
                ? (q.kind().ultimate() ? 1500 : 300)
                : item instanceof MantisBladesItem
                        || item instanceof MonowireItem
                        || item instanceof GorillaArmsItem
                    ? 1600
                    : 1000;
    list.add(
        new Offer(
            item,
            t,
            item instanceof AugmentItem a && a.augment() == Augment.DAVIDS_SANDEVISTAN
                ? 150000
                : base * t * t,
            item instanceof CyberwareItem i ? i.category() : null));
  }

  private CyberwareCatalogue() {}
}
