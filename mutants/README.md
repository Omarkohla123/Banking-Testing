# Two mutation experiments

Run python mutants/run.py from the project root. The optional MVN variable selects the Maven executable. The printed temporary folder contains results.csv, one project per build and the build logs.

The original folder freezes Account.java and AccountTest.java. M1 through M7 are the original hand-edited copies. The post folder contains their equivalents for the revised source. Each baseline and its seven single-line variants use one identical 19-case suite within that phase. Only BB07 changes its expected behavior between versions.

Each project must compile and execute 19 tests without errors or skips. A mutant is killed when at least one assertion fails. A surviving change would require checking whether any allowed input distinguishes it from the baseline before treating it as equivalent. All seven have a distinguishing case. See [results](../docs/mutation_results.md).
