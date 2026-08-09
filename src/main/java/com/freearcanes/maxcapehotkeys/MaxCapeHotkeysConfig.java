package com.freearcanes.maxcapehotkeys;

import java.awt.Color;
import java.awt.event.KeyEvent;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;

@ConfigGroup(MaxCapeHotkeysConfig.GROUP)
public interface MaxCapeHotkeysConfig extends Config
{
	String GROUP = "maxcapehotkeys";

	@ConfigSection(
		name = "Menu appearance",
		description = "Configure Max cape menu transparency and shortcut colors",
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
		description = "Keys for teleport destinations, spellbooks, and cape features",
		position = 3,
		closedByDefault = true
	)
	String destinationSection = "destinations";

	@ConfigSection(
		name = "Share nested keys",
		description = "Copy, paste, import, or export a nested-key layout",
		position = 4,
		closedByDefault = true
	)
	String sharingSection = "sharing";

	@Range(
		min = 0,
		max = 90
	)
	@ConfigItem(
		keyName = "menuTransparency",
		name = "Menu transparency",
		description = "Transparency of Max cape menus: 0% is solid and 90% is nearly transparent",
		position = 0,
		section = appearanceSection
	)
	default int menuTransparency()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "shortcutColor",
		name = "Shortcut color",
		description = "Color used for every shortcut when individual colors are disabled",
		position = 1,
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
		position = 2,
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

	@ConfigItem(keyName = "warriorsGuildKey", name = "Warrior's Guild", description = "Warrior's Guild teleport", position = 0, section = destinationSection)
	default Keybind warriorsGuildKey() { return new Keybind(KeyEvent.VK_W, 0); }

	@ConfigItem(keyName = "fishingGuildKey", name = "Fishing Guild", description = "Fishing Guild teleport", position = 1, section = destinationSection)
	default Keybind fishingGuildKey() { return new Keybind(KeyEvent.VK_F, 0); }

	@ConfigItem(keyName = "farmingGuildKey", name = "Farming Guild", description = "Farming Guild teleport", position = 2, section = destinationSection)
	default Keybind farmingGuildKey() { return new Keybind(KeyEvent.VK_A, 0); }

	@ConfigItem(keyName = "ottosGrottoKey", name = "Otto's Grotto", description = "Otto's Grotto teleport", position = 3, section = destinationSection)
	default Keybind ottosGrottoKey() { return new Keybind(KeyEvent.VK_O, 0); }

	@ConfigItem(keyName = "feldipHillsKey", name = "Feldip Hills", description = "Feldip Hills teleport", position = 4, section = destinationSection)
	default Keybind feldipHillsKey() { return new Keybind(KeyEvent.VK_E, 0); }

	@ConfigItem(keyName = "blackChinchompasKey", name = "Black chinchompas", description = "Black chinchompas teleport", position = 5, section = destinationSection)
	default Keybind blackChinchompasKey() { return new Keybind(KeyEvent.VK_B, 0); }

	@ConfigItem(keyName = "hunterGuildKey", name = "Hunter Guild", description = "Hunter Guild teleport", position = 6, section = destinationSection)
	default Keybind hunterGuildKey() { return new Keybind(KeyEvent.VK_H, 0); }

	@ConfigItem(keyName = "pandemoniumKey", name = "The Pandemonium", description = "The Pandemonium teleport", position = 7, section = destinationSection)
	default Keybind pandemoniumKey() { return new Keybind(KeyEvent.VK_P, 0); }

	@ConfigItem(keyName = "rimmingtonKey", name = "Rimmington", description = "Rimmington POH portal", position = 8, section = destinationSection)
	default Keybind rimmingtonKey() { return new Keybind(KeyEvent.VK_R, 0); }

	@ConfigItem(keyName = "taverleyKey", name = "Taverley", description = "Taverley POH portal", position = 9, section = destinationSection)
	default Keybind taverleyKey() { return new Keybind(KeyEvent.VK_T, 0); }

	@ConfigItem(keyName = "pollnivneachKey", name = "Pollnivneach", description = "Pollnivneach POH portal", position = 10, section = destinationSection)
	default Keybind pollnivneachKey() { return new Keybind(KeyEvent.VK_L, 0); }

	@ConfigItem(keyName = "hosidiusKey", name = "Hosidius", description = "Hosidius POH portal", position = 11, section = destinationSection)
	default Keybind hosidiusKey() { return new Keybind(KeyEvent.VK_S, 0); }

	@ConfigItem(keyName = "aldarinKey", name = "Aldarin", description = "Aldarin POH portal", position = 12, section = destinationSection)
	default Keybind aldarinKey() { return new Keybind(KeyEvent.VK_D, 0); }

	@ConfigItem(keyName = "rellekkaKey", name = "Rellekka", description = "Rellekka POH portal", position = 13, section = destinationSection)
	default Keybind rellekkaKey() { return new Keybind(KeyEvent.VK_K, 0); }

