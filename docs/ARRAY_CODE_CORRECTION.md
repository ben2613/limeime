# Array soft-keyboard code correction

Experimental feature (`array_code_correction`, **off by default**).

## What it does

On soft **array / arraynum** layout with real touch coordinates, each root tap may replace the key code appended to composing when spatial scoring plus an **array** table prefix trie favors a neighbor root.

Unlike fuzzy candidate mixing, this **rewrites the composing code** before `getMappingByCode`.

## When it runs

- Array IME active, not English mode, soft keyboard layout id contains `array`.
- Preference enabled.
- Touch `(x, y) ≠ (0, 0)`; not a physical-keyboard event.

## When it abstains

- Feature off, or array10 / physical / English / non-array layout.
- Both primary and best alt prefixes are trie-legal but the score margin is below `BOTH_LEGAL_FLIP_MARGIN` (conservative).
- Primary prefix is trie-legal and the alt is not (keeps primary).
- Neither prefix is continuable in the trie.

## Trie

Built from distinct `code` values in the active `array` SQLite table; invalidated on table clear / LimeDB cache reset.