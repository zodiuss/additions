# Assets and models

Addons can provide client assets under `assets/additions/`.

## Item textures and models

| Asset | Path | Required | Notes |
|---|---|---:|---|
| Item texture | `assets/additions/textures/item/<identifier>.png` | usual | Default texture when no override is set. |
| Item model | `assets/additions/models/item/<identifier>.json` | no | Custom model JSON. If omitted, Additions generates a basic model from `grip`. |

Custom models may use normal Minecraft model JSON and can include
Blockbench-exported geometry. For `"type": "projectile"` items, models with
Blockbench `elements` are also used when rendering the thrown entity.

## Block textures and models

| Asset | Path | Required | Notes |
|---|---|---:|---|
| Block texture | `assets/additions/textures/block/<identifier>.png` | usual | Default texture for the block. |
| Block model | `assets/additions/models/block/<identifier>.json` | no | Custom Minecraft/Blockbench model for a `generic` block. Its texture slots can reference `additions:block/<identifier>`. |

For partial custom block geometry, set `"no_occlusion": true` in the block
definition so neighboring block faces remain visible. `generic` blocks can also
use the `hitbox` property documented in [Block definitions](blocks.md#hitboxes).
Set `"directional": true` for a generic model that should rotate horizontally
to face the placing player.

## Armor equipment assets

Armor definitions reference an equipment identifier through `equipment`.

| Asset | Path | Required | Notes |
|---|---|---:|---|
| Equipment asset | `assets/additions/equipment/<equipment>.json` | yes for custom armor look | Minecraft equipment asset format. |
| Humanoid armor texture | `assets/additions/textures/entity/equipment/humanoid/<item_identifier>.png` | usual | Default layer path; follow paths in the equipment asset for variants. |

## Custom armor models

| Asset | Path | Required | Notes |
|---|---|---:|---|
| Armor model | `assets/additions/models/armor/<item_identifier>.json` | no | Blockbench-style `elements` and `groups`. Geometry maps to body/head/arms/legs by part names. Per-face UVs and per-element Blockbench `rotation`/`origin` values are supported. |

## Structures

| Asset | Path | Required | Notes |
|---|---|---:|---|
| Structure NBT | `structures/<path>.nbt` (under the addon root) | for structure actions | Referenced by `structure.id` / `structure.type` in actions. |

Placement options (`rotation`, `blockMode`, `centerOffset`, offsets, overlays)
are documented under the [`structure` action](actions.md#structure).

## Projectile textures

| Asset | Path | Required | Notes |
|---|---|---:|---|
| Launcher projectile texture | path from `projectile.texture` under `assets/additions/textures/` | yes when launcher `amount` > 0 | Billboard sprite for fired entities. |
| Throwable texture | item texture, or `projectile.texture` override | default item texture | Used when the projectile has no custom 3D model. |
