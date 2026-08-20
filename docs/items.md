# Item definitions

Place item definitions in `items/<identifier>.json`. Every item requires
`name` and `identifier`; `type` defaults to `generic`.

## Shared properties

These fields apply to every item type. Type-specific fields are listed in the
sections below; using a type-specific field on the wrong type is an error.

```json
{
  "name": "Example Item",
  "identifier": "example_item",
  "type": "generic",
  "grip": "generated",
  "stack_size": 64,
  "max_durability": 100,
  "cooldown": 1.0,
  "tags": ["minecraft:buttons"],
  "shiny": false,
  "components": {
    "minecraft:custom_name": "{\"text\":\"Example Item\"}"
  }
}
```

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `name` | string | yes | — | Display name used by Additions translations. |
| `identifier` | string | yes | — | Lowercase registry path (`[a-z0-9_]+`). |
| `type` | string | no | `generic` | Item category; see sections below. |
| `grip` | string | no | type default | Model parent: `generated`, `handheld`, or `bow`. Defaults: tools → `handheld`, launchers → `bow`, others → `generated`. |
| `stack_size` | number | no | see notes | 1–64. Tools/armor/launchers must be 1. Projectiles default to 16. Others default to 64. |
| `max_durability` | number | no | — | Positive durability (≥ 1) when set. |
| `cooldown` | number (seconds) | no | — | Non-negative use cooldown via Minecraft's `use_cooldown` component. |
| `tags` | string[] | no | `[]` | Item tag identifiers. |
| `shiny` | boolean | no | `false` | Enchantment glint override. |
| `components` | object | no | — | Vanilla item component patch. Do not use the removed `nbt` field. |
| `actions` | object | no | — | Trigger → action id map; see [Actions](actions.md). |

Textures default to `assets/additions/textures/item/<identifier>.png`.

### Shared action triggers (`actions`)

| Property (trigger key) | Valid on | Description |
|---|---|---|
| `equipped` | armor only | When the armor is equipped. |
| `held` | any item | While held. |
| `right_click` | any item | On right-click use. |
| `inventory` | any item | Inventory update path. |
| `hit` | any item | When hitting an entity with the item. |
| `eat` | food only | After the food is fully consumed. |

---

## Generic items

Use `"type": "generic"` or omit `type`. No extra properties beyond the shared
table. Generic items have no tool, combat, armor, projectile, or food behavior.

---

## Tools and weapons

Supported types: `pickaxe`, `axe`, `shovel`, `hoe`, `sword`, `spear`,
`multitool`.

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `tier` | string | yes | — | `wood`, `stone`, `copper`, `iron`, `gold`, `diamond`, or `netherite`. |
| `attack_damage` | number | no | type default | Must be ≥ 0. |
| `attack_speed` | number | no | type default | Must be > 0. |
| `mining_efficiency` | number | no | vanilla tier | Only for `pickaxe`, `axe`, `shovel`, `hoe`, `multitool`. Must be > 0. Invalid on `sword` / `spear`. |

Default attack values by type:

| Type | Default `attack_damage` | Default `attack_speed` |
|---|---:|---:|
| `sword` | 6.0 | 1.6 |
| `spear` | 6.0 | 1.4 |
| `pickaxe` | 4.0 | 1.2 |
| `axe` / `multitool` | 9.0 | 0.8 |
| `shovel` | 4.5 | 1.0 |
| `hoe` | 3.0 | 1.0 |

`stack_size` must be 1. A `multitool` combines mining behaviors; `spear` is a
weapon and does not accept `mining_efficiency`.

```json
{
  "name": "Copper Cleaver",
  "identifier": "copper_cleaver",
  "type": "axe",
  "tier": "copper",
  "attack_damage": 9,
  "attack_speed": 0.8,
  "mining_efficiency": 5.0,
  "max_durability": 190
}
```

---

## Armor

`"type": "armor"`.

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `armor_type` | string | yes | — | `helmet`, `chestplate`, `leggings`, or `boots`. |
| `equipment` | string | yes | — | Lowercase equipment asset id (see [Assets](assets.md)). |
| `armor` | number | yes | — | Armor points. |
| `toughness` | number | yes | — | Armor toughness. |
| `knockback_resistance` | number | no | `0` | Knockback resistance. |

