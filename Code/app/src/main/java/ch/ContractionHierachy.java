package ch;

import java.util.*;
import ch.Graph.Edge;

public class ContractionHierachy {
    private final Graph baseGraph;
    private final Graph augmented;
    private final Map<Long, Integer> vertexRank = new HashMap<>();
    private final Map<Long, List<Edge>> collectedShortcuts = new HashMap<>();

    public ContractionHierachy(Graph graph) {
        this.baseGraph = graph;
        this.augmented = new Graph();
    }

    /**
     * Executes the contraction process and collects all shortcuts.
     */
    public Map<Long, List<Edge>> preprocess() {
        long startTime = System.nanoTime();

        PriorityQueue<PQElem> queue = new PriorityQueue<>();
        Set<Long> contracted = new HashSet<>();

        // Initial priority values
        for (long v : baseGraph.getVertexIDs()) {
            queue.add(new PQElem(baseGraph.getEdgeDifference(v), v));  // Initialize a priority queue where each vertex’s priority equals how many extra edges (shortcuts) its contraction would create.
        }

        int rankCounter = 0;
        int lazyCount = 0;
        final int REBUILD_INTERVAL = 100;    // After every 100 contracted vertices, check whether the queue has become too dirty (too many lazy updates). If so, rebuild it from scratch.
        final double REBUILD_RATIO = 1.0;    // ratio 1, meaning if in the last 100 contractions there are 100 lazy updates or more, rebuild from scract

        while (!queue.isEmpty()) {
            PQElem elem = queue.poll();
            long v = elem.v;

            if (contracted.contains(v)) continue;

            // lazy update: re-evaluate difference
            int current = baseGraph.getEdgeDifference(v);
            if (current > elem.key) {
                queue.add(new PQElem(current, v));
                lazyCount++;
                continue;
            }

            // Collect neighbor IDs before modifying the graph
            Set<Long> neighborsID = new HashSet<>();
            List<Graph.Edge> neighborEdges = baseGraph.getNeighbours(v);
            if (neighborEdges != null) {
                for (Graph.Edge edge : neighborEdges) {
                    neighborsID.add(edge.to);
                }
            }

            // Contract v and store the generated shortcuts
            Map<Long, List<Edge>> newShortcuts = baseGraph.contract(v);

            for (Map.Entry<Long, List<Edge>> e : newShortcuts.entrySet()) {
                long from = e.getKey();
                List<Edge> edges = e.getValue();

                if (!collectedShortcuts.containsKey(from)) {
                    collectedShortcuts.put(from, new ArrayList<>(edges));
                } else {
                    collectedShortcuts.get(from).addAll(edges);
                }
            }

            contracted.add(v);
            vertexRank.put(v, rankCounter++);

            // Refresh priorities for uncontracted neighbours
            for (long n : neighborsID) {
                if (!contracted.contains(n)) {
                    queue.add(new PQElem(baseGraph.getEdgeDifference(n), n));
                }
            }

            // Too many lazy updates → rebuild the queue
/*             if (rankCounter % REBUILD_INTERVAL == 0 &&
                lazyCount > REBUILD_RATIO * REBUILD_INTERVAL) {
                queue.clear();
                for (long x : baseGraph.getVertexIDs()) {
                    if (!contracted.contains(x)) {
                        queue.add(new PQElem(baseGraph.getEdgeDifference(x), x));
                    }
                }
                lazyCount = 0;
            } */
        }

        long endTime = System.nanoTime();
        System.out.printf("Contraction hierarchy completed: %d vertices processed in %.3f s%n",
                rankCounter, (endTime - startTime) / 1e9);

        return collectedShortcuts;
    }

    /**
     * Builds an augmented copy of the input graph with all shortcuts and ranks.
     */
    public Graph buildAugmentedGraph() {
        long totalStart = System.nanoTime();

        // --- Step 1: clone base graph ---
        for (var entry : baseGraph.getVertices().entrySet()) {
            long id = entry.getKey();
            Graph.Vertex v = entry.getValue();
            augmented.addVertex(id, new Graph.Vertex(v.x, v.y));
        }

        for (var entry : baseGraph.getEdges().entrySet()) {
            long from = entry.getKey();
            for (Graph.Edge e : entry.getValue()) {
                augmented.addEdge(from, e.to, -1, e.weight);  // ORIGNAL VERTICES MARKED WITH -1
            }
        }

        System.out.println("Original graph copied into augmented structure.");

       // --- Step 2: compute shortcuts & ranks ---
        Map<Long, List<Edge>> newShortcuts = preprocess();   // map that contains vertices and the values are the list of new shortcuts

        // Count total shortcut edges (not just vertices)
        int shortcutEdges = 0;
        for (List<Edge> list : newShortcuts.values()) {
            shortcutEdges += list.size();
        }
        System.out.println("Shortcuts generated: " + shortcutEdges);

        // --- Step 3: insert shortcuts into augmented graph ---
        for (var entry : newShortcuts.entrySet()) {    // loop thorugh the map keys
            long from = entry.getKey();
            for (Edge e : entry.getValue()) {     // add shortcut from (above) to (these all get picked from the map of the new shortcuts)
                augmented.addEdge(from, e.to, e.contracted, e.weight);
            }
        }


        long totalEnd = System.nanoTime();
        double seconds = (totalEnd - totalStart) / 1e9;
        double minutes = seconds / 60.0;
        System.out.printf("Augmented graph built in %.2f seconds (%.2f minutes)%n", seconds, minutes);

        return augmented;
    }

    public Map<Long, Integer> getRankMap() {
        return vertexRank;
    }

    public Result<Integer> query(long s, long t) {
        return new Result<>(0, 0, 0);
    }
}







