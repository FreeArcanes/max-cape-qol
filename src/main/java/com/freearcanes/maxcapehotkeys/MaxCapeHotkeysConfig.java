package com.freearcanes.maxcapehotkeys;

import java.awt.Color;
import java.awt.event.KeyEvent;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;

@ConfigGroup(MaxCapeHotkeysConfig.GROUP)
public interface MaxCapeHotkeysConfig extends Config
{
	String GROUP = "maxcapehotkeys";

	@ConfigSection(
		name = "Shortcut colors",
		description = "Choose one shortcut color or enable colors by action",
		position = 0
	)
	String appearanceSection = "appearance";

	@ConfigSection(
		name = "Individual action colors",
		description = "Colors used when individual colors are enabled",
		position = 1,
		closedByDefault = true
	)
	String individualColorsSection = "individualColors";

	@ConfigSection(
		name = "Max cape actions",
		description = "One key per action across inventory and equipped Max cape menus",
		position = 2
	)
	String actionsSection = "actions";

	@ConfigSection(
		name = "Nested actions",
		description = "Optional overrides for dynamically discovered nested actions",
		position = 3,
		closedByDefault = true
	)
	String destinationSection = "destinations";

	@ConfigItem(
		keyName = "shortcutColor",
		name = "Shortcut color",
		description = "Color used for every shortcut when individual colors are disabled",
		position = 0,
		section = appearanceSection
	)
	default Color shortcutColor()
	{
		return new Color(0x66D9EF);
	}

	@ConfigItem(
		keyName = "useIndividualColors",
		name = "Use individual colors",
		description = "Use a separate shortcut color for each Max cape action",
		position = 1,
		section = appearanceSection
	)
	default boolean useIndividualColors()
	{
		return false;
	}

	@ConfigItem(
		keyName = "teleportsColor",
		name = "Teleports",
		description = "Color for Teleports and its nested actions",
		position = 0,
		section = individualColorsSection
	)
	default Color teleportsColor()
	{
		return new Color(0x4FC3F7);
	}

	@ConfigItem(
		keyName = "homeColor",
		name = "Home",
		description = "Color for the Home teleport",
		position = 1,
		section = individualColorsSection
	)
	default Color homeColor()
	{
		return new Color(0x81C784);
	}

	@ConfigItem(
		keyName = "craftingGuildColor",
		name = "Crafting Guild",
		description = "Color for the Crafting Guild teleport",
		position = 2,
		section = individualColorsSection
	)
	default Color craftingGuildColor()
	{
		return new Color(0xFFB74D);
	}

	@ConfigItem(
		keyName = "guildTeleportsColor",
		name = "Guild Teleports",
		description = "Color for Guild Teleports and its nested actions",
		position = 3,
		section = individualColorsSection
	)
	default Color guildTeleportsColor()
	{
		return new Color(0x4DD0E1);
	}

	@ConfigItem(
		keyName = "skillingAreasColor",
		name = "Skilling Areas",
		description = "Color for Skilling Areas and its nested actions",
		position = 4,
		section = individualColorsSection
	)
	default Color skillingAreasColor()
	{
		return new Color(0xAED581);
	}

	@ConfigItem(
		keyName = "pohPortalsColor",
		name = "POH Portals",
		description = "Color for POH Portals and its nested actions",
		position = 5,
		section = individualColorsSection
	)
	default Color pohPortalsColor()
	{
		return new Color(0xFF8A65);
	}

	@ConfigItem(
		keyName = "spellbookColor",
		name = "Spellbook",
		description = "Color for Spellbook and its nested actions",
		position = 6,
		section = individualColorsSection
	)
	default Color spellbookColor()
	{
		return new Color(0x9575CD);
	}

	@ConfigItem(
		keyName = "featuresColor",
		name = "Features",
		description = "Color for Features and its nested actions",
		position = 7,
		section = individualColorsSection
	)
	default Color featuresColor()
	{
		return new Color(0xFFF176);
	}

