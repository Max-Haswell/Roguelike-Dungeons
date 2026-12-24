package greymerk.roguelike.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.Test;

import greymerk.roguelike.util.mst.Edge;
import greymerk.roguelike.util.mst.MinimumSpanningTree;

public class MinimumSpanningTreeTest extends MinecraftTest {

    private static final int SIZE = 7;
    private static final int EDGE_LENGTH = 17;

    @Test
    public void layoutHasTheExpectedGrid() {
        MinimumSpanningTree mst = new MinimumSpanningTree(new Random(1L), SIZE, EDGE_LENGTH);

        assertEquals(SIZE * SIZE, mst.getPointPositions().size());
        // a spanning tree over n points always has exactly n - 1 edges
        assertEquals(SIZE * SIZE - 1, mst.getEdges().size());
    }

    /**
     * Regression test: the edges were kept in a HashSet of a class without equals/hashCode, so their iteration order
     * depended on identity hash codes and changed between JVM runs - the same seed produced differently decorated
     * dungeons.
     */
    @Test
    public void edgeOrderIsStableForTheSameSeed() {
        List<Edge> first = new MinimumSpanningTree(new Random(12345L), SIZE, EDGE_LENGTH).getEdges();
        List<Edge> second = new MinimumSpanningTree(new Random(12345L), SIZE, EDGE_LENGTH).getEdges();

        assertEquals(first.size(), second.size());

        for (int i = 0; i < first.size(); ++i) {
            assertEquals(first.get(i).getPoints()[0].getPosition(), second.get(i).getPoints()[0].getPosition());
            assertEquals(first.get(i).getPoints()[1].getPosition(), second.get(i).getPoints()[1].getPosition());
        }
    }

    @Test
    public void differentSeedsProduceDifferentLayouts() {
        List<Edge> first = new MinimumSpanningTree(new Random(1L), SIZE, EDGE_LENGTH).getEdges();
        List<Edge> second = new MinimumSpanningTree(new Random(2L), SIZE, EDGE_LENGTH).getEdges();

        boolean differs = false;
        for (int i = 0; i < Math.min(first.size(), second.size()); ++i) {
            if (!first.get(i).getPoints()[0].getPosition().equals(second.get(i).getPoints()[0].getPosition())) {
                differs = true;
                break;
            }
        }

        assertTrue("two different seeds should not produce the same layout", differs);
    }
}
