# Max Cape Hotkeys

Keyboard navigation for the inventory and equipped Max cape right-click menus.

1. Right-click the Max cape.
2. Press `1` for Teleports, `2` for Spellbook, or `3` for Features.
3. Press the shortcut displayed beside the destination or feature.

For example, right-click an inventory cape, press `1`, then press `H` for Hunter
Guild. When the cape is equipped, the defaults are `1` for Home, `2` for
Crafting Guild, `3` for Guild Teleports, `4` for Skilling Areas, `5` for POH
Portals, `6` for Spellbook, and `7` for Features.

Every inventory and equipped root option has its own keybind input in the
RuneLite settings panel. Wear, Use, Drop, Remove, and Examine are disabled by
default but can be assigned explicitly. Press `0` or Backspace to return from a
submenu. Nested menus are handled recursively, so feature actions such as Magic
cape spellbook swapping receive shortcuts too. At deeper levels, `0` or
Backspace returns one menu at a time. The plugin only captures keys while a
matching Max cape menu is open.

Shortcut colors are configurable. Use one global color, or enable **Use
individual colors** and expand **Individual menu colors** to choose separate
colors for Teleports, Guild Teleports, Skilling Areas, POH Portals, Spellbook,
Features, Home, and Crafting Guild. Destination letters inherit the color of
the submenu they belong to.

Destination shortcuts are allocated automatically. Common Max cape destinations
have stable defaults, and the override list can be edited in the plugin settings.
