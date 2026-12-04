import csv
import html
import json
import os
import sys
import xml.etree.ElementTree as ET
from collections import Counter, defaultdict
from pathlib import Path


def testcase_status(testcase):
    failure = testcase.find("failure")
    error = testcase.find("error")
    skipped = testcase.find("skipped")
    if failure is not None or error is not None:
        issue = failure if failure is not None else error
        return "FAIL", (issue.get("message") or (issue.text or "")).strip()
    if skipped is not None:
        return "SKIPPED", (skipped.get("message") or (skipped.text or "")).strip()
    return "PASS", ""


def junit_cases(report_path, source, exclude_cucumber_runner=False):
    cases = []
    try:
        root = ET.parse(report_path).getroot()
    except (ET.ParseError, OSError) as exc:
        return [{"source": source, "name": report_path.name, "status": "REPORT ERROR", "detail": str(exc)}]

    for testcase in root.iter("testcase"):
        classname = testcase.get("classname", "")
        if exclude_cucumber_runner and "cucumbertestrunner" in classname.lower():
            continue
        status, detail = testcase_status(testcase)
        display_name = testcase.get("name", "unnamed test")
        if classname:
            display_name = f"{classname}.{display_name}"
        cases.append({"source": source, "name": display_name, "status": status, "detail": detail})
    return cases


def cucumber_cases(report_path):
    try:
        features = json.loads(report_path.read_text(encoding="utf-8"))
    except (json.JSONDecodeError, OSError) as exc:
        return [{"source": "Cucumber", "name": report_path.name, "status": "REPORT ERROR", "detail": str(exc)}]

    cases = []
    for feature in features:
        feature_name = feature.get("name", feature.get("uri", "Cucumber feature"))
        for scenario in feature.get("elements", []):
            if scenario.get("type") not in ("scenario", "scenario_outline"):
                continue
            step_results = [step.get("result", {}) for step in scenario.get("steps", [])]
            statuses = [result.get("status", "undefined") for result in step_results]
            if any(status in ("failed", "undefined", "ambiguous") for status in statuses):
                status = "FAIL"
            elif any(value in ("skipped", "pending") for value in statuses):
                status = "SKIPPED"
            else:
                status = "PASS"
            details = [result.get("error_message", "").strip() for result in step_results if result.get("error_message")]
            cases.append({
                "source": "Cucumber",
                "name": f"{feature_name} / {scenario.get('name', 'unnamed scenario')}",
                "status": status,
                "detail": "\n".join(details),
            })
    return cases


def collect_cases(root):
    cases = []
    java_reports = sorted((root / "java" / "surefire-reports").glob("TEST-*.xml"))
    for report in java_reports:
        cases.extend(junit_cases(report, "Java/TestNG", exclude_cucumber_runner=True))

    cucumber_json = root / "java" / "cucumber-report.json"
    if cucumber_json.exists():
        cases.extend(cucumber_cases(cucumber_json))

    for report in sorted((root / "bruno").glob("*.xml")):
        cases.extend(junit_cases(report, "Bruno"))
    return cases


