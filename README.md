# Max Cape QOL

Max Cape QOL adds visible, configurable keyboard shortcuts and mouse paging to
the existing inventory and equipped **Max cape** menus. It makes the cape's
teleports, spellbooks, and utility features quicker to navigate without
automating any gameplay.

## Highlights

- Visible shortcut labels on supported Max cape menu entries.
- The same action uses the same configured key everywhere it appears unless a
  same-menu or navigation-key collision requires the displayed fallback.
- Inventory and equipped-cape menus are both supported.
- Native mouse-hover submenus retain their shortcuts.
- Nested features, including Magic cape spellbook choices, work recursively.
- Long native-hover and keyboard-opened menus are split into compact pages.
- Page rows can be clicked, or changed with the scroll wheel, without closing
  the Max cape menu.
- Shortcut collisions receive a deterministic visible fallback; the action in
  the currently open submenu takes priority over a same-key category action.
- Global or per-category shortcut colors and adjustable menu transparency.
- Copyable nested-key presets make layouts easy to share.

## Screenshots

The examples below use a customized key and color layout; every shown shortcut
can be changed in the RuneLite settings panel.

### Inventory menus

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/images/inventory-root-menu.png" alt="Max cape inventory menu with category shortcuts" width="100%"><br>
      <sub>Inventory category shortcuts</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/images/inventory-teleports-menu.png" alt="Max cape inventory teleport destination shortcuts" width="100%"><br>
      <sub>Teleport destinations</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/images/inventory-spellbook-menu.png" alt="Magic cape spellbook shortcuts opened through the Max cape" width="100%"><br>
      <sub>Magic cape spellbooks</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/images/inventory-features-menu.png" alt="Max cape feature shortcuts" width="100%"><br>
      <sub>Nested cape features</sub>
    </td>
  </tr>
</table>

### Equipped cape menus

<table>
  <tr>
    <td width="33%" align="center">
      <img src="docs/images/equipped-root-menu.png" alt="Equipped Max cape menu shortcuts" width="100%"><br>
      <sub>Equipped cape actions</sub>
    </td>
    <td width="33%" align="center">
      <img src="docs/images/equipped-poh-portals-menu.png" alt="Equipped Max cape player-owned house portal shortcuts" width="100%"><br>
      <sub>POH portals</sub>
    </td>
    <td width="33%" align="center">
      <img src="docs/images/equipped-guild-teleports-menu.png" alt="Equipped Max cape guild teleport shortcuts" width="100%"><br>
      <sub>Guild teleports</sub>
    </td>
  </tr>
</table>

### Settings

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/images/settings-overview.png" alt="Max Cape QOL appearance, color, action, and sharing settings"><br>
      <sub>Appearance, category keys, and preset sharing</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/images/settings-nested-actions.png" alt="Max Cape QOL nested action key settings"><br>
      <sub>Editable nested-action keys</sub>
    </td>
  </tr>
</table>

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
nested menus. When two actions on the same menu level request the same key, or
an action uses a reserved navigation key, its displayed fallback is the
effective shortcut for that menu. A visible nested action may share a category
key; while that submenu is open, the nested action takes priority.

## Navigation

- Press `0` or `Backspace` to return one menu level.
- Use `Page Up` and `Page Down`, click the displayed page rows, or scroll the
  mouse wheel over the active menu to navigate compact pages. All three methods
  keep the Max cape menu open.
- A destination's assigned key continues to work when its row is on another
  page.
- Native hover menus use compact pages rather than rendering the full
  destination list at once.
- Unknown future submenu entries receive a visible automatic shortcut when a
  dedicated setting does not exist.

## Customization

The **Menu appearance** section provides a `0%` to `90%` transparency setting
and a global shortcut color. Enable **Use individual colors** to configure
Teleports, Home, Crafting Guild, Guild Teleports, Skilling Areas, POH Portals,
Spellbook, and Features separately. Nested entries inherit their parent
category's color.

Known actions have normal RuneLite keybind inputs under **Max cape actions**
and **Nested actions**, including destinations, Magic cape spellbooks, Boat
actions, Search, Ring of Life, Commune, Stamina Boost, and Check. Under **Share
nested keys**, export the current layout as readable `Action=Key` text or paste
another user's preset and apply it. Modifier-only or malformed preset values
are ignored safely.

If RuneLite's **Interface Styles** plugin is already drawing a custom menu, its
menu style takes priority; Max Cape QOL will not draw a second menu over it.

## Safety and input behavior

Max Cape QOL is intentionally limited to menu navigation:

- One key press maps to one existing Max cape menu action.
- One page-row click or wheel event moves at most one local menu page and never
  activates a cape action.
- It does not queue, repeat, delay, or chain gameplay actions.
- It does not equip, use, remove, drop, or examine the cape for the player.
- Those ordinary game entries remain visible but never receive plugin hotkeys.
- A paging gesture is captured only when it begins on a displayed page row, or
  while the wheel is over a paginated Max cape menu; unrelated gestures remain
  untouched.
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
