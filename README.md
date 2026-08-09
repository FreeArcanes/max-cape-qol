# Max Cape QOL

Max Cape QOL adds visible, configurable keyboard shortcuts to the existing
inventory and equipped **Max cape** menus. It makes the cape's teleports,
spellbooks, and utility features quicker to navigate without automating any
gameplay.

## Highlights

- Visible shortcut labels on supported Max cape menu entries.
- The same action uses the same configured key everywhere it appears.
- Inventory and equipped-cape menus are both supported.
- Native mouse-hover submenus retain their shortcuts.
- Nested features, including Magic cape spellbook choices, work recursively.
- Long menus are paginated so they remain inside the game canvas.
- Global or per-category shortcut colors and adjustable menu transparency.
- Copyable nested-key presets make layouts easy to share.

## Quick start

1. Right-click the base Max cape in your inventory or equipment interface.
2. Press the key shown beside a supported category.
3. Press the displayed destination or feature key.

For example, right-click an inventory cape, press `1` for **Teleports**, then
press `H` for **Hunter Guild**. You can also hover Teleports normally and press
`H` while its submenu is open; pressing the category key first is optional.

## Default category keys

| Action | Key |
| --- | ---: |
| Teleports | `1` |
| Home | `M` |
| Crafting Guild | `C` |
| Guild Teleports | `G` |
| Skilling Areas | `4` |
| POH Portals | `5` |
| Spellbook | `2` |
| Features | `3` |

Each supported action has one setting shared across every Max cape menu. If
Home is changed to another key, that key is used for Home in both direct and
nested menus.

## Navigation

- Press `0` or `Backspace` to return one menu level.
- Use `Page Up` and `Page Down`, or click the page controls, to navigate a long
  generated menu.
- A destination's assigned key continues to work when its row is on another
  page.
- Unknown future submenu entries receive a visible automatic shortcut when a
  dedicated setting does not exist.

## Customization

The **Menu appearance** section provides a `0%` to `90%` transparency setting
and a global shortcut color. Enable **Use individual colors** to configure
Teleports, Home, Crafting Guild, Guild Teleports, Skilling Areas, POH Portals,
Spellbook, and Features separately. Nested entries inherit their parent
category's color.

Common destinations and Magic cape spellbooks have normal RuneLite keybind
inputs under **Nested actions**. Under **Share nested keys**, export the current
layout as readable `Action=Key` text or paste another user's preset and apply it.

## Safety and input behavior

Max Cape QOL is intentionally limited to menu navigation:

- One key press maps to one existing Max cape menu action.
- It does not queue, repeat, delay, or chain gameplay actions.
- It does not equip, use, remove, drop, or examine the cape for the player.
- Those ordinary game entries remain visible but never receive plugin hotkeys.
- Keys are only captured while a matching base Max cape menu is open.
- Other max-cape variants are ignored.

This design keeps shortcut behavior equivalent to selecting a single existing
menu entry and follows RuneLite Plugin Hub and Old School RuneScape third-party
client expectations for one input producing one action.

## Development

Requires Java 11 or newer.

```powershell
.\gradlew.bat clean test
.\gradlew.bat run
```

The project uses the Plugin Hub `standard` build and has no additional runtime
dependencies.
