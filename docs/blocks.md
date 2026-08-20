# Block definitions

Place block definitions in `blocks/<identifier>.json`. Required fields are
`name` and `identifier`. `type` defaults to `generic`.

```json
{
  "name": "Polished Example",
  "identifier": "polished_example",
  "type": "generic",
  "hardness": 1.5,
  "blast_resistance": 6.0,
  "no_occlusion": true,
  "directional": true,
  "components": {
    "minecraft:custom_name": "{\"text\":\"Polished Example\"}"
  },
  "hitbox": {
    "offset": [1, 0, 1],
    "size": [14, 12, 14]
  },
  "tags": [
    "minecraft:mineable/pickaxe",
    "minecraft:needs_iron_tool"
  ],
  "sound": "stone",
  "loot": "self"
}
```

## Shared properties

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `name` | string | yes | — | Display name. |
| `identifier` | string | yes | — | Lowercase registry path. |
| `type` | string | no | `generic` | Block shape/behavior; see [block types](#block-types). |
| `hardness` | number | no | `1.5` | Non-negative hardness. |
| `blast_resistance` | number | no | `hardness` | Non-negative blast resistance. When omitted, it matches `hardness`, the same behavior as Minecraft's single-argument block strength setting. |
| `no_occlusion` | boolean | no | `false` | Uses Minecraft's `noOcclusion` behavior, so the block does not cull the faces of neighboring blocks. Enable this for partial or custom 3D geometry. |
| `directional` | boolean | no | `false` | `generic` blocks only. Adds Minecraft's horizontal `facing` block state and turns the model toward the player when it is placed. |
| `components` | object | no | — | Vanilla component patch applied to the block's item form. |
| `hitbox` | object | no | full block | `generic` blocks only. Defines one axis-aligned collision, outline, selection, and occlusion shape. See [Hitboxes](#hitboxes). |
| `tags` | string[] | no | `[]` | Block tag identifiers. Tags beginning with `needs_` and ending in `_tool` require the correct tool for drops. |
| `sound` | string / object | no | `stone` | Sound preset name or custom sound object; see [Sounds](#sounds). |
| `loot` | string / array / object | no | `self` | Block drops; see [Block loot](loot.md). |

### Type-specific properties

| Property | Type | Required | Default | Valid on | Description |
|---|---|---:|---|---|---|
| `cook_speed` | number | no | `1.0` | `furnace` only | Furnace cook-speed multiplier; must be > 0. |

---

## Hitboxes

`generic` blocks can define one cuboid hitbox in Minecraft model units, where a
full block is 16 × 16 × 16. The offset is the lower corner, and size extends
from that corner. All values must remain within the 0–16 block bounds.

```json
{
  "hitbox": {
    "offset": [2, 0, 2],
    "size": [12, 8, 12]
  }
}
```

Use `no_occlusion: true` alongside a partial model or hitbox when neighboring
block faces should remain visible.

---

## Block types

| `type` | Behavior |
|---|---|
| `generic` | Ordinary cube. |
| `pillar` | Axis-oriented block. |
| `horizontal_facing` | Horizontal-facing block. |
| `crafting_table` | Crafting table behavior and screen. |
| `furnace` | Furnace behavior and screen; accepts `cook_speed`. |
| `stairs` | Stair shape. |
| `slab` | Slab shape. |
| `fence` | Multipart fence connections. |
| `carpet` | Carpet-height block. |

---

## Sounds

### Preset (`sound` as string)

Use a vanilla `SoundType` static field name, case-insensitive (for example
`stone`, `wood`, `metal`, `amethyst`). See the full list on the Minecraft Wiki:
[Block sound type](https://minecraft.wiki/w/Block_sound_type).

### Custom (`sound` as object)

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `volume` | number | no | `1.0` | Sound volume multiplier. |
| `pitch` | number | no | `1.0` | Sound pitch multiplier. |
| `break` | string | yes | — | Break sound event id. |
| `step` | string | yes | — | Step sound event id. |
| `place` | string | yes | — | Place sound event id. |
| `hit` | string | yes | — | Hit sound event id. |
| `fall` | string | yes | — | Fall sound event id. |

```json
{
  "sound": {
    "volume": 1.0,
    "pitch": 1.0,
    "break": "minecraft:block.amethyst_block.break",
    "step": "minecraft:block.amethyst_block.step",
    "place": "minecraft:block.amethyst_block.place",
    "hit": "minecraft:block.amethyst_block.hit",
    "fall": "minecraft:block.amethyst_block.fall"
  }
}
```
