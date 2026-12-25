# Member 3 | Isolated AccountTest runs

Use JDK 17 or 21 and Maven 3.9.x in PowerShell from the **Banking-Testing** root (the folder with pom.xml). See [setup](../docs/member2/README.md) for the temporary Maven location on the development machine.

Run Member 1's unchanged AccountTest alone in each copy, as specified in [the team's results template](../docs/mutation_results.md). The separate specification tests already fail on the original. Each build below gets a fresh directory, a copy of the POM and a copy of src. Only the temporary Account.java changes. The script never writes to the main target directory. JaCoCo output stays under each temporary build.

```powershell
$ErrorActionPreference = 'Stop'
$root = (Get-Location).Path
$runs = Join-Path $env:TEMP ("banking-tests-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path $runs | Out-Null
Write-Output $runs
foreach ($id in 'Original','M1','M2','M3','M4','M5','M6','M7') {
    $dir = Join-Path $runs $id
    New-Item -ItemType Directory -Path $dir | Out-Null
    Copy-Item -LiteralPath (Join-Path $root 'pom.xml') -Destination $dir
    Copy-Item -LiteralPath (Join-Path $root 'src') -Destination $dir -Recurse
    if ($id -ne 'Original') {
        $file = Join-Path $root "mutants\$id\Account.java"
        Copy-Item -LiteralPath $file -Destination (Join-Path $dir 'src\main\java\banking\Account.java') -Force
    }
    mvn.cmd -B -ntp -f (Join-Path $dir 'pom.xml') "-Dtest=AccountTest" test
    $code = $LASTEXITCODE
    $report = Join-Path $dir 'target\surefire-reports\TEST-banking.AccountTest.xml'
    if (!(Test-Path -LiteralPath $report)) { throw "Missing results for $id. Inspect Maven output." }
    [xml]$xml = Get-Content -LiteralPath $report -Raw
    $suite = $xml.testsuite
    Write-Output "$id tests=$($suite.tests) failures=$($suite.failures) errors=$($suite.errors) skipped=$($suite.skipped)"
    if ($id -eq 'Original' -and $code -ne 0) { throw 'Resolve the baseline failure before continuing.' }
}
```

Open the XML or text in each `target/surefire-reports` folder. Check that the same tests ran and inspect individual assertion failures. A build or environment failure is not evidence of detection. Use [Task 2](../docs/member2/Task2_Mutants.md) for predicted differences. Record your own observed outcomes and score in the team template. Keep the temporary reports until your evidence is saved.
