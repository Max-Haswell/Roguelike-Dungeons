package greymerk.roguelike.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.Test;

import greymerk.roguelike.dungeon.settings.LevelSettings;
import greymerk.roguelike.treasure.loot.Equipment;
import greymerk.roguelike.treasure.loot.Quality;
import greymerk.roguelike.util.WeightedChoice;
import greymerk.roguelike.util.WeightedRandomizer;

/**
 * Loot test without Minecraft: difficulty is an index into the loot quality maps and into the enchant chance, and
 * weights come straight from settings files. Both used to be trusted blindly.
 */
public class LootLevelTest {

    @Test
    public void difficultyIsClampedToTheSupportedRange() {
        assertEquals(0, LevelSettings.clampDifficulty(-7));
        assertEquals(2, LevelSettings.clampDifficulty(2));
        assertEquals(LevelSettings.MAX_DIFFICULTY, LevelSettings.clampDifficulty(9));
        assertEquals(LevelSettings.MAX_DIFFICULTY, LevelSettings.clampDifficulty(Integer.MAX_VALUE));
    }

    @Test
    public void qualityIsDefinedForOutOfRangeLevels() {
        Random rand = new Random(1L);

        // Level 5+ used to return null from the map lookup and NPE in the caller.
        for (int level = -3; level <= 12; level++) {
            assertNotNull("tool quality for level " + level, Quality.getToolQuality(rand, level));
            assertNotNull("armour quality for level " + level, Quality.getArmourQuality(rand, level));
            assertNotNull("weapon quality for level " + level, Quality.getWeaponQuality(rand, level));
            assertNotNull("quality for level " + level, Quality.get(rand, level, Equipment.PICK));
        }
    }

    @Test
    public void randomizerIgnoresWeightsThatCannotBeRolled() {
        WeightedRandomizer<String> randomizer = new WeightedRandomizer<String>();
        randomizer.add(new WeightedChoice<String>("zero", 0));
        randomizer.add(new WeightedChoice<String>("negative", -5));

        // A negative weight used to make weightSum negative and nextInt(weightSum) throw.
        assertNull(randomizer.get(new Random(1L)));

        randomizer.add(new WeightedChoice<String>("valid", 3));

        Random rand = new Random(2L);
        for (int i = 0; i < 100; i++) {
            assertEquals("valid", randomizer.get(rand));
        }
    }

    @Test
    public void randomizerSurvivesNullEntries() {
        WeightedRandomizer<String> randomizer = new WeightedRandomizer<String>();
        randomizer.add(null);

        assertTrue(randomizer.isEmpty());
        assertNull(randomizer.get(new Random(1L)));
    }
}
