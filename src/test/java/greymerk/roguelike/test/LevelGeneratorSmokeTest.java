package greymerk.roguelike.test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.BeforeClass;
import org.junit.Test;

import greymerk.roguelike.dungeon.DungeonLevel;
import greymerk.roguelike.dungeon.ILevelGenerator;
import greymerk.roguelike.dungeon.LevelGeneratorClassic;
import greymerk.roguelike.dungeon.LevelGeneratorMST;
import greymerk.roguelike.dungeon.base.DungeonFactory;
import greymerk.roguelike.dungeon.base.DungeonRoom;
import greymerk.roguelike.dungeon.base.SecretFactory;
import greymerk.roguelike.dungeon.segment.Segment;
import greymerk.roguelike.dungeon.segment.SegmentGenerator;
import greymerk.roguelike.dungeon.settings.LevelSettings;
import greymerk.roguelike.theme.Theme;
import greymerk.roguelike.worldgen.Coord;

/**
 * Smoke tests for the layout generators: they build whole levels inside {@link InMemoryWorldEditor}.
 * <p>
 * The generators run rooms, tunnels, segments, spawners and loot, so a crash anywhere in that chain fails the test.
 * Every test has a timeout - a regression that makes the layout loop spin forever (the class of bug fixed in v1)
 * fails here instead of hanging a server.
 */
public class LevelGeneratorSmokeTest extends MinecraftTest {

    @BeforeClass
    public static void requireWorld() {
        requireMinecraft();
    }

    private static final int START_Y = 50;

    @Test(timeout = 180000)
    public void classicGeneratorBuildsLevels() {
        for (int seed = 0; seed < 20; ++seed) {
            InMemoryWorldEditor editor = new InMemoryWorldEditor(seed, 0);
            Random rand = new Random(seed);
            Coord start = new Coord(0, START_Y, 0);

            DungeonLevel level = new DungeonLevel(editor, rand, settings(6, 48, 6), new Coord(start));
            ILevelGenerator generator = new LevelGeneratorClassic(editor, rand, level);
            level.generate(generator, new Coord(start), null);

            assertFalse("seed " + seed + " produced no nodes", generator.getNodes().isEmpty());
            assertNotNull("seed " + seed + " has no end node", generator.getEnd());
            assertTrue("seed " + seed + " wrote no blocks", editor.getWrites() > 0);
        }
    }

    /** The smallest layout the settings allow must still terminate and produce something. */
    @Test(timeout = 120000)
    public void classicGeneratorHandlesMinimalSettings() {
        for (int seed = 0; seed < 10; ++seed) {
            InMemoryWorldEditor editor = new InMemoryWorldEditor(seed, 0);
            Random rand = new Random(seed);
            Coord start = new Coord(0, START_Y, 0);

            DungeonLevel level = new DungeonLevel(editor, rand, settings(2, 8, 1), new Coord(start));
            ILevelGenerator generator = new LevelGeneratorClassic(editor, rand, level);
            level.generate(generator, new Coord(start), null);

            assertFalse(generator.getNodes().isEmpty());
            assertNotNull(generator.getEnd());
        }
    }

    /** The MST generator has a much larger layout; three seeds are enough to cover it. */
    @Test(timeout = 180000)
    public void mstGeneratorBuildsLevels() {
        for (int seed = 0; seed < 3; ++seed) {
            InMemoryWorldEditor editor = new InMemoryWorldEditor(seed, 0);
            Random rand = new Random(seed);
            Coord start = new Coord(0, START_Y, 0);

            DungeonLevel level = new DungeonLevel(editor, rand, settings(6, 48, 6), new Coord(start));
            ILevelGenerator generator = new LevelGeneratorMST(editor, rand, level);
            level.generate(generator, new Coord(start), null);

            assertFalse(generator.getNodes().isEmpty());
            assertNotNull(generator.getEnd());
            assertTrue(editor.getWrites() > 0);
        }
    }

    /** Two runs with the same seed must produce the same layout and the same number of writes. */
    @Test(timeout = 120000)
    public void generationIsDeterministicForTheSameSeed() {
        int first = writesForSeed(4242L);
        int second = writesForSeed(4242L);

        assertTrue(first > 0);
        assertTrue("same seed produced " + first + " and " + second + " writes", first == second);
    }

    private static int writesForSeed(long seed) {
        InMemoryWorldEditor editor = new InMemoryWorldEditor(seed, 0);
        Random rand = new Random(seed);
        Coord start = new Coord(0, START_Y, 0);

        DungeonLevel level = new DungeonLevel(editor, rand, settings(6, 48, 6), new Coord(start));
        ILevelGenerator generator = new LevelGeneratorClassic(editor, rand, level);
        level.generate(generator, new Coord(start), null);

        return editor.getWrites();
    }

    private static LevelSettings settings(int numRooms, int range, int scatter) {
        LevelSettings settings = new LevelSettings();
        settings.setNumRooms(numRooms);
        settings.setRange(range);
        settings.setScatter(scatter);
        settings.setTheme(Theme.getTheme(Theme.OAK));
        settings.setRooms(new DungeonFactory(DungeonRoom.CORNER));
        settings.setSecrets(new SecretFactory());
        settings.setSegments(new SegmentGenerator(Segment.ARCH));
        return settings;
    }
}
