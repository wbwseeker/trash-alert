#!/usr/bin/env python3
"""Merge extracted pickup rows (and optional rule-based pickups) into one CSV.

Inputs
  --input FILE   CSV with header `Datum,Art` and dates as DD.MM.YYYY. Repeat the
                 option for several files (e.g. one per source calendar).
  --rule RULE    Adds a pickup that follows a fixed rule instead of a calendar:
                 "NAME;N;WEEKDAY" = the N-th WEEKDAY of every month of --year.
                 N is 1-4, or -1 for the last one. WEEKDAY is an English weekday
                 name (e.g. thursday). Example: "Paper - Foo;3;thursday".
                 Repeatable.

Output
  A `Datum,Art` CSV sorted chronologically, in the format the Trash Alert app
  imports. Fails loudly on unparseable dates and on dates outside --year, which
  catches most reading mistakes.

Example
  python3 merge_and_sort.py --year 2027 \\
      --input alba.csv --input bsr.csv \\
      --rule "Papier - Example;3;thursday" \\
      --out abfuhrtermine_2027_gesamt.csv
"""

import argparse
import calendar
import csv
import sys
from collections import Counter
from datetime import date, datetime

WEEKDAYS = {name.lower(): index for index, name in enumerate(calendar.day_name)}


def nth_weekday_of_month(year, month, n, weekday):
    """Day of month of the n-th `weekday` (0 = Monday) in the given month.
    n = -1 means the last one."""
    days = [
        d
        for d in range(1, calendar.monthrange(year, month)[1] + 1)
        if date(year, month, d).weekday() == weekday
    ]
    if n == -1:
        return days[-1]
    if not 1 <= n <= 4:
        raise ValueError(f"N must be 1-4 or -1, got {n}")
    return days[n - 1]


def rule_rows(year, rule):
    try:
        name, n, weekday_name = [part.strip() for part in rule.split(";")]
        weekday = WEEKDAYS[weekday_name.lower()]
        n = int(n)
        if n not in (1, 2, 3, 4, -1):
            raise ValueError(n)
    except (ValueError, KeyError):
        raise SystemExit(
            f'Bad --rule "{rule}". Expected "NAME;N;WEEKDAY" with N in 1-4 or -1 (last), '
            'e.g. "Paper - Foo;3;thursday"'
        )
    return [
        (f"{nth_weekday_of_month(year, month, n, weekday):02d}.{month:02d}.{year}", name)
        for month in range(1, 13)
    ]


def read_rows(path):
    rows = []
    with open(path, newline="", encoding="utf-8") as f:
        for line_number, record in enumerate(csv.reader(f), start=1):
            if not record or (line_number == 1 and record[0].strip() == "Datum"):
                continue
            if len(record) < 2 or not record[1].strip():
                raise SystemExit(f"{path}:{line_number}: expected 'DD.MM.YYYY,Art', got {record}")
            rows.append((record[0].strip(), record[1].strip()))
    return rows


def parse(date_str):
    return datetime.strptime(date_str, "%d.%m.%Y").date()


def merge_and_sort(rows, year):
    for date_str, art in rows:
        try:
            parsed = parse(date_str)
        except ValueError:
            raise SystemExit(f"Unparseable date '{date_str}' ({art})")
        if parsed.year != year:
            raise SystemExit(f"{date_str} ({art}) is outside {year}; wrong page or misread?")

    unique = []
    seen = set()
    for row in rows:
        if row in seen:
            print(f"Warning: duplicate row dropped: {row}", file=sys.stderr)
            continue
        seen.add(row)
        unique.append(row)

    # Different types may legitimately share a date; the same type may not.
    return sorted(unique, key=lambda r: (parse(r[0]), r[1]))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--year", type=int, required=True)
    parser.add_argument("--input", action="append", default=[], metavar="FILE")
    parser.add_argument("--rule", action="append", default=[], metavar="NAME;N;WEEKDAY")
    parser.add_argument("--out", help="default: abfuhrtermine_<year>_gesamt.csv")
    args = parser.parse_args()

    if not args.input and not args.rule:
        parser.error("nothing to merge: give at least one --input or --rule")

    rows = []
    for path in args.input:
        rows += read_rows(path)
    for rule in args.rule:
        rows += rule_rows(args.year, rule)

    final = merge_and_sort(rows, args.year)

    out = args.out or f"abfuhrtermine_{args.year}_gesamt.csv"
    with open(out, "w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f, lineterminator="\n")
        writer.writerow(["Datum", "Art"])
        writer.writerows(final)

    print(f"Wrote {len(final)} rows to {out}")
    for art, count in sorted(Counter(art for _, art in final).items()):
        print(f"  {count:3d}  {art}")


if __name__ == "__main__":
    main()
