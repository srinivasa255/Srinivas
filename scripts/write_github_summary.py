#!/usr/bin/env python3
"""Write a concise JUnit summary to a GitHub Actions step summary."""

import argparse
import glob
import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def parse_reports(patterns):
    files = sorted({Path(name) for pattern in patterns for name in glob.glob(pattern)})
    totals = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
    for report in files:
        root = ET.parse(report).getroot()
        suites = [root] if root.tag == "testsuite" else list(root.findall("testsuite"))
        for suite in suites:
            for key in totals:
                totals[key] += int(suite.attrib.get(key, "0"))
    totals["passed"] = max(
        0, totals["tests"] - totals["failures"] - totals["errors"] - totals["skipped"])
    return files, totals


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--title", required=True)
    parser.add_argument("--run-url", required=True)
    parser.add_argument("--artifact", action="append", default=[])
    parser.add_argument("--report", action="append", default=[])
    args = parser.parse_args()

    files, totals = parse_reports(args.report)
    lines = [
        f"## {args.title} test results",
        "",
        "| Tests | Passed | Failed | Skipped |",
        "|------:|-------:|-------:|--------:|",
        (f"| {totals['tests']} | {totals['passed']} | "
         f"{totals['failures'] + totals['errors']} | {totals['skipped']} |"),
        "",
    ]
    if not files:
        lines.extend(["No JUnit XML reports were found.", ""])
    lines.extend([f"[Open this workflow run and its downloadable reports]({args.run_url}#artifacts)", ""])
    if args.artifact:
        lines.append("Artifacts: " + ", ".join(f"`{name}`" for name in args.artifact))

    summary = "\n".join(lines) + "\n"
    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        with open(summary_path, "a", encoding="utf-8") as output:
            output.write(summary)
    else:
        sys.stdout.write(summary)


if __name__ == "__main__":
    main()
