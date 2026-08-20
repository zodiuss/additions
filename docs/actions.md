# Actions

Actions are reusable JSON programs stored in `actions/<identifier>.json`.
The file name becomes the action identifier and must use lowercase letters,
numbers, and underscores.

An action may be one object or an array of objects. Arrays execute in order.
Each object may contain one or more operation keys; those operations execute
in the order implemented by Additions.

## Action object properties

Every entry in an action file is a JSON object. The only shared non-operation
field is `delay`. All other keys are operations.

| Property | Type | Default | Description |
|---|---|---:|---|
| `delay` | number (ticks) | `0` | Delays this entire object (and its operations) by this many game ticks. Clamped to ≥ 0. |
| `command` | string | — | See [command](#command). |
| `item` | object | — | See [item](#item). |
| `block` | object | — | See [block](#block). |
| `entity` | object | — | See [entity](#entity). |
| `repeat` | object | — | See [repeat](#repeat). |
| `random` | object | — | See [random](#random). |
| `fill` | object | — | See [fill](#fill). |
| `explosion` | object | — | See [explosion](#explosion). |
| `sound` | object | — | See [sound](#sound). |
| `particle` | object | — | See [particle](#particle). |
| `structure` | object | — | See [structure](#structure). |
| `effect` | object | — | See [effect](#effect). |
| `impulse` | object | — | See [impulse](#impulse). |

```json
[
  {"sound": {"id": "minecraft:entity.player.levelup"}},
  {"effect": {"id": "minecraft:speed", "duration": 100, "amplifier": 1}},
  {"delay": 20, "command": "say Finished"}
]
```

## Binding actions to content

Items use top-level `actions`:

```json
{
  "actions": {
    "right_click": "activate",
    "hit": "on_hit"
  }
}
```

| Trigger | Valid on | When it runs |
|---|---|---|
| `equipped` | armor | When the armor piece is equipped. |
| `held` | items | While the item is held (held-item update). |
| `right_click` | items | On right-click use. |
| `inventory` | items | When the item is present in the inventory update path. |
| `hit` | items | When the player hits an entity with the item. |
| `eat` | food | After food is fully consumed. |

`equipped` is restricted to armor and `eat` is restricted to food.

Launcher and projectile items use a nested `projectile.actions` object:

```json
{
  "projectile": {
    "actions": {
      "shoot": "launch",
      "entity_hit": "impact_entity",
      "block_hit": "impact_block",
      "hit": "impact"
    }
  }
}
```

| Trigger | Valid on | When it runs |
|---|---|---|
| `shoot` | launcher | When the launcher fires. |
| `hit` | launcher, projectile | On any hit (entity or block). |
| `entity_hit` | launcher, projectile | When the projectile hits an entity. |
| `block_hit` | launcher, projectile | When the projectile hits a block. |

Every referenced action must exist in the same addon.

## Shared position properties

Most position-aware operations accept the same origin and offset fields on the
operation object itself.

### Origin (`pos` / `anchor`)

| Property | Type | Default | Description |
|---|---|---:|---|
| `pos` | string | action default position | Origin block position. Alias: `anchor`. |

| Value | Meaning |
|---|---|
| `player` / `#pPos` | Triggering player's block position. |
| `clicked` | Clicked block, or the action default if none. |
| `target` / `hit` | Hit entity's block position, or the action default if none. |
| `raycast` | Block looked at by the player (up to 192 blocks). Empty if no block. |
| `block` | Action default block position. |
| *(omitted / other)* | Action default block position. |

### Offset (`posOffset` / `x` `y` `z`)

| Property | Type | Default | Description |
|---|---|---:|---|
| `posOffset` | string or `[x, y, z]` | — | Relative offset from the origin. When set, it is the primary offset. |
| `x` | number | `0` | East/west offset in blocks (templates allowed). |
| `y` | number | `0` | Vertical offset in blocks. |
| `z` | number | `0` | North/south offset in blocks. |

`posOffset` special forms:

| Form | Meaning |
|---|---|
| `#pOffset(x, z)` | Offset in the player's horizontal facing axes (`x` sideways, `z` forward). |
| `#circleOffset(radius)` | Random point on a circle of that radius (y = 0). |
| `#circleOffset(min, max)` | Random point between two radii. |
| `[x, y, z]` / `"x,y,z"` | Explicit vector (templates allowed inside). |

These shared position fields apply to: `item`, `block`, `entity`, `fill`,
`explosion`, `sound`, `particle`, and `structure`.

## Shared entity-target properties

`effect` and `impulse` select entities instead of (or in addition to) a block
origin. They use:

| Property | Type | Default | Description |
|---|---|---:|---|
| `target` | string | `player` | Who receives the effect or impulse. Alias for selection: `anchor`. |

| Value | Meaning |
|---|---|
| `player` / `#pPos` | The triggering player. |
| `target` / `hit` | The hit entity, or the player if none. |
| `#nearbyPlayers(radius)` | Other players within `radius` blocks (excludes the runner). |
| `#nearbyEntities(radius)` | Other entities within `radius` blocks (excludes the runner). |

`radius` may be a number or a template/expression.

---

## Action operations

### `command`

Runs a command at the action's default position (not offsettable via `posOffset`).

| Property | Type | Default | Description |
|---|---|---:|---|
| *(value)* | string | required | Command text. Templates such as `#pName` are expanded. |

```json
{"command": "say Hello #pName"}
```

### `item`

Drops an item at the resolved position.

| Property | Type | Default | Description |
|---|---|---:|---|
| `type` / `id` | string | `minecraft:air` | Item identifier. |
| `amount` | number | `1` | Count to drop (minimum 1). |
| `components` | string | — | Item component string for the item parser. |
| `nbt` | string | — | Legacy NBT string (still accepted). |
| `pos` / `anchor` | string | default | See [shared position](#shared-position-properties). |
| `posOffset` | string / array | — | See [shared position](#shared-position-properties). |
| `x`, `y`, `z` | number | `0` | See [shared position](#shared-position-properties). |

```json
{
  "item": {
    "type": "minecraft:diamond",
    "amount": 3,
    "x": 0,
    "y": 1,
    "z": 0,
    "components": "(custom_name=(text=Reward))"
  }
}
```

### `block`

Places a block with optional state, NBT, mode, or loot table.

| Property | Type | Default | Description |
|---|---|---:|---|
| `type` / `id` | string | `minecraft:air` | Block identifier. |
| `state` | string | `""` | Block state suffix, e.g. `[axis=y]`. |
| `nbt` | string | `""` | Block entity NBT. |
| `mode` | string | `replace` | `setblock` mode (`replace`, `keep`, `destroy`, etc.). |
| `lootTable` | string | — | If set, runs `loot replace` on the placed block's `container.0`. |
| `pos` / `anchor` | string | default | See [shared position](#shared-position-properties). |
| `posOffset` | string / array | — | See [shared position](#shared-position-properties). |
| `x`, `y`, `z` | number | `0` | See [shared position](#shared-position-properties). |

```json
{
  "block": {
    "type": "minecraft:stone",
    "state": "[axis=y]",
    "mode": "replace",
    "posOffset": "#pOffset(0, 2)"
  }
}
```

### `entity`

Summons one or more entities.

| Property | Type | Default | Description |
|---|---|---:|---|
| `type` | string | `minecraft:pig` | Entity identifier. |
| `amount` | number | `1` | How many to summon (minimum 0). |
| `nbt` | string / object | — | Entity NBT appended to the summon. |
| `pos` / `anchor` | string | default | See [shared position](#shared-position-properties). |
| `posOffset` | string / array | — | See [shared position](#shared-position-properties). |
| `x`, `y`, `z` | number | `0` | See [shared position](#shared-position-properties). |

```json
{
  "entity": {
    "type": "minecraft:lightning_bolt",
    "amount": 1,
    "nbt": "{Tags:[\"example\"]}"
  }
}
```

### `repeat`

Repeats a nested action value. Within a repeat, `#index` is the zero-based
repeat index.

| Property | Type | Default | Description |
|---|---|---:|---|
| `amount` | number | `1` | How many times to run `drops` (minimum 0). |
| `drops` | object / array | required | Nested action element(s) to execute each iteration. |

```json
{
  "repeat": {
    "amount": 5,
    "drops": {"item": {"type": "minecraft:gold_nugget"}}
  }
}
```

### `random`

Executes randomly selected entries from `drops` without selecting the same
entry twice in one operation.

| Property | Type | Default | Description |
|---|---|---:|---|
| `amount` | number | `1` | How many distinct entries to pick (capped by list size). |
| `drops` | array | required | Non-empty list of action elements to choose from. |

```json
{
  "random": {
    "amount": 1,
    "drops": [
      {"item": {"type": "minecraft:iron_ingot"}},
      {"item": {"type": "minecraft:gold_ingot"}}
    ]
  }
}
```

### `fill`

Fills a rectangular region relative to the action position.

| Property | Type | Default | Description |
|---|---|---:|---|
| `type` / `id` | string | `minecraft:air` | Block to fill with. |
| `xSize` | number | `1` | Size along X (minimum 1). |
| `ySize` | number | `1` | Size along Y (minimum 1). |
| `zSize` | number | `1` | Size along Z (minimum 1). |
| `pos` / `anchor` | string | default | See [shared position](#shared-position-properties). |
| `posOffset` | string / array | — | See [shared position](#shared-position-properties). |
| `x`, `y`, `z` | number | `0` | Corner offset of the fill region. |

```json
{
  "fill": {
    "type": "minecraft:glass",
    "xSize": 3,
    "ySize": 2,
    "zSize": 3,
    "posOffset": [0, 0, 0]
  }
}
```

### `explosion`

Creates an explosion at the resolved position.

| Property | Type | Default | Description |
|---|---|---:|---|
| `power` | number | `4.0` | Explosion strength (must be > 0). Alias: `size`. |
| `fuse` | number (ticks) | `0` | Delay before exploding. |
| `pos` / `anchor` | string | default | See [shared position](#shared-position-properties). |
| `posOffset` | string / array | — | See [shared position](#shared-position-properties). |
| `x`, `y`, `z` | number | `0` | Additional offset from the origin / `posOffset`. |

When `fuse` > 0 and `power` is the default TNT strength (`4.0`), a primed TNT
entity is spawned. Otherwise the explosion is scheduled for the end of the fuse
using the configured power. No explosion occurs if the `tntExplodes` game rule
is false.

```json
{"explosion": {"posOffset": "#pOffset(0, 2)", "power": 6.0, "fuse": 20}}
```

```json
{"explosion": {"x": 0, "y": 0, "z": 0, "power": 4.0}}
```

### `sound`

Plays a sound to nearby players at the resolved position.

| Property | Type | Default | Description |
|---|---|---:|---|
| `id` / `type` | string | `minecraft:block.note_block.pling` | Sound event identifier. |
| `pos` / `anchor` | string | default | See [shared position](#shared-position-properties). |
| `posOffset` | string / array | — | See [shared position](#shared-position-properties). |
| `x`, `y`, `z` | number | `0` | See [shared position](#shared-position-properties). |

```json
{"sound": {"id": "minecraft:block.note_block.pling"}}
```

### `particle`

Spawns particles at the resolved position.

| Property | Type | Default | Description |
|---|---|---:|---|
| `id` / `type` | string | `minecraft:happy_villager` | Particle identifier. |
| `amount` / `particleAmount` | number | `1` | Particle count (minimum 1). |
| `pos` / `anchor` | string | default | See [shared position](#shared-position-properties). |
| `posOffset` | string / array | — | See [shared position](#shared-position-properties). |
| `x`, `y`, `z` | number | `0` | See [shared position](#shared-position-properties). |

```json
{
  "particle": {
    "id": "minecraft:happy_villager",
    "amount": 12,
    "x": 0,
    "y": 1,
    "z": 0
  }
}
```

### `structure`

Places an addon structure from the addon's `structures/` directory.

| Property | Type | Default | Description |
|---|---|---:|---|
| `id` / `type` | string | required | Structure file path relative to `structures/` (`.nbt` optional). |
| `rotation` | string / number | `0` | `0`–`3` (90° steps), or `#pDirect` / `pDirect` to face with the player. Add `+1`, `+2`, `+3`, or a negative offset for an additional quarter-turn. |
| `blockMode` | string | `replace` | `replace` (clear then place), `overlay` (skip air-over-air), or `air`. |
| `centerOffset` | string `"x,y,z"` | structure midpoint on X/Z, Y=`0` | Pivot used for placement/rotation. |
| `centerX`, `centerY`, `centerZ` | number | from `centerOffset` | Override individual center components. |
| `overlay` | string | — | Second structure file placed in overlay mode after the main one. |
| `pos` / `anchor` | string | default | See [shared position](#shared-position-properties). |
| `x`, `y`, `z` | number | `0` | Offset of the structure center in the world. |

```json
{"structure": {"id": "example/obelisk", "rotation": "#pDirect+1", "x": 0, "y": 0, "z": 2}}
```

### `effect`

Applies a mob effect to the selected target(s).

| Property | Type | Default | Description |
|---|---|---:|---|
| `id` / `type` | string | required | Mob effect identifier. |
| `duration` | number (ticks) | `100` | Effect duration (minimum 0). |
| `amplifier` | number | `0` | Effect amplifier (minimum 0). |
| `particles` | boolean | `true` | Whether the applied effect displays particles around the affected entity. |
| `target` / `anchor` | string | `player` | See [shared entity targets](#shared-entity-target-properties). |

```json
{
  "effect": {
    "id": "minecraft:strength",
    "duration": 200,
    "amplifier": 1,
    "target": "player"
  }
}
```

### `impulse`

Applies velocity to one or more entities.

| Property | Type | Default | Description |
|---|---|---:|---|
| `vector` | array / string | — | Velocity as `[x, y, z]` or a template string (e.g. `#calc(...)`). |
| `x`, `y`, `z` | number | `0` | Used when `vector` is omitted. |
| `target` / `anchor` | string | `player` | See [shared entity targets](#shared-entity-target-properties). |

```json
{
  "impulse": {
    "vector": "#calc([0, 1, 0] + #pLookVector*0.5)",
    "target": "player"
  }
}
```

```json
{"impulse": {"x": 0, "y": 0.5, "z": 0}}
```

`#pLookVector` is a unit vector in the player's look direction.

## Templates and expressions

Supported templates include:

| Template | Meaning |
|---|---|
| `#random(min, max)` / `#rand(min, max)` | Random decimal in the range. |
| `#randList(a, b, c)` | Selects one list entry. |
| `#index` | Current repeat index. |
| `#pName` | Triggering player's name. |
| `#pUUID` | Triggering player's UUID. |
| `#pYaw`, `#pPitch` | Player rotation values. |
| `#pLookVector` | Unit player view direction. |
| `#pLookVector*scale` | Scaled player view direction. |
| `#calc(expression)` | Arithmetic or vector calculation. |
| `#bPosX`, `#bPosY`, `#bPosZ` | Default action block position. |

Arithmetic supports `+`, `-`, `*`, `/`, unary signs, and parentheses.
Vector `#calc()` expressions support vector literals such as `[0, 1, 0]`,
vector addition/subtraction, and scalar multiplication.

## Failure behavior

Actions are executed server-side. Individual operation failures are logged
with the action identifier and JSON path; they do not normally prevent later
operations in the same action from running.
