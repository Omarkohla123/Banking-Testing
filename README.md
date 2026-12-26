# Banking System Testing — Fall 2026

This repository contains the banking prototype, its Java and browser tests, the TA-provided starter code, and the final project report.

## Project map

| Path | Contents |
|---|---|
| `docs/BankingSystemCodePackage.java` | TA-provided starter reference. It is kept unchanged and is not part of the Maven build. |
| `src/main/java/banking/` | Revised Java implementation. |
| `src/test/java/banking/` | JUnit, integration, state and Selenium tests. |
| `web/` | Browser demo: login, client dashboard and admin page. |
| `docs/report/main.pdf` | Compiled technical report, including starter-code findings and test evidence. |
| `docs/member2/baseline/` and `mutants/` | Frozen baseline and mutation experiment sources. |
| `docs/results/` | Results and JaCoCo counters from the submitted build. |

The report compares the starter, merged and revised versions. The TA starter is a reference baseline; the submitted implementation follows the project description and corrects behaviors that conflict with its rules. See the [starter-code comparison](docs/report/main.pdf) and [member 2 replay notes](docs/member2/README.md).

## Requirements

- JDK 21; Maven compiles for Java 17.
- Maven 3.9.11.
- Chrome and a matching ChromeDriver available through Selenium Manager or `PATH` for browser tests.
- Python 3 for the replay scripts and local demo server.

The first Maven run needs access to the project dependencies. Selenium Manager may also need to download a matching ChromeDriver.

## Run the tests

From the project root:

```powershell
mvn clean test
```

The submitted build runs 180 tests: 134 Java tests and 46 Selenium cases. All passed, including the five specification checks that fail against the starter. Maven writes Surefire reports, JaCoCo output and browser evidence under `target/`.

Results are available in [test results](docs/results/tests.csv), [coverage summary](docs/results/coverage.txt) and [JaCoCo counters](docs/results/jacoco.csv).

## Run the browser demo

Start the static server from the repository root:

```powershell
python -m http.server 8000 --bind 127.0.0.1 --directory web
```

Open `http://localhost:8000/login.html` in Chrome.

| Client ID | Password or PIN | Role | Initial state |
|---|---|---|---|
| `ACC-1001` | `ab12` | Client | Verified, balance 1000, score 700 |
| `ACC-1002` | `Pass9999` | Client | Suspended |
| `ACC-1003` | `1234` | Client | Closed |
| `ACC-1004` | `1234` | Client | Unverified |
| `ACC-2001` | `1234` | Client | Verified, balance 500, score 599 |
| `ACC-9000` | `Admin123` | Admin | Account management |

For a quick check, transfer 100 from 1001 to 2001, then sign in as 2001 and inspect the balance and statement. Requesting 500.01 exercises the credit-score denial. In a second tab, sign in as the admin and suspend 1001 to see the client dashboard lock. Use a new browser profile to reset the local fixtures.

The browser and Java prototype run separately. The browser uses local storage and simulated credentials; the Selenium click adapter compares a browser action with the Java controller.

## Reproduce the comparisons

These scripts build isolated copies so the expected baseline failures stay separate from the normal test run.
They need Python 3 and Maven on `PATH`; if Maven is installed elsewhere, set `MVN` to its executable path.

| Command | What it checks |
|---|---|
| `python docs/member2/replay.py` | Runs the same 62 coverage cases on the starter and revised sources, then five specification checks. The coverage cases pass in both versions; the five specification checks fail on the starter and pass after repair. |
| `python mutants/run.py` | Runs the original and revised Account suites against seven one-line mutants. |
| `python docs/tdd/replay.py` | Replays the permissive credit-service stub: six cases fail on the stub, then all eleven pass on the implementation. |

See the [mutation results](docs/mutation_results.md), [TDD replay summary](docs/tdd_summary.md) and [UI defect list](docs/ui_bug_list.md) for details.

## Build the report

The source is in `docs/report/`. From that directory, run:

```powershell
latexmk -pdf -interaction=nonstopmode -halt-on-error main.tex
```

The report uses figures from `docs/member4/diagrams`, screenshots from `docs/ui` and the reconstructed credit stub in `docs/tdd/Stub`. Run `latexmk -c` to remove temporary LaTeX files while keeping `main.pdf`. More details are in the [report build notes](docs/report/README.md).
