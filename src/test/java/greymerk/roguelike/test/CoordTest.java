package greymerk.roguelike.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import greymerk.roguelike.worldgen.Cardinal;
import greymerk.roguelike.worldgen.Coord;

public class CoordTest extends MinecraftTest {

    @Test
    public void subDoesNotMixAxes() {
        Coord coord = new Coord(10, 20, 30);
        coord.sub(new Coord(1, 2, 3));

        assertEquals(9, coord.getX());
        assertEquals(18, coord.getY());
        assertEquals(27, coord.getZ());
    }

    @Test
    public void cardinalDirectionsMoveTheExpectedAxis() {
        assertEquals(1, offset(Cardinal.EAST).getX());
        assertEquals(-1, offset(Cardinal.WEST).getX());
        assertEquals(1, offset(Cardinal.SOUTH).getZ());
        assertEquals(-1, offset(Cardinal.NORTH).getZ());
        assertEquals(1, offset(Cardinal.UP).getY());
        assertEquals(-1, offset(Cardinal.DOWN).getY());
    }

    @Test
    public void correctOrdersTwoCorners() {
        Coord one = new Coord(5, 6, 7);
        Coord two = new Coord(1, 2, 3);
        Coord.correct(one, two);

        assertEquals(1, one.getX());
        assertEquals(2, one.getY());
        assertEquals(3, one.getZ());
        assertEquals(5, two.getX());
        assertEquals(6, two.getY());
        assertEquals(7, two.getZ());
    }

    @Test
    public void equalsAndHashCodeAreNullAndTypeSafe() {
        Coord coord = new Coord(1, 2, 3);

        assertEquals(coord, new Coord(1, 2, 3));
        assertEquals(coord.hashCode(), new Coord(1, 2, 3).hashCode());
        assertNotEquals(coord, new Coord(1, 2, 4));
        assertNotEquals(coord, null);
        assertNotEquals(coord, "not a coord");
    }

    @Test
    public void copyConstructorDoesNotShareState() {
        Coord original = new Coord(1, 2, 3);
        Coord copy = new Coord(original);
        copy.add(Cardinal.UP);

        assertEquals(2, original.getY());
        assertEquals(3, copy.getY());
    }

    @Test
    public void distanceIgnoresHeight() {
        double distance = new Coord(0, 0, 0).distance(new Coord(3, 100, 4));
        assertTrue(Math.abs(distance - 5.0D) < 1.0E-9D);
    }

    private static Coord offset(Cardinal dir) {
        Coord coord = new Coord(0, 0, 0);
        coord.add(dir);
        return coord;
    }
}
