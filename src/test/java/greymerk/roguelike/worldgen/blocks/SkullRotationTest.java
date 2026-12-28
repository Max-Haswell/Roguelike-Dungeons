package greymerk.roguelike.worldgen.blocks;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import greymerk.roguelike.worldgen.Cardinal;

/**
 * {@link Skull} rotations are 16 discrete steps. These assertions only touch the pure arithmetic part (no tile
 * entity), so they run without a bootstrapped Minecraft.
 */
public class SkullRotationTest {

    @Test
    public void rotationWrapsAroundInsteadOfGoingNegative() {
        // north is 0; the -1 jitter used to produce -1 because Java's % keeps the sign
        assertEquals(15, Skull.wrapRotation(0, -1));
        assertEquals(0, Skull.wrapRotation(0, 0));
        assertEquals(1, Skull.wrapRotation(0, 1));
    }

    @Test
    public void everyDirectionStaysInRangeForEveryJitter() {
        for (Cardinal dir : Cardinal.directions) {
            int base = Skull.getDirectionValue(dir);
            for (int offset = -1; offset <= 1; offset++) {
                int rotation = Skull.wrapRotation(base, offset);
                assertEquals("rotation out of range for " + dir, rotation, rotation & 15);
                assertEquals(rotation, Math.floorMod(rotation, 16));
            }
        }
    }

    @Test
    public void directionsAreSixteenStepsApart() {
        assertEquals(0, Skull.getDirectionValue(Cardinal.NORTH));
        assertEquals(4, Skull.getDirectionValue(Cardinal.EAST));
        assertEquals(8, Skull.getDirectionValue(Cardinal.SOUTH));
        assertEquals(12, Skull.getDirectionValue(Cardinal.WEST));
    }
}
