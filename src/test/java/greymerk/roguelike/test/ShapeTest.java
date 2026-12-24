package greymerk.roguelike.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.Test;

import greymerk.roguelike.worldgen.Coord;
import greymerk.roguelike.worldgen.MetaBlock;
import greymerk.roguelike.worldgen.blocks.BlockType;
import greymerk.roguelike.worldgen.shapes.RectHollow;
import greymerk.roguelike.worldgen.shapes.RectSolid;

public class ShapeTest extends MinecraftTest {

    private final Random rand = new Random(1L);

    @Test
    public void solidCubeContainsEveryBlockOnce() {
        List<Coord> coords = new RectSolid(new Coord(0, 0, 0), new Coord(2, 2, 2)).get();

        assertEquals(27, coords.size());
        assertEquals(27, unique(coords).size());
    }

    @Test
    public void reversedCornersDescribeTheSameBox() {
        List<Coord> forward = new RectSolid(new Coord(0, 0, 0), new Coord(2, 2, 2)).get();
        List<Coord> backward = new RectSolid(new Coord(2, 2, 2), new Coord(0, 0, 0)).get();

        assertEquals(forward.size(), backward.size());
        assertEquals(unique(forward), unique(backward));
    }

    @Test
    public void singleBlockAndFlatBoxesWork() {
        assertEquals(1, new RectSolid(new Coord(4, 5, 6), new Coord(4, 5, 6)).get().size());
        assertEquals(9, new RectSolid(new Coord(0, 7, 0), new Coord(0, 7, 2)).get().size());
        assertEquals(9, new RectSolid(new Coord(0, 7, 0), new Coord(2, 7, 2)).get().size());
    }

    @Test
    public void hollowBoxIsHollowAndKeepsItsSize() {
        InMemoryWorldEditor editor = new InMemoryWorldEditor();
        Coord start = new Coord(0, 0, 0);
        Coord end = new Coord(4, 4, 4);

        RectHollow.fill(editor, rand, start, end, BlockType.get(BlockType.STONE_BRICK));

        // shell written, inside carved out, nothing outside touched
        assertFalse(editor.isAirBlock(new Coord(0, 0, 0)));
        assertTrue(editor.isAirBlock(new Coord(2, 2, 2)));
        assertTrue(editor.isAirBlock(new Coord(-1, 2, 2)));
        assertEquals(5 * 5 * 5 - 3 * 3 * 3, countNonAir(editor, 0, 0, 0, 4, 4, 4));
    }

    /**
     * Regression test: a shell thinner than three blocks has no inside, but the inner carve used to re-order the two
     * corners and dig sideways outside of the requested box.
     */
    @Test
    public void thinHollowBoxDoesNotDigOutsideOfItself() {
        InMemoryWorldEditor editor = new InMemoryWorldEditor();
        MetaBlock stone = BlockType.get(BlockType.STONE_SMOOTH);
        for (int x = -3; x <= 3; ++x) {
            for (int y = 0; y <= 4; ++y) {
                for (int z = -3; z <= 3; ++z) {
                    stone.set(editor, rand, new Coord(x, y, z));
                }
            }
        }

        Coord start = new Coord(0, 1, 0);
        Coord end = new Coord(0, 3, 2);
        RectHollow.fill(editor, rand, start, end, BlockType.get(BlockType.STONE_BRICK));

        for (int x = -3; x <= 3; ++x) {
            for (int y = 0; y <= 4; ++y) {
                for (int z = -3; z <= 3; ++z) {
                    if (x == 0 && y >= 1 && y <= 3 && z >= 0 && z <= 2) continue;
                    assertFalse(
                            "hollow fill removed a block outside of the box at " + x + "," + y + "," + z,
                            editor.isAirBlock(new Coord(x, y, z)));
                }
            }
        }
    }

    private static int countNonAir(InMemoryWorldEditor editor, int x1, int y1, int z1, int x2, int y2, int z2) {
        int count = 0;
        for (int x = x1; x <= x2; ++x) {
            for (int y = y1; y <= y2; ++y) {
                for (int z = z1; z <= z2; ++z) {
                    if (!editor.isAirBlock(new Coord(x, y, z))) count++;
                }
            }
        }
        return count;
    }

    private static Set<Coord> unique(List<Coord> coords) {
        return new HashSet<Coord>(coords);
    }
}
