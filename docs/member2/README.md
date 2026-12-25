# Member 2 | Banking System testing

Task 2 delivers seven independent Account mutants. Section B covers the three money operations and the existing transaction validator, including control flow, supplementary JUnit 5 cases and JaCoCo measurements.

**Result on 612ee62** · 62 coverage tests passed. Account covered 37/37 branches and TransactionProcessor 12/12. Five separate comparisons failed. See [defect scope](Defect_Report.md) before interpreting them.

## Files and handover

Paths below are relative to the Banking-Testing repository.

- **Member 3** needs [mutants/README.md](../../mutants/README.md), each of `mutants/M1/Account.java` through `mutants/M7/Account.java`, [Task2_Mutants.md](Task2_Mutants.md) and the original repository including Member 1's [AccountTest](../../src/test/java/banking/AccountTest.java). Use only that test class for the mutation runs. Each build uses a separate temporary folder. The team results template and calculation remain with Member 3.
- **Member 4** should take the shared files listed below in `docs/member2/` and the three Java files below. The PDF is ready for the report. Keep diagrams beside the Markdown files and preserve relative paths for links to code. Member 3 supplies the final mutation outcomes.

File under src/test/java/banking | Role
---|---
[TransactionProcessorTest.java](../../src/test/java/banking/TransactionProcessorTest.java) | WB01–15 cover all feasible validator routes and score boundaries
[AccountWhiteBoxTest.java](../../src/test/java/banking/AccountWhiteBoxTest.java) | WB16–43 cover operations, balance checks and the minimal switch cases
[TransactionProcessorSpecCheck.java](../../src/test/java/banking/TransactionProcessorSpecCheck.java) | WB44–46 explicitly compare the existing validator with Section E

File under docs/member2 | Role
---|---
[Task2_Mutants.md](Task2_Mutants.md) | Changes, predicted inputs and outcomes, measured compilation checks
[WhiteBox_Testing.md](WhiteBox_Testing.md) | Decisions, basis paths, complexity and feasibility
[diagrams/](diagrams/) | Editable DOT and rendered SVG for deposit, withdraw, transfer and validateTransactionMetrics
[Test_Cases.md](Test_Cases.md) | Inputs, results and JUnit-to-path traceability
[Defect_Report.md](Defect_Report.md) | Reproductions, scope and suggested resolutions
[Coverage_Report.txt](Coverage_Report.txt) and [PDF](Coverage_Report.pdf) | Measured test and coverage summaries
[evidence/jacoco.csv](evidence/jacoco.csv) and [evidence/junit.csv](evidence/junit.csv) | Original JaCoCo class counters and selected Surefire XML fields including failure messages
[Presentation_Notes.md](Presentation_Notes.md) | Three slide outlines

## PowerShell setup

Start in the repository folder containing pom.xml. The existing POM targets Java 17 and already configures JUnit 5.10.2, Surefire 3.2.5 and JaCoCo 0.8.12. The measured environment used JDK 21.0.13 and Maven 3.9.11. Use a JDK with javac, Maven 3.9.x and access to Maven Central for an empty local cache. On the development machine this temporary Maven installation is available until the temp folder is cleared.

```powershell
# From the parent project folder, enter the Java repository if needed.
if (Test-Path -LiteralPath '.\Banking-Testing\pom.xml') { Set-Location -LiteralPath '.\Banking-Testing' }
$bin = Join-Path $env:TEMP 'osama-banking-m2\apache-maven-3.9.11\bin'
if (Test-Path -LiteralPath "$bin\mvn.cmd") { $env:Path = "$bin;$env:Path" }
java -version
mvn.cmd -v
```

## Run and inspect

The first command checks the baseline. The next two can be run independently to reproduce the five failures. Each failing Maven invocation returns a nonzero status. Inspect its Surefire results before the final clean command refreshes target. The final invocation is the regular coverage run and can also be used alone.

```powershell
mvn.cmd -B -ntp "-Dtest=AccountTest" test
mvn.cmd -B -ntp "-Djacoco.skip=true" "-Dtest=TransactionProcessorSpecCheck" test
mvn.cmd -B -ntp "-Djacoco.skip=true" "-Dtest=AccountSpecDefectTest" test

mvn.cmd -B -ntp "-Dtest=AccountTest,AccountWhiteBoxTest,TransactionProcessorTest" clean test
Start-Process .\target\site\jacoco\index.html
Get-Content .\target\site\jacoco\jacoco.csv
```

In the HTML report open banking and select each class. XML counters are in `target/site/jacoco/jacoco.xml`. Surefire writes `target/surefire-reports/TEST-*.xml`. The checked-in project configuration places the report in the test phase. Running an unfiltered Maven test also selects Member 1's failing specification tests and browser suites. Those browser tests cover other members' GUIs. They were compiled and left outside this unit-testing scope. The SpecCheck suffix keeps the new comparisons opt-in.

To redraw the diagrams locally, install Graphviz with dot on PATH. The delivered SVGs were rendered with Graphviz through @viz-js/viz 3.32.0. Rendering is optional for running tests.

```powershell
Get-ChildItem .\docs\member2\diagrams -Filter '*.dot' | ForEach-Object {
    dot -Tsvg $_.FullName -o ([System.IO.Path]::ChangeExtension($_.FullName, 'svg'))
}
```

## Limits and references

The available references were Banking_Testing_Team_Plan_5.pdf (especially page 3), Software_Testing_Term_Project_Guidelines_Fall_2026 (1).docx (§§2–4 and 7) and the four split Java sources. All four class bodies match the supplied `BankingSystemCodePackage.java` after trimming trailing whitespace. The repository splits the package into separate files and makes the four classes public. Source line references use those split files.

The separate `term_project_Fall_2026.pdf` was unavailable. References to the assignment PDF in the team plan could not be independently checked. Confirm whether the existing validator is expected to enforce the new Section E contract. No new credit feature, browser pages, production fixes, state matrix or mutation score are included.
