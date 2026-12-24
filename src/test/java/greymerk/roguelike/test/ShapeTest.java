package greymerk.roguelike.test;

import static org.junit.Assert.assertEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Test;

import greymerk.roguelike.worldgen.Coord;
import greymerk.roguelike.worldgen.shapes.RectSolid;

public class ShapeTest extends MinecraftTest {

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

    private static Set<Coord> unique(List<Coord> coords) {
        return new HashSet<Coord>(coords);
    }
}
