# Three slides | Member 2

## 1 · Seven independent faults

- Each copy started from the original Account. Three change deposit and four change withdrawal.
- Each diff changed one line. All seven compiled in separate Java 17 builds.
- M1 predicts a successful zero deposit with an unchanged balance. M3 predicts 800 instead of 1200 after depositing 200 into 1000.

**Say** “M1 needs a return-value check. M3 needs a balance check. Member 3 runs the unchanged suite and records the outcomes.”

## 2 · Following the code

- Four graphs show each short-circuit check separately. Complexity is 3 for deposit, 5 for withdrawal, 8 for transfer and 7 for validation.
- Show [the validator graph](diagrams/validateTransactionMetrics.svg). WB04 passes at 100 while WB05 rejects at 100.01.
- A Suspended request that passes the 100 check cannot exceed 500. Eight of nine structural routes are feasible.

**Say** “A skipped comparison has no result. WB09 reaches score 600 and skips the amount-above-500 question.”

## 3 · What the tests revealed

- All 62 coverage tests passed. Account covered 37/37 branches and TransactionProcessor 12/12.
- Five separate comparisons failed. Two confirm Unverified deposits and withdrawals are allowed.
- Suspended at 100 and scores 299 and 851 returned true. Confirm whether the new Section E rules apply to the current validator.

**Say** “A missing score check contributes no branch. Full branch coverage can coexist with missing requirements.”
