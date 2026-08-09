package com.freearcanes.maxcapehotkeys;

import java.awt.Color;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Point;
import net.runelite.api.events.BeforeMenuRender;
import net.runelite.api.events.MenuOpened;
import net.runelite.client.RuneLite;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.externalplugins.ExternalPluginManager;
import net.runelite.client.input.KeyManager;
import net.runelite.client.input.MouseManager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static net.runelite.api.gameval.InventoryID.WORN;
import static net.runelite.api.gameval.ItemID.SKILLCAPE_MAX;
import static net.runelite.api.gameval.ItemID.SKILLCAPE_MAX_FIRECAPE;
import static net.runelite.api.gameval.ItemID.SKILLCAPE_MAX_WORN;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MaxCapeHotkeysPluginTest
{
	private MaxCapeHotkeysPlugin plugin;
	private Client client;
	private ClientThread clientThread;
	private Menu rootMenu;
	private ConfigManager configManager;
	private MouseManager mouseManager;

	@SuppressWarnings("unchecked")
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
		rootMenu = menu();
		configManager = mock(ConfigManager.class);
		clientThread = mock(ClientThread.class);
		mouseManager = mock(MouseManager.class);
		MaxCapeHotkeysConfig config = mock(MaxCapeHotkeysConfig.class);

		plugin.client = client;
		plugin.clientThread = clientThread;
		plugin.keyManager = mock(KeyManager.class);
		plugin.mouseManager = mouseManager;
		plugin.config = config;
		plugin.configManager = configManager;

		when(client.getMenu()).thenReturn(rootMenu);
		when(client.isMenuOpen()).thenReturn(true);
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
		when(config.boatKey()).thenReturn(new Keybind(KeyEvent.VK_V, 0));
		when(config.searchKey()).thenReturn(new Keybind(KeyEvent.VK_S, 0));
		when(config.ringOfLifeKey()).thenReturn(new Keybind(KeyEvent.VK_O, 0));
		when(config.communeKey()).thenReturn(new Keybind(KeyEvent.VK_C, 0));
		when(config.staminaBoostKey()).thenReturn(new Keybind(KeyEvent.VK_B, 0));
		when(config.checkKey()).thenReturn(new Keybind(KeyEvent.VK_C, 0));
		doAnswer(invocation ->
		{
			invocation.<Runnable>getArgument(0).run();
			return null;
		}).when(clientThread).invokeLater(any(Runnable.class));
	}

	@Test
	public void lifecycleRegistersAndUnregistersKeyboardAndMouseInput()
	{
		plugin.startUp();

		verify(plugin.keyManager).registerKeyListener(plugin);
		verify(mouseManager).registerMouseListener(plugin);
		verify(mouseManager).registerMouseWheelListener(plugin);

		plugin.shutDown();

		verify(plugin.keyManager).unregisterKeyListener(plugin);
		verify(mouseManager).unregisterMouseListener(plugin);
		verify(mouseManager).unregisterMouseWheelListener(plugin);
	}

	@Test
	public void longInventorySubmenusPageTopToBottomInNativeAndSyntheticMenus()
	{
		MenuEntry[] destinations = new MenuEntry[20];
		for (int index = 0; index < destinations.length; index++)
		{
			destinations[index] = entry("Destination " + index, "", -1,
				MenuAction.CC_OP, null);
		}
		Menu submenu = menu(destinations);
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, submenu);
		MenuEntry cancel = entry("Cancel", "", -1, MenuAction.CANCEL, null);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {cancel, teleports});

		plugin.onMenuOpened(opened);
		ArgumentCaptor<MenuEntry[]> nativePage = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(submenu).setMenuEntries(nativePage.capture());
		assertTrue(nativePage.getValue().length <= 14);
		assertTrue(containsOption(nativePage.getValue(), "Destination 19"));
		assertFalse(containsOption(nativePage.getValue(), "Destination 0"));
		assertTrue(containsOption(nativePage.getValue(), "Next page"));
		MenuEntry nativeNext = findEntry(nativePage.getValue(), "Next page");

		plugin.keyPressed(key(KeyEvent.VK_1, '1'));

		ArgumentCaptor<MenuEntry[]> visible = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(visible.capture());
		MenuEntry[] firstPage = visible.getValue();
		assertTrue(firstPage.length <= 14);
		assertTrue(containsOption(firstPage, "Destination 19"));
		assertFalse(containsOption(firstPage, "Destination 0"));
		assertTrue(containsOption(firstPage, "Next page"));

		plugin.keyPressed(key(KeyEvent.VK_PAGE_DOWN, KeyEvent.CHAR_UNDEFINED));
		ArgumentCaptor<MenuEntry[]> afterPaging = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(afterPaging.capture());
		MenuEntry[] secondPage = afterPaging.getValue();
		assertTrue(secondPage.length <= 14);
		assertTrue(containsOption(secondPage, "Destination 0"));
		assertTrue(containsOption(secondPage, "Previous page"));
		MenuEntry syntheticPrevious = findEntry(secondPage, "Previous page");

		MenuOpened unrelated = new MenuOpened();
		unrelated.setMenuEntries(new MenuEntry[] {
			entry("Walk here", "", -1, MenuAction.WALK, null)
		});
		plugin.onMenuOpened(unrelated);
		verify(submenu).removeMenuEntry(nativeNext);
		verify(rootMenu).removeMenuEntry(syntheticPrevious);
		ArgumentCaptor<MenuEntry[]> restored = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(submenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(restored.capture());
		assertTrue(Arrays.equals(destinations, restored.getValue()));
	}

	@Test
	public void nativeHoverPagingSupportsPageDownAndPageUp()
	{
		MenuEntry[] destinations = new MenuEntry[20];
		for (int index = 0; index < destinations.length; index++)
		{
			destinations[index] = entry("Destination " + index, "", -1,
				MenuAction.CC_OP, null);
		}
		Menu submenu = menu(destinations);
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, submenu);
		MenuEntry[] entries = {teleports};
		when(rootMenu.getMenuEntries()).thenReturn(entries);
		when(rootMenu.getMenuX()).thenReturn(100);
		when(rootMenu.getMenuY()).thenReturn(100);
		when(rootMenu.getMenuWidth()).thenReturn(200);
		when(rootMenu.getMenuHeight()).thenReturn(34);
		when(client.getMouseCanvasPosition()).thenReturn(new Point(110, 126));
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(entries);

		plugin.onMenuOpened(opened);
		KeyEvent pageDown = key(KeyEvent.VK_PAGE_DOWN, KeyEvent.CHAR_UNDEFINED);
		plugin.keyPressed(pageDown);

		verify(pageDown).consume();
		ArgumentCaptor<MenuEntry[]> secondPage = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(submenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(secondPage.capture());
		assertTrue(containsOption(secondPage.getValue(), "Destination 0"));
		assertTrue(containsOption(secondPage.getValue(), "Previous page"));

		KeyEvent pageUp = key(KeyEvent.VK_PAGE_UP, KeyEvent.CHAR_UNDEFINED);
		plugin.keyPressed(pageUp);

		verify(pageUp).consume();
		ArgumentCaptor<MenuEntry[]> firstPage = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(submenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(firstPage.capture());
		assertTrue(containsOption(firstPage.getValue(), "Destination 19"));
		assertTrue(containsOption(firstPage.getValue(), "Next page"));

		clearInvocations(submenu);
		KeyEvent boundaryPageUp = key(KeyEvent.VK_PAGE_UP, KeyEvent.CHAR_UNDEFINED);
		plugin.keyPressed(boundaryPageUp);
		verify(boundaryPageUp).consume();
		verify(submenu, never()).setMenuEntries(any(MenuEntry[].class));
	}

	@Test
	public void clickingSyntheticPageControlsKeepsMenuOpenAndPagesOnce()
	{
		MenuEntry[] destinations = destinations(30);
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(destinations));
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		positionMenu(rootMenu, 100, 100, 240, 260);
		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));

		MenuEntry next = findEntry(rootMenu.getMenuEntries(), "Next page");
		int y = entryY(rootMenu, next);
		MouseEvent rightPress = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3, 110, y);
		plugin.mousePressed(rightPress);
		verify(rightPress, never()).consume();

		MouseEvent press = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1, 110, y);
		plugin.mousePressed(press);
		verify(press).consume();
		assertTrue(containsOption(rootMenu.getMenuEntries(), "Destination 17"));
		assertFalse(containsOption(rootMenu.getMenuEntries(), "Destination 0"));

		MouseEvent release = mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON1, 110, y);
		MouseEvent click = mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.BUTTON1, 110, y);
		plugin.mouseReleased(release);
		plugin.mouseClicked(click);
		verify(release).consume();
		verify(click).consume();
		assertFalse("Release/click must not page a second time",
			containsOption(rootMenu.getMenuEntries(), "Destination 0"));

		KeyEvent pageDown = key(KeyEvent.VK_PAGE_DOWN, KeyEvent.CHAR_UNDEFINED);
		plugin.keyPressed(pageDown);
		verify(pageDown).consume();
		assertTrue("The same menu session should remain active",
			containsOption(rootMenu.getMenuEntries(), "Destination 0"));
		verify(client, never()).menuAction(anyInt(), anyInt(), any(MenuAction.class),
			anyInt(), anyInt(), anyString(), anyString());
	}

	@Test
	public void pageClickSequenceIsConsumedBeforeDelayedClientThreadPaging()
	{
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(destinations(20)));
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		positionMenu(rootMenu, 100, 100, 240, 260);
		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));
		MenuEntry next = findEntry(rootMenu.getMenuEntries(), "Next page");
		int y = entryY(rootMenu, next);
		AtomicReference<Runnable> queued = new AtomicReference<>();
		doAnswer(invocation ->
		{
			queued.set(invocation.getArgument(0));
			return null;
		}).when(clientThread).invokeLater(any(Runnable.class));

		MouseEvent press = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1, 110, y);
		MouseEvent release = mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON1, 110, y);
		MouseEvent click = mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.BUTTON1, 110, y);
		plugin.mousePressed(press);
		plugin.mouseReleased(release);
		plugin.mouseClicked(click);

		verify(press).consume();
		verify(release).consume();
		verify(click).consume();
		assertTrue(queued.get() != null);
		assertFalse(containsOption(rootMenu.getMenuEntries(), "Destination 0"));

		queued.get().run();

		assertTrue(containsOption(rootMenu.getMenuEntries(), "Destination 0"));
	}

	@Test
	public void clickingNativePageControlsKeepsMenuOpenAndPagesOnce()
	{
		Menu submenu = menu(destinations(30));
		positionMenu(submenu, 350, 100, 240, 260);
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, submenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		plugin.onMenuOpened(opened);

		MenuEntry next = findEntry(submenu.getMenuEntries(), "Next page");
		int y = entryY(submenu, next);
		MouseEvent press = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1, 360, y);
		plugin.mousePressed(press);
		verify(press).consume();
		verify(submenu).removeMenuEntry(next);
		assertTrue(containsOption(submenu.getMenuEntries(), "Destination 17"));
		assertFalse(containsOption(submenu.getMenuEntries(), "Destination 0"));

		MouseEvent release = mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON1, 360, y);
		MouseEvent click = mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.BUTTON1, 360, y);
		plugin.mouseReleased(release);
		plugin.mouseClicked(click);
		verify(release).consume();
		verify(click).consume();
		assertFalse(containsOption(submenu.getMenuEntries(), "Destination 0"));

		when(client.getMouseCanvasPosition()).thenReturn(new Point(360, y));
		plugin.keyPressed(key(KeyEvent.VK_PAGE_DOWN, KeyEvent.CHAR_UNDEFINED));
		assertTrue(containsOption(submenu.getMenuEntries(), "Destination 0"));
		verify(client, never()).menuAction(anyInt(), anyInt(), any(MenuAction.class),
			anyInt(), anyInt(), anyString(), anyString());
	}

	@Test
	public void overlappingHiddenSubmenuGeometryPagesOnlyTrackedVisibleMenu()
	{
		Menu teleportsMenu = menu(destinations(20));
		Menu featuresMenu = menu(destinations(20));
		positionMenu(teleportsMenu, 350, 100, 240, 260);
		positionMenu(featuresMenu, 350, 100, 240, 260);
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, teleportsMenu);
		MenuEntry features = entry("Features", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, featuresMenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {features, teleports});
		positionMenu(rootMenu, 100, 100, 220, 100);
		plugin.onMenuOpened(opened);

		plugin.mouseMoved(mouse(MouseEvent.MOUSE_MOVED, MouseEvent.NOBUTTON,
			110, entryY(rootMenu, teleports)));
		MenuEntry teleportNext = findEntry(teleportsMenu.getMenuEntries(), "Next page");
		int sharedY = entryY(teleportsMenu, teleportNext);
		plugin.mouseMoved(mouse(MouseEvent.MOUSE_MOVED, MouseEvent.NOBUTTON, 335, sharedY));
		plugin.mouseMoved(mouse(MouseEvent.MOUSE_MOVED, MouseEvent.NOBUTTON, 360, sharedY));
		MouseEvent press = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1, 360, sharedY);
		plugin.mousePressed(press);
		plugin.mouseReleased(mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON1, 360, sharedY));
		plugin.mouseClicked(mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.BUTTON1, 360, sharedY));

		verify(press).consume();
		assertTrue(containsOption(teleportsMenu.getMenuEntries(), "Destination 0"));
		assertFalse(containsOption(featuresMenu.getMenuEntries(), "Destination 0"));

		plugin.mouseMoved(mouse(MouseEvent.MOUSE_MOVED, MouseEvent.NOBUTTON,
			110, entryY(rootMenu, features)));
		MenuEntry featureNext = findEntry(featuresMenu.getMenuEntries(), "Next page");
		sharedY = entryY(featuresMenu, featureNext);
		plugin.mouseMoved(mouse(MouseEvent.MOUSE_MOVED, MouseEvent.NOBUTTON, 360, sharedY));
		MouseWheelEvent wheel = wheel(1, 360, sharedY);
		plugin.mouseWheelMoved(wheel);

		verify(wheel).consume();
		assertTrue(containsOption(featuresMenu.getMenuEntries(), "Destination 0"));
	}

	@Test
	public void rootCategoryClickCannotBeMistakenForAlignedSubmenuPageControl()
	{
		Menu submenu = menu(destinations(20));
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, submenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		positionMenu(rootMenu, 100, 100, 220, 100);
		positionMenu(submenu, 350, 100, 240, 260);
		plugin.onMenuOpened(opened);

		int rootEntryY = entryY(rootMenu, teleports);
		MenuEntry next = findEntry(submenu.getMenuEntries(), "Next page");
		int pageRowOffset = entryY(submenu, next) - submenu.getMenuY();
		positionMenu(submenu, 350, rootEntryY - pageRowOffset, 240, 260);
		MouseEvent press = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1,
			110, rootEntryY);

		plugin.mousePressed(press);

		verify(press, never()).consume();
		assertFalse(containsOption(submenu.getMenuEntries(), "Destination 0"));
	}

	@Test
	public void pagePressResolvedInOldSessionCannotPageNewSession()
	{
		MenuEntry oldTeleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(destinations(20)));
		MenuOpened oldOpened = new MenuOpened();
		oldOpened.setMenuEntries(new MenuEntry[] {oldTeleports});
		positionMenu(rootMenu, 100, 100, 240, 260);
		plugin.onMenuOpened(oldOpened);
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));
		MenuEntry next = findEntry(rootMenu.getMenuEntries(), "Next page");
		int y = entryY(rootMenu, next);
		MenuEntry newTeleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(destinations(30)));
		MenuOpened newOpened = new MenuOpened();
		newOpened.setMenuEntries(new MenuEntry[] {newTeleports});
		MouseEvent press = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1, 110, y);
		doAnswer(invocation ->
		{
			plugin.onMenuOpened(newOpened);
			plugin.keyPressed(key(KeyEvent.VK_1, '1'));
			return null;
		}).when(press).consume();

		plugin.mousePressed(press);

		verify(press).consume();
		assertTrue("The replacement session should remain on its first page",
			containsOption(rootMenu.getMenuEntries(), "Destination 29"));
		assertFalse(containsOption(rootMenu.getMenuEntries(), "Destination 17"));
	}

	@Test
	public void mouseWheelPagesSyntheticMenuAndConsumesBoundaries()
	{
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(destinations(30)));
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		positionMenu(rootMenu, 100, 100, 240, 260);
		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));

		MouseWheelEvent boundaryUp = wheel(-1, 110, 130);
		plugin.mouseWheelMoved(boundaryUp);
		verify(boundaryUp).consume();
		assertTrue(containsOption(rootMenu.getMenuEntries(), "Destination 29"));

		MenuEntry next = findEntry(rootMenu.getMenuEntries(), "Next page");
		MouseWheelEvent down = wheel(3, 110, 130);
		plugin.mouseWheelMoved(down);
		verify(down).consume();
		verify(rootMenu).removeMenuEntry(next);
		assertTrue("Any positive rotation moves exactly one page",
			containsOption(rootMenu.getMenuEntries(), "Destination 17"));
		assertFalse(containsOption(rootMenu.getMenuEntries(), "Destination 0"));

		MouseWheelEvent up = wheel(-3, 110, 130);
		plugin.mouseWheelMoved(up);
		verify(up).consume();
		assertTrue(containsOption(rootMenu.getMenuEntries(), "Destination 29"));

		MouseWheelEvent outside = wheel(1, 20, 20);
		plugin.mouseWheelMoved(outside);
		verify(outside, never()).consume();
	}

	@Test
	public void mouseWheelPagesNativeMenuAndConsumesBoundaries()
	{
		Menu submenu = menu(destinations(20));
		positionMenu(submenu, 350, 100, 240, 260);
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, submenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		plugin.onMenuOpened(opened);

		MouseWheelEvent down = wheel(1, 360, 130);
		plugin.mouseWheelMoved(down);
		verify(down).consume();
		assertTrue(containsOption(submenu.getMenuEntries(), "Destination 0"));

		clearInvocations(submenu);
		MouseWheelEvent boundaryDown = wheel(1, 360, 130);
		plugin.mouseWheelMoved(boundaryDown);
		verify(boundaryDown).consume();
		verify(submenu, never()).setMenuEntries(any(MenuEntry[].class));

		MouseWheelEvent up = wheel(-1, 360, 130);
		plugin.mouseWheelMoved(up);
		verify(up).consume();
		assertTrue(containsOption(submenu.getMenuEntries(), "Destination 19"));
	}

	@Test
	public void mouseWheelDoesNotCaptureAnUnpaginatedCapeMenu()
	{
		Menu submenu = menu(entry("Hunter Guild", "", -1, MenuAction.CC_OP, null));
		positionMenu(submenu, 350, 100, 240, 80);
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, submenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		plugin.onMenuOpened(opened);

		MouseWheelEvent wheel = wheel(1, 360, 130);
		plugin.mouseWheelMoved(wheel);

		verify(wheel, never()).consume();
		verify(submenu, never()).setMenuEntries(any(MenuEntry[].class));
	}

	@Test
	public void interceptedPageClickConsumesReleaseAfterSessionCleanup()
	{
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(destinations(20)));
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		positionMenu(rootMenu, 100, 100, 240, 260);
		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));
		MenuEntry next = findEntry(rootMenu.getMenuEntries(), "Next page");
		int y = entryY(rootMenu, next);
		plugin.mousePressed(mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1, 110, y));

		MenuOpened unrelated = new MenuOpened();
		unrelated.setMenuEntries(new MenuEntry[] {
			entry("Walk here", "", -1, MenuAction.WALK, null)
		});
		plugin.onMenuOpened(unrelated);
		MouseEvent release = mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON1, 110, y);
		MouseEvent click = mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.BUTTON1, 110, y);

		plugin.mouseReleased(release);
		plugin.mouseClicked(click);

		verify(release).consume();
		verify(click).consume();
	}

	@Test
	public void queuedKeyboardTransitionCannotCrossIntoANewMenuSession()
	{
		AtomicReference<Runnable> queued = new AtomicReference<>();
		doAnswer(invocation ->
		{
			queued.set(invocation.getArgument(0));
			return null;
		}).when(clientThread).invokeLater(any(Runnable.class));
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(entry("Hunter Guild", "", -1, MenuAction.CC_OP, null)));
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		plugin.onMenuOpened(opened);

		plugin.keyPressed(key(KeyEvent.VK_1, '1'));
		assertTrue(queued.get() != null);
		MenuOpened unrelated = new MenuOpened();
		unrelated.setMenuEntries(new MenuEntry[] {
			entry("Walk here", "", -1, MenuAction.WALK, null)
		});
		plugin.onMenuOpened(unrelated);
		clearInvocations(rootMenu);

		queued.get().run();
		KeyEvent typed = keyTyped('1');
		plugin.keyTyped(typed);

		verify(rootMenu, never()).setMenuEntries(any(MenuEntry[].class));
		verify(typed, never()).consume();
	}

	@Test
	public void queuedClosedMenuCleanupCannotClearANewSession()
	{
		AtomicReference<Runnable> queued = new AtomicReference<>();
		doAnswer(invocation ->
		{
			queued.set(invocation.getArgument(0));
			return null;
		}).when(clientThread).invokeLater(any(Runnable.class));
		MenuOpened first = new MenuOpened();
		first.setMenuEntries(new MenuEntry[] {
			entry("Teleports", "Max cape", SKILLCAPE_MAX, MenuAction.CC_OP, menu())
		});
		plugin.onMenuOpened(first);
		when(client.isMenuOpen()).thenReturn(false);

		plugin.keyPressed(key(KeyEvent.VK_A, 'a'));
		assertTrue(queued.get() != null);

		when(client.isMenuOpen()).thenReturn(true);
		MenuOpened second = new MenuOpened();
		second.setMenuEntries(new MenuEntry[] {
			entry("Features", "Max cape", SKILLCAPE_MAX, MenuAction.CC_OP, menu())
		});
		plugin.onMenuOpened(second);
		queued.get().run();
		when(plugin.config.menuTransparency()).thenReturn(50);
		BeforeMenuRender render = new BeforeMenuRender();

		plugin.onBeforeMenuRender(render);

		verify(client).drawOriginalMenu(128);
		assertTrue(render.isConsumed());
	}

	@Test
	public void destinationShortcutWorksWhileItsRowIsOnAnotherPage()
	{
		MenuEntry[] destinations = new MenuEntry[20];
		MenuEntry hunter = entry("Hunter Guild", "", -1, MenuAction.CC_OP, null);
		when(hunter.getParam0()).thenReturn(4);
		when(hunter.getParam1()).thenReturn(1234);
		when(hunter.getIdentifier()).thenReturn(7);
		destinations[0] = hunter;
		for (int index = 1; index < destinations.length; index++)
		{
			destinations[index] = entry("Destination " + index, "", -1,
				MenuAction.CC_OP, null);
		}
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(destinations));
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});

		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));
		ArgumentCaptor<MenuEntry[]> visible = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(visible.capture());
		assertFalse(containsOption(visible.getValue(), "Hunter Guild"));

		plugin.keyPressed(key(KeyEvent.VK_H, 'h'));
		verify(client).menuAction(4, 1234, MenuAction.CC_OP, 7, -1,
			"Hunter Guild", "");
	}

	@Test
	public void configuredTransparencyRendersOnlyTheActiveCapeMenuWithAlpha()
	{
		when(plugin.config.menuTransparency()).thenReturn(50);
		Menu submenu = mock(Menu.class);
		when(submenu.getMenuEntries()).thenReturn(new MenuEntry[0]);
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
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
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, submenu);
		MenuEntry wear = entry("Wear", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, null);
		MenuEntry use = entry("Use", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, null);
		MenuEntry drop = entry("Drop", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, null);
		MenuEntry examine = entry("Examine", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, null);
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
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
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
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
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
			"standardSpellbookKey", new Keybind(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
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
		assertTrue(exported.getValue().contains("Search=S"));
		assertTrue(exported.getValue().contains("Ring of Life=O"));
	}

	@Test
	public void individualMenuColorAppliesToRootAndDestinations()
	{
		when(plugin.config.useIndividualColors()).thenReturn(true);
		when(plugin.config.teleportsColor()).thenReturn(new Color(0x123456));

		MenuEntry hunter = entry("Hunter Guild", "", -1, MenuAction.CC_OP, null);
		Menu teleportSubmenu = mock(Menu.class);
		when(teleportSubmenu.getMenuEntries()).thenReturn(new MenuEntry[] {hunter});
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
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
		MenuEntry features = entry("Features", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, featuresSubmenu);
		MenuEntry wear = entry("Wear", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, null);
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
		Item equippedCape = new Item(SKILLCAPE_MAX, 1);
		when(client.getItemContainer(WORN)).thenReturn(equipment);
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
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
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
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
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
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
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
		MenuEntry teleports = entry("Teleports", "Fire max cape", SKILLCAPE_MAX_FIRECAPE,
			MenuAction.CC_OP, submenu);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});

		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_1, '1'));

		verify(rootMenu, never()).setMenuEntries(any(MenuEntry[].class));
		verify(client, never()).menuAction(anyInt(), anyInt(), any(MenuAction.class),
			anyInt(), anyInt(), anyString(), anyString());
	}

	@Test
	public void activeEquippedFeatureDestinationWinsDefaultHomeCollision()
	{
		equipBaseMaxCape();

		MenuEntry standard = entry("Standard spellbook", "", -1, MenuAction.CC_OP, null);
		when(standard.getParam0()).thenReturn(8);
		when(standard.getParam1()).thenReturn(9876);
		when(standard.getIdentifier()).thenReturn(12);
		Menu magicSubmenu = menu(standard);
		MenuEntry magicCape = entry("Magic cape", "", -1, MenuAction.CC_OP, magicSubmenu);
		Menu featuresSubmenu = menu(magicCape);
		MenuEntry features = entry("Features", "", -1, MenuAction.CC_OP, featuresSubmenu);

		MenuEntry home = entry("Home", "", -1, MenuAction.CC_OP, null);
		when(home.getParam0()).thenReturn(1);
		when(home.getParam1()).thenReturn(2222);
		when(home.getIdentifier()).thenReturn(3);
		MenuEntry crafting = entry("Crafting Guild", "", -1, MenuAction.CC_OP, null);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {features, crafting, home});

		plugin.onMenuOpened(opened);
		assertTrue(home.getOption().contains("[M]"));
		assertTrue(magicCape.getOption().contains("[M]"));

		plugin.keyPressed(key(KeyEvent.VK_3, '3'));
		plugin.keyPressed(key(KeyEvent.VK_M, 'm'));
		verify(client, never()).menuAction(1, 2222, MenuAction.CC_OP, 3, -1, "Home", "");

		ArgumentCaptor<MenuEntry[]> visible = ArgumentCaptor.forClass(MenuEntry[].class);
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(visible.capture());
		assertTrue(containsOption(visible.getValue(), "Standard spellbook"));

		plugin.keyPressed(key(KeyEvent.VK_S, 's'));
		verify(client).menuAction(8, 9876, MenuAction.CC_OP, 12, -1,
			"Standard spellbook", "");
	}

	@Test
	public void equippedCapeDoesNotCaptureAnUnrelatedHomeMenu()
	{
		equipBaseMaxCape();
		MenuEntry unrelatedHome = entry("Home", "House advertisement", -1,
			MenuAction.RUNELITE, null);
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {unrelatedHome});

		plugin.onMenuOpened(opened);
		plugin.keyPressed(key(KeyEvent.VK_M, 'm'));

		assertEquals("Home", unrelatedHome.getOption());
		verify(rootMenu, never()).setMenuEntries(any(MenuEntry[].class));
		verify(client, never()).menuAction(anyInt(), anyInt(), any(MenuAction.class),
			anyInt(), anyInt(), anyString(), anyString());
	}

	@Test
	public void duplicateRootKeysReceiveAVisibleDeterministicFallback()
	{
		when(plugin.config.spellbookKey()).thenReturn(new Keybind(KeyEvent.VK_1, 0));
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu());
		MenuEntry spellbook = entry("Spellbook", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu());
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {spellbook, teleports});

		plugin.onMenuOpened(opened);

		assertTrue(teleports.getOption().contains("[1]"));
		assertTrue(spellbook.getOption().contains("[S]"));
		plugin.keyPressed(key(KeyEvent.VK_S, 's'));
		verify(rootMenu, org.mockito.Mockito.atLeastOnce()).setMenuEntries(any(MenuEntry[].class));
	}

	@Test
	public void disabledCategoryStillDecoratesAndRunsHoveredDestinations()
	{
		when(plugin.config.teleportsKey()).thenReturn(Keybind.NOT_SET);
		MenuEntry hunter = entry("Hunter Guild", "", -1, MenuAction.CC_OP, null);
		when(hunter.getParam0()).thenReturn(5);
		when(hunter.getParam1()).thenReturn(2468);
		when(hunter.getIdentifier()).thenReturn(11);
		Menu submenu = menu(hunter);
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, submenu);
		MenuEntry[] entries = {teleports};
		when(rootMenu.getMenuEntries()).thenReturn(entries);
		when(rootMenu.getMenuX()).thenReturn(100);
		when(rootMenu.getMenuY()).thenReturn(100);
		when(rootMenu.getMenuWidth()).thenReturn(200);
		when(rootMenu.getMenuHeight()).thenReturn(34);
		when(client.getMouseCanvasPosition()).thenReturn(new Point(110, 126));
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(entries);

		plugin.onMenuOpened(opened);
		assertEquals("Teleports", teleports.getOption());
		assertTrue(hunter.getOption().contains("[H]"));
		plugin.keyPressed(key(KeyEvent.VK_H, 'h'));

		verify(client).menuAction(5, 2468, MenuAction.CC_OP, 11, -1,
			"Hunter Guild", "");
	}

	@Test
	public void everySuppliedFeatureOptionUsesItsDedicatedSetting()
	{
		MenuEntry search = entry("Search", "", -1, MenuAction.CC_OP, null);
		MenuEntry ring = entry("Ring of Life", "", -1, MenuAction.CC_OP, null);
		MenuEntry commune = entry("Commune", "", -1, MenuAction.CC_OP, null);
		MenuEntry stamina = entry("Stamina Boost", "", -1, MenuAction.CC_OP, null);
		MenuEntry features = entry("Features", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(stamina, commune, ring, search));
		MenuEntry boat = entry("Boat", "", -1, MenuAction.CC_OP, null);
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(boat));
		MenuEntry check = entry("Check", "", -1, MenuAction.CC_OP, null);
		MenuEntry spellbook = entry("Spellbook", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu(check));
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {features, spellbook, teleports});

		plugin.onMenuOpened(opened);

		assertTrue(search.getOption().contains("[S]"));
		assertTrue(ring.getOption().contains("[O]"));
		assertTrue(commune.getOption().contains("[C]"));
		assertTrue(stamina.getOption().contains("[B]"));
		assertTrue(boat.getOption().contains("[V]"));
		assertTrue(check.getOption().contains("[C]"));
	}

	@Test
	public void modifierOnlyPresetValueIsRejectedWithoutBlockingValidEntries()
	{
		when(plugin.config.nestedKeyPreset()).thenReturn("Home=Ctrl, Search=Z");
		ConfigChanged changed = new ConfigChanged();
		changed.setGroup(MaxCapeHotkeysConfig.GROUP);
		changed.setKey("applyNestedKeyPreset");
		changed.setNewValue("true");

		plugin.onConfigChanged(changed);

		verify(configManager, never()).setConfiguration(
			org.mockito.ArgumentMatchers.eq(MaxCapeHotkeysConfig.GROUP),
			org.mockito.ArgumentMatchers.eq("homeKey"), any(Keybind.class));
		verify(configManager).setConfiguration(MaxCapeHotkeysConfig.GROUP,
			"searchKey", new Keybind(KeyEvent.VK_Z, 0));
	}

	@Test
	public void priorMenuDecorationIsRestoredAcrossMenuSessions()
	{
		String original = "<col=ff0000>[Q]</col> Teleports";
		MenuEntry teleports = entry(original, "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu());
		MenuOpened capeMenu = new MenuOpened();
		capeMenu.setMenuEntries(new MenuEntry[] {teleports});
		plugin.onMenuOpened(capeMenu);
		assertTrue(teleports.getOption().contains("[1]"));

		MenuOpened unrelated = new MenuOpened();
		unrelated.setMenuEntries(new MenuEntry[] {
			entry("Walk here", "", -1, MenuAction.WALK, null)
		});
		plugin.onMenuOpened(unrelated);

		assertEquals(original, teleports.getOption());
	}

	@Test
	public void consumedMenuRenderIsLeftToInterfaceStyles()
	{
		MenuEntry teleports = entry("Teleports", "Max cape", SKILLCAPE_MAX,
			MenuAction.CC_OP, menu());
		MenuOpened opened = new MenuOpened();
		opened.setMenuEntries(new MenuEntry[] {teleports});
		plugin.onMenuOpened(opened);
		when(plugin.config.menuTransparency()).thenReturn(50);
		BeforeMenuRender render = new BeforeMenuRender();
		render.consume();

		plugin.onBeforeMenuRender(render);

		verify(client, never()).drawOriginalMenu(anyInt());
	}

	private KeyEvent key(int keyCode, char keyChar)
	{
		return key(keyCode, keyChar, 0);
	}

	private KeyEvent key(int keyCode, char keyChar, int modifiers)
	{
		KeyEvent event = mock(KeyEvent.class);
		when(event.getID()).thenReturn(KeyEvent.KEY_PRESSED);
		when(event.getKeyCode()).thenReturn(keyCode);
		when(event.getExtendedKeyCode()).thenReturn(keyCode);
		when(event.getKeyChar()).thenReturn(keyChar);
		when(event.getModifiersEx()).thenReturn(modifiers);
		return event;
	}

	private KeyEvent keyTyped(char keyChar)
	{
		KeyEvent event = mock(KeyEvent.class);
		when(event.getID()).thenReturn(KeyEvent.KEY_TYPED);
		when(event.getKeyChar()).thenReturn(keyChar);
		return event;
	}

	private MouseEvent mouse(int id, int button, int x, int y)
	{
		MouseEvent event = mock(MouseEvent.class);
		when(event.getID()).thenReturn(id);
		when(event.getButton()).thenReturn(button);
		when(event.getX()).thenReturn(x);
		when(event.getY()).thenReturn(y);
		return event;
	}

	private MouseWheelEvent wheel(int rotation, int x, int y)
	{
		MouseWheelEvent event = mock(MouseWheelEvent.class);
		when(event.getWheelRotation()).thenReturn(rotation);
		when(event.getX()).thenReturn(x);
		when(event.getY()).thenReturn(y);
		return event;
	}

	private static MenuEntry[] destinations(int count)
	{
		MenuEntry[] entries = new MenuEntry[count];
		for (int index = 0; index < count; index++)
		{
			entries[index] = entry("Destination " + index, "", -1,
				MenuAction.CC_OP, null);
		}
		return entries;
	}

	private static void positionMenu(Menu menu, int x, int y, int width, int height)
	{
		when(menu.getMenuX()).thenReturn(x);
		when(menu.getMenuY()).thenReturn(y);
		when(menu.getMenuWidth()).thenReturn(width);
		when(menu.getMenuHeight()).thenReturn(height);
	}

	private static MenuEntry findEntry(MenuEntry[] entries, String text)
	{
		return Arrays.stream(entries)
			.filter(entry -> entry != null && entry.getOption().contains(text))
			.findFirst()
			.orElseThrow(AssertionError::new);
	}

	private static int entryY(Menu menu, MenuEntry target)
	{
		MenuEntry[] entries = menu.getMenuEntries();
		for (int index = 0; index < entries.length; index++)
		{
			if (entries[index] == target)
			{
				return menu.getMenuY() + 19 + (entries.length - 1 - index) * 15 + 1;
			}
		}
		throw new AssertionError("Menu entry was not found in its menu");
	}

	private static Menu menu(MenuEntry... entries)
	{
		Menu menu = mock(Menu.class);
		AtomicReference<MenuEntry[]> currentEntries = new AtomicReference<>(entries);
		when(menu.getMenuEntries()).thenAnswer(ignored -> currentEntries.get());
		doAnswer(invocation ->
		{
			currentEntries.set(invocation.getArgument(0));
			return null;
		}).when(menu).setMenuEntries(any(MenuEntry[].class));
		when(menu.createMenuEntry(anyInt())).thenAnswer(ignored ->
			entry("", "", -1, MenuAction.UNKNOWN, null));
		return menu;
	}

	private void equipBaseMaxCape()
	{
		ItemContainer equipment = mock(ItemContainer.class);
		when(client.getItemContainer(WORN)).thenReturn(equipment);
		when(equipment.getItem(1)).thenReturn(new Item(SKILLCAPE_MAX_WORN, 1));
	}

	private static boolean containsOption(MenuEntry[] entries, String text)
	{
		return entries != null && Arrays.stream(entries)
			.anyMatch(entry -> entry != null && entry.getOption().contains(text));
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
