package dev.cybernetics2077.deck;

/** Named programs, with Cyberpunk starting tiers and Minecraft-scaled effects. */
public enum QuickhackKind {
  SHORT_CIRCUIT("short_circuit", 1, "COMBAT", "Electrical"),
  OVERHEAT("overheat", 1, "COMBAT", "Thermal"),
  CONTAGION("contagion", 2, "COMBAT", "Chemical"),
  REBOOT_OPTICS("reboot_optics", 1, "CONTROL", "None"),
  CRIPPLE_MOVEMENT("cripple_movement", 2, "CONTROL", "None"),
  SYNAPSE_BURNOUT("synapse_burnout", 3, "COMBAT", "Physical"),
  WEAPON_GLITCH("weapon_glitch", 2, "CONTROL", "None"),
  CYBERWARE_MALFUNCTION("cyberware_malfunction", 2, "CONTROL", "Electrical"),
  SUICIDE("suicide", 4, "ULTIMATE", "Physical"),
  SYSTEM_COLLAPSE("system_collapse", 4, "ULTIMATE", "None"),
  CYBERPSYCHOSIS("cyberpsychosis", 4, "ULTIMATE", "None"),
  DETONATE_GRENADE("detonate_grenade", 4, "ULTIMATE", "Explosive");
  public final String id, category, damageType;
  public final int firstTier;

  QuickhackKind(String id, int firstTier, String category, String damageType) {
    this.id = id;
    this.firstTier = firstTier;
    this.category = category;
    this.damageType = damageType;
  }

  public boolean ultimate() {
    return category.equals("ULTIMATE");
  }

  public boolean control() {
    return category.equals("CONTROL");
  }

  public int cost(int tier) {
    return switch (this) {
      case SHORT_CIRCUIT -> tier + 1;
      case OVERHEAT, CONTAGION -> tier + 2;
      case REBOOT_OPTICS -> (tier + 3) / 2;
      case CRIPPLE_MOVEMENT, WEAPON_GLITCH -> tier;
      case CYBERWARE_MALFUNCTION -> tier + 1;
      case SYNAPSE_BURNOUT -> tier + 3;
      case SUICIDE -> tier == 4 ? 14 : 16;
      case SYSTEM_COLLAPSE -> tier == 4 ? 12 : 14;
      case CYBERPSYCHOSIS -> tier == 4 ? 12 : 14;
      case DETONATE_GRENADE -> tier == 4 ? 10 : 8;
    };
  }

  public float damage(int tier) {
    return switch (this) {
      case SHORT_CIRCUIT ->
          switch (tier) {
            case 1 -> 8;
            case 2 -> 11;
            case 3 -> 14;
            case 4 -> 18;
            default -> 22;
          };
      case OVERHEAT -> 8 + 4 * tier;
      case CONTAGION -> 6 * tier;
      case SYNAPSE_BURNOUT -> 6 + 6 * tier;
      case SUICIDE -> tier == 4 ? 56 : 80;
      case CYBERWARE_MALFUNCTION -> tier >= 3 ? 2 * tier : 0;
      default -> 0;
    };
  }

  public int duration(int tier) {
    return switch (this) {
      case OVERHEAT -> 80;
      case CONTAGION -> 160;
      case REBOOT_OPTICS -> 60 + 20 * tier;
      case CRIPPLE_MOVEMENT, WEAPON_GLITCH -> 40 + 20 * tier;
      case CYBERWARE_MALFUNCTION -> 60 + 20 * tier;
      case SYSTEM_COLLAPSE -> tier == 4 ? 400 : 600;
      case CYBERPSYCHOSIS -> tier == 4 ? 360 : 480;
      case SUICIDE -> 20;
      default -> 0;
    };
  }

  public int cooldownTicks() {
    return switch (this) {
      case SUICIDE -> 1200;
      case SYSTEM_COLLAPSE -> 1200;
      case CYBERPSYCHOSIS -> 900;
      case DETONATE_GRENADE -> 600;
      default -> 0;
    };
  }

  public String icon() {
    return this == SHORT_CIRCUIT ? "short_circuit_tier_1" : id;
  }
}
