package ch;

import static org.junit.Assert.*;
import org.junit.Before;
import org.junit.Test;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ContractionHierarchyTest {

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


        rank = computeRanks(g);
    }

    /** 
     * Simulates CH preprocessing for test graphs.
     * Assigns ranks based on edge difference (like real CH preprocessing would do).
     */
    private Map<Long, Integer> computeRanks(Graph g) {
        Map<Long, Integer> rankMap = new HashMap<>();
        Map<Long, Boolean> contracted = new HashMap<>();

        // Simple preprocessing simulation:
        // Contract nodes in increasing order of edge difference.
        int currentRank = 0;
        while (rankMap.size() < g.getVertexCount()) {
            long bestNode = -1;
            int bestPriority = Integer.MAX_VALUE;

            for (long v : g.getVertexIDs()) {
                if (contracted.getOrDefault(v, false)) continue;
                int priority = g.getEdgeDifference(v);
                if (priority < bestPriority) {
                    bestPriority = priority;
                    bestNode = v;
                }
            }

            if (bestNode == -1) break;
            rankMap.put(bestNode, currentRank++);
            contracted.put(bestNode, true);
        }

        return rankMap;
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

        Map<Long, Integer> disRank = computeRanks(dis);

        Result<Integer> dist = CHBidirectionalDijkstra.shortestPath(dis, 1, 3, disRank);
        assertEquals("Unreachable vertex should return -1", -1, (long) dist.result);
    }

    @Test
    public void testCHBidirectionalShortestPath_sameNode() {
        Result<Integer> dist = CHBidirectionalDijkstra.shortestPath(g, 1, 1, rank);
        assertEquals("Distance from a node to itself should be 0", 0, (long) dist.result);
    }

     @Test
    public void testGetWeight_existingEdge() {
        int weight = g.getWeight(1, 2);
        assertEquals("Weight between 1 and 2 should be 4", 4, weight);
    }

    @Test
    public void testGetWeight_nonExistingEdge() {
        int weight = g.getWeight(1, 3);
        assertEquals("Nonexistent edge should return -1", -1, weight);
    }

    @Test
    public void testGetWeight_symmetricEdge() {
        int weight = g.getWeight(2, 1);
        assertEquals("Since the graph is undirected, 2→1 should also be 4", 4, weight);
    }


    @Test
    public void testPreprocessAssignsRanks() {
        ContractionHierachy ch = new ContractionHierachy(g);
        ch.preprocess();

        Map<Long, Integer> ranks = ch.getRankMap();
        assertNotNull("Rank map should not be null", ranks);
        assertEquals("All 4 vertices should have a rank assigned", 4, ranks.size());

        // Verify rank range (0..3)
        boolean hasZero = false;
        boolean hasThree = false;
        for (Integer r : ranks.values()) {
            if (r == 0) hasZero = true;
            if (r == 3) hasThree = true;
        }
        assertTrue("Ranks should start at 0", hasZero);
        assertTrue("Ranks should include 3", hasThree);
    }
}


