package ch;

import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public class Graph {
    int n, m;
    private Map<Long, Integer> rankMap = new HashMap<>();
    private Set<Long> contracted = new HashSet<>();

    public static class Vertex {
        float x, y;

        public Vertex(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }

    public class Edge {
        long to;
        int weight;
        long contracted; // only used by contraction hierarchy

        public Edge(long to, int weight, long contracted) {
            this.to = to;
            this.weight = weight;
            this.contracted = contracted;
        }
    }

    private Map<Long, List<Edge>> edges;
    Map<Long, Vertex> vertices;

    public Graph() {
        this.n = 0;  // vertices
        this.m = 0;  // edges
        this.edges = new HashMap<>();
        this.vertices = new HashMap<>();
    }

    public Set<Long> getVertexIDs() {
        return vertices.keySet();
    }

    public Map<Long, List<Edge>> getEdges() {
    return edges;
    }

    public Map<Long, Vertex> getVertices() {
        return vertices;
    }


    public Set<Long> getAllVertices() { return this.vertices.keySet(); }
    public Map<Long, Integer> getRankMap() { return rankMap; }
    public int getVertexCount() { return this.n; }
    public int getEdgeCount() { return this.m; }

    public void addVertex(long id, Vertex v) {
        this.vertices.put(id, v);
        this.n++;
    }

    public void addEdge(long from, long to, long contracted, int weight) {
        edges.computeIfAbsent(from, k -> new ArrayList<>())
             .add(new Edge(to, weight, contracted));
        this.m++;
    }

    public void addUndirectedEdge(long u, long v, long contracted, int weight) {
        addEdge(u, v, contracted, weight);
        addEdge(v, u, contracted, weight);
    }

    public boolean containsContracted(long v) {
        return contracted.contains(v);
    }

    public void addUndirectedEdge(long u, long v, int weight) {
        addUndirectedEdge(u, v, -1, weight);
    }

    public List<Edge> getNeighbours(long u) {
        return this.edges.get(u);
    }

    public Vertex getVertex(long id) {
        return this.vertices.get(id);
    }

    public int degree(long v) {
        return this.edges.get(v).size();
    }

    public Map<Long, List<Edge>> contract(long vertexId) {
        Map<Long, List<Edge>> newShortcuts = new HashMap<>();   // map to keep trakc of shorcuts added
        List<Edge> adjList = edges.get(vertexId);   // So now we can safely remove vertex v and its incident edges.

        if (adjList == null || adjList.isEmpty()) {
            return newShortcuts;
        }

        List<Edge> localNeighbours = new ArrayList<>(adjList);

        // For each distinct pair of neighbors
        for (int i = 0; i < localNeighbours.size(); i++) {
            Edge e1 = localNeighbours.get(i);
            long nodeA = e1.to;
            int distA = e1.weight;

            for (int j = i + 1; j < localNeighbours.size(); j++) {
                Edge e2 = localNeighbours.get(j);
                long nodeB = e2.to;
                int distB = e2.weight;

                int viaV = distA + distB;

                // Direct edge check
                int existing = getWeight(nodeA, nodeB);
                if (existing != -1 && existing <= viaV) {
                    continue; // already as short or shorter, skip
                }

                // Run local Dijkstra (witness search)
                int alt = limitedDijkstra(nodeA, nodeB, vertexId, viaV);

                if (alt > viaV) {
                    addUndirectedEdge(nodeA, nodeB, vertexId, viaV);   // shortcut added to graph

                    // --- Handle nodeA → nodeB ---
                    if (!newShortcuts.containsKey(nodeA)) {   // if nodeA is not already in the map, put it with an empty list as value
                        newShortcuts.put(nodeA, new ArrayList<Edge>());
                    }
                    newShortcuts.get(nodeA).add(new Edge(nodeB, viaV, vertexId));  // get the list of edges starting from nodeA and add the new edge to it

                    // --- Handle nodeB → nodeA ---
                    if (!newShortcuts.containsKey(nodeB)) {   // if nodeB is not already in the map, put it with an empty list as value
                        newShortcuts.put(nodeB, new ArrayList<Edge>());
                    }
                    newShortcuts.get(nodeB).add(new Edge(nodeA, viaV, vertexId));   // get the list of edges starting from nodeB and add the new edge to it

                }
            }
        }

        // Remove references to the contracted node
        for (Edge e : localNeighbours) {    // these removes the edges going to the contracted vertex
            long neighbor = e.to;
            List<Edge> list = edges.get(neighbor);   // this 
            if (list != null) {
                boolean removed = list.removeIf(x -> x.to == vertexId);   // this lambda loops thorugh the whole lists, like  a while loop, returns true if at least one element is removed
                if (removed) m--;  // we decrement the total edge counter by one
            }
        }

        // Remove vertex completely
        int outgoing = adjList.size();
        edges.remove(vertexId);
        m -= outgoing;     // these removes the edges going out the contracted vertex

        return newShortcuts;
    }


    public int getEdgeDifference(long vertexId) {
        List<Edge> adjList = edges.get(vertexId);
        if (adjList == null || adjList.isEmpty()) {
            return 0;
        }

        int edgesRemoved = adjList.size();
        int shortcutsAdded = 0;

        for (int i = 0; i < adjList.size(); i++) {
            Edge e1 = adjList.get(i);
            long a = e1.to;    // edge e1 goes to vertex .to
            int distA = e1.weight;   

            for (int j = i + 1; j < adjList.size(); j++) {
                Edge e2 = adjList.get(j);
                long b = e2.to;
                int distB = e2.weight;

                int viaV = distA + distB;

                int direct = getWeight(a, b);
                if (direct != -1 && direct <= viaV) {
                    continue; // no shortcut needed
                }

                int alt = limitedDijkstra(a, b, vertexId, viaV);
                if (alt > viaV) {
                    shortcutsAdded++;
                }
            }
        }

        return shortcutsAdded - edgesRemoved;
    }


    private int limitedDijkstra(long src, long target, long forbidden, int limit) {
        PriorityQueue<PQElem> pq = new PriorityQueue<>();
        Map<Long, Integer> dist = new HashMap<>();
        Set<Long> visited = new HashSet<>();

        pq.add(new PQElem(0, src));
        dist.put(src, 0);

        while (!pq.isEmpty()) {
            PQElem elem = pq.poll();
            if (!visited.add(elem.v)) continue;
            if (elem.v == target) return elem.key;
            if (elem.key > limit) return Integer.MAX_VALUE;
            if (elem.v == forbidden) continue;

            List<Graph.Edge> neighbours = getNeighbours(elem.v);
            if (neighbours == null) continue;

            for (Graph.Edge e : neighbours) {
                if (e.to == forbidden) continue;
                int newDistance = elem.key + e.weight;
                if (newDistance < dist.getOrDefault(e.to, Integer.MAX_VALUE)) {
                    dist.put(e.to, newDistance);
                    pq.add(new PQElem(newDistance, e.to));
                }
            }
        }
        return Integer.MAX_VALUE;
    }

        public int getWeight(long source, long destination) {
        // Retrieve all outgoing connections from this vertex
        List<Edge> adjacent = edges.get(source);
        if (adjacent == null || adjacent.isEmpty()) {
            return -1;  // no outgoing edges at all
        }

        // Scan the adjacency list to find the matching edge
        for (Edge connection : adjacent) {
            if (connection.to == destination) {
                return connection.weight;  // direct edge found
            }
        }

        // If we reach here, there is no direct connection
        return -1;
    }


/* public void storeGraph(String filename, Map<Long, Integer> rankMap) throws FileNotFoundException {
    try (PrintWriter out = new PrintWriter(filename)) {
        out.println(getVertexCount() + " " + getEdgeCount() / 2);  // halve because we store only one direction
        for (Map.Entry<Long, Vertex> entry : vertices.entrySet()) {
            long vertexId = entry.getKey();
            Vertex coordinates = entry.getValue();
            int rank = rankMap.getOrDefault(vertexId, -1);
            out.println(vertexId + " " + coordinates.x + " " + coordinates.y + " " + rank);
        }

        Set<String> written = new HashSet<>();
        for (Map.Entry<Long, List<Edge>> entry : edges.entrySet()) {
            long u = entry.getKey();
            for (Edge e : entry.getValue()) {
                String edgeId = u < e.to ? u + "-" + e.to : e.to + "-" + u;
                if (written.add(edgeId)) {
                    out.println(u + " " + e.to + " " + e.weight + " " + e.contracted);
                }
            }
        }
    }
} */

}


