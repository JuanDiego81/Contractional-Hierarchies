package ch;

import java.util.*;

public class CHBidirectionalDijkstra {

    public static Result<Integer> shortestPath(Graph g, long s, long t, Map<Long, Integer> rank) {
        long start = System.nanoTime();
        final int max_value = Integer.MAX_VALUE;

        if (s == t) {
            return new Result<>(0L, 0, 0);
        }

        // Forward (from s) and backward (from t)
        PriorityQueue<PQElem> pqF = new PriorityQueue<>();  // pqForward
        PriorityQueue<PQElem> pqB = new PriorityQueue<>();

        Map<Long, Integer> distF = new HashMap<>();    // distanceForward
        Map<Long, Integer> distB = new HashMap<>();

        Set<Long> settledF = new HashSet<>();
        Set<Long> settledB = new HashSet<>();

        distF.put(s, 0);
        distB.put(t, 0);
        pqF.add(new PQElem(0, s));
        pqB.add(new PQElem(0, t));

        long best = Long.MAX_VALUE;
        int relaxed = 0;

        while (!pqF.isEmpty() || !pqB.isEmpty()) {

        int smallest_pqF_elem;
        if (pqF.isEmpty()) {
            smallest_pqF_elem = max_value;
        } else {
            smallest_pqF_elem = pqF.peek().key;
        }

        int smallest_pqB_elem;
        if (pqB.isEmpty()) {
            smallest_pqB_elem = max_value;
        } else {
            smallest_pqB_elem = pqB.peek().key;
        }

            // Stop if we cannot possibly improve best anymore
            if ((long) smallest_pqF_elem + (long) smallest_pqB_elem >= best) {
                break;
            }

            // expand from the side with smaller tentative distance
            if (smallest_pqF_elem <= smallest_pqB_elem && !pqF.isEmpty()) {  // pick a side to expand so both sides catch up
                PQElem current_elem = pqF.poll();
                long u = current_elem.v;
                int distance_to_current_elem = current_elem.key;

                if (distance_to_current_elem != distF.getOrDefault(u, max_value)) continue; // skip old entries
                if (!settledF.add(u)) continue;  // If it’s already in the set (meaning we’ve processed it before), skip it.

                // meet check
                if (distB.containsKey(u)) {
                    long cand = (long) distance_to_current_elem + distB.get(u);
                    if (cand < best) best = cand;
                }

                List<Graph.Edge> nbrs = g.getNeighbours(u);
                if (nbrs == null) continue;

                for (Graph.Edge e : nbrs) {
                    long v = e.to;

                    if (rank.get(u) >= rank.get(v)) continue;
                    relaxed++;
                    int newDistance = distance_to_current_elem + e.weight;
                    int old = distF.getOrDefault(v, max_value);
                    if (newDistance < old) {
                        distF.put(v, newDistance);
                        pqF.add(new PQElem(newDistance, v));
                        
                    }
                }

            } else if (!pqB.isEmpty()) {
                PQElem current_elem = pqB.poll();
                long u = current_elem.v;
                int distance_to_current_elem = current_elem.key;

                if (distance_to_current_elem != distB.getOrDefault(u, max_value)) continue; // stale entry
                if (!settledB.add(u)) continue;

                // meet check
                if (distF.containsKey(u)) {
                    long cand = (long) distance_to_current_elem + distF.get(u);
                    if (cand < best) best = cand;
                }

                List<Graph.Edge> nbrs = g.getNeighbours(u);
                if (nbrs == null) continue;

                for (Graph.Edge e : nbrs) {
                    long v = e.to;

                    if (rank.get(u) >= rank.get(v)) continue;
                    relaxed++;
                    int newDistance = distance_to_current_elem + e.weight;
                    int old = distB.getOrDefault(v, max_value);
                    if (newDistance < old) {
                        distB.put(v, newDistance);
                        pqB.add(new PQElem(newDistance, v));
                        
                    }
                }
            }
        }

        long end = System.nanoTime();

        int resultDist;
        if (best == Long.MAX_VALUE || best > Integer.MAX_VALUE) {
            resultDist = -1;
        } else {
            resultDist = (int) best;
        }

        return new Result<>(end - start, relaxed, resultDist);
    }
}






