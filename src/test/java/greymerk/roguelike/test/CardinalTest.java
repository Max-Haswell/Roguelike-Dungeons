package greymerk.roguelike.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import net.minecraft.util.EnumFacing;

import org.junit.Test;

import greymerk.roguelike.worldgen.Cardinal;

public class CardinalTest extends MinecraftTest {

    @Test
    public void reverseIsAnInvolution() {
        for (Cardinal dir : Cardinal.values()) {
            assertEquals(dir, Cardinal.reverse(Cardinal.reverse(dir)));
        }
    }

    @Test
    public void leftAndRightAreOpposites() {
        for (Cardinal dir : Cardinal.directions) {
            assertEquals(Cardinal.right(dir), Cardinal.reverse(Cardinal.left(dir)));
            assertEquals(Cardinal.left(dir), Cardinal.reverse(Cardinal.right(dir)));
            assertNotEquals(dir, Cardinal.left(dir));
            assertNotEquals(dir, Cardinal.right(dir));
        }
    }

    @Test
    public void orthogonalPairsArePerpendicularAndDistinct() {
        for (Cardinal dir : new Cardinal[] { Cardinal.NORTH, Cardinal.EAST, Cardinal.SOUTH, Cardinal.WEST }) {
            Cardinal[] orth = Cardinal.orthogonal(dir);
            assertEquals(2, orth.length);
            assertNotEquals(orth[0], orth[1]);
            assertNotEquals(dir, orth[0]);
            assertNotEquals(dir, orth[1]);
            assertTrue(isHorizontal(orth[0]) && isHorizontal(orth[1]));
        }
    }

    /**
     * Regression test: the mapping used to be mirrored (NORTH to EnumFacing.SOUTH). Cardinal.NORTH is -Z, exactly
     * like EnumFacing.NORTH, so the two enums must agree.
     */
    @Test
    public void facingMatchesTheMinecraftDirection() {
        assertEquals(EnumFacing.NORTH, Cardinal.facing(Cardinal.NORTH));
        assertEquals(EnumFacing.SOUTH, Cardinal.facing(Cardinal.SOUTH));
        assertEquals(EnumFacing.EAST, Cardinal.facing(Cardinal.EAST));
        assertEquals(EnumFacing.WEST, Cardinal.facing(Cardinal.WEST));
        assertEquals(EnumFacing.UP, Cardinal.facing(Cardinal.UP));
        assertEquals(EnumFacing.DOWN, Cardinal.facing(Cardinal.DOWN));
    }

    private static boolean isHorizontal(Cardinal dir) {
        return dir == Cardinal.NORTH || dir == Cardinal.EAST || dir == Cardinal.SOUTH || dir == Cardinal.WEST;
    }
}
