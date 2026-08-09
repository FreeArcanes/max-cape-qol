package com.freearcanes.maxcapehotkeys;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Point;
import net.runelite.api.events.BeforeMenuRender;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.input.MouseListener;
import net.runelite.client.input.MouseManager;
import net.runelite.client.input.MouseWheelListener;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

import static net.runelite.api.gameval.InventoryID.WORN;
import static net.runelite.api.gameval.ItemID.SKILLCAPE_MAX;
import static net.runelite.api.gameval.ItemID.SKILLCAPE_MAX_WORN;

@PluginDescriptor(
	name = "Max Cape QOL",
	description = "Navigate inventory and equipped Max cape menus with shortcuts and paging",
	tags = {"max", "cape", "teleport", "spellbook", "hotkey", "keyboard", "mouse", "menu"}
)
public class MaxCapeHotkeysPlugin extends Plugin
	implements KeyListener, MouseListener, MouseWheelListener
{
	private static final Color DEFAULT_HINT_COLOR = new Color(0x66D9EF);
	private static final int MAX_SYNTHETIC_MENU_ROWS = 14;
	private static final int MAX_NATIVE_MENU_ROWS = 14;
	private static final int MIN_SYNTHETIC_MENU_ROWS = 4;
	private static final int MENU_HEADER_HEIGHT = 19;
	private static final int MENU_ENTRY_HEIGHT = 15;
	private static final String PREVIOUS_PAGE = "[PgUp] Previous page";
	private static final String NEXT_PAGE = "[PgDn] Next page";
	private static final Pattern LEADING_SHORTCUT_PATTERN = Pattern.compile(
		"^(?:<col=[^>]+>)?\\[[^]]+](?:</col>)?\\s*");

	@Inject
	Client client;

	@Inject
	ClientThread clientThread;

	@Inject
	KeyManager keyManager;

	@Inject
	MouseManager mouseManager;

	@Inject
	MaxCapeHotkeysConfig config;

	@Inject
	ConfigManager configManager;

	private final Map<MenuEntry, String> originalOptions = new IdentityHashMap<>();
	private final Map<MenuEntry, RootAction> rootActions = new LinkedHashMap<>();
	private final Map<MenuEntry, Keybind> rootBindings = new LinkedHashMap<>();
	private final Map<Keybind, DestinationAction> destinationsByKey = new LinkedHashMap<>();
	private final Map<Menu, Map<Keybind, DestinationAction>> nativeBindingsByMenu = new IdentityHashMap<>();
	private final Map<Menu, Map<MenuEntry, Keybind>> shortcutBindingsByMenu = new IdentityHashMap<>();
	private final Map<Menu, NativeMenuState> nativeMenuStates =
		Collections.synchronizedMap(new IdentityHashMap<>());
	private final Map<MenuEntry, PageNavigation> pageNavigations =
		Collections.synchronizedMap(new IdentityHashMap<>());
	private final List<MenuEntry> syntheticPageIndicators = new ArrayList<>();
	private final List<Menu> hoveredMenuPath = new ArrayList<>();
	private final Deque<MenuEntry> submenuPath = new ArrayDeque<>();
	private volatile MenuEntry[] rootEntries;
	private MenuEntry cancelEntry;
	private volatile MenuEntry activeRootEntry;
	private volatile int submenuPage;
	private volatile int submenuPageCount = 1;
	private volatile long menuSession;
	private volatile boolean suppressNextTyped;
	private volatile boolean suppressPageControlRelease;
	private volatile boolean suppressPageControlClick;

	@Override
	protected void startUp()
	{
		suppressPageControlRelease = false;
		suppressPageControlClick = false;
		keyManager.registerKeyListener(this);
		mouseManager.registerMouseListener(this);
		mouseManager.registerMouseWheelListener(this);
	}

	@Override
	protected void shutDown()
	{
		keyManager.unregisterKeyListener(this);
		mouseManager.unregisterMouseListener(this);
		mouseManager.unregisterMouseWheelListener(this);
		clientThread.invokeLater((Runnable) this::clearSession);
	}

	@Subscribe
	public void onMenuOpened(MenuOpened event)
	{
		clearSession();

		MenuEntry[] entries = event.getMenuEntries();
		if (entries == null || entries.length == 0)
		{
			return;
		}
		boolean maxCapeEquipped = isBaseMaxCapeEquipped();
		MenuContext foundContext = detectMenuContext(entries, maxCapeEquipped);
		if (foundContext == null)
		{
			return;
		}

		for (MenuEntry entry : entries)
		{
			if (foundContext == MenuContext.INVENTORY && !isActualMaxCape(entry))
			{
				continue;
			}
			RootAction action = RootAction.fromOption(foundContext, baseOption(entry));
			if (action != null)
			{
				rootActions.put(entry, action);
			}
		}
		if (rootActions.isEmpty())
		{
			return;
		}

		resolveRootBindings();
		rootEntries = entries.clone();
		cancelEntry = Arrays.stream(entries)
			.filter(entry -> entry.getType() == MenuAction.CANCEL)
			.findFirst()
			.orElse(null);

		for (Map.Entry<MenuEntry, RootAction> action : rootActions.entrySet())
		{
			Keybind binding = rootBindings.get(action.getKey());
			if (binding != null)
			{
				setHint(action.getKey(), binding.toString(), colorFor(action.getValue()));
			}
			Menu submenu = action.getKey().getSubMenu();
			if (submenu != null)
			{
				decorateNativeSubmenu(action.getKey(), submenu, action.getValue());
			}
		}
		Menu menu = client.getMenu();
		if (menu != null)
		{
			menu.setMenuEntries(rootEntries);
		}
	}

	@Subscribe(priority = -1)
	public void onBeforeMenuRender(BeforeMenuRender event)
	{
		if (rootEntries == null || event.isConsumed())
		{
			return;
		}
		int transparency = Math.max(0, Math.min(90, config.menuTransparency()));
		if (transparency == 0)
		{
			return;
		}
		int alpha = 255 - transparency * 255 / 100;
		client.drawOriginalMenu(alpha);
		event.consume();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!MaxCapeHotkeysConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		if ("applyNestedKeyPreset".equals(event.getKey())
			&& Boolean.parseBoolean(event.getNewValue()))
		{
			applyNestedPreset(config.nestedKeyPreset());
			configManager.setConfiguration(MaxCapeHotkeysConfig.GROUP, "applyNestedKeyPreset", false);
		}
		else if ("exportNestedKeyPreset".equals(event.getKey())
			&& Boolean.parseBoolean(event.getNewValue()))
		{
			configManager.setConfiguration(MaxCapeHotkeysConfig.GROUP,
				"nestedKeyPreset", exportNestedPreset());
			configManager.setConfiguration(MaxCapeHotkeysConfig.GROUP, "exportNestedKeyPreset", false);
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked ignored)
	{
		if (rootEntries != null)
		{
			clearSession();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (rootEntries != null && !client.isMenuOpen())
		{
			clearSession();
		}
	}

	@Override
	public void keyPressed(KeyEvent event)
	{
		long expectedSession = menuSession;
		if (rootEntries == null)
		{
			return;
		}
		if (!client.isMenuOpen())
		{
			invokeForSession(expectedSession, this::clearSession);
			return;
		}

		if (event.getModifiersEx() == 0 && event.getKeyCode() == KeyEvent.VK_PAGE_UP)
		{
			if (activeRootEntry != null && submenuPageCount > 1)
			{
				event.consume();
				if (submenuPage > 0)
				{
					invokeForSession(expectedSession, () -> changePage(-1));
				}
				return;
			}
			NativeMenuState state = hoveredNativeMenuState();
			if (state != null && state.pageCount > 1)
			{
				event.consume();
				if (state.page > 0)
				{
					invokeForSession(expectedSession, () -> changeNativePage(state, -1));
				}
				return;
			}
		}
		if (event.getModifiersEx() == 0 && event.getKeyCode() == KeyEvent.VK_PAGE_DOWN)
		{
			if (activeRootEntry != null && submenuPageCount > 1)
			{
				event.consume();
				if (submenuPage + 1 < submenuPageCount)
				{
					invokeForSession(expectedSession, () -> changePage(1));
				}
				return;
			}
			NativeMenuState state = hoveredNativeMenuState();
			if (state != null && state.pageCount > 1)
			{
				event.consume();
				if (state.page + 1 < state.pageCount)
				{
					invokeForSession(expectedSession, () -> changeNativePage(state, 1));
				}
				return;
			}
		}

		if (activeRootEntry != null && event.getModifiersEx() == 0
			&& (event.getKeyCode() == KeyEvent.VK_0
				|| event.getKeyCode() == KeyEvent.VK_NUMPAD0
				|| event.getKeyCode() == KeyEvent.VK_BACK_SPACE))
		{
			event.consume();
			suppressNextTyped = true;
			invokeForSession(expectedSession, this::goBack);
			return;
		}

		DestinationAction action = activeRootEntry == null
			? hoveredDestinationFor(event)
			: destinationFor(event);
		if (action != null)
		{
			event.consume();
			suppressNextTyped = true;
			if (action.entry.getSubMenu() != null)
			{
				invokeForSession(expectedSession, () -> openDestinationSubmenu(action));
			}
			else
			{
				invokeForSession(expectedSession,
					() -> activate(action.entry, action.originalOption));
			}
			return;
		}

		MenuEntry rootEntry = rootEntryFor(event);
		if (rootEntry != null)
		{
			event.consume();
			suppressNextTyped = true;
			if (rootEntry.getSubMenu() != null)
			{
				invokeForSession(expectedSession, () -> openRootSubmenu(rootEntry));
			}
			else
			{
				invokeForSession(expectedSession,
					() -> activate(rootEntry, baseOption(rootEntry)));
			}
		}
	}

	@Override
	public void keyReleased(KeyEvent event)
	{
		// KEY_TYPED is delivered between press and release. Clearing here avoids
		// a function-key binding swallowing an unrelated character typed later.
		suppressNextTyped = false;
	}

	@Override
	public void keyTyped(KeyEvent event)
	{
		if (suppressNextTyped)
		{
			event.consume();
			suppressNextTyped = false;
		}
	}

	@Override
	public MouseEvent mousePressed(MouseEvent event)
	{
		long expectedSession = menuSession;
		// A new press cannot belong to an older page-control click sequence.
		suppressPageControlRelease = false;
		suppressPageControlClick = false;
		if (event.getButton() != MouseEvent.BUTTON1)
		{
			return event;
		}

		PageNavigation navigation = pageNavigationAt(mousePoint(event));
		if (navigation == null)
		{
			return event;
		}

		event.consume();
		suppressPageControlRelease = true;
		suppressPageControlClick = true;
		invokeForSession(expectedSession, () -> performPageNavigation(navigation));
		return event;
	}

	@Override
	public MouseEvent mouseReleased(MouseEvent event)
	{
		if (suppressPageControlRelease && event.getButton() == MouseEvent.BUTTON1)
		{
			event.consume();
			suppressPageControlRelease = false;
		}
		return event;
	}

	@Override
	public MouseEvent mouseClicked(MouseEvent event)
	{
		if (suppressPageControlClick && event.getButton() == MouseEvent.BUTTON1)
		{
			event.consume();
			suppressPageControlClick = false;
		}
		return event;
	}

	@Override
	public MouseWheelEvent mouseWheelMoved(MouseWheelEvent event)
	{
		long expectedSession = menuSession;
		int rotation = event.getWheelRotation();
		if (rotation == 0)
		{
			return event;
		}

		PageNavigation navigation = wheelNavigationAt(
			mousePoint(event), rotation > 0 ? 1 : -1);
		if (navigation == null)
		{
			return event;
		}

		event.consume();
		if (navigation.amount != 0)
		{
			invokeForSession(expectedSession, () -> performPageNavigation(navigation));
		}
		return event;
	}

	@Override
	public MouseEvent mouseEntered(MouseEvent event)
	{
		if (rootEntries != null && client.isMenuOpen())
		{
			updateHoveredMenuPath(mousePoint(event));
		}
		return event;
	}

	@Override
	public MouseEvent mouseExited(MouseEvent event)
	{
		clearHoveredMenuPath();
		return event;
	}

	@Override
	public MouseEvent mouseDragged(MouseEvent event)
	{
		if (rootEntries != null && client.isMenuOpen())
		{
			updateHoveredMenuPath(mousePoint(event));
		}
		return event;
	}

	@Override
	public MouseEvent mouseMoved(MouseEvent event)
	{
		if (rootEntries != null && client.isMenuOpen())
		{
			updateHoveredMenuPath(mousePoint(event));
		}
		else
		{
			clearHoveredMenuPath();
		}
		return event;
	}

	private static Point mousePoint(MouseEvent event)
	{
		return new Point(event.getX(), event.getY());
	}

	private PageNavigation pageNavigationAt(Point mouse)
	{
		if (rootEntries == null || !client.isMenuOpen())
		{
			return null;
		}
		Menu hoveredMenu = hoveredMenuAt(mouse);
		MenuEntry hoveredEntry = hoveredEntryAt(hoveredMenu, mouse);
		return pageNavigations.get(hoveredEntry);
	}

	private PageNavigation wheelNavigationAt(Point mouse, int amount)
	{
		if (rootEntries == null || !client.isMenuOpen())
		{
			return null;
		}
		if (activeRootEntry != null)
		{
			if (!contains(client.getMenu(), mouse) || submenuPageCount <= 1)
			{
				return null;
			}
			boolean canMove = amount < 0
				? submenuPage > 0
				: submenuPage + 1 < submenuPageCount;
			return new PageNavigation(null, canMove ? amount : 0);
		}

		NativeMenuState state = hoveredNativeMenuState(mouse);
		if (state == null || state.pageCount <= 1)
		{
			return null;
		}
		boolean canMove = amount < 0
			? state.page > 0
			: state.page + 1 < state.pageCount;
		return new PageNavigation(state, canMove ? amount : 0);
	}

	private void performPageNavigation(PageNavigation navigation)
	{
		if (navigation.nativeState == null)
		{
			changePage(navigation.amount);
		}
		else
		{
			changeNativePage(navigation.nativeState, navigation.amount);
		}
	}

	private void invokeForSession(long expectedSession, Runnable action)
	{
		clientThread.invokeLater(() ->
		{
			if (expectedSession == menuSession)
			{
				action.run();
			}
		});
	}

	private void openRootSubmenu(MenuEntry rootEntry)
	{
		selectRootSubmenu(rootEntry);
		showCurrentSubmenu();
	}

	private void selectRootSubmenu(MenuEntry rootEntry)
	{
		submenuPath.clear();
		submenuPage = 0;
		activeRootEntry = rootEntry;
		submenuPath.addLast(rootEntry);
		loadDestinationBindings(rootEntry.getSubMenu());
	}

	private void selectDestinationSubmenu(DestinationAction action)
	{
		if (activeRootEntry != action.rootEntry)
		{
			submenuPath.clear();
			activeRootEntry = action.rootEntry;
		}
		submenuPath.addLast(action.entry);
		submenuPage = 0;
		loadDestinationBindings(action.entry.getSubMenu());
	}

	private void openDestinationSubmenu(DestinationAction action)
	{
		selectDestinationSubmenu(action);
		showCurrentSubmenu();
	}

	private void loadDestinationBindings(Menu menu)
	{
		destinationsByKey.clear();
		Map<Keybind, DestinationAction> cached = nativeBindingsByMenu.get(menu);
		if (cached != null)
		{
			destinationsByKey.putAll(cached);
		}
	}

	private void showCurrentSubmenu()
	{
		if (rootEntries == null || !client.isMenuOpen())
		{
			clearSession();
			return;
		}
		clearSyntheticPageIndicators();

		MenuEntry submenuEntry = submenuPath.peekLast();
		Menu submenu = submenuEntry == null ? null : submenuEntry.getSubMenu();
		if (submenu == null)
		{
			return;
		}

		NativeMenuState nativeState = nativeMenuStates.get(submenu);
		MenuEntry[] submenuEntries = nativeState == null
			? submenu.getMenuEntries()
			: nativeState.originalEntries;
		if (submenuEntries == null)
		{
			return;
		}
		Map<MenuEntry, Keybind> shortcutByEntry = shortcutBindingsByMenu.computeIfAbsent(
			submenu, ignored -> allocateShortcuts(submenuEntries));
		loadDestinationBindings(submenu);

		List<MenuEntry> sourceEntries = new ArrayList<>();
		for (MenuEntry source : submenuEntries)
		{
			if (source.getType() == MenuAction.CANCEL)
			{
				continue;
			}
			sourceEntries.add(source);
		}

		boolean showCancel = cancelEntry != null;
		int rowLimit = syntheticMenuRowLimit();
		int unpagedCapacity = rowLimit - (showCancel ? 1 : 0);
		int pageCapacity = sourceEntries.size() <= unpagedCapacity
			? Math.max(1, unpagedCapacity)
			: Math.max(1, unpagedCapacity - 2);
		submenuPageCount = Math.max(1,
			(sourceEntries.size() + pageCapacity - 1) / pageCapacity);
		submenuPage = Math.max(0, Math.min(submenuPage, submenuPageCount - 1));
		int toIndex = Math.max(0,
			sourceEntries.size() - submenuPage * pageCapacity);
		int fromIndex = Math.max(0, toIndex - pageCapacity);

		List<MenuEntry> visibleEntries = new ArrayList<>();
		Color submenuColor = colorFor(rootActions.get(activeRootEntry));
		if (showCancel)
		{
			visibleEntries.add(cancelEntry);
		}
		if (submenuPage > 0)
		{
			addSyntheticPageIndicator(visibleEntries, PREVIOUS_PAGE, -1);
		}
		if (submenuPage + 1 < submenuPageCount)
		{
			addSyntheticPageIndicator(visibleEntries, NEXT_PAGE, 1);
		}
		for (MenuEntry source : sourceEntries.subList(fromIndex, toIndex))
		{
			Keybind shortcut = shortcutByEntry.get(source);
			String originalOption = baseOption(source);
			String nestedIndicator = source.getSubMenu() == null ? "" : " >";
			String displayOption = shortcut == null
				? originalOption
				: hintText(shortcut.toString(), originalOption, submenuColor);
			displayOption += nestedIndicator;
			MenuEntry displayEntry = copyToRootMenu(source, displayOption);
			if (source.getSubMenu() != null)
			{
				displayEntry.setType(MenuAction.RUNELITE);
			}
			visibleEntries.add(displayEntry);
		}
		client.getMenu().setMenuEntries(visibleEntries.toArray(new MenuEntry[0]));
	}

	private int syntheticMenuRowLimit()
	{
		int canvasHeight = client.getCanvasHeight();
		if (canvasHeight <= 0)
		{
			return MAX_SYNTHETIC_MENU_ROWS;
		}
		int availableHeight = canvasHeight - Math.max(0, client.getMenu().getMenuY()) - 8;
		int availableRows = (availableHeight - MENU_HEADER_HEIGHT) / MENU_ENTRY_HEIGHT;
		return Math.max(MIN_SYNTHETIC_MENU_ROWS,
			Math.min(MAX_SYNTHETIC_MENU_ROWS, availableRows));
	}

	private static MenuEntry pageNavigationEntry(Menu menu, String option)
	{
		MenuEntry entry = menu.createMenuEntry(-1);
		entry.setOption(option);
		entry.setTarget("");
		entry.setType(MenuAction.RUNELITE);
		return entry;
	}

	private void addSyntheticPageIndicator(
		List<MenuEntry> visibleEntries,
		String option,
		int amount)
	{
		MenuEntry indicator = pageNavigationEntry(client.getMenu(), option);
		syntheticPageIndicators.add(indicator);
		pageNavigations.put(indicator, new PageNavigation(null, amount));
		visibleEntries.add(indicator);
	}

	private void clearSyntheticPageIndicators()
	{
		for (MenuEntry indicator : syntheticPageIndicators)
		{
			pageNavigations.remove(indicator);
			removeMenuEntryIfPresent(client.getMenu(), indicator);
		}
		syntheticPageIndicators.clear();
	}

	private void changePage(int amount)
	{
		if (activeRootEntry == null)
		{
			return;
		}
		int target = Math.max(0, Math.min(submenuPage + amount, submenuPageCount - 1));
		if (target != submenuPage)
		{
			submenuPage = target;
			showCurrentSubmenu();
		}
	}

	private Map<MenuEntry, Keybind> allocateShortcuts(MenuEntry[] submenuEntries)
	{
		List<MenuEntry> actionable = new ArrayList<>();
		List<String> labels = new ArrayList<>();
		// Menu arrays are reversed: walk backwards to allocate keys top-to-bottom.
		for (int index = submenuEntries.length - 1; index >= 0; index--)
		{
			MenuEntry entry = submenuEntries[index];
			if (entry.getType() == MenuAction.CANCEL || isIgnoredActionLabel(baseOption(entry)))
			{
				continue;
			}
			actionable.add(entry);
			labels.add(baseOption(entry));
		}

		Map<MenuEntry, Keybind> shortcutByEntry = new IdentityHashMap<>();
		Set<Keybind> usedBindings = new LinkedHashSet<>();
		Set<Character> reservedCharacters = reservedDestinationKeys();
		List<String> automaticLabels = new ArrayList<>();
		List<MenuEntry> automaticEntries = new ArrayList<>();
		// Shared actions (Home, Crafting Guild, etc.) take priority if a user
		// assigns the same key to a nested-only action in the same menu.
		for (int priority = 0; priority < 2; priority++)
		{
			for (int index = 0; index < actionable.size(); index++)
			{
				String label = labels.get(index);
				if ((priority == 0) != isSharedActionLabel(label))
				{
					continue;
				}
				Keybind configured = configuredKeyForLabel(label);
				if (configured == null)
				{
					automaticLabels.add(label);
					automaticEntries.add(actionable.get(index));
				}
				else if (!Keybind.NOT_SET.equals(configured)
					&& !isNavigationBinding(configured)
					&& !containsConflictingBinding(usedBindings, configured))
				{
					shortcutByEntry.put(actionable.get(index), configured);
					usedBindings.add(configured);
					reserveCharacter(configured, reservedCharacters);
				}
				else if (!Keybind.NOT_SET.equals(configured))
				{
					automaticLabels.add(label);
					automaticEntries.add(actionable.get(index));
				}
			}
		}

		List<Character> automaticShortcuts = ShortcutAllocator.allocateAll(
			automaticLabels, reservedCharacters);
		for (int index = 0; index < automaticEntries.size(); index++)
		{
			Character shortcut = automaticShortcuts.get(index);
			if (shortcut != null)
			{
				shortcutByEntry.put(automaticEntries.get(index),
					new Keybind(KeyEvent.getExtendedKeyCodeForChar(shortcut), 0));
			}
		}

		return shortcutByEntry;
	}

	private static boolean isSharedActionLabel(String label)
	{
		switch (ShortcutAllocator.normalize(label))
		{
			case "teleports":
			case "home":
			case "crafting guild":
			case "guild teleports":
			case "skilling areas":
			case "poh portals":
			case "spellbook":
			case "features":
				return true;
			default:
				return false;
		}
	}

	private static boolean isIgnoredActionLabel(String label)
	{
		String normalized = ShortcutAllocator.normalize(label);
		return "wear".equals(normalized)
			|| "use".equals(normalized)
			|| "drop".equals(normalized)
			|| "remove".equals(normalized)
			|| "examine".equals(normalized);
	}

	private void decorateNativeSubmenu(MenuEntry rootEntry, Menu submenu, RootAction rootAction)
	{
		MenuEntry[] entries = submenu.getMenuEntries();
		if (entries == null)
		{
			return;
		}
		Map<MenuEntry, Keybind> shortcuts = allocateShortcuts(entries);
		shortcutBindingsByMenu.put(submenu, shortcuts);
		Map<Keybind, DestinationAction> actions = new LinkedHashMap<>();
		Color color = colorFor(rootAction);

		for (MenuEntry entry : entries)
		{
			if (entry.getType() == MenuAction.CANCEL)
			{
				continue;
			}
			String originalOption = baseOption(entry);
			Keybind shortcut = shortcuts.get(entry);
			if (shortcut != null)
			{
				setHint(entry, shortcut.toString(), color);
				actions.put(shortcut, new DestinationAction(entry, originalOption, rootEntry));
			}
			Menu nested = entry.getSubMenu();
			if (nested != null)
			{
				decorateNativeSubmenu(rootEntry, nested, rootAction);
			}
		}
		nativeBindingsByMenu.put(submenu, actions);

		NativeMenuState state = NativeMenuState.create(submenu, entries);
		if (state != null)
		{
			nativeMenuStates.put(submenu, state);
			showNativePage(state);
		}
	}

	private void showNativePage(NativeMenuState state)
	{
		clearNativePageIndicators(state);

		int toIndex = Math.max(0,
			state.sourceEntries.size() - state.page * state.pageCapacity);
		int fromIndex = Math.max(0, toIndex - state.pageCapacity);
		List<MenuEntry> visible = new ArrayList<>(state.cancelEntries);
		if (state.page > 0)
		{
			addNativePageIndicator(state, visible, PREVIOUS_PAGE, -1);
		}
		if (state.page + 1 < state.pageCount)
		{
			addNativePageIndicator(state, visible, NEXT_PAGE, 1);
		}
		visible.addAll(state.sourceEntries.subList(fromIndex, toIndex));
		state.menu.setMenuEntries(visible.toArray(new MenuEntry[0]));
	}

	private void clearNativePageIndicators(NativeMenuState state)
	{
		for (MenuEntry indicator : state.pageIndicators)
		{
			pageNavigations.remove(indicator);
			removeMenuEntryIfPresent(state.menu, indicator);
		}
		state.pageIndicators.clear();
	}

	private static void removeMenuEntryIfPresent(Menu menu, MenuEntry entry)
	{
		// Menu#createMenuEntry attaches the entry to the live menu. Dropping our
		// reference does not detach it, so repeated page renders otherwise stack
		// old PgUp/PgDn rows.
		MenuEntry[] entries = menu.getMenuEntries();
		if (entries == null)
		{
			return;
		}
		for (MenuEntry current : entries)
		{
			if (current == entry)
			{
				menu.removeMenuEntry(entry);
				return;
			}
		}
	}

	private void addNativePageIndicator(
		NativeMenuState state,
		List<MenuEntry> visible,
		String option,
		int amount)
	{
		MenuEntry indicator = pageNavigationEntry(state.menu, option);
		state.pageIndicators.add(indicator);
		pageNavigations.put(indicator, new PageNavigation(state, amount));
		visible.add(indicator);
	}

	private void changeNativePage(NativeMenuState state, int amount)
	{
		if (rootEntries == null || state == null)
		{
			return;
		}
		int target = Math.max(0, Math.min(state.page + amount, state.pageCount - 1));
		if (target != state.page)
		{
			state.page = target;
			showNativePage(state);
		}
	}

	private void goBack()
	{
		submenuPage = 0;
		if (submenuPath.size() <= 1)
		{
			showRoot();
			return;
		}
		submenuPath.removeLast();
		showCurrentSubmenu();
	}

	private MenuEntry copyToRootMenu(MenuEntry source, String option)
	{
		MenuEntry copy = client.getMenu().createMenuEntry(-1);
		copy.setOption(option);
		copy.setTarget(source.getTarget());
		copy.setIdentifier(source.getIdentifier());
		copy.setType(source.getType());
		copy.setParam0(source.getParam0());
		copy.setParam1(source.getParam1());
		copy.setItemId(source.getItemId());
		copy.setWorldViewId(source.getWorldViewId());
		copy.setForceLeftClick(source.isForceLeftClick());
		copy.setDeprioritized(source.isDeprioritized());
		if (source.getSubMenu() == null && source.onClick() != null)
		{
			copy.onClick(source.onClick());
		}
		return copy;
	}

	private void showRoot()
	{
		if (rootEntries == null || !client.isMenuOpen())
		{
			clearSession();
			return;
		}
		activeRootEntry = null;
		submenuPage = 0;
		submenuPageCount = 1;
		clearSyntheticPageIndicators();
		submenuPath.clear();
		destinationsByKey.clear();
		client.getMenu().setMenuEntries(rootEntries);
	}

	private void activate(MenuEntry entry, String originalOption)
	{
		if (rootEntries == null || !client.isMenuOpen())
		{
			clearSession();
			return;
		}

		clearSessionAfterActivation();
		client.menuAction(
			entry.getParam0(),
			entry.getParam1(),
			entry.getType(),
			entry.getIdentifier(),
			entry.getItemId(),
			originalOption,
			entry.getTarget());
	}

	private MenuEntry rootEntryFor(KeyEvent event)
	{
		for (Map.Entry<MenuEntry, Keybind> root : rootBindings.entrySet())
		{
			Keybind binding = root.getValue();
			if (binding.matches(event) || matchesNumpadAlias(binding, event))
			{
				return root.getKey();
			}
		}
		return null;
	}

	private DestinationAction destinationFor(KeyEvent event)
	{
		for (Map.Entry<Keybind, DestinationAction> destination : destinationsByKey.entrySet())
		{
			Keybind binding = destination.getKey();
			if (binding.matches(event) || matchesNumpadAlias(binding, event))
			{
				return destination.getValue();
			}
		}
		return null;
	}

	private DestinationAction hoveredDestinationFor(KeyEvent event)
	{
		Menu targetMenu = hoveredActionMenu();
		Map<Keybind, DestinationAction> bindings = nativeBindingsByMenu.get(targetMenu);
		if (bindings == null)
		{
			return null;
		}
		for (Map.Entry<Keybind, DestinationAction> binding : bindings.entrySet())
		{
			if (binding.getKey().matches(event) || matchesNumpadAlias(binding.getKey(), event))
			{
				return binding.getValue();
			}
		}
		return null;
	}

	private NativeMenuState hoveredNativeMenuState()
	{
		return hoveredNativeMenuState(client.getMouseCanvasPosition());
	}

	private NativeMenuState hoveredNativeMenuState(Point mouse)
	{
		return nativeMenuStates.get(hoveredActionMenu(mouse));
	}

	private Menu hoveredActionMenu()
	{
		return hoveredActionMenu(client.getMouseCanvasPosition());
	}

	private Menu hoveredActionMenu(Point mouse)
	{
		Menu hoveredMenu = hoveredMenuAt(mouse);
		if (hoveredMenu == null)
		{
			return null;
		}

		MenuEntry hoveredEntry = hoveredEntryAt(hoveredMenu, mouse);
		return hoveredEntry != null && hoveredEntry.getSubMenu() != null
			? hoveredEntry.getSubMenu()
			: hoveredMenu;
	}

	private Menu hoveredMenuAt(Point mouse)
	{
		Menu rootMenu = client.getMenu();
		if (rootMenu == null || mouse == null)
		{
			return null;
		}
		updateHoveredMenuPath(mouse);
		if (contains(rootMenu, mouse))
		{
			return rootMenu;
		}

		synchronized (hoveredMenuPath)
		{
			for (int index = hoveredMenuPath.size() - 1; index >= 0; index--)
			{
				Menu menu = hoveredMenuPath.get(index);
				if (contains(menu, mouse))
				{
					return menu;
				}
			}
		}
		return null;
	}

	private void updateHoveredMenuPath(Point mouse)
	{
		Menu rootMenu = client.getMenu();
		if (rootMenu == null || mouse == null)
		{
			clearHoveredMenuPath();
			return;
		}
		if (contains(rootMenu, mouse))
		{
			MenuEntry rootEntry = hoveredEntryAt(rootMenu, mouse);
			Menu submenu = rootEntry == null ? null : rootEntry.getSubMenu();
			synchronized (hoveredMenuPath)
			{
				hoveredMenuPath.clear();
				if (submenu != null)
				{
					hoveredMenuPath.add(submenu);
				}
			}
			return;
		}

		synchronized (hoveredMenuPath)
		{
			int activeIndex = -1;
			for (int index = hoveredMenuPath.size() - 1; index >= 0; index--)
			{
				if (contains(hoveredMenuPath.get(index), mouse))
				{
					activeIndex = index;
					break;
				}
			}
			if (activeIndex < 0)
			{
				Menu uniqueSubmenu = uniqueRootSubmenuAt(rootMenu, mouse);
				if (uniqueSubmenu == null)
				{
					// Keep the last native submenu path while crossing the edge
					// between adjacent menus. Hit-testing still requires the
					// pointer to be inside that path before consuming input.
					return;
				}
				hoveredMenuPath.clear();
				hoveredMenuPath.add(uniqueSubmenu);
				activeIndex = 0;
			}

			while (hoveredMenuPath.size() > activeIndex + 1)
			{
				hoveredMenuPath.remove(hoveredMenuPath.size() - 1);
			}
			Menu activeMenu = hoveredMenuPath.get(activeIndex);
			MenuEntry hoveredEntry = hoveredEntryAt(activeMenu, mouse);
			Menu child = hoveredEntry == null ? null : hoveredEntry.getSubMenu();
			if (child != null)
			{
				hoveredMenuPath.add(child);
			}
		}
	}

	private static Menu uniqueRootSubmenuAt(Menu rootMenu, Point mouse)
	{
		MenuEntry[] entries = rootMenu.getMenuEntries();
		if (entries == null)
		{
			return null;
		}
		Menu candidate = null;
		for (MenuEntry entry : entries)
		{
			Menu submenu = entry.getSubMenu();
			if (!contains(submenu, mouse))
			{
				continue;
			}
			if (candidate != null && candidate != submenu)
			{
				return null;
			}
			candidate = submenu;
		}
		return candidate;
	}

	private void clearHoveredMenuPath()
	{
		synchronized (hoveredMenuPath)
		{
			hoveredMenuPath.clear();
		}
	}

	private static boolean contains(Menu menu, Point point)
	{
		if (menu == null || point == null)
		{
			return false;
		}
		int width = menu.getMenuWidth();
		int height = menu.getMenuHeight();
		return width > 0 && height > 0
			&& point.getX() > menu.getMenuX()
			&& point.getX() < menu.getMenuX() + width
			&& point.getY() > menu.getMenuY()
			&& point.getY() < menu.getMenuY() + height;
	}

	private static MenuEntry hoveredEntryAt(Menu menu, Point mouse)
	{
		if (menu == null || mouse == null)
		{
			return null;
		}
		MenuEntry[] entries = menu.getMenuEntries();
		if (entries == null)
		{
			return null;
		}
		int offset = mouse.getY() - menu.getMenuY() - MENU_HEADER_HEIGHT;
		if (offset < 0)
		{
			return null;
		}
		int index = entries.length - 1 - offset / MENU_ENTRY_HEIGHT;
		return index >= 0 && index < entries.length ? entries[index] : null;
	}

	private Keybind configuredKeyForLabel(String label)
	{
		ConfiguredAction action = ConfiguredAction.fromLabel(label);
		return action == null ? null : action.key(config);
	}

	private void applyNestedPreset(String preset)
	{
		if (preset == null)
		{
			return;
		}
		for (String token : preset.split("[,;\\n]"))
		{
			String[] pair = token.split("=", 2);
			if (pair.length != 2)
			{
				continue;
			}
			ConfiguredAction action = ConfiguredAction.fromSharedLabel(pair[0]);
			Keybind keybind = parsePresetKey(pair[1]);
			if (action != null && keybind != null)
			{
				configManager.setConfiguration(MaxCapeHotkeysConfig.GROUP,
					action.configKey, keybind);
			}
		}
	}

	private String exportNestedPreset()
	{
		List<String> values = new ArrayList<>();
		for (ConfiguredAction action : ConfiguredAction.values())
		{
			if (action.shareable)
			{
				Keybind keybind = action.key(config);
				values.add(action.label + "="
					+ (keybind == null ? Keybind.NOT_SET : keybind));
			}
		}
		return String.join(", ", values);
	}

	private static Keybind parsePresetKey(String value)
	{
		String text = value == null ? "" : value.trim();
		if (text.isEmpty())
		{
			return null;
		}
		if ("not set".equalsIgnoreCase(text) || "none".equalsIgnoreCase(text))
		{
			return Keybind.NOT_SET;
		}

		int modifiers = 0;
		String keyText = null;
		for (String part : text.split("\\+"))
		{
			String token = part.trim();
			if (token.isEmpty())
			{
				return null;
			}
			if ("ctrl".equalsIgnoreCase(token) || "control".equalsIgnoreCase(token))
			{
				modifiers |= InputEvent.CTRL_DOWN_MASK;
			}
			else if ("alt".equalsIgnoreCase(token))
			{
				modifiers |= InputEvent.ALT_DOWN_MASK;
			}
			else if ("shift".equalsIgnoreCase(token))
			{
				modifiers |= InputEvent.SHIFT_DOWN_MASK;
			}
			else if ("meta".equalsIgnoreCase(token) || "windows".equalsIgnoreCase(token))
			{
				modifiers |= InputEvent.META_DOWN_MASK;
			}
			else
			{
				if (keyText != null)
				{
					return null;
				}
				keyText = token;
			}
		}
		if (keyText == null)
		{
			return null;
		}

		int keyCode = KeyEvent.VK_UNDEFINED;
		if (keyText != null && keyText.length() == 1)
		{
			keyCode = KeyEvent.getExtendedKeyCodeForChar(keyText.charAt(0));
		}
		else if (keyText != null)
		{
			for (int candidate = 0; candidate <= 1024; candidate++)
			{
				if (KeyEvent.getKeyText(candidate).equalsIgnoreCase(keyText))
				{
					keyCode = candidate;
					break;
				}
			}
		}
		return keyCode == KeyEvent.VK_UNDEFINED ? null : new Keybind(keyCode, modifiers);
	}

	private static void reserveCharacter(Keybind binding, Set<Character> reserved)
	{
		if (binding.getModifiers() != 0)
		{
			return;
		}
		int keyCode = normalizeKeyCode(binding.getKeyCode());
		if ((keyCode >= KeyEvent.VK_A && keyCode <= KeyEvent.VK_Z)
			|| (keyCode >= KeyEvent.VK_0 && keyCode <= KeyEvent.VK_9))
		{
			reserved.add(Character.toUpperCase((char) keyCode));
		}
	}

	private static boolean isActualMaxCape(MenuEntry entry)
	{
		return entry != null && (isBaseMaxCapeId(entry.getItemId())
			|| "max cape".equals(ShortcutAllocator.normalize(entry.getTarget())));
	}

	private boolean isBaseMaxCapeEquipped()
	{
		ItemContainer equipment = client.getItemContainer(WORN);
		if (equipment == null)
		{
			return false;
		}
		Item cape = equipment.getItem(EquipmentInventorySlot.CAPE.getSlotIdx());
		return cape != null && isBaseMaxCapeId(cape.getId());
	}

	private static boolean isBaseMaxCapeId(int itemId)
	{
		return itemId == SKILLCAPE_MAX || itemId == SKILLCAPE_MAX_WORN;
	}

	private static MenuContext detectMenuContext(MenuEntry[] entries, boolean maxCapeEquipped)
	{
		if (entries == null || entries.length == 0)
		{
			return null;
		}
		boolean hasActualMaxCapeEntry = false;
		boolean hasDistinctiveEquippedAction = false;
		Set<RootAction> equippedActions = new LinkedHashSet<>();
		for (MenuEntry entry : entries)
		{
			hasActualMaxCapeEntry |= isActualMaxCape(entry);
			RootAction action = RootAction.fromOption(MenuContext.EQUIPPED,
				logicalOption(entry == null ? null : entry.getOption()));
			if (action != null)
			{
				equippedActions.add(action);
				hasDistinctiveEquippedAction |= action == RootAction.EQUIPPED_CRAFTING_GUILD
					|| action == RootAction.EQUIPPED_GUILD_TELEPORTS
					|| action == RootAction.EQUIPPED_SKILLING_AREAS
					|| action == RootAction.EQUIPPED_POH_PORTALS;
			}
		}
		if (hasDistinctiveEquippedAction
			&& (hasActualMaxCapeEntry || (maxCapeEquipped && equippedActions.size() >= 2)))
		{
			return MenuContext.EQUIPPED;
		}

		for (MenuEntry entry : entries)
		{
			if (!isActualMaxCape(entry))
			{
				continue;
			}
			String option = ShortcutAllocator.normalize(
				logicalOption(entry == null ? null : entry.getOption()));
			if ("teleports".equals(option)
				|| "spellbook".equals(option)
				|| "features".equals(option)
				|| "wear".equals(option)
				|| "drop".equals(option))
			{
				return MenuContext.INVENTORY;
			}
		}
		return null;
	}

	private static boolean matchesNumpadAlias(Keybind binding, KeyEvent event)
	{
		if (event.getModifiersEx() != 0)
		{
			return false;
		}
		return binding.getModifiers() == 0
			&& binding.getKeyCode() >= KeyEvent.VK_0
			&& binding.getKeyCode() <= KeyEvent.VK_9
			&& event.getKeyCode() == KeyEvent.VK_NUMPAD0 + binding.getKeyCode() - KeyEvent.VK_0;
	}

	private void resolveRootBindings()
	{
		Set<Keybind> used = new LinkedHashSet<>();
		List<MenuEntry> fallbackEntries = new ArrayList<>();
		List<String> fallbackLabels = new ArrayList<>();

		// Resolve in the stable settings order rather than the client menu-array
		// order, which is reversed and may change as Jagex adds actions.
		for (RootAction action : RootAction.values())
		{
			for (Map.Entry<MenuEntry, RootAction> candidate : rootActions.entrySet())
			{
				if (candidate.getValue() != action)
				{
					continue;
				}
				Keybind configured = rootKey(action);
				if (configured == null || Keybind.NOT_SET.equals(configured))
				{
					continue;
				}
				if (isNavigationBinding(configured)
					|| containsConflictingBinding(used, configured))
				{
					fallbackEntries.add(candidate.getKey());
					fallbackLabels.add(baseOption(candidate.getKey()));
				}
				else
				{
					rootBindings.put(candidate.getKey(), configured);
					used.add(configured);
				}
			}
		}

		Set<Character> reserved = new LinkedHashSet<>();
		reserved.add('0');
		for (Keybind binding : used)
		{
			reserveCharacter(binding, reserved);
		}
		List<Character> fallbacks = ShortcutAllocator.allocateAll(fallbackLabels, reserved);
		for (int index = 0; index < fallbackEntries.size(); index++)
		{
			Character fallback = fallbacks.get(index);
			if (fallback != null)
			{
				rootBindings.put(fallbackEntries.get(index),
					new Keybind(KeyEvent.getExtendedKeyCodeForChar(fallback), 0));
			}
		}
	}

	private static boolean containsConflictingBinding(Set<Keybind> bindings, Keybind candidate)
	{
		for (Keybind binding : bindings)
		{
			if (bindingsConflict(binding, candidate))
			{
				return true;
			}
		}
		return false;
	}

	private static boolean bindingsConflict(Keybind first, Keybind second)
	{
		return first != null && second != null
			&& first.getModifiers() == second.getModifiers()
			&& normalizeKeyCode(first.getKeyCode()) == normalizeKeyCode(second.getKeyCode());
	}

	private static boolean isNavigationBinding(Keybind binding)
	{
		if (binding == null || binding.getModifiers() != 0)
		{
			return false;
		}
		int keyCode = normalizeKeyCode(binding.getKeyCode());
		return keyCode == KeyEvent.VK_0
			|| keyCode == KeyEvent.VK_BACK_SPACE
			|| keyCode == KeyEvent.VK_PAGE_UP
			|| keyCode == KeyEvent.VK_PAGE_DOWN;
	}

	private Keybind rootKey(RootAction action)
	{
		return action.configuredAction.key(config);
	}

	private Set<Character> reservedDestinationKeys()
	{
		Set<Character> reserved = new LinkedHashSet<>();
		reserved.add('0');
		for (Keybind binding : rootBindings.values())
		{
			reserveCharacter(binding, reserved);
		}
		return reserved;
	}

	private void setHint(MenuEntry entry, String shortcut, Color color)
	{
		String original = originalOptions.computeIfAbsent(entry,
			ignored -> entry.getOption() == null ? "" : entry.getOption());
		entry.setOption(hintText(shortcut, logicalOption(original), color));
	}

	private static String hintText(String shortcut, String original, Color color)
	{
		return "<col=" + colorHex(color) + ">[" + shortcut + "]</col> " + original;
	}

	private Color colorFor(RootAction action)
	{
		Color color = config.shortcutColor();
		if (!config.useIndividualColors() || action == null)
		{
			return color == null ? DEFAULT_HINT_COLOR : color;
		}

		switch (action)
		{
			case INVENTORY_TELEPORTS:
				color = config.teleportsColor();
				break;
			case INVENTORY_SPELLBOOK:
				color = config.spellbookColor();
				break;
			case INVENTORY_FEATURES:
				color = config.featuresColor();
				break;
			case EQUIPPED_HOME:
				color = config.homeColor();
				break;
			case EQUIPPED_CRAFTING_GUILD:
				color = config.craftingGuildColor();
				break;
			case EQUIPPED_GUILD_TELEPORTS:
				color = config.guildTeleportsColor();
				break;
			case EQUIPPED_SKILLING_AREAS:
				color = config.skillingAreasColor();
				break;
			case EQUIPPED_POH_PORTALS:
				color = config.pohPortalsColor();
				break;
			case EQUIPPED_SPELLBOOK:
				color = config.spellbookColor();
				break;
			case EQUIPPED_FEATURES:
				color = config.featuresColor();
				break;
			default:
				color = config.shortcutColor();
		}
		return color == null ? DEFAULT_HINT_COLOR : color;
	}

	private static String colorHex(Color color)
	{
		String value = Integer.toHexString(color.getRGB() & 0xFFFFFF);
		return "000000".substring(value.length()) + value;
	}

	private String baseOption(MenuEntry entry)
	{
		if (entry == null)
		{
			return "";
		}
		return logicalOption(originalOptions.getOrDefault(entry, entry.getOption()));
	}

	private void clearSession()
	{
		clearSession(true);
	}

	private void clearSessionAfterActivation()
	{
		clearSession(false);
	}

	private void clearSession(boolean resetTypedSuppression)
	{
		menuSession++;
		synchronized (nativeMenuStates)
		{
			for (NativeMenuState state : nativeMenuStates.values())
			{
				clearNativePageIndicators(state);
				state.menu.setMenuEntries(state.originalEntries);
			}
			nativeMenuStates.clear();
		}
		for (Map.Entry<MenuEntry, String> option : originalOptions.entrySet())
		{
			option.getKey().setOption(option.getValue());
		}
		originalOptions.clear();
		rootActions.clear();
		rootBindings.clear();
		destinationsByKey.clear();
		nativeBindingsByMenu.clear();
		shortcutBindingsByMenu.clear();
		clearSyntheticPageIndicators();
		pageNavigations.clear();
		clearHoveredMenuPath();
		submenuPath.clear();
		rootEntries = null;
		cancelEntry = null;
		activeRootEntry = null;
		submenuPage = 0;
		submenuPageCount = 1;
		if (resetTypedSuppression)
		{
			suppressNextTyped = false;
		}
	}

	private static String logicalOption(String option)
	{
		if (option == null)
		{
			return "";
		}
		return LEADING_SHORTCUT_PATTERN.matcher(option).replaceFirst("");
	}

	private static int normalizeKeyCode(int keyCode)
	{
		if (keyCode >= KeyEvent.VK_NUMPAD0 && keyCode <= KeyEvent.VK_NUMPAD9)
		{
			return KeyEvent.VK_0 + keyCode - KeyEvent.VK_NUMPAD0;
		}
		return keyCode;
	}

	@Provides
	MaxCapeHotkeysConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(MaxCapeHotkeysConfig.class);
	}

	private enum MenuContext
	{
		INVENTORY,
		EQUIPPED
	}

	private enum ConfiguredAction
	{
		TELEPORTS("Teleports", "teleportsKey", false, MaxCapeHotkeysConfig::teleportsKey),
		HOME("Home", "homeKey", true, MaxCapeHotkeysConfig::homeKey),
		CRAFTING_GUILD("Crafting Guild", "craftingGuildKey", true,
			MaxCapeHotkeysConfig::craftingGuildKey),
		GUILD_TELEPORTS("Guild Teleports", "guildTeleportsKey", false,
			MaxCapeHotkeysConfig::guildTeleportsKey),
		SKILLING_AREAS("Skilling Areas", "skillingAreasKey", false,
			MaxCapeHotkeysConfig::skillingAreasKey),
		POH_PORTALS("POH Portals", "pohPortalsKey", false,
			MaxCapeHotkeysConfig::pohPortalsKey),
		SPELLBOOK("Spellbook", "spellbookKey", false, MaxCapeHotkeysConfig::spellbookKey),
		FEATURES("Features", "featuresKey", false, MaxCapeHotkeysConfig::featuresKey),
		WARRIORS_GUILD("Warrior's Guild", "warriorsGuildKey", true,
			MaxCapeHotkeysConfig::warriorsGuildKey, "Warriors Guild"),
		FISHING_GUILD("Fishing Guild", "fishingGuildKey", true,
			MaxCapeHotkeysConfig::fishingGuildKey, "Fishing Teleports"),
		FARMING_GUILD("Farming Guild", "farmingGuildKey", true,
			MaxCapeHotkeysConfig::farmingGuildKey),
		OTTOS_GROTTO("Otto's Grotto", "ottosGrottoKey", true,
			MaxCapeHotkeysConfig::ottosGrottoKey, "Ottos Grotto"),
		FELDIP_HILLS("Feldip Hills", "feldipHillsKey", true,
			MaxCapeHotkeysConfig::feldipHillsKey),
		BLACK_CHINCHOMPAS("Black chinchompas", "blackChinchompasKey", true,
			MaxCapeHotkeysConfig::blackChinchompasKey),
		HUNTER_GUILD("Hunter Guild", "hunterGuildKey", true,
			MaxCapeHotkeysConfig::hunterGuildKey),
		PANDEMONIUM("The Pandemonium", "pandemoniumKey", true,
			MaxCapeHotkeysConfig::pandemoniumKey, "Pandemonium"),
		RIMMINGTON("Rimmington", "rimmingtonKey", true, MaxCapeHotkeysConfig::rimmingtonKey),
		TAVERLEY("Taverley", "taverleyKey", true, MaxCapeHotkeysConfig::taverleyKey),
		POLLNIVNEACH("Pollnivneach", "pollnivneachKey", true,
			MaxCapeHotkeysConfig::pollnivneachKey),
		HOSIDIUS("Hosidius", "hosidiusKey", true, MaxCapeHotkeysConfig::hosidiusKey),
		ALDARIN("Aldarin", "aldarinKey", true, MaxCapeHotkeysConfig::aldarinKey),
		RELLEKKA("Rellekka", "rellekkaKey", true, MaxCapeHotkeysConfig::rellekkaKey),
		BRIMHAVEN("Brimhaven", "brimhavenKey", true, MaxCapeHotkeysConfig::brimhavenKey),
		YANILLE("Yanille", "yanilleKey", true, MaxCapeHotkeysConfig::yanilleKey),
		PRIFDDINAS("Prifddinas", "prifddinasKey", true, MaxCapeHotkeysConfig::prifddinasKey),
		BOAT("Boat", "boatKey", true, MaxCapeHotkeysConfig::boatKey),
		MAGIC_CAPE("Magic cape", "magicCapeKey", true, MaxCapeHotkeysConfig::magicCapeKey),
		STANDARD_SPELLBOOK("Standard spellbook", "standardSpellbookKey", true,
			MaxCapeHotkeysConfig::standardSpellbookKey, "Standard"),
		ANCIENT_SPELLBOOK("Ancient Magicks", "ancientSpellbookKey", true,
			MaxCapeHotkeysConfig::ancientSpellbookKey, "Ancient", "Ancient spellbook"),
		LUNAR_SPELLBOOK("Lunar spellbook", "lunarSpellbookKey", true,
			MaxCapeHotkeysConfig::lunarSpellbookKey, "Lunar"),
		ARCEUUS_SPELLBOOK("Arceuus spellbook", "arceuusSpellbookKey", true,
			MaxCapeHotkeysConfig::arceuusSpellbookKey, "Arceuus"),
		TELEPORT_BOAT("Teleport Boat", "teleportBoatKey", true,
			MaxCapeHotkeysConfig::teleportBoatKey, "Teleport Boat (Pandemonium)"),
		RENAME_BOAT("Rename Boat", "renameBoatKey", true,
			MaxCapeHotkeysConfig::renameBoatKey),
		SEARCH("Search", "searchKey", true, MaxCapeHotkeysConfig::searchKey),
		RING_OF_LIFE("Ring of Life", "ringOfLifeKey", true,
			MaxCapeHotkeysConfig::ringOfLifeKey),
		COMMUNE("Commune", "communeKey", true, MaxCapeHotkeysConfig::communeKey),
		STAMINA_BOOST("Stamina Boost", "staminaBoostKey", true,
			MaxCapeHotkeysConfig::staminaBoostKey),
		CHECK("Check", "checkKey", true, MaxCapeHotkeysConfig::checkKey);

		private static final Map<String, ConfiguredAction> BY_LABEL = new LinkedHashMap<>();

		static
		{
			for (ConfiguredAction action : values())
			{
				BY_LABEL.put(ShortcutAllocator.normalize(action.label), action);
				for (String alias : action.aliases)
				{
					BY_LABEL.put(ShortcutAllocator.normalize(alias), action);
				}
			}
		}

		private final String label;
		private final String configKey;
		private final boolean shareable;
		private final Function<MaxCapeHotkeysConfig, Keybind> keyProvider;
		private final String[] aliases;

		ConfiguredAction(
			String label,
			String configKey,
			boolean shareable,
			Function<MaxCapeHotkeysConfig, Keybind> keyProvider,
			String... aliases)
		{
			this.label = label;
			this.configKey = configKey;
			this.shareable = shareable;
			this.keyProvider = keyProvider;
			this.aliases = aliases;
		}

		private Keybind key(MaxCapeHotkeysConfig config)
		{
			return keyProvider.apply(config);
		}

		private static ConfiguredAction fromLabel(String label)
		{
			return BY_LABEL.get(ShortcutAllocator.normalize(label));
		}

		private static ConfiguredAction fromSharedLabel(String label)
		{
			ConfiguredAction action = fromLabel(label);
			return action != null && action.shareable ? action : null;
		}
	}

	private enum RootAction
	{
		INVENTORY_TELEPORTS(MenuContext.INVENTORY, ConfiguredAction.TELEPORTS),
		INVENTORY_SPELLBOOK(MenuContext.INVENTORY, ConfiguredAction.SPELLBOOK),
		INVENTORY_FEATURES(MenuContext.INVENTORY, ConfiguredAction.FEATURES),
		EQUIPPED_HOME(MenuContext.EQUIPPED, ConfiguredAction.HOME),
		EQUIPPED_CRAFTING_GUILD(MenuContext.EQUIPPED, ConfiguredAction.CRAFTING_GUILD),
		EQUIPPED_GUILD_TELEPORTS(MenuContext.EQUIPPED, ConfiguredAction.GUILD_TELEPORTS),
		EQUIPPED_SKILLING_AREAS(MenuContext.EQUIPPED, ConfiguredAction.SKILLING_AREAS),
		EQUIPPED_POH_PORTALS(MenuContext.EQUIPPED, ConfiguredAction.POH_PORTALS),
		EQUIPPED_SPELLBOOK(MenuContext.EQUIPPED, ConfiguredAction.SPELLBOOK),
		EQUIPPED_FEATURES(MenuContext.EQUIPPED, ConfiguredAction.FEATURES);

		private final MenuContext context;
		private final ConfiguredAction configuredAction;

		RootAction(MenuContext context, ConfiguredAction configuredAction)
		{
			this.context = context;
			this.configuredAction = configuredAction;
		}

		private static RootAction fromOption(MenuContext context, String option)
		{
			ConfiguredAction configured = ConfiguredAction.fromLabel(option);
			for (RootAction action : values())
			{
				if (action.context == context && action.configuredAction == configured)
				{
					return action;
				}
			}
			return null;
		}
	}

	private static final class DestinationAction
	{
		private final MenuEntry entry;
		private final String originalOption;
		private final MenuEntry rootEntry;

		private DestinationAction(MenuEntry entry, String originalOption, MenuEntry rootEntry)
		{
			this.entry = entry;
			this.originalOption = originalOption;
			this.rootEntry = rootEntry;
		}
	}

	private static final class NativeMenuState
	{
		private final Menu menu;
		private final MenuEntry[] originalEntries;
		private final List<MenuEntry> sourceEntries;
		private final List<MenuEntry> cancelEntries;
		private final List<MenuEntry> pageIndicators = new ArrayList<>();
		private final int pageCapacity;
		private final int pageCount;
		private volatile int page;

		private NativeMenuState(
			Menu menu,
			MenuEntry[] originalEntries,
			List<MenuEntry> sourceEntries,
			List<MenuEntry> cancelEntries,
			int pageCapacity)
		{
			this.menu = menu;
			this.originalEntries = originalEntries;
			this.sourceEntries = sourceEntries;
			this.cancelEntries = cancelEntries;
			this.pageCapacity = pageCapacity;
			this.pageCount = Math.max(1,
				(sourceEntries.size() + pageCapacity - 1) / pageCapacity);
		}

		private static NativeMenuState create(Menu menu, MenuEntry[] entries)
		{
			List<MenuEntry> sources = new ArrayList<>();
			List<MenuEntry> cancels = new ArrayList<>();
			for (MenuEntry entry : entries)
			{
				if (entry.getType() == MenuAction.CANCEL)
				{
					cancels.add(entry);
				}
				else
				{
					sources.add(entry);
				}
			}
			int unpagedCapacity = MAX_NATIVE_MENU_ROWS - cancels.size();
			if (sources.size() <= unpagedCapacity)
			{
				return null;
			}
			int pageCapacity = Math.max(1, unpagedCapacity - 2);
			return new NativeMenuState(menu, entries.clone(), sources, cancels, pageCapacity);
		}
	}

	private static final class PageNavigation
	{
		private final NativeMenuState nativeState;
		private final int amount;

		private PageNavigation(NativeMenuState nativeState, int amount)
		{
			this.nativeState = nativeState;
			this.amount = amount;
		}
	}

}
