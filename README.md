# Contraction Hierarchies

Contraction Hierarchies exploits graph hierarchy through node contraction preprocessing: vertices are iteratively contracted in order of importance, creating shortcuts that preserve shortest path distances while reducing graph complexity. Query-time searches become dramatically more efficient by restricting exploration to upward edges in both forward (from source) and backward (from target) directions, ensuring both searches climb the hierarchy and meet at high-importance nodes. This hierarchical filtering reduces the search space from O(n) to O(√n) or better on road networks, achieving over 100× speedups (e.g., ~5.8ms vs ~698ms) with 99%+ reduction in edge relaxations while maintaining optimality. The one-time preprocessing cost is amortized across potentially millions of queries, making CH ideal for static graphs in production routing systems where query performance is critical.

This repo contains a Java implementation of Dijkstra, bidirectional Dijkstra, and CH-accelerated bidirectional Dijkstra, benchmarked against each other on a real Denmark road network (~570k vertices, ~588k edges).

## Report

[Click here](./Report%20Contractional_Hierarchies.pdf)

## Build

The project uses Gradle, from the `Code` directory:

```
cd Code
./gradlew jar
```

This produces `app/build/libs/app.jar`. Run the unit tests with:

```
./gradlew test
```

## The Denmark graph

`denmark.graph` is a real road network of Denmark. The input format is:

```
n m
id_1 x_1 y_1
...
id_n x_n y_n
u_1 v_1 weight_1
...
u_m v_m weight_m
```

- `n`/`m` — number of vertices / (undirected) edges.
- Each vertex `id` is an OpenStreetMap node id (e.g. `1173129305`), and `x y` are its longitude/latitude coordinates.
- Each edge `u v weight` is a road segment between two intersections, with `weight` being its travel cost.

`denmark_augmented.graph` is produced by the `preprocessCH` step (see below): it's the same vertex set plus the **shortcut edges** added during contraction, and it carries two extra fields not present in the base graph:
- A 4th field on each vertex line: its `rank` — the order in which it was contracted (lower rank = contracted earlier = less "important"; the last vertices contracted sit at the top of the hierarchy).
- A 4th field on each edge line: the id of the vertex that was *contracted* to create that edge, or `-1` if it's an original road edge rather than a shortcut.

`chbidijkstra` queries only ever run against this augmented graph, since they rely on `rank` to decide which edges go "upward" in the hierarchy.

## Running the program

**Manual single-query mode** — pass the algorithm and source/target vertex ids as CLI args, graph on stdin. The small `test.graph` (6 nodes) is fine for sanity-checking correctness, but to actually see CH's advantage you need two vertices that are genuinely far apart in the real network — for example a point in northwest Jutland (`1173129305` at `8.3761, 56.5061`) and one on the other side of the country in eastern Denmark (`3194252242` at `11.7811, 55.2395`), a few hundred km apart:

```
java -jar app/build/libs/app.jar dijkstra 1173129305 3194252242 < denmark.graph
java -jar app/build/libs/app.jar bidijkstra 1173129305 3194252242 < denmark.graph
```

Available algorithms: `dijkstra`, `bidijkstra`, `preprocessCH`, `chbidijkstra`.

**Preprocessing** — contract the graph and write out the augmented graph with shortcuts + ranks:

```
java -jar app/build/libs/app.jar preprocessCH 0 0 < denmark.graph
```

This writes `denmark_augmented.graph`, which is what CH queries need:

```
java -jar app/build/libs/app.jar chbidijkstra 1173129305 3194252242 < denmark_augmented.graph
```

On this exact pair, `dijkstra`/`bidijkstra` relax ~2.5–3.6M / ~3.1M vertices in ~440–698ms, while `chbidijkstra` relaxes only ~7k vertices in ~5.8ms.

**Batch mode** — omit the CLI args and instead pipe the graph followed by one query per line (`algorithm s t`) into stdin; each query prints `time_ns relaxed distance` on its own output line. This is what the experiment script below uses to run many queries in a single JVM invocation.

## Running the experiment

`experiment2.py` picks random source/target pairs, runs `dijkstra`, `bidijkstra`, and `chbidijkstra` on each pair against the augmented graph (all in one JVM call for speed), and writes the results to `results_ch.csv`:

```
cd Code
python experiment2.py
```

> Update `GRAPH_PATH` and `JAR_PATH` at the top of `experiment2.py` if your local paths differ — `GRAPH_PATH` must point at `denmark_augmented.graph`.

Then generate the comparison plots (cumulative runtime, relaxed vertices, runtime vs. distance) from `results_ch.csv`:

```
python Plots_for_AllAlgs.py
```

Plots are written to the `plots/` directory.
