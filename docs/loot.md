# Block loot

Block drops are defined with a `loot` field on the block definition. Additions
generates a vanilla block loot table at
`data/additions/loot_table/blocks/<identifier>.json`.

If `loot` is omitted, the block drops itself when broken (and survives
explosions).

## Forms

| Form | Example | Meaning |
|---|---|---|
| string `"self"` | `"loot": "self"` | Drop the block's own item. |
| string `"none"` | `"loot": "none"` | Drop nothing. |
| item id string | `"loot": "minecraft:diamond"` | Drop that item once. |
| entry list | `"loot": [ ... ]` | Multiple independent drops. |

## Entry list properties

Each list entry may be `"self"`, an item identifier string, or an object:

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `item` / `id` | string | yes (for objects) | — | Item to drop, or `"self"` for the block item. |
| `count` | number / object | no | `1` | Fixed count, or `{ "min": N, "max": M }`. |
| `chance` | number | no | `1.0` | Drop probability; must be > 0 and ≤ 1. |

### `count` range object

| Property | Type | Required | Description |
|---|---|---:|---|
| `min` | number | yes | Minimum count (inclusive). |
| `max` | number | yes | Maximum count (inclusive). |

```json
{
  "loot": [
    {
      "item": "minecraft:diamond",
      "count": { "min": 1, "max": 3 },
      "chance": 0.25
    },
    {
      "item": "minecraft:coal",
      "count": 4
    }
  ]
}
```

Every generated pool includes `minecraft:survives_explosion`. Each entry becomes
its own loot pool so chance and counts stay independent.
