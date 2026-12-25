# Member 3 — Tasks 3 & 4: Mutation Testing Results

> **Note:** Run Member 1's `AccountTest` ONLY (`-Dtest=AccountTest`). Do **not** include `AccountSpecDefectTest`, which is reserved for spec-defect reporting.
> Update the **Original result**, **Mutant result**, and **Outcome** columns after running against Member 2's mutant files (M1–M7).

## Task 3: Mutant Kill Table

| Mutant | Change (from Team Work Plan p.3) | Test input / catching test | Original result | Mutant result | Outcome |
| --- | --- | --- | --- | --- | --- |
| M1 | `amount <= 0` → `amount < 0` in `deposit()` | `zeroDeposit()` (`deposit(0)`) | _Pending run_ | _Pending run_ | _Pending_ |
| M2 | Remove `Closed` check in `deposit()` | `depositToClosed()` (`closed.deposit(100)`) | _Pending run_ | _Pending run_ | _Pending_ |
| M3 | `balance += amount` → `balance -= amount` in `deposit()` | `validDeposit()` (`deposit(200)`) | _Pending run_ | _Pending run_ | _Pending_ |
| M4 | `amount > balance` → `amount >= balance` in `withdraw()` | `withdrawEqualToBalance()` (`withdraw(1000)`) | _Pending run_ | _Pending run_ | _Pending_ |
| M5 | Remove `Suspended` check in `withdraw()` | `withdrawFromSuspended()` (`suspended.withdraw(100)`) | _Pending run_ | _Pending run_ | _Pending_ |
| M6 | `balance -= amount` → `balance += amount` in `withdraw()` | `validWithdraw()` (`withdraw(300)`) | _Pending run_ | _Pending run_ | _Pending_ |
| M7 | Remove `amount <= 0` check in `withdraw()` | `withdrawZero()` / `withdrawNegative()` | _Pending run_ | _Pending run_ | _Pending_ |

## Task 4: Mutation Score

Formula:

```text
Mutation Score = 100 × Killed / (Total − Equivalent)
```

- **Total mutants:** 7
- **Equivalent mutants:** _0 (update if applicable, with justification)_
- **Killed mutants:** _Pending run_
- **Survived mutants:** _Pending run (if any survive, notify Member 1 to add a test and rerun)_
- **Mutation Score:** _Pending run_
