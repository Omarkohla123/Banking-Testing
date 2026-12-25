# Banking System Testing · Fall 2026

Open [the report](docs/report/main.pdf) for requirements, test cases, findings, graphs and the original versus revised comparisons. All runnable commands below start at the project root.

## Run the submitted system

Use JDK 21 with Maven 3.9.11 and Chrome. Maven targets Java 17. First use needs access to Maven dependencies and a matching ChromeDriver through Selenium Manager or PATH. Python 3 is used only for the separate experiments and local web server.

    mvn clean test

Expected result on the revised sources is 180 passed, including 46 Selenium cases and all five former specification failures. No tests were skipped. See [individual results](docs/results/tests.csv), [coverage](docs/results/coverage.txt) and [raw counters](docs/results/jacoco.csv). A new run writes target/surefire-reports, target/site/jacoco/index.html and target/ui-evidence. On JDK 21 Mockito may warn about attaching its agent. Selenium 4.21 may warn about missing Chrome 159 DevTools bindings. The tests use WebDriver and completed with those warnings.

For an interactive demo run the following command and open http://localhost:8000/login.html in Chrome.

    python -m http.server 8000 --bind 127.0.0.1 --directory web

| ID | Password or PIN | Role | Initial state |
|---|---|---|---|
| ACC-1001 | ab12 | client | Verified, 1000, score 700 |
| ACC-1002 | Pass9999 | client | Suspended |
| ACC-1003 | 1234 | client | Closed |
| ACC-1004 | 1234 | client | Unverified |
| ACC-2001 | 1234 | client | Verified, 500, score 599 |
| ACC-9000 | Admin123 | admin | Account management |

Send 100 from 1001 to 2001. Sign in as 2001 to see 600 and the sender in the statement. Request 500.01 to see a credit denial. In a separate tab, log in as admin and suspend 1001 to see the open client page lock. Start a new browser profile for fresh fixtures. The prototype uses per-tab login, browser storage and simulated credentials. Java runs separately with an injectable score source. The browser click adapter in DashboardPageTest exercises both models. These are classroom fixtures only.

## Reproduce the comparisons

Use Python 3 with Maven on PATH or set MVN to its executable. The scripts create isolated builds. Keep the original copies and mutants outside src. Expected failures in experiments stay separate from the main build.

| Command | Evidence and expected outcome |
|---|---|
| python docs/member2/replay.py | [Matched runs](docs/member2/README.md) with 62 passing coverage tests in each version, then 5 original failures and 5 revised passes |
| python mutants/run.py | [Mutation results](docs/mutation_results.md) with two clean baselines and seven killed mutants in each version |
| python docs/tdd/replay.py | [Retrospective stub](docs/tdd_summary.md) with six failing cases, then 11 passes |

See the [UI defect list](docs/ui_bug_list.md) for screenshots and the [LaTeX notes](docs/report/README.md) for compiling the report. The formal state matrix and view-only rule take precedence over conflicting sample behavior. Suspended accounts cannot receive credits in this implementation.
