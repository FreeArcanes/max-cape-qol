package com.freearcanes.maxcapehotkeys;

import java.awt.Color;
import java.awt.event.KeyEvent;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.api.Client;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Point;
import net.runelite.api.events.BeforeMenuRender;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.ItemID;
import net.runelite.client.RuneLite;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.externalplugins.ExternalPluginManager;
import net.runelite.client.input.KeyManager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MaxCapeHotkeysPluginTest
{
	private MaxCapeHotkeysPlugin plugin;
	private Client client;
	private Menu rootMenu;
	private ConfigManager configManager;

	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(MaxCapeHotkeysPlugin.class);
		RuneLite.main(args);
	}

	@Before
	public void setUp()
	{
		plugin = new MaxCapeHotkeysPlugin();
		client = mock(Client.class);
		rootMenu = mock(Menu.class);
		configManager = mock(ConfigManager.class);
		ClientThread clientThread = mock(ClientThread.class);
		MaxCapeHotkeysConfig config = mock(MaxCapeHotkeysConfig.class);

		plugin.client = client;
		plugin.clientThread = clientThread;
		plugin.keyManager = mock(KeyManager.class);
		plugin.config = config;
		plugin.configManager = configManager;

		when(client.getMenu()).thenReturn(rootMenu);
		when(client.isMenuOpen()).thenReturn(true);
		when(rootMenu.createMenuEntry(anyInt())).thenAnswer(ignored ->
			entry("", "", -1, MenuAction.UNKNOWN, null));
		when(config.teleportsKey()).thenReturn(new Keybind(KeyEvent.VK_1, 0));
		when(config.shortcutColor()).thenReturn(new Color(0x66D9EF));
		when(config.menuTransparency()).thenReturn(0);
		when(config.useIndividualColors()).thenReturn(false);
		when(config.spellbookKey()).thenReturn(new Keybind(KeyEvent.VK_2, 0));
		when(config.featuresKey()).thenReturn(new Keybind(KeyEvent.VK_3, 0));
		when(config.homeKey()).thenReturn(new Keybind(KeyEvent.VK_M, 0));
		when(config.craftingGuildKey()).thenReturn(new Keybind(KeyEvent.VK_C, 0));
		when(config.guildTeleportsKey()).thenReturn(new Keybind(KeyEvent.VK_G, 0));
		when(config.skillingAreasKey()).thenReturn(new Keybind(KeyEvent.VK_4, 0));
		when(config.pohPortalsKey()).thenReturn(new Keybind(KeyEvent.VK_5, 0));
		when(config.hunterGuildKey()).thenReturn(new Keybind(KeyEvent.VK_H, 0));
		when(config.warriorsGuildKey()).thenReturn(new Keybind(KeyEvent.VK_W, 0));
		when(config.magicCapeKey()).thenReturn(new Keybind(KeyEvent.VK_M, 0));
		when(config.standardSpellbookKey()).thenReturn(new Keybind(KeyEvent.VK_S, 0));
		doAnswer(invocation ->
		{
			invocation.<Runnable>getArgument(0).run();
			return null;
		}).when(clientThread).invokeLater(any(Runnable.class));
	}

	@Test
	public void longInventorySubmenuIsPaginatedWithoutDisablingHiddenHotkeys()
	{
		MenuEntry[] destinations = new MenuEntry[20];
		for (int index = 0; index < destinations.length; index++)
		{
			destinations[index] = entry("Destination " + index, "", -1,
				MenuAction.CC_OP, null);
		}
		Menu submenu = mock(Menu.class);
		when(submenu.getMenuEntries()).thenReturn(destinations);
		MenuEntry teleports = entry("Teleports", "Max cape", ItemID.MAX_CAPE,
			MenuAction.CC_OP, submenu);
		MenuEntry cancel = entry("Cancel", "", -1, MenuAction.CANCEL, null);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {cancel, teleports});

		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));

		ArgumentCaptor<MenuEntry[]> visible = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(visible.capture());
		MenuEntry[] firstPage = visible.getValue();
		assertTrue(firstPage.length <= 14);
		assertTrue(java.util.Arrays.stream(firstPage)
			.anyMatch(entry -> entry.getOption().contains("Next page")));

		plugin.keyPressed(key(KeyEvent.VK_PAGE_DOWN, KeyEvent.CHAR_UNDEFINED));
		ArgumentCaptor<MenuEntry[]> afterPaging = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(afterPaging.capture());
		MenuEntry[] secondPage = afterPaging.getValue();
		assertTrue(secondPage.length <= 14);
		assertTrue(java.util.Arrays.stream(secondPage)
			.anyMatch(entry -> entry.getOption().contains("Previous page")));
	}

	@Test
	public void configuredTransparencyRendersOnlyTheActiveCapeMenuWithAlpha()
	{
		when(plugin.config.menuTransparency()).thenReturn(50);
		Menu submenu = mock(Menu.class);
		when(submenu.getMenuEntries()).thenReturn(new MenuEntry[0]);
		MenuEntry teleports = entry("Teleports", "Max cape", ItemID.MAX_CAPE,
			MenuAction.CC_OP, submenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		plugin.onMenuOpened(opened);

		BeforeMenuRender render = new BeforeMenuRender();
		plugin.onBeforeMenuRender(render);

		verify(client).drawOriginalMenu(128);
		assertTrue(render.isConsumed());
	}

	@Test
	public void wearUseDropAndExamineRemainPlainGameActions()
	{
		Menu submenu = mock(Menu.class);
		when(submenu.getMenuEntries()).thenReturn(new MenuEntry[0]);
		MenuEntry teleports = entry("Teleports", "Max cape", ItemID.MAX_CAPE,
			MenuAction.CC_OP, submenu);
		MenuEntry wear = entry("Wear", "Max cape", ItemID.MAX_CAPE,
			MenuAction.ITEM_SECOND_OPTION, null);
		MenuEntry use = entry("Use", "Max cape", ItemID.MAX_CAPE,
			MenuAction.ITEM_USE, null);
		MenuEntry drop = entry("Drop", "Max cape", ItemID.MAX_CAPE,
			MenuAction.ITEM_FIFTH_OPTION, null);
		MenuEntry examine = entry("Examine", "Max cape", ItemID.MAX_CAPE,
			MenuAction.EXAMINE_ITEM, null);
		MenuEntry[] entries = {examine, drop, use, wear, teleports};
		when(rootMenu.getMenuEntries()).thenReturn(entries);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(entries);

		plugin.onMenuOpened(opened);

		assertTrue(teleports.getOption().contains("[1]"));
		assertFalse(wear.getOption().contains("["));
		assertFalse(use.getOption().contains("["));
		assertFalse(drop.getOption().contains("["));
		assertFalse(examine.getOption().contains("["));
		plugin.keyPressed(key(KeyEvent.VK_W, 'w'));
		plugin.keyPressed(key(KeyEvent.VK_U, 'u'));
		plugin.keyPressed(key(KeyEvent.VK_D, 'd'));
		plugin.keyPressed(key(KeyEvent.VK_E, 'e'));
		verify(client, never()).menuAction(anyInt(), anyInt(), any(MenuAction.class),
			anyInt(), anyInt(), anyString(), anyString());
	}

	@Test
	public void dedicatedNestedKeyOverridesAutomaticShortcut()
	{
		when(plugin.config.hunterGuildKey()).thenReturn(new Keybind(KeyEvent.VK_J, 0));
		MenuEntry hunter = entry("Hunter Guild", "", -1, MenuAction.CC_OP, null);
		when(hunter.getParam0()).thenReturn(7);
		when(hunter.getParam1()).thenReturn(1357);
		when(hunter.getIdentifier()).thenReturn(13);
		Menu submenu = mock(Menu.class);
		when(submenu.getMenuEntries()).thenReturn(new MenuEntry[] {hunter});
		MenuEntry teleports = entry("Teleports", "Max cape", ItemID.MAX_CAPE,
			MenuAction.CC_OP, submenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});

		plugin.onMenuOpened(opened);
		assertTrue(hunter.getOption().contains("[J]"));
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));
		plugin.keyPressed(key(KeyEvent.VK_J, 'j'));
		verify(client).menuAction(7, 1357, MenuAction.CC_OP, 13, -1,
			"Hunter Guild", "");
	}

	@Test
	public void sharedHomeKeyWinsCollisionAndNestedActionGetsFallback()
	{
		when(plugin.config.homeKey()).thenReturn(new Keybind(KeyEvent.VK_H, 0));
		when(plugin.config.hunterGuildKey()).thenReturn(new Keybind(KeyEvent.VK_H, 0));
		MenuEntry home = entry("Home", "", -1, MenuAction.CC_OP, null);
		when(home.getParam0()).thenReturn(9);
		when(home.getParam1()).thenReturn(8642);
		when(home.getIdentifier()).thenReturn(14);
		MenuEntry hunter = entry("Hunter Guild", "", -1, MenuAction.CC_OP, null);
		Menu submenu = mock(Menu.class);
		when(submenu.getMenuEntries()).thenReturn(new MenuEntry[] {home, hunter});
		MenuEntry teleports = entry("Teleports", "Max cape", ItemID.MAX_CAPE,
			MenuAction.CC_OP, submenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});

		plugin.onMenuOpened(opened);
		assertTrue(home.getOption().contains("[H]"));
		assertTrue(hunter.getOption().contains("[G]"));
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));
		plugin.keyPressed(key(KeyEvent.VK_H, 'h'));
		verify(client).menuAction(9, 8642, MenuAction.CC_OP, 14, -1, "Home", "");
	}

	@Test
	public void pastedPresetUpdatesDedicatedActionSettings()
	{
		when(plugin.config.nestedKeyPreset())
			.thenReturn("Home=H, Hunter Guild=J, Standard spellbook=Ctrl+S");
		ConfigChanged changed = new ConfigChanged();
		changed.setGroup(MaxCapeHotkeysConfig.GROUP);
		changed.setKey("applyNestedKeyPreset");
		changed.setNewValue("true");

		plugin.onConfigChanged(changed);

		verify(configManager).setConfiguration(MaxCapeHotkeysConfig.GROUP,
			"homeKey", new Keybind(KeyEvent.VK_H, 0));
		verify(configManager).setConfiguration(MaxCapeHotkeysConfig.GROUP,
			"hunterGuildKey", new Keybind(KeyEvent.VK_J, 0));
		verify(configManager).setConfiguration(MaxCapeHotkeysConfig.GROUP,
			"standardSpellbookKey", new Keybind(KeyEvent.VK_S, java.awt.event.InputEvent.CTRL_DOWN_MASK));
		verify(configManager).setConfiguration(MaxCapeHotkeysConfig.GROUP,
			"applyNestedKeyPreset", false);
	}

	@Test
	public void exportCreatesCopyablePresetText()
	{
		ConfigChanged changed = new ConfigChanged();
		changed.setGroup(MaxCapeHotkeysConfig.GROUP);
		changed.setKey("exportNestedKeyPreset");
		changed.setNewValue("true");

		plugin.onConfigChanged(changed);

		ArgumentCaptor<String> exported = ArgumentCaptor.forClass(String.class);
		verify(configManager).setConfiguration(
			org.mockito.ArgumentMatchers.eq(MaxCapeHotkeysConfig.GROUP),
			org.mockito.ArgumentMatchers.eq("nestedKeyPreset"), exported.capture());
		assertTrue(exported.getValue().contains("Home=M"));
		assertTrue(exported.getValue().contains("Hunter Guild=H"));
	}

	@Test
	public void individualMenuColorAppliesToRootAndDestinations()
	{
		when(plugin.config.useIndividualColors()).thenReturn(true);
		when(plugin.config.teleportsColor()).thenReturn(new Color(0x123456));

		MenuEntry hunter = entry("Hunter Guild", "", -1, MenuAction.CC_OP, null);
		Menu teleportSubmenu = mock(Menu.class);
		when(teleportSubmenu.getMenuEntries()).thenReturn(new MenuEntry[] {hunter});
		MenuEntry teleports = entry("Teleports", "Max cape", ItemID.MAX_CAPE,
			MenuAction.CC_OP, teleportSubmenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});

		plugin.onMenuOpened(opened);
		assertTrue(teleports.getOption().contains("<col=123456>"));

		plugin.keyPressed(key(KeyEvent.VK_1, '1'));
		ArgumentCaptor<MenuEntry[]> visible = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(visible.capture());
		assertTrue(java.util.Arrays.stream(visible.getValue())
			.anyMatch(entry -> entry.getOption().contains("<col=123456>")
				&& entry.getOption().contains("Hunter Guild")));
	}

	@Test
	public void nestedFeatureMenuCanActivateMagicCapeSpellbookChoice()
	{
		MenuEntry standard = entry("Standard spellbook", "", -1, MenuAction.CC_OP, null);
		when(standard.getParam0()).thenReturn(8);
		when(standard.getParam1()).thenReturn(9876);
		when(standard.getIdentifier()).thenReturn(12);

		Menu magicSubmenu = mock(Menu.class);
		when(magicSubmenu.getMenuEntries()).thenReturn(new MenuEntry[] {standard});
		MenuEntry magicCape = entry("Magic cape", "", -1, MenuAction.CC_OP, magicSubmenu);
		Menu featuresSubmenu = mock(Menu.class);
		when(featuresSubmenu.getMenuEntries()).thenReturn(new MenuEntry[] {magicCape});
		MenuEntry features = entry("Features", "Max cape", ItemID.MAX_CAPE,
			MenuAction.CC_OP, featuresSubmenu);
		MenuEntry wear = entry("Wear", "Max cape", ItemID.MAX_CAPE,
			MenuAction.ITEM_SECOND_OPTION, null);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {features, wear});

		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_3, '3'));
		plugin.keyPressed(key(KeyEvent.VK_M, 'm'));

		ArgumentCaptor<MenuEntry[]> visible = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(visible.capture());
		assertTrue(java.util.Arrays.stream(visible.getValue())
			.anyMatch(entry -> entry.getOption().contains("Standard spellbook")));

		plugin.keyPressed(key(KeyEvent.VK_S, 's'));
		verify(client).menuAction(8, 9876, MenuAction.CC_OP, 12, -1,
			"Standard spellbook", "");
	}

	@Test
	public void equippedDirectAndSubmenuActionsUseTheirOwnKeys()
	{
		ItemContainer equipment = mock(ItemContainer.class);
		Item equippedCape = new Item(ItemID.MAX_CAPE, 1);
		when(client.getItemContainer(InventoryID.EQUIPMENT)).thenReturn(equipment);
		when(equipment.getItem(1)).thenReturn(equippedCape);

		MenuEntry warrior = entry("Warrior's Guild", "", -1, MenuAction.CC_OP, null);
		when(warrior.getParam0()).thenReturn(6);
		when(warrior.getParam1()).thenReturn(4321);
		when(warrior.getIdentifier()).thenReturn(9);

		Menu guildSubmenu = mock(Menu.class);
		when(guildSubmenu.getMenuEntries()).thenReturn(new MenuEntry[] {warrior});
		MenuEntry guildTeleports = entry("Guild Teleports", "", -1,
			MenuAction.CC_OP, guildSubmenu);
		MenuEntry home = entry("Home", "", -1,
			MenuAction.CC_OP, null);
		when(home.getParam0()).thenReturn(1);
		when(home.getParam1()).thenReturn(2222);
		when(home.getIdentifier()).thenReturn(3);
		MenuEntry remove = entry("Remove", "", -1, MenuAction.CC_OP, null);
		MenuEntry cancel = entry("Cancel", "", -1, MenuAction.CANCEL, null);

		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {cancel, remove, guildTeleports, home});
		plugin.onMenuOpened(opened);

		assertTrue(home.getOption().contains("[M]"));
		assertTrue(guildTeleports.getOption().contains("[G]"));
		assertFalse(remove.getOption().contains("["));

		plugin.keyPressed(key(KeyEvent.VK_G, 'g'));
		ArgumentCaptor<MenuEntry[]> visible = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(visible.capture());
		assertTrue(java.util.Arrays.stream(visible.getValue())
			.anyMatch(entry -> entry.getOption().contains("Warrior's Guild")));

		plugin.keyPressed(key(KeyEvent.VK_0, '0'));
		plugin.keyPressed(key(KeyEvent.VK_M, 'm'));
		verify(client).menuAction(1, 2222, MenuAction.CC_OP, 3, -1,
			"Home", "");
	}

	@Test
	public void homeUsesTheSameConfiguredKeyInsideInventoryTeleports()
	{
		MenuEntry home = entry("Home", "", -1, MenuAction.CC_OP, null);
		when(home.getParam0()).thenReturn(2);
		when(home.getParam1()).thenReturn(3333);
		when(home.getIdentifier()).thenReturn(4);

		Menu teleportsSubmenu = mock(Menu.class);
		when(teleportsSubmenu.getMenuEntries()).thenReturn(new MenuEntry[] {home});
		MenuEntry teleports = entry("Teleports", "Max cape", ItemID.MAX_CAPE,
			MenuAction.CC_OP, teleportsSubmenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});

		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));

		ArgumentCaptor<MenuEntry[]> visible = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(visible.capture());
		assertTrue(java.util.Arrays.stream(visible.getValue())
			.anyMatch(entry -> entry.getOption().contains("[M]")
				&& entry.getOption().contains("Home")));

		plugin.keyPressed(key(KeyEvent.VK_M, 'm'));
		verify(client).menuAction(2, 3333, MenuAction.CC_OP, 4, -1, "Home", "");
	}

	@Test
	public void oneThenHOpensTeleportsAndActivatesHunterGuild()
	{
		MenuEntry hunter = entry("Hunter Guild", "", -1, MenuAction.CC_OP, null);
		when(hunter.getParam0()).thenReturn(4);
		when(hunter.getParam1()).thenReturn(1234);
		when(hunter.getIdentifier()).thenReturn(7);

		Menu teleportSubmenu = mock(Menu.class);
		when(teleportSubmenu.getMenuEntries()).thenReturn(new MenuEntry[] {hunter});
		MenuEntry teleports = entry("Teleports", "Max cape", ItemID.MAX_CAPE,
			MenuAction.CC_OP, teleportSubmenu);
		MenuEntry cancel = entry("Cancel", "", -1, MenuAction.CANCEL, null);

		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {cancel, teleports});
		plugin.onMenuOpened(opened);
		assertTrue(teleports.getOption().contains("[1]"));

		plugin.keyPressed(key(KeyEvent.VK_1, '1'));
		assertTrue("Native hover submenus should display the same shortcut",
			hunter.getOption().contains("[H]"));

		ArgumentCaptor<MenuEntry[]> visible = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(visible.capture());
		assertTrue(java.util.Arrays.stream(visible.getValue())
			.anyMatch(entry -> entry.getOption().contains("[H]")
				&& entry.getOption().contains("Hunter Guild")));

		KeyEvent typedOne = keyTyped('1');
		plugin.keyTyped(typedOne);
		verify(typedOne).consume();

		plugin.keyPressed(key(KeyEvent.VK_H, 'h'));
		KeyEvent typedH = keyTyped('h');
		plugin.keyTyped(typedH);
		verify(typedH).consume();
		verify(client).menuAction(4, 1234, MenuAction.CC_OP, 7, -1,
			"Hunter Guild", "");
	}

	@Test
	public void hoveringTeleportsActivatesDestinationWithoutInitialCategoryKey()
	{
		MenuEntry hunter = entry("Hunter Guild", "", -1, MenuAction.CC_OP, null);
		when(hunter.getParam0()).thenReturn(5);
		when(hunter.getParam1()).thenReturn(2468);
		when(hunter.getIdentifier()).thenReturn(11);
		Menu teleportSubmenu = mock(Menu.class);
		when(teleportSubmenu.getMenuEntries()).thenReturn(new MenuEntry[] {hunter});
		MenuEntry teleports = entry("Teleports", "Max cape", ItemID.MAX_CAPE,
			MenuAction.CC_OP, teleportSubmenu);
		MenuEntry cancel = entry("Cancel", "", -1, MenuAction.CANCEL, null);
		MenuEntry[] rootEntries = {cancel, teleports};

		when(rootMenu.getMenuEntries()).thenReturn(rootEntries);
		when(rootMenu.getMenuX()).thenReturn(100);
		when(rootMenu.getMenuY()).thenReturn(100);
		when(rootMenu.getMenuWidth()).thenReturn(200);
		when(rootMenu.getMenuHeight()).thenReturn(49);
		when(client.getMouseCanvasPosition()).thenReturn(new Point(110, 126));

		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(rootEntries);
		plugin.onMenuOpened(opened);
		assertTrue(hunter.getOption().contains("[H]"));

		plugin.keyPressed(key(KeyEvent.VK_H, 'h'));
		verify(client).menuAction(5, 2468, MenuAction.CC_OP, 11, -1,
			"Hunter Guild", "");
	}

	@Test
	public void otherCapeVariantsDoNotCaptureKeys()
	{
		Menu submenu = mock(Menu.class);
		when(submenu.getMenuEntries()).thenReturn(new MenuEntry[0]);
		MenuEntry teleports = entry("Teleports", "Fire max cape", ItemID.FIRE_MAX_CAPE,
			MenuAction.CC_OP, submenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});

		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));

		verify(rootMenu, never()).setMenuEntries(any(MenuEntry[].class));
		verify(client, never()).menuAction(anyInt(), anyInt(), any(MenuAction.class),
			anyInt(), anyInt(), anyString(), anyString());
	}

	private KeyEvent key(int keyCode, char keyChar)
	{
		KeyEvent event = mock(KeyEvent.class);
		when(event.getID()).thenReturn(KeyEvent.KEY_PRESSED);
		when(event.getKeyCode()).thenReturn(keyCode);
		when(event.getExtendedKeyCode()).thenReturn(keyCode);
		when(event.getKeyChar()).thenReturn(keyChar);
		when(event.getModifiersEx()).thenReturn(0);
		return event;
	}

	private KeyEvent keyTyped(char keyChar)
	{
		KeyEvent event = mock(KeyEvent.class);
		when(event.getID()).thenReturn(KeyEvent.KEY_TYPED);
		when(event.getKeyChar()).thenReturn(keyChar);
		return event;
	}

	private static MenuEntry entry(
		String option,
		String target,
		int itemId,
		MenuAction action,
		Menu submenu)
	{
		MenuEntry entry = mock(MenuEntry.class);
		AtomicReference<String> currentOption = new AtomicReference<>(option);
		when(entry.getOption()).thenAnswer(ignored -> currentOption.get());
		when(entry.setOption(anyString())).thenAnswer(invocation ->
		{
			currentOption.set(invocation.getArgument(0));
			return entry;
		});
		when(entry.getTarget()).thenReturn(target);
		when(entry.getItemId()).thenReturn(itemId);
		when(entry.getType()).thenReturn(action);
		when(entry.getSubMenu()).thenReturn(submenu);
		when(entry.setTarget(anyString())).thenReturn(entry);
		when(entry.setIdentifier(anyInt())).thenReturn(entry);
		when(entry.setType(any(MenuAction.class))).thenReturn(entry);
		when(entry.setParam0(anyInt())).thenReturn(entry);
		when(entry.setParam1(anyInt())).thenReturn(entry);
		when(entry.setItemId(anyInt())).thenReturn(entry);
		when(entry.setWorldViewId(anyInt())).thenReturn(entry);
		when(entry.setForceLeftClick(org.mockito.ArgumentMatchers.anyBoolean())).thenReturn(entry);
		when(entry.setDeprioritized(org.mockito.ArgumentMatchers.anyBoolean())).thenReturn(entry);
		return entry;
	}
}
