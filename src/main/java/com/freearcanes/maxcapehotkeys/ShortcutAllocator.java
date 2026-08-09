package com.freearcanes.maxcapehotkeys;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

final class ShortcutAllocator
{
	private static final Pattern TAG_PATTERN = Pattern.compile("<[^>]+>");
	private static final Pattern NON_ALPHANUMERIC_PATTERN = Pattern.compile("[^a-z0-9]+");
	private static final Pattern WORD_SEPARATOR_PATTERN = Pattern.compile("[^A-Za-z0-9]+");

	private ShortcutAllocator()
	{
	}

	/** Allocate one unique shortcut per entry, including duplicate labels. */
	static List<Character> allocateAll(List<String> labels, Set<Character> reserved)
	{
		List<Character> result = new ArrayList<>(labels.size());
		Set<Character> used = new LinkedHashSet<>();
		for (char character : reserved)
		{
			used.add(Character.toUpperCase(character));
		}

		for (String label : labels)
		{
			Character shortcut = null;
			for (char candidate : candidates(label))
			{
				if (used.add(candidate))
				{
					shortcut = candidate;
					break;
				}
			}
			result.add(shortcut);
		}
		return result;
	}

	private static List<Character> candidates(String label)
	{
		List<Character> result = new ArrayList<>();
		for (String word : WORD_SEPARATOR_PATTERN.split(label))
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
		if (value == null)
		{
			return "";
		}
		String withoutTags = TAG_PATTERN.matcher(value).replaceAll("")
			.trim()
			.toLowerCase(Locale.ENGLISH);
		return NON_ALPHANUMERIC_PATTERN.matcher(withoutTags).replaceAll(" ").trim();
	}
}
