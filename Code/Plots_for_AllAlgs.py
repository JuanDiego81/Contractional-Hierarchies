#!/usr/bin/env python3
import pandas as pd
import numpy as np
import matplotlib.pyplot as plt
import matplotlib.ticker as ticker
from pathlib import Path

# =======================================================
# 1. Cumulative Runtime Plot
# =======================================================
def plot_accumulating_runtime(csv_file, out_dir):
    df = pd.read_csv(csv_file)

    required_cols = {"algorithm", "time_ns", "relaxed", "distance"}
    if not required_cols.issubset(df.columns):
        raise ValueError(f"Missing expected columns: {required_cols - set(df.columns)}")

    df["_ord"] = df.groupby("algorithm").cumcount() + 1
    df["cum_time_s"] = df.groupby("algorithm")["time_ns"].cumsum() / 1e9  # ns → seconds

    summary = (
        df.groupby("algorithm")
          .agg(
              total_pairs=("time_ns", "count"),
              total_time_s=("time_ns", lambda x: x.sum() / 1e9),
              avg_time_ms=("time_ns", lambda x: x.mean() / 1e6),
              avg_relaxed=("relaxed", "mean")
          )
          .sort_values("avg_time_ms")
    )
    print("\n=== Runtime Summary (seconds) ===")
    print(summary)

    plt.figure(figsize=(9, 6))
    colors = {"dijkstra": "tab:blue", "bidijkstra": "tab:orange", "chbidijkstra": "tab:green"}

    for algo, g in df.groupby("algorithm"):
        plt.plot(g["_ord"], g["cum_time_s"], label=algo, color=colors.get(algo, None), linewidth=2)

    plt.xlabel("Input pairs processed")
    plt.ylabel("Cumulative time (seconds)")
    plt.title("Accumulating Runtime per Algorithm")
    plt.legend()
    plt.grid(True, linestyle="--", alpha=0.6)
    plt.tight_layout()

    out_path = Path(out_dir) / "accumulating_runtime_all.png"
    plt.savefig(out_path, dpi=300)
    plt.close()
    print(f"Saved cumulative runtime plot → {out_path.resolve()}")



