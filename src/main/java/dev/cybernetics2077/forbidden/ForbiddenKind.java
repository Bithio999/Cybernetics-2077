package dev.cybernetics2077.forbidden;

import dev.cybernetics2077.cyberware.*;

/** Ordinals are saved encounter/component identities. Append new designs. */
public enum ForbiddenKind {
  PALINODE(
      "temporal_echo_regulator",
      "PALINODE",
      CyberwareCategory.NERVOUS_SYSTEM,
      35,
      Augment.SYNAPTIC_ACCELERATOR,
      0xff72dce8,
      "Combat entry: 75% slow and 50% attack echoes for 6s. Afterwards: +25% damage taken for 6s."),
  MERCATOR(
      "distributed_pain_matrix",
      "MERCATOR",
      CyberwareCategory.INTEGUMENTARY_SYSTEM,
      40,
      Augment.PAIN_EDITOR,
      0xffedbf70,
      "20% damage reduction. Half the remainder is deferred over 5s. Debt reduces healing by 30%."),
  VORAX(
      "predatory_motor_lattice",
      "VORAX",
      CyberwareCategory.FACE,
      35,
      Augment.ORACLE,
      0xfff16b89,
      "Designate prey for 20s. Hits build up to +100% damage; other attackers deal +35% damage.");
  public final String id, ai, description;
  public final CyberwareCategory category;
  public final int capacity, color;
  public final Augment base;

  ForbiddenKind(
      String id,
      String ai,
      CyberwareCategory category,
      int capacity,
      Augment base,
      int color,
      String description) {
    this.id = id;
    this.ai = ai;
    this.category = category;
    this.capacity = capacity;
    this.base = base;
    this.color = color;
    this.description = description;
  }

  public String componentId() {
    return ai.toLowerCase(java.util.Locale.ROOT) + "_component";
  }

  public static ForbiddenKind byIndex(int i) {
    return values()[Math.clamp(i, 0, values().length - 1)];
  }
}
