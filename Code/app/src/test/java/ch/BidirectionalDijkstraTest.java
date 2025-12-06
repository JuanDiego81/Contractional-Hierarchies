package ch;

import static org.junit.Assert.*;
import org.junit.Before;
import org.junit.Test;

public class BidirectionalDijkstraTest {

    private Graph g;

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
    }

    @Test
    public void testBidirectionalShortestPath_basic() {
        Result<Integer> dist = BidirectionalDijkstra.shortestPath(g, 4, 2);
        assertEquals("Shortest path should be 3", (long) dist.result, 3);
    }

    @Test
    public void testBidirectionalShortestPath_directConnection() {
        Result<Integer> dist = BidirectionalDijkstra.shortestPath(g, 1, 2);
        assertEquals("Direct edge 1→2 should cost 4", (long) dist.result, 4);
    }

    @Test
    public void testBidirectionalShortestPath_noPathExists() {
        Graph dis = new Graph();
        dis.addVertex(1, new Graph.Vertex(0, 0));
        dis.addVertex(2, new Graph.Vertex(1, 1));
        dis.addVertex(3, new Graph.Vertex(2, 2));
        dis.addUndirectedEdge(1, 2, 4);

        Result<Integer> dist = BidirectionalDijkstra.shortestPath(dis, 1, 3);
        assertEquals("Unreachable vertex should return -1", -1, (long) dist.result);
    }

    @Test
    public void testBidirectionalShortestPath_sameNode() {
        Result<Integer> dist = BidirectionalDijkstra.shortestPath(g, 1, 1);
        assertEquals("Distance from a node to itself should be 0", 0, (long) dist.result);
    }
}