	@ConfigItem(
		keyName = "teleportsKey",
		name = "Teleports",
		description = "Open the Max cape Teleports menu",
		position = 0,
		section = actionsSection
	)
	default Keybind teleportsKey()
	{
		return new Keybind(KeyEvent.VK_1, 0);
	}

	@ConfigItem(
		keyName = "homeKey",
		name = "Home",
		description = "Use the Max cape Home teleport wherever it appears",
		position = 1,
		section = actionsSection
	)
	default Keybind homeKey()
	{
		return new Keybind(KeyEvent.VK_M, 0);
	}

	@ConfigItem(
		keyName = "craftingGuildKey",
		name = "Crafting Guild",
		description = "Use the Crafting Guild teleport wherever it appears",
		position = 2,
		section = actionsSection
	)
	default Keybind craftingGuildKey()
	{
		return new Keybind(KeyEvent.VK_C, 0);
	}

	@ConfigItem(
		keyName = "guildTeleportsKey",
		name = "Guild Teleports",
		description = "Open Guild Teleports",
		position = 3,
		section = actionsSection
	)
	default Keybind guildTeleportsKey()
	{
		return new Keybind(KeyEvent.VK_G, 0);
	}

	@ConfigItem(
		keyName = "skillingAreasKey",
		name = "Skilling Areas",
		description = "Open Skilling Areas",
		position = 4,
		section = actionsSection
	)
	default Keybind skillingAreasKey()
	{
		return new Keybind(KeyEvent.VK_4, 0);
	}

	@ConfigItem(
		keyName = "pohPortalsKey",
		name = "POH Portals",
		description = "Open POH Portals",
		position = 5,
		section = actionsSection
	)
	default Keybind pohPortalsKey()
	{
		return new Keybind(KeyEvent.VK_5, 0);
	}

	@ConfigItem(
		keyName = "spellbookKey",
		name = "Spellbook",
		description = "Open Spellbook wherever it appears",
		position = 6,
		section = actionsSection
	)
	default Keybind spellbookKey()
	{
		return new Keybind(KeyEvent.VK_2, 0);
	}

	@ConfigItem(
		keyName = "featuresKey",
		name = "Features",
		description = "Open Features wherever it appears",
		position = 7,
		section = actionsSection
	)
	default Keybind featuresKey()
	{
		return new Keybind(KeyEvent.VK_3, 0);
	}

	@ConfigItem(
		keyName = "wearKey",
		name = "Wear",
		description = "Wear the Max cape; disabled by default",
		position = 8,
		section = actionsSection
	)
	default Keybind wearKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "useKey",
		name = "Use",
		description = "Select Use on the Max cape; disabled by default",
		position = 9,
		section = actionsSection
	)
	default Keybind useKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "dropKey",
		name = "Drop",
		description = "Drop the Max cape; disabled by default",
		position = 10,
		section = actionsSection
	)
	default Keybind dropKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "removeKey",
		name = "Remove",
		description = "Remove the equipped Max cape; disabled by default",
		position = 11,
		section = actionsSection
	)
	default Keybind removeKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "examineKey",
		name = "Examine",
		description = "Examine the Max cape; disabled by default",
		position = 12,
		section = actionsSection
	)
	default Keybind examineKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "destinationOverrides",
		name = "Nested action keys",
		description = "Comma-separated Name=Key overrides. Unlisted actions receive an automatic unique key.",
		position = 0,
		section = destinationSection
	)
	default String destinationOverrides()
	{
		return "Warrior's Guild=W, Fishing Guild=F, Crafting Guild=C, Farming Guild=A, "
			+ "Otto's Grotto=O, Feldip Hills=E, Black chinchompas=B, Hunter Guild=H, "
			+ "The Pandemonium=P, Home=M, Rimmington=R, Taverley=T, Pollnivneach=L, "
			+ "Hosidius=S, Aldarin=D, Rellekka=K, Brimhaven=I, Yanille=Y, Prifddinas=N";
	}
}