`stack_size` must be 1. `actions.equipped` is only valid on armor.

```json
{
  "name": "Zeus Helmet",
  "identifier": "zeus_helmet",
  "type": "armor",
  "armor_type": "helmet",
  "equipment": "zeus",
  "armor": 3,
  "toughness": 2.0,
  "knockback_resistance": 0.1,
  "actions": {
    "equipped": "zeus_equipped"
  }
}
```

---

## Food

`"type": "food"`.

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `nutrition` | number | yes | — | Hunger restored; must be ≥ 0. |
| `saturation` | number | yes | — | Vanilla saturation **modifier** (not final saturation); must be ≥ 0. |
| `always_edible` | boolean | no | `false` | Can be eaten when full. |

`actions.eat` runs after the item has been fully consumed.

```json
{
  "name": "Galaxy Apple",
  "identifier": "galaxy_apple",
  "type": "food",
  "nutrition": 8,
  "saturation": 0.6,
  "always_edible": true,
  "actions": {
    "eat": "galaxy_apple_eat"
  }
}
```

---

## Launchers

`"type": "launcher"`. Requires a `projectile` object. Unstackable (`stack_size`
must be 1). Uses a bow-like draw to fire custom projectile entities.

### Launcher `projectile` properties

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `texture` | string | yes if `amount` > 0 | — | Path under `assets/additions/textures/`; `.png` and the `textures/` prefix may be omitted. |
| `amount` | number | no | `1` | Projectiles per shot; ≥ 0. |
| `speed` | number | no | `3.0` | Launch speed; must be > 0. |
| `drag` | number | no | `0.99` | Air drag; 0–1. |
| `damage` | number | no | `3.0` | Impact damage; ≥ 0. |
| `spread` | number | no | `0.0` | Inaccuracy; ≥ 0. |
| `draw_time` | number (ticks) | no | `20` | Draw time; ≥ 1. |
| `actions` | object | no | — | Projectile triggers; see below. |

### Launcher / projectile `projectile.actions` triggers

| Trigger | Description |
|---|---|
| `shoot` | When fired (launcher only). |
| `hit` | Any hit. |
| `entity_hit` | Hit an entity. |
| `block_hit` | Hit a block. |

```json
{
  "name": "Bazooka",
  "identifier": "bazooka",
  "type": "launcher",
  "projectile": {
    "texture": "projectiles/bomb.png",
    "amount": 1,
    "speed": 3.0,
    "drag": 0.99,
    "damage": 3.0,
    "spread": 0.0,
    "draw_time": 20,
    "actions": {
      "shoot": "bomb_fired",
      "hit": "bomb_hit"
    }
  }
}
```

Launchers always render the defined projectile texture as a billboard sprite
(not the launcher item model).

---

## Projectiles

`"type": "projectile"`. Throws an `additions:addon_projectile` on right click
using the item's own texture/model.

If a custom 3D model exists at `assets/additions/models/item/<identifier>.json`
with Blockbench `elements`, the thrown entity renders that model; otherwise it
renders as a flat billboard.

### Projectile `projectile` properties

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `texture` | string | no | item texture | Optional override under `assets/additions/textures/`. Defaults to `item/<identifier>.png`. |
| `speed` | number | no | `1.5` | Throw speed; must be > 0. |
| `drag` | number | no | `0.99` | Air drag; 0–1. |
| `damage` | number | no | `3.0` | Impact damage; ≥ 0. |
| `spread` | number | no | `0.0` | Inaccuracy; ≥ 0. |
| `actions` | object | no | — | `hit`, `entity_hit`, `block_hit` (no `shoot`). |

`projectile.item` is not allowed on projectile items. Default `stack_size` is
16. `draw_time` and launcher-only fields are not used.

```json
{
  "name": "Lightning Throwable",
  "identifier": "lightning_throwable",
  "type": "projectile",
  "stack_size": 16,
  "projectile": {
    "speed": 1.5,
    "actions": {
      "hit": "smite"
    }
  }
}
```
