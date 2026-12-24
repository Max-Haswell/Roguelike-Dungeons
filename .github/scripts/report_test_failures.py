#!/usr/bin/env python3
"""Publishes the test results of the build-and-test workflow as check-run annotations.

Step logs of this repository are not reachable from the sandbox, but check-run annotations are, so the summary
(`::notice`) and every failure (`::error`) are emitted as annotations. Always exits with 0 - the workflow decides
whether the job failed.
"""

import glob
import os
import sys
import xml.etree.ElementTree as ET

MAX_PROBLEMS = 40
MAX_LENGTH = 900


def results():
    total = failures = skipped = 0
    problems = []
    for path in sorted(glob.glob("build/test-results/test/*.xml")):
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError:
            continue
        for case in root.iter("testcase"):
            total += 1
            name = f"{case.get('classname')}.{case.get('name')}"
            broken = False
            for tag in ("failure", "error"):
                node = case.find(tag)
                if node is None:
                    continue
                message = (node.get("message") or "").strip().splitlines()
                problems.append((name, tag, message[0] if message else "no message"))
                broken = True
            if broken:
                failures += 1
            elif case.find("skipped") is not None:
                skipped += 1
    return total, failures, skipped, problems


def log_lines():
    log = os.path.join(os.environ.get("RUNNER_TEMP", "."), "test.log")
    if not os.path.exists(log):
        return []
    lines = [line.rstrip() for line in open(log, errors="replace") if line.strip()]
    return lines[-30:]


def main():
    total, failures, skipped, problems = results()
    print(f"::notice title=Tests::{total} tests, {total - failures - skipped} passed, {skipped} skipped, {failures} failed")

    if total == 0:
        # No XML at all means the tests never ran: a compilation error is the usual reason.
        problems.extend(("gradle", "log", line) for line in log_lines())

    for name, kind, message in problems[:MAX_PROBLEMS]:
        text = f"{kind}: {message}".replace("\r", " ")
        print(f"::error title={name}::{text[:MAX_LENGTH]}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
