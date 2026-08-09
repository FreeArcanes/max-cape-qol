package com.freearcanes.maxcapehotkeys;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class ShortcutAllocatorTest
{
	@Test
	public void automaticKeysRespectReservationsAndStayUnique()
	{
		List<Character> allocated = ShortcutAllocator.allocateAll(
			Arrays.asList("Fishing Guild", "Farming Guild", "Feldip Hills", "Hunter Guild"),
			Set.of('0', '1', '2', '3'));

		assertFalse(allocated.contains('0'));
		assertFalse(allocated.contains('1'));
		assertFalse(allocated.contains('2'));
		assertFalse(allocated.contains('3'));
		assertEquals(allocated.size(), Set.copyOf(allocated).size());
	}

	@Test
	public void duplicateLabelsReceiveDifferentEntryShortcuts()
	{
		List<Character> allocated = ShortcutAllocator.allocateAll(
			Arrays.asList("Boat", "Boat", "Boat"), Set.of('0'));

		assertEquals(3, allocated.size());
		assertEquals(3, Set.copyOf(allocated).size());
		assertFalse(allocated.contains('0'));
	}
}
