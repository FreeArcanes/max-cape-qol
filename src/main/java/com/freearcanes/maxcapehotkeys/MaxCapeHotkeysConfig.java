package com.freearcanes.maxcapehotkeys;

import java.awt.event.KeyEvent;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Keybind;

@ConfigGroup(MaxCapeHotkeysConfig.GROUP)
public interface MaxCapeHotkeysConfig extends Config
{
	String GROUP = "maxcapehotkeys";

	@ConfigItem(
		keyName = "teleportsKey",
		name = "Teleports category",
		description = "Key used to open the Max cape Teleports submenu",
		position = 0
	)
	default Keybind teleportsKey()
	{
		return new Keybind(KeyEvent.VK_1, 0);
	}

	@ConfigItem(
		keyName = "spellbookKey",
		name = "Spellbook category",
		description = "Key used to open the Max cape Spellbook submenu",
		position = 1
	)
	default Keybind spellbookKey()
	{
		return new Keybind(KeyEvent.VK_2, 0);
	}

	@ConfigItem(
		keyName = "featuresKey",
		name = "Features category",
		description = "Key used to open the Max cape Features submenu",
		position = 2
	)
	default Keybind featuresKey()
	{
		return new Keybind(KeyEvent.VK_3, 0);
	}

	@ConfigItem(
		keyName = "destinationOverrides",
		name = "Shortcut overrides",
		description = "Comma-separated Name=Key overrides. Unlisted entries receive an automatic unique key.",
		position = 3
	)
	default String destinationOverrides()
	{
		return "Warrior's Guild=W, Fishing Guild=F, Crafting Guild=C, Farming Guild=A, "
			+ "Otto's Grotto=O, Feldip Hills=E, Black chinchompas=B, Hunter Guild=H, "
			+ "The Pandemonium=P, Home=M, Rimmington=R, Taverley=T, Pollnivneach=L, "
			+ "Hosidius=S, Aldarin=D, Rellekka=K, Brimhaven=I, Yanille=Y, Prifddinas=N";
	}
}
