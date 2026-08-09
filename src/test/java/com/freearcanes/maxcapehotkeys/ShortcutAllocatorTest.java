package com.freearcanes.maxcapehotkeys;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class ShortcutAllocatorTest
{
	@Test
	public void overridesRemainStableAndAutomaticKeysStayUnique()
	{
		Map<String, Character> overrides = ShortcutAllocator.parseOverrides(
			"Fishing Guild=F, Farming Guild=A, Hunter Guild=H");
		Map<String, Character> allocated = ShortcutAllocator.allocate(
			Arrays.asList("Fishing Guild", "Farming Guild", "Feldip Hills", "Hunter Guild"),
			overrides,
			Set.of('0', '1', '2', '3'));

		assertEquals(Character.valueOf('F'), allocated.get("Fishing Guild"));
		assertEquals(Character.valueOf('A'), allocated.get("Farming Guild"));
		assertEquals(Character.valueOf('H'), allocated.get("Hunter Guild"));
		assertFalse(allocated.values().contains('1'));
		assertEquals(allocated.size(), Set.copyOf(allocated.values()).size());
	}

	@Test
	public void malformedOverridesAreIgnored()
	{
		Map<String, Character> overrides = ShortcutAllocator.parseOverrides(
			"Hunter Guild=HH, Missing equals, Home=!, Crafting Guild=C");

		assertEquals(Collections.singletonMap("crafting guild", 'C'), overrides);
	}
}
