package com.freearcanes.maxcapehotkeys;

import com.google.inject.Provides;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.ItemID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Max Cape Hotkeys",
	description = "Navigate Max cape submenus with visible keyboard shortcuts",
	tags = {"max", "cape", "teleport", "spellbook", "hotkey", "keyboard", "menu"}
)
public class MaxCapeHotkeysPlugin extends Plugin implements KeyListener
{
	private static final String HINT_COLOUR = "66d9ef";

	@Inject
	Client client;

	@Inject
	ClientThread clientThread;

	@Inject
	KeyManager keyManager;

	@Inject
	MaxCapeHotkeysConfig config;

	private final Map<MenuEntry, String> originalOptions = new IdentityHashMap<>();
	private final Map<Category, MenuEntry> categoryEntries = new EnumMap<>(Category.class);
	private final Map<Integer, DestinationAction> destinationsByKey = new LinkedHashMap<>();
	private MenuEntry[] rootEntries;
	private MenuEntry cancelEntry;
	private Category activeCategory;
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
		Map<Category, MenuEntry> found = findMaxCapeCategories(entries);
		if (found.isEmpty())
		{
			return;
		}

		rootEntries = entries.clone();
		categoryEntries.putAll(found);
		cancelEntry = Arrays.stream(entries)
			.filter(entry -> entry.getType() == MenuAction.CANCEL)
			.findFirst()
			.orElse(null);

		for (Map.Entry<Category, MenuEntry> category : categoryEntries.entrySet())
		{
			setHint(category.getValue(), categoryKey(category.getKey()).toString());
		}
		client.getMenu().setMenuEntries(rootEntries);
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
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

		Category category = categoryFor(event);
		if (category != null && categoryEntries.containsKey(category))
		{
			event.consume();
			suppressNextTyped = true;
			clientThread.invokeLater(() -> showCategory(category));
			return;
		}

		if (activeCategory == null)
		{
			return;
		}

		if (event.getModifiersEx() == 0
			&& (event.getKeyCode() == KeyEvent.VK_0
				|| event.getKeyCode() == KeyEvent.VK_NUMPAD0
				|| event.getKeyCode() == KeyEvent.VK_BACK_SPACE))
		{
			event.consume();
			suppressNextTyped = true;
			clientThread.invokeLater(this::showRoot);
			return;
		}

		if (event.getModifiersEx() != 0)
		{
			return;
		}

