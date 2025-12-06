package ch;

import java.io.*;
import java.util.*;
import ch.Graph.Edge;

public class BuildingGraph{

    /**
     * Writes a graph (augmented or not) to a .graph file, including rank information if provided.
     */
    public static void writeGraph(Graph g, Map<Long, Integer> rankMap, String filename) {
        long totalStart = System.nanoTime();

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))) {
            int vertexCount = g.vertices.size();
            int edgeCount = g.m;

            writer.write(vertexCount + " " + edgeCount);
            writer.newLine();

            // Write vertices with rank info
            for (var entry : g.vertices.entrySet()) {
                long id = entry.getKey();
                Graph.Vertex v = entry.getValue();
                int rank;
                if (rankMap != null) {
                    rank = rankMap.getOrDefault(id, -1);
                } 
                else {
                    rank = -1;
                }
                writer.write(id + " " + v.x + " " + v.y + " " + rank);
                writer.newLine();
            }

            // Write all edges
            for (var entry : g.getEdges().entrySet()) {
                long from = entry.getKey();
                for (Edge e : entry.getValue()) {
                    writer.write(from + " " + e.to + " " + e.weight + " " + e.contracted);
                    writer.newLine();
                }
            }

            System.out.printf("Graph written to '%s'%n", filename);

        } catch (IOException e) {
            System.err.println("Failed to write graph: " + e.getMessage());
        }

        long totalEnd = System.nanoTime();
        System.out.printf("Total export time: %.3f s%n", (totalEnd - totalStart) / 1e9);
    }
}

