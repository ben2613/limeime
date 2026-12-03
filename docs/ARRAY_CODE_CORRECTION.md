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

## Tunables (Settings → 關聯字與學習, only when the toggle is on)

| Preference key | Default | Meaning |
|----------------|---------|---------|
| `array_code_correction_vertical_band` | 0.28 | Top/bottom fraction of key height for in-key Y bias |
| `array_code_correction_vertical_factor` | 1.4 | Multiplier for same-column up/down neighbor |
| `array_code_correction_both_legal_margin` | 2.25 | Min score gap to flip when both prefixes legal |
| `array_code_correction_rescue_margin` | 0.85 | Min score gap when only alt prefix is legal |

Gaussian σ stays layout-derived (`key width/2`, `key height/2`); not exposed in settings.

## Trie

Built from distinct `code` values in the active `array` SQLite table; invalidated on table clear / LimeDB cache reset.