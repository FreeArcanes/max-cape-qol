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
		description = "Choose one shortcut color or enable colors by menu",
		position = 0
	)
	String appearanceSection = "appearance";

	@ConfigSection(
		name = "Individual menu colors",
		description = "Colors used when individual colors are enabled",
		position = 1,
		closedByDefault = true
	)
	String individualColorsSection = "individualColors";

	@ConfigSection(
		name = "Inventory right-click menu",
		description = "Keys shown when the Max cape is in your inventory",
		position = 2
	)
	String inventorySection = "inventory";

	@ConfigSection(
		name = "Equipped right-click menu",
		description = "Keys shown when the Max cape is equipped",
		position = 3
	)
	String equippedSection = "equipped";

	@ConfigSection(
		name = "Submenu destinations",
		description = "Optional destination overrides; all other destinations receive automatic keys",
		position = 4,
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
		description = "Use a separate shortcut color for each Max cape menu",
		position = 1,
		section = appearanceSection
	)
	default boolean useIndividualColors()
	{
		return false;
	}

	@ConfigItem(
		keyName = "inventoryTeleportsColor",
		name = "Inventory: Teleports",
		description = "Color for Teleports and its destination shortcuts",
		position = 0,
		section = individualColorsSection
	)
	default Color inventoryTeleportsColor()
	{
		return new Color(0x4FC3F7);
	}

	@ConfigItem(
		keyName = "inventorySpellbookColor",
		name = "Inventory: Spellbook",
		description = "Color for Spellbook and its submenu shortcuts",
		position = 1,
		section = individualColorsSection
	)
	default Color inventorySpellbookColor()
	{
		return new Color(0xBA68C8);
	}

	@ConfigItem(
		keyName = "inventoryFeaturesColor",
		name = "Inventory: Features",
		description = "Color for Features and its submenu shortcuts",
		position = 2,
		section = individualColorsSection
	)
	default Color inventoryFeaturesColor()
	{
		return new Color(0xFFD54F);
	}

	@ConfigItem(
		keyName = "equippedHomeColor",
		name = "Equipped: Home",
		description = "Color for the equipped Home teleport shortcut",
		position = 3,
		section = individualColorsSection
	)
	default Color equippedHomeColor()
	{
		return new Color(0x81C784);
	}

	@ConfigItem(
		keyName = "equippedCraftingGuildColor",
		name = "Equipped: Crafting Guild",
		description = "Color for the equipped Crafting Guild teleport shortcut",
		position = 4,
		section = individualColorsSection
	)
	default Color equippedCraftingGuildColor()
	{
		return new Color(0xFFB74D);
	}

	@ConfigItem(
		keyName = "guildTeleportsColor",
		name = "Equipped: Guild Teleports",
		description = "Color for Guild Teleports and its destination shortcuts",
		position = 5,
		section = individualColorsSection
	)
	default Color guildTeleportsColor()
	{
		return new Color(0x4DD0E1);
	}

	@ConfigItem(
		keyName = "skillingAreasColor",
		name = "Equipped: Skilling Areas",
		description = "Color for Skilling Areas and its destination shortcuts",
		position = 6,
		section = individualColorsSection
	)
	default Color skillingAreasColor()
	{
		return new Color(0xAED581);
	}

	@ConfigItem(
		keyName = "pohPortalsColor",
		name = "Equipped: POH Portals",
		description = "Color for POH Portals and its destination shortcuts",
		position = 7,
		section = individualColorsSection
	)
	default Color pohPortalsColor()
	{
		return new Color(0xFF8A65);
	}

	@ConfigItem(
		keyName = "equippedSpellbookColor",
		name = "Equipped: Spellbook",
		description = "Color for the equipped Spellbook menu and its shortcuts",
		position = 8,
		section = individualColorsSection
	)
	default Color equippedSpellbookColor()
	{
		return new Color(0x9575CD);
	}

	@ConfigItem(
		keyName = "equippedFeaturesColor",
		name = "Equipped: Features",
		description = "Color for the equipped Features menu and its shortcuts",
		position = 9,
		section = individualColorsSection
	)
	default Color equippedFeaturesColor()
	{
		return new Color(0xFFF176);
	}

	@ConfigItem(
		keyName = "teleportsKey",
		name = "Teleports",
		description = "Open Teleports from the inventory Max cape menu",
		position = 0,
		section = inventorySection
	)
	default Keybind teleportsKey()
	{
		return new Keybind(KeyEvent.VK_1, 0);
	}

	@ConfigItem(
		keyName = "spellbookKey",
		name = "Spellbook",
		description = "Open Spellbook from the inventory Max cape menu",
		position = 1,
		section = inventorySection
	)
	default Keybind spellbookKey()
	{
		return new Keybind(KeyEvent.VK_2, 0);
	}

	@ConfigItem(
		keyName = "featuresKey",
		name = "Features",
		description = "Open Features from the inventory Max cape menu",
		position = 2,
		section = inventorySection
	)
	default Keybind featuresKey()
	{
		return new Keybind(KeyEvent.VK_3, 0);
	}

	@ConfigItem(
		keyName = "inventoryWearKey",
		name = "Wear",
		description = "Wear the inventory Max cape; disabled by default",
		position = 3,
		section = inventorySection
	)
	default Keybind inventoryWearKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "inventoryUseKey",
		name = "Use",
		description = "Select Use on the inventory Max cape; disabled by default",
		position = 4,
		section = inventorySection
	)
	default Keybind inventoryUseKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "inventoryDropKey",
		name = "Drop",
		description = "Drop the inventory Max cape; disabled by default",
		position = 5,
		section = inventorySection
	)
	default Keybind inventoryDropKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "inventoryExamineKey",
		name = "Examine",
		description = "Examine the inventory Max cape; disabled by default",
		position = 6,
		section = inventorySection
	)
	default Keybind inventoryExamineKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "equippedHomeKey",
		name = "Home",
		description = "Use the equipped Max cape Home teleport",
		position = 0,
		section = equippedSection
	)
	default Keybind equippedHomeKey()
	{
		return new Keybind(KeyEvent.VK_1, 0);
	}

	@ConfigItem(
		keyName = "equippedCraftingGuildKey",
		name = "Crafting Guild",
		description = "Use the equipped Max cape Crafting Guild teleport",
		position = 1,
		section = equippedSection
	)
	default Keybind equippedCraftingGuildKey()
	{
		return new Keybind(KeyEvent.VK_2, 0);
	}

	@ConfigItem(
		keyName = "guildTeleportsKey",
		name = "Guild Teleports",
		description = "Open Guild Teleports from the equipped Max cape menu",
		position = 2,
		section = equippedSection
	)
	default Keybind guildTeleportsKey()
	{
		return new Keybind(KeyEvent.VK_3, 0);
	}

	@ConfigItem(
		keyName = "skillingAreasKey",
		name = "Skilling Areas",
		description = "Open Skilling Areas from the equipped Max cape menu",
		position = 3,
		section = equippedSection
	)
	default Keybind skillingAreasKey()
	{
		return new Keybind(KeyEvent.VK_4, 0);
	}

	@ConfigItem(
		keyName = "pohPortalsKey",
		name = "POH Portals",
		description = "Open POH Portals from the equipped Max cape menu",
		position = 4,
		section = equippedSection
	)
	default Keybind pohPortalsKey()
	{
		return new Keybind(KeyEvent.VK_5, 0);
	}

	@ConfigItem(
		keyName = "equippedSpellbookKey",
		name = "Spellbook",
		description = "Open Spellbook from the equipped Max cape menu",
		position = 5,
		section = equippedSection
	)
	default Keybind equippedSpellbookKey()
	{
		return new Keybind(KeyEvent.VK_6, 0);
	}

	@ConfigItem(
		keyName = "equippedFeaturesKey",
		name = "Features",
		description = "Open Features from the equipped Max cape menu",
		position = 6,
		section = equippedSection
	)
	default Keybind equippedFeaturesKey()
	{
		return new Keybind(KeyEvent.VK_7, 0);
	}

	@ConfigItem(
		keyName = "equippedRemoveKey",
		name = "Remove",
		description = "Remove the equipped Max cape; disabled by default",
		position = 7,
		section = equippedSection
	)
	default Keybind equippedRemoveKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "equippedExamineKey",
		name = "Examine",
		description = "Examine the equipped Max cape; disabled by default",
		position = 8,
		section = equippedSection
	)
	default Keybind equippedExamineKey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "destinationOverrides",
		name = "Destination keys",
		description = "Comma-separated Name=Key overrides. Unlisted entries receive an automatic unique key.",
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
