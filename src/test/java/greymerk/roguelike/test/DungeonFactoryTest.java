package greymerk.roguelike.test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.Test;

import greymerk.roguelike.dungeon.base.DungeonFactory;
import greymerk.roguelike.dungeon.base.DungeonRoom;
import greymerk.roguelike.dungeon.base.IDungeonRoom;
import greymerk.roguelike.dungeon.rooms.DungeonCorner;
import greymerk.roguelike.dungeon.rooms.DungeonStorage;

public class DungeonFactoryTest extends MinecraftTest {

    private final Random rand = new Random(3L);

    @Test
    public void singleRoomsComeFirstInOrder() {
        DungeonFactory factory = new DungeonFactory();
        factory.addSingle(DungeonRoom.CORNER);
        factory.addSingle(DungeonRoom.STORAGE);

        assertTrue(factory.get(rand) instanceof DungeonCorner);
        assertTrue(factory.get(rand) instanceof DungeonStorage);
    }

    /**
     * Regression test: the factory used to remove entries from its "single" list while generating, so generating a
     * second level from the same settings silently lost all single rooms.
     */
    @Test
    public void copyStartsItsOwnSequence() {
        DungeonFactory factory = new DungeonFactory();
        factory.addSingle(DungeonRoom.CORNER);
        factory.addSingle(DungeonRoom.STORAGE);

        factory.get(rand);
        factory.get(rand);

        DungeonFactory copy = new DungeonFactory(factory);
        assertTrue(copy.get(rand) instanceof DungeonCorner);
        assertTrue(copy.get(rand) instanceof DungeonStorage);
    }

    @Test
    public void factoryAlwaysReturnsARoom() {
        DungeonFactory factory = new DungeonFactory();

        for (int i = 0; i < 100; ++i) {
            IDungeonRoom room = factory.get(rand);
            assertNotNull(room);
        }
    }

    @Test
    public void randomRoomsAreUsedWhenNoSinglesAreLeft() {
        DungeonFactory factory = new DungeonFactory();
        factory.addRandom(DungeonRoom.CORNER, 1);

        for (int i = 0; i < 20; ++i) {
            assertTrue(factory.get(rand) instanceof DungeonCorner);
        }
    }
}
