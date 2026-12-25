> Original implementation only. See the [revised comparison](README.md) and [team report](../report/main.pdf) for the submitted behavior.

# Task 2 | Seven independent Account mutants

Each copy begins with the unchanged [original class](../../mutants/original/Account.java) from 612ee62. The package, class, constructor and all other lines stay the same. The copies are outside the Maven source roots.

## Predicted mutant outcomes

All starting balances are 1000. Each row starts fresh. The last two result columns describe predicted return values and final balances. The last column names an existing [AccountTest](../../src/test/java/banking/AccountTest.java) method and the distinguishing assertion, with `a` representing the account. These are predictions for the mutant runs.

ID | Method | Original statement | Mutated statement | Operator | Defect | Initial status and balance | Detecting input | Original prediction | Mutant prediction | Distinguishing assertion
---|---|---|---|---|---|---|---|---|---|---
[M1](../../mutants/M1/Account.java) | deposit | `amount <= 0` | `amount < 0` | Relational boundary | Accepts zero | Verified 1000 | 0 | false, 1000 | true, 1000 | zeroDeposit · `assertFalse(a.deposit(0))`
[M2](../../mutants/M2/Account.java) | deposit | `status.equals("Closed") \|\| amount <= 0` | `amount <= 0` | Delete OR operand | Credits Closed account | Closed 1000 | 100 | false, 1000 | true, 1100 | depositToClosed · `assertFalse(a.deposit(100))`
[M3](../../mutants/M3/Account.java) | deposit | `balance += amount` | `balance -= amount` | Arithmetic assignment | Debits a deposit | Verified 1000 | 200 | true, 1200 | true, 800 | validDeposit · `assertEquals(1200.0, a.getBalance())`
[M4](../../mutants/M4/Account.java) | withdraw | `amount > balance` | `amount >= balance` | Relational boundary | Rejects exact balance | Verified 1000 | 1000 | true, 0 | false, 1000 | withdrawEqualToBalance · `assertTrue(a.withdraw(1000))`
[M5](../../mutants/M5/Account.java) | withdraw | `status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0` | `status.equals("Closed") \|\| amount <= 0` | Delete OR operand | Pays out while Suspended | Suspended 1000 | 100 | false, 1000 | true, 900 | withdrawFromSuspended · `assertFalse(a.withdraw(100))`
[M6](../../mutants/M6/Account.java) | withdraw | `balance -= amount` | `balance += amount` | Arithmetic assignment | Credits a withdrawal | Verified 1000 | 300 | true, 700 | true, 1300 | validWithdraw · `assertEquals(700.0, a.getBalance())`
[M7](../../mutants/M7/Account.java) | withdraw | `status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0` | `status.equals("Closed") \|\| status.equals("Suspended")` | Delete OR operand | Negative withdrawal increases funds | Verified 1000 | -50 | false, 1000 | true, 1050 | withdrawNegative · `assertFalse(a.withdraw(-50))`

## Measured verification

A byte comparison against a fresh one-line substitution and a unified diff for each copy found exactly one changed line. M1–M7 changed lines 18, 18, 21, 29, 26, 32 and 26 respectively. Each compiled successfully with `javac --release 17` in a different empty temporary output directory, alongside the three unchanged companion classes. The regular Maven compiler input list contained only the four production sources.

The unmodified baseline passed all 19 AccountTest methods, including the seven above. The [mutation results](../mutation_results.md) list the observed failures and scores. See the [isolated execution commands](../../mutants/README.md).

## Optional reasoning example outside M1–M7

Reversing the OR operands in deposit would give the same return and balance for a non-null status. The comparison and String equality have no side effects. Different operands may be skipped but neither throws in that domain. With null status and amount 0 the original throws on `status.equals`, while the reversed expression stops at the true amount check and returns false. The constructor and setter allow null. This swap is therefore only equivalent under a non-null status assumption. No eighth mutant was created.