	@ConfigItem(keyName = "brimhavenKey", name = "Brimhaven", description = "Brimhaven POH portal", position = 14, section = destinationSection)
	default Keybind brimhavenKey() { return new Keybind(KeyEvent.VK_I, 0); }

	@ConfigItem(keyName = "yanilleKey", name = "Yanille", description = "Yanille POH portal", position = 15, section = destinationSection)
	default Keybind yanilleKey() { return new Keybind(KeyEvent.VK_Y, 0); }

	@ConfigItem(keyName = "prifddinasKey", name = "Prifddinas", description = "Prifddinas POH portal", position = 16, section = destinationSection)
	default Keybind prifddinasKey() { return new Keybind(KeyEvent.VK_N, 0); }

	@ConfigItem(keyName = "magicCapeKey", name = "Magic cape", description = "Open the Magic cape spellbook choices", position = 17, section = destinationSection)
	default Keybind magicCapeKey() { return new Keybind(KeyEvent.VK_M, 0); }

	@ConfigItem(keyName = "standardSpellbookKey", name = "Standard spellbook", description = "Magic cape Standard spellbook swap", position = 18, section = destinationSection)
	default Keybind standardSpellbookKey() { return new Keybind(KeyEvent.VK_S, 0); }

	@ConfigItem(keyName = "ancientSpellbookKey", name = "Ancient Magicks", description = "Magic cape Ancient Magicks swap", position = 19, section = destinationSection)
	default Keybind ancientSpellbookKey() { return new Keybind(KeyEvent.VK_A, 0); }

	@ConfigItem(keyName = "lunarSpellbookKey", name = "Lunar spellbook", description = "Magic cape Lunar spellbook swap", position = 20, section = destinationSection)
	default Keybind lunarSpellbookKey() { return new Keybind(KeyEvent.VK_L, 0); }

	@ConfigItem(keyName = "arceuusSpellbookKey", name = "Arceuus spellbook", description = "Magic cape Arceuus spellbook swap", position = 21, section = destinationSection)
	default Keybind arceuusSpellbookKey() { return new Keybind(KeyEvent.VK_R, 0); }

	@ConfigItem(keyName = "teleportBoatKey", name = "Teleport Boat", description = "Teleport Boat feature", position = 22, section = destinationSection)
	default Keybind teleportBoatKey() { return new Keybind(KeyEvent.VK_T, 0); }

	@ConfigItem(keyName = "renameBoatKey", name = "Rename Boat", description = "Rename Boat feature", position = 23, section = destinationSection)
	default Keybind renameBoatKey() { return new Keybind(KeyEvent.VK_R, 0); }

	@ConfigItem(keyName = "boatKey", name = "Boat", description = "Open the Max cape Boat choices", position = 24, section = destinationSection)
	default Keybind boatKey() { return new Keybind(KeyEvent.VK_V, 0); }

	@ConfigItem(keyName = "searchKey", name = "Search", description = "Search the Max cape for its stored tools", position = 25, section = destinationSection)
	default Keybind searchKey() { return new Keybind(KeyEvent.VK_S, 0); }

	@ConfigItem(keyName = "ringOfLifeKey", name = "Ring of Life", description = "Toggle the Max cape Ring of Life feature", position = 26, section = destinationSection)
	default Keybind ringOfLifeKey() { return new Keybind(KeyEvent.VK_O, 0); }

	@ConfigItem(keyName = "communeKey", name = "Commune", description = "Use the Max cape Commune feature", position = 27, section = destinationSection)
	default Keybind communeKey() { return new Keybind(KeyEvent.VK_C, 0); }

	@ConfigItem(keyName = "staminaBoostKey", name = "Stamina Boost", description = "Use the Max cape Stamina Boost feature", position = 28, section = destinationSection)
	default Keybind staminaBoostKey() { return new Keybind(KeyEvent.VK_B, 0); }

	@ConfigItem(keyName = "checkKey", name = "Check", description = "Check the relevant Max cape feature", position = 29, section = destinationSection)
	default Keybind checkKey() { return new Keybind(KeyEvent.VK_C, 0); }

	@ConfigItem(
		keyName = "nestedKeyPreset",
		name = "Nested-key preset",
		description = "Paste a shared Name=Key layout here, or export your current layout to copy it",
		position = 0,
		section = sharingSection
	)
	default String nestedKeyPreset()
	{
		return "Home=M, Crafting Guild=C, Warrior's Guild=W, Fishing Guild=F, Farming Guild=A, Hunter Guild=H";
	}

	@ConfigItem(
		keyName = "applyNestedKeyPreset",
		name = "Apply pasted preset",
		description = "Turn on once to import the pasted nested-key preset",
		position = 1,
		section = sharingSection
	)
	default boolean applyNestedKeyPreset() { return false; }

	@ConfigItem(
		keyName = "exportNestedKeyPreset",
		name = "Export current keys",
		description = "Turn on once to replace the preset text with your current nested keys",
		position = 2,
		section = sharingSection
	)
	default boolean exportNestedKeyPreset() { return false; }
}
