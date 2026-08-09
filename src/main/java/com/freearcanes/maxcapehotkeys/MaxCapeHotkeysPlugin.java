package com.freearcanes.maxcapehotkeys;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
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
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ItemID;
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
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Max Cape QOL",
	description = "Navigate inventory and equipped Max cape menus with keyboard shortcuts",
	tags = {"max", "cape", "teleport", "spellbook", "hotkey", "keyboard", "menu"}
)
public class MaxCapeHotkeysPlugin extends Plugin implements KeyListener
{
	private static final Color DEFAULT_HINT_COLOR = new Color(0x66D9EF);
	private static final int MAX_SYNTHETIC_MENU_ROWS = 14;
	private static final int MIN_SYNTHETIC_MENU_ROWS = 6;
	private static final int MENU_HEADER_HEIGHT = 19;
	private static final int MENU_ENTRY_HEIGHT = 15;
	private static final String PREVIOUS_PAGE = "[PgUp] Previous page";
	private static final String NEXT_PAGE = "[PgDn] Next page";
	private static final PresetAction[] PRESET_ACTIONS =
	{
		new PresetAction("Home", "homeKey"),
		new PresetAction("Crafting Guild", "craftingGuildKey"),
		new PresetAction("Warrior's Guild", "warriorsGuildKey"),
		new PresetAction("Fishing Guild", "fishingGuildKey"),
		new PresetAction("Farming Guild", "farmingGuildKey"),
		new PresetAction("Otto's Grotto", "ottosGrottoKey"),
		new PresetAction("Feldip Hills", "feldipHillsKey"),
		new PresetAction("Black chinchompas", "blackChinchompasKey"),
		new PresetAction("Hunter Guild", "hunterGuildKey"),
		new PresetAction("The Pandemonium", "pandemoniumKey"),
		new PresetAction("Rimmington", "rimmingtonKey"),
		new PresetAction("Taverley", "taverleyKey"),
		new PresetAction("Pollnivneach", "pollnivneachKey"),
		new PresetAction("Hosidius", "hosidiusKey"),
		new PresetAction("Aldarin", "aldarinKey"),
		new PresetAction("Rellekka", "rellekkaKey"),
		new PresetAction("Brimhaven", "brimhavenKey"),
		new PresetAction("Yanille", "yanilleKey"),
		new PresetAction("Prifddinas", "prifddinasKey"),
		new PresetAction("Magic cape", "magicCapeKey"),
		new PresetAction("Standard spellbook", "standardSpellbookKey"),
		new PresetAction("Ancient Magicks", "ancientSpellbookKey"),
		new PresetAction("Lunar spellbook", "lunarSpellbookKey"),
		new PresetAction("Arceuus spellbook", "arceuusSpellbookKey"),
		new PresetAction("Teleport Boat", "teleportBoatKey"),
		new PresetAction("Rename Boat", "renameBoatKey")
	};

	@Inject
	Client client;

	@Inject
	ClientThread clientThread;

	@Inject
	KeyManager keyManager;

	@Inject
	MaxCapeHotkeysConfig config;

	@Inject
	ConfigManager configManager;

	private final Map<MenuEntry, String> originalOptions = new IdentityHashMap<>();
	private final Map<MenuEntry, RootAction> rootActions = new LinkedHashMap<>();
	private final Map<Keybind, DestinationAction> destinationsByKey = new LinkedHashMap<>();
	private final Map<Menu, Map<Keybind, DestinationAction>> nativeBindingsByMenu = new IdentityHashMap<>();
	private final Deque<MenuEntry> submenuPath = new ArrayDeque<>();
	private MenuEntry[] rootEntries;
	private MenuEntry cancelEntry;
	private MenuContext menuContext;
	private MenuEntry activeRootEntry;
	private int submenuPage;
	private int submenuPageCount = 1;
	private boolean suppressNextTyped;

	@Override
	protected void startUp()
	{
		keyManager.registerKeyListener(this);
	}

	@Override
	protected void shutDown()
	{
		keyManager.unregisterKeyListener(this);
		clientThread.invokeLater(() -> clearSession(true));
	}

