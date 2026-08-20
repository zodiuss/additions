# Creative tab definitions

Place tabs in `tabs/<identifier>.json`.

```json
{
  "name": "Example Items",
  "identifier": "example_items",
  "icon": {
    "item": "additions:example_item"
  },
  "items": [
    "additions:example_item",
    "additions:example_block"
  ],
  "row": "top",
  "column": 2
}
```

## Properties

| Property | Type | Required | Default | Description |
|---|---|---:|---|---|
| `name` | string | yes | — | Display name. |
| `identifier` | string | yes | — | Lowercase tab identifier. |
| `icon` | string / object | yes | — | Item stack JSON used as the tab icon (string id or stack object). |
| `items` | array | yes | — | Non-empty list of item-stack JSON values (strings or stack objects). |
| `row` | string | no | `bottom` | `top` or `bottom`. |
| `column` | number | no | — | Non-negative tab column position when set. |

The tab translation key is `itemGroup.additions.<identifier>`. Item entries may
be strings or full Minecraft item-stack objects when components are needed.
