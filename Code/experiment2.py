#!/usr/bin/env python3

import subprocess
import random
import csv
import time

# -----------------------------------
# Configuration
# -----------------------------------
JAR_PATH = "app/build/libs/app.jar"
GRAPH_PATH = r"C:\Users\juand\OneDrive\Documents\Software Design ITU Classes\Third Semester Classes\Applied Algorithms\Hand-Ins\Homework 3\contraction-hierarchies-template\denmark_augmented.graph"
OUTPUT_CSV = "results_ch.csv"
NUM_PAIRS = 1000
SEED = 12345

random.seed(SEED)


# -----------------------------------
# Load all vertices once (ID list)
# -----------------------------------
def load_vertices():
    with open(GRAPH_PATH, "r") as f:
        first = f.readline().split()
        n = int(first[0])
        vertices = []
        for _ in range(n):
            vid = int(f.readline().split()[0])
            vertices.append(vid)
        return vertices


# -----------------------------------
# Build input for single JVM call
# -----------------------------------
def build_input(vertices, pairs):
    print("Building input for Java...")
    lines = []
    lines.append(open(GRAPH_PATH).read())  # graph first
    for (s, t) in pairs:
        lines.append(f"dijkstra {s} {t}\n")
        lines.append(f"bidijkstra {s} {t}\n")
        lines.append(f"chbidijkstra {s} {t}\n")  # CH query
    return "".join(lines)


# -----------------------------------
# Run all queries inside ONE Java run
# -----------------------------------
def run_java(input_data):
    process = subprocess.Popen(
        ["java", "-jar", JAR_PATH],
        stdin=subprocess.PIPE,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True
    )
    out, err = process.communicate(input_data)
    if err:
        print("Java stderr:", err.strip())
    return out.strip().splitlines()


# -----------------------------------
# MAIN
# -----------------------------------
if __name__ == "__main__":
    print("Loading vertices.")
    vertices = load_vertices()

    print(f"Selecting {NUM_PAIRS} random (s,t) pairs.")
    pairs = [(random.choice(vertices), random.choice(vertices)) for _ in range(NUM_PAIRS)]

    print("Running all queries in one Java execution.")
    input_data = build_input(vertices, pairs)

    start = time.time()
    output_lines = run_java(input_data)
    end = time.time()
    print(f"Java runtime: {end - start:.2f} seconds")

    print(f"Writing results to {OUTPUT_CSV}.")
    with open(OUTPUT_CSV, "w", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(["algorithm", "s", "t", "time_ns", "relaxed", "distance"])

        idx = 0
        for i, (s, t) in enumerate(pairs):
            # Dijkstra
            time_d, relax_d, dist_d = output_lines[idx].split()
            writer.writerow(["dijkstra", s, t, time_d, relax_d, dist_d])
            idx += 1

            # Bidirectional Dijkstra
            time_b, relax_b, dist_b = output_lines[idx].split()
            writer.writerow(["bidijkstra", s, t, time_b, relax_b, dist_b])
            idx += 1

            # CH Bidirectional Dijkstra
            time_ch, relax_ch, dist_ch = output_lines[idx].split()
            writer.writerow(["chbidijkstra", s, t, time_ch, relax_ch, dist_ch])
            idx += 1

            if (i + 1) % 10 == 0:
                print(f"{i+1}/{NUM_PAIRS} pairs processed")

    print("Finished.")
