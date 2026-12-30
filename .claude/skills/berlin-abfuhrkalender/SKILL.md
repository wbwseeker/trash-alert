---
name: berlin-abfuhrkalender
description: Turn the yearly Berlin waste-collection calendars (the ALBA "Abfallkalender" for Wertstoffe/Papier and the BSR "Abfuhrkalender" for Hausmüll/Biogut, icon-coded) into one chronological CSV (columns Datum,Art) that the Trash Alert app can import. Optionally adds pickups that follow a fixed rule instead of a calendar (e.g. "3rd Thursday of every month"). Use when someone provides one or both of these PDFs and wants the pickup dates as a table or import file, or wants to redo it for a new year.
---

# Berlin Abfuhrkalender → CSV for Trash Alert

Builds a single `Datum,Art` CSV (dates as `DD.MM.YYYY`) for one calendar year, in the format the app's *Import CSV* function reads.

## Before you start: gather inputs

1. **Target year.** The BSR PDF often contains two years (e.g. the current and the next one). Only extract the requested year.
2. **Type names.** The app only imports rows whose `Art` matches a trash type the user already created (case-insensitive). Ask what the types are called in their app. Defaults used below:

   | Source | Marker | Default `Art` |
   |---|---|---|
   | ALBA | `WT` (Wertstofftonne) | `Wertstoffe` |
   | ALBA | `PT` (Papiertonne) | `Papier - ALBA` |
   | BSR | teal cup icon (Hausmüll) | `Restmüll` |
   | BSR | maroon apple icon (Biogut) | `Biomüll` |

   If the user's names differ, use theirs everywhere.
3. **Extra rule-based pickups (optional).** Some households have a pickup that is on no calendar, e.g. a private paper collector that comes on the 3rd Thursday of each month. Ask whether there is one. If so you need its type name, which weekday, and which occurrence (1st–4th or last). If there is none, skip Step 4.

## Step 1: Read both PDFs

Use the Read tool on each PDF. Identify them by title/branding ("Abfallkalender" + ALBA logo vs. "Abfuhrkalender" + BSR logo), not by filename. The ALBA file is plain text; the BSR file needs its pages **rendered as images** because categories are colored icons.

If Read reports that rendering failed (`pdftoppm is not installed`), either install poppler (`brew install poppler`) or, on macOS, render with the bundled PDFKit helper. Do not run it from inside the folder that holds the PDF:

```bash
mkdir -p <outdir>
swift scripts/render_pdf_pages.swift <file.pdf> <outdir> 2.5   # writes page1.png, page2.png, ...
```

Then Read the PNGs. The BSR PDF usually has one page of text/legend plus calendar pages; find the pages whose month headers show the target year (e.g. "Januar 2027" … "Juni 2027" on one page, "Juli 2027" … "Dezember 2027" on the next).

## Step 2: ALBA file (Wertstoffe / Papier)

Plain text. Each month is a run of `DD Weekday` lines, optionally followed by `WT` or `PT` on the same line (`07 Mi WT`, `28 Mi PT`). Months follow calendar order; the month names appear in a block after the day runs. Emit `Wertstoffe` for each `WT` and the paper type for each `PT`. The year is in the title ("Abfallkalender 2027").

Days around public holidays can be shifted (e.g. a Thursday instead of Wednesday, underlined in the image). The text already contains the actual date, so use it as printed.

Sanity check: expect roughly 26 WT and 12-13 PT per year. Confirm the dates with the rendered page image.

## Step 3: BSR file (Restmüll / Biomüll), from icons

Legend on the first page: teal cup = Hausmüll, maroon apple = Biogut, yellow bottle = Wertstoffe (ignore, ALBA provides these), green plant = Laub/Garten (ignore), green tree = Weihnachtsbäume (ignore), orange warning triangle = **Geänderter Leerungstag** (pickup moved off its usual weekday).

Read the rendered images month by month. Two things make this reliable:

1. **Strict biweekly rotation.** Hausmüll lands every 14 days (normally the same weekday); Biogut every 14 days on the day before. Use it to predict the whole year, then confirm each date against the icon.
2. **Shifted dates (warning triangle)** are exactly where the pattern breaks, typically around holidays. Always take the date where the icon actually sits, never the predicted one, and remember each one for the final report.

Sanity check: about 26 Hausmüll and 26 Biogut dates. Gaps other than 14 days must sit next to a shifted date; if not, re-read that month.

## Step 4: Rule-based pickups (only if the user has one)

Handled by the merge script's `--rule "NAME;N;WEEKDAY"` option (see Step 5), which computes the N-th weekday of every month. Do not hand-count weekdays. If the user later reports an exception (e.g. a skipped holiday month), apply it as a stated correction.

## Step 5: Merge

Write the extracted rows into intermediate CSVs with header `Datum,Art` (one for ALBA, one for BSR), then run:

```bash
python3 scripts/merge_and_sort.py --year 2027 \
    --input alba.csv --input bsr.csv \
    --rule "Papier - Example;3;thursday" \
    --out abfuhrtermine_2027_gesamt.csv
```

`--rule` is repeatable and optional. The script sorts by real date, drops exact duplicate rows with a warning, aborts on any date outside the target year (a misread page), and prints a per-type count. Run `python3 scripts/merge_and_sort.py --help` for details.

## Step 6: Report back

Deliver the CSV. In the summary:

- give the per-type counts,
- **list every date that came from a "Geänderter Leerungstag" marker** (and shifted ALBA days), since those are the ones worth double-checking,
- mention dates where two types fall on the same day (allowed),
- say which type names were used, so the user can confirm they match the types in the app.

To get it onto the phone: copy it to the Downloads folder (e.g. `adb push file.csv /sdcard/Download/`), then use the import icon on the app's *Upcoming* screen. Re-importing is safe; existing entries are skipped.
