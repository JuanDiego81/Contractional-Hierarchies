package ch;

import static org.junit.Assert.*;
import org.junit.Before;
import org.junit.Test;
import java.util.HashMap;
import java.util.Map;

public class CHBidirectionalDijkstraTest {

    private Graph g;
    private Map<Long, Integer> rank;

    @Before
    public void setUp() {
        g = new Graph();
        g.addVertex(1, new Graph.Vertex(0, 0));
        g.addVertex(2, new Graph.Vertex(1, 1));
        g.addVertex(3, new Graph.Vertex(2, 2));
        g.addVertex(4, new Graph.Vertex(3, 3));

        // Graph structure:
        // 1 --(4)-- 2 --(1)-- 3
        //  \                /
        //   (8)          (2)
        //     \          /
        //          4

        g.addUndirectedEdge(1, 2, 4);
        g.addUndirectedEdge(2, 3, 1);
        g.addUndirectedEdge(1, 4, 8);
        g.addUndirectedEdge(3, 4, 2);

        // simple ascending rank map (simulating preprocessing)
        rank = new HashMap<>();
        rank.put(1L, 0);
        rank.put(2L, 1);
        rank.put(3L, 2);
        rank.put(4L, 3);
    }

    @Test
    public void testCHBidirectionalShortestPath_basic() {
        Result<Integer> dist = CHBidirectionalDijkstra.shortestPath(g, 4, 2, rank);
        assertEquals("Shortest path should have total cost 3", 3, (long) dist.result);
    }

    @Test
    public void testCHBidirectionalShortestPath_directConnection() {
        Result<Integer> dist = CHBidirectionalDijkstra.shortestPath(g, 1, 2, rank);
        assertEquals("Direct edge 1→2 should cost 4", 4, (long) dist.result);
    }

    @Test
    public void testCHBidirectionalShortestPath_noPathExists() {
        Graph dis = new Graph();
        dis.addVertex(1, new Graph.Vertex(0, 0));
        dis.addVertex(2, new Graph.Vertex(1, 1));
        dis.addVertex(3, new Graph.Vertex(2, 2));
        dis.addUndirectedEdge(1, 2, 4);

        Map<Long, Integer> disRank = new HashMap<>();
        disRank.put(1L, 0);
        disRank.put(2L, 1);
        disRank.put(3L, 2);

        Result<Integer> dist = CHBidirectionalDijkstra.shortestPath(dis, 1, 3, disRank);
        assertEquals("Unreachable vertex should return -1", -1, (long) dist.result);
    }

    @Test
    public void testCHBidirectionalShortestPath_sameNode() {
        Result<Integer> dist = CHBidirectionalDijkstra.shortestPath(g, 1, 1, rank);
        assertEquals("Distance from a node to itself should be 0", 0, (long) dist.result);
    }
}