	@Subscribe
	public void onMenuOpened(MenuOpened event)
	{
		clearSession(false);

		MenuEntry[] entries = event.getMenuEntries();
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
			if (foundContext == MenuContext.EQUIPPED
				&& !maxCapeEquipped && !isActualMaxCape(entry))
			{
				continue;
			}
			RootAction action = RootAction.fromOption(foundContext, baseOption(entry));
			if (action != null && !Keybind.NOT_SET.equals(rootKey(action)))
			{
				rootActions.put(entry, action);
			}
		}
		if (rootActions.isEmpty())
		{
			return;
		}

		menuContext = foundContext;
		rootEntries = entries.clone();
		cancelEntry = Arrays.stream(entries)
			.filter(entry -> entry.getType() == MenuAction.CANCEL)
			.findFirst()
			.orElse(null);

		for (Map.Entry<MenuEntry, RootAction> action : rootActions.entrySet())
		{
			setHint(action.getKey(), rootKey(action.getValue()).toString(), colorFor(action.getValue()));
			Menu submenu = action.getKey().getSubMenu();
			if (submenu != null)
			{
				decorateNativeSubmenu(action.getKey(), submenu, action.getValue());
			}
		}
		client.getMenu().setMenuEntries(rootEntries);
	}

	@Subscribe
	public void onBeforeMenuRender(BeforeMenuRender event)
	{
		if (rootEntries == null)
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
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (activeRootEntry != null && PREVIOUS_PAGE.equals(event.getMenuOption()))
		{
			event.consume();
			clientThread.invokeLater(() -> changePage(-1));
			return;
		}
		if (activeRootEntry != null && NEXT_PAGE.equals(event.getMenuOption()))
		{
			event.consume();
			clientThread.invokeLater(() -> changePage(1));
			return;
		}
		if (rootEntries != null)
		{
			clearSession(true);
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (rootEntries != null && !client.isMenuOpen())
		{
			clearSession(true);
		}
	}

	@Override
	public void keyPressed(KeyEvent event)
	{
		if (rootEntries == null)
		{
			return;
		}
		if (!client.isMenuOpen())
		{
			clientThread.invokeLater(() -> clearSession(true));
			return;
		}

		MenuEntry rootEntry = rootEntryFor(event);
		if (rootEntry != null)
		{
			event.consume();
			suppressNextTyped = true;
			if (rootEntry.getSubMenu() != null)
			{
				clientThread.invokeLater(() -> openRootSubmenu(rootEntry));
			}
			else
			{
				clientThread.invokeLater(() -> activate(rootEntry, baseOption(rootEntry)));
			}
			return;
		}

		if (activeRootEntry != null && event.getModifiersEx() == 0
			&& event.getKeyCode() == KeyEvent.VK_PAGE_UP && submenuPage > 0)
		{
			event.consume();
			clientThread.invokeLater(() -> changePage(-1));
			return;
		}
		if (activeRootEntry != null && event.getModifiersEx() == 0
			&& event.getKeyCode() == KeyEvent.VK_PAGE_DOWN && submenuPage + 1 < submenuPageCount)
		{
			event.consume();
			clientThread.invokeLater(() -> changePage(1));
			return;
		}

		if (activeRootEntry != null && event.getModifiersEx() == 0
			&& (event.getKeyCode() == KeyEvent.VK_0
				|| event.getKeyCode() == KeyEvent.VK_NUMPAD0
				|| event.getKeyCode() == KeyEvent.VK_BACK_SPACE))
		{
			event.consume();
			suppressNextTyped = true;
			clientThread.invokeLater(this::goBack);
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
				clientThread.invokeLater(() -> openDestinationSubmenu(action));
			}
			else
			{
				clientThread.invokeLater(() -> activate(action.entry, action.originalOption));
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

	private void openRootSubmenu(MenuEntry rootEntry)
	{
		submenuPath.clear();
		submenuPage = 0;
		activeRootEntry = rootEntry;
		submenuPath.addLast(rootEntry);
		showCurrentSubmenu();
	}

	private void openNestedSubmenu(MenuEntry submenuEntry)
	{
		submenuPath.addLast(submenuEntry);
		submenuPage = 0;
		showCurrentSubmenu();
	}

	private void openDestinationSubmenu(DestinationAction action)
	{
		if (activeRootEntry != action.rootEntry)
		{
			submenuPath.clear();
			activeRootEntry = action.rootEntry;
		}
		openNestedSubmenu(action.entry);
	}

	private void showCurrentSubmenu()
	{
		if (rootEntries == null || !client.isMenuOpen())
		{
			clearSession(true);
			return;
		}

		MenuEntry submenuEntry = submenuPath.peekLast();
		Menu submenu = submenuEntry == null ? null : submenuEntry.getSubMenu();
		if (submenu == null)
		{
			return;
		}

		MenuEntry[] submenuEntries = submenu.getMenuEntries();
		Map<MenuEntry, Keybind> shortcutByEntry = allocateShortcuts(submenuEntries);
		destinationsByKey.clear();

		List<MenuEntry> sourceEntries = new ArrayList<>();
		for (MenuEntry source : submenuEntries)
		{
			if (source.getType() == MenuAction.CANCEL)
			{
				continue;
			}
			sourceEntries.add(source);
			Keybind shortcut = shortcutByEntry.get(source);
			if (shortcut != null)
			{
				destinationsByKey.put(shortcut,
					new DestinationAction(source, baseOption(source), activeRootEntry));
			}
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
		int fromIndex = Math.min(sourceEntries.size(), submenuPage * pageCapacity);
		int toIndex = Math.min(sourceEntries.size(), fromIndex + pageCapacity);

		List<MenuEntry> visibleEntries = new ArrayList<>();
		Color submenuColor = colorFor(rootActions.get(activeRootEntry));
		if (showCancel)
		{
			visibleEntries.add(cancelEntry);
		}
		if (submenuPage > 0)
		{
			visibleEntries.add(pageNavigationEntry(PREVIOUS_PAGE));
		}
		if (submenuPage + 1 < submenuPageCount)
		{
			visibleEntries.add(pageNavigationEntry(NEXT_PAGE));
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

	private MenuEntry pageNavigationEntry(String option)
	{
		MenuEntry entry = client.getMenu().createMenuEntry(-1);
		entry.setOption(option);
		entry.setTarget("");
		entry.setType(MenuAction.RUNELITE);
		return entry;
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
		Set<MenuEntry> automaticEntries = Collections.newSetFromMap(new IdentityHashMap<>());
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
				else if (!Keybind.NOT_SET.equals(configured) && usedBindings.add(configured))
				{
					shortcutByEntry.put(actionable.get(index), configured);
					reserveCharacter(configured, reservedCharacters);
				}
				else if (!Keybind.NOT_SET.equals(configured))
				{
					automaticLabels.add(label);
					automaticEntries.add(actionable.get(index));
				}
			}
		}

		Map<String, Character> automaticShortcuts = ShortcutAllocator.allocate(
			automaticLabels,
			Collections.emptyMap(),
			reservedCharacters);
		for (int index = 0; index < actionable.size(); index++)
		{
			MenuEntry entry = actionable.get(index);
			if (!automaticEntries.contains(entry))
			{
				continue;
			}
			Character shortcut = automaticShortcuts.get(labels.get(index));
			if (shortcut != null)
			{
				shortcutByEntry.put(entry,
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
		Map<MenuEntry, Keybind> shortcuts = allocateShortcuts(entries);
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
		if (source.onClick() != null)
		{
			copy.onClick(source.onClick());
		}
		return copy;
	}

	private void showRoot()
	{
		if (rootEntries == null || !client.isMenuOpen())
		{
			clearSession(true);
			return;
		}
		activeRootEntry = null;
		submenuPage = 0;
		submenuPageCount = 1;
		submenuPath.clear();
		destinationsByKey.clear();
		client.getMenu().setMenuEntries(rootEntries);
	}

	private void activate(MenuEntry entry, String originalOption)
	{
		if (rootEntries == null || !client.isMenuOpen())
		{
			clearSession(true);
			return;
		}

		clearSession(true);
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
		for (Map.Entry<MenuEntry, RootAction> root : rootActions.entrySet())
		{
			Keybind binding = rootKey(root.getValue());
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
		Point mouse = client.getMouseCanvasPosition();
		Menu hoveredMenu = deepestMenuAt(client.getMenu(), mouse);
		if (hoveredMenu == null)
		{
			return null;
		}

		Menu targetMenu = hoveredMenu;
		MenuEntry hoveredEntry = hoveredEntryAt(hoveredMenu, mouse);
		if (hoveredEntry != null && hoveredEntry.getSubMenu() != null)
		{
			targetMenu = hoveredEntry.getSubMenu();
		}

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

	private static Menu deepestMenuAt(Menu menu, Point mouse)
	{
		Menu deepest = null;
		for (MenuEntry entry : menu.getMenuEntries())
		{
			Menu submenu = entry.getSubMenu();
			if (submenu == null)
			{
				continue;
			}
			Menu nested = deepestMenuAt(submenu, mouse);
			if (nested != null)
			{
				deepest = nested;
			}
		}
		if (deepest != null)
		{
			return deepest;
		}
		return contains(menu, mouse) ? menu : null;
	}

	private static boolean contains(Menu menu, Point point)
	{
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
		MenuEntry[] entries = menu.getMenuEntries();
		int offset = mouse.getY() - menu.getMenuY() - 19;
		if (offset < 0)
		{
			return null;
		}
		int index = entries.length - 1 - offset / 15;
		return index >= 0 && index < entries.length ? entries[index] : null;
	}

	private Keybind configuredKeyForLabel(String label)
	{
		switch (ShortcutAllocator.normalize(label))
		{
			case "teleports":
				return config.teleportsKey();
			case "home":
				return config.homeKey();
			case "crafting guild":
				return config.craftingGuildKey();
			case "guild teleports":
				return config.guildTeleportsKey();
			case "skilling areas":
				return config.skillingAreasKey();
			case "poh portals":
				return config.pohPortalsKey();
			case "spellbook":
				return config.spellbookKey();
			case "features":
				return config.featuresKey();
			case "warrior s guild":
			case "warriors guild":
				return config.warriorsGuildKey();
			case "fishing guild":
				return config.fishingGuildKey();
			case "farming guild":
				return config.farmingGuildKey();
			case "otto s grotto":
			case "ottos grotto":
				return config.ottosGrottoKey();
			case "feldip hills":
				return config.feldipHillsKey();
			case "black chinchompas":
				return config.blackChinchompasKey();
			case "hunter guild":
				return config.hunterGuildKey();
			case "the pandemonium":
			case "pandemonium":
				return config.pandemoniumKey();
			case "rimmington":
				return config.rimmingtonKey();
			case "taverley":
				return config.taverleyKey();
			case "pollnivneach":
				return config.pollnivneachKey();
			case "hosidius":
				return config.hosidiusKey();
			case "aldarin":
				return config.aldarinKey();
			case "rellekka":
				return config.rellekkaKey();
			case "brimhaven":
				return config.brimhavenKey();
			case "yanille":
				return config.yanilleKey();
			case "prifddinas":
				return config.prifddinasKey();
			case "standard":
			case "standard spellbook":
				return config.standardSpellbookKey();
			case "magic cape":
				return config.magicCapeKey();
			case "ancient":
			case "ancient magicks":
			case "ancient spellbook":
				return config.ancientSpellbookKey();
			case "lunar":
			case "lunar spellbook":
				return config.lunarSpellbookKey();
			case "arceuus":
			case "arceuus spellbook":
				return config.arceuusSpellbookKey();
			case "teleport boat":
			case "teleport boat pandemonium":
				return config.teleportBoatKey();
			case "rename boat":
				return config.renameBoatKey();
			default:
				return null;
		}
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
			PresetAction action = presetAction(pair[0]);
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
		for (PresetAction action : PRESET_ACTIONS)
		{
			values.add(action.label + "=" + presetKey(action.configKey));
		}
		return String.join(", ", values);
	}

	private String presetKey(String configKey)
	{
		Keybind keybind;
		switch (configKey)
		{
			case "homeKey": keybind = config.homeKey(); break;
			case "craftingGuildKey": keybind = config.craftingGuildKey(); break;
			case "warriorsGuildKey": keybind = config.warriorsGuildKey(); break;
			case "fishingGuildKey": keybind = config.fishingGuildKey(); break;
			case "farmingGuildKey": keybind = config.farmingGuildKey(); break;
			case "ottosGrottoKey": keybind = config.ottosGrottoKey(); break;
			case "feldipHillsKey": keybind = config.feldipHillsKey(); break;
			case "blackChinchompasKey": keybind = config.blackChinchompasKey(); break;
			case "hunterGuildKey": keybind = config.hunterGuildKey(); break;
			case "pandemoniumKey": keybind = config.pandemoniumKey(); break;
			case "rimmingtonKey": keybind = config.rimmingtonKey(); break;
			case "taverleyKey": keybind = config.taverleyKey(); break;
			case "pollnivneachKey": keybind = config.pollnivneachKey(); break;
			case "hosidiusKey": keybind = config.hosidiusKey(); break;
			case "aldarinKey": keybind = config.aldarinKey(); break;
			case "rellekkaKey": keybind = config.rellekkaKey(); break;
			case "brimhavenKey": keybind = config.brimhavenKey(); break;
			case "yanilleKey": keybind = config.yanilleKey(); break;
			case "prifddinasKey": keybind = config.prifddinasKey(); break;
			case "magicCapeKey": keybind = config.magicCapeKey(); break;
			case "standardSpellbookKey": keybind = config.standardSpellbookKey(); break;
			case "ancientSpellbookKey": keybind = config.ancientSpellbookKey(); break;
			case "lunarSpellbookKey": keybind = config.lunarSpellbookKey(); break;
			case "arceuusSpellbookKey": keybind = config.arceuusSpellbookKey(); break;
			case "teleportBoatKey": keybind = config.teleportBoatKey(); break;
			case "renameBoatKey": keybind = config.renameBoatKey(); break;
			default: keybind = Keybind.NOT_SET;
		}
		return keybind == null ? Keybind.NOT_SET.toString() : keybind.toString();
	}

	private static PresetAction presetAction(String label)
	{
		String normalized = ShortcutAllocator.normalize(label);
		for (PresetAction action : PRESET_ACTIONS)
		{
			if (ShortcutAllocator.normalize(action.label).equals(normalized))
			{
				return action;
			}
		}
		return null;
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
				keyText = token;
			}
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
		return keyCode == KeyEvent.VK_UNDEFINED && modifiers == 0
			? null
			: new Keybind(keyCode, modifiers);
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
		return entry.getItemId() == ItemID.MAX_CAPE
			|| "max cape".equals(ShortcutAllocator.normalize(entry.getTarget()));
	}

	private boolean isBaseMaxCapeEquipped()
	{
		ItemContainer equipment = client.getItemContainer(InventoryID.EQUIPMENT);
		if (equipment == null)
		{
			return false;
		}
		Item cape = equipment.getItem(EquipmentInventorySlot.CAPE.getSlotIdx());
		return cape != null && cape.getId() == ItemID.MAX_CAPE;
	}

	private static MenuContext detectMenuContext(MenuEntry[] entries, boolean maxCapeEquipped)
	{
		boolean hasActualMaxCapeEntry = false;
		boolean hasEquippedSignature = false;
		for (MenuEntry entry : entries)
		{
			hasActualMaxCapeEntry |= isActualMaxCape(entry);
			String option = ShortcutAllocator.normalize(entry.getOption());
			if ("home".equals(option)
				|| "guild teleports".equals(option)
				|| "skilling areas".equals(option)
				|| "poh portals".equals(option)
				|| "remove".equals(option))
			{
				hasEquippedSignature = true;
			}
		}
		if (hasEquippedSignature && (maxCapeEquipped || hasActualMaxCapeEntry))
		{
			return MenuContext.EQUIPPED;
		}

		for (MenuEntry entry : entries)
		{
			if (!isActualMaxCape(entry))
			{
				continue;
			}
			String option = ShortcutAllocator.normalize(entry.getOption());
			if ("teleports".equals(option) || "wear".equals(option) || "drop".equals(option))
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

	private Keybind rootKey(RootAction action)
	{
		switch (action)
		{
			case INVENTORY_TELEPORTS:
				return config.teleportsKey();
			case INVENTORY_SPELLBOOK:
				return config.spellbookKey();
			case INVENTORY_FEATURES:
				return config.featuresKey();
			case EQUIPPED_HOME:
				return config.homeKey();
			case EQUIPPED_CRAFTING_GUILD:
				return config.craftingGuildKey();
			case EQUIPPED_GUILD_TELEPORTS:
				return config.guildTeleportsKey();
			case EQUIPPED_SKILLING_AREAS:
				return config.skillingAreasKey();
			case EQUIPPED_POH_PORTALS:
				return config.pohPortalsKey();
			case EQUIPPED_SPELLBOOK:
				return config.spellbookKey();
			case EQUIPPED_FEATURES:
				return config.featuresKey();
			default:
				throw new IllegalArgumentException("Unhandled action " + action);
		}
	}

	private Set<Character> reservedDestinationKeys()
	{
		Set<Character> reserved = new LinkedHashSet<>();
		reserved.add('0');
		for (RootAction action : RootAction.values())
		{
			if (action.context != menuContext)
			{
				continue;
			}
			Keybind binding = rootKey(action);
			if (binding.getModifiers() != 0)
			{
				continue;
			}
			int keyCode = normalizeKeyCode(binding.getKeyCode());
			if ((keyCode >= KeyEvent.VK_A && keyCode <= KeyEvent.VK_Z)
				|| (keyCode >= KeyEvent.VK_0 && keyCode <= KeyEvent.VK_9))
			{
				reserved.add(Character.toUpperCase((char) keyCode));
			}
		}
		return reserved;
	}

	private void setHint(MenuEntry entry, String shortcut, Color color)
	{
		String original = originalOptions.computeIfAbsent(entry, ignored -> stripHint(entry.getOption()));
		entry.setOption(hintText(shortcut, original, color));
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
		return String.format("%06x", color.getRGB() & 0xFFFFFF);
	}

	private String baseOption(MenuEntry entry)
	{
		return originalOptions.getOrDefault(entry, stripHint(entry.getOption()));
	}

	private void clearSession(boolean restoreOptions)
	{
		if (restoreOptions)
		{
			for (Map.Entry<MenuEntry, String> option : originalOptions.entrySet())
			{
				option.getKey().setOption(option.getValue());
			}
		}
		originalOptions.clear();
		rootActions.clear();
		destinationsByKey.clear();
		nativeBindingsByMenu.clear();
		submenuPath.clear();
		rootEntries = null;
		cancelEntry = null;
		menuContext = null;
		activeRootEntry = null;
		submenuPage = 0;
		submenuPageCount = 1;
	}

	private static String stripHint(String option)
	{
		if (option == null)
		{
			return "";
		}
		return option.replaceFirst("^(?:<col=[^>]+>)?\\[[^]]+](?:</col>)?\\s*", "");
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

	private enum RootAction
	{
		INVENTORY_TELEPORTS(MenuContext.INVENTORY, "teleports"),
		INVENTORY_SPELLBOOK(MenuContext.INVENTORY, "spellbook"),
		INVENTORY_FEATURES(MenuContext.INVENTORY, "features"),
		EQUIPPED_HOME(MenuContext.EQUIPPED, "home"),
		EQUIPPED_CRAFTING_GUILD(MenuContext.EQUIPPED, "crafting guild"),
		EQUIPPED_GUILD_TELEPORTS(MenuContext.EQUIPPED, "guild teleports"),
		EQUIPPED_SKILLING_AREAS(MenuContext.EQUIPPED, "skilling areas"),
		EQUIPPED_POH_PORTALS(MenuContext.EQUIPPED, "poh portals"),
		EQUIPPED_SPELLBOOK(MenuContext.EQUIPPED, "spellbook"),
		EQUIPPED_FEATURES(MenuContext.EQUIPPED, "features");

		private final MenuContext context;
		private final String option;

		RootAction(MenuContext context, String option)
		{
			this.context = context;
			this.option = option;
		}

		private static RootAction fromOption(MenuContext context, String option)
		{
			String normalized = ShortcutAllocator.normalize(option);
			for (RootAction action : values())
			{
				if (action.context == context && action.option.equals(normalized))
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

	private static final class PresetAction
	{
		private final String label;
		private final String configKey;

		private PresetAction(String label, String configKey)
		{
			this.label = label;
			this.configKey = configKey;
		}
	}
}