# =======================================================
# 2. Compute Binned Statistics (mean/std per distance)
# =======================================================
def process_results(csv_file, bin_width=2000):
    # Read CSV, automatically trimming spaces
    df = pd.read_csv(csv_file, skip_blank_lines=True)
    df.columns = df.columns.str.strip()  # remove accidental whitespace from headers

    # Convert numeric columns safely
    numeric_cols = ["distance", "time_ns", "relaxed"]
    for col in numeric_cols:
        df[col] = pd.to_numeric(df[col], errors="coerce")

    # Drop any non-numeric rows
    df = df.dropna(subset=numeric_cols)

    # Create distance bin column
    df["distance_bin"] = (df["distance"] // bin_width) * bin_width

    mean_std = {}
    for algo in ["dijkstra", "bidijkstra", "chbidijkstra"]:
        df_algo = df[df["algorithm"] == algo]
        if df_algo.empty:
            print(f"Warning: no data for {algo}")
            continue

        grouped = df_algo.groupby("distance_bin").agg(
            x=("distance_bin", "first"),
            mean_relaxed=("relaxed", "mean"),
            std_relaxed=("relaxed", "std"),
            mean_time=("time_ns", lambda x: x.mean() / 1e6),
            std_time=("time_ns", lambda x: x.std(ddof=1) / 1e6)
        ).reset_index(drop=True)

        mean_std[algo] = grouped[["x", "mean_relaxed", "std_relaxed"]].to_numpy()
        mean_std[f"{algo}_runtime"] = grouped[["x", "mean_time", "std_time"]].to_numpy()

    return mean_std

# =======================================================
# 3. Log–Log Plots
# =======================================================
def plot_relaxed_edges_log(mean_std, out_dir):
    fig, ax = plt.subplots(figsize=(8, 6))
    markers = {"dijkstra": "o", "bidijkstra": "s", "chbidijkstra": "^"}
    colors = {"dijkstra": "tab:blue", "bidijkstra": "tab:orange", "chbidijkstra": "tab:green"}

    for algo in ["dijkstra", "bidijkstra", "chbidijkstra"]:
        if algo not in mean_std:
            continue
        arr = mean_std[algo]
        x, y, yerr = arr[:, 0], arr[:, 1], arr[:, 2]
        ax.errorbar(x, y, yerr=yerr, marker=markers[algo], color=colors[algo],
                    linestyle='-', capsize=3, label=algo)

    ax.set_xscale("log")
    ax.set_yscale("log")
    # ax.set_ylim(1e3, 2e6)
    ax.yaxis.set_major_formatter(ticker.LogFormatterSciNotation())
    ax.yaxis.set_minor_formatter(ticker.NullFormatter())
    ax.set_xticks([2000, 3000, 5000, 7000, 10000, 15000, 20000])
    ax.get_xaxis().set_major_formatter(ticker.ScalarFormatter())
    ax.ticklabel_format(style='plain', axis='x')

    ax.set_xlabel("Distance Weight")
    ax.set_ylabel("Relaxed edges")
    ax.set_title("Relaxed Edges vs Distance (log–log scale)")
    ax.grid(True, which="both", linestyle="--", linewidth=0.5, alpha=0.6)
    ax.legend()
    fig.tight_layout()

    out_path = Path(out_dir) / "relaxed_edges_vs_distance_all.png"
    fig.savefig(out_path, dpi=300)
    plt.close()
    print(f"Saved → {out_path.resolve()}")


def plot_runtime_log(mean_std, out_dir):
    fig, ax = plt.subplots(figsize=(8, 6))
    markers = {"dijkstra": "o", "bidijkstra": "s", "chbidijkstra": "^"}
    colors = {"dijkstra": "tab:blue", "bidijkstra": "tab:orange", "chbidijkstra": "tab:green"}

    for algo in ["dijkstra", "bidijkstra", "chbidijkstra"]:
        key = f"{algo}_runtime"
        if key not in mean_std:
            continue
        arr = mean_std[key]
        x, y, yerr = arr[:, 0], arr[:, 1], arr[:, 2]
        ax.errorbar(x, y, yerr=yerr, marker=markers[algo], color=colors[algo],
                    linestyle='-', capsize=3, label=algo)

    ax.set_xscale("log")
    ax.set_yscale("log")
    ax.set_ylim(0.5, 2000)
    ax.yaxis.set_major_formatter(ticker.LogFormatterSciNotation())
    ax.yaxis.set_minor_formatter(ticker.NullFormatter())
    ax.set_xticks([2000, 3000, 5000, 7000, 10000, 15000, 20000])
    ax.get_xaxis().set_major_formatter(ticker.ScalarFormatter())
    ax.ticklabel_format(style='plain', axis='x')

    ax.set_xlabel("Distance Weight")
    ax.set_ylabel("Runtime (ms)")
    ax.set_title("Runtime vs Distance (log–log scale)")
    ax.grid(True, which="both", linestyle="--", linewidth=0.5, alpha=0.6)
    ax.legend()
    fig.tight_layout()

    out_path = Path(out_dir) / "runtime_vs_distance_all.png"
    fig.savefig(out_path, dpi=300)
    plt.close()
    print(f"Saved → {out_path.resolve()}")


# =======================================================
# MAIN
# =======================================================
if __name__ == "__main__":
    csv_file = "results_ch.csv"
    out_dir = Path("plots")
    out_dir.mkdir(exist_ok=True)

    plot_accumulating_runtime(csv_file, out_dir)
    mean_std = process_results(csv_file, bin_width=2000)
    plot_relaxed_edges_log(mean_std, out_dir)
    plot_runtime_log(mean_std, out_dir)

    print("\nAll plots created successfully inside:", out_dir.resolve())