		DestinationAction action = destinationsByKey.get(normalizeKeyCode(event.getKeyCode()));
		if (action != null)
		{
			event.consume();
			suppressNextTyped = true;
			clientThread.invokeLater(() -> activate(action));
		}
	}

	@Override
	public void keyReleased(KeyEvent event)
	{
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

	private void showCategory(Category category)
	{
		if (rootEntries == null || !client.isMenuOpen())
		{
			clearSession(true);
			return;
		}

		MenuEntry categoryEntry = categoryEntries.get(category);
		Menu submenu = categoryEntry == null ? null : categoryEntry.getSubMenu();
		if (submenu == null)
		{
			return;
		}

		MenuEntry[] submenuEntries = submenu.getMenuEntries();
		List<MenuEntry> actionable = new ArrayList<>();
		List<String> labels = new ArrayList<>();
		// Menu arrays are reversed: walk backwards to allocate keys top-to-bottom.
		for (int index = submenuEntries.length - 1; index >= 0; index--)
		{
			MenuEntry entry = submenuEntries[index];
			if (entry.getType() == MenuAction.CANCEL)
			{
				continue;
			}
			actionable.add(entry);
			labels.add(baseOption(entry));
		}

		Map<String, Character> shortcuts = ShortcutAllocator.allocate(
			labels,
			ShortcutAllocator.parseOverrides(config.destinationOverrides()),
			reservedDestinationKeys());
		destinationsByKey.clear();

		Map<MenuEntry, Character> shortcutByEntry = new IdentityHashMap<>();
		for (int index = 0; index < actionable.size(); index++)
		{
			Character shortcut = shortcuts.get(labels.get(index));
			if (shortcut != null)
			{
				shortcutByEntry.put(actionable.get(index), shortcut);
			}
		}

		List<MenuEntry> visibleEntries = new ArrayList<>();
		if (cancelEntry != null
			&& Arrays.stream(submenuEntries).noneMatch(entry -> entry.getType() == MenuAction.CANCEL))
		{
			visibleEntries.add(cancelEntry);
		}
		for (MenuEntry source : submenuEntries)
		{
			if (source.getType() == MenuAction.CANCEL)
			{
				if (cancelEntry != null)
				{
					visibleEntries.add(cancelEntry);
				}
				continue;
			}
			Character shortcut = shortcutByEntry.get(source);
			String originalOption = baseOption(source);
			String displayOption = shortcut == null
				? originalOption
				: hintText(shortcut.toString(), originalOption);
			MenuEntry displayEntry = copyToRootMenu(source, displayOption);
			visibleEntries.add(displayEntry);
			if (shortcut != null)
			{
				destinationsByKey.put(
					normalizeKeyCode(KeyEvent.getExtendedKeyCodeForChar(shortcut)),
					new DestinationAction(source, originalOption));
			}
		}
		activeCategory = category;
		client.getMenu().setMenuEntries(visibleEntries.toArray(new MenuEntry[0]));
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
		activeCategory = null;
		destinationsByKey.clear();
		client.getMenu().setMenuEntries(rootEntries);
	}

	private void activate(DestinationAction action)
	{
		if (rootEntries == null || !client.isMenuOpen())
		{
			clearSession(true);
			return;
		}

		MenuEntry entry = action.entry;
		clearSession(true);
		client.menuAction(
			entry.getParam0(),
			entry.getParam1(),
			entry.getType(),
			entry.getIdentifier(),
			entry.getItemId(),
			action.originalOption,
			entry.getTarget());
	}

	private Map<Category, MenuEntry> findMaxCapeCategories(MenuEntry[] entries)
	{
		Map<Category, MenuEntry> result = new EnumMap<>(Category.class);
		for (MenuEntry entry : entries)
		{
			Category category = Category.fromOption(baseOption(entry));
			if (category != null && entry.getSubMenu() != null && isActualMaxCape(entry))
			{
				result.put(category, entry);
			}
		}
		return result;
	}

	private static boolean isActualMaxCape(MenuEntry entry)
	{
		return entry.getItemId() == ItemID.MAX_CAPE
			|| "max cape".equals(ShortcutAllocator.normalize(entry.getTarget()));
	}

	private Category categoryFor(KeyEvent event)
	{
		for (Category category : Category.values())
		{
			if (categoryKey(category).matches(event) || matchesNumpadAlias(category, event))
			{
				return category;
			}
		}
		return null;
	}

	private boolean matchesNumpadAlias(Category category, KeyEvent event)
	{
		if (event.getModifiersEx() != 0)
		{
			return false;
		}
		Keybind binding = categoryKey(category);
		return binding.getModifiers() == 0
			&& binding.getKeyCode() >= KeyEvent.VK_0
			&& binding.getKeyCode() <= KeyEvent.VK_9
			&& event.getKeyCode() == KeyEvent.VK_NUMPAD0 + binding.getKeyCode() - KeyEvent.VK_0;
	}

	private Keybind categoryKey(Category category)
	{
		switch (category)
		{
			case TELEPORTS:
				return config.teleportsKey();
			case SPELLBOOK:
				return config.spellbookKey();
			case FEATURES:
				return config.featuresKey();
			default:
				throw new IllegalArgumentException("Unhandled category " + category);
		}
	}

	private java.util.Set<Character> reservedDestinationKeys()
	{
		java.util.Set<Character> reserved = new LinkedHashSet<>();
		reserved.add('0');
		for (Category category : Category.values())
		{
			Keybind binding = categoryKey(category);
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

	private void setHint(MenuEntry entry, String shortcut)
	{
		String original = originalOptions.computeIfAbsent(entry, ignored -> stripHint(entry.getOption()));
		entry.setOption(hintText(shortcut, original));
	}

	private static String hintText(String shortcut, String original)
	{
		return "<col=" + HINT_COLOUR + ">[" + shortcut + "]</col> " + original;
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
		categoryEntries.clear();
		destinationsByKey.clear();
		rootEntries = null;
		cancelEntry = null;
		activeCategory = null;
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

	private enum Category
	{
		TELEPORTS("teleports"),
		SPELLBOOK("spellbook"),
		FEATURES("features");

		private final String option;

		Category(String option)
		{
			this.option = option;
		}

		private static Category fromOption(String option)
		{
			String normalized = ShortcutAllocator.normalize(option);
			for (Category category : values())
			{
				if (category.option.equals(normalized))
				{
					return category;
				}
			}
			return null;
		}
	}

	private static final class DestinationAction
	{
		private final MenuEntry entry;
		private final String originalOption;

		private DestinationAction(MenuEntry entry, String originalOption)
		{
			this.entry = entry;
			this.originalOption = originalOption;
		}
	}
}
