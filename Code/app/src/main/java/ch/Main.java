package ch;

import java.io.FileNotFoundException;
import java.util.Map;
import java.util.Scanner;

class Main {

    private static Graph readGraph(Scanner sc) {
        if (!sc.hasNextLine()) {
            throw new IllegalArgumentException("Empty input");
        }

        String[] header = sc.nextLine().trim().split("\\s+");
        if (header.length < 2) {
            throw new IllegalArgumentException("Invalid header line");
        }

        int n = Integer.parseInt(header[0]);
        int m = Integer.parseInt(header[1]);

        Graph g = new Graph();

        // --- Read vertices ---
        for (int i = 0; i < n && sc.hasNextLine(); i++) {
            String line = sc.nextLine().trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split("\\s+");
            long id = Long.parseLong(parts[0]);
            float x = Float.parseFloat(parts[1]);
            float y = Float.parseFloat(parts[2]);

            g.addVertex(id, new Graph.Vertex(x, y));

            // Optional rank (4th field)
            if (parts.length >= 4) {
                int rank = Integer.parseInt(parts[3]);
                g.getRankMap().put(id, rank);
            }
        }

        // --- Read edges ---
        for (int i = 0; i < m && sc.hasNextLine(); i++) {
            String line = sc.nextLine().trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split("\\s+");
            long u = Long.parseLong(parts[0]);
            long v = Long.parseLong(parts[1]);
            int w = Integer.parseInt(parts[2]);

            long contracted = -1;
            if (parts.length >= 4) {
                contracted = Long.parseLong(parts[3]);
            }

            g.addUndirectedEdge(u, v, contracted, w);
        }

        // System.out.println("Loaded " + g.getVertexCount() + " vertices and " + g.getEdgeCount() / 2 + " edges.");
        return g;
    }

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        // Read graph always from STDIN first
        Graph graph = readGraph(sc);

        if (args.length == 3) {
            // Manual testing mode: algorithm in CLI args
            String algo = args[0];
            long s = Long.parseLong(args[1]);
            long t = Long.parseLong(args[2]);
            runQuery(graph, algo, s, t);
        } else {
            // Experiment mode: queries from STDIN after graph
            while (sc.hasNext()) {
                String algo = sc.next();
                long s = sc.nextLong();
                long t = sc.nextLong();
                runQuery(graph, algo, s, t);
            }
        }
        sc.close();
    }

    private static void runQuery(Graph graph, String algo, long s, long t) throws FileNotFoundException {
        Result<Integer> res;

        if (algo.equals("dijkstra")) {
            res = Dijkstra.shortestPath(graph, s, t);
        } else if (algo.equals("bidijkstra")) {
            res = BidirectionalDijkstra.shortestPath(graph, s, t);
        }  
        else if (algo.equals("preprocessCH")) {
            ContractionHierachy ch = new ContractionHierachy(graph);
            long start = System.currentTimeMillis();

            Graph augmented = ch.buildAugmentedGraph();
            BuildingGraph.writeGraph(augmented, ch.getRankMap(), "denmark_augmented.graph");

            long end = System.currentTimeMillis();
            System.out.println("Preprocessing finished in " + (end - start) / 1000.0 + " seconds.");
            return;
        }
        else if (algo.equals("chbidijkstra")) {
            // We assume 'graph' is already the augmented graph
            // (e.g. from denmark_augmented.graph) and ranks were loaded in readGraph
            Map<Long, Integer> rankMap = graph.getRankMap();
            res = CHBidirectionalDijkstra.shortestPath(graph, s, t, rankMap);
        } else {
            System.out.println("something is off in main  0 0 -1");
            return;
        }

        System.out.println(res.time + " " + res.relaxed + " " + res.result);
    }
}



