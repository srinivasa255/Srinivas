#!/usr/bin/env python3
"""Summarize JMeter CSV results for a GitHub Actions job summary."""

import argparse
import csv
import html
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
    parser.add_argument("--html-output", type=Path)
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
    table_rows = []
    for label, samples in sorted(groups.items()):
        elapsed = [int(sample["elapsed"]) for sample in samples]
        errors = sum(1 for sample in samples if sample.get("success", "").lower() != "true")
        table_rows.append(
            "<tr><td>{}</td><td>{}</td><td>{}</td><td>{:.1f}</td><td>{}</td><td>{}</td></tr>".format(
                html.escape(label),
                len(samples),
                errors,
                sum(elapsed) / len(elapsed),
                percentile(elapsed, 0.95),
                max(elapsed),
            )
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

    if args.html_output:
        args.html_output.parent.mkdir(parents=True, exist_ok=True)
        args.html_output.write_text(
            "<!doctype html><html><head><meta charset=\"utf-8\">"
            "<style>body{font:14px Arial,sans-serif;color:#222}table{border-collapse:collapse}"
            "th,td{border:1px solid #ccc;padding:8px;text-align:left}"
            "th{background:#263238;color:#fff}.note{color:#8a4b08}</style></head><body>"
            "<h2>Daily JMeter performance report</h2>"
            "<p class=\"note\">This run targets the local demo API; results measure the fixture "
            "and GitHub runner, not DummyJSON or a client/production service.</p>"
            "<table><thead><tr><th>Sampler</th><th>Samples</th><th>Errors</th>"
            "<th>Avg (ms)</th><th>p95 (ms)</th><th>Max (ms)</th></tr></thead><tbody>"
            + "".join(table_rows)
            + f"</tbody></table><p>Total samples: {len(rows)}; failed samples: {errors_total}.</p>"
            + f'<p><a href="{html.escape(args.run_url, quote=True)}">Open GitHub Actions run</a></p>'
            + "</body></html>",
            encoding="utf-8",
        )

    if errors_total:
        raise SystemExit(f"{errors_total} JMeter samples failed")


if __name__ == "__main__":
    main()
