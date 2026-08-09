package com.freearcanes.maxcapehotkeys;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class ShortcutAllocator
{
	private ShortcutAllocator()
	{
	}

	static Map<String, Character> parseOverrides(String value)
	{
		if (value == null || value.trim().isEmpty())
		{
			return Collections.emptyMap();
		}

		Map<String, Character> result = new LinkedHashMap<>();
		for (String token : value.split("[,;\\n]"))
		{
			String[] pair = token.split("=", 2);
			if (pair.length != 2)
			{
				continue;
			}
			String name = normalize(pair[0]);
			String key = pair[1].trim();
			if (name.isEmpty() || key.length() != 1)
			{
				continue;
			}
			char character = Character.toUpperCase(key.charAt(0));
			if (Character.isLetterOrDigit(character))
			{
				result.put(name, character);
			}
		}
		return result;
	}

	static Map<String, Character> allocate(
		List<String> labels,
		Map<String, Character> overrides,
		Set<Character> reserved)
	{
		Map<String, Character> result = new LinkedHashMap<>();
		Set<Character> used = new LinkedHashSet<>();
		for (char character : reserved)
		{
			used.add(Character.toUpperCase(character));
		}

		// Reserve explicit choices before generating any automatic keys. This
		// prevents an earlier unconfigured entry from stealing a later user's
		// configured key (for example Feldip Hills taking Hunter Guild's H).
		for (String label : labels)
		{
			Character preferred = overrides.get(normalize(label));
			if (preferred != null && !used.contains(preferred))
			{
				result.put(label, preferred);
				used.add(preferred);
			}
		}

		for (String label : labels)
		{
			if (result.containsKey(label))
			{
				continue;
			}
			for (char candidate : candidates(label))
			{
				if (!used.contains(candidate))
				{
					result.put(label, candidate);
					used.add(candidate);
					break;
				}
			}
		}
		return result;
	}

	private static List<Character> candidates(String label)
	{
		List<Character> result = new ArrayList<>();
		for (String word : label.split("[^A-Za-z0-9]+"))
		{
			if (!word.isEmpty())
			{
				addUnique(result, Character.toUpperCase(word.charAt(0)));
			}
		}
		for (int index = 0; index < label.length(); index++)
		{
			char character = Character.toUpperCase(label.charAt(index));
			if (Character.isLetterOrDigit(character))
			{
				addUnique(result, character);
			}
		}
		return result;
	}

	private static void addUnique(List<Character> values, char value)
	{
		if (!values.contains(value))
		{
			values.add(value);
		}
	}

	static String normalize(String value)
	{
		return value == null
			? ""
			: value.replaceAll("<[^>]+>", "")
				.trim()
				.toLowerCase(Locale.ENGLISH)
				.replaceAll("[^a-z0-9]+", " ")
				.trim();
	}
}
