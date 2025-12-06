package ch;

import java.util.*;

public class BidirectionalDijkstra {

    public static Result<Integer> shortestPath(Graph g, long s, long t) {
        
        if (s == t) {
            return new Result<>(0, 0, 0);
        }
        long start = System.nanoTime();

        Map<Long, Integer> dl = new HashMap<>();      // stores a map with each vertex and the distance from s to the vertex. The value is the distance
        Map<Long, Integer> dr = new HashMap<>();    // stores a map with each vertex and the distance from t to the vertex. The value is the distance
        Set<Long> settled = new HashSet<>();

        PriorityQueue<PQElem> Ql = new PriorityQueue<>();    
        PriorityQueue<PQElem> Qr = new PriorityQueue<>();

        dl.put(s, 0); // your initial vertex and the distance to it is 0
        dr.put(t, 0);   // your initial vertex and the distance to it is 0
        
        // Below the some PriQueues. See an example of hpw they could work later:
        
        // The priority queue contains nodes that have been discovered but not fully processed yet, and the key stored for each node is the best distance we know so far from the root of that search to that vertex.
        Ql.add(new PQElem(0, s));   
        Qr.add(new PQElem(0, t));
        
				// Ql contains: (4, 2)
				// Interpretation:
				// From s, the best path we’ve found so far to reach vertex 2 costs 4
				
        int best = Integer.MAX_VALUE;
        int relaxed = 0;

        while (!Ql.isEmpty() && !Qr.isEmpty()) {    // if we leave the ||, then one graph will waste a lot of time exploring many vertices

            int minLeft;
            if (Ql.isEmpty()) {
                minLeft = Integer.MAX_VALUE;    // if there's mo other no other node to expand here, then we basically set it to infinty
            } else {
                minLeft = Ql.peek().key;    // smallest distance from s to a node not yet processed
            }

            int minRight;
            if (Qr.isEmpty()) {
                minRight = Integer.MAX_VALUE;
            } else {
                minRight = Qr.peek().key;
            }

            if (minLeft + minRight >= best) {
                break;
            }

            // Decide search direction
            // You expand the one closer to the root since it's farther from the target and you don't want to be left behind
            boolean expandLeft = false;
            if (!Ql.isEmpty()) {
                if (Qr.isEmpty()) {
                    expandLeft = true;
                } else {
                    if (Ql.peek().key <= Qr.peek().key) {
                        expandLeft = true;
                    }
                }
            }
						
			// These collections below are just to point to the chosen path
            PriorityQueue<PQElem> Q;
            Map<Long, Integer> di;
            Map<Long, Integer> dj;

            if (expandLeft) {
                Q = Ql;
                di = dl;
                dj = dr;
            } else {
                Q = Qr;
                di = dr;
                dj = dl;
            }
						
						
           PQElem elem = Q.poll();   // gets the shortest distance from the PQ to the root, get the whole elemtn, its distance and the vertex
           long u = elem.v;       // assigns u to the vertex Id

            if (settled.contains(u)) {    // the process from below was already done by so it's better to just skip this now
                continue;
            }

            settled.add(u);     // adds vertex id (u) to the set

            List<Graph.Edge> neighbours = g.getNeighbours(u);
            if (neighbours == null) {
                continue; // No neighbors to relax → skip
            }
            for (Graph.Edge e : neighbours) {    // getNeigh gets the adjacent edges of u
                
                relaxed++;   // how many edges were inspected
                long v = e.to;   // Assigns the vertex v connected to u

                int newDist = di.get(u) + e.weight;  // distance from shortest disnace so far to new explored vertex
                if (!di.containsKey(v) || newDist < di.get(v)) {   // if the maps does not coaintin certex v or the newDist is shorter than the old one then
                    di.put(v, newDist);
                    Q.add(new PQElem(newDist, v));
										// The above code is maintaining the shortest known distance from the search root (either s or t) to every discovered vertex.
										
											
                    if (dj.containsKey(v)) {    
                    // the above means that both searches have reached v
                        int possible = newDist + dj.get(v);
                        // The above line will get the total shortes path because it's adding the new dist + how far from v to the other root
                        if (possible < best) {
                            best = possible;    // a path has been found and it's updated
                        }
                    }
                }
            }
        }

        long end = System.nanoTime();

        if (best == Integer.MAX_VALUE) {     // case if graph is disconnected (no path)
            return new Result<>(end - start, relaxed, -1);
        }

        return new Result<>(end - start, relaxed, best);
    }

}
