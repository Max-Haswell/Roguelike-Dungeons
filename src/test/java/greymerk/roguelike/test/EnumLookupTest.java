package greymerk.roguelike.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import greymerk.roguelike.treasure.Treasure;
import greymerk.roguelike.util.EnumLookup;

/**
 * Settings files are written by hand, so unknown enum names must not take a whole file down.
 */
public class EnumLookupTest {

    @Test
    public void knownNamesAreResolved() {
        assertEquals(Treasure.TOOLS, EnumLookup.get(Treasure.class, "TOOLS", Treasure.EMPTY, "chest type"));
    }

    @Test
    public void unknownNamesFallBack() {
        // Enum.valueOf would throw IllegalArgumentException here, which used to abort loading of the settings file.
        assertEquals(Treasure.EMPTY, EnumLookup.get(Treasure.class, "TOOLZ", Treasure.EMPTY, "chest type"));
        assertEquals(Treasure.EMPTY, EnumLookup.get(Treasure.class, null, Treasure.EMPTY, "chest type"));
    }

    @Test
    public void unknownNamesCanBeSkippedInstead() {
        assertNull(EnumLookup.getOrNull(Treasure.class, "TOOLZ", "chest type"));
        assertNull(EnumLookup.getOrNull(Treasure.class, null, "chest type"));
        assertEquals(Treasure.MUSIC, EnumLookup.getOrNull(Treasure.class, "MUSIC", "chest type"));
    }
}
