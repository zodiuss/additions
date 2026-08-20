# Recipes

Place crafting recipes in `recipes/<identifier>.json`.

```json
{
  "palette": {
    "s": "minecraft:stick",
    "d": "minecraft:diamond"
  },
  "recipe": [
    "", "d", "",
    "", "d", "",
    "", "s", ""
  ],
  "result": "minecraft:diamond_sword",
  "category": "equipment"
}
```

## Properties

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `palette` | object | yes | — | Maps single-character keys to item identifiers. Must not be empty. |
| `recipe` | string[9] | yes | — | Exactly 9 strings for a 3×3 grid, left-to-right and top-to-bottom. Use `""` for empty slots and palette keys for ingredients. |
| `result` | string / object | yes | — | Output item; see below. |
| `category` | string | no | `misc` | Recipe book category: `building`, `equipment`, `redstone`, or `misc`. |

### `palette` entries

| Key | Value | Description |
|---|---|---|
| single non-space character | item id string | Ingredient for that symbol in the grid. |

### `result` forms

| Form | Properties | Description |
|---|---|---|
| string | — | Item id; count 1. |
| object | `id` or `item` (required), `count` (optional, default `1`) | Explicit item and stack count. |

Empty border rows and columns are trimmed automatically, so the diamond-sword
example becomes a 1×3 recipe.

Unqualified identifiers such as `stick` are treated as `minecraft:stick`.
Additions items must use the `additions:` namespace, for example
`additions:galaxy_block`.

Recipes are converted into vanilla shaped crafting recipes at
`data/additions/recipe/<identifier>.json`.
