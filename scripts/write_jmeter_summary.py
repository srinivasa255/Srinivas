#!/usr/bin/env python3
"""Summarize JMeter CSV results for a GitHub Actions job summary."""

import argparse
import csv
import math
import os
from collections import defaultdict
from pathlib import Path


def percentile(values, percentile_value):
    ordered = sorted(values)
    index = max(0, math.ceil(percentile_value * len(ordered)) - 1)
    return ordered[index]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--jtl", required=True, type=Path)
    parser.add_argument("--run-url", required=True)
    args = parser.parse_args()

    with args.jtl.open(newline="", encoding="utf-8") as results_file:
        rows = list(csv.DictReader(results_file))

    if not rows:
        raise SystemExit(f"No JMeter samples found in {args.jtl}")

    groups = defaultdict(list)
    for row in rows:
        groups[row.get("label") or "Unlabeled"].append(row)

    lines = [
        "## JMeter performance demo",
        "",
        "> This run targets the local stateful demo API, not DummyJSON or a client system. "
        "Latency/throughput measure the fixture and GitHub runner only.",
        "",
        "| Sampler | Samples | Errors | Avg (ms) | p95 (ms) | Max (ms) |",
        "|---|---:|---:|---:|---:|---:|",
    ]
    for label, samples in sorted(groups.items()):
        elapsed = [int(sample["elapsed"]) for sample in samples]
        errors = sum(1 for sample in samples if sample.get("success", "").lower() != "true")
        lines.append(
            f"| {label} | {len(samples)} | {errors} | "
            f"{sum(elapsed) / len(elapsed):.1f} | {percentile(elapsed, 0.95)} | {max(elapsed)} |"
        )
    errors_total = sum(1 for row in rows if row.get("success", "").lower() != "true")
    lines.extend([
        "",
        f"Total samples: **{len(rows)}**; failed samples: **{errors_total}**.",
        f"[Open the workflow run and download the JMeter HTML/JTL artifacts]({args.run_url}#artifacts)",
        "",
    ])
    summary = "\n".join(lines)
    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        with open(summary_path, "a", encoding="utf-8") as summary_file:
            summary_file.write(summary)
    else:
        print(summary)

    if errors_total:
        raise SystemExit(f"{errors_total} JMeter samples failed")


if __name__ == "__main__":
    main()
