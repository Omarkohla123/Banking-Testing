# Account mutation experiments

Both baselines passed all 19 cases. Each mutant below was killed in both experiments. The sample inputs start from balance 1000. Each outcome gives the return value and resulting balance. The two right-hand columns count failed tests per build.

| ID | Change | Detecting input | Baseline | Mutant | Original | Revised |
|---|---|---|---|---|---:|---:|
| M1 | Allow zero deposit | Verified, deposit 0 | false, 1000 | true, 1000 | 1 | 1 |
| M2 | Permit Closed credit | Closed, deposit 100 | false, 1000 | true, 1100 | 1 | 1 |
| M3 | Subtract credit | Verified, deposit 200 | true, 1200 | true, 800 | 5 | 4 |
| M4 | Reject exact debit | Verified, withdraw 1000 | true, 0 | false, 1000 | 1 | 1 |
| M5 | Permit Suspended debit | Suspended, withdraw 100 | false, 1000 | true, 900 | 1 | 1 |
| M6 | Add debit | Verified, withdraw 300 | true, 700 | true, 1300 | 3 | 3 |
| M7 | Omit sign guard | Verified, withdraw −50 | false, 1000 | true, 1050 | 2 | 2 |

Each score is 7 / (7 − 0) = 100%. No survivors or equivalent mutants. BB07 rejects suspended deposits after repair, so it no longer reaches the altered M3 arithmetic. [Raw assertion failures](mutation_runs.csv) and [isolated reproduction](../mutants/README.md).
