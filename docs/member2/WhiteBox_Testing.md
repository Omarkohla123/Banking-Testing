> Original implementation only. See the [revised comparison](README.md) and [team report](../report/main.pdf) for the submitted behavior.

# Section B | White-box testing

The graphs describe normal control flow in [Account.java](../../src/main/java/banking/Account.java) and [TransactionProcessor.java](../../src/main/java/banking/TransactionProcessor.java) at 612ee62. They assume ordinary finite amounts and non-null status strings. Null transfer targets are explicitly tested. Implicit exceptions, concurrent changes, overridden methods and the internals of called methods are outside these graphs. A null status can throw at `.equals`. No guard for it appears in the code.

## Reading the graphs

Start at 1. Each diamond asks one question. Follow its labelled edge, then continue until Exit. A true operand of OR skips all remaining operands. A false operand of AND skips the rest of that expression. Separate return nodes correspond to separate return statements. The final Exit merges all returns. Every path below includes entry and exit. The T/F column lists only decisions actually taken. See [test inputs and assertions](Test_Cases.md).

- **Decision coverage** asks whether each complete source `if` has been true and false.
- **Condition coverage** asks whether each individual Boolean operand has evaluated to both true and false. A skipped operand has no outcome.
- **Branch coverage** here counts outgoing outcomes of every diamond. JaCoCo counts bytecode branches of conditional jumps and switches. A single source decision can compile to several jumps. The switch in Account also contributes to the class total.
- **Path coverage** asks which entire entry-to-exit routes ran. An extra combination can reuse branches already seen. For example, WB15 joins the Suspended route from WB04 to the low-score checks from WB06. JaCoCo alone cannot establish that WB15 ran.

For one connected graph, cyclomatic complexity is E − N + 2, with E edges and N nodes. Here that equals one plus the number of binary diamonds. A basis contains that many independent routes. The counts below use the expanded short-circuit graphs consistently. They do not count just the number of Java `if` statements.

## Account.deposit

Lines 17–23. Credit a positive deposit to an account that is not Closed.

Line 18 is one OR decision. Node 2 evaluates `status.equals("Closed")`. Only an open account reaches node 3, the nonpositive amount check. Both reject via node 4. Otherwise node 5 adds the amount before returning true.

![Account.deposit control flow](diagrams/deposit.svg)

[Edit DOT](diagrams/deposit.dot) · **Complexity** = 8 − 7 + 2 = **3** (2 diamonds + 1).

Path | T/F | Node sequence | Return | Tests in coverage run
---|---|---|---|---
D1 | T | 1 → 2 → 4 → 7 | false | WB19
D2 | FT | 1 → 2 → 3 → 4 → 7 | false | WB17, WB18
D3 | FF | 1 → 2 → 3 → 5 → 6 → 7 | true | WB16

All three paths form the basis. Each adds an edge. A Closed account cannot reach the amount comparison, even with zero input.

## Account.withdraw

Lines 25–34. Debit an allowed account only when a positive amount is available.

The OR on line 26 checks Closed (2), Suspended (3), then nonpositive amount (4). The first true result goes to 6. Line 29 independently checks overdraft (5) and rejects via 7. Equality reaches the subtraction at 8.

![Account.withdraw control flow](diagrams/withdraw.svg)

[Edit DOT](diagrams/withdraw.dot) · **Complexity** = 13 − 10 + 2 = **5** (4 diamonds + 1).

Path | T/F | Node sequence | Return | Tests in coverage run
---|---|---|---|---
W1 | T | 1 → 2 → 6 → 10 | false | WB26
W2 | FT | 1 → 2 → 3 → 6 → 10 | false | WB25
W3 | FFT | 1 → 2 → 3 → 4 → 6 → 10 | false | WB21, WB22
W4 | FFFT | 1 → 2 → 3 → 4 → 5 → 7 → 10 | false | WB24
W5 | FFFF | 1 → 2 → 3 → 4 → 5 → 8 → 9 → 10 | true | WB20, WB23

All five paths form the basis. No path can reach the overdraft check after a status or sign rejection.

## Account.transfer

Lines 36–50. Check both accounts and the amount, debit the source and call the target’s deposit method.

Line 37 checks Closed (2) then Suspended (3). Line 40 checks sign (4), transfer limit (5), then available balance (6). Line 43 checks for a null target (7) before reading whether it is Closed (8). The three OR decisions reject via 9, 10 and 11 respectively. Nodes 12 and 13 debit then call deposit. The code ignores its Boolean result and returns true.

