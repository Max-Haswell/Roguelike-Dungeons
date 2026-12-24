package greymerk.roguelike.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.BeforeClass;
import org.junit.Test;

import greymerk.roguelike.worldgen.Coord;
import greymerk.roguelike.worldgen.MetaBlock;
import greymerk.roguelike.worldgen.blocks.BlockType;
import greymerk.roguelike.worldgen.shapes.RectHollow;

/** {@link RectHollow} writes real blocks, so these tests need a bootstrapped Minecraft. */
public class ShapeFillTest extends MinecraftTest {

    private final Random rand = new Random(1L);

    @BeforeClass
    public static void requireWorld() {
        requireMinecraft();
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

}
