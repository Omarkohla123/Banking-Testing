# Member 3 — Tasks 3 & 4: Mutation Testing Results

> **Suite used:** `AccountTest` (`mvn clean test -Dtest=AccountTest`, 19 tests). `AccountSpecDefectTest` was excluded as instructed.

## Task 3: Mutant Kill Table

| Mutant | Change | Catching test(s) | Original result | Mutant result | Outcome |
| --- | --- | --- | --- | --- | --- |
| M1 | `amount <= 0` → `amount < 0` in `deposit()` | `zeroDeposit` | 19/19 passed | 18/19 passed, 1 failed (`zeroDeposit`) | **Killed** |
| M2 | Remove `Closed` check in `deposit()` | `depositToClosed` | 19/19 passed | 18/19 passed, 1 failed (`depositToClosed`) | **Killed** |
| M3 | `balance += amount` → `balance -= amount` in `deposit()` | `validDeposit`, `smallestPositiveDeposit`, `depositToSuspendedIsAllowedByCode`, `transferEqualToLimit`, `transferJustUnderLimit` | 19/19 passed | 14/19 passed, 5 failed | **Killed** |
| M4 | `amount > balance` → `amount >= balance` in `withdraw()` | `withdrawEqualToBalance` | 19/19 passed | 18/19 passed, 1 failed (`withdrawEqualToBalance`) | **Killed** |
| M5 | Remove `Suspended` check in `withdraw()` | `withdrawFromSuspended` | 19/19 passed | 18/19 passed, 1 failed (`withdrawFromSuspended`) | **Killed** |
| M6 | `balance -= amount` → `balance += amount` in `withdraw()` | `validWithdraw`, `withdrawEqualToBalance`, `withdrawJustUnderBalance` | 19/19 passed | 16/19 passed, 3 failed | **Killed** |
| M7 | Remove `amount <= 0` check in `withdraw()` | `withdrawZero`, `withdrawNegative` | 19/19 passed | 17/19 passed, 2 failed (`withdrawZero`, `withdrawNegative`) | **Killed** |

## Task 4: Mutation Score

```text
Mutation Score = 100 × Killed / (Total − Equivalent)
               = 100 × 7 / (7 − 0)
               = 100%
```

- **Total mutants:** 7
- **Equivalent mutants:** 0
- **Killed mutants:** 7
- **Survived mutants:** 0
- **Mutation Score:** **100%**
