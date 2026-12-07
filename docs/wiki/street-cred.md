# Eddies and Street Cred

[Wiki home](index.md) · [Cyberware](cyberware.md) · [Quickhacks](quickhacks.md) · [Village services](ripperdocs.md)

## Capacity

Every **10 Street Cred adds 10 cyberware capacity**. With the default base of 100, the limits are **100 / 110 / 120 / 130 / 140 / 150** at Street Cred **0 / 10 / 20 / 30 / 40 / 50**. A custom server base receives the same bonuses.

## Eddies

Eddies (**€$**) pay for cyberware and chips. Your wallet is saved and retained on death.

- Use a **Eurodollar Credit Chip** to deposit **100 eddies**.
- Find chips in clinic and Afterlife supply barrels.
- Complete **[First Impressions](contracts.md#first-impressions)** for **€$1,000**.
- Hunt [bounty targets](contracts.md#bounties) for **€$1,800–24,000 base payment**, plus optional and loyalty bonuses.

Supply barrels generate loot once; they do not refill daily. [Purchase prices](ripperdocs.md#prices).

## Street Cred

Street Cred determines which tiers enter [daily ripperdoc stock](ripperdocs.md#daily-stock). It starts at 0, is saved through death/logout, and has a maximum of **50**.

| Tier | Required Street Cred |
| --- | ---: |
| 1 | 0 |
| 2 | 10 |
| 3 | 20 |
| 4 | 30 |
| 5 | 40 |

[David’s Sandevistan](davids-sandevistan.md) has its own **Street Cred 50** purchase requirement.

Higher reputation increases the frequency of higher-tier offers. Tier 1 Kiroshi Optics remain guaranteed from Street Cred **0 through 10**.

The introductory delivery awards **5 Street Cred once**. Bounties award **2–7 base Street Cred**, plus one for meeting the fixer’s specialty. Higher Street Cred unlocks higher-tier bounty targets. Street Cred gates purchases, not installation of equipment you already own.

[Contracts](contracts.md) · [Ripperdocs](ripperdocs.md)

## Commands

`/cybernetics streetcred get` shows your own Street Cred without cheats.

Operators (permission level 2) can use:

```mcfunction
/cybernetics streetcred get @s
/cybernetics streetcred set @s 50
/cybernetics streetcred add @s 10
/cybernetics streetcred add @s -10
```

Replace `@s` with an online player's name to target them; the server console must specify a player. `set` accepts **0–50**. `add` accepts positive or negative amounts and caps the result at **0–50**. Changes are saved normally and update capacity and shop eligibility.
