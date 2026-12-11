# The Net and the Blackwall

[Netrunning Chair](netrunning-chair.md) · [Rogue AI encounters](rogue-ai-encounters.md) · [Forbidden Cyberware](forbidden-cyberware.md)

Connect through a **Netrunning Chair**. Its built-in interface works with any build: no optics, cyberdeck or operating system is required.

## Your physical body

Your body remains at the chair and can be attacked. A hit disconnects you, restores your equipment and applies the damage to your real defenses.

The avatar enters with **no physical items and no functioning cyberware**. Your inventory, armor, offhand, effects, attributes, health, food and experience are secured until you return. Items received while linked wait for your return too. An interrupted link recovers on your next login.

## Cross the Blackwall

1. Connect at the chair and use the ingress terminal in front of the wall.
2. With **Street Cred 50**, start the **6-second authentication**. There are no relay or cyberdeck requirements.
3. During the following **30 seconds**, face the middle of the wall and press **Use**.
4. Your avatar holds a hand against the membrane. During a **4-second transition**, interference and a sound cue accompany one teleport; you arrive facing the wall with your hand still touching it.

![The Blackwall under pressure](../images/net-0.38.0/blackwall-frontal.png)

![Scanning a process](../images/net-0.37.0/net-scanner-inspect.png)

## Beyond the wall

Each connection reaches a private encounter with **PALINODE, MERCATOR or VORAX**. Uncharted Signal favors personalities you have not discovered; discovered signals can be selected at the chair.

The chair supplies **scanning and a virtual cyberdeck**. Hold **V** to scan a process, scroll to a quickhack and left-click to upload. This interface is separate from your physical implants.

| Quickhack | RAM | Upload | Effect |
| --- | --- | --- | --- |
| Inspect | 0 | 0.3 s | Read a process's verified data |
| Link / Sever | 1 | 0.4 s; VORAX 1.6 s | Connect memories/contracts or release a seal |
| Anchor | 2 | 0.6 s | Archive source: 44 s; ledger: 40 s; VORAX patrol: 8 s. Recharge: 12 s |
| Phase Shift (VORAX) | 2 | 0.6 s | Teleport to a cyan phase node within 28 blocks. Recharge: 5 s |

The deck holds **8 RAM**, regenerates **2 RAM per second**, and queues up to **three uploads**. Aim within **28 blocks**. Pending uploads appear above their process; leaving range interrupts the upload and refunds its RAM. The scanner separates AI transmissions from verified process records. Inspect does not automatically trust a broker's spoken claims.

The normal HUD shows integrity and a **three-segment boss bar** at the top centre. It starts full and drains one segment per restored memory, verified transfer or released seal. VORAX still requires cache extraction after its bar empties. Detailed records, trace, RAM and tools appear while you hold the scanner.

Your avatar has **100 integrity**. Mistakes, surveillance strikes and falling cost integrity. At zero integrity, you disconnect with 10 seconds of Weakness and Slowness; your saved physical health and inventory return. Encounters have a **8-minute encounter limit**.

Complete the encounter to secure its component, then return through the exit or uplink. The component appears in your physical inventory after returning. [Encounter guide](rogue-ai-encounters.md).

Use **K** to open the uplink, including with TaCZ installed. Disconnect is always available. You cannot mine, build or use physical weapons in the Net.

[Watch the native wall motion](../media/blackwall-motion-0.38.0.mp4).

[Watch the touch-and-transfer crossing](../media/net-crossing-0.39.0.mp4).

Secured components arrive after disconnecting. If your inventory is full, they stay saved and are delivered automatically when space opens. Collect held recovery items before reconnecting.
