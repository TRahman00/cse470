# Sample data (synthetic, for demonstration only)

| File | What should happen |
|---|---|
| `valid_10_rows.csv` | **F1:** 10 rows saved once, in one new snapshot. Upload it a second time: "already imported", nothing new saved. |
| `with_errors.csv` | **F2:** T101, T105, T106, T107 saved. Rejected: row 3 missing sender, row 4 negative amount, row 5 bad timestamp, row 9 conflicting ID T106. Row 7 is an exact repeat of T105, so it is ignored. |
| `bad_header.csv` | Whole file rejected because the header is missing required columns. |

## F5 case export

| File | What should happen |
|---|---|
| `f5_seed.js` | Run with `mongosh mongodb://localhost:27017/fraudgraph sample-data/f5_seed.js`. Adds 3 cases (3 alerts + 2 decisions / 1 alert / no alerts) to the collections that F17-F20 write to. Log in as `investigator` / `investigator123`, open **Case export**, and export "Rapid forwarding ring": the report lists T101 and T102 once each, Quick Onward Transfer v2 and Cycle Detection v1, and both decisions oldest first. Log in as `analyst` / `analyst123` and open `/export`: 403. |

Demo logins (local testing only): `admin/admin123`, `analyst/analyst123`, `investigator/investigator123`, `tester/tester123`.
