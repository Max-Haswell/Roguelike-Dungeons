#!/usr/bin/env python3
"""Turns JUnit XML results (or the captured gradle log) into GitHub check annotations.

Step logs of this repository are not reachable from the sandbox, but check-run annotations are, so a failing test
run is reported through ::error commands that show up in the run's annotations.
"""

import glob
import os
import sys
import xml.etree.ElementTree as ET

MAX_PROBLEMS = 40
MAX_LENGTH = 900


def from_xml():
    problems = []
    for path in sorted(glob.glob("build/test-results/test/*.xml")):
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError:
            continue
        for case in root.iter("testcase"):
            for tag in ("failure", "error"):
                node = case.find(tag)
                if node is None:
                    continue
                message = (node.get("message") or "").strip().splitlines()
                first = message[0] if message else "no message"
                problems.append((f"{case.get('classname')}.{case.get('name')}", tag, first))
    return problems


def from_log():
    log = os.path.join(os.environ.get("RUNNER_TEMP", "."), "test.log")
    if not os.path.exists(log):
        return []
    lines = [line.rstrip() for line in open(log, errors="replace") if line.strip()]
    return [("gradle", "log", line) for line in lines[-25:]]


def summary():
    total = failures = skipped = 0
    for path in sorted(glob.glob("build/test-results/test/*.xml")):
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError:
            continue
        for case in root.iter("testcase"):
            total += 1
            if case.find("failure") is not None or case.find("error") is not None:
                failures += 1
            elif case.find("skipped") is not None:
                skipped += 1
    print(f"::notice title=Tests::{total} tests, {total - failures - skipped} passed, {skipped} skipped, {failures} failed")
    return 0


def main():
    if "--summary" in sys.argv[1:]:
        return summary()
    problems = from_xml()
    if not problems:
        problems = from_log()
    if not problems:
        problems = [("workflow", "log", "test step failed with no captured output")]
    for name, kind, message in problems[:MAX_PROBLEMS]:
        text = f"{kind}: {message}".replace("\r", " ")
        print(f"::error title={name}::{text[:MAX_LENGTH]}")
    return 1


if __name__ == "__main__":
    sys.exit(main())