![Account.transfer control flow](diagrams/transfer.svg)

[Edit DOT](diagrams/transfer.dot) · **Complexity** = 21 − 15 + 2 = **8** (7 diamonds + 1).

Path | T/F | Node sequence | Return | Tests in coverage run
---|---|---|---|---
T1 | T | 1 → 2 → 9 → 15 | false | WB32
T2 | FT | 1 → 2 → 3 → 9 → 15 | false | WB33
T3 | FFT | 1 → 2 → 3 → 4 → 10 → 15 | false | WB28, WB29
T4 | FFFT | 1 → 2 → 3 → 4 → 5 → 10 → 15 | false | WB30
T5 | FFFFT | 1 → 2 → 3 → 4 → 5 → 6 → 10 → 15 | false | WB31
T6 | FFFFFT | 1 → 2 → 3 → 4 → 5 → 6 → 7 → 11 → 15 | false | WB34
T7 | FFFFFFT | 1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 11 → 15 | false | WB35
T8 | FFFFFFF | 1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 12 → 13 → 14 → 15 | true | WB27

All eight routes form the basis. WB30 has enough funds to isolate the limit. WB31 stays below the limit to reach the balance check. A null target cannot reach node 8. No rejection path changes a balance. The successful case uses distinct objects and verifies both balances.

## TransactionProcessor.validateTransactionMetrics

Lines 7–22. Return whether the existing metrics checks permit a transaction. The exact signature is `public static boolean validateTransactionMetrics(double amount, double balance, String status, int creditScore)`. The method never reads balance.

All four decisions match team plan page 3. Closed (2, line 9) and a nonpositive amount (3, line 12) reject immediately. On line 15 only Suspended (4) evaluates amount > 100 (5). If node 4 is false the next node is 6. On line 18 only a score below 600 (6) evaluates amount > 500 (7). A score of 600 jumps straight to 12. No score-range validation appears.

![TransactionProcessor.validateTransactionMetrics control flow](diagrams/validateTransactionMetrics.svg)

[Edit DOT](diagrams/validateTransactionMetrics.dot) · **Complexity** = 18 − 13 + 2 = **7** (6 diamonds + 1).

Path | T/F | Node sequence | Return | Tests in coverage run
---|---|---|---|---
P1 | T | 1 → 2 → 8 → 13 | false | WB01
P2 | FT | 1 → 2 → 3 → 9 → 13 | false | WB02, WB03
P3 | FFTT | 1 → 2 → 3 → 4 → 5 → 10 → 13 | false | WB05
P4 | FFTFF | 1 → 2 → 3 → 4 → 5 → 6 → 12 → 13 | true | WB04
P5 | FFTFTF | 1 → 2 → 3 → 4 → 5 → 6 → 7 → 12 → 13 | true | WB15
P6 | FFFTT | 1 → 2 → 3 → 4 → 6 → 7 → 11 → 13 | false | WB07
P7 | FFFTF | 1 → 2 → 3 → 4 → 6 → 7 → 12 → 13 | true | WB06, WB11, WB12
P8 | FFFF | 1 → 2 → 3 → 4 → 6 → 12 → 13 | true | WB08, WB09, WB10, WB13, WB14

One independent basis in discovery order is **P8, P1, P2, P3, P4, P7, P6**. Each adds a previously unused edge. P5 is feasible and adds a combination of existing edges. It is covered by WB15. The ninth structural route **1 → 2 → 3 → 4 → 5 → 6 → 7 → 11 → 13** (FFTFTT) is infeasible. Continuing past 5 on a Suspended account requires amount ≤ 100, which cannot also exceed 500 at 7. The other eight routes are feasible.

## Additional class branches

The original AccountTest suite covered deposit and withdrawal. Its three transfer boundary tests left six transfer outcomes uncovered. WB28–29 reach the nonpositive rejection, WB31 the insufficient-funds rejection, WB32–33 both source rejections and WB34–35 both target rejections. WB27 and WB30 check movement at the limit and rejection above it.

WB36–43 cover the remaining 11 branches of `updateStatus` (lines 52–70). S1/S2 take Verify with its guard true/false, S3/S4 do the same for Violation, S5 selects AdminAction, S6/S7 cover Appeal and S8 uses default. Five switch outcomes plus six guard outcomes give 11. This is the minimum of one call per unconditional arm and two per guarded arm.

The four graphs cover all normal feasible routes under the stated assumptions by input analysis. The [coverage report](Coverage_Report.txt) independently measures branch outcomes. Neither establishes correctness for every possible input.
