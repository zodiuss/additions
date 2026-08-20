# Additions addon format

Additions loads content from the `addons/` directory in the Minecraft game
directory. An addon may be either a folder or a `.zip` archive. A valid addon
contains `additions.config.json`; content is discovered from these paths:

```text
my_addon/
├── additions.config.json
├── actions/
├── blocks/
├── items/
├── recipes/
├── tabs/
├── structures/
└── assets/
    └── additions/
        ├── models/
        ├── textures/
        └── equipment/
```

The addon identifier and every content identifier must use lowercase letters,
numbers, and underscores. Content identifiers are shared by blocks and items;
the first definition loaded wins when addons contain duplicates. Action and tab
identifiers have their own namespaces.

## Addon configuration (`additions.config.json`)

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `identifier` | string | yes | — | Unique addon id (`[a-z0-9_]+`). |
| `name` | string | no | — | Display name shown for the addon. |

```json
{
  "identifier": "example",
  "name": "Example Addon"
}
```

Keep all JSON files encoded as UTF-8.

## Common conventions

- File names should match their definition identifier, for example
  `items/laser_sword.json`.
- Resource identifiers may be written as `minecraft:stone` or, where noted,
  as an unqualified vanilla path.
- Numbers may be integers or decimals where the field accepts a number.
- Unknown fields are generally ignored, but fields belonging to another
  definition type are rejected.
- An action reference is the action file name without `.json`.
- Property tables in each page list shared fields once, then type- or
  operation-specific fields.

## Documentation

- [Items, tools, armor, food, and projectiles](items.md) — shared + per-type property tables
- [Blocks](blocks.md) — shared + type/sound property tables
- [Block loot](loot.md) — loot field forms and entry properties
- [Recipes](recipes.md) — palette, grid, result, category
- [Actions and triggers](actions.md) — shared position/targets + every operation's properties
- [Creative tabs](tabs.md)
- [Models, textures, equipment, and structures](assets.md)
