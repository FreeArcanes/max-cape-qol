# Max Cape QOL

Keyboard navigation for the inventory and equipped Max cape right-click menus.

1. Right-click the Max cape.
2. Press `1` for Teleports, `2` for Spellbook, or `3` for Features.
3. Press the shortcut displayed beside the destination or feature.

You can also hover a native submenu with the mouse and press one of its visible
shortcuts immediately; pressing the initial category key is optional.

For example, right-click an inventory cape, press `1`, then press `H` for Hunter
Guild. When the cape is equipped, the shared defaults are `M` for Home, `C` for
Crafting Guild, `G` for Guild Teleports, `4` for Skilling Areas, `5` for POH
Portals, `2` for Spellbook, and `3` for Features.

Every supported cape function has one keybind input shared across the inventory
and equipped menus. For example, changing Home, Spellbook, or Features changes
that action everywhere it appears. Press `0` or Backspace to return from a
submenu. Nested menus are handled recursively, so feature actions such as Magic
cape spellbook swapping receive shortcuts too. At deeper levels, `0` or
Backspace returns one menu at a time. The plugin only captures keys while a
matching Max cape menu is open.

Long menus are split into bounded pages so they stay inside the game canvas.
Use `Page Up` and `Page Down`, or click the page controls, to move between them;
destination hotkeys continue to work even when their row is on another page.

Menu transparency and shortcut colors are configurable under **Menu
appearance**. Use one global color, or enable **Use
individual colors** and expand **Individual action colors** to choose separate
colors for Teleports, Guild Teleports, Skilling Areas, POH Portals, Spellbook,
Features, Home, and Crafting Guild. Destination letters inherit the color of
the submenu they belong to.

Common nested destinations and Magic cape spellbooks have normal keybind inputs
under **Nested actions**. Future unrecognised entries still receive automatic
shortcuts.

To share a layout, expand **Share nested keys** and turn on **Export current
keys**, then copy the generated preset text. Another user can paste that text
and turn on **Apply pasted preset**. Shared actions such as Home and Crafting
Guild update their single global action setting when imported.