def jmeter_sampler_rows(jtl_path):
    if not jtl_path.exists():
        return [], 0

    groups = defaultdict(list)
    with jtl_path.open(newline="", encoding="utf-8") as results_file:
        for sample in csv.DictReader(results_file):
            groups[sample.get("label") or "Unlabeled"].append(sample)

    rows = []
    errors_total = 0
    for label, samples in sorted(groups.items()):
        elapsed = [int(sample["elapsed"]) for sample in samples]
        errors = sum(1 for sample in samples if sample.get("success", "").lower() != "true")
        errors_total += errors
        ordered = sorted(elapsed)
        p95 = ordered[max(0, (95 * len(ordered) + 99) // 100 - 1)]
        rows.append(
            "<tr><td>{}</td><td>{}</td><td>{}</td><td>{:.1f}</td><td>{}</td><td>{}</td></tr>".format(
                html.escape(label),
                len(samples),
                errors,
                sum(elapsed) / len(elapsed),
                p95,
                max(elapsed),
            )
        )
    return rows, errors_total


def render_report(cases, java_result, bruno_result, jmeter_result, run_url, jmeter_jtl_path):
    counts = Counter(case["status"] for case in cases)
    rows = []
    for case in cases:
        status = html.escape(case["status"])
        detail = html.escape(case["detail"][:1200]).replace("\n", "<br>")
        rows.append(
            "<tr><td>{}</td><td>{}</td><td><strong>{}</strong></td><td>{}</td></tr>".format(
                html.escape(case["source"]), html.escape(case["name"]), status, detail
            )
        )
    if not rows:
        rows.append('<tr><td colspan="4">No individual test-case reports were found. Check the attached job artifacts.</td></tr>')

    jmeter_rows, jmeter_errors = jmeter_sampler_rows(jmeter_jtl_path)
    jmeter_table = (
        "<table border=\"1\" cellpadding=\"6\" cellspacing=\"0\" style=\"border-collapse:collapse;width:100%\">"
        "<thead><tr><th>JMeter sampler</th><th>Samples</th><th>Errors</th><th>Avg (ms)</th>"
        "<th>p95 (ms)</th><th>Max (ms)</th></tr></thead><tbody>"
        + "".join(jmeter_rows)
        + "</tbody></table>"
        if jmeter_rows
        else "<p>No JMeter samples were available; inspect the workflow run and artifacts.</p>"
    )
    overall = (
        "PASS"
        if java_result == "success"
        and bruno_result == "success"
        and jmeter_result == "success"
        and counts["FAIL"] == 0
        and jmeter_errors == 0
        else "FAIL"
    )
    return f"""<!doctype html>
<html><body style="font-family:Arial,sans-serif;color:#222">
<h2>Daily API and performance automation report: {overall}</h2>
<p><b>Java/TestNG:</b> {html.escape(java_result)} &nbsp; <b>Bruno:</b> {html.escape(bruno_result)}
&nbsp; <b>JMeter E2E:</b> {html.escape(jmeter_result)}</p>
<p><b>Cases:</b> {len(cases)} total, {counts['PASS']} passed, {counts['FAIL']} failed, {counts['SKIPPED']} skipped.</p>
<p><a href="{html.escape(run_url, quote=True)}">Open GitHub Actions run</a></p>
<table border="1" cellpadding="6" cellspacing="0" style="border-collapse:collapse;width:100%">
<thead><tr><th>Suite</th><th>Test case / scenario</th><th>Result</th><th>Failure detail</th></tr></thead>
<tbody>{''.join(rows)}</tbody></table>
<h3>JMeter end-to-end performance</h3>
{jmeter_table}
<p>JMeter samples with errors: {jmeter_errors}. Full JUnit, Cucumber, and JMeter dashboard reports are attached or available as workflow artifacts.</p>
</body></html>"""


def main():
    reports_root = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("target/reports")
    output = Path(sys.argv[2]) if len(sys.argv) > 2 else Path("target/email-report.html")
    cases = collect_cases(reports_root)
    jmeter_jtl_path = reports_root / "jmeter" / "results.jtl"
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(render_report(
        cases,
        os.environ.get("JAVA_TEST_RESULT", os.environ.get("JAVA_JOB_RESULT", "unknown")),
        os.environ.get("BRUNO_TEST_RESULT", os.environ.get("BRUNO_JOB_RESULT", "unknown")),
        os.environ.get("JMETER_JOB_RESULT", "unknown"),
        os.environ.get("GITHUB_RUN_URL", ""),
        jmeter_jtl_path,
    ), encoding="utf-8")
    print(f"Wrote {len(cases)} test-case results to {output}")


if __name__ == "__main__":
    main()
