# Street Cred commands — NeoForge 0.35.1

Adds `/cybernetics streetcred get`, `set <player> <amount>` and `add <player> <amount>`. The bare `streetcred` node also queries the caller. Personal queries are public; targeted queries and edits require permission level 2. The existing eddies branch retains its operator requirement after moving that requirement from the shared root.

Set accepts 0–50; signed additions use a widened intermediate and clamp the result to 0–50. The explicit account setter preserves the wallet and contract ledger. Existing account serialization and copy-on-death behavior remain intact. The active menu broadcasts changes so its capacity and service data refresh; shop eligibility and bounty availability use the same account as earned reputation.

Three actual server-command-dispatcher tests exercise allowed and denied branches, the existing eddies permission boundary, maximum/minimum integer additions, malformed and out-of-range inputs, ambiguous selectors, console self-query errors, capacity, serialization and unchanged unrelated progress. [Validation results](../review/results/street-cred-0.35.1.json).

[Player syntax](../wiki/street-cred.md#commands). Forge 1.20.1 remains at 0.20.0.
